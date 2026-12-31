package com.mineadd.test;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mineadd.Mineadd;
import com.mineadd.combat.Flaw;
import com.mineadd.entity.monster.CaveMob;
import com.mineadd.entity.monster.HydraMobs;
import com.mineadd.entity.monster.UmbraMobs;
import com.mineadd.registry.ModEntities;
import com.mineadd.registry.ModMonsters;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestGenerator;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestFunction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Monster gua: tiap serangan harus kena yang diam, meleset dari yang menghindar, dan tidak merusak bloknya. Sasarannya babi yang tidak bergerak. */
public class MonsterTests implements FabricGameTest {
	private static final Vec3 MOB = new Vec3(3.5, 1, 1.5), PREY = new Vec3(3.5, 1, 5.5);

	private static CaveMob mob(GameTestHelper helper, String name, Vec3 at) {
		CaveMob mob = ModMonsters.ALL.get(name).create(helper.getLevel());
		Vec3 world = helper.absoluteVec(at);
		mob.moveTo(world.x, world.y, world.z, 0, 0);
		mob.setPersistenceRequired();
		helper.getLevel().addFreshEntity(mob);
		return mob;
	}

	private static Mob prey(GameTestHelper helper, Vec3 at) {
		Mob pig = helper.spawn(EntityType.PIG, at);
		pig.setNoAi(true);
		pig.getAttribute(Attributes.MAX_HEALTH).setBaseValue(400);
		pig.setHealth(400);
		pig.setPersistenceRequired();
		pig.setYRot(180);
		return pig;
	}

	private static void arena(GameTestHelper helper) {
		for (int x = 0; x < 8; x++) {
			for (int z = 0; z < 8; z++) {
				helper.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
				for (int y = 1; y < 5; y++) {
					helper.setBlock(new BlockPos(x, y, z), x == 0 || x == 7 || z == 0 || z == 7 ? Blocks.GLASS : Blocks.AIR);
				}
			}
		}
	}

	private static void intact(GameTestHelper helper) {
		for (int x = 0; x < 8; x++) {
			for (int z = 0; z < 8; z++) {
				helper.assertBlockPresent(Blocks.STONE, new BlockPos(x, 0, z));
			}
		}
	}

	private static Vec3 beside(CaveMob mob) {
		return new Vec3(MOB.x, 1, MOB.z + mob.getBbWidth() / 2 + 1);
	}

	@GameTestGenerator
	public Collection<TestFunction> everyMob() {
		List<TestFunction> tests = new ArrayList<>();
		for (String name : ModMonsters.ALL.keySet()) {
			tests.add(test(name, "attack_hits", 200, helper -> attackHits(helper, name)));
			tests.add(test(name, "fights_alone", 700, helper -> fightsAlone(helper, name)));
			if (!name.equals("killer_ant")) {
				tests.add(test(name, "special_hits", 300, helper -> specialHits(helper, name)));
			}
			if (List.of("coral_crab", "plague_toad", "snow_ape", "storm_ibex").contains(name)) {
				tests.add(test(name, "special_misses", 300, helper -> specialMisses(helper, name)));
			}
			if (!name.equals("shard_archer") && !name.equals("soul_lantern")) {
				tests.add(test(name, "attack_misses", 200, helper -> attackMisses(helper, name)));
			}
		}
		return tests;
	}

	private static TestFunction test(String mob, String what, int timeout, java.util.function.Consumer<GameTestHelper> body) {
		return new TestFunction("cave_mobs", "monstertests." + mob + "_" + what, EMPTY_STRUCTURE, timeout, 0, true, body);
	}

	private static void attackHits(GameTestHelper helper, String name) {
		arena(helper);
		CaveMob mob = mob(helper, name, MOB);
		Mob pig = prey(helper, beside(mob));
		mob.setTarget(pig);
		mob.startAttack();
		helper.succeedWhen(() -> helper.assertTrue(pig.getHealth() < 400, "serangan biasa tidak kena"));
	}

	private static void attackMisses(GameTestHelper helper, String name) {
		arena(helper);
		CaveMob mob = mob(helper, name, MOB);
		Mob pig = prey(helper, beside(mob));
		mob.setTarget(pig);
		mob.startAttack();
		helper.runAfterDelay(4, () -> {
			Vec3 away = helper.absoluteVec(new Vec3(5.8, 1, 6));
			pig.teleportTo(away.x, away.y, away.z);
		});
		helper.runAfterDelay(12, () -> {
			helper.assertTrue(pig.getHealth() == 400, "serangan biasa kena padahal sasarannya sudah menjauh");
			helper.succeed();
		});
	}

