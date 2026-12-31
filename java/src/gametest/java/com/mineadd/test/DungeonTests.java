package com.mineadd.test;

import net.minecraft.world.entity.EntityTypes;
import com.mineadd.Balance;
import com.mineadd.dungeon.DungeonLayout;
import com.mineadd.dungeon.DungeonRun;
import com.mineadd.entity.CompanionEntity;
import com.mineadd.entity.GravewardenEntity;
import com.mineadd.entity.GuardianEntity;
import com.mineadd.entity.LioShadowEntity;
import com.mineadd.item.BeginnerWandItem;
import com.mineadd.magic.Finisher;
import com.mineadd.magic.Skill;
import com.mineadd.magic.Skills;
import com.mineadd.magic.Streak;
import com.mineadd.magic.Vitals;
import com.mineadd.registry.ModEntities;
import com.mineadd.registry.ModItems;
import com.mineadd.registry.ModParticles;
import com.mineadd.showcase.AriaStarfall;
import com.mineadd.showcase.EldwynGuardianGate;
import com.mineadd.showcase.GarranFortress;
import com.mineadd.showcase.KaelThousandCuts;
import com.mineadd.showcase.MiraStormRain;
import com.mineadd.showcase.NeshaEternalWinter;
import com.mineadd.showcase.SelinSacredBloom;
import com.mineadd.showcase.LioShadowDance;
import com.mineadd.showcase.RhodanRampage;
import com.mineadd.showcase.Showcase;
import com.mineadd.showcase.TorenSecondSun;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.zombie.Husk;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.Vec3;

