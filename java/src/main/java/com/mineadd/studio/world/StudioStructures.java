package com.mineadd.studio.world;

import static com.mineadd.studio.StudioJson.number;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mineadd.studio.StudioJson;
import com.mineadd.studio.StudioPack;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.SharedConstants;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.DoubleTag;
import net.minecraft.nbt.IntTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Bangunan yang muncul di dunia. Studio mengirim daftar blok, di sini diubah ke format structure block Minecraft,
 * lalu semua file world generation dibuat dari angka yang sudah dibatasi.
 */
public final class StudioStructures {
	private static final int MAX_SIZE = 48;

	private StudioStructures() {}

	public static void register(ResourceLocation id, JsonObject o, StudioPack pack, Consumer<String> problem) {
		String ns = id.getNamespace();
		List<ResourceLocation> variants = new ArrayList<>();
		for (String name : StudioJson.strings(o, "variants")) {
			ResourceLocation template = ResourceLocation.fromNamespaceAndPath(ns, name);
			String nbt = "data/" + ns + "/structure/" + name + ".nbt";
			if (!pack.has(nbt)) {
				try {
					byte[] bytes = template(pack.json("data/" + ns + "/mineadd/structure/" + name + ".json"), problem);
					pack.putBytes(nbt, bytes);
				} catch (IOException e) {
					throw new IllegalArgumentException(e.getMessage(), e);
				}
			}
			variants.add(template);
		}
		if (variants.isEmpty()) {
			throw new IllegalArgumentException("tidak punya bangunan");
		}

		String place = GsonHelper.getAsString(o, "place", "surface");
		String fallback = switch (place) {
			case "surface", "underground" -> "overworld";
			case "nether" -> "nether";
			case "end" -> "end";
			default -> throw new IllegalArgumentException("letak \"" + place + "\" tidak dikenal");
		};
		String tag = "worldgen/biome/has_structure/" + id.getPath();
		int found = 0;
		for (String biome : StudioJson.strings(o, "biomes")) {
			try {
				pack.tag(ns, tag, WorldNames.biome(biome));
				found++;
			} catch (IllegalArgumentException e) {
				problem.accept(id.getPath() + ": " + e.getMessage());
			}
		}
		if (found == 0) {
			pack.tag(ns, tag, WorldNames.biome(fallback));
		}

		boolean surface = place.equals("surface") || place.equals("end");
		int low = place.equals("nether") ? 32 : -56;
		int high = place.equals("nether") ? 90 : 200;
		int minY = (int) number(o, "minY", place.equals("nether") ? 34 : -40, low, high);
		String height = surface ? "{\"absolute\":" + -(int) number(o, "sink", 0, 0, 40) + "}"
				: "{\"type\":\"minecraft:uniform\",\"min_inclusive\":{\"absolute\":" + minY + "},\"max_inclusive\":{\"absolute\":"
						+ (int) number(o, "maxY", place.equals("nether") ? 70 : 20, minY, high) + "}}";
		String world = "data/" + ns + "/worldgen/";
		pack.put(world + "structure/" + id.getPath() + ".json", """
				{"type":"minecraft:jigsaw","biomes":"#%s","step":"%s","terrain_adaptation":"%s","spawn_overrides":{},\
				"start_pool":"%s","size":1,"start_height":%s,%s"max_distance_from_center":80,"use_expansion_hack":false,\
				"liquid_settings":"ignore_waterlogging"}""".formatted(id.withPrefix("has_structure/"),
				surface ? "surface_structures" : "underground_structures",
				surface ? "beard_thin" : place.equals("nether") ? "none" : "encapsulate", id, height,
				surface ? "\"project_start_to_heightmap\":\"WORLD_SURFACE_WG\"," : ""));

		StringBuilder elements = new StringBuilder();
		for (ResourceLocation variant : variants) {
			elements.append(elements.isEmpty() ? "" : ",").append("""
					{"weight":1,"element":{"element_type":"minecraft:single_pool_element","location":"%s",\
					"projection":"rigid","processors":{"processors":[]}}}""".formatted(variant));
		}
		pack.put(world + "template_pool/" + id.getPath() + ".json",
				"{\"fallback\":\"minecraft:empty\",\"elements\":[" + elements + "]}");

		int spacing = (int) number(o, "spacing", 32, 2, 512);
		int separation = Math.min(spacing - 1, (int) number(o, "separation", spacing / 3.0, 0, 511));
		pack.put(world + "structure_set/" + id.getPath() + ".json", """
				{"structures":[{"structure":"%s","weight":1}],"placement":{"type":"minecraft:random_spread",\
				"spacing":%d,"separation":%d,"salt":%d%s}}""".formatted(id, spacing, separation, id.toString().hashCode() & Integer.MAX_VALUE,
				// Jangan menimpa rumah warga.
				surface ? ",\"exclusion_zone\":{\"other_set\":\"minecraft:villages\",\"chunk_count\":5}" : ""));
	}

