package com.mineadd.studio;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import com.mineadd.studio.skill.StudioSkill;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.util.GsonHelper;

/** Nama animasi yang dipakai mob. null = tidak ada di file. */
public record StudioAnimations(String idle, String walk, List<Attack> attacks) {
	public static final StudioAnimations NONE = new StudioAnimations(null, null, List.of());
	private static final Pattern ANIM_TIME = Pattern.compile("\\b(?:q|query)\\.anim_time\\b");

	/** @param ticks panjang animasi */
	public record Attack(String name, int ticks) {
		/** Saat pukulan mengenai target, kira-kira di tengah gerakan. */
		public int hitTick() {
			return Math.max(1, Math.round(ticks * 0.45f));
		}
	}

	/** Format Bedrock: nama seperti "animation.naga.attack_tail"; yang dilihat bagian terakhirnya. */
	public static StudioAnimations scan(JsonObject file) {
		String idle = null;
		String walk = null;
		List<Attack> attacks = new ArrayList<>();
		for (Map.Entry<String, JsonElement> e : GsonHelper.getAsJsonObject(file, "animations").entrySet()) {
			String kind = kind(e.getKey());
			if (kind.equals("idle")) {
				idle = e.getKey();
			} else if (kind.equals("walk")) {
				walk = e.getKey();
			} else if (kind.startsWith("attack")) {
				double seconds = GsonHelper.getAsDouble(e.getValue().getAsJsonObject(), "animation_length", 0.5);
				attacks.add(new Attack(e.getKey(), (int) Math.clamp(Math.round(seconds * 20), 2, 100)));
			}
		}
		return new StudioAnimations(idle, walk, List.copyOf(attacks));
	}

	/** Semburan dan tembakan memakai animasi mulut kalau ada. null = mob ini tidak punya animasi serang. */
	public Attack forSkill(StudioSkill.Kind skill) {
		String wanted = switch (skill) {
			case CONE, BEAM, PROJECTILE -> "attack_breath";
			case NOVA, WALL, TRAP -> "attack_stomp";
			default -> "attack";
		};
		return attacks.stream().filter(a -> kind(a.name()).equals(wanted)).findFirst()
				.orElse(attacks.isEmpty() ? null : attacks.get(0));
	}

	private static String kind(String name) {
		return name.substring(name.lastIndexOf('.') + 1);
	}

	/**
	 * Menyesuaikan animasi Bedrock untuk GeckoLib:
	 * "anim_time_update" (langkah kaki mengikuti jarak) tidak dikenal GeckoLib, jadi rumusnya dimasukkan langsung;
	 * dan karena idle berhenti saat berjalan, gerakan idle yang tidak ada di walk (ekor, kepala) ikut disalin.
	 */
	public static JsonObject adapt(JsonObject file) {
		JsonObject idleBones = new JsonObject();
		JsonObject walkBones = null;
		for (Map.Entry<String, JsonElement> e : GsonHelper.getAsJsonObject(file, "animations").entrySet()) {
			JsonObject anim = e.getValue().getAsJsonObject();
			if (!anim.has("bones")) {
				continue;
			}
			if (anim.has("anim_time_update")) {
				String time = Matcher.quoteReplacement("(" + anim.remove("anim_time_update").getAsString() + ")");
				anim.add("bones", replaceTime(anim.get("bones"), time));
			}
			switch (kind(e.getKey())) {
				case "idle" -> idleBones = anim.getAsJsonObject("bones");
				case "walk" -> walkBones = anim.getAsJsonObject("bones");
				default -> { }
			}
		}
		if (walkBones != null) {
			for (Map.Entry<String, JsonElement> bone : idleBones.entrySet()) {
				if (!walkBones.has(bone.getKey())) {
					walkBones.add(bone.getKey(), bone.getValue().deepCopy());
				}
			}
		}
		return file;
	}

	private static JsonElement replaceTime(JsonElement in, String time) {
		if (in instanceof JsonObject obj) {
			JsonObject out = new JsonObject();
			obj.entrySet().forEach(e -> out.add(e.getKey(), replaceTime(e.getValue(), time)));
			return out;
		}
		if (in instanceof JsonArray array) {
			JsonArray out = new JsonArray(array.size());
			array.forEach(e -> out.add(replaceTime(e, time)));
			return out;
		}
		return in instanceof JsonPrimitive p && p.isString()
				? new JsonPrimitive(ANIM_TIME.matcher(p.getAsString()).replaceAll(time)) : in;
	}
}
