package com.mineadd.cooking;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mineadd.Mineadd;
import com.mineadd.magic.Vitals;
import com.mineadd.magic.fuse.MobMagic;
import com.mineadd.rune.RuneEffects;
import com.mineadd.rune.Stat;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;

/** Rumus hidangan: semua gabungan dihitung satu per satu, namanya, aturannya, dan efeknya saat dimakan. */
public class DishTests {
	private static final Identifier ORC = Mineadd.id("orc");

	/** Semua isi dengan paling banyak most bahan biasa, tanpa urutan. */
	private static List<List<Food>> sets(int least, int most) {
		List<List<Food>> all = new ArrayList<>();
		grow(all, new ArrayList<>(), 0, least, most);
		return all;
	}

	private static void grow(List<List<Food>> all, List<Food> now, int from, int least, int most) {
		if (now.size() >= least) {
			all.add(List.copyOf(now));
		}
		for (int i = from; now.size() < most && i < Food.values().length; i++) {
			now.add(Food.values()[i]);
			grow(all, now, i, least, most);
			now.removeLast();
		}
	}

	private static List<Dish> everyDish(Part part) {
		List<Dish> all = new ArrayList<>();
		for (List<Food> foods : sets(part == null ? 1 : 0, part == null ? Dish.MOST : Dish.MOST - 1)) {
			for (Method method : Method.values()) {
				all.add(new Dish(method, foods, part));
			}
		}
		return all;
	}

	/** Tulisan jadinya menurut berkas bahasa; server tidak memuatnya sendiri. */
	private static String write(Component text, JsonObject lang) {
		String own = text.getContents() instanceof TranslatableContents t
				? String.format(lang.has(t.getKey()) ? lang.get(t.getKey()).getAsString() : t.getKey(), Arrays.stream(t.getArgs()).map(a -> a instanceof Component c ? write(c, lang) : a).toArray())
				: text.plainCopy().getString();
		StringBuilder all = new StringBuilder(own);
		text.getSiblings().forEach(s -> all.append(write(s, lang)));
		return all.toString();
	}

	private static JsonObject lang(String name) throws java.io.IOException {
		try (var in = Mineadd.class.getResourceAsStream("/assets/mineadd/lang/" + name + ".json")) {
			return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
		}
	}

	/** 5.984 isi kali 5 cara masak = 29.920, ditambah 5.700 per bagian mob. Semuanya punya nama sendiri, tersimpan utuh, dan efeknya masuk akal. */
	@GameTest(maxTicks = 200)
	public void everyDishCounted(GameTestHelper helper) throws java.io.IOException {
		int parts = 2 * CookRules.bodies().values().stream().mapToInt(b -> b.parts().size()).sum();
		List<Dish> plain = everyDish(null), orc = everyDish(new Part(ORC, Part.Kind.LIVER, false));
		helper.assertTrue(sets(1, 4).size() == 5984 && plain.size() == 29920 && orc.size() == 5700, plain.size() + " dan " + orc.size());
		helper.assertTrue(CookRules.count() == 29920 + 5700 * parts, "jumlah di layar " + CookRules.count());
		List<Dish> all = new ArrayList<>(plain);
		all.addAll(orc);
		all.addAll(everyDish(new Part(ORC, Part.Kind.LIVER, true)));
		List<String> wrong = new ArrayList<>();
		for (String name : List.of("id_id", "en_us")) {
			JsonObject lang = lang(name);
			Map<String, Dish> seen = new HashMap<>();
			for (Dish dish : all) {
				String written = write(dish.name(), lang);
				Dish twin = seen.put(written, dish);
				if (twin != null || written.contains("mineadd.")) {
					wrong.add(written + ": " + dish.id() + " dan " + twin);
				}
			}
		}
		for (Dish dish : all) {
			CookRules.Served served = CookRules.served(dish);
			if (!dish.equals(Dish.byId(dish.id())) || served.hunger() < 1 || served.hunger() > 20 || served.health() > 100 || served.mana() > 100 || served.energy() > 100
					|| served.buff().values().stream().anyMatch(v -> v <= 0 || !Float.isFinite(v)) || CookRules.time(dish) < 40) {
				wrong.add(dish.id() + " " + served);
			}
		}
		Mineadd.LOG.info("[dapur] {} hidangan, contoh: {}", CookRules.count(), write(orc.get(700).name(), lang("id_id")));
		helper.assertTrue(wrong.isEmpty(), wrong.size() + " salah: " + wrong.stream().limit(5).toList());
		helper.succeed();
	}

