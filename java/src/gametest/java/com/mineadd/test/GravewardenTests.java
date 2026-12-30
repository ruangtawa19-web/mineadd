package com.mineadd.test;

import com.mineadd.dungeon.DungeonLayout;
import com.mineadd.dungeon.DungeonRun;
import com.mineadd.entity.CompanionEntity;
import com.mineadd.entity.GravewardenEntity;
import com.mineadd.entity.GravewardenEntity.Special;
import com.mineadd.registry.ModBlocks;
import com.mineadd.registry.ModEntities;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Jurus-jurus Gravewarden: urutannya, dan bahwa keluar dari tandanya di lantai benar-benar menyelamatkan. */
public class GravewardenTests implements FabricGameTest {
	private static final int CHUNK_WAIT = 20000;
	/** Tempat menghindar tiap jurus: blok ke depan bos, lalu blok ke kirinya. */
	private static final Map<Special, double[]> DODGE = Map.of(
			Special.SWEEP, new double[] {7.5, 0},
			Special.LEAP, new double[] {4, 6},
			Special.CHARGE, new double[] {4, 4},
			Special.SPIN, new double[] {13, 0},
			Special.BREATH, new double[] {-5, 0},
			Special.CROSS, new double[] {9.2, 3.8},
			Special.BURIAL, new double[] {-5, 0});

	private interface Fight {
		void run(DungeonRun run, GravewardenEntity boss, CompanionEntity victim);
	}

	/** Bos menghadap barat di tengah arena, dengan satu pendamping yang diam di depannya. */
	private static void fight(GameTestHelper helper, int slot, Fight body) {
		DungeonRun run = new DungeonRun(new BlockPos(slot * 208, 150, 0));
		ServerLevel level = helper.getLevel();
		run.begin(level);
		helper.startSequence()
				.thenWaitUntil(() -> {
					run.tick(level, List.of());
					helper.assertTrue(run.phase() == DungeonRun.Phase.EXPLORE, "dungeon belum siap");
				})
				.thenExecute(() -> {
					Vec3 at = middle(run);
					level.getEntitiesOfClass(CompanionEntity.class, AABB.ofSize(at, 140, 40, 60)).forEach(Entity::discard);
					GravewardenEntity boss = ModEntities.GRAVEWARDEN.create(level);
					boss.moveTo(at.x, at.y, at.z, 90, 0);
					level.addFreshEntity(boss);
					CompanionEntity victim = ModEntities.GARRAN.create(level);
					victim.setNoAi(true);
					victim.moveTo(at.add(-4, 0, 0));
					level.addFreshEntity(victim);
					body.run(run, boss, victim);
				});
	}

	private static Vec3 middle(DungeonRun run) {
		return DungeonLayout.at(run.origin(), DungeonLayout.BOSS_SPAWN);
	}

	private static void finish(GameTestHelper helper, DungeonRun run, String wrong, Entity... leftovers) {
		run.stop(helper.getLevel());
		for (Entity e : leftovers) {
			e.discard();
		}
		helper.assertTrue(wrong.isEmpty(), wrong);
		helper.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE, batch = "warden_order", timeoutTicks = CHUNK_WAIT)
	public void neverRepeatsAndUnlocksByPhase(GameTestHelper helper) {
		fight(helper, 40, (run, boss, victim) -> {
			victim.discard();
			helper.runAfterDelay(3, () -> {
				String first = order(boss, EnumSet.of(Special.SLAM, Special.SPIKES, Special.SWEEP, Special.LEAP));
				boss.setHealth(boss.getMaxHealth() * 0.2f);
				helper.runAfterDelay(3, () -> finish(helper, run, first + order(boss, EnumSet.allOf(Special.class)), boss));
			});
		});
	}

	private static String order(GravewardenEntity boss, Set<Special> expected) {
		Set<Special> seen = EnumSet.noneOf(Special.class);
		Special before = null;
		for (int i = 0; i < 80; i++) {
			Special now = boss.choose(6);
			if (now == null || now == before) {
				return "jurus " + now + " sesudah " + before + "; ";
			}
			boss.startSpecial(now);
			seen.add(before = now);
		}
		return seen.equals(expected) ? "" : "fase " + boss.phase() + " memakai " + seen + "; ";
	}

	/** Yang diam di tempat bertanda kena; yang keluar sesudah tandanya muncul selamat. */
	@GameTest(template = EMPTY_STRUCTURE, batch = "warden_dodge", timeoutTicks = CHUNK_WAIT)
	public void marksTellTheTruth(GameTestHelper helper) {
		fight(helper, 42, (run, boss, victim) -> next(helper, run, boss, victim, List.copyOf(DODGE.keySet()), 0, ""));
	}

