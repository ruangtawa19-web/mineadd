package com.mineadd.metal;

import com.mineadd.test.Cases;
import com.mineadd.test.Rig;
import com.mineadd.Mineadd;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Consumer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

/** Mencari dan menghitung bijih langka di dunia biasa, lalu memotret bijih, tungku, dan alatnya: models/alat/logam.sh. Aktif hanya dengan -Dmineadd.autopilot=logam. */
public class MetalTour implements ClientModInitializer {
	private static final int RADIUS = 3; // 7x7 chunk tiap tempat
	private static final BlockPos ROOM = new BlockPos(0, 220, 0);
	private final Deque<Runnable> steps = new ArrayDeque<>();
	private int wait = 40, total;
	private boolean planned;
	private volatile boolean busy, failed;

	@Override
	public void onInitializeClient() {
		if ("logam".equals(System.getProperty("mineadd.autopilot"))) {
			ClientTickEvents.END_CLIENT_TICK.register(this::tick);
		}
	}

	private void tick(Minecraft mc) {
		if (busy) {
			return;
		}
		if (++total > 20 * 200) {
			Mineadd.LOG.error("[logam] GAGAL: waktu habis");
			Runtime.getRuntime().halt(1);
		}
		if (wait-- > 0 || mc.gui.overlay() != null) {
			return;
		}
		wait = 0;
		if (mc.level == null) {
			if (mc.gui.screen() instanceof TitleScreen) {
				mc.options.pauseOnLostFocus = false;
				mc.options.renderDistance().set(4);
				Rig.off(GameRules.ADVANCE_TIME, GameRules.SPAWN_MOBS);
				mc.createWorldOpenFlows().createFreshLevel("logam", new LevelSettings("logam", GameType.CREATIVE, new LevelSettings.DifficultySettings(Difficulty.PEACEFUL, false, false), true, WorldDataConfiguration.DEFAULT),
						new WorldOptions(20261225, true, false), access -> access.lookupOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.NORMAL).value().createWorldDimensions(), mc.gui.screen());
				wait = 40;
			}
			return;
		}
		if (!planned) {
			planned = true;
			plan(mc);
		}
		steps.poll().run();
	}

	/** LOGAM_SAJA=solarite,viridium: hanya menghitung logam itu, tanpa memotret sisanya. */
	private static final String ONLY = System.getenv("LOGAM_SAJA");

	private void plan(Minecraft mc) {
		for (Metal metal : Metal.values()) {
			if (metal != Metal.MYTHRIL && (ONLY == null || ONLY.contains(metal.id))) {
				add(100, () -> server(mc, p -> find(p, metal)));
				add(1, () -> Rig.hide(true));
				add(2, () -> shot(mc, "bijih-" + metal.id));
				add(1, () -> Rig.hide(false));
			}
		}
		if (ONLY != null) {
			add(1, mc::stop);
			return;
		}
		// Mitril di dinding dungeon, dekat titik masuk dua lantai
		for (int floor : new int[] {31, 81}) {
			add(60, () -> server(mc, p -> p.level().getServer().getCommands().performPrefixedCommand(p.createCommandSourceStack().withPermission(net.minecraft.server.permissions.LevelBasedPermissionSet.GAMEMASTER), "jurang " + floor)));
			add(80, () -> server(mc, p -> mythril(p, floor)));
			add(1, () -> Rig.hide(true));
			add(2, () -> shot(mc, "bijih-mythril-" + floor));
			add(1, () -> Rig.hide(false));
		}
		// Ruang pamer: tungku padam dan menyala, semua blok bijih, lalu layarnya
		add(200, () -> server(mc, MetalTour::room));
		add(1, () -> shot(mc, "ruang"));
		add(30, () -> server(mc, p -> {
			p.teleportTo(p.level(), ROOM.getX() + 0.5, ROOM.getY() + 1.3, ROOM.getZ() + 4.1, java.util.Set.of(), 0, 40, true);
		}));
		add(1, () -> shot(mc, "tungku"));
		add(130, () -> server(mc, p -> {
			p.setGameMode(GameType.SURVIVAL);
			p.getInventory().clearContent();
			p.getInventory().setItem(9, new ItemStack(Items.IRON_INGOT, 5));
			p.getInventory().setItem(10, new ItemStack(Metals.RAW.get(Metal.GLACIUM), 4));
			p.openMenu((SmelterBlockEntity) p.level().getBlockEntity(ROOM.offset(1, 1, 6)));
		}));
		add(5, () -> shot(mc, "layar"));
		add(5, () -> mc.player.closeContainer());
		add(10, () -> server(mc, p -> {
			for (int i = 0; i < 36; i++) {
				p.getInventory().setItem(i, i < Metals.items().size() ? new ItemStack(Metals.items().get(i)) : ItemStack.EMPTY);
			}
		}));
		add(20, () -> mc.gui.setScreen(new InventoryScreen(mc.player)));
		add(5, () -> shot(mc, "tas"));
		add(5, () -> mc.player.closeContainer());
		add(10, () -> server(mc, p -> {
			p.getInventory().clearContent();
			p.teleportTo(p.level(), ROOM.getX() + 0.5, ROOM.getY() + 1, ROOM.getZ() + 2.5, java.util.Set.of(), 0, 5, true);
		}));
		for (Metal metal : Metal.values()) {
			for (var tools : java.util.List.of(Metals.PICKAXES, Metals.SWORDS)) {
				add(22, () -> server(mc, p -> p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(tools.get(metal)))));
				add(1, () -> shot(mc, "mata-" + metal.ordinal() + (tools == Metals.PICKAXES ? "a" : "b")));
			}
		}
		add(20, () -> {
			if (failed) {
				Mineadd.LOG.error("[logam] GAGAL");
				Runtime.getRuntime().halt(1);
			}
			Mineadd.LOG.info("[logam] SEMUA LANGKAH LULUS");
			mc.stop();
		});
	}

	/** Menghitung bijih di sekitar bioma terdekat, memastikan tidak ada yang di luar bioma itu, lalu membuka batu di depan salah satunya. */
	private void find(ServerPlayer p, Metal metal) {
		ServerLevel level = p.level().getServer().overworld();
		TagKey<net.minecraft.world.level.biome.Biome> home = TagKey.create(Registries.BIOME, Mineadd.id("ore/" + metal.id));
		var found = level.findClosestBiome3d(b -> b.is(home), new BlockPos(0, 40, 0), 12800, 32, 32);
		if (found == null) {
			Mineadd.LOG.error("[logam] {}: bioma tidak ditemukan", metal.id);
			failed = true;
			return;
		}
		ChunkPos mid = ChunkPos.containing(found.getFirst());
		int ore = 0, stray = 0, chunks = 0;
		Map<Integer, Integer> heights = new TreeMap<>();
		Map<String, Integer> biomes = new TreeMap<>();
		BlockPos best = null;
		for (int cx = mid.x() - RADIUS; cx <= mid.x() + RADIUS; cx++) {
			for (int cz = mid.z() - RADIUS; cz <= mid.z() + RADIUS; cz++) {
				var chunk = level.getChunk(cx, cz);
				boolean inside = false;
				for (BlockPos at : BlockPos.betweenClosed(cx << 4, level.getMinY(), cz << 4, (cx << 4) + 15, Math.min(level.getMaxY(), 256), (cz << 4) + 15)) {
					if ((at.getX() & 3) == 0 && (at.getY() & 7) == 0 && (at.getZ() & 3) == 0) {
						var biome = chunk.getBiome(at.getX(), at.getY(), at.getZ());
						inside |= biome.is(home);
						biomes.merge(Math.floorDiv(at.getY(), 32) * 32 + " " + biome.getRegisteredName().replace("minecraft:", ""), 1, Integer::sum);
					}
					BlockState state = chunk.getBlockState(at);
					var id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
					if (!id.getNamespace().equals(Mineadd.ID) || !id.getPath().endsWith("_ore")) {
						continue;
					}
					biomes.merge("bijih " + id.getPath().replace("deepslate_", ""), 1, Integer::sum);
					if (!id.getPath().contains(metal.id)) {
						continue; // bijih lain dari bioma tetangga
					}
					ore++;
					heights.merge(Math.floorDiv(at.getY(), 32) * 32, 1, Integer::sum);
					// Urat bisa melewati batas bioma beberapa blok, lebih dari itu berarti salah tempat
					boolean near = false;
					for (BlockPos b : BlockPos.betweenClosed(at.offset(-8, -8, -8), at.offset(8, 8, 8))) {
						if ((b.getX() & 3) == 0 && (b.getY() & 3) == 0 && (b.getZ() & 3) == 0 && level.getUncachedBiome(b.getX(), b.getY(), b.getZ()).is(home)) {
							near = true;
							break;
						}
					}
					stray += near ? 0 : 1;
					if (best == null || at.distSqr(found.getFirst()) < best.distSqr(found.getFirst())) {
						best = at.immutable();
					}
				}
				chunks += inside ? 1 : 0;
			}
		}
		if (ONLY != null) {
			Mineadd.LOG.info("[logam] {}: bioma per ketinggian {}", metal.id, biomes);
		}
		Mineadd.LOG.info("[logam] {}: bioma di {} ({} blok dari awal), {} blok bijih di {} chunk yang berisi biomanya = {} per chunk, di luar bioma {}, ketinggian {}", metal.id, found.getFirst().toShortString(),
				Math.round(Math.sqrt(found.getFirst().distSqr(BlockPos.ZERO))), ore, chunks, chunks == 0 ? 0 : Math.round(10f * ore / chunks) / 10f, stray, heights);
		if (best == null || stray > 0) {
			failed = true;
			return;
		}
		for (BlockPos at : BlockPos.betweenClosed(best.offset(-3, -2, -5), best.offset(3, 2, 0))) {
			if (!BuiltInRegistries.BLOCK.getKey(level.getBlockState(at).getBlock()).getNamespace().equals(Mineadd.ID)) {
				level.setBlock(at, Blocks.AIR.defaultBlockState(), 2);
			}
		}
		p.setGameMode(GameType.SPECTATOR);
		p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 9000, 0, false, false));
		Cases.time(level, 6000);
		p.teleportTo(level, best.getX() + 0.5, best.getY() - 0.9, best.getZ() - 3.2, java.util.Set.of(), 0, 0, true);
	}

	/** Mitril terdekat dari titik masuk lantai, dilihat dari ruang kosong di depannya. */
	private void mythril(ServerPlayer p, int floor) {
		ServerLevel level = p.level();
		ChunkPos mid = p.chunkPosition();
		int ore = 0, chunks = 0;
		BlockPos best = null;
		Direction out = null;
		for (int cx = mid.x() - 7; cx <= mid.x() + 7; cx++) {
			for (int cz = mid.z() - 7; cz <= mid.z() + 7; cz++) {
				var chunk = level.getChunk(cx, cz);
				chunks++;
				for (BlockPos at : BlockPos.betweenClosed(cx << 4, level.getMinY(), cz << 4, (cx << 4) + 15, level.getMaxY(), (cz << 4) + 15)) {
					if (chunk.getBlockState(at).is(Metals.MYTHRIL_ORE)) {
						ore++;
						for (Direction side : Direction.Plane.HORIZONTAL) {
							BlockPos front = at.relative(side);
							if (level.getBlockState(front).isAir() && level.getBlockState(front.relative(side)).isAir() && (best == null || at.distSqr(p.blockPosition()) < best.distSqr(p.blockPosition()))) {
								best = at.immutable();
								out = side;
							}
						}
					}
				}
			}
		}
		Mineadd.LOG.info("[logam] mythril: lantai {}, {} blok di {} chunk sekitar titik masuk", floor, ore, chunks);
		if (best == null) {
			return; // jarang: bisa saja tidak ada di sekitar titik masuk
		}
		p.setGameMode(GameType.SPECTATOR);
		BlockPos eye = best.relative(out, level.getBlockState(best.relative(out, 3)).isAir() ? 3 : 2);
		p.teleportTo(level, eye.getX() + 0.5, eye.getY() - 0.9, eye.getZ() + 0.5, java.util.Set.of(), out.getOpposite().toYRot(), 0, true);
	}

	private static void room(ServerPlayer p) {
		ServerLevel level = p.level().getServer().overworld();
		for (BlockPos at : BlockPos.betweenClosed(ROOM.offset(-8, 0, -4), ROOM.offset(8, 0, 9))) {
			level.setBlockAndUpdate(at, Blocks.POLISHED_ANDESITE.defaultBlockState());
		}
		for (int i = 0; i < Metals.ores().size(); i++) {
			level.setBlockAndUpdate(ROOM.offset(4 - i % 5 * 2, 1 + i / 5 * 2, 8), Metals.ores().get(i).defaultBlockState());
		}
		for (MythrilOreBlock.Rock rock : MythrilOreBlock.Rock.values()) {
			level.setBlockAndUpdate(ROOM.offset(3 - rock.ordinal(), 5, 8), Metals.MYTHRIL_ORE.defaultBlockState().setValue(MythrilOreBlock.ROCK, rock));
		}
		for (int i = 0; i < 2; i++) {
			BlockPos at = ROOM.offset(1 - i * 2, 1, 6);
			level.setBlockAndUpdate(at, Metals.SMELTER.defaultBlockState().setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH));
			if (i == 0 && level.getBlockEntity(at) instanceof SmelterBlockEntity smelter) {
				smelter.setItem(SmelterBlockEntity.METAL, new ItemStack(Metals.IRON_BLOOM, 40));
				smelter.setItem(SmelterBlockEntity.MIX, new ItemStack(Items.COAL, 20));
				smelter.setItem(SmelterBlockEntity.FUEL, new ItemStack(Items.COAL, 9));
			}
		}
		p.removeAllEffects();
		p.setGameMode(GameType.CREATIVE);
		p.teleportTo(level, ROOM.getX() + 0.5, ROOM.getY() + 1.2, ROOM.getZ() + 0.5, java.util.Set.of(), 0, 2, true);
	}

	private void add(int after, Runnable step) {
		steps.add(() -> {
			step.run();
			wait = after;
		});
	}

	private void server(Minecraft mc, Consumer<ServerPlayer> action) {
		var server = mc.getSingleplayerServer();
		busy = true;
		server.execute(() -> {
			try {
				action.accept(server.getPlayerList().getPlayer(mc.player.getUUID()));
			} catch (Exception e) {
				Mineadd.LOG.error("[logam] GAGAL", e);
				failed = true;
			}
			busy = false;
		});
	}

	private static void shot(Minecraft mc, String name) {
		mc.gui.toastManager().clear();
		Screenshot.grab(mc.gameDirectory, name + ".png", mc.gameRenderer.mainRenderTarget(), 1, text -> Mineadd.LOG.info("[logam] foto {}", name));
	}
}
