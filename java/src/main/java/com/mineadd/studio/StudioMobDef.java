package com.mineadd.studio;

import static com.mineadd.studio.StudioJson.color;
import static com.mineadd.studio.StudioJson.number;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;

/** Satu mob dari content.json, semua angka sudah dibatasi ke rentang yang aman. */
public record StudioMobDef(ResourceLocation id, boolean boss, double health, double attack, double speed,
		double knockbackResistance, double followRange, float scale, boolean fireImmune, boolean burnsInDaylight,
		int xp, int eggBase, int eggOverlay, Spawn spawn, Model model, StudioShape shape, StudioAnimations animations,
		Skills skills) {

	public static final double MAX_HEALTH = 100_000;

	/** @param animations null = model diam */
	public record Model(ResourceLocation geo, ResourceLocation texture, ResourceLocation animations) {}

	public record Spawn(String biome, int weight, int min, int max, int maxLight, boolean surface, boolean underground) {}

	/** @param interval jeda antar skill dalam tick */
	public record Skills(List<ResourceLocation> always, List<Phase> phases, int interval) {
		public boolean isEmpty() {
			return always.isEmpty() && phases.isEmpty();
		}
	}

	/** Skill tambahan saat nyawa di bawah sekian bagian (0 sampai 1). */
	public record Phase(double health, List<ResourceLocation> skills) {}

	static StudioMobDef parse(ResourceLocation id, JsonObject o, StudioPack pack, Consumer<String> problem) {
		String rank = GsonHelper.getAsString(o, "rank", "biasa");
		float scale = (float) number(o, "scale", 1, 0.1, 20);

		Model model = null;
		StudioShape shape = StudioShape.humanoid(scale);
		StudioAnimations animations = StudioAnimations.NONE;
		if (o.get("model") instanceof JsonObject m) {
			try {
				ResourceLocation geo = asset(m, "geo", "geo/", pack);
				ResourceLocation texture = asset(m, "texture", "textures/", pack);
				shape = StudioShape.measure(pack.json(assetPath(geo)), scale);
				ResourceLocation anim = null;
				if (m.has("animations") && !m.get("animations").isJsonNull()) {
					anim = asset(m, "animations", "animations/", pack);
					String path = assetPath(anim);
					JsonObject original = pack.json(path);
					animations = StudioAnimations.scan(original);
					String adapted = StudioAnimations.adapt(original).toString();
					pack.put(path, () -> adapted);
				}
				model = new Model(geo, texture, anim);
			} catch (IOException | RuntimeException e) {
				animations = StudioAnimations.NONE;
				problem.accept("model " + id.getPath() + " tidak bisa dipakai (" + e.getMessage() + "), diganti model sementara");
			}
		}

		Spawn spawn = null;
		if (o.get("spawn") instanceof JsonObject s) {
			int min = (int) number(s, "min", 1, 1, 10);
			spawn = new Spawn(GsonHelper.getAsString(s, "biomeTag", "monster"), (int) number(s, "weight", 40, 1, 1000),
					min, (int) number(s, "max", 3, min, 10), (int) number(s, "maxLight", 7, 0, 15),
					GsonHelper.getAsBoolean(s, "surface", true), GsonHelper.getAsBoolean(s, "underground", true));
		}

		JsonObject egg = GsonHelper.getAsJsonObject(o, "egg", new JsonObject());
		return new StudioMobDef(id, rank.equals("bos") || rank.equals("minibos"),
				number(o, "health", 20, 1, MAX_HEALTH), number(o, "attack", 4, 0, 2048), number(o, "speed", 0.25, 0.05, 2),
				number(o, "armor", 0, 0, 1), number(o, "followRange", 24, 4, 128), scale,
				GsonHelper.getAsBoolean(o, "fireImmune", false), GsonHelper.getAsBoolean(o, "burnsInDaylight", false),
				(int) number(o, "xp", 5, 0, 100_000), color(egg, "base", 0x3a3a4a), color(egg, "overlay", 0xc0392b),
				spawn, model, shape, animations, skills(id, o));
	}

	private static Skills skills(ResourceLocation mob, JsonObject o) {
		List<Phase> phases = new ArrayList<>();
		for (JsonElement e : GsonHelper.getAsJsonArray(o, "phases", new JsonArray())) {
			JsonObject phase = e.getAsJsonObject();
			phases.add(new Phase(number(phase, "hp", 50, 1, 100) / 100, skillIds(mob, phase)));
		}
		return new Skills(skillIds(mob, o), List.copyOf(phases), (int) number(o, "skillInterval", 100, 10, 12_000));
	}

	private static List<ResourceLocation> skillIds(ResourceLocation mob, JsonObject o) {
		return StudioJson.strings(o, "skills").stream()
				.map(name -> ResourceLocation.fromNamespaceAndPath(mob.getNamespace(), name)).toList();
	}

	private static ResourceLocation asset(JsonObject o, String key, String folder, StudioPack pack) throws IOException {
		ResourceLocation id = ResourceLocation.parse(GsonHelper.getAsString(o, key));
		if (!id.getPath().startsWith(folder) || !pack.has(assetPath(id))) {
			throw new IOException("file " + id + " tidak ada");
		}
		return id;
	}

	private static String assetPath(ResourceLocation id) {
		return "assets/" + id.getNamespace() + "/" + id.getPath();
	}
}
