package com.mineadd.magic.art;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityTypes;
import com.mineadd.test.Cases;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mineadd.Balance;
import com.mineadd.Mineadd;
import com.mineadd.item.gear.Gear;
import com.mineadd.level.Levels;
import com.mineadd.magic.Skill;
import com.mineadd.magic.Skills;
import com.mineadd.magic.Streak;
import com.mineadd.magic.Vitals;
import com.mineadd.magic.Wands;
import com.mineadd.magic.Weapon;
import com.mineadd.magic.craft.Affinity;
import com.mineadd.magic.craft.Blow;
import com.mineadd.magic.craft.Formula;
import com.mineadd.magic.craft.Power;
import com.mineadd.net.GradePayload;
import com.mineadd.registry.ModEntities;
import com.mineadd.registry.ModItems;
import com.mineadd.registry.ModParticles.Element;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Buku Jurus: daftarnya utuh dan bernama, tiap bentuk kena sebanyak yang tertulis, rank tidak bisa di-farming, dan tongkat benar memperkuat. */
public class ArtTests {
	private static final float LIFE = 100_000;

	private static ServerPlayer player(GameTestHelper helper, int high, Item held) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		Vec3 at = helper.absoluteVec(new Vec3(0.5, high, 0.5));
		player.snapTo(at.x, at.y, at.z, -90, 0); // menghadap +x
		player.setYHeadRot(-90);
		player.setGameMode(GameType.SURVIVAL);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(held));
		return player;
	}

	/** Pemain tiruan yang tertinggal membuat mob tes lain hilang sendiri. */
	private static void leave(ServerPlayer player) {
		player.level().getServer().getPlayerList().remove(player);
	}

	private static Mob foe(ServerLevel level, EntityType<? extends Mob> type, Vec3 at, EntitySpawnReason reason) {
		Mob mob = type.spawn(level, BlockPos.containing(at), reason);
		mob.getAttribute(Attributes.MAX_HEALTH).setBaseValue(LIFE);
		mob.getAttribute(Attributes.ARMOR).setBaseValue(0);
		mob.setHealth(LIFE);
		mob.setNoAi(true);
		mob.setNoGravity(true);
		mob.setOnGround(true);
		mob.snapTo(at.x, at.y, at.z, 90, 0);
		return mob;
	}

	private static void fill(ServerLevel level, BlockPos from, BlockPos to, Block block) {
		BlockPos.betweenClosed(from, to).forEach(p -> level.setBlock(p, block.defaultBlockState(), 2));
	}

	private static Item weapon(Weapon weapon) {
		return switch (weapon) {
			case STAFF -> ModItems.WAND_BEGINNER;
			case SWORD -> Items.IRON_SWORD;
			case GREATSWORD -> Gear.EMBER_GREATSWORD;
			case DAGGER -> Gear.AZURE_DAGGER;
			case AXE -> Items.IRON_AXE;
			case HAMMER -> Gear.WARDEN_HAMMER;
			case SPEAR -> Gear.THORN_SPEAR;
			case SCYTHE -> Gear.UMBRA_SCYTHE;
			case BOW -> Items.BOW;
			case CROSSBOW -> Items.CROSSBOW;
		};
	}

	@GameTest(maxTicks = 100)
	public void everyArtIsNamedAndAffordable(GameTestHelper helper) throws IOException {
		List<Art> all = Art.all();
		Set<String> ids = new HashSet<>(), names = new HashSet<>(), keys = new HashSet<>();
		for (Art art : all) {
			helper.assertTrue(ids.add(art.id()), "id kembar: " + art.id());
			helper.assertTrue(art.equals(Art.byId(art.id())), "id tidak kembali sama: " + art.id());
			helper.assertTrue(art.price() > 0 && art.price() <= Vitals.MAX, art.id() + " berharga " + art.price());
		}
		long skills = all.stream().filter(a -> !a.form().spell()).count(), fused = all.stream().filter(a -> a.second() != null).count();
		Mineadd.LOG.info("[jurus] {} jurus: {} skill senjata, {} spell satu elemen, {} spell gabungan, dari {} bentuk", all.size(), skills, all.size() - skills - fused, fused, Form.values().length);
		helper.assertTrue(skills == 54 * 3 && fused == 18 * 12 && all.size() == 594, "jumlahnya " + all.size());
		for (Weapon weapon : Weapon.values()) {
			helper.assertTrue(Form.of(weapon).size() >= 6 && Weapon.of(new ItemStack(weapon(weapon))) == weapon, "skill " + weapon);
		}
		for (Element element : Formula.ELEMENTS) {
			helper.assertTrue(Art.FUSIONS.stream().filter(pair -> pair.contains(element)).count() == 2, element + " harus punya dua gabungan");
		}
		for (String bad : List.of("", "meteor", "meteor/", "meteor/steel", "meteor/fire+fire", "meteor/fire+water", "meteor/stone+fire", "twin_cut/water", "twin_cut/holy+frost", "meteor/fire+stone+wind", "nuklir/fire")) {
			helper.assertTrue(Art.byId(bad) == null, "jurus palsu diterima: " + bad);
		}
		for (Form form : Form.values()) {
			keys.add("mineadd.form." + form.id());
			keys.add("mineadd.form." + form.id() + ".desc");
			keys.add("mineadd.weapon." + form.weapon.id());
			keys.add("mineadd.area." + form.area.id());
			helper.assertTrue(ArtTests.class.getResource("/assets/mineadd/textures/gui/sprites/craft/" + form.id() + ".png") != null, "tidak ada ikon " + form.id());
		}
		all.stream().filter(a -> a.second() != null).forEach(a -> keys.add("mineadd.fusion." + a.id().split("/")[1].replace('+', '_')));
		for (Element element : Element.values()) {
			keys.add("mineadd.element." + Formula.id(element));
			keys.add("mineadd.element." + Formula.id(element) + ".desc");
			helper.assertTrue(ArtTests.class.getResource("/assets/mineadd/textures/gui/sprites/craft/element/" + Formula.id(element) + ".png") != null, "tidak ada ikon elemen " + element);
		}
		Gear.WANDS.forEach(wand -> keys.add(wand.getDescriptionId()));
		for (String lang : List.of("id_id", "en_us")) {
			try (var in = new InputStreamReader(ArtTests.class.getResourceAsStream("/assets/mineadd/lang/" + lang + ".json"), StandardCharsets.UTF_8)) {
				JsonObject text = JsonParser.parseReader(in).getAsJsonObject();
				keys.forEach(key -> helper.assertTrue(text.has(key), lang + " tidak punya " + key));
				names.clear();
				for (Art art : all) {
					String name = text.get("mineadd.form." + art.form().id()).getAsString() + "|" + (art.second() == null ? text.get("mineadd.element." + Formula.id(art.first()))
							: text.get("mineadd.fusion." + art.id().split("/")[1].replace('+', '_'))).getAsString();
					helper.assertTrue(names.add(art.form().weapon + name), lang + " nama kembar: " + name);
				}
			}
		}
		helper.succeed();
	}

	@GameTest(maxTicks = 100)
	public void ranksOnlyGrowStronger(GameTestHelper helper) {
		for (Rank rank : Rank.values()) {
			Rank next = rank.next();
			helper.assertTrue(Rank.of(rank.need) == rank && (next == null || next.need > rank.need && next.damage > rank.damage && next.size > rank.size && Rank.of(next.need - 1) == rank), "rank " + rank);
		}
		helper.assertTrue(Rank.of(Integer.MAX_VALUE) == Rank.SSS && Rank.SSS.next() == null, "rank tertinggi");
		helper.succeed();
	}

	@GameTest(maxTicks = 100)
	public void everyElementHasThreeWands(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		Set<String> seen = new HashSet<>();
		List<String> wrong = new ArrayList<>();
		for (Item item : BuiltInRegistries.ITEM) {
			ItemStack stack = new ItemStack(item);
			Wands.Wand wand = Wands.of(stack);
			if (wand == null) {
				continue;
			}
			player.setItemInHand(InteractionHand.MAIN_HAND, stack);
			seen.add(wand.tier() + " " + wand.element());
			int tier = wand.tier().ordinal();
			Element other = wand.element() == Element.FIRE ? Element.SHADOW : Element.FIRE;
			boolean cheap = Wands.mana(player, 100, wand.element(), null) == (wand.tier() == Wands.Tier.LEGEND ? 85 : 100) && Wands.mana(player, 100, other, null) == 100;
			if (!stack.is(Wands.TAG) || !Wands.holds(player) || Weapon.of(stack) != Weapon.STAFF || Wands.power(player, wand.element(), null) != Balance.WAND_OWN[tier]
					|| Wands.power(player, other, null) != Balance.WAND_ANY[tier] || Wands.power(player, other, wand.element()) != Balance.WAND_OWN[tier] || !cheap) {
				wrong.add(item.toString());
			}
			if (helper.getLevel().recipeAccess().byKey(ResourceKey.create(Registries.RECIPE, BuiltInRegistries.ITEM.getKey(item))).isEmpty()) {
				wrong.add(item + " tanpa resep");
			}
		}
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.WAND_BEGINNER));
		boolean plain = Wands.holds(player) && Wands.power(player, Element.FIRE, null) == 1;
		leave(player);
		helper.assertTrue(wrong.isEmpty(), wrong.toString());
		helper.assertTrue(seen.size() == 36 && plain, "tingkat dan elemen: " + seen.size() + ", Tongkat Pemula polos: " + plain);
		helper.succeed();
	}

	/** Tiap bentuk baru dipakai sekali dengan elemen tanpa efek: damage ke musuh di depan harus sama dengan yang tertulis di Buku Jurus. */
	@GameTest(environment = Cases.BATCH + "art_forms", maxTicks = 9000)
	public void everyFormHitsAsPromised(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		ServerPlayer player = player(helper, 180, Items.STICK);
		BlockPos feet = player.blockPosition(), low = feet.offset(-6, -1, -6), high = feet.offset(14, 6, 6);
		ChunkPos from = ChunkPos.containing(low), to = ChunkPos.containing(high);
		ChunkPos.rangeClosed(from, to).forEach(c -> level.setChunkForced(c.x(), c.z(), true));
		fill(level, low, new BlockPos(high.getX(), low.getY(), high.getZ()), Blocks.STONE);
		fill(level, feet.offset(4, 0, -6), feet.offset(4, 6, 6), Blocks.STONE);
		Vec3 at = player.position();
		Mob[] mobs = new Mob[3];
		StringBuilder wrong = new StringBuilder();
		float[] promised = {0};
		GameTestSequence steps = helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(ChunkPos.rangeClosed(from, to).allMatch(c -> level.isPositionEntityTicking(c.getWorldPosition())), "chunk belum aktif"))
				.thenExecute(() -> {
					mobs[0] = foe(level, EntityTypes.HUSK, at.add(2.6, 0, 0), EntitySpawnReason.COMMAND);
					mobs[1] = foe(level, EntityTypes.HUSK, at.add(5.3, 0, 0), EntitySpawnReason.COMMAND);
					mobs[2] = EntityTypes.VILLAGER.spawn(level, BlockPos.containing(at.add(2.4, 0, 1)), EntitySpawnReason.COMMAND);
					mobs[2].setNoAi(true);
				});
		for (Form form : Form.values()) {
			if (form.shape != null) { // sudah dijaga CraftTests
				continue;
			}
			int last = form.beats.stream().mapToInt(Beat::delay).max().orElse(0);
			steps.thenExecute(() -> {
				player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(weapon(form.weapon)));
				mobs[0].setHealth(LIFE);
				mobs[0].snapTo(at.x + 2.6, at.y, at.z, 90, 0);
				mobs[0].setDeltaMovement(Vec3.ZERO);
				player.snapTo(at.x, at.y, at.z, -90, 8);
			}).thenExecuteAfter(2, () -> {
				Art art = new Art(form, form.spell() ? Element.ARCANE : Element.STEEL);
				promised[0] = form.damage() * Affinity.of(art.first(), player, mobs[0]) * (form.spell() ? 1 : Blow.weapon(player));
				if (!ArtCast.hasTarget(player, art)) {
					wrong.append(form).append(" tidak menemukan sasaran; ");
				}
				Streak.clearAll(); // hitungan kombo menambah damage
				ArtCast.start(player, art, Rank.SSS, Power.PLAIN);
			}).thenExecuteAfter(last + 25, () -> {
				float dealt = LIFE - mobs[0].getHealth();
				Mineadd.LOG.info("[jurus] {} {} dari {}", form, dealt, promised[0]);
				if (Math.abs(dealt - promised[0]) > promised[0] * 0.03f + 0.05f) {
					wrong.append(form).append(' ').append(dealt).append(" bukan ").append(promised[0]).append("; ");
				}
				if (mobs[1].getHealth() < LIFE) {
					wrong.append(form).append(" menembus dinding; ");
					mobs[1].setHealth(LIFE);
				}
			});
		}
		steps.thenExecute(() -> {
			boolean innocent = mobs[2].getHealth() == mobs[2].getMaxHealth();
			List.of(mobs).forEach(LivingEntity::discard);
			leave(player);
			fill(level, low, high, Blocks.AIR);
			ChunkPos.rangeClosed(from, to).forEach(c -> level.setChunkForced(c.x(), c.z(), false));
			helper.assertTrue(wrong.isEmpty(), wrong.toString());
			helper.assertTrue(innocent, "warga ikut kena");
		}).thenSucceed();
	}

	private static void land(ServerPlayer player, Art art, LivingEntity victim, int times) {
		for (int i = 0; i < times; i++) {
			Mastery.power(player, art).landed().accept(victim);
		}
	}

	@GameTest(environment = Cases.BATCH + "art_rank", maxTicks = 100)
	public void rankCannotBeFarmed(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		ServerPlayer player = player(helper, 220, ModItems.WAND_BEGINNER);
		Vec3 at = player.position().add(3, 0, 0);
		Art art = new Art(Form.BOLT, Element.FIRE), other = new Art(Form.BOLT, Element.FROST);
		List<Mob> all = new ArrayList<>();
		for (EntitySpawnReason reason : List.of(EntitySpawnReason.SPAWNER, EntitySpawnReason.SPAWN_ITEM_USE, EntitySpawnReason.COMMAND)) {
			all.add(foe(level, EntityTypes.HUSK, at, reason));
			land(player, art, all.getLast(), 10);
		}
		all.add(foe(level, EntityTypes.IRON_GOLEM, at, EntitySpawnReason.NATURAL));
		land(player, art, all.getLast(), 10);
		int farmed = Mastery.uses(player, art);
		Mob wild = foe(level, EntityTypes.HUSK, at, EntitySpawnReason.NATURAL);
		all.add(wild);
		player.setGameMode(GameType.CREATIVE);
		land(player, art, wild, 3);
		int free = Mastery.uses(player, art);
		player.setGameMode(GameType.SURVIVAL);
		var once = Mastery.power(player, art).landed(); // satu pemakaian yang kena berkali-kali tetap satu
		once.accept(wild);
		once.accept(wild);
		int single = Mastery.uses(player, art);
		land(player, art, wild, 20);
		int capped = Mastery.uses(player, art);
		land(player, other, wild, 1);
		int apart = Mastery.uses(player, other);
		// Mob biasa tidak lagi mengajari jurus yang sudah tinggi
		Mastery.set(player, art, Rank.S.need);
		all.add(EntityTypes.HUSK.spawn(level, BlockPos.containing(at), EntitySpawnReason.NATURAL));
		boolean strong = Levels.prey(all.getLast()) >= Rank.S.foe;
		land(player, art, all.getLast(), 3);
		int high = Mastery.uses(player, art) - Rank.S.need;
		float before = Mastery.power(player, other).damage(), after = Mastery.power(player, art).damage();
		CompoundTag saved = Cases.save(player);
		ServerPlayer again = helper.makeMockServerPlayerInLevel();
		Cases.load(again, saved);
		boolean kept = Mastery.rank(again, art) == Rank.S;
		all.forEach(LivingEntity::discard);
		leave(again);
		leave(player);
		helper.assertTrue(farmed == 0 && free == 0, "spawner, telur, dan golem memberi " + farmed + ", kreatif memberi " + free);
		helper.assertTrue(single == 1 && capped == Balance.RANK_PER_MOB && apart == 1, "sekali pakai " + single + ", satu monster " + capped + ", jurus lain " + apart);
		helper.assertTrue(!strong && high == 0, "husk masih menaikkan rank S: " + high);
		helper.assertTrue(before == 1 && after == Rank.S.damage && kept, "damage " + before + " lalu " + after + ", tersimpan " + kept);
		helper.succeed();
	}

	@GameTest(environment = Cases.BATCH + "art_use", maxTicks = 100)
	public void usingNeedsTheRightWeapon(GameTestHelper helper) {
		ServerPlayer player = player(helper, 240, Items.IRON_SWORD);
		Vitals vitals = Vitals.of(player);
		Art spell = new Art(Form.TIDE, Element.WATER), fused = new Art(Form.TIDE, Element.STORM, Element.WATER), skill = new Art(Form.TWIN_CUT, Element.STEEL), hunter = new Art(Form.SWARM, Element.FIRE);
		boolean bare = ArtBook.use(player, spell), axe = ArtBook.use(player, new Art(Form.TREE_FELLER, Element.STEEL)), swung = ArtBook.use(player, skill);
		float energy = vitals.energy();
		boolean twice = ArtBook.use(player, skill);
		vitals.rest();
		vitals.refill();
		Item legend = Gear.WANDS.stream().filter(w -> Wands.of(new ItemStack(w)).equals(new Wands.Wand(Wands.Tier.LEGEND, Element.WATER))).findFirst().orElseThrow();
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(legend));
		boolean aimless = ArtBook.use(player, hunter);
		float untouched = vitals.mana();
		boolean cast = ArtBook.use(player, fused);
		float mana = vitals.mana();
		leave(player);
		helper.assertTrue(!bare && !axe && swung && !twice && Math.abs(Vitals.MAX - energy - skill.price()) < 0.1f, "spell dengan pedang " + bare + ", skill kapak " + axe + ", tebasan " + swung + ", kembarannya " + twice);
		helper.assertTrue(!aimless && untouched == Vitals.MAX && cast && Math.abs(Vitals.MAX - mana - Math.round(fused.price() * Balance.WAND_THRIFT)) < 0.1f, "tanpa sasaran " + aimless + ", gabungan " + cast + ", mana " + mana);
		helper.succeed();
	}

	/** Tangkis: tepat waktu dan dari depan saja, tidak bisa ditekan terus, dan panahnya berbalik mengenai penembaknya. */
	@GameTest(environment = Cases.BATCH + "art_parry", maxTicks = 300)
	public void parryNeedsTiming(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		ServerPlayer player = player(helper, 200, Items.IRON_SWORD);
		Vitals vitals = Vitals.of(player);
		Vec3 at = player.position();
		Mob ahead = foe(level, EntityTypes.HUSK, at.add(2, 0, 0), EntitySpawnReason.COMMAND), back = foe(level, EntityTypes.HUSK, at.add(-2, 0, 0), EntitySpawnReason.COMMAND);
		Mob archer = foe(level, EntityTypes.SKELETON, at.add(8, 0, 0), EntitySpawnReason.COMMAND);
		boolean[] got = new boolean[5];
		float[] energy = {0};
		helper.startSequence().thenExecuteAfter(70, () -> { // pemain yang baru masuk kebal tiga detik
			player.setHealth(20);
			got[0] = player.hurtOrSimulate(level.damageSources().mobAttack(ahead), 1);
			player.setHealth(20);
			player.damageCooldownTime = 0;
			got[1] = Skills.use(player, Skill.PARRY, Vec3.ZERO);
			got[2] = Skills.use(player, Skill.PARRY, Vec3.ZERO);
			got[3] = player.hurtOrSimulate(level.damageSources().mobAttack(back), 1);
			player.damageCooldownTime = 0;
			player.setHealth(20);
			got[4] = player.hurtOrSimulate(level.damageSources().mobAttack(ahead), 15);
			energy[0] = vitals.energy();
		}).thenExecuteAfter(3, () -> {
			helper.assertTrue(got[0] && got[1] && !got[2] && got[3], "tanpa tangkis kena " + got[0] + ", keluar " + got[1] + ", diulang " + got[2] + ", dari belakang kena " + got[3]);
			helper.assertTrue(!got[4] && player.getHealth() == 20 && energy[0] == Vitals.MAX && ahead.getHealth() < LIFE && ahead.hasEffect(net.minecraft.world.effect.MobEffects.SLOWNESS),
					"dari depan kena " + got[4] + ", energi " + energy[0] + ", balasan " + (LIFE - ahead.getHealth()));
			ahead.discard();
			back.discard();
		}).thenExecuteAfter(12, () -> {
			player.damageCooldownTime = 0;
			helper.assertTrue(player.hurtOrSimulate(level.damageSources().mobAttack(archer), 1), "jendelanya tidak pernah tertutup");
			player.setHealth(20);
			player.damageCooldownTime = 0;
			Skills.use(player, Skill.PARRY, Vec3.ZERO);
			helper.assertTrue(!player.hurtOrSimulate(level.damageSources().fall(), 12) && player.getHealth() == 20, "jatuh tetap sakit");
		}).thenExecuteAfter(15, () -> {
			vitals.refill();
			player.damageCooldownTime = 0;
			Skills.use(player, Skill.PARRY, Vec3.ZERO);
			var arrow = EntityTypes.ARROW.create(level, net.minecraft.world.entity.EntitySpawnReason.EVENT);
			arrow.setOwner(archer);
			arrow.snapTo(player.getX() + 2, player.getEyeY() - 0.4, player.getZ(), 0, 0);
			arrow.shoot(-1, 0, 0, 1.5f, 0);
			level.addFreshEntity(arrow);
		}).thenWaitUntil(() -> helper.assertTrue(archer.getHealth() < LIFE, "panah tidak berbalik ke pemanah")).thenExecute(() -> {
			boolean whole = player.getHealth() == 20;
			archer.discard();
			leave(player);
			helper.assertTrue(whole, "pemain tetap terkena panah");
		}).thenSucceed();
	}

	/** Adu rank: musuh sama atau di bawah hanya mengikis 1, di atasnya mengikis banyak; tongkat membayar dengan energi. Semua jenis senjata bisa menangkis. */
	@GameTest(environment = Cases.BATCH + "art_parry_rank", maxTicks = 300)
	public void strongerFoesWearTheWeapon(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		ServerPlayer player = player(helper, 200, Items.IRON_SWORD);
		Mob foe = EntityTypes.HUSK.spawn(level, BlockPos.containing(player.position().add(2, 0, 0)), EntitySpawnReason.COMMAND);
		foe.setNoAi(true);
		foe.setPermanentlyInvulnerable(true);
		List<String> bad = new ArrayList<>();
		// senjata pemain, senjata musuh, ketahanan yang hilang
		record Case(Item own, Item other, float share) {}
		List<Case> cases = List.of(new Case(Items.IRON_SWORD, Items.AIR, 0), new Case(Items.IRON_SWORD, Items.IRON_AXE, 0), new Case(Items.IRON_SWORD, Items.DIAMOND_SWORD, Balance.PARRY_WEAR[0]),
				new Case(Items.IRON_SWORD, Gear.WARDEN_HAMMER, Balance.PARRY_WEAR[2]), new Case(Gear.WARDEN_HAMMER, Items.NETHERITE_SWORD, 0), new Case(Items.CROSSBOW, Items.IRON_SWORD, Balance.PARRY_WEAR[0]),
				new Case(Items.WOODEN_AXE, Gear.WANDS.getLast(), 1));
		helper.startSequence().thenExecuteAfter(70, () -> {
			for (Case c : cases) {
				Vitals.of(player).refill();
				player.damageCooldownTime = 0;
				player.setHealth(20);
				ItemStack own = new ItemStack(c.own);
				player.setItemInHand(InteractionHand.MAIN_HAND, own);
				foe.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(c.other));
				boolean raised = Skills.use(player, Skill.PARRY, Vec3.ZERO), hurt = player.hurtOrSimulate(level.damageSources().mobAttack(foe), 5);
				int lost = own.isEmpty() ? own.getMaxDamage() : own.getDamageValue(), want = c.share == 0 ? 1 : (int) Math.ceil(new ItemStack(c.own).getMaxDamage() * c.share);
				if (!raised || hurt || (c.share == 1 ? !own.isEmpty() : lost != want)) {
					bad.add(c + " keluar " + raised + ", kena " + hurt + ", aus " + lost + " seharusnya " + want);
				}
			}
			var boss = ModEntities.GRAVEWARDEN.create(level, net.minecraft.world.entity.EntitySpawnReason.EVENT);
			if (!GradePayload.shows(foe) || GradePayload.shows(boss) || GradePayload.shows(player)) {
				bad.add("label rank harus ada di monster dan tidak ada di bos");
			}
			Vitals vitals = Vitals.of(player);
			vitals.refill();
			player.damageCooldownTime = 0;
			player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.WAND_BEGINNER));
			foe.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Gear.WARDEN_HAMMER));
			Skills.use(player, Skill.PARRY, Vec3.ZERO);
			player.hurtOrSimulate(level.damageSources().mobAttack(foe), 5);
			if (vitals.energy() > Vitals.MAX - Balance.PARRY_STRAIN * 4) {
				bad.add("tongkat pemula tidak membayar energi: " + vitals.energy());
			}
			foe.discard();
			leave(player);
			helper.assertTrue(bad.isEmpty(), String.join("; ", bad));
		}).thenSucceed();
	}
}
