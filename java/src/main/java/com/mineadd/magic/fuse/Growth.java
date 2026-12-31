package com.mineadd.magic.fuse;

import com.mineadd.Mineadd;
import com.mineadd.magic.art.Rank;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import java.io.Reader;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.util.StrictJsonParser;

/**
 * Yang bertambah di tiap rank, D sampai SSS. Angkanya di data/mineadd/fuse/rank.json dan bisa dicoba ulang dengan /reload. Barisnya dicari dari yang
 * paling khusus: satu jurus (dash/strike), satu temuan (dash), satu kategori (strike), lalu * untuk semuanya.
 */
enum Growth {
	/** Pengali damage, ukuran, dan lamanya. */
	DAMAGE, SIZE, TIME,
	/** Jumlah tembakan sekali pakai. */
	BOLTS,
	/** Lesatan beruntun, dan jendela sambungnya dalam detik. */
	CHAIN, WINDOW,
	/** Pantulan Lesat + Lompat. */
	BOUNCES,
	/** Gelombang penutup, bagian dari damagenya; 0 = belum terbuka. */
	CLOSE;

	private static final Identifier FILE = Mineadd.id("fuse/rank.json");
	private static final String ALL = "*";
	private static final Codec<Growth> NAME = Codec.STRING.xmap(s -> valueOf(s.toUpperCase(Locale.ROOT)), t -> t.name().toLowerCase(Locale.ROOT));
	private static final Codec<Map<String, Map<Growth, List<Float>>>> CODEC = Codec.unboundedMap(Codec.STRING, Codec.unboundedMap(NAME, Codec.FLOAT.listOf(Rank.values().length, Rank.values().length)));
	private static Map<String, Map<Growth, List<Float>>> rows = Map.of();

	static void register() {
		ResourceLoader.get(PackType.SERVER_DATA).registerReloadListener(Mineadd.id("fuse_growth"), (ResourceManagerReloadListener) Growth::load);
	}

	/** Berkas yang rusak membiarkan angka yang lama tetap dipakai. */
	private static void load(ResourceManager manager) {
		try (Reader reader = manager.openAsReader(FILE)) {
			Map<String, Map<Growth, List<Float>>> next = CODEC.parse(JsonOps.INSTANCE, StrictJsonParser.parse(reader)).getOrThrow();
			next.keySet().stream().filter(id -> !id.equals(ALL) && Thing.byId(id) == null && Cast.byId(id) == null && Stream.of(Kind.values()).noneMatch(k -> k.id().equals(id))).findFirst().ifPresent(id -> {
				throw new IllegalArgumentException("jurus tidak dikenal: " + id);
			});
			if (next.getOrDefault(ALL, Map.of()).size() < values().length) {
				throw new IllegalArgumentException("baris * harus lengkap");
			}
			rows = next;
		} catch (Exception e) {
			Mineadd.LOG.error("{} tidak bisa dibaca", FILE, e);
		}
	}

	float at(Cast cast, Rank rank) {
		return Stream.of(cast.id(), cast.thing().id(), cast.kind().id(), ALL).map(id -> rows.getOrDefault(id, Map.of()).get(this)).filter(row -> row != null).findFirst()
				.map(row -> row.get(rank.ordinal())).orElse(this == DAMAGE || this == SIZE || this == TIME || this == BOLTS || this == CHAIN ? 1f : 0f);
	}
}
