package com.mineadd.studio;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.regex.Pattern;
import net.minecraft.util.GsonHelper;

/**
 * Ukuran mob dalam blok, dihitung dari kubus modelnya.
 *
 * @param width  lebar hitbox: badan dan kaki saja, supaya sayap dan ekor tidak menabrak dinding
 * @param height tinggi hitbox
 * @param reach  jarak terjauh bagian model dari titik tengah, untuk menentukan kapan mob terlihat di layar
 */
public record StudioShape(float width, float height, float reach) {
	private static final Pattern LIMB = Pattern.compile("^(wing|tail|neck|head|jaw|horn|ear|arm|tent|fin|spine).*");
	private static final float MAX_WIDTH = 4;
	private static final float MAX_HEIGHT = 8;

	/** Ukuran pemain, dipakai kalau mob tidak punya model. */
	public static StudioShape humanoid(float scale) {
		return clamp(0.6f * scale, 1.9f * scale, 2 * scale);
	}

	public static StudioShape measure(JsonObject geo, float scale) {
		Box all = new Box();
		Box torso = new Box();
		JsonObject model = GsonHelper.getAsJsonArray(geo, "minecraft:geometry").get(0).getAsJsonObject();
		for (JsonElement b : GsonHelper.getAsJsonArray(model, "bones")) {
			JsonObject bone = b.getAsJsonObject();
			boolean limb = LIMB.matcher(GsonHelper.getAsString(bone, "name")).matches();
			for (JsonElement c : GsonHelper.getAsJsonArray(bone, "cubes", new JsonArray())) {
				all.add(c.getAsJsonObject());
				if (!limb) {
					torso.add(c.getAsJsonObject());
				}
			}
		}
		if (all.empty()) {
			throw new IllegalArgumentException("model tidak punya kubus");
		}
		Box body = torso.empty() ? all : torso;
		float unit = scale / 16;
		// Hitbox Minecraft selalu persegi, jadi dipakai rata-rata lebar dan panjang badan.
		float width = (float) (body.size(0) + body.size(2)) / 2 * unit;
		return clamp(width, (float) Math.max(body.max[1], 4) * unit, (float) all.reach() * unit);
	}

	private static StudioShape clamp(float width, float height, float reach) {
		return new StudioShape(Math.clamp(width, 0.25f, MAX_WIDTH), Math.clamp(height, 0.25f, MAX_HEIGHT),
				Math.clamp(reach, 1, 128));
	}

	private static final class Box {
		private final double[] min = {Double.MAX_VALUE, Double.MAX_VALUE, Double.MAX_VALUE};
		private final double[] max = {-Double.MAX_VALUE, -Double.MAX_VALUE, -Double.MAX_VALUE};

		void add(JsonObject cube) {
			JsonArray origin = GsonHelper.getAsJsonArray(cube, "origin");
			JsonArray size = GsonHelper.getAsJsonArray(cube, "size");
			for (int i = 0; i < 3; i++) {
				double from = origin.get(i).getAsDouble();
				min[i] = Math.min(min[i], from);
				max[i] = Math.max(max[i], from + size.get(i).getAsDouble());
			}
		}

		boolean empty() {
			return min[0] > max[0];
		}

		double size(int axis) {
			return max[axis] - min[axis];
		}

		double reach() {
			double far = 0;
			for (int i = 0; i < 3; i++) {
				far = Math.max(far, Math.max(Math.abs(min[i]), Math.abs(max[i])));
			}
			return far;
		}
	}
}