	private static void specialHits(GameTestHelper helper, String name) {
		arena(helper);
		CaveMob mob = mob(helper, name, MOB);
		boolean near = List.of("lost_miner", "spore_creeper", "slag_zombie", "magma_creeper", "ember_hound", "grave_knight", "soul_lantern", "orc", "coral_crab").contains(name);
		Mob pig = prey(helper, near ? beside(mob).add(0, 0, 0.6) : PREY);
		mob.setTarget(pig);
		mob.startSpecial();
		helper.succeedWhen(() -> {
			helper.assertTrue(pig.getHealth() < 400, "jurus tidak kena");
			intact(helper);
		});
	}

	/** Menyingkir ke samping sesudah arahnya terkunci harus cukup. */
	private static void specialMisses(GameTestHelper helper, String name) {
		arena(helper);
		CaveMob mob = mob(helper, name, MOB);
		Mob pig = prey(helper, new Vec3(1.8, 1, 5));
		mob.setTarget(pig);
		mob.startSpecial();
		helper.runAfterDelay(mob.specialMove().hit() - 1, () -> {
			mob.setTarget(null);
			Vec3 away = helper.absoluteVec(new Vec3(6, 1, 5));
			pig.teleportTo(away.x, away.y, away.z);
			mob.setTarget(pig);
		});
		helper.runAfterDelay(mob.specialMove().length() + 2, () -> {
			helper.assertTrue(pig.getHealth() == 400, "jurusnya kena padahal sasarannya sudah menyingkir");
			helper.succeed();
		});
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200)
	public void rollingPangolinIsArmoured(GameTestHelper helper) {
		arena(helper);
		HydraMobs.StonePangolin roller = (HydraMobs.StonePangolin) mob(helper, "stone_pangolin", MOB);
		roller.setTarget(prey(helper, PREY));
		roller.getAttribute(Attributes.ARMOR).setBaseValue(0);
		roller.startSpecial();
		helper.runAfterDelay(15, () -> {
			helper.assertTrue(roller.curled(), "harus sudah menggulung");
			float before = roller.getHealth();
			roller.hurtOrSimulate(helper.getLevel().damageSources().mobAttack(prey(helper, new Vec3(1.5, 1, 1.5))), 10);
			helper.assertTrue(before - roller.getHealth() > 2 && before - roller.getHealth() < 4, "sisiknya harus menahan 70%, hilang " + (before - roller.getHealth()));
			helper.succeed();
		});
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200)
	public void tonguePullsItsPrey(GameTestHelper helper) {
		arena(helper);
		CaveMob toad = mob(helper, "plague_toad", MOB);
		LivingEntity pig = helper.spawn(EntityType.PIG, new Vec3(3.5, 1, 4.6));
		pig.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0);
		toad.setTarget(pig);
		toad.startSpecial();
		double before = pig.distanceTo(toad);
		helper.succeedWhen(() -> helper.assertTrue(pig.hasEffect(MobEffects.POISON) && pig.distanceTo(toad) < before - 0.8, "mangsanya tidak tertarik, jarak " + pig.distanceTo(toad)));
	}

	/** Tanpa disuruh: mengejar, memilih serangan, dan melukai. */
	private static void fightsAlone(GameTestHelper helper, String name) {
		arena(helper);
		CaveMob mob = mob(helper, name, MOB);
		Mob pig = prey(helper, PREY);
		mob.setTarget(pig);
		helper.succeedWhen(() -> {
			helper.assertTrue(pig.getHealth() < 400, "tidak pernah melukai sasarannya, jarak " + mob.distanceTo(pig));
			mob.discard();
		});
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void everyMobIsComplete(GameTestHelper helper) throws Exception {
		helper.assertTrue(ModMonsters.ALL.size() == 23, "jumlah monster " + ModMonsters.ALL.size());
		for (Map.Entry<String, EntityType<? extends CaveMob>> e : ModMonsters.ALL.entrySet()) {
			String name = e.getKey();
			JsonObject moves = json("assets/mineadd/geckolib/animations/" + name + ".animation.json").getAsJsonObject("animations");
			for (String move : List.of("idle", "walk", "attack", "special", "death")) {
				helper.assertTrue(moves.has(move), name + " tidak punya animasi " + move);
			}
			for (String file : List.of("assets/mineadd/geckolib/models/" + name + ".geo.json", "assets/mineadd/textures/entity/" + name + ".png",
					"assets/mineadd/textures/entity/" + name + "_glowmask.png", "assets/mineadd/models/item/" + name + "_spawn_egg.json")) {
				helper.assertTrue(MonsterTests.class.getClassLoader().getResource(file) != null, file + " tidak ada");
			}
			for (String lang : List.of("id_id", "en_us")) {
				JsonObject words = json("assets/mineadd/lang/" + lang + ".json");
				helper.assertTrue(words.has("entity.mineadd." + name) && words.has("item.mineadd." + name + "_spawn_egg"), name + " belum punya nama " + lang);
			}
		}
		helper.succeed();
	}

	private static JsonObject json(String path) throws Exception {
		try (InputStreamReader in = new InputStreamReader(MonsterTests.class.getClassLoader().getResourceAsStream(path), java.nio.charset.StandardCharsets.UTF_8)) {
			return JsonParser.parseReader(in).getAsJsonObject();
		}
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200)
	public void sporesLinger(GameTestHelper helper) {
		arena(helper);
		CaveMob creeper = mob(helper, "spore_creeper", MOB);
		creeper.startSpecial();
		Mob[] late = {null};
		helper.runAfterDelay(45, () -> {
			helper.assertTrue(creeper.isRemoved(), "creeper harus habis meledak");
			intact(helper);
			helper.assertBlockPresent(Blocks.GLASS, new BlockPos(3, 1, 0));
			late[0] = prey(helper, new Vec3(4, 1, 2.5));
			late[0].setNoAi(true);
			creeper.setTarget(late[0]);
		});
		helper.succeedWhen(() -> helper.assertTrue(late[0] != null && late[0].hasEffect(MobEffects.POISON), "awan racun tidak bekerja"));
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void shieldOnlyCoversTheFront(GameTestHelper helper) {
		arena(helper);
		UmbraMobs.GraveKnight knight = (UmbraMobs.GraveKnight) mob(helper, "grave_knight", new Vec3(3.5, 1, 3.5));
		knight.yBodyRot = 0;
		DamageSource front = helper.getLevel().damageSources().mobAttack(prey(helper, new Vec3(3.5, 1, 5.5)));
		DamageSource back = helper.getLevel().damageSources().mobAttack(prey(helper, new Vec3(3.5, 1, 1.5)));
		helper.assertTrue(knight.guards(front), "dari depan harus tertahan");
		helper.assertFalse(knight.guards(back), "dari belakang harus tembus");
		knight.startAttack();
		helper.assertFalse(knight.guards(front), "perisai harus terbuka saat dia menyerang");
		helper.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200)
	public void gargoyleTurnsToStoneOnce(GameTestHelper helper) {
		arena(helper);
		CaveMob gargoyle = mob(helper, "gargoyle", new Vec3(3.5, 1, 3.5));
		float low = gargoyle.getMaxHealth() * 0.4f;
		gargoyle.setHealth(low);
		helper.runAfterDelay(20, () -> helper.assertTrue(gargoyle.frozen(), "harus membatu"));
		helper.runAfterDelay(100, () -> {
			helper.assertFalse(gargoyle.frozen(), "harus lepas dari batu");
			helper.assertTrue(gargoyle.getHealth() > low * 1.3f, "HP tidak pulih: " + gargoyle.getHealth());
			gargoyle.setHealth(low);
		});
		helper.runAfterDelay(110, () -> {
			helper.assertFalse(gargoyle.frozen(), "membatu hanya sekali");
			helper.succeed();
		});
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200)
	public void slagLosesItsPlates(GameTestHelper helper) {
		arena(helper);
		CaveMob slag = mob(helper, "slag_zombie", MOB);
		double speed = slag.getAttributeValue(Attributes.MOVEMENT_SPEED);
		slag.setHealth(slag.getMaxHealth() * 0.4f);
		helper.runAfterDelay(5, () -> {
			helper.assertTrue(slag.getArmorValue() == 0 && slag.getAttributeValue(Attributes.MOVEMENT_SPEED) > speed, "lempengnya harus rontok");
			helper.succeed();
		});
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 300)
	public void dyingAntRalliesOthers(GameTestHelper helper) {
		arena(helper);
		CaveMob ant = mob(helper, "killer_ant", MOB), friend = mob(helper, "root_zombie", new Vec3(5.5, 1, 1.8));
		ant.setTarget(prey(helper, PREY));
		ant.setHealth(ant.getMaxHealth() * 0.4f);
		helper.succeedWhen(() -> helper.assertTrue(friend.hasEffect(MobEffects.STRENGTH), "kawannya tidak disemangati"));
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200)
	public void stalkerComesOutBehind(GameTestHelper helper) {
		arena(helper);
		CaveMob stalker = mob(helper, "shade_stalker", MOB);
		LivingEntity pig = prey(helper, new Vec3(3.5, 1, 4.5));
		stalker.setTarget(pig);
		stalker.startSpecial();
		helper.runAfterDelay(13, () -> helper.assertFalse(stalker.hurtOrSimulate(helper.getLevel().damageSources().magic(), 5), "saat tenggelam tidak boleh terluka"));
		helper.runAfterDelay(19, () -> {
			helper.assertTrue(stalker.getZ() > pig.getZ() + 1, "harus muncul di belakang mangsanya");
			helper.succeed();
		});
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200)
	public void rabbitIsDizzyAfterHittingAWall(GameTestHelper helper) {
		arena(helper);
		CaveMob rabbit = mob(helper, "horn_rabbit", MOB);
		rabbit.startSpecial();
		helper.runAfterDelay(29, () -> {
			helper.assertFalse(rabbit.isActing(), "serudukannya harus berhenti di dinding");
			helper.succeed();
		});
	}

	/** Tiap monster dan bos harus punya kelemahan elemen dan keadaan yang membuka critical. */
	@GameTest(template = EMPTY_STRUCTURE)
	public void everyMonsterHasAWeakness(GameTestHelper helper) {
		List<String> bare = new ArrayList<>();
		ModMonsters.ALL.forEach((name, type) -> {
			if (Flaw.of(type) == null) {
				bare.add(name + " tanpa critical");
			}
		});
		List<EntityType<?>> all = new ArrayList<>(ModMonsters.ALL.values());
		all.addAll(ModMonsters.BOSSES.values());
		all.add(ModEntities.GRAVEWARDEN);
		for (EntityType<?> type : all) {
			boolean weak = type == ModMonsters.HYDRA_HEAD || type == ModMonsters.HYDRA // disimpan, dan Hydra yang dipukul lewat HydraPart
					|| type.builtInRegistryHolder().tags().anyMatch(tag -> tag.location().getPath().startsWith("lemah/"));
			if (!weak) {
				bare.add(type.toShortString() + " tanpa kelemahan elemen");
			}
		}
		helper.assertTrue(bare.isEmpty(), bare.toString());
		helper.succeed();
	}

	/** Pukulan yang sama: dari depan biasa, dari belakang satu setengah kali. */
	@GameTest(template = EMPTY_STRUCTURE)
	public void backstabIsCritical(GameTestHelper helper) {
		arena(helper);
		CaveMob ant = mob(helper, "killer_ant", new Vec3(3.5, 1, 3.5));
		ant.setNoAi(true);
		ant.getAttribute(Attributes.MAX_HEALTH).setBaseValue(400);
		ant.getAttribute(Attributes.ARMOR).setBaseValue(0);
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		float[] lost = new float[2];
		for (int i = 0; i < 2; i++) {
			Vec3 at = helper.absoluteVec(new Vec3(3.5, 1, i == 0 ? 5.5 : 1.5));
			player.moveTo(at.x, at.y, at.z);
			ant.setYBodyRot(0); // menghadap z positif
			ant.setHealth(400);
			ant.damageCooldownTime = 0;
			ant.hurtOrSimulate(player.damageSources().playerAttack(player), 10);
			lost[i] = 400 - ant.getHealth();
		}
		player.discard();
		helper.assertTrue(Math.abs(lost[0] - 10) < 0.01 && Math.abs(lost[1] - 15) < 0.01, "depan " + lost[0] + ", belakang " + lost[1]);
		helper.succeed();
	}

	/** Item tanpa berkas model tampil sebagai kotak ungu hitam, dan itu hanya jadi peringatan di log. */
	@GameTest(template = EMPTY_STRUCTURE)
	public void everyItemHasModel(GameTestHelper helper) {
		List<String> missing = BuiltInRegistries.ITEM.keySet().stream().filter(id -> id.getNamespace().equals(Mineadd.ID)).map(Identifier::getPath)
				.filter(name -> Mineadd.class.getResource("/assets/mineadd/models/item/" + name + ".json") == null).toList();
		helper.assertTrue(missing.isEmpty(), "tanpa model: " + missing);
		helper.succeed();
	}
}
