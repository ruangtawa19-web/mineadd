package com.mineadd.item.gear;

import net.minecraft.world.entity.EntityTypes;
import com.mineadd.test.Cases;
import com.mineadd.Balance;
import com.mineadd.Mineadd;
import com.mineadd.dungeon.DungeonDrops;
import com.mineadd.magic.Streak;
import com.mineadd.magic.Vitals;
import com.mineadd.registry.ModEntities;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.zombie.Husk;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Perlengkapan baru: berkas data terbaca, dan tiap efek khas memberi angka yang dijanjikan. */
public class GearTests {
	private static ServerPlayer player(GameTestHelper helper, int high, Item held) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		Vec3 at = helper.absoluteVec(new Vec3(0, high, 0));
		player.snapTo(at.x, at.y, at.z, -90, 0); // menghadap +x
		player.setYHeadRot(-90);
		player.getAbilities().instabuild = false;
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(held));
		return player;
	}

	private static Husk husk(ServerLevel level, Vec3 at, float yaw) {
		Husk husk = EntityTypes.HUSK.create(level, net.minecraft.world.entity.EntitySpawnReason.EVENT);
		husk.getAttribute(Attributes.MAX_HEALTH).setBaseValue(200);
		husk.getAttribute(Attributes.ARMOR).setBaseValue(0);
		husk.setHealth(200);
		husk.setNoAi(true);
		husk.setNoGravity(true);
		husk.snapTo(at.x, at.y, at.z, yaw, 0);
		husk.setYBodyRot(yaw);
		husk.setYHeadRot(yaw);
		level.addFreshEntity(husk);
		return husk;
	}

	private static float lost(LivingEntity e) {
		return e.getMaxHealth() - e.getHealth();
	}

	private static boolean near(float a, float b) {
		return Math.abs(a - b) < 0.1f;
	}

	@GameTest(maxTicks = 100)
	public void everythingLoads(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		List<Item> raw = List.of(Gear.AZURE_SHARD, Gear.VENOM_FANG, Gear.CRYSTAL_HEART, Gear.EMBER_CORE, Gear.UMBRA_ESSENCE, Gear.WARDEN_BONE,
				Gear.GLOW_HORN, Gear.ANT_CARAPACE, Gear.SLAG_PLATE, Gear.HOUND_FANG, Gear.GRAVE_IRON, Gear.SHADE_CLAW, Gear.SOUL_FLAME, Gear.GARGOYLE_CORE, Gear.ORC_MEAT);
		for (Item item : Gear.all()) {
			var id = BuiltInRegistries.ITEM.getKey(item);
			// Masakan khusus panci tidak punya resep meja kerja
			var recipe = level.recipeAccess().byKey(ResourceKey.create(Registries.RECIPE, id)).or(() -> level.recipeAccess().byKey(ResourceKey.create(Registries.RECIPE, id.withPrefix("pot_"))));
			helper.assertTrue(raw.contains(item) == recipe.isEmpty(), "resep " + id);
			recipe.ifPresent(r -> helper.assertTrue(Cases.result(r.value(), helper.getLevel()).is(item), "hasil resep " + id));
		}
		for (String name : List.of("dungeon/azure", "dungeon/verdant", "dungeon/crystal", "dungeon/ember", "dungeon/umbra", "dungeon/warden", "chests/gear_upper", "chests/gear_deep")) {
			helper.assertTrue(level.getServer().reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE, Mineadd.id(name))) != LootTable.EMPTY, "tabel drop " + name);
		}
		// Tiap bahan yang jatuh harus terpakai di resep
		for (Item item : raw) {
			helper.assertTrue(level.recipeAccess().getRecipes().stream().anyMatch(r -> Cases.parts(r.value()).stream().anyMatch(i -> i.test(new ItemStack(item)))), item + " tidak terpakai di resep mana pun");
		}
		// Tiap monster Mineadd punya drop sendiri; bos memakai dungeon/warden
		for (EntityType<?> type : BuiltInRegistries.ENTITY_TYPE) {
			if (type.getCategory() == MobCategory.MONSTER && EntityType.getKey(type).getNamespace().equals(Mineadd.ID) && type != ModEntities.GRAVEWARDEN) {
				helper.assertTrue(level.getServer().reloadableRegistries().getLootTable(type.getDefaultLootTable().orElseThrow()) != LootTable.EMPTY, "tidak ada drop untuk " + type);
			}
		}
		int tagged = 0;
		for (String move : List.of("dagger", "spear", "greatsword", "scythe", "hammer", "bow", "staff")) {
			tagged += com.google.common.collect.Iterables.size(BuiltInRegistries.ITEM.getTagOrEmpty(TagKey.create(Registries.ITEM, Mineadd.id("gerak/" + move))));
		}
		helper.assertTrue(tagged == 51, "tag gerak berisi " + tagged);
		helper.assertTrue(level.getServer().getAdvancements().get(Mineadd.id("recipes/gear")) != null, "resep tidak akan muncul di buku resep");
		helper.succeed();
	}

	@GameTest(environment = Cases.BATCH + "gear_melee", maxTicks = 100)
	public void meleeWeapons(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		ServerPlayer player = player(helper, 40, Gear.AZURE_DAGGER);
		Vec3 at = player.position();
		Husk back = husk(level, at.add(2, 0, 0), -90), front = husk(level, at.add(0, 0, 20), 90);
		// Serangan sungguhan: tunggu ayunannya penuh lewat tick pemain sendiri
		for (int i = 0; i < 30; i++) {
			player.doTick();
		}
		player.snapTo(at.x, at.y, at.z, -90, 0);
		player.attack(back);
		float stabbed = lost(back);
		for (int i = 0; i < 30; i++) {
			player.doTick();
		}
		player.snapTo(at.x - 2, at.y, at.z + 20, -90, 0);
		Streak.of(player).lose();
		player.attack(front);
		float plain = lost(front);
		player.snapTo(at.x, at.y, at.z, -90, 0);

		// Pedang besar: pukulan pertama membakar, pukulan berikutnya meledak ke tetangga dan memadamkan
		Husk next = husk(level, at.add(3.5, 0, 0), 90);
		Streak.of(player).lose();
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Gear.EMBER_GREATSWORD));
		Gear.EMBER_GREATSWORD.hurtEnemy(player.getMainHandItem(), back, player);
		boolean lit = back.isOnFire() && lost(next) == 0;
		Gear.EMBER_GREATSWORD.hurtEnemy(player.getMainHandItem(), back, player);
		float burst = lost(next);
		boolean out = !back.isOnFire();

		// Sabit: tetangga di depan ikut kena, nyawa pulih sebanyak yang kena
		next.damageCooldownTime = 0;
		player.setHealth(10);
		Vitals.of(player).refill();
		Streak.of(player).lose();
		Gear.UMBRA_SCYTHE.hurtEnemy(new ItemStack(Gear.UMBRA_SCYTHE), back, player);
		float swept = lost(next) - burst, healed = player.getHealth() - 10;

		Gear.THORN_SPEAR.hurtEnemy(new ItemStack(Gear.THORN_SPEAR), back, player);
		boolean slowed = back.hasEffect(MobEffects.SLOWNESS);
		next.damageCooldownTime = back.damageCooldownTime = 0;
		int slammed = HammerItem.slam(player);
		List.of(back, front, next).forEach(Husk::discard);
		player.discard();
		helper.assertTrue(near(plain, GearBalance.DAGGER_DAMAGE) && near(stabbed, plain * 2), "belati depan " + plain + ", belakang " + stabbed);
		helper.assertTrue(lit && near(burst, GearBalance.BURST_DAMAGE) && out, "pedang besar " + lit + burst + out);
		helper.assertTrue(near(swept, GearBalance.SCYTHE_DAMAGE * GearBalance.SCYTHE_SPLASH) && near(healed, 2 * GearBalance.SCYTHE_HEAL), "sabit " + swept + ", pulih " + healed);
		helper.assertTrue(slowed && slammed == 2, "tombak " + slowed + ", palu kena " + slammed);
		helper.succeed();
	}

	/** Tiap pukulan memotong energi. Kalau habis, damagenya separuh dan efek khasnya tidak keluar. */
	@GameTest(environment = Cases.BATCH + "gear_energy", maxTicks = 100)
	public void meleeSpendsEnergy(GameTestHelper helper) {
		ServerPlayer player = player(helper, 140, Gear.THORN_SPEAR);
		Vec3 at = player.position();
		Husk foe = husk(helper.getLevel(), at.add(2, 0, 0), 90);
		int cost = ((WeaponItem) Gear.THORN_SPEAR).energy, hits = 0;
		Vitals vitals = Vitals.of(player);
		float full = 0, tired = 0;
		boolean poisoned = false, still = false;
		for (; hits < 20 && tired == 0; hits++) {
			for (int i = 0; i < 30; i++) {
				player.doTick();
			}
			player.snapTo(at.x, at.y, at.z, -90, 0);
			foe.setHealth(200);
			foe.damageCooldownTime = 0;
			foe.removeAllEffects();
			Streak.of(player).lose();
			boolean enough = vitals.energy() >= cost;
			player.attack(foe);
			if (enough) {
				full = lost(foe);
				poisoned = foe.hasEffect(MobEffects.SLOWNESS);
			} else {
				tired = lost(foe);
				still = foe.hasEffect(MobEffects.SLOWNESS);
			}
		}
		foe.discard();
		player.discard();
		helper.assertTrue(hits == Vitals.MAX / cost + 1, "energi habis sesudah " + hits + " pukulan, biaya " + cost);
		helper.assertTrue(near(full, GearBalance.SPEAR_DAMAGE) && near(tired, full * Balance.TIRED_DAMAGE) && poisoned && !still, "penuh " + full + ", lelah " + tired + ", efek " + poisoned + still);
		helper.succeed();
	}

	/** Enam pukulan sungguhan membentuk satu rantai: penutup keluar di yang ketiga dan keenam, dan klik yang terlalu cepat tidak memajukannya. */
	@GameTest(environment = Cases.BATCH + "gear_chain", maxTicks = 200)
	public void meleeChain(GameTestHelper helper) {
		ServerPlayer player = player(helper, 160, Gear.CINDER_SPEAR);
		Vec3 at = player.position();
		Husk foe = husk(helper.getLevel(), at.add(2, 0, 0), 90), beside = husk(helper.getLevel(), at.add(3.5, 0, 0), 90);
		StringBuilder steps = new StringBuilder();
		var chain = helper.startSequence();
		for (int hit = 0; hit < 6; hit++) {
			chain = chain.thenExecuteAfter(18, () -> {
				Vitals.of(player).refill();
				player.snapTo(at.x, at.y, at.z, -90, 0);
				for (int i = 0; i < 20; i++) {
					player.doTick();
				}
				player.snapTo(at.x, at.y, at.z, -90, 0);
				beside.setHealth(200);
				foe.damageCooldownTime = 0;
				Streak.of(player).lose();
				player.attack(foe);
				player.attack(foe); // klik kedua di tick yang sama
				steps.append(Math.round(lost(beside))).append(' ');
			});
		}
		chain.thenExecute(() -> {
			foe.discard();
			beside.discard();
			player.discard();
			int small = Math.round(GearBalance.CINDER_DAMAGE * Balance.FINISH_SMALL * (1 + Balance.STREAK_STEP)), big = Math.round(GearBalance.CINDER_DAMAGE * Balance.FINISH_BIG * (1 + Balance.STREAK_STEP));
			helper.assertTrue(steps.toString().equals("0 0 " + small + " 0 0 " + big + " "), "damage penutup ke musuh sebelah: " + steps);
		}).thenSucceed();
	}

	@GameTest(environment = Cases.BATCH + "gear_staff", maxTicks = 100)
	public void staffsSpendMana(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		ServerPlayer player = player(helper, 60, Gear.STAFF_STORM);
		Vec3 at = player.position();
		Vitals vitals = Vitals.of(player);
		boolean nothing = Gear.STAFF_STORM.cast(player);
		float untouched = vitals.mana();
		Husk near = husk(level, at.add(4, 0, 0), 90), beside = husk(level, at.add(5.5, 0, 0), 90), cow = husk(level, at.add(-4, 0, 0), 90);
		player.setHealth(10);
		StringBuilder wrong = new StringBuilder();
		StaffItem[] staffs = {Gear.STAFF_FROST, Gear.STAFF_EMBER, Gear.STAFF_STORM, Gear.STAFF_UMBRA};
		float[] first = {GearBalance.FROST_DAMAGE, GearBalance.EMBER_DAMAGE, GearBalance.STORM_DAMAGE, GearBalance.UMBRA_DAMAGE};
		float[] second = {GearBalance.FROST_DAMAGE, GearBalance.EMBER_DAMAGE, GearBalance.STORM_DAMAGE / 2, 0};
		int[] cost = {GearBalance.FROST_MANA, GearBalance.EMBER_MANA, GearBalance.STORM_MANA, GearBalance.UMBRA_MANA};
		for (int i = 0; i < staffs.length; i++) {
			near.setHealth(200);
			beside.setHealth(200);
			near.damageCooldownTime = beside.damageCooldownTime = 0;
			vitals.refill();
			Streak.of(player).lose(); // tanpa tambahan damage dari kombo tongkat sebelumnya
			boolean cast = staffs[i].cast(player), again = staffs[i].cast(player);
			if (!cast || again || !near(lost(near), first[i]) || !near(lost(beside), second[i] * (1 + Balance.STREAK_STEP)) || !near(100 - vitals.mana(), cost[i])) {
				wrong.append(staffs[i]).append(' ').append(cast).append(again).append(' ').append(lost(near)).append('/').append(lost(beside)).append(" mana ").append(vitals.mana()).append("; ");
			}
		}
		vitals.rest();
		vitals.capMana(5);
		boolean broke = Gear.STAFF_FROST.cast(player);
		float healed = player.getHealth() - 10, behind = lost(cow);
		List.of(near, beside, cow).forEach(Husk::discard);
		player.discard();
		helper.assertTrue(!nothing && untouched == 100, "petir tanpa sasaran tidak boleh memotong mana: " + untouched);
		helper.assertTrue(wrong.isEmpty(), wrong.toString());
		helper.assertTrue(!broke && near(healed, GearBalance.UMBRA_HEAL) && behind == 0, "mana kurang " + broke + ", pulih " + healed + ", di belakang " + behind);
		helper.succeed();
	}

	@GameTest(environment = Cases.BATCH + "gear_armor", maxTicks = 200)
	public void setBonuses(GameTestHelper helper) {
		ServerPlayer player = player(helper, 80, Items.STICK);
		EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
		for (int i = 0; i < 3; i++) {
			player.setItemSlot(slots[i], new ItemStack(Gear.EMBER_SET.get(i)));
		}
		player.setHealth(20);
		boolean three = GearArmorItem.wears(player, "ember");
		player.setItemSlot(slots[3], new ItemStack(Gear.EMBER_SET.get(3)));
		player.hurtOrSimulate(player.damageSources().lava(), 4);
		boolean immune = player.getHealth() == 20;
		for (int i = 0; i < 4; i++) {
			player.setItemSlot(slots[i], new ItemStack(Gear.UMBRA_SET.get(i)));
		}
		helper.assertTrue(!three && immune, "set bara: tiga bagian " + three + ", kebal lava " + immune);
		helper.runAfterDelay(45, () -> {
			boolean swift = player.hasEffect(MobEffects.SPEED);
			player.discard();
			helper.assertTrue(swift, "set umbra harus mempercepat");
			helper.succeed();
		});
	}

	@GameTest(environment = Cases.BATCH + "gear_bow", maxTicks = 400)
	public void bowShatters(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		ServerPlayer player = player(helper, 100, Gear.CRYSTAL_BOW);
		// Letak tes acak: sasaran bisa jatuh di chunk sebelah yang belum berjalan, dan panah di sana diam. Tunggu sampai aktif.
		ChunkPos from = ChunkPos.containing(player.blockPosition().offset(-3, 0, -3)), to = ChunkPos.containing(player.blockPosition().offset(9, 0, 4));
		ChunkPos.rangeClosed(from, to).forEach(c -> level.setChunkForced(c.x(), c.z(), true));
		Husk hit = husk(level, player.position().add(5, 0, 0), 90), beside = husk(level, player.position().add(6, 0, 1.8), 90);
		helper.startSequence()
				.thenWaitUntil(() -> Cases.active(helper, ChunkPos.rangeClosed(from, to)))
				.thenExecute(() -> {
					player.getInventory().add(new ItemStack(Items.ARROW, 4));
					ItemStack bow = player.getMainHandItem();
					bow.getItem().releaseUsing(bow, level, player, bow.getUseDuration(player) - 25);
				})
				.thenExecuteAfter(20, () -> {
					float direct = lost(hit), splash = lost(beside);
					hit.discard();
					beside.discard();
					player.discard();
					helper.assertTrue(direct > 6 && near(splash, GearBalance.BOW_SPLASH_DAMAGE), "panah " + direct + ", serpihan " + splash);
				})
				.thenSucceed();
	}

	@GameTest(environment = Cases.BATCH + "gear_drops", maxTicks = 100)
	public void monstersDropMaterials(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		Vec3 at = helper.absoluteVec(new Vec3(0, 120, 0));
		level.setBlockAndUpdate(BlockPos.containing(at).below(), Blocks.STONE.defaultBlockState());
		Husk husk = husk(level, at, 0);
		for (int i = 0; i < 400; i++) {
			DungeonDrops.drop(level, husk, level.damageSources().generic(), "azure");
		}
		List<ItemEntity> found = level.getEntitiesOfClass(ItemEntity.class, new AABB(at, at).inflate(4));
		int shards = found.stream().filter(e -> e.getItem().is(Gear.AZURE_SHARD)).mapToInt(e -> e.getItem().getCount()).sum();
		found.forEach(ItemEntity::discard);
		husk.discard();
		level.setBlockAndUpdate(BlockPos.containing(at).below(), Blocks.AIR.defaultBlockState());
		// Rata-rata 0,35 x 1,5 = 210 dari 400 monster
		helper.assertTrue(shards > 140 && shards < 290, "serpihan dari 400 monster: " + shards);
		helper.succeed();
	}

	private static Map<Item, Integer> roll(ServerLevel level, String mob, LivingEntity victim, ServerPlayer killer, int times) {
		Map<Item, Integer> found = new HashMap<>();
		LootTable table = level.getServer().reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE, Mineadd.id("entities/" + mob)));
		LootParams params = new LootParams.Builder(level).withParameter(LootContextParams.THIS_ENTITY, victim).withParameter(LootContextParams.ORIGIN, victim.position())
				.withParameter(LootContextParams.DAMAGE_SOURCE, level.damageSources().playerAttack(killer)).withParameter(LootContextParams.ATTACKING_ENTITY, killer)
				.withParameter(LootContextParams.LAST_DAMAGE_PLAYER, killer).create(LootContextParamSets.ENTITY);
		for (int i = 0; i < times; i++) {
			table.getRandomItems(params, stack -> {
				found.merge(stack.getItem(), stack.getCount(), Integer::sum);
				if (stack.isDamageableItem() && stack.getDamageValue() == 0) {
					found.merge(Items.BARRIER, 1, Integer::sum); // perlengkapan bekas pakai tidak boleh utuh
				}
			});
		}
		return found;
	}

	@GameTest(environment = Cases.BATCH + "gear_mob_drops", maxTicks = 100)
	public void mobsDropWhatTheyCarry(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		ServerPlayer player = player(helper, 140, Items.STICK);
		Husk husk = husk(level, player.position().add(3, 0, 0), 0);
		Map<Item, Integer> knight = roll(level, "grave_knight", husk, player, 1000), orc = roll(level, "orc", husk, player, 1000), miner = roll(level, "lost_miner", husk, player, 1000);
		int worn = Gear.GRAVE_SET.stream().mapToInt(i -> knight.getOrDefault(i, 0)).sum() + knight.getOrDefault(Gear.GRAVE_BLADE, 0) + knight.getOrDefault(Gear.GRAVE_SHIELD, 0);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Gear.ORC_CLEAVER));
		int butchered = roll(level, "orc", husk, player, 1000).getOrDefault(Gear.ORC_MEAT, 0);
		husk.igniteForTicks(100);
		husk.setSharedFlagOnFire(true);
		Map<Item, Integer> burnt = roll(level, "orc", husk, player, 100);
		husk.discard();
		player.discard();
		helper.assertTrue(worn > 80 && worn < 165 && Gear.GRAVE_SET.stream().allMatch(knight::containsKey), "perlengkapan dari 1000 ksatria: " + worn);
		helper.assertTrue(!knight.containsKey(Items.BARRIER) && !orc.containsKey(Items.BARRIER) && !miner.containsKey(Items.BARRIER), "perlengkapan jatuh dalam keadaan utuh");
		helper.assertTrue(orc.get(Gear.ORC_MEAT) > 1800 && orc.get(Gear.ORC_MEAT) < 2200 && orc.containsKey(Gear.ORC_CLEAVER), "daging dari 1000 orc: " + orc);
		helper.assertTrue(butchered - orc.get(Gear.ORC_MEAT) > 800, "golok jagal: " + butchered);
		helper.assertTrue(!burnt.containsKey(Gear.ORC_MEAT) && burnt.containsKey(Gear.ORC_STEAK), "orc terbakar harus memberi daging matang: " + burnt);
		helper.assertTrue(miner.containsKey(Gear.MINER_HELMET) && miner.containsKey(Gear.MINER_PICK), "penambang: " + miner);
		helper.succeed();
	}

	@GameTest(environment = Cases.BATCH + "gear_food", maxTicks = 200)
	public void dishesAndHelmet(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		ServerPlayer player = player(helper, 160, Items.STICK);
		Vitals.of(player).capMana(20);
		player.getFoodData().setFoodLevel(2);
		ItemStack left = new ItemStack(Gear.RABBIT_SOUP).finishUsingItem(level, player);
		float mana = Vitals.of(player).mana();
		int hunger = player.getFoodData().getFoodLevel();
		new ItemStack(Gear.HERO_FEAST).finishUsingItem(level, player);
		float health = player.getMaxHealth();
		player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Gear.MINER_HELMET));
		helper.assertTrue(near(mana, 60) && hunger == 11 && left.is(Items.BOWL), "sup: mana " + mana + ", lapar " + hunger + ", sisa " + left);
		helper.assertTrue(health == 28 && player.hasEffect(MobEffects.STRENGTH), "jamuan: nyawa penuh " + health);
		helper.runAfterDelay(25, () -> {
			boolean sees = player.hasEffect(MobEffects.NIGHT_VISION);
			for (int i = 0; i < 4; i++) {
				player.setItemSlot(new EquipmentSlot[] {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}[i], new ItemStack(Gear.GRAVE_SET.get(i)));
			}
			player.setHealth(6);
			helper.runAfterDelay(25, () -> {
				boolean stands = player.hasEffect(MobEffects.RESISTANCE);
				player.discard();
				helper.assertTrue(sees && stands, "helm penambang " + sees + ", set makam " + stands);
				helper.succeed();
			});
		});
	}
}
