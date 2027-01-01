package com.mineadd.dungeon;

import com.mineadd.Balance;
import com.mineadd.entity.AriaEntity;
import com.mineadd.entity.CompanionEntity;
import com.mineadd.hydra.MapGrid;
import com.mineadd.registry.ModBlocks;
import com.mineadd.registry.ModEntities;
import com.mineadd.showcase.Showcase;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.locks.LockSupport;
import java.util.function.ToIntFunction;
import java.util.stream.IntStream;
import java.util.stream.LongStream;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Bentuk gua dan monster yang lahir dari dinding. Server tes tidak punya dimensi dungeon, jadi dibangun dari dasar Overworld, jauh dari tes lain. */
public class CaveTests implements FabricGameTest {
	private static final BlockPos ORIGIN = new BlockPos(-800, -60, -800);
	private static final int[] FIGHTS = {0, 1, 2, 3, 5, 6, 7};

	/** Denahnya sendiri menolak bentuk yang tidak bisa dilewati, jadi yang diuji: selalu ketemu, cukup panjang, dan ujungnya bersambung. */
	@GameTest(template = EMPTY_STRUCTURE, batch = "cave_start", timeoutTicks = 4000)
	public void everyStartIsStandable(GameTestHelper helper) {
		List<String> bad = LongStream.rangeClosed(1, 24).boxed().flatMap(seed -> {
			DungeonFloors floors = new DungeonFloors(ORIGIN, seed * 7717, 0);
			List<FloorPlan> all = floors.await();
			return IntStream.range(0, all.size()).filter(i -> {
				BlockPos at = floors.local(i, BlockPos.containing(floors.start(i)));
				FloorPlan plan = all.get(i);
				return !plan.isFree(at.getX(), at.getY(), at.getZ()) || !plan.blockAt(at.getX(), at.getY() - 1, at.getZ()).isSolidRender(helper.getLevel(), BlockPos.ZERO);
			}).mapToObj(i -> seed + ":" + (i + 1));
		}).toList();
		helper.assertTrue(bad.isEmpty(), bad.size() + " dari 192 titik mulai tidak bisa diinjak (angka acak:lantai): " + bad);
		helper.succeed();
	}

	/** Penunjuk arah di peta gua selalu menemukan jalan dari tempat datang ke jalan turun atau pintu aula. */
	@GameTest(template = EMPTY_STRUCTURE, batch = "cave_map", timeoutTicks = 4000)
	public void caveMapsShowTheWay(GameTestHelper helper) {
		List<String> bad = LongStream.rangeClosed(1, 24).boxed().flatMap(seed -> {
			List<FloorPlan> all = new DungeonFloors(ORIGIN, seed * 5557, 0).await();
			return IntStream.range(0, all.size()).mapToObj(i -> {
				FloorPlan plan = all.get(i);
				MapGrid grid = CaveMaps.grid(plan);
				int half = FloorPlan.SIZE / 2;
				BlockPos goal = CaveMaps.goal(plan);
				int[] far = grid.distances(goal.getX() - half, goal.getZ() - half);
				int at = grid.nearest(plan.arrival.getX() - half, plan.arrival.getZ() - half);
				if (at < 0 || far[at] < 0) {
					return seed + ":" + (i + 1) + " buntu";
				}
				int end = grid.nearest(goal.getX() - half, goal.getZ() - half);
				return Math.hypot(grid.local(end % grid.width) + half - goal.getX(), grid.local(end / grid.width) + half - goal.getZ()) > 9 ? seed + ":" + (i + 1) + " tujuannya meleset" : null;
			}).filter(Objects::nonNull);
		}).toList();
		helper.assertTrue(bad.isEmpty(), bad.size() + " dari 192 peta gua salah (angka acak:lantai): " + bad);
		helper.succeed();
	}

	/** Berjalan kaki dari pintu masuk lantai 1 sampai lantai 8 di blok yang benar-benar dipasang, termasuk sambungan di tengah lereng. */
	@GameTest(template = EMPTY_STRUCTURE, batch = "cave_walk", timeoutTicks = 4000)
	public void everyFloorLeadsToTheNext(GameTestHelper helper) {
		List<String> bad = LongStream.rangeClosed(1, 12).boxed().flatMap(seed -> {
			DungeonFloors floors = new DungeonFloors(BlockPos.ZERO, seed * 6133, 0);
			List<FloorPlan> all = floors.await();
			return IntStream.range(0, all.size() - 1).filter(i -> !walks(helper, floors, all, i)).mapToObj(i -> seed + ":" + (i + 1));
		}).toList();
		helper.assertTrue(bad.isEmpty(), bad.size() + " dari 84 jalan turun putus (angka acak:lantai): " + bad);
		helper.succeed();
	}