	/** Isi yang sama dalam urutan apa pun = hidangan yang sama, dan isi stasiun apa pun yang sah punya hasil. */
	@GameTest(maxTicks = 100)
	public void orderDoesNotMatter(GameTestHelper helper) {
		var level = helper.getLevel();
		List<ItemStack> parts = new ArrayList<>(List.of(new ItemStack(Items.BEEF), new ItemStack(Items.CARROT), new ItemStack(Kitchen.PEPPER), Kitchen.part(new Part(ORC, Part.Kind.HEART, false), 1)));
		Set<String> made = new HashSet<>();
		for (int i = 0; i < 24; i++) {
			Collections.shuffle(parts, new java.util.Random(i));
			made.add(Plan.of(level, parts, Method.BOIL, 4, t -> true).formula().id());
		}
		helper.assertTrue(made.equals(Set.of("boil:meat+vegetable+pepper/mineadd:orc#heart")), made.toString());
		Dish one = Dish.byId("fry:meat+fish"), two = Dish.byId("fry:fish+meat");
		helper.assertTrue(one.equals(two) && ItemStack.isSameItemSameComponents(Kitchen.dish(one, 1), Kitchen.dish(two, 1)), "tidak bertumpuk");
		for (String bad : List.of("", "boil:", "boil", "boil:batu", "bakar:meat", "boil:meat+meat+meat+meat+meat", "boil:meat/mineadd:orc#ekor", "boil:meat+meat+meat+meat/mineadd:orc#liver", "boil:meat/a#liver#x", "/boil:meat")) {
			helper.assertTrue(Dish.byId(bad) == null, "diterima: " + bad);
		}
		helper.succeed();
	}

	/** Yang ditolak selalu dengan alasannya, dan tiap item hanya masuk satu golongan. */
	@GameTest(maxTicks = 100)
	public void rejectsSayWhy(GameTestHelper helper) {
		var level = helper.getLevel();
		ItemStack meat = new ItemStack(Items.BEEF), liver = Kitchen.part(new Part(ORC, Part.Kind.LIVER, false), 1), bone = Kitchen.part(new Part(Mineadd.id("goblin"), Part.Kind.BONE, false), 1);
		Map<String, List<ItemStack>> bad = Map.of("mineadd.station.toxic", List.of(meat, new ItemStack(Items.SPIDER_EYE)), "mineadd.station.two_parts", List.of(liver, bone), "mineadd.station.not_food", List.of(meat, new ItemStack(Items.STONE)),
				"mineadd.station.use", List.of(meat, new ItemStack(Kitchen.CHILI), new ItemStack(Kitchen.GARLIC), new ItemStack(Items.BOWL)));
		bad.forEach((why, grid) -> {
			Plan plan = Plan.of(level, grid, Method.STEAM, 4, t -> true);
			helper.assertTrue(!plan.ready() && plan.problem().getContents() instanceof TranslatableContents t && t.getKey().equals(why), why + ": " + plan);
		});
		helper.assertTrue(Plan.of(level, List.of(ItemStack.EMPTY), Method.CUT, 4, t -> true) == null, "kosong");
		List<String> wrong = new ArrayList<>();
		for (Food food : Food.values()) {
			if (BuiltInRegistries.ITEM.stream().noneMatch(i -> new ItemStack(i).is(food.tag))) {
				wrong.add(food + " tanpa bahan");
			}
		}
		for (Item item : BuiltInRegistries.ITEM) {
			ItemStack stack = new ItemStack(item);
			if (Arrays.stream(Food.values()).filter(f -> stack.is(f.tag)).count() + (stack.is(Food.TOXIC) ? 1 : 0) > 1) {
				wrong.add(item + " dua golongan");
			}
		}
		helper.assertTrue(wrong.isEmpty(), wrong.toString());
		helper.succeed();
	}

