package com.mineadd.magic.fuse;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mineadd.Mineadd;
import com.mineadd.entity.SkillFxEntity;
import com.mineadd.item.gear.Gear;
import com.mineadd.magic.Vitals;
import com.mineadd.test.Cases;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Sihir temuan yang dipakai: siapa yang kena, sifatnya, jedanya, dan apa yang ditolak. */
public class CastTests {
	private static final float LIFE = 100_000;

	static Cast cast(String id) {
		Cast cast = Cast.byId(id);
		if (cast == null) {
			throw new IllegalArgumentException(id);
		}
		return cast;
	}

	static ServerPlayer player(GameTestHelper helper, int high) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		Vec3 at = helper.absoluteVec(new Vec3(0.5, high, 0.5));
		player.snapTo(at.x, at.y, at.z, -90, 8); // menghadap +x
		player.setYHeadRot(-90);
		player.getAbilities().instabuild = false;
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Gear.STAFF_FROST));
		return player;
	}

	static Mob mob(ServerLevel level, EntityType<? extends Mob> type, Vec3 at, boolean still) {
		Mob mob = type.create(level, EntitySpawnReason.EVENT);
		mob.getAttribute(Attributes.MAX_HEALTH).setBaseValue(LIFE);
		mob.setHealth(LIFE);
		mob.setNoAi(still);
		mob.snapTo(at.x, at.y, at.z, 90, 0);
		level.addFreshEntity(mob);
		return mob;
	}

	/** Lantai batu bercahaya di udara, dengan dinding di x + 6. */
	static void arena(ServerLevel level, BlockPos feet, boolean build) {
		if (build) { // dilepas sendiri oleh penjalan tesnya
			ChunkPos.rangeClosed(ChunkPos.containing(feet.offset(-7, 0, -7)), ChunkPos.containing(feet.offset(14, 0, 7))).forEach(c -> level.setChunkForced(c.x(), c.z(), true));
		}
		fill(level, feet.offset(-6, -1, -6), feet.offset(13, -1, 6), build ? Blocks.GLOWSTONE : Blocks.AIR);
		fill(level, feet.offset(6, 0, -6), feet.offset(6, 5, 6), build ? Blocks.STONE : Blocks.AIR);
	}

	private static void fill(ServerLevel level, BlockPos from, BlockPos to, Block block) {
		BlockPos.betweenClosed(from, to).forEach(p -> level.setBlock(p, block.defaultBlockState(), 2));
	}


	@GameTest
	public void everySpellHasTraitsNumbersAndText(GameTestHelper helper) throws IOException {
		List<Thing> spells = Thing.all(true).stream().filter(t -> !t.isUltimate()).toList();
		helper.assertTrue(spells.size() == 209, "sihir " + spells.size());
		for (Thing thing : spells) {
			helper.assertTrue(thing.atoms().size() > 2 || Trait.has(thing), thing.id() + " tidak punya baris di sifat.json");
			Map<Trait, Float> traits = Trait.of(thing);
			helper.assertTrue(!traits.isEmpty() && traits.values().stream().allMatch(v -> v > 0 && v <= 12), thing.id() + ": " + traits);
			helper.assertTrue(traits.getOrDefault(Trait.STUN, 0f) <= 1 && traits.getOrDefault(Trait.LEECH, 0f) <= 0.4f, thing.id() + " terlalu kuat: " + traits);
			for (Kind kind : Cast.kinds(thing)) {
				Cast cast = new Cast(thing, kind);
				helper.assertTrue(cast.equals(Cast.byId(cast.id())), cast.id() + " berubah sesudah disimpan");
				helper.assertTrue(cast.price() > 0 && cast.price() <= Vitals.MAX && cast.first() != null && cast.first() != cast.second(), "angka " + cast.id());
			}
		}
		for (String bad : List.of("", "fire", "fire/", "fire/bom", "dash/damage", "fire+dash/damage", "fire+fire+fire+fire+fire/damage", "fire/damage/x", "fire+fire+fire+fire+fire/domain")) {
			helper.assertTrue(Cast.byId(bad) == null, "diterima: " + bad);
		}
		for (Thing thing : Thing.all(true).stream().filter(Thing::isUltimate).toList()) {
			helper.assertTrue(Cast.kinds(thing).equals(List.of(Kind.ULTIMATE)) && Cast.byId(thing.id() + "/ultimate").rest() == 12000, "lima isi " + thing.id());
		}
		helper.assertTrue(cast("wind+light/damage").first() == com.mineadd.registry.ModParticles.Element.STORM, "listrik tidak tampak seperti petir");
		for (String code : List.of("id_id", "en_us")) {
			try (var in = new InputStreamReader(CastTests.class.getResourceAsStream("/assets/mineadd/lang/" + code + ".json"), StandardCharsets.UTF_8)) {
				JsonObject lang = JsonParser.parseReader(in).getAsJsonObject();
				for (Kind kind : Kind.values()) {
					for (String end : List.of("", ".name", ".desc")) {
						helper.assertTrue(lang.has("mineadd.fuse.kind." + kind.id() + end), code + " tidak punya " + kind.id() + end);
					}
				}
			}
		}
		helper.succeed();
	}

	@GameTest(environment = Cases.BATCH + "fuse_hits", maxTicks = 4000)
	public void harmfulSpellsHitOnlyFoesInReach(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		ServerPlayer player = player(helper, 190);
		BlockPos feet = player.blockPosition();
		arena(level, feet, true);
		Vec3 at = player.position();
		Mob foe = mob(level, EntityTypes.HUSK, at.add(3.5, 0, 0), true), hidden = mob(level, EntityTypes.HUSK, at.add(8, 0, 0), true), villager = mob(level, EntityTypes.VILLAGER, at.add(3.4, 0, 1.4), true);
		StringBuilder wrong = new StringBuilder();
		GameTestSequence steps = helper.startSequence().thenWaitUntil(() -> Cases.active(helper, ChunkPos.rangeClosed(ChunkPos.containing(feet.offset(-7, 0, -7)), ChunkPos.containing(feet.offset(14, 0, 7)))));
		for (Kind kind : List.of(Kind.BASIC, Kind.DAMAGE, Kind.AOE, Kind.AREA, Kind.STUN, Kind.DOMAIN, Kind.ULTIMATE)) {
			for (String id : List.of("fire+water", "wind+light", "water+earth+earth", "fire+earth+light+dark")) {
				Cast cast = new Cast(Thing.byId(id), kind);
				steps.thenExecute(() -> {
					foe.setHealth(LIFE);
					foe.removeAllEffects();
					foe.clearFire();
					foe.setDeltaMovement(Vec3.ZERO);
					foe.snapTo(at.x + 3.5, at.y, at.z, 90, 0);
					player.snapTo(at.x, at.y, at.z, -90, 8);
					FuseCast.start(player, cast, 1);
				}).thenExecuteAfter(kind == Kind.DOMAIN ? 215 : kind == Kind.ULTIMATE ? 180 : 115, () -> {
					float dealt = LIFE - foe.getHealth(), least = cast.damage() * (kind == Kind.AREA ? FuseCast.AREA_PULSES : kind == Kind.DOMAIN ? FuseCast.DOMAIN_TIME / 20 : kind == Kind.ULTIMATE ? 4 : 1);
					Mineadd.LOG.info("[sihir] {} damage {} dari {}", cast.id(), dealt, least);
					if (dealt < least * 0.8f || dealt > least * 4 + 15) { // yang berkali-kali kena dikuatkan kombonya sendiri
						wrong.append(cast.id()).append(" damage ").append(dealt).append(" untuk ").append(least).append("; ");
					}
					if (hidden.getHealth() < LIFE || villager.getHealth() < LIFE) {
						wrong.append(cast.id()).append(" menembus dinding atau melukai warga; ");
						hidden.setHealth(LIFE);
						villager.setHealth(LIFE);
					}
				});
			}
		}
		steps.thenExecute(() -> {
			List.of(foe, hidden, villager, player).forEach(LivingEntity::discard);
			arena(level, feet, false);
			helper.assertTrue(wrong.isEmpty(), wrong.toString());
		}).thenSucceed();
	}

	/** Roh hanya menembak musuh yang terlihat, paling banyak dua, dan hilang sesudah waktunya. */
	@GameTest(environment = Cases.BATCH + "fuse_summon", maxTicks = 4000)
	public void spiritsFightAndLeave(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		ServerPlayer player = player(helper, 230);
		BlockPos feet = player.blockPosition();
		arena(level, feet, true);
		Vec3 at = player.position();
		Mob[] mobs = new Mob[2];
		java.util.function.IntSupplier spirits = () -> level.getEntitiesOfClass(SkillFxEntity.class, player.getBoundingBox().inflate(12), e -> e.kind() == SkillFxEntity.Kind.SPIRIT).size();
		helper.startSequence().thenWaitUntil(() -> Cases.active(helper, ChunkPos.rangeClosed(ChunkPos.containing(feet.offset(-7, 0, -7)), ChunkPos.containing(feet.offset(14, 0, 7)))))
				.thenExecute(() -> {
					mobs[0] = mob(level, EntityTypes.HUSK, at.add(4, 0, 0), true);
					mobs[1] = mob(level, EntityTypes.VILLAGER, at.add(3, 0, 1.5), true);
					for (String id : List.of("fire/summon", "water/summon", "wind+light/summon")) {
						FuseCast.start(player, cast(id), 1);
					}
				}).thenExecuteAfter(100, () -> {
					helper.assertTrue(spirits.getAsInt() == 2, "roh " + spirits.getAsInt());
					helper.assertTrue(mobs[0].getHealth() < LIFE - 20 && mobs[0].getHealth() > LIFE - 100, "damage roh " + (LIFE - mobs[0].getHealth()));
					helper.assertTrue(mobs[1].getHealth() == LIFE, "roh menembak warga");
				}).thenExecuteAfter(FuseCast.SUMMON_TIME, () -> {
					int left = spirits.getAsInt();
					List.of(mobs[0], mobs[1], player).forEach(LivingEntity::discard);
					arena(level, feet, false);
					helper.assertTrue(left == 0, "roh tidak pergi: " + left);
				}).thenSucceed();
	}

	/** Jeda ultimate dipakai bersama dan tersimpan di pemainnya; di wilayah sendiri sebagian mana kembali hanya untuk elemen yang sama. */
	@GameTest(environment = Cases.BATCH + "fuse_ultimate", maxTicks = 100)
	public void ultimatesShareOneRestAndDomainsRefund(GameTestHelper helper) {
		ServerPlayer player = player(helper, 240);
		player.setNoGravity(true);
		Vitals vitals = Vitals.of(player);
		vitals.refill();
		helper.assertTrue(CastBook.use(player, cast("fire/ultimate")), "ultimate ditolak");
		CastBook.clearAll(); // seperti server dimulai ulang
		vitals.refill();
		helper.assertTrue(!CastBook.use(player, cast("water/ultimate")) && CastBook.resting(player, cast("water/ultimate")) == 3600, "jeda ultimate tidak dipakai bersama");
		FuseCast.start(player, cast("fire/domain"), 1);
		vitals.refill();
		Cast same = cast("fire/damage"), other = cast("water/damage");
		CastBook.use(player, same);
		float back = vitals.mana() - (Vitals.MAX - CastBook.price(player, same));
		vitals.refill();
		CastBook.use(player, other);
		float none = vitals.mana() - (Vitals.MAX - CastBook.price(player, other));
		player.discard();
		CastBook.clearAll();
		helper.assertTrue(Math.abs(back - CastBook.price(player, same) * CastBook.DOMAIN_REFUND) < 0.01f && none == 0, "mana kembali " + back + " dan " + none);
		helper.succeed();
	}

	/** Mob yang bergerak sendiri: lumpuh berarti diam dan kehilangan sasaran, dan sesudahnya normal lagi. */
	@GameTest(environment = Cases.BATCH + "fuse_stun", maxTicks = 400)
	public void stunHoldsAndLetsGo(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		ServerPlayer player = player(helper, 200);
		BlockPos feet = player.blockPosition();
		arena(level, feet, true);
		Vec3 at = player.position();
		Mob[] foe = {null};
		Vec3[] held = {null};
		helper.startSequence().thenWaitUntil(() -> Cases.active(helper, ChunkPos.rangeClosed(ChunkPos.containing(feet.offset(-7, 0, -7)), ChunkPos.containing(feet.offset(14, 0, 7)))))
				.thenExecute(() -> {
					foe[0] = mob(level, EntityTypes.HUSK, at.add(4.5, 0, 0), false);
					FuseCast.start(player, cast("fire/stun"), 1);
				}).thenExecuteAfter(16, () -> held[0] = foe[0].position())
				.thenExecuteAfter(24, () -> {
					helper.assertTrue(foe[0].position().distanceTo(held[0]) < 0.3, "bergerak " + foe[0].position().distanceTo(held[0]) + " saat lumpuh");
					helper.assertTrue(foe[0].getTarget() == null, "masih mengejar");
				}).thenExecuteAfter(20, () -> {
					foe[0].getNavigation().moveTo(at.x, at.y, at.z + 4, 1);
				}).thenExecuteAfter(30, () -> {
					double gone = foe[0].position().distanceTo(held[0]);
					foe[0].discard();
					player.discard();
					arena(level, feet, false);
					helper.assertTrue(gone > 0.5, "tidak lepas dari lumpuh, hanya bergerak " + gone);
				}).thenSucceed();
	}

	@GameTest(environment = Cases.BATCH + "fuse_help", maxTicks = 100)
	public void helpfulSpellsHelp(GameTestHelper helper) {
		ServerPlayer player = player(helper, 210);
		player.setNoGravity(true);
		FuseCast.start(player, cast("fire+wind/buff"), 1);
		boolean buffed = player.hasEffect(MobEffects.STRENGTH) && player.hasEffect(MobEffects.SPEED) && !player.hasEffect(MobEffects.REGENERATION);
		player.removeAllEffects();
		player.setHealth(4);
		player.addEffect(new net.minecraft.world.effect.MobEffectInstance(MobEffects.POISON, 200));
		FuseCast.start(player, cast("light/heal"), 1);
		boolean healed = player.getHealth() >= 12 && !player.hasEffect(MobEffects.POISON);
		player.removeAllEffects();
		FuseCast.start(player, cast("earth/guard"), 1);
		boolean guarded = player.hasEffect(MobEffects.ABSORPTION) && player.hasEffect(MobEffects.RESISTANCE);
		player.discard();
		helper.assertTrue(buffed && healed && guarded, "penguat " + buffed + ", penyembuh " + healed + ", pelindung " + guarded);
		helper.succeed();
	}

	@GameTest(environment = Cases.BATCH + "fuse_rest", maxTicks = 200)
	public void costRestAndRefusals(GameTestHelper helper) {
		ServerPlayer player = player(helper, 220);
		player.setNoGravity(true);
		Vitals vitals = Vitals.of(player);
		vitals.refill();
		helper.assertTrue(!CastBook.use(player, cast("fire+water/damage")) && vitals.mana() == Vitals.MAX, "sihir yang belum ditemukan dipakai");
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK));
		helper.assertTrue(!CastBook.use(player, cast("fire/damage")) && vitals.mana() == Vitals.MAX, "tanpa tongkat bisa dipakai");
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Gear.STAFF_FROST));
		Cast lance = cast("fire/damage");
		helper.assertTrue(CastBook.use(player, lance) && vitals.mana() == Vitals.MAX - CastBook.price(player, lance), "mana tidak terpotong tepat: " + vitals.mana());
		vitals.refill();
		helper.assertTrue(!CastBook.use(player, lance) && vitals.mana() == Vitals.MAX, "jedanya tidak berlaku");
		helper.assertTrue(CastBook.use(player, cast("water/damage")), "sihir lain ikut menunggu");
		vitals.refill();
		helper.assertTrue(CastBook.use(player, cast("fire/basic")), "serangan dasar ditolak");
		vitals.refill();
		helper.assertTrue(CastBook.use(player, cast("fire/basic")), "serangan dasar punya jeda");
		helper.startSequence().thenExecuteAfter(lance.rest() + 1, () -> {
			vitals.refill();
			boolean again = CastBook.use(player, lance);
			player.discard();
			helper.assertTrue(again, "tidak siap lagi sesudah jedanya habis");
		}).thenSucceed();
	}
}