	/** Langkah pemain biasa: naik satu blok dengan melompat, turun paling banyak tiga blok, dan ruang setinggi dua blok. */
	private static boolean walks(GameTestHelper helper, DungeonFloors floors, List<FloorPlan> all, int floor) {
		BlockPos goal = BlockPos.containing(floors.start(floor + 1)), from = BlockPos.containing(floors.start(floor));
		Deque<BlockPos> next = new ArrayDeque<>(List.of(from));
		Set<BlockPos> seen = new HashSet<>(next);
		while (!next.isEmpty()) {
			BlockPos at = next.poll();
			if (at.equals(goal)) {
				return true;
			}
			for (Direction d : Direction.Plane.HORIZONTAL) {
				for (int step = 1; step >= -3; step--) {
					BlockPos to = at.relative(d).above(step);
					boolean clear = !solid(helper, floors, all, to) && !solid(helper, floors, all, to.above()) && (step < 1 || !solid(helper, floors, all, at.above(2)));
					for (int y = to.getY() + 2; y <= at.getY() + 1; y++) {
						clear &= !solid(helper, floors, all, to.atY(y));
					}
					if (clear && solid(helper, floors, all, to.below())) {
						if (seen.add(to)) {
							next.add(to);
						}
						break;
					}
				}
			}
		}
		return false;
	}

	private static boolean solid(GameTestHelper helper, DungeonFloors floors, List<FloorPlan> all, BlockPos world) {
		for (int i = 0; i < all.size(); i++) {
			BlockPos p = floors.local(i, world);
			if (p.getY() >= FloorPlan.BOTTOM && p.getY() < FloorPlan.BOTTOM + all.get(i).height) {
				boolean inside = p.getX() >= 0 && p.getX() < FloorPlan.SIZE && p.getZ() >= 0 && p.getZ() < FloorPlan.SIZE;
				return inside && !all.get(i).blockAt(p.getX(), p.getY(), p.getZ()).getCollisionShape(helper.getLevel(), BlockPos.ZERO).isEmpty();
			}
		}
		return false;
	}

	@GameTest(template = EMPTY_STRUCTURE, batch = "cave_shape", timeoutTicks = 4000)
	public void everyFloorIsConnected(GameTestHelper helper) {
		long begin = System.currentTimeMillis();
		for (long seed = 1; seed <= 12; seed++) {
			List<FloorPlan> all = new DungeonFloors(ORIGIN, seed * 9871, 0).await();
			helper.assertTrue(all.size() == DungeonFloors.COUNT, "jumlah lantai " + all.size());
			for (int i = 0; i < all.size(); i++) {
				FloorPlan plan = all.get(i);
				helper.assertTrue(i == DungeonFloors.SAFE || plan.routeLength() > 180, "lantai " + (i + 1) + " terlalu pendek: " + plan.routeLength());
				helper.assertTrue(i == DungeonFloors.SAFE == plan.nests.isEmpty(), "sarang di lantai " + (i + 1) + ": " + plan.nests.size());
				for (BlockPos p : BlockPos.betweenClosed(0, FloorPlan.BOTTOM, 0, FloorPlan.SIZE - 1, FloorPlan.BOTTOM + plan.height - 1, FloorPlan.SIZE - 1)) {
					if (!plan.blockAt(p.getX(), p.getY(), p.getZ()).is(Blocks.WATER)) {
						continue;
					}
					for (Direction d : Direction.values()) {
						BlockPos q = p.relative(d);
						BlockState side = plan.blockAt(q.getX(), q.getY(), q.getZ());
						helper.assertTrue(d == Direction.UP || side.is(Blocks.WATER) || side.isSolidRender(helper.getLevel(), BlockPos.ZERO), "air bocor di lantai " + (i + 1) + ", " + p.toShortString() + " ke " + d);
					}
				}
				if (i > 0) {
					FloorPlan.Path slope = all.get(i - 1).exit;
					helper.assertTrue(plan.start.getX() == (int) slope.x()[slope.last()] && plan.start.getZ() == (int) slope.z()[slope.last()], "lereng ke lantai " + (i + 1) + " meleset");
				}
			}
		}
		com.mineadd.Mineadd.LOG.info("[gua] 12 dungeon dibentuk dalam {} ms", System.currentTimeMillis() - begin);
		helper.succeed();
	}