	/** Tiap bagian mob di berkas data langsung bisa dijatuhkan dan dimasak; anomali menjatuhkan semuanya dalam versi langka. */
	@GameTest(maxTicks = 100)
	public void mobPartsComeFromData(GameTestHelper helper) {
		var level = helper.getLevel();
		List<String> wrong = new ArrayList<>();
		CookRules.bodies().forEach((mob, body) -> body.parts().forEach(kind -> {
			Plan plan = Plan.of(level, List.of(Kitchen.part(new Part(mob, kind, false), 1)), Method.GRILL, 1, t -> true);
			if (!plan.ready() || plan.formula().part().kind() != kind || CookRules.served(plan.formula()).poison() != body.toxic() || CookRules.served(Dish.byId(plan.formula().id().replace("grill:", "grill:ginger"))).poison()) {
				wrong.add(mob + " " + kind);
			}
			if (!BuiltInRegistries.ENTITY_TYPE.containsKey(mob)) {
				wrong.add("mob tidak ada " + mob);
			}
		}));
		helper.assertTrue(wrong.isEmpty() && CookRules.bodies().size() == 20, wrong + " dari " + CookRules.bodies().size());
		helper.succeed();
	}

	private static ServerPlayer eater(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.setGameMode(GameType.SURVIVAL);
		return player;
	}

	/** Pemulihan pelan, satu buff makanan sekaligus yang diganti hidangan baru, penawar, dan racun. */
	@GameTest(maxTicks = 200)
	public void eatingDoesWhatItSays(GameTestHelper helper) {
		ServerPlayer player = eater(helper);
		player.setHealth(2);
		Kitchen.dish(Dish.byId("fry:meat+chili"), 1).finishUsingItem(helper.getLevel(), player);
		float now = player.getHealth(), fire = Supper.buff(player).getOrDefault(Stat.FIRE_DAMAGE, 0f);
		helper.runAfterDelay(110, () -> {
			float healed = player.getHealth() - now, wanted = CookRules.served(Dish.byId("fry:meat+chili")).health() / 100 * player.getMaxHealth();
			player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 1000));
			Kitchen.dish(Dish.byId("cut:shallot+turmeric+salt"), 1).finishUsingItem(helper.getLevel(), player);
			Map<Stat, Float> next = Supper.buff(player);
			int weak = player.getEffect(MobEffects.WEAKNESS).getDuration();
			Kitchen.dish(Dish.byId("cut:meat/mineadd:plague_toad#liver"), 1).finishUsingItem(helper.getLevel(), player);
			boolean sick = player.hasEffect(MobEffects.POISON);
			player.removeEffect(Supper.EFFECT);
			boolean gone = Supper.buff(player).isEmpty();
			player.discard();
			helper.assertTrue(fire > 0.17f && fire < 0.19f, "buff api " + fire);
			helper.assertTrue(healed >= wanted * 0.95f, "pulih " + healed + " dari " + wanted);
			helper.assertTrue(next.containsKey(Stat.ARMOR) && !next.containsKey(Stat.FIRE_DAMAGE), "buff bertumpuk " + next);
			helper.assertTrue(weak > 400 && weak <= 500, "penawar " + weak);
			helper.assertTrue(sick && gone, "racun " + sick + ", buff dihapus " + gone);
			helper.succeed();
		});
	}
}