	/**
	 * {"size":[x,y,z], "palette":["minecraft:stone[...]"], "runs":[jumlah, indeks, ...]} dengan urutan x lalu z lalu y.
	 * Indeks -1 = biarkan isi dunia apa adanya.
	 */
	private static byte[] template(JsonObject o, Consumer<String> problem) throws IOException {
		JsonArray size = GsonHelper.getAsJsonArray(o, "size");
		int sx = size.get(0).getAsInt();
		int sy = size.get(1).getAsInt();
		int sz = size.get(2).getAsInt();
		if (Math.min(sx, Math.min(sy, sz)) < 1 || Math.max(sx, Math.max(sy, sz)) > MAX_SIZE) {
			throw new IOException("ukuran bangunan harus 1 sampai " + MAX_SIZE + " blok");
		}
		ListTag palette = new ListTag();
		for (JsonElement e : GsonHelper.getAsJsonArray(o, "palette")) {
			palette.add(NbtUtils.writeBlockState(state(e.getAsString(), problem)));
		}

		Map<Integer, CompoundTag> extra = new HashMap<>();
		ListTag entities = new ListTag();
		for (JsonElement e : GsonHelper.getAsJsonArray(o, "extra", new JsonArray())) {
			JsonObject x = e.getAsJsonObject();
			JsonArray pos = GsonHelper.getAsJsonArray(x, "pos");
			int px = pos.get(0).getAsInt();
			int py = pos.get(1).getAsInt();
			int pz = pos.get(2).getAsInt();
			CompoundTag nbt = new CompoundTag();
			if (x.has("loot")) {
				nbt.putString("id", GsonHelper.getAsString(x, "container", "minecraft:chest"));
				nbt.putString("LootTable", ResourceLocation.parse(GsonHelper.getAsString(x, "loot")).toString());
			} else {
				String mob = ResourceLocation.parse(GsonHelper.getAsString(x, "mob")).toString();
				if (!BuiltInRegistries.ENTITY_TYPE.containsKey(ResourceLocation.parse(mob))) {
					problem.accept("mob \"" + mob + "\" di dalam bangunan tidak ada");
					continue;
				}
				CompoundTag entity = new CompoundTag();
				entity.putString("id", mob);
				if (!GsonHelper.getAsBoolean(x, "spawner", false)) {
					// Mob penghuni: muncul sekali bersama bangunannya dan tidak hilang saat ditinggal.
					entity.putBoolean("PersistenceRequired", true);
					CompoundTag placed = new CompoundTag();
					ListTag at = new ListTag();
					at.add(DoubleTag.valueOf(px + 0.5));
					at.add(DoubleTag.valueOf(py));
					at.add(DoubleTag.valueOf(pz + 0.5));
					placed.put("pos", at);
					placed.put("blockPos", ints(px, py, pz));
					placed.put("nbt", entity);
					entities.add(placed);
					continue;
				}
				nbt.putString("id", "minecraft:mob_spawner");
				CompoundTag data = new CompoundTag();
				data.put("entity", entity);
				nbt.put("SpawnData", data);
			}
			extra.put(px + sx * (pz + sz * py), nbt);
		}

		ListTag blocks = new ListTag();
		JsonArray runs = GsonHelper.getAsJsonArray(o, "runs");
		int at = 0;
		for (int i = 0; i + 1 < runs.size(); i += 2) {
			int index = runs.get(i + 1).getAsInt();
			if (index >= palette.size()) {
				throw new IOException("daftar blok bangunan rusak");
			}
			for (int end = at + runs.get(i).getAsInt(); at < end; at++) {
				if (at >= sx * sy * sz) {
					throw new IOException("daftar blok bangunan lebih panjang dari ukurannya");
				}
				if (index < 0) {
					continue;
				}
				CompoundTag block = new CompoundTag();
				block.put("pos", ints(at % sx, at / (sx * sz), at / sx % sz));
				block.putInt("state", index);
				if (extra.containsKey(at)) {
					block.put("nbt", extra.get(at));
				}
				blocks.add(block);
			}
		}

		CompoundTag root = new CompoundTag();
		root.putInt("DataVersion", SharedConstants.getCurrentVersion().getDataVersion().getVersion());
		root.put("size", ints(sx, sy, sz));
		root.put("palette", palette);
		root.put("blocks", blocks);
		root.put("entities", entities);
		ByteArrayOutputStream out = new ByteArrayOutputStream();
		NbtIo.writeCompressed(root, out);
		return out.toByteArray();
	}

	private static BlockState state(String text, Consumer<String> problem) {
		try {
			return BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK.asLookup(), text, false).blockState();
		} catch (CommandSyntaxException e) {
			problem.accept("blok \"" + text + "\" di dalam bangunan tidak ada, diganti udara");
			return Blocks.AIR.defaultBlockState();
		}
	}

	private static Tag ints(int... values) {
		ListTag list = new ListTag();
		for (int value : values) {
			list.add(IntTag.valueOf(value));
		}
		return list;
	}
}
