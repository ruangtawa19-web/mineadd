package com.mineadd.magic.fuse;

import com.mineadd.magic.trace.Mark;
import com.mineadd.magic.trace.Traces;
import com.mineadd.test.Cases;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Bekas jurus: dunia harus kembali persis seperti semula, dan yang penting tidak pernah tersentuh. */
public class ResidueTests {
	private static final int CHUNK = 400;

	private static boolean isTrace(BlockState state) {
		return BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath().startsWith("trace_");
	}

	private static List<BlockPos> around(BlockPos feet, int wide, int down, int up) {
		return BlockPos.betweenClosedStream(feet.offset(-wide, -down, -wide), feet.offset(wide, up, wide)).map(BlockPos::immutable).toList();
	}

	private static long count(ServerLevel level, BlockPos feet, Predicate<BlockState> wanted) {
		return around(feet, 10, 6, 9).stream().filter(p -> wanted.test(level.getBlockState(p))).count();
	}

	/** Tanah berumput setebal lima blok di udara. */
	private static void ground(ServerLevel level, BlockPos feet) {
		ChunkPos.rangeClosed(ChunkPos.containing(feet.offset(-11, 0, -11)), ChunkPos.containing(feet.offset(11, 0, 11))).forEach(c -> level.setChunkForced(c.x(), c.z(), true));
		for (BlockPos p : around(feet, 10, 5, 9)) {
			int y = p.getY() - feet.getY();
			Block block = y >= 0 ? Blocks.AIR : y == -1 ? Blocks.GRASS_BLOCK : y > -4 ? Blocks.DIRT : Blocks.STONE;
			level.setBlock(p, block.defaultBlockState(), 2);
		}
	}

	/** Wajib dilepas di akhir tes: selama ada pemain di dunia, monster yang jauh darinya langsung menghilang dan tes lain gagal. */
	private static ServerPlayer player(GameTestHelper helper, int high) {
		return CastTests.player(helper, high);
	}

	@GameTest
	public void marksFollowTheContents(GameTestHelper helper) {
		Map<String, Residue> main = Map.of("fire", Residue.FLAME, "water", Residue.FROST, "earth", Residue.PIT, "dark", Residue.SHADE, "wind+light", Residue.SCORCH, "water+water+earth", Residue.MUD,
				"water+earth+earth", Residue.TREE, "water+water+earth+earth+earth", Residue.TREE);
		main.forEach((id, mark) -> {
			Map<Residue, Float> marks = Residue.of(Thing.byId(id));
			helper.assertTrue(marks.containsKey(mark) && marks.values().stream().allMatch(w -> w <= marks.get(mark)), id + ": " + marks);
		});
		for (Thing thing : Thing.all(true)) {
			helper.assertTrue(Residue.of(thing).values().stream().allMatch(w -> w > 0 && w <= 4), thing.id() + ": " + Residue.of(thing));
		}
		helper.assertTrue(Residue.of(Thing.of(Atom.LIGHT)).isEmpty() && Residue.of(Thing.of(Atom.DASH)).isEmpty(), "cahaya atau lesat meninggalkan bekas");
		helper.succeed();
	}

	/** Jurus sungguhan: bekasnya muncul, tidak ada api vanilla, dan peti serta papan tidak tersentuh. */
	@GameTest(environment = Cases.BATCH + "residue_casts", maxTicks = 4000)
	public void castsLeaveMarksButNeverHarmBuildings(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		ServerPlayer player = player(helper, 170);
		BlockPos feet = player.blockPosition(), chest = feet.offset(4, -1, 0), planks = feet.offset(5, -1, 1);
		ground(level, feet);
		level.setBlock(chest, Blocks.CHEST.defaultBlockState(), 2);
		level.setBlock(planks, Blocks.OAK_PLANKS.defaultBlockState(), 2);
		var steps = helper.startSequence().thenWaitUntil(() -> Cases.active(helper, List.of(ChunkPos.containing(feet)).stream()));
		for (String id : List.of("fire/aoe", "water/area", "earth/aoe", "water+earth+earth/aoe", "wind+light/domain", "earth+earth+earth+earth+earth/ultimate")) {
			Cast cast = CastTests.cast(id);
			steps.thenExecute(() -> {
				int used = Residue.leave(player, cast, cast.essence(), Vec3.atBottomCenterOf(feet.offset(3, 0, 0)), 5, cast.isUltimate() ? 3 : 1, Residue.most(cast));
				helper.assertTrue(used <= Residue.most(cast), id + " terlalu banyak: " + used);
				helper.assertTrue(count(level, feet, b -> b.is(Blocks.FIRE) || !b.getFluidState().isEmpty()) == 0, id + " membuat api atau air sungguhan");
				helper.assertTrue(level.getBlockState(chest).is(Blocks.CHEST) && level.getBlockState(planks).is(Blocks.OAK_PLANKS), id + " merusak bangunan");
			}).thenExecuteAfter(1, () -> helper.assertTrue(id.contains("ultimate") ? count(level, feet, BlockState::isAir) > 21 * 21 * 10 + 60 : count(level, feet, ResidueTests::isTrace) > 5, id + " tidak berbekas: " + count(level, feet, ResidueTests::isTrace)));
		}
		steps.thenExecute(() -> helper.assertTrue(level.getEntitiesOfClass(ItemEntity.class, new AABB(feet).inflate(12)).isEmpty(), "ada benda jatuh")).thenExecute(player::discard).thenSucceed();
	}

