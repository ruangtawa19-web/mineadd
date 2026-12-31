package com.mineadd.magic.craft;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityTypes;
import com.mineadd.test.Cases;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mineadd.Balance;
import com.mineadd.Mineadd;
import com.mineadd.item.gear.Gear;
import com.mineadd.magic.Streak;
import com.mineadd.magic.Vitals;
import com.mineadd.registry.ModParticles.Element;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Racikan: semua gabungan seimbang dan bisa disimpan, tiap bentuk benar-benar kena sebanyak yang dijanjikan, dan mejanya tidak bisa diakali. */
public class CraftTests {
	private static final float LIFE = 100_000;

	private static ServerPlayer player(GameTestHelper helper, int high, Item held) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		Vec3 at = helper.absoluteVec(new Vec3(0.5, high, 0.5));
		player.snapTo(at.x, at.y, at.z, -90, 0); // menghadap +x
		player.setYHeadRot(-90);
		player.getAbilities().instabuild = false;
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(held));
		return player;
	}

	private static <T extends Mob> T dummy(ServerLevel level, EntityType<T> type, Vec3 at) {
		T mob = type.create(level, net.minecraft.world.entity.EntitySpawnReason.EVENT);
		mob.getAttribute(Attributes.MAX_HEALTH).setBaseValue(LIFE);
		if (mob.getAttribute(Attributes.ARMOR) != null) {
			mob.getAttribute(Attributes.ARMOR).setBaseValue(0);
		}
		mob.setHealth(LIFE);
		mob.setNoAi(true);
		mob.setNoGravity(true);
		mob.setOnGround(true);
		mob.snapTo(at.x, at.y, at.z, 90, 0);
		level.addFreshEntity(mob);
		return mob;
	}

	private static Formula plain(Shape shape) {
		return new Formula(shape, Element.ARCANE, List.of(), List.of());
	}

	/** Semua pilihan sebanyak paling banyak most dari values; repeat = boleh kembar. */
	private static <E> List<List<E>> choices(E[] values, int most, boolean repeat) {
		List<List<E>> all = new ArrayList<>(List.of(List.of()));
		choose(all, values, List.of(), 0, most, repeat);
		return all;
	}

	private static <E> void choose(List<List<E>> all, E[] values, List<E> chosen, int from, int most, boolean repeat) {
		for (int i = from; i < values.length && chosen.size() < most; i++) {
			List<E> next = new ArrayList<>(chosen);
			next.add(values[i]);
			all.add(next);
			choose(all, values, next, repeat ? i : i + 1, most, repeat);
		}
	}

	@GameTest(maxTicks = 100)
	public void everyCombinationIsFair(GameTestHelper helper) {
		int valid = 0;
		for (Shape shape : Shape.values()) {
			Formula base = plain(shape);
			float perCost = base.total() / base.cost();
			for (List<Extra> extras : choices(Extra.values(), Formula.EXTRAS, false)) {
				for (List<Boost> boosts : choices(Boost.values(), Formula.BOOSTS, true)) {
					Formula f = new Formula(shape, Element.ARCANE, extras, boosts);
					if (f.problem() != null) {
						continue;
					}
					valid += Formula.ELEMENTS.size();
					// Tanpa jeda, damage tiap mana atau energi itulah yang menentukan. Hanya SWIFT yang menghemat; 1,03: biaya dibulatkan ke bilangan utuh
					double saving = Math.pow(1 / Boost.SWIFT.cost, f.count(Boost.SWIFT));
					helper.assertTrue(f.total() / f.cost() <= perCost * 1.03 * saving, "lebih hemat daripada bentuk polosnya: " + f);
					helper.assertTrue(f.cost() <= Vitals.MAX, "biaya " + f.cost() + ": " + f);
				}
			}
			helper.assertTrue(base.problem() == null, "bentuk polos harus bisa dibuat: " + shape);
		}
		Mineadd.LOG.info("[racik] gabungan yang bisa dibuat: {}", valid);
		helper.assertTrue(valid > 50_000, "hanya " + valid + " gabungan");
		helper.succeed();
	}

	@GameTest(maxTicks = 100)
	public void formulasSaveAndRefuseNonsense(GameTestHelper helper) {
		for (Shape shape : Shape.values()) {
			for (Element element : Formula.ELEMENTS) {
				Formula f = new Formula(shape, element, List.of(Extra.LEECH, Extra.BURN), List.of(Boost.WIDE, Boost.POWER, Boost.WIDE));
				Tag saved = Formula.CODEC.encodeStart(NbtOps.INSTANCE, f).getOrThrow();
				helper.assertTrue(Formula.CODEC.parse(NbtOps.INSTANCE, saved).getOrThrow().equals(f), "tidak kembali sama: " + saved);
			}
		}
		helper.assertTrue(new Formula(Shape.SPEAR, Element.FIRE, List.of(Extra.PUSH, Extra.BURN), List.of()).equals(new Formula(Shape.SPEAR, Element.FIRE, List.of(Extra.BURN, Extra.PUSH, Extra.BURN), List.of())), "urutan memilih tidak boleh membedakan");
		CompoundTag bad = new CompoundTag();
		bad.putString("shape", "spear");
		bad.putString("element", "steel");
		helper.assertTrue(Formula.CODEC.parse(NbtOps.INSTANCE, bad).isError(), "baja tidak boleh diracik");
		bad.putString("element", "fire");
		bad.putString("shape", "bom_nuklir");
		helper.assertTrue(Formula.CODEC.parse(NbtOps.INSTANCE, bad).isError(), "bentuk palsu diterima");
		helper.succeed();
	}

	@GameTest(maxTicks = 100)
	public void textAndMaterialsExist(GameTestHelper helper) throws IOException {
		List<String> keys = new ArrayList<>(List.of("block.mineadd.spell_bench", "item.mineadd.spell_scroll"));
		Set<String> icons = new HashSet<>();
		Arrays.stream(Shape.values()).forEach(s -> keys.add("mineadd.shape." + s.id()));
		Arrays.stream(Extra.values()).forEach(e -> keys.add("mineadd.extra." + e.id()));
		Arrays.stream(Boost.values()).forEach(b -> keys.add("mineadd.boost." + b.id()));
		keys.stream().filter(k -> k.startsWith("mineadd.")).forEach(k -> icons.add(k.substring(k.lastIndexOf('.') + 1)));
		for (Element e : Formula.ELEMENTS) {
			keys.add("mineadd.element." + Formula.id(e));
			icons.add("element/" + Formula.id(e));
		}
		for (String lang : List.of("id_id", "en_us")) {
			try (var in = new InputStreamReader(CraftTests.class.getResourceAsStream("/assets/mineadd/lang/" + lang + ".json"), StandardCharsets.UTF_8)) {
				JsonObject text = JsonParser.parseReader(in).getAsJsonObject();
				for (String key : keys) {
					helper.assertTrue(text.has(key) && (!key.startsWith("mineadd.") || text.has(key + ".desc")), lang + " tidak punya " + key);
				}
			}
		}
		for (String icon : icons) {
			helper.assertTrue(CraftTests.class.getResource("/assets/mineadd/textures/gui/sprites/craft/" + icon + ".png") != null, "tidak ada ikon " + icon);
		}
		for (Element e : Formula.ELEMENTS) {
			Set<Item> seen = new HashSet<>();
			for (Cost cost : Cost.of(new Formula(Shape.SPEAR, e, List.of(Extra.BURN), List.of(Boost.POWER)))) {
				helper.assertTrue(!cost.items().isEmpty(), "bahan kosong: " + cost.tag().location());
				cost.items().forEach(item -> helper.assertTrue(seen.add(item), item + " dipakai dua bahan sekaligus untuk " + e));
			}
		}
		helper.assertTrue(helper.getLevel().recipeAccess().byKey(ResourceKey.create(Registries.RECIPE, Mineadd.id("spell_bench"))).isPresent(), "meja racik tidak punya resep");
		for (String weak : List.of("lemah/api", "lemah/suci")) {
			helper.assertTrue(helper.getLevel().registryAccess().lookupOrThrow(Registries.ENTITY_TYPE).get(TagKey.create(Registries.ENTITY_TYPE, Mineadd.id(weak))).isPresent(), "tag " + weak);
		}
		helper.succeed();
	}

	private static void fill(ServerLevel level, BlockPos from, BlockPos to, Block block) {
		BlockPos.betweenClosed(from, to).forEach(p -> level.setBlock(p, block.defaultBlockState(), 2));
	}

	/** Tiap bentuk dirapal dengan kesebelas elemen sekaligus: jumlah damagenya harus sama dengan yang tertulis di meja. */
	@GameTest(environment = Cases.BATCH + "craft_shapes", maxTicks = 4000)
	public void everyShapeHitsAsPromised(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		ServerPlayer player = player(helper, 180, Gear.STAFF_FROST);
		BlockPos feet = player.blockPosition(), low = feet.offset(-6, -1, -6), high = feet.offset(14, 4, 6);
		ChunkPos from = ChunkPos.containing(low), to = ChunkPos.containing(high);
		ChunkPos.rangeClosed(from, to).forEach(c -> level.setChunkForced(c.x(), c.z(), true));
		fill(level, low, new BlockPos(high.getX(), low.getY(), high.getZ()), Blocks.GLOWSTONE); // terang tetap: elemen Bayangan lebih kuat di tempat gelap, jadi fajar di tengah tes mengubah angkanya
		fill(level, feet.offset(4, 0, -6), feet.offset(4, 4, 6), Blocks.STONE);
		Vec3 at = player.position();
		Mob foe = dummy(level, EntityTypes.HUSK, at.add(2.6, 0, 0)), hidden = dummy(level, EntityTypes.HUSK, at.add(5.3, 0, 0)), villager = dummy(level, EntityTypes.VILLAGER, at.add(2.4, 0, 1));
		ServerPlayer friend = helper.makeMockServerPlayerInLevel();
		friend.snapTo(at.x + 2.2, at.y, at.z - 1, 0, 0);
		StringBuilder wrong = new StringBuilder();
		float[] landed = {0};
		Consumer<Runnable> ready = then -> {
			foe.setHealth(LIFE);
			landed[0] = 0;
			foe.removeAllEffects();
			foe.setDeltaMovement(Vec3.ZERO);
			player.snapTo(at.x, at.y, at.z, -90, 8);
			then.run();
		};
		float[] promised = {0};
		// Banyak racikan kena di tick yang sama, jadi tambahan kombonya dibagi keluar satu per satu; di titik ini kena yang sekarang belum dihitung
		ServerLivingEntityEvents.AFTER_DAMAGE.register((victim, source, base, taken, blocked) -> {
			if (victim == foe && source.getEntity() == player) {
				landed[0] += taken / Streak.of(player).bonus();
			}
		});
		GameTestSequence steps = helper.startSequence()
				.thenWaitUntil(() -> Cases.active(helper, ChunkPos.rangeClosed(from, to)))
				.thenWaitUntil(() -> Cases.await(helper, level.getMaxLocalRawBrightness(foe.blockPosition()) > 7, "cahaya lantai belum menyebar")); // cahayanya dihitung di thread lain
		for (Shape shape : Shape.values()) {
			steps.thenExecute(() -> ready.accept(() -> {
				promised[0] = 0;
				for (Element element : Formula.ELEMENTS) {
					Formula f = new Formula(shape, element, List.of(), List.of());
					promised[0] += f.total() * Affinity.of(element, player, foe) * (shape.spell ? 1 : CraftCast.weapon(player));
					if (!CraftCast.hasTarget(player, f)) {
						wrong.append(shape).append(" tidak menemukan sasaran; ");
					}
					CraftCast.start(player, f);
				}
			})).thenExecuteAfter(100, () -> {
				float dealt = landed[0];
				Mineadd.LOG.info("[racik] {} {} dari {}", shape, dealt, promised[0]);
				if (Math.abs(dealt - promised[0]) > promised[0] * 0.02f) {
					wrong.append(shape).append(' ').append(dealt).append(" bukan ").append(promised[0]).append("; ");
				}
				if (hidden.getHealth() < LIFE) {
					wrong.append(shape).append(" menembus dinding; ");
					hidden.setHealth(LIFE);
				}
			});
		}
		// Gema, penguat, dan serapan yang dibatasi
		Formula rich = new Formula(Shape.SLASH, Element.ARCANE, List.of(Extra.LEECH, Extra.CHILL), List.of(Boost.POWER, Boost.ECHO, Boost.ECHO));
		steps.thenExecute(() -> ready.accept(() -> {
			player.setHealth(2);
			promised[0] = rich.total() * Affinity.STEADY * CraftCast.weapon(player);
			CraftCast.start(player, rich);
		})).thenExecuteAfter(60, () -> {
			float dealt = landed[0], healed = player.getHealth() - 2;
			boolean slowed = foe.hasEffect(MobEffects.SLOWNESS), innocent = villager.getHealth() == LIFE && friend.getHealth() == friend.getMaxHealth();
			List.of(foe, hidden, villager, friend, player).forEach(LivingEntity::discard);
			fill(level, low, high, Blocks.AIR);
			helper.assertTrue(wrong.isEmpty(), wrong.toString());
			helper.assertTrue(Math.abs(dealt - promised[0]) < 0.2f, "gema: " + dealt + " bukan " + promised[0]);
			helper.assertTrue(healed > 1 && healed <= Extra.LEECH_MOST, "serapan " + healed);
			helper.assertTrue(slowed && innocent, "melambat " + slowed + ", warga dan teman utuh " + innocent);
		}).thenSucceed();
	}

	@GameTest(environment = Cases.BATCH + "craft_bench", maxTicks = 100)
	public void benchTakesPayment(GameTestHelper helper) {
		ServerPlayer player = player(helper, 200, Items.STICK);
		Formula fire = new Formula(Shape.NOVA, Element.FIRE, List.of(Extra.BURN), List.of(Boost.POWER)), wind = new Formula(Shape.SLASH, Element.WIND, List.of(), List.of());
		boolean free = CraftBook.brew(player, 0, fire);
		for (Cost cost : Cost.of(fire)) {
			player.getInventory().add(new ItemStack(cost.items().getFirst(), cost.count()));
		}
		boolean heavy = CraftBook.brew(player, 0, new Formula(Shape.METEOR, Element.FIRE, List.of(Extra.BURN, Extra.LEECH), List.of(Boost.ECHO, Boost.ECHO, Boost.ECHO)));
		boolean outside = CraftBook.brew(player, 4, fire) || CraftBook.brew(player, -1, fire);
		boolean paid = CraftBook.brew(player, 0, fire);
		int left = Cost.of(fire).stream().mapToInt(c -> c.owned(player)).sum();
		boolean stored = fire.equals(CraftBook.get(player, 0));
		boolean far = CraftBook.atBench(player, player.blockPosition().offset(30, 0, 0)), none = CraftBook.atBench(player, player.blockPosition());
		// Racikan baru di slot yang sama: yang lama keluar sebagai gulungan dan bisa dipelajari lagi
		for (Cost cost : Cost.of(wind)) {
			player.getInventory().add(new ItemStack(cost.items().getFirst(), cost.count()));
		}
		boolean replaced = CraftBook.brew(player, 0, wind) && wind.equals(CraftBook.get(player, 0));
		ItemStack scroll = player.getInventory().getNonEquipmentItems().stream().filter(s -> s.is(CraftContent.SCROLL)).findFirst().orElse(ItemStack.EMPTY);
		boolean learned = CraftBook.learn(player, scroll) && scroll.isEmpty() && fire.equals(CraftBook.get(player, 1));
		CraftBook.set(player, 2, fire);
		CraftBook.set(player, 3, fire);
		ItemStack fifth = CraftContent.scroll(wind);
		boolean full = !CraftBook.learn(player, fifth) && fifth.getCount() == 1;
		// Tersimpan bersama pemainnya
		CompoundTag saved = Cases.save(player);
		ServerPlayer again = helper.makeMockServerPlayerInLevel();
		Cases.load(again, saved);
		boolean kept = wind.equals(CraftBook.get(again, 0)) && fire.equals(CraftBook.get(again, 3));
		again.discard();
		player.discard();
		helper.assertTrue(!free && !heavy && !outside, "racikan ditolak: tanpa bahan " + free + ", terlalu berat " + heavy + ", slot salah " + outside);
		helper.assertTrue(paid && left == 0 && stored, "bayar " + paid + ", sisa bahan " + left + ", tersimpan " + stored);
		helper.assertTrue(!far && !none, "meja palsu diterima");
		helper.assertTrue(replaced && learned && full, "ganti " + replaced + ", pelajari " + learned + ", penuh " + full);
		helper.assertTrue(kept, "racikan hilang sesudah disimpan");
		helper.succeed();
	}

	@GameTest(environment = Cases.BATCH + "craft_use", maxTicks = 100)
	public void usingCostsAndRests(GameTestHelper helper) {
		ServerPlayer player = player(helper, 220, Items.STICK);
		Vitals vitals = Vitals.of(player);
		Formula spell = plain(Shape.NOVA), skill = plain(Shape.SLASH);
		CraftBook.set(player, 0, spell);
		CraftBook.set(player, 1, new Formula(Shape.NOVA, Element.FROST, List.of(), List.of()));
		CraftBook.set(player, 2, skill);
		CraftBook.set(player, 3, plain(Shape.CHAIN));
		boolean bare = CraftBook.use(player, 0) || CraftBook.use(player, 2) || CraftBook.use(player, 9) || CraftBook.use(player, -1);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Gear.STAFF_FROST));
		boolean wrongHand = CraftBook.use(player, 2), noTarget = CraftBook.use(player, 3);
		float untouched = vitals.mana();
		boolean cast = CraftBook.use(player, 0);
		float mana = vitals.mana();
		boolean twin = CraftBook.use(player, 1); // gerakannya belum selesai
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Gear.EMBER_GREATSWORD));
		vitals.rest();
		boolean swung = CraftBook.use(player, 2);
		float energy = vitals.energy();
		vitals.rest();
		vitals.capMana(5);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Gear.STAFF_FROST));
		boolean broke = CraftBook.use(player, 0);
		player.discard();
		helper.assertTrue(!bare && !wrongHand && !noTarget && untouched == Vitals.MAX, "tanpa senjata " + bare + ", salah senjata " + wrongHand + ", tanpa sasaran " + noTarget + ", mana " + untouched);
		helper.assertTrue(cast && Math.abs(Vitals.MAX - mana - spell.price()) < 0.1f && !twin, "spell " + cast + ", mana " + mana + ", kembarannya " + twin);
		helper.assertTrue(swung && Math.abs(Vitals.MAX - energy - skill.price()) < 0.1f && !broke, "skill " + swung + ", energi " + energy + ", mana kurang " + broke);
		helper.succeed();
	}
}
