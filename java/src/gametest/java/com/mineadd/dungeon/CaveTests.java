package com.mineadd.dungeon;

import com.mineadd.Balance;
import com.mineadd.entity.CompanionEntity;
import com.mineadd.registry.ModBlocks;
import com.mineadd.registry.ModEntities;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

/** Bentuk gua dan monster yang lahir dari dinding. Server tes tidak punya dimensi dungeon, jadi dibangun dari dasar Overworld, jauh dari tes lain. */
public class CaveTests implements FabricGameTest {
	private static final BlockPos ORIGIN = new BlockPos(-800, -60, -800);
	private static final int[] FIGHTS = {0, 1, 2, 3, 5, 6, 7};

	/** Denahnya sendiri menolak bentuk yang tidak bisa dilewati, jadi yang diuji: selalu ketemu, cukup panjang, dan ujungnya bersambung. */
	@GameTest(template = EMPTY_STRUCTURE, batch = "cave_shape", timeoutTicks = 4000)
	public void everyFloorIsConnected(GameTestHelper helper) {
		long begin = System.currentTimeMillis();
		for (long seed = 1; seed <= 20; seed++) {
			List<FloorPlan> all = new DungeonFloors(ORIGIN, seed * 9871, 0).await();
			helper.assertTrue(all.size() == DungeonFloors.COUNT, "jumlah lantai " + all.size());
			for (int i = 0; i < all.size(); i++) {
				FloorPlan plan = all.get(i);
				helper.assertTrue(i == DungeonFloors.SAFE || plan.routeLength() > 100, "lantai " + (i + 1) + " terlalu pendek: " + plan.routeLength());
				helper.assertTrue(i == DungeonFloors.SAFE == plan.nests.isEmpty(), "sarang di lantai " + (i + 1) + ": " + plan.nests.size());
				if (i > 0) {
					FloorPlan.Path slope = all.get(i - 1).exit;
					helper.assertTrue(plan.start.getX() == (int) slope.x()[slope.last()] && plan.start.getZ() == (int) slope.z()[slope.last()], "lereng ke lantai " + (i + 1) + " meleset");
				}
			}
		}
		com.mineadd.Mineadd.LOG.info("[gua] 20 dungeon dibentuk dalam {} ms", System.currentTimeMillis() - begin);
		helper.succeed();
	}

	/** Bangun semuanya, lahirkan monster dari dinding, dan pastikan dindingnya menutup lagi. */
	@GameTest(template = EMPTY_STRUCTURE, batch = "cave_births", timeoutTicks = 40000)
	public void wallsGiveBirthThenHeal(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		DungeonRun run = new DungeonRun(ORIGIN);
		run.beginFromTop(level);
		List<Mob> born = new ArrayList<>();
		long[] slowest = {0, 0, 0};
		helper.startSequence()
				.thenWaitUntil(() -> {
					long from = System.nanoTime();
					run.tick(level, List.of());
					slowest[0] = Math.max(slowest[0], System.nanoTime() - from);
					slowest[1]++;
					helper.assertTrue(run.phase() == DungeonRun.Phase.EXPLORE && run.floors().built() == DungeonFloors.COUNT, "gua belum jadi");
				})
				.thenExecute(() -> {
					com.mineadd.Mineadd.LOG.info("[gua] terpasang dalam {} tick, tick terlama {} ms", slowest[1], slowest[0] / 1_000_000);
					DungeonFloors floors = run.floors();
					helper.assertTrue(level.getBlockState(ORIGIN.offset(0, 1, 0)).isAir(), "dinding aula harus terbuka ke gua");
					helper.assertTrue(run.companion(level, ModEntities.ARIA) != null, "Aria harus menunggu di pintu masuk");
					int chests = 0;
					for (int i = 0; i < DungeonFloors.COUNT; i++) {
						for (BlockPos chest : floors.await().get(i).chests) {
							chests++;
							helper.assertTrue(level.getBlockState(floors.world(i, chest)).is(ModBlocks.TREASURE_CHEST), "peti hilang di lantai " + (i + 1));
						}
					}
					helper.assertTrue(chests >= 8, "peti hanya " + chests);
					// Dibuang lagi sebelum langkah ini selesai: pemain tiruan yang tertinggal membuat mob tes lain hilang karena kejauhan
					ServerPlayer player = helper.makeMockServerPlayerInLevel();
					for (int floor : FIGHTS) {
						Vec3 at = floors.start(floor);
						player.moveTo(at.x, at.y, at.z, 0, 0);
						helper.assertTrue(floors.floorAt(at) == floor, "lantai " + floor + " terbaca " + floors.floorAt(at));
						helper.assertTrue(floors.crack(level, player, floor, Balance.NEST_GROUP) == Balance.NEST_GROUP, "dinding untuk lahir tidak ketemu di lantai " + (floor + 1));
					}
					Vec3 deep = Vec3.atBottomCenterOf(floors.world(3, floors.await().get(3).chests.getFirst()));
					player.moveTo(deep.x, deep.y, deep.z, 0, 0);
					run.fall(level, player);
					helper.assertTrue(player.position().distanceTo(floors.start(3)) < 1, "yang tumbang di lantai 4 harus bangkit di awal lantai 4, bukan di " + player.position());
					player.discard();
					level.getEntitiesOfClass(CompanionEntity.class, net.minecraft.world.phys.AABB.ofSize(floors.start(0), 80, 60, 80)).forEach(CompanionEntity::discard);
				})
				.thenExecuteFor(Balance.BIRTH_CRACK + 2, () -> run.floors().tick(level, List.of(), 18, (type, at) -> {
					var mob = type.create(level);
					mob.moveTo(at);
					born.add(mob);
					mob.setPersistenceRequired(); // seperti di permainan; tanpa ini monster jauh dari pemain langsung hilang
					level.addFreshEntity(mob);
					return mob;
				}))
				.thenExecute(() -> {
					for (Mob mob : born) {
						helper.assertFalse(mob.isInWall(), mob.getType() + " lahir terjepit batu di " + mob.blockPosition());
						mob.discard();
					}
					helper.assertTrue(born.size() == FIGHTS.length * Balance.NEST_GROUP, "lahir " + born.size());
				})
				.thenWaitUntil(() -> {
					run.floors().tick(level, List.of(), 0, (type, at) -> null);
					helper.assertTrue(run.floors().cracking() == 0, "lubang belum menutup");
				})
				.thenExecute(() -> run.stop(level))
				.thenSucceed();
	}
}
