package com.mineadd.rune;

import com.mineadd.Mineadd;
import com.mineadd.furnace.Base;
import com.mineadd.magic.fuse.Atom;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.io.Reader;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.util.StrictJsonParser;
import net.minecraft.world.item.ItemStack;

/** Semua angka rune: data/mineadd/rune/sifat.json, bisa dicoba ulang dengan /reload. Katalis baru cukup ditambah di sana. Dikirim ke client untuk ditulis di layar. */
public final class RuneRules {
	/** Katalis = elemen jurus kecil yang kadang keluar. */
	public record Catalyst(Atom element) {
		static final Codec<Catalyst> CODEC = RecordCodecBuilder.create(i -> i.group(named(Atom::of, Atom::id).fieldOf("element").forGetter(Catalyst::element)).apply(i, Catalyst::new));
	}

	/** chance = peluang jurus katalis di kekuatan 3; share = damagenya, bagian dari pukulan itu; most = damage tertingginya. */
	record Burst(float chance, float share, float most, double radius) {
		static final Codec<Burst> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.floatRange(0, 1).fieldOf("chance").forGetter(Burst::chance), Codec.floatRange(0, 5).fieldOf("share").forGetter(Burst::share),
				Codec.floatRange(0, 10000).fieldOf("most").forGetter(Burst::most), Codec.doubleRange(0, 16).fieldOf("radius").forGetter(Burst::radius)).apply(i, Burst::new));
	}

	/**
	 * essence: elemen, lalu golongan atau jenis benda, lalu stat; jenis menang atas golongan. repeat = nilai bahan ke-1 sampai ke-4 yang sama. strength = pengali kekuatan 1 sampai 5.
	 * most = batas tiap stat dari semua rune yang dipakai. damage = batas jumlah semua tambahan damage.
	 */
	record Rules(Map<Atom, Map<String, Map<Stat, Float>>> essence, Map<Base, Map<Stat, Float>> powder, List<Float> repeat, List<Float> strength, Map<Stat, Float> most, float damage, float crit,
			Burst burst, Map<Identifier, Catalyst> catalysts, int time, int timeEach, float portion) {
		static final Codec<Rules> CODEC = RecordCodecBuilder.create(i -> i.group(
				Codec.unboundedMap(named(Atom::of, Atom::id), Codec.unboundedMap(Codec.STRING, STATS)).fieldOf("essence").forGetter(Rules::essence),
				Codec.unboundedMap(named(Base::byId, Base::id), STATS).fieldOf("powder").forGetter(Rules::powder),
				Codec.FLOAT.listOf(Rune.MOST, Rune.MOST).fieldOf("repeat").forGetter(Rules::repeat), Codec.FLOAT.listOf(5, 5).fieldOf("strength").forGetter(Rules::strength),
				STATS.fieldOf("most").forGetter(Rules::most), Codec.floatRange(0, 10).fieldOf("damage").forGetter(Rules::damage), Codec.floatRange(1, 10).fieldOf("crit").forGetter(Rules::crit),
				Burst.CODEC.fieldOf("burst").forGetter(Rules::burst), Codec.unboundedMap(Identifier.CODEC, Catalyst.CODEC).fieldOf("catalysts").forGetter(Rules::catalysts),
				Codec.intRange(1, 72000).fieldOf("time").forGetter(Rules::time), Codec.intRange(0, 72000).fieldOf("time_each").forGetter(Rules::timeEach),
				Codec.floatRange(0, 1).fieldOf("portion").forGetter(Rules::portion)).apply(i, Rules::new));
	}

	record Sync(Rules rules) implements CustomPacketPayload {
		static final Type<Sync> TYPE = new Type<>(Mineadd.id("rune_rules"));
		static final StreamCodec<RegistryFriendlyByteBuf, Sync> CODEC = ByteBufCodecs.fromCodecWithRegistries(Rules.CODEC).map(Sync::new, Sync::rules);

		@Override
		public Type<Sync> type() {
			return TYPE;
		}
	}

	private static final Codec<Map<Stat, Float>> STATS = Codec.unboundedMap(named(id -> {
		try {
			return Stat.valueOf(id.toUpperCase(Locale.ROOT));
		} catch (IllegalArgumentException e) {
			return null;
		}
	}, Stat::id), Codec.floatRange(0, 10000));
	private static final Identifier FILE = Mineadd.id("rune/sifat.json");
	private static Rules rules;

	private RuneRules() {}

	private static <T> Codec<T> named(Function<String, T> read, Function<T, String> write) {
		return Codec.STRING.comapFlatMap(id -> {
			T made = read.apply(id);
			return made == null ? DataResult.error(() -> "tidak dikenal: " + id) : DataResult.success(made);
		}, write);
	}

	static void register() {
		ResourceLoader.get(PackType.SERVER_DATA).registerReloadListener(Mineadd.id("rune"), (ResourceManagerReloadListener) RuneRules::load);
		PayloadTypeRegistry.clientboundPlay().register(Sync.TYPE, Sync.CODEC);
		ServerLifecycleEvents.SYNC_DATA_PACK_CONTENTS.register((player, joined) -> {
			if (ServerPlayNetworking.canSend(player, Sync.TYPE)) {
				ServerPlayNetworking.send(player, new Sync(rules));
			}
		});
	}

	/** Berkas yang rusak membiarkan angka yang lama tetap dipakai. */
	private static void load(ResourceManager manager) {
		try (Reader reader = manager.openAsReader(FILE)) {
			Rules next = Rules.CODEC.parse(JsonOps.INSTANCE, StrictJsonParser.parse(reader)).getOrThrow();
			for (Atom atom : Atom.ELEMENTS) {
				for (Place place : Place.values()) {
					if (!next.essence.containsKey(atom) || !next.essence.get(atom).containsKey(place.id()) && !next.essence.get(atom).containsKey(place.group.id())) {
						throw new IllegalArgumentException("tanpa efek: " + atom + " di " + place);
					}
				}
			}
			for (Base base : Base.values()) {
				if (!next.powder.containsKey(base)) {
					throw new IllegalArgumentException("tanpa efek: " + base);
				}
			}
			next.catalysts.keySet().forEach(id -> {
				if (!BuiltInRegistries.ITEM.containsKey(id)) {
					throw new IllegalArgumentException("katalis tidak dikenal: " + id);
				}
			});
			rules = next;
		} catch (Exception e) {
			Mineadd.LOG.error("{} tidak bisa dibaca", FILE, e);
		}
	}

	static Rules rules() {
		return rules;
	}

	/** Dipanggil client saat angkanya datang dari server. */
	public static void accept(CustomPacketPayload payload) {
		rules = ((Sync) payload).rules;
	}

	public static CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
		return Sync.TYPE;
	}

	/** Rune dari satu katalis saja dengan elemennya sendiri. @return null kalau bukan katalis */
	public static Rune alone(ItemStack stack) {
		Identifier id = catalyst(stack);
		return id == null ? null : Rune.of(List.of(rules().catalysts().get(id).element()), List.of(), List.of(id));
	}

	/** @return null kalau bukan katalis */
	static Identifier catalyst(ItemStack stack) {
		Identifier id = BuiltInRegistries.ITEM.getKey(stack.getItem());
		return !stack.isEmpty() && rules != null && rules.catalysts.containsKey(id) ? id : null;
	}

	/** @return null kalau runenya tanpa katalis, atau katalisnya sudah tidak ada di daftar */
	static Catalyst catalyst(Rune rune) {
		return rune.catalyst() == null || rules == null ? null : rules.catalysts.get(rune.catalyst());
	}

	/** Banyaknya rune yang bisa dibuat sekarang; bertambah sendiri tiap ada katalis baru. */
	public static int count() {
		return Rune.count(rules == null ? 0 : rules.catalysts.size());
	}

	static float chance(Carved carved) {
		return rules.burst.chance * rules.strength.get(carved.strength() - 1);
	}

	/** Lama mengukir dalam tick. */
	static int time(Rune rune, int portions) {
		int parts = rune.essences().size() + rune.powders().size() + (rune.catalyst() == null ? 0 : 1);
		return Math.round((rules.time + rules.timeEach * parts) * (1 + rules.portion * (portions - 1)));
	}

	/** Bahan yang sama berkali-kali menguatkan efeknya, makin kecil tambahannya. */
	private static <T> void add(Map<Stat, Float> sum, List<T> parts, Function<T, Map<Stat, Float>> gives, float times) {
		for (T part : parts.stream().distinct().toList()) {
			float worth = 0;
			for (int i = 0; i < Collections.frequency(parts, part); i++) {
				worth += rules.repeat.get(i);
			}
			for (Map.Entry<Stat, Float> e : gives.apply(part).entrySet()) {
				sum.merge(e.getKey(), e.getValue() * worth * times, Float::sum);
			}
		}
	}

	/** Efek satu rune di satu jenis benda, belum dibatasi. */
	static Map<Stat, Float> stats(Carved carved, Place place) {
		Map<Stat, Float> sum = new EnumMap<>(Stat.class);
		if (rules != null) {
			float times = rules.strength.get(carved.strength() - 1);
			add(sum, carved.rune().essences(), atom -> {
				Map<String, Map<Stat, Float>> where = rules.essence.get(atom);
				return where.containsKey(place.id()) ? where.get(place.id()) : where.get(place.group.id());
			}, times);
			add(sum, carved.rune().powders(), rules.powder::get, times);
		}
		return sum;
	}
}
