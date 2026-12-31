package com.mineadd.level;

import net.minecraft.world.entity.EntityTypes;
import com.mineadd.test.Cases;
import com.mineadd.entity.boss.Hydra;
import com.mineadd.entity.boss.HydraPart;
import com.mineadd.magic.Streak;
import com.mineadd.registry.ModEntities;
import com.mineadd.registry.ModMonsters;
import java.util.List;
import java.util.stream.IntStream;
import net.minecraft.core.BlockPos;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;

/** Level pemain: naik dari pertarungan sungguhan saja, tidak bisa di-farming, dan tidak pernah hilang. */
public class LevelTests {
	private static ServerPlayer player(GameTestHelper helper, int level) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		Vec3 at = helper.absoluteVec(new Vec3(0.5, 200, 0.5));
		player.snapTo(at.x, at.y, at.z, 0, 0);
		player.getAbilities().instabuild = false;
		player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
		command(player, "level atur " + level);
		return player;
	}

	private static void command(ServerPlayer player, String text) {
		player.level().getServer().getCommands().performPrefixedCommand(player.createCommandSourceStack().withPermission(net.minecraft.server.permissions.LevelBasedPermissionSet.GAMEMASTER), text);
	}

	private static <T extends Mob> T spawn(GameTestHelper helper, EntityType<T> type, EntitySpawnReason reason) {
		T mob = type.spawn(helper.getLevel(), helper.absolutePos(new BlockPos(0, 200, 3)), reason);
		mob.setNoAi(true);
		mob.setNoGravity(true);
		if (mob.getAttribute(Attributes.ARMOR) != null) {
			mob.getAttribute(Attributes.ARMOR).setBaseValue(0);
		}
		return mob;
	}

	private static void hit(ServerPlayer player, LivingEntity mob, float amount) {
		mob.damageCooldownTime = 0;
		mob.hurtOrSimulate(player.damageSources().playerAttack(player), amount);
	}

	/** XP yang didapat dari membunuh satu zombi seperti ini. */
	private static int kill(GameTestHelper helper, ServerPlayer player, EntitySpawnReason reason) {
		int before = Levels.of(player).xp();
		hit(player, spawn(helper, EntityTypes.ZOMBIE, reason), 1000);
		return Levels.of(player).xp() - before;
	}

	@GameTest(maxTicks = 100)
	public void rulesAreSane(GameTestHelper helper) {
		helper.assertTrue(LevelRules.damage(1) == 1 && LevelRules.health(1) == 0 && LevelRules.speed(1) == 0, "level 1 harus sama dengan sebelum ada level");
		helper.assertTrue(LevelRules.damage(100) < 2 && LevelRules.speed(100) < 0.2 && LevelRules.health(100) == 20, "level 100 melewati batas");
		int kills = 0;
		for (int level = 1; level < LevelRules.MAX; level++) {
			helper.assertTrue(LevelRules.need(level + 1) > LevelRules.need(level), "kebutuhan XP turun di level " + level);
			int one = LevelRules.mob(level, level, 1, 0);
			helper.assertTrue(LevelRules.mob(level, 100, 1, 0) <= LevelRules.need(level) / 2 + 1, "satu monster menaikkan lebih dari setengah level di " + level);
			helper.assertTrue(LevelRules.mob(level, level - 15, 1, 0) == 0, "monster 15 level di bawah masih bernilai di " + level);
			kills += LevelRules.need(level) / one;
		}
		helper.assertTrue(kills > 2000 && kills < 4000, "monster setara sampai level 100: " + kills);
		helper.succeed();
	}

	/** Monster dungeon seratus lantai sepadan dengan pemain yang levelnya sama dengan lantainya. */
	@GameTest(maxTicks = 100)
	public void ranksFollowTheFloors(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		int zombie = LevelRules.rank(EntityTypes.ZOMBIE.create(level, net.minecraft.world.entity.EntitySpawnReason.EVENT)), enderman = LevelRules.rank(EntityTypes.ENDERMAN.create(level, net.minecraft.world.entity.EntitySpawnReason.EVENT)), ravager = LevelRules.rank(EntityTypes.RAVAGER.create(level, net.minecraft.world.entity.EntitySpawnReason.EVENT));
		int first = LevelRules.rank(ModMonsters.ROOT_WARDEN.create(level, net.minecraft.world.entity.EntitySpawnReason.EVENT)), middle = LevelRules.rank(ModMonsters.SPORE_QUEEN.create(level, net.minecraft.world.entity.EntitySpawnReason.EVENT)), late = LevelRules.rank(ModMonsters.FACELESS_SHADE.create(level, net.minecraft.world.entity.EntitySpawnReason.EVENT));
		int hydra = LevelRules.rank(ModMonsters.HYDRA.create(level, net.minecraft.world.entity.EntitySpawnReason.EVENT)), wither = LevelRules.rank(EntityTypes.WITHER.create(level, net.minecraft.world.entity.EntitySpawnReason.EVENT));
		helper.assertTrue(zombie < 6 && zombie < enderman && enderman < ravager, "zombi " + zombie + ", enderman " + enderman + ", ravager " + ravager);
		helper.assertTrue(Math.abs(first - 10) < 6 && Math.abs(middle - 50) < 10 && Math.abs(late - 90) < 10 && hydra == 100 && wither == 30,
				"bos lantai 10 " + first + ", 50 " + middle + ", 90 " + late + ", 100 " + hydra + ", wither " + wither);
		helper.succeed();
	}

	@GameTest(maxTicks = 100)
	public void onlyWildMobsCount(GameTestHelper helper) {
		ServerPlayer player = player(helper, 1);
		int natural = kill(helper, player, EntitySpawnReason.NATURAL);
		int fake = 0;
		for (EntitySpawnReason reason : List.of(EntitySpawnReason.SPAWNER, EntitySpawnReason.TRIAL_SPAWNER, EntitySpawnReason.SPAWN_ITEM_USE, EntitySpawnReason.COMMAND, EntitySpawnReason.DISPENSER, EntitySpawnReason.MOB_SUMMONED, EntitySpawnReason.REINFORCEMENT)) {
			fake += kill(helper, player, reason);
		}
		Mob unknown = EntityTypes.ZOMBIE.create(helper.getLevel(), net.minecraft.world.entity.EntitySpawnReason.EVENT);
		unknown.setPos(player.position());
		helper.getLevel().addFreshEntity(unknown);
		int before = Levels.of(player).xp();
		hit(player, unknown, 1000);
		fake += Levels.of(player).xp() - before;
		// Asalnya tetap diingat sesudah chunk-nya disimpan
		Mob caged = spawn(helper, EntityTypes.ZOMBIE, EntitySpawnReason.SPAWNER);
		caged.stopRiding(); // zombi kecil kadang lahir menunggang ayam, dan penunggang tidak disimpan sendiri
		CompoundTag tag = Cases.save(caged);
		caged.discard();
		Mob back = EntityTypes.ZOMBIE.create(helper.getLevel(), net.minecraft.world.entity.EntitySpawnReason.EVENT);
		Cases.load(back, tag);
		helper.getLevel().addFreshEntity(back);
		hit(player, back, 1000);
		fake += Levels.of(player).xp() - before;
		hit(player, spawn(helper, EntityTypes.COW, EntitySpawnReason.NATURAL), 1000);
		int all = Levels.of(player).xp();
		player.discard();
		helper.assertTrue(natural > 0 && fake == 0 && all == natural, "liar " + natural + ", buatan " + fake + ", total " + all);
		helper.succeed();
	}

	/** Mesin farming menjatuhkan mob sampai hampir mati: sisanya hampir tidak bernilai. */
	@GameTest(maxTicks = 100)
	public void onlyOwnDamageCounts(GameTestHelper helper) {
		ServerPlayer player = player(helper, 1);
		int whole = kill(helper, player, EntitySpawnReason.NATURAL);
		Mob fallen = spawn(helper, EntityTypes.ZOMBIE, EntitySpawnReason.NATURAL);
		fallen.hurtOrSimulate(fallen.damageSources().fall(), 19);
		int before = Levels.of(player).xp();
		hit(player, fallen, 1000);
		int rest = Levels.of(player).xp() - before;
		// Dibantu pendamping: separuh bagiannya ikut pemain
		Mob shared = spawn(helper, EntityTypes.ZOMBIE, EntitySpawnReason.NATURAL);
		var aria = ModEntities.ARIA.create(helper.getLevel(), net.minecraft.world.entity.EntitySpawnReason.EVENT);
		shared.hurtOrSimulate(aria.damageSources().mobAttack(aria), 10);
		before = Levels.of(player).xp();
		hit(player, shared, 1000);
		int helped = Levels.of(player).xp() - before;
		player.discard();
		helper.assertTrue(rest > 0 && rest <= whole / 8 + 1, "utuh " + whole + ", sisa jatuh " + rest);
		helper.assertTrue(helped > whole * 0.7 && helped < whole * 0.8, "utuh " + whole + ", dibantu " + helped);
		helper.succeed();
	}

	@GameTest(maxTicks = 100)
	public void placesRunDry(GameTestHelper helper) {
		ServerPlayer player = player(helper, 5);
		int first = kill(helper, player, EntitySpawnReason.NATURAL), last = first;
		for (int i = 0; i < LevelRules.DRAINED; i++) {
			last = kill(helper, player, EntitySpawnReason.NATURAL);
		}
		Growth g = Levels.of(player);
		String place = g.places().keySet().iterator().next();
		long now = g.places().get(place).time();
		player.discard();
		helper.assertTrue(first > 0 && last == 0, "kill pertama " + first + ", ke-" + LevelRules.DRAINED + " " + last);
		double later = g.tired(place, now + (long) LevelRules.RECOVER * 25);
		helper.assertTrue(Math.abs(later - 25) < 0.01 && g.hunted("lain", now + (long) LevelRules.RECOVER * 60).places().size() == 1, "pulih menjadi " + later);
		helper.succeed();
	}

	@GameTest(maxTicks = 100)
	public void levelMakesStronger(GameTestHelper helper) {
		ServerPlayer player = player(helper, 1), other = player(helper, 1);
		float[] lost = new float[2];
		double[] speed = new double[2], health = new double[2];
		float[] pvp = new float[2];
		for (int i = 0; i < 2; i++) {
			command(player, "level atur " + (i == 0 ? 1 : 100));
			Mob mob = spawn(helper, EntityTypes.IRON_GOLEM, EntitySpawnReason.NATURAL);
			Streak.of(player).lose(); // kombo menambah damage
			hit(player, mob, 10);
			lost[i] = 100 - mob.getHealth();
			mob.discard();
			pvp[i] = Levels.boost(other, player.damageSources().playerAttack(player), 10);
			speed[i] = player.getAttributeValue(Attributes.MOVEMENT_SPEED);
			health[i] = player.getMaxHealth();
		}
		player.discard();
		other.discard();
		helper.assertTrue(Math.abs(lost[0] - 10) < 0.01 && Math.abs(lost[1] - 19.9) < 0.01, "damage " + lost[0] + " jadi " + lost[1]);
		helper.assertTrue(pvp[0] == 10 && pvp[1] == 10, "ke pemain lain " + pvp[1]);
		helper.assertTrue(health[0] == 20 && health[1] == 40 && Math.abs(speed[1] / speed[0] - 1.198) < 0.001, "nyawa " + health[1] + ", kecepatan x" + speed[1] / speed[0]);
		helper.succeed();
	}

	/** Disimpan, dibuka lagi, dan mati: level dan nyawa tambahannya tetap. Pemain dari world lama mulai dari level 1. */
	@GameTest(maxTicks = 100)
	public void levelIsKept(GameTestHelper helper) {
		ServerPlayer player = player(helper, 57);
		kill(helper, player, EntitySpawnReason.NATURAL);
		player.setHealth(player.getMaxHealth());
		CompoundTag saved = Cases.save(player);
		ServerPlayer again = helper.makeMockServerPlayerInLevel();
		Cases.load(again, saved);
		boolean kept = Levels.of(again).equals(Levels.of(player)) && again.getHealth() == 30 && again.getMaxHealth() == 30;
		float health = again.getHealth();
		ServerPlayer reborn = player.level().getServer().getPlayerList().respawn(player, false, net.minecraft.world.entity.Entity.RemovalReason.KILLED);
		boolean survived = Levels.of(reborn).level() == 57 && reborn.getHealth() == 30;
		String after = Levels.of(reborn).level() + " nyawa " + reborn.getHealth();
		saved.remove("fabric:attachments");
		saved.remove("attributes");
		saved.putFloat("Health", 20);
		ServerPlayer old = helper.makeMockServerPlayerInLevel();
		Cases.load(old, saved);
		boolean fresh = Levels.of(old).level() == 1 && old.getMaxHealth() == 20;
		List.of(again, reborn, old).forEach(net.minecraft.world.entity.Entity::discard);
		helper.assertTrue(kept, "berubah sesudah disimpan, nyawa " + health);
		helper.assertTrue(survived, "sesudah mati: level " + after);
		helper.assertTrue(fresh, "pemain lama tidak mulai dari level 1");
		helper.succeed();
	}

	@GameTest(maxTicks = 100)
	public void bossesPayOnce(GameTestHelper helper) {
		ServerPlayer player = player(helper, 10);
		int[] got = new int[3];
		for (int i = 0; i < 3; i++) {
			command(player, "level atur 10");
			Mob boss = ModMonsters.ROOT_WARDEN.create(helper.getLevel(), net.minecraft.world.entity.EntitySpawnReason.EVENT);
			if (i == 2) { // dari telur
				boss = spawn(helper, ModMonsters.ROOT_WARDEN, EntitySpawnReason.SPAWN_ITEM_USE);
			} else {
				boss.snapTo(player.getX(), player.getY(), player.getZ() + 3, 0, 0);
				helper.getLevel().addFreshEntity(boss);
			}
			hit(player, boss, 100_000);
			Growth g = Levels.of(player);
			got[i] = g.xp() + IntStream.range(10, g.level()).map(LevelRules::need).sum();
			boss.discard();
		}
		player.discard();
		helper.assertTrue(got[0] > LevelRules.need(10) && got[1] > 0 && got[1] <= got[0] / 4 + 1 && got[2] == 0, "pertama " + got[0] + ", lagi " + got[1] + ", telur " + got[2]);
		helper.succeed();
	}

	/** Nyawa Hydra ada di bagian tubuhnya; XP-nya tetap sampai, dan hanya sekali. */
	@GameTest(environment = Cases.BATCH + "level_hydra", maxTicks = 100)
	public void hydraPartsCount(GameTestHelper helper) {
		ServerPlayer player = player(helper, 95);
		Hydra hydra = ModMonsters.HYDRA.create(helper.getLevel(), net.minecraft.world.entity.EntitySpawnReason.EVENT);
		HydraPart part = new HydraPart(ModEntities.HYDRA_PART, helper.getLevel()) {
			@Override
			public Hydra owner() {
				return hydra;
			}
		};
		Levels.wounded(part, player.damageSources().playerAttack(player), 50);
		hydra.setHealth(0);
		Levels.wounded(hydra, hydra.damageSources().genericKill(), 1);
		Growth once = Levels.of(player);
		Levels.wounded(part, player.damageSources().playerAttack(player), 50);
		Growth twice = Levels.of(player);
		player.discard();
		helper.assertTrue(once.xp() > LevelRules.need(95) / 2 && once.equals(twice), "sekali " + once + ", sesudahnya " + twice);
		helper.succeed();
	}

	@GameTest(maxTicks = 100)
	public void newFloorsPayOnce(GameTestHelper helper) {
		ServerPlayer player = player(helper, 20);
		Levels.reached(player, 19);
		int first = Levels.of(player).xp();
		Levels.reached(player, 19);
		Levels.reached(player, 3);
		int again = Levels.of(player).xp();
		player.discard();
		helper.assertTrue(first > 0 && again == first, "pertama " + first + ", lagi " + again);
		helper.succeed();
	}
}
