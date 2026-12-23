package com.mineadd.test;

import com.mineadd.Balance;
import com.mineadd.dungeon.DungeonLayout;
import com.mineadd.dungeon.DungeonRun;
import com.mineadd.entity.CompanionEntity;
import com.mineadd.entity.GravewardenEntity;
import com.mineadd.registry.ModEntities;
import com.mineadd.showcase.AriaStarfall;
import com.mineadd.showcase.GarranFortress;
import com.mineadd.showcase.KaelThousandCuts;
import com.mineadd.showcase.Showcase;
import com.mineadd.showcase.TorenSecondSun;
import java.util.List;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.phys.Vec3;

/** Tiap tes memakai dungeon sendiri, jauh di atas area tes lain. */
public class DungeonTests implements FabricGameTest {
	/** Server tes berjalan secepat mungkin, sedangkan chunk dimuat di latar, jadi batas tick-nya longgar. */
	private static final int CHUNK_WAIT = 20000;

	/** Bangun dungeon, tunggu chunk-nya siap, lalu jalankan isi tes. */
	private static void withRun(GameTestHelper helper, int slot, Consumer<DungeonRun> body) {
		DungeonRun run = new DungeonRun(new BlockPos(slot * 208, 150, 0));
		run.begin(helper.getLevel());
		helper.startSequence()
				.thenWaitUntil(() -> {
					run.tick(helper.getLevel(), List.of());
					helper.assertTrue(run.phase() == DungeonRun.Phase.EXPLORE, "dungeon belum siap");
				})
				.thenExecute(() -> body.accept(run));
	}

	@GameTest(template = EMPTY_STRUCTURE, batch = "waves", timeoutTicks = CHUNK_WAIT)
	public void wavesNeverExceedCap(GameTestHelper helper) {
		withRun(helper, 1, run -> {
			ServerLevel level = helper.getLevel();
			for (int i = 0; i < 10; i++) {
				run.spawnWave(level);
			}
			int count = run.countWaveMobs(level);
			run.stop(level);
			helper.assertTrue(count == Balance.MAX_ALIVE, "jumlah monster " + count + ", harusnya " + Balance.MAX_ALIVE);
			helper.assertTrue(run.countWaveMobs(level) == 0 && run.aria(level) == null, "stop harus membersihkan mob");
			helper.succeed();
		});
	}

	@GameTest(template = EMPTY_STRUCTURE, batch = "ultimate", timeoutTicks = CHUNK_WAIT)
	public void starfallHurtsBossOnce(GameTestHelper helper) {
		ultimateHurtsBoss(helper, 2, ModEntities.ARIA, AriaStarfall.LENGTH, Balance.STAR_COUNT * Balance.STAR_DAMAGE + Balance.FINAL_DAMAGE);
	}

	@GameTest(template = EMPTY_STRUCTURE, batch = "ultimate_garran", timeoutTicks = CHUNK_WAIT)
	public void fortressHurtsBossOnce(GameTestHelper helper) {
		ultimateHurtsBoss(helper, 5, ModEntities.GARRAN, GarranFortress.LENGTH, Balance.FORTRESS_DAMAGE);
	}

	@GameTest(template = EMPTY_STRUCTURE, batch = "ultimate_kael", timeoutTicks = CHUNK_WAIT)
	public void thousandCutsHurtBossOnce(GameTestHelper helper) {
		ultimateHurtsBoss(helper, 6, ModEntities.KAEL, KaelThousandCuts.LENGTH, Balance.CUT_COUNT * Balance.CUT_DAMAGE);
	}

	@GameTest(template = EMPTY_STRUCTURE, batch = "ultimate_toren", timeoutTicks = CHUNK_WAIT)
	public void secondSunHurtsBossOnce(GameTestHelper helper) {
		ultimateHurtsBoss(helper, 7, ModEntities.TOREN, TorenSecondSun.LENGTH, Balance.SUN_DAMAGE);
	}

	private static void ultimateHurtsBoss(GameTestHelper helper, int slot, EntityType<? extends CompanionEntity> type, int length, float full) {
		withRun(helper, slot, run -> {
			ServerLevel level = helper.getLevel();
			GravewardenEntity boss = ModEntities.GRAVEWARDEN.create(level);
			boss.moveTo(DungeonLayout.at(run.origin(), DungeonLayout.BOSS_SPAWN));
			boss.setNoAi(true);
			level.addFreshEntity(boss);
			CompanionEntity caster = run.companion(level, type);
			// Supaya hanya ultimate yang memberi damage.
			level.getEntitiesOfClass(CompanionEntity.class, caster.getBoundingBox().inflate(20)).forEach(c -> c.setNoAi(true));
			caster.moveTo(DungeonLayout.at(run.origin(), new Vec3(31.5, 0, 0.5)));

			helper.assertTrue(caster.castUltimate(level, boss), "ultimate harus mulai");
			helper.assertFalse(caster.castUltimate(level, boss), "tidak boleh ada dua ultimate bersamaan");
			helper.runAfterDelay(length + 5, () -> {
				float lost = boss.getMaxHealth() - boss.getHealth();
				boolean running = Showcase.isRunning(level);
				run.stop(level);
				boss.discard();
				helper.assertFalse(running, "ultimate harus selesai");
				helper.assertTrue(Math.abs(lost - full) < 1, "damage ke bos " + lost + ", harusnya " + full);
				helper.succeed();
			});
		});
	}

	@GameTest(template = EMPTY_STRUCTURE, batch = "door", timeoutTicks = CHUNK_WAIT)
	public void doorOpensOnlyAfterBossDies(GameTestHelper helper) {
		withRun(helper, 3, run -> {
			ServerLevel level = helper.getLevel();
			run.debugSpawnBoss(level);
			run.tick(level, List.of());
			helper.assertTrue(run.phase() == DungeonRun.Phase.BOSS, "harus masuk fase bos");
			helper.assertFalse(DungeonLayout.isTreasureOpen(level, run.origin()), "pintu harus tertutup selama bos hidup");
			run.boss(level).kill();
			run.tick(level, List.of());
			helper.assertTrue(DungeonLayout.isTreasureOpen(level, run.origin()), "pintu harus terbuka setelah bos mati");
			run.stop(level);
			helper.succeed();
		});
	}

	@GameTest(template = EMPTY_STRUCTURE, batch = "companions", timeoutTicks = CHUNK_WAIT)
	public void companionsAttackMonsters(GameTestHelper helper) {
		withRun(helper, 4, run -> {
			ServerLevel level = helper.getLevel();
			Husk husk = EntityType.HUSK.create(level);
			husk.moveTo(DungeonLayout.at(run.origin(), new Vec3(8.5, 0, 0.5)));
			husk.setNoAi(true);
			level.addFreshEntity(husk);
			helper.runAfterDelay(150, () -> {
				boolean hit = husk.getHealth() < husk.getMaxHealth();
				husk.discard();
				run.stop(level);
				helper.assertTrue(hit, "Pendamping tidak menyerang husk di dekatnya");
				helper.succeed();
			});
		});
	}
}
