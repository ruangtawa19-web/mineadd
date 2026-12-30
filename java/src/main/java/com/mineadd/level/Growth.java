package com.mineadd.level;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.util.Mth;

/** Kemajuan satu pemain. deepest = lantai terdalam yang pernah diinjak, -1 = belum. places = tempat yang dipakai berburu belakangan ini. */
public record Growth(int level, int xp, int deepest, List<String> bosses, Map<String, Place> places) {
	/** kills = yang belum pulih saat time (tick dunia). */
	public record Place(double kills, long time) {
		static final Codec<Place> CODEC = RecordCodecBuilder.create(i -> i.group(
				Codec.DOUBLE.fieldOf("kills").forGetter(Place::kills), Codec.LONG.fieldOf("time").forGetter(Place::time)).apply(i, Place::new));

		double left(long now) {
			return Math.max(0, kills - Math.max(0, now - time) / (double) LevelRules.RECOVER);
		}
	}

	static final Growth NEW = new Growth(1, 0, -1, List.of(), Map.of());
	/** Semua kolom boleh hilang, supaya kolom baru nanti tidak menghapus level yang sudah tersimpan. */
	static final Codec<Growth> CODEC = RecordCodecBuilder.create(i -> i.group(
			Codec.INT.optionalFieldOf("level", 1).forGetter(Growth::level),
			Codec.INT.optionalFieldOf("xp", 0).forGetter(Growth::xp),
			Codec.INT.optionalFieldOf("deepest", -1).forGetter(Growth::deepest),
			Codec.STRING.listOf().optionalFieldOf("bosses", List.of()).forGetter(Growth::bosses),
			Codec.unboundedMap(Codec.STRING, Place.CODEC).optionalFieldOf("places", Map.of()).forGetter(Growth::places)).apply(i, Growth::new));

	public Growth {
		level = Math.clamp(level, 1, LevelRules.MAX);
	}

	Growth gain(int amount) {
		int l = level, x = xp + amount;
		while (l < LevelRules.MAX && x >= LevelRules.need(l)) {
			x -= LevelRules.need(l++);
		}
		return new Growth(l, l == LevelRules.MAX ? 0 : x, deepest, bosses, places);
	}

	Growth at(int newLevel) {
		return new Growth(newLevel, 0, deepest, bosses, places);
	}

	Growth reached(int floor) {
		return new Growth(level, xp, floor, bosses, places);
	}

	Growth beat(String boss) {
		Set<String> all = new HashSet<>(bosses);
		all.add(boss);
		return new Growth(level, xp, deepest, List.copyOf(all), places);
	}

	double tired(String place, long now) {
		Place p = places.get(place);
		return p == null ? 0 : p.left(now);
	}

	/** Satu kill lagi di sini; tempat yang sudah pulih dilupakan. */
	Growth hunted(String place, long now) {
		Map<String, Place> next = new HashMap<>(places);
		next.values().removeIf(p -> p.left(now) <= 0);
		// Tidak melewati batasnya terlalu jauh, supaya tempat yang jenuh tetap pulih dalam waktu yang wajar
		next.put(place, new Place(Math.min(LevelRules.DRAINED, tired(place, now) + 1), now));
		return new Growth(level, xp, deepest, bosses, Map.copyOf(next));
	}
}
