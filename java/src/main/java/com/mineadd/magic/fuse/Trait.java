package com.mineadd.magic.fuse;

import com.mineadd.Mineadd;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import java.io.Reader;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.util.StrictJsonParser;

/**
 * Sifat yang disumbang isi sebuah sihir. Angkanya di data/mineadd/fuse/sifat.json dan bisa dicoba ulang dengan /reload: satu baris untuk tiap elemen,
 * tiap pasangan (reaksinya), dan yang bernama sendiri. Sihir yang lebih besar mewarisi semua baris yang ada di dalamnya, menurut porsinya.
 */
enum Trait {
	/** Bagian damage tambahan: ke semua, dan ke mayat hidup. */
	DAMAGE, UNDEAD,
	/** Lamanya dalam detik. SCALD = damage kecil tiap detik, LOST = musuh kehilangan sasaran, ROOT = tidak bisa pindah tapi masih menyerang. */
	BURN, SCALD, SLOW, GLOW, WITHER, POISON, WEAKEN, LOST, ROOT, STUN,
	/** Kecepatan terlempar. */
	LIFT, PUSH,
	/** Bagian damage yang melompat ke satu musuh terdekat. SPREAD = api menular sejauh sekian blok. */
	CHAIN, SPREAD,
	/** Untuk pemakainya: bagian damage yang diserap, nyawa, dan detik. */
	LEECH, MEND, GUARD, HASTE;

	private static final Identifier FILE = Mineadd.id("fuse/sifat.json");
	private static final Codec<Trait> NAME = Codec.STRING.xmap(s -> valueOf(s.toUpperCase(Locale.ROOT)), t -> t.name().toLowerCase(Locale.ROOT));
	static final Codec<Map<String, Map<Trait, Float>>> CODEC = Codec.unboundedMap(Codec.STRING, Codec.unboundedMap(NAME, Codec.FLOAT));
	private static Map<Thing, Map<Trait, Float>> rows = Map.of();

	static void register() {
		ResourceLoader.get(PackType.SERVER_DATA).registerReloadListener(Mineadd.id("fuse_traits"), (ResourceManagerReloadListener) Trait::load);
	}

	/** Berkas yang rusak membiarkan angka yang lama tetap dipakai. */
	private static void load(ResourceManager manager) {
		try (Reader reader = manager.openAsReader(FILE)) {
			Map<Thing, Map<Trait, Float>> next = new HashMap<>();
			CODEC.parse(JsonOps.INSTANCE, StrictJsonParser.parse(reader)).getOrThrow().forEach((id, traits) -> {
				Thing thing = Thing.byId(id);
				if (thing == null) {
					throw new IllegalArgumentException("sihir tidak dikenal: " + id);
				}
				next.put(thing, traits);
			});
			rows = next;
		} catch (Exception e) {
			Mineadd.LOG.error("{} tidak bisa dibaca", FILE, e);
		}
	}

	static boolean has(Thing thing) {
		return rows.containsKey(thing);
	}

	/** Isi small ada berapa kali di dalam big. */
	private static int times(Thing small, Thing big) {
		return small.atoms().stream().distinct().mapToInt(a -> Collections.frequency(big.atoms(), a) / Collections.frequency(small.atoms(), a)).min().orElse(0);
	}

	static Map<Trait, Float> of(Thing thing) {
		Map<Trait, Float> out = new EnumMap<>(Trait.class);
		rows.forEach((row, traits) -> {
			float share = (float) times(row, thing) * row.atoms().size() / thing.atoms().size();
			if (share > 0) {
				traits.forEach((trait, amount) -> out.merge(trait, amount * share, Float::sum));
			}
		});
		return out;
	}

	static List<Trait> all() {
		return Arrays.asList(values());
	}
}
