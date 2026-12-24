package com.mineadd.hydra;

import com.mineadd.Balance;
import com.mineadd.Mineadd;
import com.mineadd.registry.ModBlocks;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.IntStream;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Rumus bentuk lantai dungeon Hydra. Server tes tidak punya dimensinya, jadi pembentukan di dunia asli diuji HydraTour. */
public class HydraTests implements FabricGameTest {
	private static final int[][] SIDES = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

	/** Tiap lantai harus bisa dijalani dari titik masuk sampai lubang turun dengan langkah biasa. */
	@GameTest(template = EMPTY_STRUCTURE, batch = "hydra_route", timeoutTicks = 6000)
	public void everyFloorCanBeWalked(GameTestHelper helper) {
		List<String> bad = IntStream.range(0, HydraFloors.COUNT * 3).parallel().mapToObj(i -> walk(i / HydraFloors.COUNT * 7717L + 5, i % HydraFloors.COUNT)).filter(s -> s != null).toList();
		helper.assertTrue(bad.isEmpty(), bad.size() + " lantai buntu: " + bad);
		helper.succeed();
	}

	/** Dinding retak, monsternya keluar tanpa terjepit, lalu dindingnya kembali persis seperti semula. */
	@GameTest(template = EMPTY_STRUCTURE, batch = "hydra_birth", timeoutTicks = 600)
	public void monstersComeOutOfTheWall(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos center = helper.absolutePos(new BlockPos(0, 60, 0));
		Map<BlockPos, BlockState> before = new HashMap<>();
		for (BlockPos p : BlockPos.betweenClosed(center.offset(-14, -4, -14), center.offset(14, 7, 14))) {
			boolean hollow = Math.max(Math.abs(p.getX() - center.getX()), Math.abs(p.getZ() - center.getZ())) <= 9 && p.getY() >= center.getY() && p.getY() < center.getY() + 5;
			level.setBlockAndUpdate(p, hollow ? Blocks.AIR.defaultBlockState() : ModBlocks.TIDE_ROCK.defaultBlockState());
			before.put(p.immutable(), level.getBlockState(p));
		}
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.moveTo(center.getX() + 0.5, center.getY(), center.getZ() + 0.5);
		HydraBirths births = new HydraBirths();
		int count = births.crack(level, player, 98, 4);
		helper.assertTrue(count == 4, "hanya " + count + " dinding yang retak");
		int[] seen = {0};
		helper.startSequence()
				.thenWaitUntil(() -> {
					births.tick(level);
					for (Mob mob : births.alive()) {
						if (!mob.isRemoved()) {
							helper.assertFalse(mob.isInWall(), mob.getType() + " lahir terjepit batu");
							helper.assertTrue(mob.getMaxHealth() > 200, mob.getType() + " di lantai 99 terlalu lemah: " + mob.getMaxHealth());
							seen[0]++;
							mob.discard();
						}
					}
					helper.assertTrue(births.open() == 0, "lubang belum menutup");
				})
				.thenExecute(() -> {
					player.discard();
					helper.assertTrue(seen[0] == 4, "yang lahir " + seen[0]);
					before.forEach((p, state) -> helper.assertTrue(level.getBlockState(p) == state, "dinding tidak pulih di " + p));
					before.keySet().forEach(p -> level.setBlock(p, Blocks.AIR.defaultBlockState(), 2));
				})
				.thenSucceed();
	}