	/** Kawah dan pohon berumur pendek; sesudahnya semua blok sama persis, kecuali yang dibangun pemain. */
	@GameTest(environment = Cases.BATCH + "residue_heals", maxTicks = 1200)
	public void groundComesBackExactly(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		ServerPlayer player = player(helper, 170);
		BlockPos feet = player.blockPosition(), grass = feet.offset(3, 0, 0), built = feet.offset(-3, -1, 0), wet = feet.offset(0, -1, 5), thin = feet.offset(0, 0, -5), tree = feet.offset(6, 0, 6), busy = feet.offset(3, 0, 3);
		ground(level, feet);
		level.setBlock(grass, Blocks.SHORT_GRASS.defaultBlockState(), 2);
		level.setBlock(wet, Blocks.WATER.defaultBlockState(), 2);
		level.setBlock(thin.below(2), Blocks.AIR.defaultBlockState(), 2);
		player.snapTo(feet.getX() - 8, feet.getY(), feet.getZ() - 8);
		Map<BlockPos, BlockState> before = new java.util.HashMap<>();
		around(feet, 10, 5, 9).forEach(p -> before.put(p, level.getBlockState(p)));
		Mob pig = CastTests.mob(level, EntityTypes.PIG, Vec3.atBottomCenterOf(busy), true);
		helper.startSequence().thenWaitUntil(() -> Cases.active(helper, List.of(ChunkPos.containing(feet)).stream())).thenExecute(() -> {
			helper.assertTrue(Traces.dig(player, grass, 3, 60, CHUNK) == 3 && level.getBlockState(grass).isAir() && level.getBlockState(grass.below(3)).isAir(), "kawah tidak terbentuk");
			helper.assertTrue(Traces.dig(player, built.above(), 1, 60, CHUNK) == 1 && Traces.dig(player, busy, 1, 60, CHUNK) == 1, "kawah kedua");
			helper.assertTrue(Traces.dig(player, wet.offset(1, 1, 0), 2, 60, CHUNK) == 0, "menggali di sebelah air");
			helper.assertTrue(Traces.dig(player, thin, 2, 60, CHUNK) == 0, "menembus ke rongga");
			helper.assertTrue(Traces.dig(player, grass, 1, 60, CHUNK) == 0, "menggali kawah yang sama dua kali");
			helper.assertTrue(Traces.grow(player, tree, 60, CHUNK) > 10 && isTrace(level.getBlockState(tree)), "pohon tidak tumbuh");
			helper.assertTrue(Traces.lay(player, feet, Mark.FLAME, 40, CHUNK) && !Traces.lay(player, feet, Mark.FROST, 40, CHUNK), "bekas bertumpuk");
			helper.assertTrue(!Traces.lay(player, feet.offset(1, 0, 1), Mark.FLAME, 40, 1), "batas per chunk dilewati");
			level.setBlock(built, Blocks.GOLD_BLOCK.defaultBlockState(), 3);
			pig.snapTo(busy.getX() + 0.5, busy.getY() - 1, busy.getZ() + 0.5);
			level.destroyBlock(tree.above(), true);
		}).thenExecuteAfter(100, () -> {
			helper.assertTrue(level.getBlockState(busy.below()).isAir(), "tanah kembali menimpa makhluk");
			pig.discard();
		}).thenExecuteAfter(12, () -> {
			before.put(built, Blocks.GOLD_BLOCK.defaultBlockState());
			before.forEach((pos, state) -> helper.assertTrue(level.getBlockState(pos) == state, pos.subtract(feet) + " jadi " + level.getBlockState(pos) + ", seharusnya " + state));
			helper.assertTrue(level.getEntitiesOfClass(ItemEntity.class, new AABB(feet).inflate(12)).isEmpty(), "pohon sihir menjatuhkan benda");
		}).thenExecute(player::discard).thenSucceed();
	}

