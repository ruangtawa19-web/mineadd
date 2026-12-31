package com.mineadd.magic.trace;

import com.mineadd.Mineadd;
import com.mineadd.registry.Ids;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.sounds.BlockSoundSet;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;

/**
 * Bekas jurus di dunia. Blok aslinya dicatat di chunknya sebelum bekas dipasang, jadi tetap kembali walau dunianya ditutup atau chunknya sempat
 * tidak dimuat. Yang sudah diganti pemain tidak pernah ditimpa.
 */
public final class Traces {
	/** Tanpa memberi tahu tetangganya: air tidak mengalir ke lubangnya, pasir tidak jatuh, dan tidak ada yang lepas jadi item. */
	static final int QUIET = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS | Block.UPDATE_SKIP_ON_PLACE;
	private static final int EVERY = 5, SETTLE = 40;
	private static final TagKey<Block> DIGGABLE = TagKey.create(Registries.BLOCK, Mineadd.id("bekas/tanah"));
	private static final BlockState AIR = Blocks.AIR.defaultBlockState();

	/** end = tick dunia saat blok aslinya kembali. */
	private record Trace(BlockPos pos, BlockState old, Mark mark, long start, long end) {
		static final Codec<Trace> CODEC = RecordCodecBuilder.create(i -> i.group(
				BlockPos.CODEC.fieldOf("pos").forGetter(Trace::pos),
				BlockState.CODEC.fieldOf("old").forGetter(Trace::old),
				Mark.CODEC.fieldOf("mark").forGetter(Trace::mark),
				Codec.LONG.fieldOf("start").forGetter(Trace::start),
				Codec.LONG.fieldOf("end").forGetter(Trace::end)).apply(i, Trace::new));

		int stage(long now) {
			float part = (float) (now - start) / Math.max(1, end - start);
			return part < 0.55f ? 0 : part < 0.82f ? 1 : 2;
		}
	}

	private static final AttachmentType<List<Trace>> SAVED = AttachmentRegistry.<List<Trace>>builder().persistent(Trace.CODEC.listOf()).buildAndRegister(Mineadd.id("traces"));
	private static final Map<Mark, Block> BLOCKS = new EnumMap<>(Mark.class);
	/**
	 * Chunk yang sedang dimuat dan punya bekas, dengan tick saat boleh mulai pulih. Chunk yang baru dimuat ditunggu dulu: kalau bloknya berubah saat
	 * chunknya sedang dikirim, client memakai cahaya lama dan bekas api tetap menyala selamanya.
	 */
	private static final Map<ServerLevel, Map<ChunkPos, Long>> BUSY = new WeakHashMap<>();

	private Traces() {}