	/** Tiap serangan zona mengenai yang diam di tandanya, tidak yang sudah pindah, dan lantai yang runtuh pulih tanpa mengubur. */
	@GameTest(template = EMPTY_STRUCTURE, batch = "hydra_hazard", timeoutTicks = 600)
	public void hazardsCanBeDodged(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos center = helper.absolutePos(new BlockPos(0, 90, 0));
		Iterable<BlockPos> slab = List.copyOf(BlockPos.betweenClosedStream(center.offset(-12, -5, -12), center.offset(12, -1, 12)).map(BlockPos::immutable).toList());
		slab.forEach(p -> level.setBlock(p, ModBlocks.TERRA_ROCK.defaultBlockState(), 2));
		Vec3 at = Vec3.atBottomCenterOf(center);
		for (HydraHazards.Strike strike : HydraHazards.Strike.values()) {
			ServerPlayer still = helper.makeMockServerPlayerInLevel(), moved = helper.makeMockServerPlayerInLevel();
			for (ServerPlayer p : List.of(still, moved)) {
				p.setGameMode(GameType.SURVIVAL);
				p.setInvulnerable(false);
			}
			still.moveTo(at);
			moved.moveTo(at.add(4, 0, 0));
			HydraHazards hazards = new HydraHazards();
			hazards.warn(at, strike, 50);
			for (int i = 0; i < Balance.HYDRA_WARNING; i++) {
				hazards.tick(level);
			}
			helper.assertTrue(still.getActiveEffects().isEmpty() && level.getBlockState(center.below()).is(ModBlocks.TERRA_ROCK), strike + " menyambar sebelum tandanya habis");
			hazards.tick(level);
			boolean felt = switch (strike) {
				case SNARE -> still.hasEffect(MobEffects.MOVEMENT_SLOWDOWN);
				case COLLAPSE -> level.getBlockState(center.below(3)).isAir() && !level.getBlockState(center.below(4)).isAir();
				case GEYSER -> still.getDeltaMovement().y > 0.8;
				case LIGHTNING -> true;
				case ERUPTION -> still.isOnFire();
			};
			helper.assertTrue(felt, strike + " tidak terasa");
			helper.assertTrue(moved.getActiveEffects().isEmpty() && !moved.isOnFire() && moved.getDeltaMovement().y < 0.5, strike + " mengenai yang sudah pindah");
			if (strike == HydraHazards.Strike.COLLAPSE) {
				still.moveTo(at.add(0, -3, 0));
			}
			hazards.healAll(level);
			helper.assertTrue(still.getY() >= center.getY(), strike + " mengubur pemain");
			slab.forEach(p -> helper.assertTrue(level.getBlockState(p).is(ModBlocks.TERRA_ROCK), strike + " meninggalkan lubang di " + p));
			still.discard();
			moved.discard();
		}
		slab.forEach(p -> level.setBlock(p, Blocks.AIR.defaultBlockState(), 2));
		helper.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE, batch = "hydra_chest", timeoutTicks = 600)
	public void everyFloorHidesTreasure(GameTestHelper helper) {
		for (int floor = 0; floor < HydraFloors.COUNT; floor++) {
			HydraShape shape = HydraShape.of(5, floor);
			boolean calm = HydraFloors.isSafe(floor) || floor == HydraFloors.LAIR;
			int placed = 0;
			for (BlockPos p : shape.chests()) {
				BlockState[] blocks = new HydraGenerator.Painter(shape, Math.floorDiv(p.getX(), 16) * 16, Math.floorDiv(p.getZ(), 16) * 16).paint();
				placed += blocks[p.getY() << 8 | (p.getZ() & 15) << 4 | p.getX() & 15].is(ModBlocks.TREASURE_CHEST) ? 1 : 0;
			}
			helper.assertTrue(calm ? placed == 0 : placed >= 1, "lantai " + (floor + 1) + " punya " + placed + " peti dari " + shape.chests().size());
			if (floor % 20 == 0 || floor == 98) {
				Mineadd.LOG.info("[hydra] lantai {}: {} peti", floor + 1, placed);
			}
		}
		helper.succeed();
	}

	private static String walk(long seed, int floor) {
		HydraShape shape = HydraShape.of(seed, floor);
		List<BlockPos> route = shape.route();
		Set<Long> corridor = new HashSet<>();
		for (BlockPos p : route) {
			for (int x = -9; x <= 9; x++) {
				for (int z = -9; z <= 9; z++) {
					corridor.add(key(p.getX() + x, p.getZ() + z));
				}
			}
		}
		Map<Long, HydraShape.Column> seen = new HashMap<>();
		ArrayDeque<int[]> queue = new ArrayDeque<>();
		BlockPos start = HydraGenerator.arrival(shape), end = shape.exit == null ? BlockPos.ZERO : shape.exit;
		if (start.getY() < 0) {
			return seed + "/" + (floor + 1) + " titik masuk di dalam batu";
		}
		queue.add(new int[] {start.getX(), start.getZ()});
		seen.put(key(start.getX(), start.getZ()), column(shape, start.getX(), start.getZ()));
		int near = 9999;
		while (!queue.isEmpty()) {
			int[] at = queue.poll();
			near = Math.min(near, (int) Math.hypot(at[0] - end.getX(), at[1] - end.getZ()));
			if (near <= 8) {
				return null;
			}
			HydraShape.Column from = seen.get(key(at[0], at[1]));
			for (int[] d : SIDES) {
				int x = at[0] + d[0], z = at[1] + d[1];
				if (!corridor.contains(key(x, z)) || seen.containsKey(key(x, z))) {
					continue;
				}
				HydraShape.Column to = column(shape, x, z);
				if (to.floor > 0 && !to.hole && to.floor <= from.floor + 1 && to.floor >= from.floor - 3 && to.isOpen(Math.max(to.floor, from.floor) + 1)
						&& (to.floor <= from.floor || from.isOpen(from.floor + 2))) {
					seen.put(key(x, z), to);
					queue.add(new int[] {x, z});
				}
			}
		}
		return seed + "/" + (floor + 1) + " berhenti " + near + " blok dari lubang";
	}