	/** Bangun semuanya, lahirkan monster dari dinding sampai dindingnya menutup lagi, lalu lewati batu pulang, simpan-buka, aula, dan arena. */
	@GameTest(template = EMPTY_STRUCTURE, batch = "cave_births", timeoutTicks = 40000)
	public void wholeDescentWorks(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		DungeonRun run = new DungeonRun(ORIGIN);
		run.beginFromTop(level);
		run.floors().await(); // tick tes berjalan tanpa jeda, jadi denah yang dihitung di belakang layar bisa kalah cepat dari batas waktunya
		List<Mob> born = new ArrayList<>();
		ServerPlayer[] walker = {null};
		long[] slowest = {0, 0, 0};
		int[] expected = {0};
		helper.startSequence()
				.thenWaitUntil(() -> {
					long from = System.nanoTime();
					run.tick(level, List.of());
					slowest[0] = Math.max(slowest[0], System.nanoTime() - from);
					slowest[1]++;
					if (run.floors().built() == DungeonFloors.COUNT) {
						// Tick tes tidak berjeda: tanpa ini puluhan ribu tick lewat sebelum isi chunk selesai dibaca dari disk
						LockSupport.parkNanos(2_000_000);
					}
					helper.assertTrue(run.phase() == DungeonRun.Phase.EXPLORE && run.floors().built() == DungeonFloors.COUNT, "gua belum jadi: " + run.phase() + ", lantai " + run.floors().built() + ", tick " + slowest[1] + ", adegan " + Showcase.isRunning(level));
				})
				.thenExecute(() -> {
					com.mineadd.Mineadd.LOG.info("[gua] terpasang dalam {} tick, tick terlama {} ms", slowest[1], slowest[0] / 1_000_000);
					DungeonFloors floors = run.floors();
					helper.assertTrue(level.getBlockState(ORIGIN.offset(0, 1, 0)).isAir(), "dinding aula harus terbuka ke gua");
					helper.assertTrue(run.companion(level, ModEntities.ARIA) != null, "Aria harus menunggu di pintu masuk");
					List<String> wrong = new ArrayList<>();
					for (int i = 0; i < DungeonFloors.COUNT; i++) {
						FloorPlan plan = floors.await().get(i);
						for (BlockPos p : BlockPos.betweenClosed(0, FloorPlan.BOTTOM, 0, FloorPlan.SIZE / 2 - 1, FloorPlan.BOTTOM + plan.height - 1, FloorPlan.SIZE / 2 - 1)) {
							int x = p.getX() * 2 + (p.getY() & 1), z = p.getZ() * 2 + (p.getY() >> 1 & 1);
							if (level.getBlockState(floors.world(i, new BlockPos(x, p.getY(), z))).getBlock() != plan.blockAt(x, p.getY(), z).getBlock()) {
								wrong.add((i + 1) + " " + x + "," + p.getY() + "," + z + " " + level.getBlockState(floors.world(i, new BlockPos(x, p.getY(), z))) + " bukan " + plan.blockAt(x, p.getY(), z));
							}
						}
					}
					helper.assertTrue(wrong.isEmpty(), wrong.size() + " blok gua tidak sesuai denah: " + wrong.stream().limit(6).toList());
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
						// Juga di keempat tepi peta: batu paling luar tidak pernah dilubangi, jadi monster tidak boleh lahir di sana
						FloorPlan plan = floors.await().get(floor);
						List<BlockPos> ground = BlockPos.betweenClosedStream(0, 0, 0, FloorPlan.SIZE - 1, plan.height - 4, FloorPlan.SIZE - 1)
								.filter(p -> plan.isReachable(p.getX(), p.getY(), p.getZ())).map(BlockPos::immutable).toList();
						for (ToIntFunction<BlockPos> side : List.<ToIntFunction<BlockPos>>of(BlockPos::getX, BlockPos::getZ, p -> -p.getX(), p -> -p.getZ())) {
							BlockPos outer = ground.stream().min(Comparator.comparingInt(side)).orElseThrow();
							Vec3 edge = Vec3.atBottomCenterOf(floors.world(floor, outer));
							player.moveTo(edge.x, edge.y, edge.z, 0, 0);
							expected[0] += floors.crack(level, player, floor, 12);
						}
						expected[0] += Balance.NEST_GROUP;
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
					helper.assertTrue(born.size() == expected[0], "lahir " + born.size() + " dari " + expected[0]);
				})
				.thenWaitUntil(() -> {
					run.floors().tick(level, List.of(), 0, (type, at) -> null);
					helper.assertTrue(run.floors().cracking() == 0, "lubang belum menutup");
				})
				// Batu pulang baru menyala sesudah lantai aman dicapai
				.thenExecute(() -> {
					ServerPlayer p = helper.makeMockServerPlayerInLevel();
					walker[0] = p;
					put(p, run.floors().start(0));
					run.useWaystone(p);
					helper.assertTrue(run.floors().floorAt(p.position()) == 0, "batu pulang harus padam sebelum lantai 5 dicapai");
					put(p, run.floors().start(DungeonFloors.SAFE));
				})
				.thenExecuteFor(25, () -> run.tick(level, List.of(walker[0])))
				.thenWaitUntil(() -> {
					run.tick(level, List.of(walker[0]));
					helper.assertTrue(run.companion(level, ModEntities.ARIA) != null, "Aria belum kembali");
				})
				.thenExecute(() -> {
					ServerPlayer p = walker[0];
					run.useWaystone(p);
					helper.assertTrue(run.floors().floorAt(p.position()) == 0, "batu pulang di lantai 5 harus ke pintu masuk");
					run.useWaystone(p);
					helper.assertTrue(run.floors().floorAt(p.position()) == DungeonFloors.SAFE, "batu pulang di pintu masuk harus ke lantai 5");
					CompoundTag tag = new CompoundTag();
					run.save(tag);
					DungeonRun again = new DungeonRun(ORIGIN);
					again.load(tag);
					helper.assertTrue(again.phase() == DungeonRun.Phase.EXPLORE && again.floors().built() == DungeonFloors.COUNT, "gua harus tetap jadi sesudah dunia dibuka lagi");
					for (int i = 0; i < DungeonFloors.COUNT; i++) {
						helper.assertTrue(again.floors().await().get(i).start.equals(run.floors().await().get(i).start), "bentuk lantai " + (i + 1) + " berubah sesudah dunia dibuka lagi");
					}
					// Permainan yang disimpan versi lama: lerengnya tersumbat dan pijakannya bolong, diperbaiki begitu dibuka
					tag.remove("joined");
					DungeonRun old = new DungeonRun(ORIGIN);
					old.load(tag);
					List<FloorPlan> plans = old.floors().await();
					List<BlockPos> seams = new ArrayList<>();
					for (int i = 1; i < DungeonFloors.COUNT; i++) {
						FloorPlan.Path slope = plans.get(i - 1).exit;
						for (int s = 0; s < 24; s++) {
							BlockPos seam = new BlockPos((int) slope.x()[s], FloorPlan.BOTTOM + plans.get(i).height - 1, (int) slope.z()[s]);
							boolean open = plans.get(i).blockAt(seam.getX(), seam.getY(), seam.getZ()).isAir();
							level.setBlockAndUpdate(old.floors().world(i, seam), (open ? Blocks.STONE : Blocks.AIR).defaultBlockState());
							seams.add(seam.atY(seam.getY() + i * 1000));
						}
					}
					old.floors().build(level, 0);
					for (BlockPos seam : seams) {
						int floor = seam.getY() / 1000;
						BlockPos at = seam.atY(seam.getY() % 1000);
						helper.assertTrue(level.getBlockState(old.floors().world(floor, at)).getBlock() == plans.get(floor).blockAt(at.getX(), at.getY(), at.getZ()).getBlock(),
								"sambungan lama ke lantai " + (floor + 1) + " belum diperbaiki di " + at.toShortString());
					}
					put(p, DungeonLayout.at(ORIGIN, DungeonLayout.PLAYER_START));
				})
				.thenExecuteFor(25, () -> run.tick(level, List.of(walker[0])))
				.thenExecute(() -> {
					ServerPlayer p = walker[0];
					AriaEntity aria = run.companion(level, ModEntities.ARIA);
					helper.assertTrue(aria != null && aria.distanceTo(p) < 24, "Aria harus menyusul ke aula");
					put(p, DungeonLayout.at(ORIGIN, new Vec3(DungeonLayout.BOSS_TRIGGER_X + 2, 0, 0.5)));
					run.tick(level, List.of(p));
					helper.assertTrue(run.phase() != DungeonRun.Phase.EXPLORE || Showcase.isRunning(level), "bos harus muncul sesudah pemain keluar dari gua dan masuk arena");
				})
				.thenExecute(() -> {
					walker[0].discard();
					run.stop(level);
				})
				.thenSucceed();
	}

	private static void put(ServerPlayer player, Vec3 at) {
		player.moveTo(at.x, at.y, at.z, 0, 0);
	}
}
