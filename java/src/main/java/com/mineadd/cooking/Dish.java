package com.mineadd.cooking;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/** Satu hidangan: cara masak dan satu sampai empat bahan tanpa urutan, paling banyak satu di antaranya bagian mob. part null = tanpa. */
public record Dish(Method method, List<Food> foods, Part part) {
	public static final int MOST = 4;
	/** Hidangan tanpa bagian mob, dan tambahannya untuk tiap bagian; dihitung ulang di DishTests. */
	private static final int PLAIN = 29920, EACH = 5700;
	public static final Codec<Dish> CODEC = Codec.STRING.comapFlatMap(id -> {
		Dish dish = byId(id);
		return dish == null ? DataResult.error(() -> "hidangan tidak dikenal: " + id) : DataResult.success(dish);
	}, Dish::id);
	public static final StreamCodec<ByteBuf, Dish> STREAM_CODEC = ByteBufCodecs.STRING_UTF8.map(Dish::byId, Dish::id);

	public Dish {
		foods = foods.stream().sorted().toList();
		int size = foods.size() + (part == null ? 0 : 1);
		if (size == 0 || size > MOST) {
			throw new IllegalArgumentException(foods + " " + part);
		}
	}

	/** @return null kalau melanggar aturan: kosong, lebih dari empat bahan, dua bagian mob, atau tanpa alat */
	public static Dish of(Method method, Collection<Food> foods, Collection<Part> parts) {
		int size = foods.size() + parts.size();
		return method == null || size == 0 || size > MOST || parts.size() > 1 ? null : new Dish(method, List.copyOf(foods), parts.stream().findFirst().orElse(null));
	}

	/** Banyaknya hidangan kalau bagian mobnya sebanyak ini. */
	static int count(int parts) {
		return PLAIN + EACH * parts;
	}

	/** Seperti "boil:meat+vegetable" atau "fry:meat+chili/mineadd:orc#liver". */
	public String id() {
		return method.id() + ":" + foods.stream().map(Food::id).collect(Collectors.joining("+")) + (part == null ? "" : "/" + part.id());
	}

	/** @return null kalau tidak dikenal */
	public static Dish byId(String id) {
		int colon = id.indexOf(':'), cut = id.indexOf('/');
		if (colon < 0 || cut >= 0 && cut < colon) {
			return null;
		}
		Part part = cut < 0 ? null : Part.byId(id.substring(cut + 1));
		List<Food> foods = new ArrayList<>();
		for (String word : Arrays.stream(id.substring(colon + 1, cut < 0 ? id.length() : cut).split("\\+")).filter(s -> !s.isEmpty()).toList()) {
			foods.add(Food.byId(word));
		}
		return cut >= 0 && part == null || foods.contains(null) ? null : of(Method.byId(id.substring(0, colon)), foods, part == null ? List.of() : List.of(part));
	}

	public int count(Food food) {
		return Collections.frequency(foods, food);
	}

	/** Bahan utamanya, untuk gambar dan sebutannya: yang bukan rempah dan paling banyak. @return null kalau hanya rempah atau bagian mob */
	public Food main() {
		return foods.stream().filter(f -> !f.spice).max(Comparator.<Food>comparingInt(this::count).thenComparing(Comparator.reverseOrder())).orElse(null);
	}

	/** Bahan kedua untuk gambar. @return null kalau tidak ada */
	public Food second() {
		Food main = main();
		return foods.stream().filter(f -> !f.spice && f != main).findFirst().orElse(null);
	}

	/** Seperti "Sup Hati Orc Daging Ganda Sangat Pedas". Dua hidangan berbeda tidak pernah bernama sama. */
	public Component name() {
		MutableComponent words = Component.empty();
		if (part != null) {
			words.append(part.name());
		}
		for (Food food : foods.stream().distinct().filter(f -> !f.spice).toList()) {
			words.append(words.getSiblings().isEmpty() ? "" : " ").append(count(food) == 1 ? food.word() : Component.translatable("mineadd.alloy.times." + count(food), food.word()));
		}
		if (words.getSiblings().isEmpty()) {
			words.append(Component.translatable("mineadd.food.only_spice"));
		}
		Component name = Component.translatable("mineadd.method." + method.id() + ".dish", words);
		for (Food food : foods.stream().distinct().filter(f -> f.spice).toList()) {
			name = Component.translatable("mineadd.food.tasting", name, food.taste(count(food)));
		}
		return name;
	}

	/** Warna kuah atau isinya: rata-rata bahannya, rempah ikut mewarnai. */
	public int color() {
		int[] sum = new int[3];
		List<Integer> all = new ArrayList<>(foods.stream().map(f -> f.color).toList());
		if (part != null) {
			all.add(CookRules.color(part.mob()));
		}
		for (int color : all) {
			for (int i = 0; i < 3; i++) {
				sum[i] += color >> 16 - i * 8 & 0xFF;
			}
		}
		return sum[0] / all.size() << 16 | sum[1] / all.size() << 8 | sum[2] / all.size();
	}
}
