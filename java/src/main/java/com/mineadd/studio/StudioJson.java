package com.mineadd.studio;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.GsonHelper;

/** Membaca angka, warna, dan daftar dari paket dengan batas yang aman. */
public final class StudioJson {
	private StudioJson() {}

	public static double number(JsonObject o, String key, double fallback, double min, double max) {
		double value = o.has(key) && !o.get(key).isJsonNull() ? GsonHelper.getAsDouble(o, key) : fallback;
		return Double.isFinite(value) ? Math.clamp(value, min, max) : fallback;
	}

	/** "#rrggbb" menjadi 0xRRGGBB. */
	public static int color(JsonObject o, String key, int fallback) {
		String hex = o.has(key) && !o.get(key).isJsonNull() ? GsonHelper.getAsString(o, key) : "";
		return hex.matches("#[0-9a-fA-F]{6}") ? Integer.parseInt(hex.substring(1), 16) : fallback;
	}

	public static List<String> strings(JsonObject o, String key) {
		List<String> out = new ArrayList<>();
		for (JsonElement e : GsonHelper.getAsJsonArray(o, key, new JsonArray())) {
			out.add(e.getAsString());
		}
		return out;
	}
}