	/** Potongan yang bersebelahan harus bersambung, cairan tidak boleh bocor, dan jalan masuknya tidak tertutup hiasan. */
	@GameTest(template = EMPTY_STRUCTURE, batch = "hydra_paint", timeoutTicks = 6000)
	public void chunksFitTogether(GameTestHelper helper) {
		long started = System.nanoTime();
		// Lantai berkolam diperiksa di lebih banyak tempat, karena hanya di sana bisa bocor
		int[] pools = {11, 14, 17, 19, 30, 32, 34, 35, 37, 39, 70, 72, 74, 75, 77, 79};
		List<String> bad = IntStream.range(0, 40 + pools.length * 8).parallel().mapToObj(i -> {
			if (i >= 40) {
				HydraShape shape = HydraShape.of(99 + i, pools[i % pools.length]);
				BlockPos at = shape.route().get(shape.route().size() * (i / pools.length) / 12);
				return check(shape, Math.floorDiv(at.getX(), 16) - 2, Math.floorDiv(at.getZ(), 16) - 2);
			}
			int floor = i == 39 ? HydraFloors.LAIR : i * 5 / 2;
			HydraShape shape = HydraShape.of(99, floor);
			List<BlockPos> route = shape.route();
			BlockPos mid = i % 2 == 0 ? shape.start : route.get(route.size() / 2);
			return check(shape, Math.floorDiv(mid.getX(), 16) - 2, Math.floorDiv(mid.getZ(), 16) - 2);
		}).filter(s -> s != null).toList();
		helper.assertTrue(bad.isEmpty(), String.join("; ", bad));
		Mineadd.LOG.info("[hydra] {} potongan dalam {} ms", (40 + pools.length * 8) * 25, (System.nanoTime() - started) / 1_000_000);
		helper.succeed();
	}

	private static String check(HydraShape shape, int cx, int cz) {
		int n = 5;
		BlockState[][] parts = new BlockState[n * n][];
		for (int i = 0; i < n * n; i++) {
			parts[i] = new HydraGenerator.Painter(shape, (cx + i % n) * 16, (cz + i / n) * 16).paint();
		}
		for (int y = 0; y < HydraShape.HEIGHT; y++) {
			for (int z = 0; z < n * 16; z++) {
				for (int x = 0; x < n * 16; x++) {
					BlockState s = at(parts, n, x, y, z);
					if (y > 0 && !s.getFluidState().isEmpty()) {
						for (int[] d : new int[][] {{1, 0, 0}, {-1, 0, 0}, {0, 0, 1}, {0, 0, -1}, {0, -1, 0}}) {
							int ax = x + d[0], az = z + d[2];
							if (ax >= 0 && az >= 0 && ax < n * 16 && az < n * 16 && at(parts, n, ax, y + d[1], az).isAir()) {
								return "lantai " + (shape.floor + 1) + " bocor di " + (cx * 16 + x) + " " + y + " " + (cz * 16 + z);
							}
						}
					}
				}
			}
		}
		BlockPos start = HydraGenerator.arrival(shape);
		int x = start.getX() - cx * 16, z = start.getZ() - cz * 16;
		if (x >= 0 && z >= 0 && x < n * 16 && z < n * 16) {
			for (int y = 0; y < 2; y++) {
				if (!at(parts, n, x, start.getY() + y, z).isAir()) {
					return "lantai " + (shape.floor + 1) + " titik masuk tertutup";
				}
			}
			if (at(parts, n, x, start.getY() - 1, z).is(Blocks.AIR)) {
				return "lantai " + (shape.floor + 1) + " titik masuk melayang";
			}
		}
		return null;
	}

	private static BlockState at(BlockState[][] parts, int n, int x, int y, int z) {
		return parts[z / 16 * n + x / 16][y << 8 | (z & 15) << 4 | x & 15];
	}

	/** Lantai atas kecil lalu membesar, dan kemajuan pemain tidak hilang saat world ditutup. */
	@GameTest(template = EMPTY_STRUCTURE)
	public void floorsGrowAndProgressIsKept(GameTestHelper helper) {
		helper.assertTrue(HydraFloors.size(0) == 240 && HydraFloors.size(98) == 1500 && HydraFloors.size(99) == 3000, "ukuran lantai pertama, 99, dan 100");
		int last = 0;
		for (int i = 0; i < HydraFloors.COUNT; i++) {
			helper.assertTrue(HydraFloors.floorAt(HydraFloors.centerX(i) - HydraFloors.size(i) / 2) == i && HydraFloors.floorAt(HydraFloors.centerX(i) + HydraFloors.size(i) / 2) == i, "letak lantai " + (i + 1));
			if (!HydraFloors.isSafe(i)) {
				helper.assertTrue(HydraFloors.size(i) > last, "lantai " + (i + 1) + " tidak lebih luas dari sebelumnya");
				last = HydraFloors.size(i);
			}
		}
		CompoundTag visit = new CompoundTag(), all = new CompoundTag();
		visit.putString("level", "minecraft:overworld");
		visit.putInt("checkpoint", 34);
		all.put("00000000-0000-0000-0000-000000000001", visit);
		CompoundTag again = HydraRun.load(all, helper.getLevel().registryAccess()).save(new CompoundTag(), helper.getLevel().registryAccess());
		helper.assertTrue(again.getCompound("00000000-0000-0000-0000-000000000001").getInt("checkpoint") == 34, "lantai mulai hilang: " + again);
		helper.succeed();
	}

	private static HydraShape.Column column(HydraShape shape, int x, int z) {
		return shape.area(x, z, x, z).column(x, z);
	}

	private static long key(int x, int z) {
		return (long) x << 32 | z & 0xFFFFFFFFL;
	}
}
