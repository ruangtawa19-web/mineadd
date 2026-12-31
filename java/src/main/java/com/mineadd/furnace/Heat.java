package com.mineadd.furnace;

import com.mineadd.Mineadd;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.io.Reader;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.tags.TagKey;
import net.minecraft.util.StrictJsonParser;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;

/** Suhu tungku dalam derajat Celsius: bahan bakar, titik lebur, dan lamanya. Angkanya di data/mineadd/tungku/panas.json dan bisa dicoba ulang dengan /reload. */
public final class Heat {
	/** Suhu tungku yang mati. */
	public static final int ROOM = 20;

	/** items = id item, atau # di depan untuk tag. */
	private record Fuel(String items, int heat) {
		static final Codec<Fuel> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.STRING.fieldOf("items").forGetter(Fuel::items), DEGREES.fieldOf("heat").forGetter(Fuel::heat)).apply(i, Fuel::new));

		boolean is(ItemStack stack) {
			return items.startsWith("#") ? stack.is(TagKey.create(Registries.ITEM, Identifier.parse(items.substring(1)))) : BuiltInRegistries.ITEM.getKey(stack.getItem()).toString().equals(items);
		}
	}

	/** rise dan fall = derajat per tick. third = tambahan untuk bahan ketiga, essence = tambahan untuk esensi. portion = tambahan waktu tiap porsi sesudah yang pertama. */
	public record Rules(List<Fuel> fuels, int otherFuel, int pump, int fireEssence, int essenceTicks, float rise, float fall, Map<Base, Integer> melt, int third, int essence, int time, int timeEach, float portion) {
		static final Codec<Rules> CODEC = RecordCodecBuilder.create(i -> i.group(
				Fuel.CODEC.listOf().fieldOf("fuels").forGetter(Rules::fuels), DEGREES.fieldOf("other_fuel").forGetter(Rules::otherFuel), DEGREES.fieldOf("pump").forGetter(Rules::pump),
				DEGREES.fieldOf("fire_essence").forGetter(Rules::fireEssence), Codec.intRange(1, 72000).fieldOf("essence_ticks").forGetter(Rules::essenceTicks),
				Codec.floatRange(0.01f, 100).fieldOf("rise").forGetter(Rules::rise), Codec.floatRange(0.01f, 100).fieldOf("fall").forGetter(Rules::fall),
				Codec.unboundedMap(Codec.STRING.xmap(s -> Base.valueOf(s.toUpperCase(Locale.ROOT)), Base::id), DEGREES).fieldOf("melt").forGetter(Rules::melt),
				DEGREES.fieldOf("third").forGetter(Rules::third), DEGREES.fieldOf("essence").forGetter(Rules::essence), Codec.intRange(1, 72000).fieldOf("time").forGetter(Rules::time),
				Codec.intRange(0, 72000).fieldOf("time_each").forGetter(Rules::timeEach), Codec.floatRange(0, 1).fieldOf("portion").forGetter(Rules::portion)).apply(i, Rules::new));
	}

	private static final Codec<Integer> DEGREES = Codec.intRange(0, 5000);
	private static final Identifier FILE = Mineadd.id("tungku/panas.json");
	private static Rules rules;

	private Heat() {}

	static void register() {
		ResourceLoader.get(PackType.SERVER_DATA).registerReloadListener(Mineadd.id("heat"), (ResourceManagerReloadListener) Heat::load);
	}

	/** Berkas yang rusak membiarkan angka yang lama tetap dipakai. */
	private static void load(ResourceManager manager) {
		try (Reader reader = manager.openAsReader(FILE)) {
			Rules next = Rules.CODEC.parse(JsonOps.INSTANCE, StrictJsonParser.parse(reader)).getOrThrow();
			for (Base base : Base.values()) {
				if (!next.melt.containsKey(base)) {
					throw new IllegalArgumentException("tanpa titik lebur: " + base);
				}
			}
			rules = next;
		} catch (Exception e) {
			Mineadd.LOG.error("{} tidak bisa dibaca", FILE, e);
		}
	}

	public static Rules rules() {
		return rules;
	}

	/** Suhu tertinggi yang dicapai bahan bakar ini sendirian. */
	public static int of(ItemStack fuel) {
		return rules.fuels.stream().filter(f -> f.is(fuel)).mapToInt(Fuel::heat).findFirst().orElse(rules.otherFuel);
	}

	/** Suhu paling rendah supaya paduan ini jadi. */
	public static int needed(Alloy alloy) {
		int melt = alloy.bases().stream().mapToInt(rules.melt::get).max().orElseThrow();
		return melt + (alloy.bases().size() > 2 ? rules.third : 0) + (alloy.essence() == null ? 0 : rules.essence);
	}

	/** Lamanya sesudah cukup panas, dalam tick. */
	public static int time(Alloy alloy, int portions) {
		int parts = alloy.bases().size() - 1 + (alloy.essence() == null ? 0 : 1);
		return Math.round((rules.time + rules.timeEach * parts) * (1 + rules.portion * (portions - 1)));
	}
}
