package com.mineadd.client.anim;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Satu gerakan pemain. Tiap bagian punya kunci "tick:x,y,z" dalam derajat, dipisah spasi; tanda ! sesudah angkanya berarti
 * sampai ke kunci itu dengan menyentak (cepat lalu tertahan), dipakai untuk pukulannya.
 *
 * Lengan: x minus = terangkat ke depan (-90 lurus ke depan, -180 lurus ke atas), y plus = ke kanan, z plus = ke kanan.
 */
final class Clip {
	enum Part {
		RIGHT_ARM, LEFT_ARM, RIGHT_LEG, LEFT_LEG,
		/** Ditambahkan ke arah kepala yang sebenarnya. */
		HEAD,
		/** Hanya y: badan atas memutar bersama kedua lengan. */
		TWIST,
		/** Seluruh badan bertumpu di kaki: condong depan, putar, miring kanan. */
		LEAN,
		/** Seluruh badan berputar di pinggang, untuk salto. */
		FLIP,
		/** Geser dalam perseratus blok: kanan, atas, depan. */
		MOVE,
		/** Senjata diputar di genggaman: x = 90 berarti searah lengan. */
		ITEM
	}

	private record Key(float at, float x, float y, float z, boolean snap) {}

	final int length;
	private final Map<Part, List<Key>> tracks = new EnumMap<>(Part.class);

	Clip(int length) {
		this.length = length;
	}

	Clip key(Part part, String keys) {
		List<Key> out = new ArrayList<>();
		for (String key : keys.split(" ")) {
			boolean snap = key.endsWith("!");
			String[] at = (snap ? key.substring(0, key.length() - 1) : key).split(":");
			float[] v = new float[3];
			String[] n = at[1].split(",");
			for (int i = 0; i < 3; i++) {
				v[i] = Float.parseFloat(n[i]);
			}
			out.add(new Key(Float.parseFloat(at[0]), v[0], v[1], v[2], snap));
		}
		tracks.put(part, out);
		return this;
	}

	Clip right(String keys) {
		return key(Part.RIGHT_ARM, keys);
	}

	Clip left(String keys) {
		return key(Part.LEFT_ARM, keys);
	}

	Clip legs(String right, String left) {
		return key(Part.RIGHT_LEG, right).key(Part.LEFT_LEG, left);
	}

	Clip twist(String keys) {
		return key(Part.TWIST, keys);
	}

	Clip lean(String keys) {
		return key(Part.LEAN, keys);
	}

	Clip flip(String keys) {
		return key(Part.FLIP, keys);
	}

	Clip move(String keys) {
		return key(Part.MOVE, keys);
	}

	Clip head(String keys) {
		return key(Part.HEAD, keys);
	}

	Clip item(String keys) {
		return key(Part.ITEM, keys);
	}

	/** Lengan kiri ikut memegang gagangnya. */
	Clip both(String keys) {
		return right(keys).left(String.join(" ", Arrays.stream(keys.split(" ")).map(k -> {
			boolean snap = k.endsWith("!");
			String[] at = (snap ? k.substring(0, k.length() - 1) : k).split(":"), n = at[1].split(",");
			return at[0] + ":" + n[0] + "," + (Float.parseFloat(n[1]) + 38) + "," + n[2] + (snap ? "!" : "");
		}).toList()));
	}

	/** @return x, y, z saat itu, atau null kalau bagian ini tidak digerakkan */
	float[] at(Part part, float time) {
		List<Key> keys = tracks.get(part);
		if (keys == null) {
			return null;
		}
		Key a = keys.getFirst();
		for (Key b : keys) {
			if (time < b.at) {
				float t = b.at == a.at ? 1 : Math.max(0, (time - a.at) / (b.at - a.at));
				t = b.snap ? 1 - (1 - t) * (1 - t) * (1 - t) : t * t * (3 - 2 * t);
				return new float[] {a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t, a.z + (b.z - a.z) * t};
			}
			a = b;
		}
		return new float[] {a.x, a.y, a.z};
	}
}