/** Tiap tes memakai dungeon sendiri, jauh di atas area tes lain. */
public class DungeonTests {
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
				.thenWaitUntil(() -> Cases.active(helper, Stream.of(new Vec3(6.5, 0, 0.5), DungeonLayout.ARENA_FRONT).map(at -> ChunkPos.containing(BlockPos.containing(DungeonLayout.at(run.origin(), at))))))
				.thenExecute(() -> body.accept(run));
	}

	@GameTest(environment = Cases.BATCH + "waves", maxTicks = CHUNK_WAIT)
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

	@GameTest(environment = Cases.BATCH + "ultimate", maxTicks = CHUNK_WAIT)
	public void starfallHurtsBossOnce(GameTestHelper helper) {
		ultimateHurtsBoss(helper, 2, ModEntities.ARIA, AriaStarfall.LENGTH, Balance.STAR_COUNT * Balance.STAR_DAMAGE + Balance.FINAL_DAMAGE);
	}

	@GameTest(environment = Cases.BATCH + "ultimate_garran", maxTicks = CHUNK_WAIT)
	public void fortressHurtsBossOnce(GameTestHelper helper) {
		ultimateHurtsBoss(helper, 5, ModEntities.GARRAN, GarranFortress.LENGTH, Balance.FORTRESS_DAMAGE);
	}

	@GameTest(environment = Cases.BATCH + "ultimate_kael", maxTicks = CHUNK_WAIT)
	public void thousandCutsHurtBossOnce(GameTestHelper helper) {
		ultimateHurtsBoss(helper, 6, ModEntities.KAEL, KaelThousandCuts.LENGTH, Balance.CUT_COUNT * Balance.CUT_DAMAGE);
	}

	@GameTest(environment = Cases.BATCH + "ultimate_toren", maxTicks = CHUNK_WAIT)
	public void secondSunHurtsBossOnce(GameTestHelper helper) {
		ultimateHurtsBoss(helper, 7, ModEntities.TOREN, TorenSecondSun.LENGTH, Balance.SUN_DAMAGE);
	}

	@GameTest(environment = Cases.BATCH + "ultimate_selin", maxTicks = CHUNK_WAIT)
	public void sacredBloomHurtsBossOnce(GameTestHelper helper) {
		ultimateHurtsBoss(helper, 8, ModEntities.SELIN, SelinSacredBloom.LENGTH, Balance.BLOOM_DAMAGE);
	}

	@GameTest(environment = Cases.BATCH + "ultimate_mira", maxTicks = CHUNK_WAIT)
	public void stormRainHurtsBossOnce(GameTestHelper helper) {
		ultimateHurtsBoss(helper, 9, ModEntities.MIRA, MiraStormRain.LENGTH, Balance.RAIN_WAVES * Balance.RAIN_DAMAGE + Balance.THUNDER_DAMAGE);
	}

	@GameTest(environment = Cases.BATCH + "ultimate_nesha", maxTicks = CHUNK_WAIT)
	public void eternalWinterHurtsBossOnce(GameTestHelper helper) {
		ultimateHurtsBoss(helper, 10, ModEntities.NESHA, NeshaEternalWinter.LENGTH, Balance.WINTER_DAMAGE);
	}

	/** Satu tokoh sendirian (tanpa pendamping prolog) dengan dua husk segaris di timurnya. */
	private static void alone(GameTestHelper helper, int slot, EntityType<? extends CompanionEntity> type, SkillCheck check) {
		withRun(helper, slot, run -> {
			ServerLevel level = helper.getLevel();
			Vec3 at = DungeonLayout.at(run.origin(), new Vec3(6.5, 0, 0.5));
			level.getEntitiesOfClass(CompanionEntity.class, AABB.ofSize(at, 40, 20, 40)).forEach(Entity::discard);
			CompanionEntity hero = type.create(level, net.minecraft.world.entity.EntitySpawnReason.EVENT);
			hero.snapTo(at);
			level.addFreshEntity(hero);
			Husk[] husks = new Husk[2];
			for (int i = 0; i < 2; i++) {
				husks[i] = EntityTypes.HUSK.create(level, net.minecraft.world.entity.EntitySpawnReason.EVENT);
				husks[i].snapTo(at.add(4 + i * 3, 0, 0));
				husks[i].setNoAi(true);
				husks[i].setSilent(true);
				level.addFreshEntity(husks[i]);
			}
			check.run(run, hero, husks[0], husks[1]);
		});
	}

	private interface SkillCheck {
		void run(DungeonRun run, CompanionEntity hero, Husk near, Husk far);
	}

	private static void finish(GameTestHelper helper, DungeonRun run, boolean passed, String message, Entity... leftovers) {
		run.stop(helper.getLevel());
		for (Entity e : leftovers) {
			e.discard();
		}
		helper.assertTrue(passed, message);
		helper.succeed();
	}

	@GameTest(environment = Cases.BATCH + "skill_mira", maxTicks = CHUNK_WAIT)
	public void miraArrowPiercesTheWholeLine(GameTestHelper helper) {
		alone(helper, 11, ModEntities.MIRA, (run, mira, near, far) -> helper.runAfterDelay(Balance.MIRA_SKILL_INTERVAL, () ->
				finish(helper, run, near.getHealth() < near.getMaxHealth() && far.getHealth() < far.getMaxHealth(),
						"panah harus menembus: " + near.getHealth() + " dan " + far.getHealth(), mira, near, far)));
	}

	@GameTest(environment = Cases.BATCH + "skill_nesha", maxTicks = CHUNK_WAIT)
	public void neshaShardsAllHitAndSlow(GameTestHelper helper) {
		alone(helper, 12, ModEntities.NESHA, (run, nesha, near, far) -> {
			near.setHealth(20);
			near.getAttribute(Attributes.ARMOR).setBaseValue(0);
			helper.runAfterDelay(Balance.NESHA_SKILL_INTERVAL, () -> {
				float lost = 20 - near.getHealth();
				finish(helper, run, Math.abs(lost - 3 * Balance.NESHA_SKILL_DAMAGE) < 0.1f && near.hasEffect(MobEffects.SLOWNESS),
						"tiga serpihan harus kena dan memperlambat, damage " + lost, nesha, near, far);
			});
		});
	}

	@GameTest(environment = Cases.BATCH + "ultimate_rhodan", maxTicks = CHUNK_WAIT)
	public void rampageHurtsBossThreeTimes(GameTestHelper helper) {
		ultimateHurtsBoss(helper, 16, ModEntities.RHODAN, RhodanRampage.LENGTH, 2 * Balance.RAMPAGE_DAMAGE + Balance.RAMPAGE_FINAL_DAMAGE);
	}

	@GameTest(environment = Cases.BATCH + "ultimate_lio", maxTicks = CHUNK_WAIT)
	public void shadowDanceHurtsBoss(GameTestHelper helper) {
		ultimateHurtsBoss(helper, 17, ModEntities.LIO, LioShadowDance.LENGTH, Balance.DANCE_SHADOWS * Balance.DANCE_DAMAGE + Balance.DANCE_FINAL_DAMAGE);
	}

	@GameTest(environment = Cases.BATCH + "ultimate_eldwyn", maxTicks = CHUNK_WAIT)
	public void guardianGateHurtsBossOnce(GameTestHelper helper) {
		ultimateHurtsBoss(helper, 18, ModEntities.ELDWYN, EldwynGuardianGate.LENGTH, Balance.GATE_DAMAGE);
	}

	/** Golem harus tetap bertarung setelah adegannya, lalu pergi sendiri. */
	@GameTest(environment = Cases.BATCH + "guardian", maxTicks = CHUNK_WAIT)
	public void guardianFightsThenLeaves(GameTestHelper helper) {
		withRun(helper, 19, run -> {
			ServerLevel level = helper.getLevel();
			level.getEntitiesOfClass(CompanionEntity.class, arena(run)).forEach(CompanionEntity::discard);
			GuardianEntity guardian = ModEntities.GUARDIAN.create(level, net.minecraft.world.entity.EntitySpawnReason.EVENT);
			guardian.snapTo(DungeonLayout.at(run.origin(), DungeonLayout.ARENA_FRONT));
			level.addFreshEntity(guardian);
			GravewardenEntity boss = ModEntities.GRAVEWARDEN.create(level, net.minecraft.world.entity.EntitySpawnReason.EVENT);
			boss.snapTo(DungeonLayout.at(run.origin(), DungeonLayout.BOSS_SPAWN));
			boss.setNoAi(true);
			level.addFreshEntity(boss);
			helper.runAfterDelay(Balance.GUARDIAN_LIFE + 10, () -> {
				float lost = boss.getMaxHealth() - boss.getHealth();
				boss.discard();
				run.stop(level);
				helper.assertTrue(guardian.isRemoved(), "golem harus pergi setelah waktunya habis");
				helper.assertTrue(lost >= 3 * Balance.GUARDIAN_SKILL_DAMAGE * 0.5f, "golem hampir tidak menyerang, damage " + lost);
				helper.succeed();
			});
		});
	}

	@GameTest(environment = Cases.BATCH + "skill_selin", maxTicks = CHUNK_WAIT)
	public void selinHealsFriendsBeforeAttacking(GameTestHelper helper) {
		alone(helper, 13, ModEntities.SELIN, (run, selin, near, far) -> {
			CompanionEntity friend = ModEntities.KAEL.create(helper.getLevel(), net.minecraft.world.entity.EntitySpawnReason.EVENT);
			friend.snapTo(selin.position().add(0, 0, 2));
			friend.setNoAi(true); // tidak memulihkan diri sendiri
			friend.setHealth(20);
			helper.getLevel().addFreshEntity(friend);
			helper.runAfterDelay(Balance.SELIN_SKILL_INTERVAL, () -> finish(helper, run,
					friend.getHealth() == 20 + Balance.SELIN_HEAL && near.getHealth() == near.getMaxHealth(),
					"teman harus pulih dulu, HP teman " + friend.getHealth() + ", husk " + near.getHealth(), selin, friend, near, far));
		});
	}

	@GameTest(environment = Cases.BATCH + "skill_selin_attack", maxTicks = CHUNK_WAIT)
	public void selinBurnsUndeadWhenNobodyIsHurt(GameTestHelper helper) {
		alone(helper, 15, ModEntities.SELIN, (run, selin, near, far) -> helper.runAfterDelay(Balance.SELIN_SKILL_INTERVAL, () -> {
			float lost = near.getMaxHealth() - near.getHealth();
			finish(helper, run, Math.abs(lost - 2 * Balance.SELIN_SKILL_DAMAGE) < 0.1f, "cahaya harus melukai mayat hidup dua kali lipat, damage " + lost, selin, near, far);
		}));
	}

	@GameTest(environment = Cases.BATCH + "ultimate_selin_heal", maxTicks = CHUNK_WAIT)
	public void sacredBloomHealsEveryone(GameTestHelper helper) {
		alone(helper, 14, ModEntities.SELIN, (run, selin, near, far) -> {
			CompanionEntity friend = ModEntities.KAEL.create(helper.getLevel(), net.minecraft.world.entity.EntitySpawnReason.EVENT);
			friend.snapTo(selin.position().add(-2, 0, 2));
			friend.setNoAi(true);
			friend.setHealth(5);
			helper.getLevel().addFreshEntity(friend);
			helper.assertTrue(selin.castUltimate(helper.getLevel(), near), "ultimate harus mulai");
			helper.runAfterDelay(SelinSacredBloom.LENGTH + 5, () -> finish(helper, run, friend.getHealth() == friend.getMaxHealth() && !near.isAlive(),
					"teman harus pulih penuh dan husk mati, HP teman " + friend.getHealth(), selin, friend, near, far));
		});
	}

	@GameTest(environment = Cases.BATCH + "skill_rhodan", maxTicks = CHUNK_WAIT)
	public void rhodanSkillHurts(GameTestHelper helper) {
		skillHurts(helper, 20, ModEntities.RHODAN);
	}

	@GameTest(environment = Cases.BATCH + "skill_lio", maxTicks = CHUNK_WAIT)
	public void lioSkillHurts(GameTestHelper helper) {
		skillHurts(helper, 21, ModEntities.LIO);
	}

	@GameTest(environment = Cases.BATCH + "skill_eldwyn", maxTicks = CHUNK_WAIT)
	public void eldwynSkillHurts(GameTestHelper helper) {
		skillHurts(helper, 22, ModEntities.ELDWYN);
	}

	/** Sendirian melawan satu husk, supaya jelas skill siapa yang mengenai. */
	private static void skillHurts(GameTestHelper helper, int slot, EntityType<? extends CompanionEntity> type) {
		withRun(helper, slot, run -> {
			ServerLevel level = helper.getLevel();
			level.getEntitiesOfClass(CompanionEntity.class, arena(run)).forEach(CompanionEntity::discard);
			CompanionEntity fighter = companion(run, level, type);
			Husk husk = EntityTypes.HUSK.create(level, net.minecraft.world.entity.EntitySpawnReason.EVENT);
			husk.snapTo(fighter.position().add(4, 0, 0));
			husk.setNoAi(true);
			level.addFreshEntity(husk);
			helper.runAfterDelay(120, () -> {
				boolean hit = husk.getHealth() < husk.getMaxHealth();
				husk.discard();
				fighter.discard();
				run.stop(level);
				helper.assertTrue(hit, type.getDescriptionId() + " tidak melukai husk di dekatnya");
				helper.succeed();
			});
		});
	}

	/** Pendamping dari rombongan prolog, atau baru kalau dia belum ikut di sana. */
	private static CompanionEntity companion(DungeonRun run, ServerLevel level, EntityType<? extends CompanionEntity> type) {
		CompanionEntity member = run.companion(level, type);
		if (member == null) {
			member = type.create(level, net.minecraft.world.entity.EntitySpawnReason.EVENT);
			member.addTag(DungeonRun.TAG);
			member.snapTo(DungeonLayout.at(run.origin(), DungeonLayout.ARENA_FRONT));
			level.addFreshEntity(member);
		}
		return member;
	}

	private static AABB arena(DungeonRun run) {
		return AABB.ofSize(DungeonLayout.at(run.origin(), new Vec3(40, 0, 0)), 100, 40, 60);
	}

	private static void ultimateHurtsBoss(GameTestHelper helper, int slot, EntityType<? extends CompanionEntity> type, int length, float full) {
		withRun(helper, slot, run -> {
			ServerLevel level = helper.getLevel();
			GravewardenEntity boss = ModEntities.GRAVEWARDEN.create(level, net.minecraft.world.entity.EntitySpawnReason.EVENT);
			boss.snapTo(DungeonLayout.at(run.origin(), DungeonLayout.BOSS_SPAWN));
			boss.setNoAi(true);
			level.addFreshEntity(boss);
			CompanionEntity caster = companion(run, level, type);
			// Supaya hanya ultimate yang memberi damage.
			level.getEntitiesOfClass(CompanionEntity.class, caster.getBoundingBox().inflate(20)).forEach(c -> c.setNoAi(true));
			caster.snapTo(DungeonLayout.at(run.origin(), DungeonLayout.ARENA_FRONT));

			helper.assertTrue(caster.castUltimate(level, boss), "ultimate harus mulai");
			helper.assertFalse(caster.castUltimate(level, boss), "tidak boleh ada dua ultimate bersamaan");
			helper.runAfterDelay(length + 5, () -> {
				float lost = boss.getMaxHealth() - boss.getHealth();
				boolean running = Showcase.isRunning(level);
				float scale = caster.getScale();
				run.stop(level);
				boss.discard();
				caster.discard();
				helper.assertTrue(scale == 1, "ukuran badan harus kembali, sekarang " + scale);
				helper.assertTrue(level.getEntitiesOfClass(LioShadowEntity.class, AABB.ofSize(caster.position(), 60, 30, 60)).isEmpty(), "klon harus lenyap");
				helper.assertFalse(running, "ultimate harus selesai");
				helper.assertTrue(Math.abs(lost - full) < 1, "damage ke bos " + lost + ", harusnya " + full);
				helper.succeed();
			});
		});
	}

	@GameTest(environment = Cases.BATCH + "door", maxTicks = CHUNK_WAIT)
	public void doorOpensOnlyAfterBossDies(GameTestHelper helper) {
		withRun(helper, 3, run -> {
			ServerLevel level = helper.getLevel();
			run.debugSpawnBoss(level);
			run.tick(level, List.of());
			helper.assertTrue(run.phase() == DungeonRun.Phase.BOSS, "harus masuk fase bos");
			helper.assertFalse(DungeonLayout.isTreasureOpen(level, run.origin()), "pintu harus tertutup selama bos hidup");
			run.boss(level).kill(helper.getLevel());
			run.tick(level, List.of());
			helper.assertTrue(DungeonLayout.isTreasureOpen(level, run.origin()), "pintu harus terbuka setelah bos mati");
			run.stop(level);
			helper.succeed();
		});
	}

	@GameTest(environment = Cases.BATCH + "companions", maxTicks = CHUNK_WAIT)
	public void companionsAttackMonsters(GameTestHelper helper) {
		withRun(helper, 4, run -> {
			ServerLevel level = helper.getLevel();
			Husk husk = EntityTypes.HUSK.create(level, net.minecraft.world.entity.EntitySpawnReason.EVENT);
			husk.snapTo(DungeonLayout.at(run.origin(), new Vec3(8.5, 0, 0.5)));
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

	/** Tiap ganti fase bos meraung: kebal selama itu, memanggil anak buah, dan jumlahnya tetap di bawah batas. */
	@GameTest(environment = Cases.BATCH + "boss_phases", maxTicks = CHUNK_WAIT)
	public void bossRoarsAndSummonsPerPhase(GameTestHelper helper) {
		withRun(helper, 20, run -> {
			ServerLevel level = helper.getLevel();
			run.debugSpawnBoss(level);
			GravewardenEntity boss = run.boss(level);
			level.getEntitiesOfClass(CompanionEntity.class, arena(run)).forEach(c -> c.setNoAi(true));
			helper.runAfterDelay(5, () -> {
				int first = boss.phase();
				boss.setHealth(boss.getMaxHealth() * (Balance.BOSS_PHASE_AT[0] - 0.01f));
				helper.runAfterDelay(20, () -> {
					boolean roaring = boss.isRoaring();
					float before = boss.getHealth();
					boss.hurtOrSimulate(boss.damageSources().magic(), 50);
					boolean immune = boss.getHealth() == before;
					run.tick(level, List.of());
					int called = run.countWaveMobs(level), second = boss.phase();
					helper.runAfterDelay(30, () -> {
						boolean over = !boss.isRoaring();
						boss.setHealth(boss.getMaxHealth() * 0.3f);
						helper.runAfterDelay(5, () -> {
							int third = boss.phase();
							run.stop(level);
							helper.assertTrue(first == 1 && second == 2 && third == 3, "fase " + first + second + third);
							helper.assertTrue(roaring && immune && over, "raungan " + roaring + ", kebal " + immune + ", selesai " + over);
							helper.assertTrue(called > 0 && called <= Balance.MAX_ALIVE, "anak buah " + called);
							helper.succeed();
						});
					});
				});
			});
		});
	}

	/** Ketiga jurus benar-benar melukai pendamping yang diam di depannya. */
	@GameTest(environment = Cases.BATCH + "boss_specials", maxTicks = CHUNK_WAIT)
	public void bossSpecialsHurt(GameTestHelper helper) {
		withRun(helper, 21, run -> {
			ServerLevel level = helper.getLevel();
			level.getEntitiesOfClass(CompanionEntity.class, arena(run)).forEach(CompanionEntity::discard);
			GravewardenEntity boss = ModEntities.GRAVEWARDEN.create(level, net.minecraft.world.entity.EntitySpawnReason.EVENT);
			boss.snapTo(DungeonLayout.at(run.origin(), DungeonLayout.BOSS_SPAWN));
			boss.setYRot(90);
			level.addFreshEntity(boss);
			CompanionEntity victim = ModEntities.GARRAN.create(level, net.minecraft.world.entity.EntitySpawnReason.EVENT);
			victim.snapTo(boss.position().add(-3.5, 0, 0));
			victim.setNoAi(true);
			level.addFreshEntity(victim);
			boss.setTarget(victim);
			specials(helper, run, boss, victim, 0, "");
		});
	}

	private static void specials(GameTestHelper helper, DungeonRun run, GravewardenEntity boss, CompanionEntity victim, int index, String missed) {
		GravewardenEntity.Special[] all = GravewardenEntity.Special.values();
		if (index == all.length) {
			finish(helper, run, missed.isEmpty(), "tidak melukai:" + missed, boss, victim);
			return;
		}
		victim.setHealth(victim.getMaxHealth());
		victim.snapTo(boss.position().add(-3.5, 0, 0));
		boss.startSpecial(all[index]);
		helper.runAfterDelay(Balance.SLAM_WINDUP + 16, () -> specials(helper, run, boss, victim, index + 1,
				victim.getHealth() < victim.getMaxHealth() ? missed : missed + " " + all[index]));
	}

	/** Pukulan ketiga lebih sakit dan ikut melukai tetangganya; Tombak Bintang menembus keduanya lalu menunggu jedanya. */
	/** Pemain yang menentukan pertarungan: serangan biasa pendamping ke bos hanya sebagian, serangan pemain utuh. */
	@GameTest(environment = Cases.BATCH + "boss_share", maxTicks = 100)
	public void companionsHitBossSofter(GameTestHelper helper) {
		GravewardenEntity boss = helper.spawn(ModEntities.GRAVEWARDEN, 1, 2, 1);
		CompanionEntity kael = helper.spawn(ModEntities.KAEL, 1, 2, 3);
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		// Berhadapan, supaya tidak terhitung pukulan dari belakang
		boss.setYRot(0);
		boss.setYBodyRot(0);
		boss.setYHeadRot(0);
		player.setPos(boss.getX(), boss.getY(), boss.getZ() + 3);
		float full = boss.getHealth();
		boss.hurtOrSimulate(boss.damageSources().mobAttack(kael), 10);
		float fromKael = full - boss.getHealth();
		boss.damageCooldownTime = 0;
		boss.hurtOrSimulate(boss.damageSources().playerAttack(player), 10);
		float fromPlayer = full - fromKael - boss.getHealth();
		boss.discard();
		kael.discard();
		player.discard();
		helper.assertTrue(Math.abs(fromKael - 10 * Balance.BOSS_FROM_COMPANION) < 0.01 && Math.abs(fromPlayer - 10) < 0.01, "pendamping " + fromKael + ", pemain " + fromPlayer);
		helper.succeed();
	}

	@GameTest(environment = Cases.BATCH + "wand", maxTicks = 100)
	public void wandComboAndLance(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		Vec3 at = helper.absoluteVec(new Vec3(0, 40, 0));
		player.snapTo(at.x, at.y, at.z, -90, 0);
		player.getAbilities().instabuild = false;
		Husk[] husks = new Husk[2];
		for (int i = 0; i < 2; i++) {
			husks[i] = EntityTypes.HUSK.create(level, net.minecraft.world.entity.EntitySpawnReason.EVENT);
			husks[i].getAttribute(Attributes.MAX_HEALTH).setBaseValue(200);
			husks[i].setHealth(200);
			husks[i].getAttribute(Attributes.ARMOR).setBaseValue(0);
			husks[i].setNoAi(true);
			husks[i].setNoGravity(true);
			husks[i].snapTo(at.add(5 + i * 2, 0, 0));
			level.addFreshEntity(husks[i]);
		}
		int steps = 0;
		for (int i = 0; i < Streak.LENGTH; i++) {
			husks[0].damageCooldownTime = 0;
			Streak.of(player).lose();
			steps = steps * 10 + BeginnerWandItem.strike(level, player);
		}
		float combo = 200 - husks[0].getHealth(), splash = 200 - husks[1].getHealth();
		husks[0].damageCooldownTime = husks[1].damageCooldownTime = 0;
		float mana = Vitals.of(player).mana();
		Streak.of(player).lose();
		int pierced = BeginnerWandItem.lance(level, player), again = BeginnerWandItem.lance(level, player);
		float lance = 200 - husks[1].getHealth() - splash, paid = mana - Vitals.of(player).mana();
		for (Husk husk : husks) {
			husk.discard();
		}
		player.discard();
		float want = 0;
		for (float damage : Balance.COMBO_DAMAGE) {
			want += damage;
		}
		helper.assertTrue(steps == 123456 && Math.abs(combo - want) < 0.1f && Math.abs(splash - Balance.WAND_FINISH * (Balance.FINISH_SMALL + Balance.FINISH_BIG) * (1 + Balance.STREAK_STEP)) < 0.1f,
				"urutan " + steps + ", damage " + combo + ", ledakan " + splash);
		helper.assertTrue(paid == Balance.LANCE_MANA, "Tombak Bintang memotong mana " + paid);
		helper.assertTrue(pierced == 2 && again == -1 && Math.abs(lance - Balance.LANCE_DAMAGE * (1 + Balance.STREAK_STEP)) < 0.1f, "tombak kena " + pierced + ", ulang " + again + ", damage " + lance);
		helper.succeed();
	}

	/** Arah jalan memilih penutup, dan tiap penutup mengenai musuh yang berbeda. */
	@GameTest(environment = Cases.BATCH + "finishers", maxTicks = 100)
	public void finishersBranch(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		Vec3 at = helper.absoluteVec(new Vec3(0, 80, 0));
		player.snapTo(at.x, at.y, at.z, -90, 0); // menghadap +x
		Vec3 ahead = new Vec3(0.2, 0, 0), side = new Vec3(0.05, 0, -0.2);
		boolean chosen = Finisher.choose(Vec3.ZERO, -90) == Finisher.BLAST && Finisher.choose(ahead.scale(-1), -90) == Finisher.BLAST
				&& Finisher.choose(ahead, -90) == Finisher.THRUST && Finisher.choose(side, -90) == Finisher.SWEEP;
		// Sasaran, musuh di samping sasaran, musuh jauh segaris, musuh di samping pemain agak ke depan, musuh di belakang
		Vec3[] where = {new Vec3(4, 0, 0), new Vec3(4, 0, 2), new Vec3(12, 0, 0), new Vec3(1.5, 0, -4), new Vec3(-3, 0, 0)};
		Husk[] husks = new Husk[where.length];
		for (int i = 0; i < where.length; i++) {
			husks[i] = EntityTypes.HUSK.create(level, net.minecraft.world.entity.EntitySpawnReason.EVENT);
			husks[i].getAttribute(Attributes.MAX_HEALTH).setBaseValue(200);
			husks[i].getAttribute(Attributes.ARMOR).setBaseValue(0);
			husks[i].setNoAi(true);
			husks[i].setNoGravity(true);
			husks[i].snapTo(at.add(where[i]));
			level.addFreshEntity(husks[i]);
		}
		StringBuilder found = new StringBuilder();
		for (Finisher finisher : Finisher.values()) {
			for (Husk husk : husks) {
				husk.setHealth(200);
			}
			Streak.of(player).lose();
			finisher.land(level, player, husks[0], husks[0].getBoundingBox().getCenter(), 20, 10, ModParticles.Element.ARCANE, Streak.LENGTH);
			for (Husk husk : husks) {
				found.append(Math.round(200 - husk.getHealth())).append(' ');
			}
			found.append("| ");
		}
		for (Husk husk : husks) {
			husk.discard();
		}
		player.discard();
		helper.assertTrue(chosen, "cabang dari arah jalan salah");
		// Yang kena kedua mendapat tambahan kombo 10%, dan siapa yang kedua tergantung urutan mobnya di dunia
		helper.assertTrue(found.toString().replace("11", "10").replace("7", "6").equals("0 10 0 0 0 | 6 0 10 0 0 | 0 10 0 10 0 | "), "yang kena tiap penutup: " + found);
		helper.succeed();
	}

	/** Damage naik tiap kena, skill berbeda menambah hitungan sekali saja, dan terluka atau diam terlalu lama menghapusnya. */
	@GameTest(environment = Cases.BATCH + "streak", maxTicks = 400)
	public void streakGrowsAndBreaks(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		Vec3 at = helper.absoluteVec(new Vec3(0, 100, 0));
		player.snapTo(at.x, at.y, at.z, -90, 0);
		player.setNoGravity(true);
		Husk husk = EntityTypes.HUSK.create(level, net.minecraft.world.entity.EntitySpawnReason.EVENT);
		husk.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);
		husk.getAttribute(Attributes.ARMOR).setBaseValue(0);
		husk.setNoAi(true);
		husk.setNoGravity(true);
		husk.snapTo(at.add(3, 0, 0));
		level.addFreshEntity(husk);
		husk.setHealth(1000);
		// Pukulan pendamping tepat sebelumnya tidak menelan pukulan pemain yang lebih lemah
		husk.hurtOrSimulate(level.damageSources().generic(), 30);
		husk.hurtOrSimulate(level.damageSources().playerAttack(player), 5);
		boolean counted = Math.abs(1000 - husk.getHealth() - 35) < 0.1f;
		Streak streak = Streak.of(player);
		float[] last = new float[1];
		var run = helper.startSequence();
		for (int i = 0; i < 40; i++) {
			run = run.thenExecuteAfter(5, () -> {
				husk.setHealth(1000);
				husk.damageCooldownTime = 0;
				husk.hurtOrSimulate(level.damageSources().playerAttack(player), 10);
				last[0] = 1000 - husk.getHealth();
			});
		}
		int[] seen = new int[4];
		run.thenExecute(() -> {
			seen[0] = streak.hits();
			streak.link(player, "a");
			streak.link(player, "a");
			seen[1] = streak.hits();
			player.getAbilities().invulnerable = false;
			player.getAbilities().instabuild = false;
			player.damageCooldownTime = 0;
			streak.lose();
			seen[2] = streak.hits();
		}).thenExecuteAfter(Balance.STREAK_WINDOW + 5, () -> {
			seen[3] = streak.hits();
			husk.discard();
			player.discard();
			helper.assertTrue(counted && seen[0] == 41 && seen[1] == 42 && seen[2] == 0 && seen[3] == 0, "hitungan " + java.util.Arrays.toString(seen));
			helper.assertTrue(Math.abs(last[0] - 10 * (1 + Balance.STREAK_MAX)) < 0.1f, "damage di puncak kombo " + last[0]);
		}).thenSucceed();
	}

	/** Rantai melompat ke semua sasaran dengan damage menurun; ledakan mengenai yang dekat saja; keduanya memotong mana dan menunggu jeda. */
	@GameTest(environment = Cases.BATCH + "skills", maxTicks = 100)
	public void chainAndNova(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		Vec3 at = helper.absoluteVec(new Vec3(0, 60, 0));
		player.snapTo(at.x, at.y, at.z, -90, 0);
		player.getAbilities().instabuild = false;
		boolean bare = Skills.use(player, Skill.NOVA, Vec3.ZERO);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.WAND_BEGINNER));
		Husk[] husks = new Husk[3];
		for (int i = 0; i < husks.length; i++) {
			husks[i] = EntityTypes.HUSK.create(level, net.minecraft.world.entity.EntitySpawnReason.EVENT);
			husks[i].getAttribute(Attributes.MAX_HEALTH).setBaseValue(200);
			husks[i].getAttribute(Attributes.ARMOR).setBaseValue(0);
			husks[i].getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1);
			husks[i].setHealth(200);
			husks[i].setNoAi(true);
			husks[i].setNoGravity(true);
			husks[i].snapTo(at.add(4 + i * 5, 0, 0));
			level.addFreshEntity(husks[i]);
		}
		boolean chained = Skills.use(player, Skill.CHAIN, Vec3.ZERO), again = Skills.use(player, Skill.CHAIN, Vec3.ZERO);
		float[] chain = {200 - husks[0].getHealth(), 200 - husks[1].getHealth(), 200 - husks[2].getHealth()};
		Vitals.of(player).rest();
		Streak.of(player).lose();
		boolean burst = Skills.use(player, Skill.NOVA, Vec3.ZERO);
		float near = 200 - husks[0].getHealth() - chain[0], far = 200 - husks[2].getHealth() - chain[2];
		float mana = Vitals.of(player).mana();
		for (Husk husk : husks) {
			husk.discard();
		}
		player.discard();
		float[] want = Balance.CHAIN_DAMAGE;
		helper.assertFalse(bare, "sihir tanpa tongkat harus ditolak");
		helper.assertTrue(chained && !again && Math.abs(chain[0] - want[0]) < 0.1f && Math.abs(chain[1] - want[1] * (1 + Balance.STREAK_STEP)) < 0.1f && Math.abs(chain[2] - want[2] * (1 + Balance.STREAK_STEP)) < 0.1f,
				"rantai " + chained + again + " " + chain[0] + ", " + chain[1] + ", " + chain[2]);
		helper.assertTrue(burst && Math.abs(near - Balance.NOVA_DAMAGE) < 0.1f && far == 0, "ledakan dekat " + near + ", jauh " + far);
		helper.assertTrue(mana == 100 - Balance.CHAIN_MANA - Balance.NOVA_MANA, "sisa mana " + mana);
		helper.succeed();
	}

	/** Tiap skill kombo memotong biayanya, menunggu jedanya, dan memberi damage atau perlindungan yang dijanjikan. */
	private static void comboSkill(GameTestHelper helper, Skill skill, int high, float want) {
		ServerLevel level = helper.getLevel();
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		Vec3 at = helper.absoluteVec(new Vec3(0, high, 0));
		for (BlockPos p : BlockPos.betweenClosed(BlockPos.containing(at.add(-12, -1, -12)), BlockPos.containing(at.add(16, -1, 12)))) {
			level.setBlock(p, Blocks.STONE.defaultBlockState(), 2);
		}
		player.snapTo(at.x, at.y, at.z, -90, 12);
		player.getAbilities().instabuild = false;
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.WAND_BEGINNER));
		player.setHealth(6);
		Husk husk = EntityTypes.HUSK.create(level, net.minecraft.world.entity.EntitySpawnReason.EVENT);
		husk.getAttribute(Attributes.MAX_HEALTH).setBaseValue(500);
		husk.getAttribute(Attributes.ARMOR).setBaseValue(0);
		husk.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1);
		husk.setHealth(500);
		husk.setNoAi(true);
		husk.snapTo(at.add(4, 0, 0));
		level.addFreshEntity(husk);
		boolean cast = Skills.use(player, skill, Vec3.ZERO), again = Skills.use(player, skill, Vec3.ZERO);
		float mana = Vitals.of(player).mana(), health = player.getHealth();
		boolean shielded = player.hasEffect(MobEffects.ABSORPTION);
		helper.runAfterDelay(80, () -> {
			float lost = 500 - husk.getHealth();
			husk.discard();
			player.discard();
			helper.assertTrue(cast && !again && mana == 100 - skill.mana, skill + " jadi " + cast + ", ulang " + again + ", sisa mana " + mana);
			helper.assertTrue(lost >= want - 0.1f && lost <= want + (skill == Skill.METEOR ? 4 : 0.1f), skill + " damage " + lost + ", harusnya " + want);
			helper.assertTrue(shielded == (skill == Skill.WARD), skill + " pelindung " + shielded);
			helper.assertTrue(health == (skill == Skill.MEND ? 6 + Balance.MEND_PLAYER : 6), skill + " nyawa " + health);
			helper.succeed();
		});
	}

	@GameTest(environment = Cases.BATCH + "skill_meteor", maxTicks = 120)
	public void meteorHurts(GameTestHelper helper) {
		comboSkill(helper, Skill.METEOR, 80, Balance.METEOR_DAMAGE); // ditambah terbakar, paling banyak satu per detik
	}

	@GameTest(environment = Cases.BATCH + "skill_ice", maxTicks = 120)
	public void iceHurtsOnce(GameTestHelper helper) {
		comboSkill(helper, Skill.ICE, 80, Balance.ICE_DAMAGE);
	}

	@GameTest(environment = Cases.BATCH + "skill_ward", maxTicks = 120)
	public void wardShields(GameTestHelper helper) {
		comboSkill(helper, Skill.WARD, 80, 0);
	}

	@GameTest(environment = Cases.BATCH + "skill_mend", maxTicks = 120)
	public void mendHeals(GameTestHelper helper) {
		comboSkill(helper, Skill.MEND, 80, 0);
	}

	@GameTest(environment = Cases.BATCH + "skill_storm", maxTicks = 120)
	public void stormHurts(GameTestHelper helper) {
		comboSkill(helper, Skill.STORM, 80, Balance.STORM_DAMAGE);
	}

	@GameTest(environment = Cases.BATCH + "skill_void", maxTicks = 120)
	public void voidHurts(GameTestHelper helper) {
		comboSkill(helper, Skill.VOID, 80, Balance.VOID_DAMAGE);
	}

	@GameTest(environment = Cases.BATCH + "skill_gale", maxTicks = 120)
	public void galeHurtsThreeTimes(GameTestHelper helper) {
		comboSkill(helper, Skill.GALE, 80, Balance.GALE_WAVES * Balance.GALE_DAMAGE * (1 + Balance.STREAK_STEP * (Balance.GALE_WAVES - 1) / 2)) /* tiap gelombang satu kena */;
	}

	@GameTest(environment = Cases.BATCH + "skill_quake", maxTicks = 120)
	public void quakeHurtsOnce(GameTestHelper helper) {
		comboSkill(helper, Skill.QUAKE, 80, Balance.QUAKE_DAMAGE);
	}

	/** Menghindar mendorong ke arah yang diminta, memakai energi, dan membuat kebal sebentar. */
	@GameTest(environment = Cases.BATCH + "dodge", maxTicks = 100)
	public void dodgeGivesShortImmunity(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.getAbilities().instabuild = false;
		player.getAbilities().invulnerable = false;
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.WAND_BEGINNER));
		boolean dodged = Skills.use(player, Skill.DODGE, new Vec3(0, 0, 5)), again = Skills.use(player, Skill.DODGE, new Vec3(0, 0, 5));
		Vec3 speed = player.getDeltaMovement();
		player.hurtOrSimulate(player.damageSources().generic(), 4);
		float safe = player.getHealth(), energy = Vitals.of(player).energy();
		player.discard();
		helper.assertTrue(dodged && !again && speed.z > 0.9 && Math.abs(speed.x) < 0.01, "menghindar " + dodged + again + " " + speed);
		helper.assertTrue(safe == 20 && energy == 100 - Balance.DODGE_ENERGY, "nyawa " + safe + ", energi " + energy);
		helper.succeed();
	}

	/** Kedip pindah ke arah yang diminta, berhenti di depan tembok, dan memakai energi. */
	@GameTest(environment = Cases.BATCH + "blink", maxTicks = 100)
	public void blinkStopsAtWalls(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.getAbilities().instabuild = false;
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.WAND_BEGINNER));
		Vec3 from = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(1, 40, 1)));
		player.snapTo(from);
		boolean free = Skills.use(player, Skill.BLINK, new Vec3(0, 0, 1));
		double far = player.getZ() - from.z;
		float energy = Vitals.of(player).energy();
		player.snapTo(from);
		BlockPos wall = BlockPos.containing(from).south(4);
		BlockPos.betweenClosed(wall.offset(-1, 0, 0), wall.offset(1, 3, 0)).forEach(b -> helper.getLevel().setBlockAndUpdate(b, net.minecraft.world.level.block.Blocks.STONE.defaultBlockState()));
		Vitals.of(player).refill();
		boolean blocked = Skills.use(player, Skill.BLINK, new Vec3(0, 0, 1));
		double near = player.getZ() - from.z;
		BlockPos.betweenClosed(wall.offset(-1, 0, 0), wall.offset(1, 3, 0)).forEach(b -> helper.getLevel().removeBlock(b, false));
		player.discard();
		helper.assertTrue(free && far > 6.5 && far < 7.5 && energy == 100 - Balance.BLINK_ENERGY, "kedip " + free + " " + far + ", energi " + energy);
		helper.assertTrue(blocked && near > 2.5 && near < 3.3, "tembok " + blocked + " " + near);
		helper.succeed();
	}

	/** Pendamping membayar skill dan melambat saat tenaganya habis, bukan berhenti selamanya. */
	@GameTest(environment = Cases.BATCH + "companion_mana", maxTicks = CHUNK_WAIT)
	public void companionsSpendMana(GameTestHelper helper) {
		alone(helper, 22, ModEntities.NESHA, (run, nesha, near, far) -> {
			near.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);
			near.setHealth(1000);
			helper.runAfterDelay(Balance.NESHA_SKILL_INTERVAL, () -> {
				float mana = nesha.mana(), energy = nesha.energy();
				finish(helper, run, mana < 0.95f && energy > mana, "mana " + mana + ", energi " + energy, nesha, near, far);
			});
		});
	}

	@GameTest(environment = Cases.BATCH + "height", maxTicks = 100)
	public void overworldBuildsToThousand(GameTestHelper helper) {
		ServerLevel overworld = helper.getLevel().getServer().overworld();
		BlockPos top = new BlockPos(helper.absolutePos(BlockPos.ZERO).getX(), 1000, helper.absolutePos(BlockPos.ZERO).getZ());
		boolean placed = overworld.setBlockAndUpdate(top, Blocks.STONE.defaultBlockState()) && overworld.getBlockState(top).is(Blocks.STONE);
		overworld.removeBlock(top, false);
		helper.assertTrue(placed && overworld.getMinY() == -64, "batas " + overworld.getMinY() + " sampai " + (overworld.getMaxY() + 1));
		helper.succeed();
	}
}