	private static void next(GameTestHelper helper, DungeonRun run, GravewardenEntity boss, CompanionEntity victim, List<Special> kinds, int index, String wrong) {
		if (index == kinds.size() * 2) {
			finish(helper, run, wrong, boss, victim);
			return;
		}
		Special kind = kinds.get(index / 2);
		boolean dodge = index % 2 == 1;
		Vec3 at = middle(run);
		boss.setDeltaMovement(Vec3.ZERO);
		boss.moveTo(at.x, at.y, at.z, 90, 0);
		victim.setHealth(victim.getMaxHealth());
		victim.setInvulnerableTime(0);
		victim.moveTo(at.add(kind == Special.LEAP || kind == Special.CHARGE ? -8 : -4, 0, 0));
		boss.setTarget(victim);
		boss.startSpecial(kind);
		if (dodge) {
			double[] to = DODGE.get(kind);
			helper.runAfterDelay(11, () -> victim.moveTo(at.add(-to[0], 0, to[1])));
		}
		double[] moved = {0};
		// Hanya jurusnya yang dinilai: sesudah selesai, bos langsung mengejar dan memukul biasa
		float[] health = {victim.getMaxHealth()};
		for (int t = 1; t < 76; t++) {
			helper.runAfterDelay(t, () -> health[0] = boss.special() == null ? health[0] : victim.getHealth());
		}
		helper.runAfterDelay(40, () -> moved[0] = at.x - boss.getX()); // sebelum berjalan lagi
		helper.runAfterDelay(76, () -> {
			String now = "";
			boolean hurt = health[0] < victim.getMaxHealth();
			if (hurt == dodge) {
				now += kind + (dodge ? " mengenai yang sudah menghindar; " : " tidak mengenai yang diam; ");
			}
			if (!dodge && kind == Special.LEAP && Math.abs(moved[0] - 5.8) > 0.8 || !dodge && kind == Special.CHARGE && Math.abs(moved[0] - 12) > 0.8) {
				now += kind + " bergerak " + moved[0] + "; ";
			}
			if (boss.special() != null) {
				now += kind + " belum selesai; ";
			}
			next(helper, run, boss, victim, kinds, index + 1, wrong + now);
		});
	}

	/** Nisan yang jatuh melukai, lalu hancur: arenanya harus persis seperti semula. */
	@GameTest(template = EMPTY_STRUCTURE, batch = "warden_rain", timeoutTicks = CHUNK_WAIT)
	public void tombstonesLeaveArenaIntact(GameTestHelper helper) {
		fight(helper, 44, (run, boss, victim) -> {
			ServerLevel level = helper.getLevel();
			AABB arena = AABB.ofSize(middle(run), 46, 40, 46);
			int before = fingerprint(level, middle(run));
			boss.setTarget(victim);
			boss.startSpecial(Special.RAIN);
			int[] falling = {0};
			helper.runAfterDelay(24, () -> falling[0] = level.getEntitiesOfClass(FallingBlockEntity.class, arena).size());
			helper.runAfterDelay(64, () -> {
				String wrong = falling[0] < 3 ? "nisan jatuh hanya " + falling[0] + "; " : "";
				wrong += victim.getHealth() < victim.getMaxHealth() ? "" : "tidak melukai; ";
				wrong += level.getEntitiesOfClass(FallingBlockEntity.class, arena).isEmpty() ? "" : "nisan tertinggal; ";
				wrong += fingerprint(level, middle(run)) == before ? "" : "blok arena berubah; ";
				finish(helper, run, wrong, boss, victim);
			});
		});
	}

	private static int fingerprint(ServerLevel level, Vec3 at) {
		int hash = 0;
		for (BlockPos p : BlockPos.betweenClosed(BlockPos.containing(at).offset(-22, 0, -22), BlockPos.containing(at).offset(20, 20, 22))) {
			hash = hash * 31 + level.getBlockState(p).hashCode();
		}
		return hash;
	}

	/** Tiang menahan seruduknya, dan melindungi dari napas jiwa. */
	@GameTest(template = EMPTY_STRUCTURE, batch = "warden_wall", timeoutTicks = CHUNK_WAIT)
	public void pillarsStopChargeAndBreath(GameTestHelper helper) {
		fight(helper, 46, (run, boss, victim) -> {
			ServerLevel level = helper.getLevel();
			Vec3 at = middle(run);
			for (BlockPos p : BlockPos.betweenClosed(BlockPos.containing(at.add(-4, 0, -2)), BlockPos.containing(at.add(-4, 4, 2)))) {
				level.setBlockAndUpdate(p, ModBlocks.WARDEN_BRICKS.defaultBlockState());
			}
			victim.moveTo(at.add(-6, 0, 0));
			boss.setTarget(victim);
			boss.startSpecial(Special.BREATH);
			helper.runAfterDelay(60, () -> {
				String wrong = victim.getHealth() < victim.getMaxHealth() ? "napas menembus dinding; " : "";
				boss.startSpecial(Special.CHARGE);
				helper.runAfterDelay(60, () -> finish(helper, run, wrong + (boss.getX() < at.x - 3.5 || victim.getHealth() < victim.getMaxHealth()
						? "seruduk menembus dinding, x " + (boss.getX() - at.x) : ""), boss, victim));
			});
		});
	}
}