	/** Waktunya habis selagi chunknya tersimpan di disk. */
	@GameTest(environment = Cases.BATCH + "residue_saved", maxTicks = 40000)
	public void marksSurviveUnloading(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		ServerPlayer player = player(helper, 170);
		BlockPos feet = new BlockPos(player.getBlockX() + 3208, 200, player.getBlockZ() + 8);
		ChunkPos chunk = ChunkPos.containing(feet);
		level.setChunkForced(chunk.x(), chunk.z(), true);
		helper.startSequence().thenWaitUntil(() -> Cases.active(helper, List.of(chunk).stream())).thenExecute(() -> {
			for (int y = 1; y < 5; y++) {
				level.setBlock(feet.below(y), Blocks.STONE.defaultBlockState(), 2);
			}
			Traces.dig(player, feet, 2, 200, CHUNK);
			level.setBlock(feet.offset(4, -1, 0), Blocks.STONE.defaultBlockState(), 2);
			helper.assertTrue(Traces.lay(player, feet.offset(4, 0, 0), Mark.FLAME, 200, CHUNK), "api tidak terpasang");
		}).thenWaitUntil(() -> Cases.await(helper, level.getBrightness(LightLayer.BLOCK, feet.offset(4, 0, 0)) == 11, "api tidak bercahaya")).thenExecute(() -> {
			helper.assertTrue(level.getBlockState(feet.below()).isAir(), "kawah tidak terbentuk");
			level.setChunkForced(chunk.x(), chunk.z(), false);
		}).thenWaitUntil(() -> Cases.await(helper, level.getChunkSource().getChunkNow(chunk.x(), chunk.z()) == null, "chunk belum dilepas")).thenIdle(220)
				.thenExecute(() -> level.setChunkForced(chunk.x(), chunk.z(), true)).thenWaitUntil(() -> Cases.active(helper, List.of(chunk).stream()))
				.thenExecuteAfter(55, () -> helper.assertTrue(level.getBlockState(feet.below()).is(Blocks.STONE) && level.getBlockState(feet.below(2)).is(Blocks.STONE), "tanah tidak kembali: " + level.getBlockState(feet.below())))
				.thenWaitUntil(() -> Cases.await(helper, level.getBrightness(LightLayer.BLOCK, feet.offset(4, 0, 0)) == 0, "cahaya api tertinggal " + level.getBrightness(LightLayer.BLOCK, feet.offset(4, 0, 0)) + " di " + level.getBlockState(feet.offset(4, 0, 0))))
				.thenExecute(player::discard).thenSucceed();
	}

	/** Di dungeon hanya lapisan tipis, walau jurusnya bisa membuat kawah permanen dan hutan. */
	@GameTest(environment = Cases.BATCH + "residue_dungeon", maxTicks = 4000)
	public void dungeonsKeepTheirShape(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		ServerPlayer player = player(helper, 170);
		BlockPos feet = player.blockPosition();
		ground(level, feet);
		for (String id : List.of("earth+earth+earth+earth+earth/ultimate", "water+water+earth+earth+earth/ultimate")) {
			Cast cast = CastTests.cast(id);
			helper.assertTrue(Residue.leave(player, cast, cast.essence(), Vec3.atBottomCenterOf(feet), 6, 3, 200, true) > 5, id + " tidak berbekas");
		}
		for (BlockPos p : around(feet, 10, 5, 9)) {
			BlockState state = level.getBlockState(p);
			helper.assertTrue(p.getY() < feet.getY() ? !state.isAir() : p.getY() == feet.getY() ? state.isAir() || isTrace(state) : state.isAir(), "medan dungeon berubah di " + p.subtract(feet) + ": " + state);
		}
		player.discard();
		helper.succeed();
	}
}
