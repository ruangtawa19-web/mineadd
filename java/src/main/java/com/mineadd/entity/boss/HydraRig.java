package com.mineadd.entity.boss;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Letak kepala Hydra di server, dihitung dari berkas model dan gerakan yang sama dengan yang digambar client. Jadi yang bisa
 * dipukul selalu ada di tempat kepalanya terlihat, dan mengubah gerakan di hydra.py tidak perlu mengubah angka di sini.
 */
final class HydraRig {
	/** Titik tengah kepala dari sendinya, dalam piksel model: sedikit ke depan dan ke atas. */
	private static final Vector3f SKULL = new Vector3f(0, 1, -8);

	private record Bone(String parent, Vector3f pivot) {}

	private record Key(double time, Vector3f value) {}

	private record Track(List<Key> turn, List<Key> move) {}

	private static final Map<String, Bone> BONES = new HashMap<>();
	private static final Map<String, Map<String, Track>> MOTIONS = new HashMap<>();

	static {
		for (JsonElement e : read("geckolib/models/hydra.geo.json").getAsJsonArray("minecraft:geometry").get(0).getAsJsonObject().getAsJsonArray("bones")) {
			JsonObject bone = e.getAsJsonObject();
			BONES.put(bone.get("name").getAsString(), new Bone(bone.has("parent") ? bone.get("parent").getAsString() : null, bone.has("pivot") ? vector(bone.get("pivot")) : new Vector3f()));
		}
		read("geckolib/animations/hydra.animation.json").getAsJsonObject("animations").entrySet().forEach(motion -> {
			Map<String, Track> tracks = new HashMap<>();
			motion.getValue().getAsJsonObject().getAsJsonObject("bones").entrySet()
					.forEach(b -> tracks.put(b.getKey(), new Track(keys(b.getValue().getAsJsonObject(), "rotation"), keys(b.getValue().getAsJsonObject(), "position"))));
			MOTIONS.put(motion.getKey(), tracks);
		});
	}

	private HydraRig() {}

	private static JsonObject read(String path) {
		try (InputStream in = HydraRig.class.getResourceAsStream("/assets/mineadd/" + path)) {
			return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	private static Vector3f vector(JsonElement e) {
		return new Vector3f(e.getAsJsonArray().get(0).getAsFloat(), e.getAsJsonArray().get(1).getAsFloat(), e.getAsJsonArray().get(2).getAsFloat());
	}

	private static List<Key> keys(JsonObject bone, String channel) {
		List<Key> out = new ArrayList<>();
		if (bone.has(channel) && bone.get(channel).isJsonArray()) {
			out.add(new Key(0, vector(bone.get(channel)))); // sikap yang tidak berubah ditulis tanpa waktu
		} else if (bone.has(channel)) {
			bone.getAsJsonObject(channel).entrySet().forEach(k -> out.add(new Key(Double.parseDouble(k.getKey()), vector(k.getValue()))));
			out.sort((a, b) -> Double.compare(a.time, b.time));
		}
		return out;
	}

	private static Vector3f at(List<Key> keys, double time) {
		for (int i = 1; i < keys.size(); i++) {
			Key a = keys.get(i - 1), b = keys.get(i);
			if (time < b.time) {
				return new Vector3f(a.value).lerp(b.value, (float) Math.clamp((time - a.time) / (b.time - a.time), 0, 1));
			}
		}
		return keys.isEmpty() ? new Vector3f() : new Vector3f(keys.getLast().value);
	}

	/** Gerakan ini menggerakkan leher itu. */
	static boolean moves(String motion, String neck) {
		return MOTIONS.getOrDefault(motion, Map.of()).containsKey(neck + "_0");
	}

	/**
	 * Tengah kepala leher ini dalam piksel model: x ke kanannya, y ke atas, z ke depannya. Tulang yang tidak disebut gerakannya
	 * mengikuti idle, seperti di client; goyangannya sendiri diabaikan karena server tidak tahu client sampai di detik ke berapa.
	 */
	static Vec3 skull(String motion, double seconds, String neck) {
		Map<String, Track> tracks = MOTIONS.getOrDefault(motion, Map.of()), idle = MOTIONS.get("idle");
		Vector3f point = new Vector3f(BONES.get(neck + "_head").pivot).add(SKULL);
		for (String name = neck + "_head"; name != null; name = BONES.get(name).parent) {
			Track track = tracks.getOrDefault(name, idle.get(name));
			if (track == null) {
				continue;
			}
			double time = tracks.containsKey(name) ? seconds : 0;
			Vector3f pivot = BONES.get(name).pivot, turn = at(track.turn, time), move = at(track.move, time);
			// Di berkasnya sumbu x terbalik, jadi x dan z memutar ke arah sebaliknya
			point.sub(pivot).rotate(new Quaternionf().rotationZYX(rad(-turn.z), rad(turn.y), rad(-turn.x))).add(pivot).add(-move.x, move.y, move.z);
		}
		return new Vec3(-point.x, point.y, -point.z);
	}

	private static float rad(float degrees) {
		return (float) Math.toRadians(degrees);
	}
}