	public static void register() {
		block(Mark.FLAME, flat(MapColor.FIRE, BlockSoundSets.WOOL).lightLevel(s -> List.of(11, 6, 0).get(s.getValue(TraceBlock.STAGE))));
		block(Mark.FROST, flat(MapColor.ICE, BlockSoundSets.GLASS));
		block(Mark.SCORCH, flat(MapColor.COLOR_BLACK, BlockSoundSets.SAND));
		block(Mark.SHADE, flat(MapColor.COLOR_PURPLE, BlockSoundSets.WOOL));
		block(Mark.LITTER, flat(MapColor.PLANT, BlockSoundSets.GRASS));
		block(Mark.CRACK, flat(MapColor.STONE, BlockSoundSets.GRAVEL));
		block(Mark.MUD, flat(MapColor.TERRACOTTA_BROWN, BlockSoundSets.MUD));
		// Tembus cahaya, supaya rumput di bawahnya tidak mati jadi tanah
		block(Mark.TRUNK, common(MapColor.WOOD, BlockSoundSets.WOOD).strength(1.2f).noOcclusion());
		block(Mark.CROWN, common(MapColor.PLANT, BlockSoundSets.GRASS).strength(0.2f).noOcclusion().isSuffocating((s, l, p) -> false));
		ServerChunkEvents.CHUNK_LOAD.register((level, chunk, fresh) -> {
			if (chunk.hasAttached(SAVED)) {
				BUSY.computeIfAbsent(level, l -> new HashMap<>()).put(chunk.getPos(), level.getGameTime() + SETTLE);
			}
		});
		ServerChunkEvents.CHUNK_UNLOAD.register((level, chunk) -> {
			if (BUSY.containsKey(level)) {
				BUSY.get(level).remove(chunk.getPos());
			}
		});
		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			if (level.getGameTime() % EVERY == 0) {
				tick(level);
			}
		});
	}

	private static BlockBehaviour.Properties common(MapColor color, ResourceKey<BlockSoundSet> sound) {
		return BlockBehaviour.Properties.of().mapColor(color).sound(sound).noLootTable().randomTicks().pushReaction(PushReaction.POPPED);
	}

	private static BlockBehaviour.Properties flat(MapColor color, ResourceKey<BlockSoundSet> sound) {
		return common(color, sound).noOcclusion().noCollision().instabreak().replaceable();
	}

	private static void block(Mark mark, BlockBehaviour.Properties properties) {
		String id = "trace_" + mark.id();
		BLOCKS.put(mark, Registry.register(BuiltInRegistries.BLOCK, Mineadd.id(id), new TraceBlock(Ids.block(id, properties), mark)));
	}

	// Memasang

	/** @return tempat kosong tepat di atas tanah yang terdekat dari tinggi itu, atau null */
	public static BlockPos ground(ServerLevel level, double x, double y, double z) {
		BlockPos at = BlockPos.containing(x, y + 2, z);
		if (!level.isLoaded(at)) {
			return null;
		}
		for (int i = 0; i < 6; i++, at = at.below()) {
			if (isOpen(level.getBlockState(at)) && level.getBlockState(at.below()).isFaceSturdy(level, at.below(), Direction.UP)) {
				return at;
			}
		}
		return null;
	}

	/** Udara atau rumput kecil: yang boleh digeser bekas tanpa merusak apa pun. */
	private static boolean isOpen(BlockState state) {
		return state.isAir() || state.canBeReplaced() && state.getFluidState().isEmpty() && !state.hasBlockEntity() && !(state.getBlock() instanceof DoublePlantBlock)
				&& !(state.getBlock() instanceof TraceBlock);
	}

	private static List<Trace> traces(LevelChunk chunk) {
		return chunk.getAttachedOrElse(SAVED, List.of());
	}

	static boolean isKept(ServerLevel level, BlockPos pos) {
		return traces(level.getChunkAt(pos)).stream().anyMatch(t -> t.pos.equals(pos));
	}

	/** Dicatat dulu, baru diganti. @return false kalau tempatnya sudah berbekas atau chunknya penuh */
	private static boolean put(ServerLevel level, BlockPos pos, Mark mark, int ticks, int most) {
		LevelChunk chunk = level.getChunkAt(pos);
		List<Trace> old = traces(chunk);
		if (old.size() >= most || old.stream().anyMatch(t -> t.pos.equals(pos))) {
			return false;
		}
		List<Trace> next = new ArrayList<>(old);
		next.add(new Trace(pos.immutable(), chunk.getBlockState(pos), mark, level.getGameTime(), level.getGameTime() + ticks));
		chunk.setAttached(SAVED, List.copyOf(next));
		BUSY.computeIfAbsent(level, l -> new HashMap<>()).putIfAbsent(chunk.getPos(), 0L);
		level.setBlock(pos, mark == Mark.PIT ? AIR : BLOCKS.get(mark).defaultBlockState(), QUIET);
		return true;
	}

	/** Lapisan tipis di tempat kosong itu. most = paling banyak bekas di satu chunk. */
	public static boolean lay(ServerPlayer player, BlockPos feet, Mark mark, int ticks, int most) {
		ServerLevel level = player.level();
		return isOpen(level.getBlockState(feet)) && level.mayInteract(player, feet) && put(level, feet, mark, ticks, most);
	}

	/**
	 * Ambil tanah di bawah tempat kosong itu. Hanya tanah alami, tidak pernah menembus ke gua atau menyentuh air, dan ditolak kalau ada mod pelindung
	 * wilayah yang melarang pemainnya menggali di sana. ticks 0 = permanen.
	 * @return banyaknya blok yang diambil
	 */
	public static int dig(ServerPlayer player, BlockPos feet, int depth, int ticks, int most) {
		ServerLevel level = player.level();
		BlockState plant = level.getBlockState(feet);
		if (!isOpen(plant) || !isKeepable(level, feet)) {
			return 0;
		}
		List<BlockPos> hole = new ArrayList<>();
		while (hole.size() < depth && isDiggable(player, level, feet.below(hole.size() + 1))) {
			hole.addFirst(feet.below(hole.size() + 1)); // yang paling dalam dulu, supaya terisi lagi dari bawah
		}
		if (hole.isEmpty()) {
			return 0;
		}
		if (ticks == 0) {
			hole.forEach(pos -> level.setBlock(pos, AIR, QUIET));
			level.setBlock(feet, AIR, QUIET);
			return hole.size();
		}
		if (traces(level.getChunkAt(feet)).size() + hole.size() >= most) {
			return 0;
		}
		for (int i = 0; i < hole.size(); i++) {
			put(level, hole.get(i), Mark.PIT, ticks - (hole.size() - 1 - i) * ticks / 8, most);
		}
		if (!plant.isAir()) {
			put(level, feet, Mark.PIT, ticks, most);
		}
		return hole.size();
	}

	private static boolean isKeepable(ServerLevel level, BlockPos pos) {
		return !isKept(level, pos) && !isKept(level, pos.below());
	}

	private static boolean isDiggable(ServerPlayer player, ServerLevel level, BlockPos pos) {
		BlockState state = level.getBlockState(pos), below = level.getBlockState(pos.below());
		if (!state.is(DIGGABLE) || state.hasBlockEntity() || !below.is(DIGGABLE) || isKept(level, pos)) {
			return false;
		}
		for (Direction side : Direction.Plane.HORIZONTAL) {
			BlockPos near = pos.relative(side);
			if (!level.isLoaded(near) || !level.getFluidState(near).isEmpty()) {
				return false;
			}
		}
		return level.mayInteract(player, pos) && PlayerBlockBreakEvents.BEFORE.invoker().beforeBlockBreak(level, player, pos, state, null);
	}

	/** Pohon kecil, kalau tempatnya lapang dan tidak ada makhluk di sana. @return banyaknya blok */
	public static int grow(ServerPlayer player, BlockPos feet, int ticks, int most) {
		ServerLevel level = player.level();
		RandomSource random = level.getRandom();
		int high = 4 + random.nextInt(2);
		if (!level.getEntitiesOfClass(LivingEntity.class, new AABB(feet).inflate(1.5, 0, 1.5).expandTowards(0, high + 1, 0)).isEmpty() || traces(level.getChunkAt(feet)).size() + 40 > most) {
			return 0;
		}
		for (int i = 0; i < high; i++) {
			if (!isOpen(level.getBlockState(feet.above(i))) || !level.mayInteract(player, feet.above(i))) {
				return 0;
			}
		}
		int count = 0;
		for (int i = 0; i < high; i++) {
			count += put(level, feet.above(i), Mark.TRUNK, ticks, most) ? 1 : 0;
		}
		for (int y = high - 2; y <= high; y++) {
			for (int x = -1; x <= 1; x++) {
				for (int z = -1; z <= 1; z++) {
					BlockPos at = feet.offset(x, y, z);
					boolean corner = x != 0 && z != 0;
					if (corner && (y == high || random.nextInt(3) == 0) || !level.isLoaded(at) || !level.getBlockState(at).isAir()) {
						continue;
					}
					count += put(level, at, Mark.CROWN, ticks - random.nextInt(Math.max(1, ticks / 6)), most) ? 1 : 0; // daunnya gugur sebelum batangnya
				}
			}
		}
		return count;
	}

	// Menghilang

	private static void tick(ServerLevel level) {
		Map<ChunkPos, Long> busy = BUSY.get(level);
		if (busy == null || busy.isEmpty()) {
			return;
		}
		long now = level.getGameTime();
		busy.replaceAll((pos, ready) -> level.shouldTickBlocksAt(pos.pack()) ? ready : now + SETTLE);
		busy.entrySet().removeIf(entry -> {
			LevelChunk chunk = level.getChunkSource().getChunkNow(entry.getKey().x(), entry.getKey().z());
			return chunk != null && entry.getValue() <= now && !fade(level, chunk);
		});
	}

	/** @return masih ada bekas yang tersisa */
	private static boolean fade(ServerLevel level, LevelChunk chunk) {
		long now = level.getGameTime();
		List<Trace> old = traces(chunk), left = new ArrayList<>(old.size());
		for (Trace trace : old) {
			BlockState state = chunk.getBlockState(trace.pos);
			if (!trace.mark.isAt(state)) {
				continue; // pemain sudah membangun atau membongkarnya
			}
			if (now < trace.end) {
				left.add(trace);
				if (trace.mark != Mark.PIT && state.getValue(TraceBlock.STAGE) != trace.stage(now)) {
					level.setBlock(trace.pos, state.setValue(TraceBlock.STAGE, trace.stage(now)), QUIET);
				}
			} else if (isBlocked(level, trace, left)) {
				left.add(trace);
			} else {
				level.setBlock(trace.pos, trace.old.canSurvive(level, trace.pos) ? trace.old : AIR, QUIET);
			}
		}
		if (left.isEmpty()) {
			chunk.removeAttached(SAVED);
		} else if (left.size() != old.size()) {
			chunk.setAttached(SAVED, List.copyOf(left));
		}
		return !left.isEmpty();
	}

	/** Tanah tidak kembali ke tempat yang sedang diisi makhluk, atau di atas lubang yang belum terisi. */
	private static boolean isBlocked(ServerLevel level, Trace trace, List<Trace> left) {
		return trace.mark == Mark.PIT && (!level.isUnobstructed(trace.old, trace.pos, CollisionContext.empty()) || left.stream().anyMatch(t -> t.mark == Mark.PIT && t.pos.equals(trace.pos.below())));
	}
}
