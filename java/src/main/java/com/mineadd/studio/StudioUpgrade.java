package com.mineadd.studio;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import com.mineadd.Mineadd;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Set;
import java.util.function.UnaryOperator;
import net.minecraft.server.packs.resources.IoSupplier;

/**
 * Paket Studio menulis resep, tabel drop, dan model dalam format Minecraft 1.21.1. Paket yang sudah tersimpan di komputer pemain
 * tidak bisa diganti, jadi format itu tetap dipakai dan diterjemahkan di sini saat dibaca. Yang sudah berformat baru tidak berubah.
 */
public final class StudioUpgrade {
	/** Item yang diganti namanya sejak 1.21.1. */
	private static final Map<String, String> RENAMED = Map.of("minecraft:chain", "minecraft:iron_chain");
	private static final Set<String> ENTITY = Set.of("flags", "location", "type", "equipment", "effects", "vehicle", "team", "nbt", "distance", "movement");
	private static final int MAX = 4 * 1024 * 1024;

	private StudioUpgrade() {}

	static IoSupplier<InputStream> wrap(String path, IoSupplier<InputStream> file) {
		if (!path.startsWith("data/") || !path.endsWith(".json")) {
			return file;
		}
		String kind = path.split("/", 4)[2];
		return switch (kind) {
			case "recipe" -> convert(path, file, StudioUpgrade::recipe);
			case "loot_table" -> convert(path, file, StudioUpgrade::loot);
			default -> file;
		};
	}

	/** Tiap model item butuh berkas items/ yang menunjuknya. */
	static void items(StudioPack pack, String namespace) {
		String models = "assets/" + namespace + "/models/item/";
		for (String name : pack.names()) {
			if (name.startsWith(models) && name.endsWith(".json")) {
				String item = name.substring(models.length(), name.length() - 5);
				pack.putIfAbsent("assets/" + namespace + "/items/" + item + ".json",
						"{\"model\":{\"type\":\"minecraft:model\",\"model\":\"" + namespace + ":item/" + item + "\"}}");
			}
		}
	}

	private static IoSupplier<InputStream> convert(String path, IoSupplier<InputStream> file, UnaryOperator<JsonElement> change) {
		return () -> {
			byte[] bytes;
			try (InputStream in = file.get()) {
				bytes = in.readNBytes(MAX + 1);
			}
			if (bytes.length > MAX) {
				throw new IOException("file " + path + " terlalu besar");
			}
			try {
				bytes = change.apply(JsonParser.parseString(new String(bytes, StandardCharsets.UTF_8))).toString().getBytes(StandardCharsets.UTF_8);
			} catch (RuntimeException e) {
				// Biar Minecraft yang melaporkan berkas rusaknya
				Mineadd.LOG.warn("Paket Studio: {} tidak bisa diterjemahkan: {}", path, e.getMessage());
			}
			return new ByteArrayInputStream(bytes);
		};
	}

	public static String loot(String json) {
		return loot(JsonParser.parseString(json)).toString();
	}

	private static JsonElement recipe(JsonElement e) {
		JsonObject o = e.getAsJsonObject();
		if (o.has("ingredient")) {
			o.add("ingredient", ingredient(o.get("ingredient")));
		}
		if (o.get("key") instanceof JsonObject key) {
			key.asMap().replaceAll((k, v) -> ingredient(v));
		}
		if (o.get("ingredients") instanceof JsonArray list) {
			list.asList().replaceAll(StudioUpgrade::ingredient);
		}
		return o;
	}

	private static JsonElement ingredient(JsonElement e) {
		if (e instanceof JsonObject o && o.size() == 1 && o.has("item")) {
			return renamed(o.get("item"));
		}
		if (e instanceof JsonObject o && o.size() == 1 && o.has("tag")) {
			return new JsonPrimitive("#" + o.get("tag").getAsString());
		}
		if (e instanceof JsonArray list) {
			list.asList().replaceAll(StudioUpgrade::ingredient);
			return list.size() == 1 ? list.get(0) : list;
		}
		return e.isJsonPrimitive() ? renamed(e) : e;
	}

	private static JsonElement renamed(JsonElement name) {
		String id = name.getAsString();
		return new JsonPrimitive(RENAMED.getOrDefault(id, id));
	}

	private static JsonElement loot(JsonElement e) {
		if (e instanceof JsonArray list) {
			list.asList().replaceAll(StudioUpgrade::loot);
			return list;
		}
		if (!(e instanceof JsonObject o)) {
			return e;
		}
		JsonObject out = new JsonObject();
		for (var entry : o.entrySet()) {
			String key = entry.getKey();
			JsonElement value = entry.getValue();
			if ((key.equals("condition") || key.equals("function")) && value.isJsonPrimitive() && !o.has("type") && !o.has("name")) {
				String type = value.getAsString();
				out.addProperty("type", type.contains(":") ? type : "minecraft:" + type);
			} else if (key.equals("conditions") && value instanceof JsonArray terms) {
				if (terms.size() == 1) {
					out.add("condition", loot(terms.get(0)));
				} else if (!terms.isEmpty()) {
					JsonObject all = new JsonObject();
					all.addProperty("type", "minecraft:all_of");
					all.add("terms", loot(terms));
					out.add("condition", all);
				}
			} else if (key.equals("functions") && value instanceof JsonArray changes) {
				if (!changes.isEmpty()) {
					out.add("modifier", changes.size() == 1 ? loot(changes.get(0)) : loot(changes));
				}
			} else {
				out.add(key, loot(value));
			}
		}
		if (out.get("type") instanceof JsonPrimitive type && type.getAsString().equals("minecraft:entity_properties") && out.get("predicate") instanceof JsonObject old) {
			JsonObject predicate = new JsonObject();
			old.entrySet().forEach(p -> predicate.add(!ENTITY.contains(p.getKey()) ? p.getKey() : p.getKey().equals("type") ? "minecraft:entity_type" : "minecraft:" + p.getKey(), p.getValue()));
			out.add("predicate", predicate);
		}
		return out;
	}
}
