package com.mineadd.test;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mineadd.Mineadd;
import com.mineadd.cooking.CookingPotBlockEntity;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.JsonOps;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.impl.attachment.AttachmentRegistryImpl;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;

/**
 * Kemajuan pemain ikut utuh sesudah update: level, rank jurus, racikan, buku catatan, dan item yang menyimpan data sendiri.
 * Pasangan WorldUpgrade di models/alat/naik.sh. Berkas ini dikompilasi oleh versi lama juga (1.21.1), jadi hanya memakai nama yang ada di keduanya.
 */
public class UpgradeProgress implements ModInitializer {
	private static final Path FILE = Path.of("naik-kemajuan.json");
	private static final String[] KINDS = {"level", "jurus", "racikan", "lab_book"};
	private static final String START = """
			{"level":{"level":37,"xp":120,"deepest":42,"bosses":["mineadd:gravewarden"],"places":{}},
			"jurus":{"tebas/api":250,"id_yang_sudah_tidak_ada":7},
			"racikan":{"0":{"shape":"nova","element":"fire"},"3":{"shape":"meteor","element":"frost"}},
			"lab_book":{"known":["mineadd:contoh"],"made":["mineadd:contoh"],"log":[{"number":1,"outcome":"fizzle","parts":["minecraft:iron_ingot"],"value":55}]},
			"item":[{"id":"mineadd:cooking_station","count":1,"components":{"mineadd:station_level":7}},
			{"id":"mineadd:wand_beginner","count":1,"components":{"minecraft:custom_name":"\\"Tongkat Zero\\""}},
			{"id":"minecraft:diamond_sword","count":1,"components":{"minecraft:damage":100}}]}""";
	/** Nama gamerule lama dan barunya. */
	private static final String[][] RULES = {{"keepInventory", "minecraft:keep_inventory"}, {"mineaddNetherEnd", "mineadd:nether_end"}, {"randomTickSpeed", "minecraft:random_tick_speed"}};
	private static final BlockPos YARD = new BlockPos(3, 101, -9);
	private static final String NAMED = "{id:\"minecraft:carrot\",count:3,components:{\"minecraft:custom_name\":'\"Wortel Zero\"'}}";
	private static final String[] OLD_WORLD = {
			"gamerule keepInventory true", "gamerule mineaddNetherEnd true", "gamerule randomTickSpeed 5",
			"summon mineadd:garran -4.5 101 -8.5 {NoAI:1b,PersistenceRequired:1b,CustomName:'\"Uji\"',Health:70f,attributes:[{id:\"minecraft:generic.max_health\",base:77.0d}],"
					+ "HandItems:[{id:\"minecraft:iron_sword\",count:1},{}],ArmorItems:[{},{},{id:\"minecraft:iron_chestplate\",count:1},{}]}",
			"setblock 3 101 -9 mineadd:cooking_pot{dish:" + NAMED + "}",
			"setblock 6 101 -9 mineadd:cooking_station{Items:[" + NAMED.replace("{id", "{Slot:0b,id") + "]}"};
	private int age, built;
	private JsonObject yard;

	@Override
	public void onInitialize() {
		String mode = System.getenv("NAIK");
		if (mode != null && System.getenv("NAIK_DI") == null) {
			ServerTickEvents.END_SERVER_TICK.register(server -> tick(server, mode.equals("buat")));
		}
	}

	private void tick(MinecraftServer server, boolean create) {
		if (server.getPlayerList().getPlayers().isEmpty() || ++age % 20 != 0 && !create) {
			return;
		}
		ServerPlayer p = server.getPlayerList().getPlayers().get(0);
		var ops = server.registryAccess().createSerializationContext(JsonOps.INSTANCE);
		try {
			if (create) {
				if (age == 20) {
					JsonObject start = JsonParser.parseString(START).getAsJsonObject();
					for (String kind : KINDS) {
						put(p, kind, start.get(kind), ops);
					}
					for (JsonElement item : start.getAsJsonArray("item")) {
						p.getInventory().add(ItemStack.CODEC.parse(ops, item).getOrThrow());
					}
				}
				// Sesudah WorldUpgrade menaruh lantainya dan sebelum pemain dipindah ke dungeon
				boolean ready = server.overworld().getBlockState(new BlockPos(0, 100, 0)).is(Blocks.STONE) && server.overworld().isLoaded(YARD);
				if (ready && built == 0) {
					built = age;
					for (String command : OLD_WORLD) {
						if (run(server, command) == null) {
							throw new IllegalStateException("perintah gagal: " + command);
						}
					}
				}
				JsonObject now = read(p, ops);
				if (built > 0 && age <= built + 20 && (yard == null || yard.get("mob").isJsonNull())) {
					yard = yard(server, ops);
				}
				if (yard != null) {
					now.add("halaman", yard);
				}
				now.add("aturan", rules(server));
				if (age % 20 == 0) {
					Files.writeString(FILE, now.toString());
				}
			} else if (yard == null) {
				server.overworld().setChunkForced(YARD.getX() >> 4, YARD.getZ() >> 4, true);
				JsonObject seen = yard(server, ops);
				if (seen.get("mob").isJsonNull() && age < 1200) {
					return;
				}
				yard = seen;
				JsonObject old = JsonParser.parseString(Files.readString(FILE)).getAsJsonObject(), now = JsonParser.parseString(read(p, ops).toString()).getAsJsonObject();
				now.add("halaman", yard);
				now.add("aturan", rules(server));
				for (String kind : old.keySet()) {
					Mineadd.LOG.info("[naik] kemajuan {} {}: {}", kind, old.get(kind).equals(now.get(kind)) ? "sama" : "BERBEDA, dulu " + old.get(kind) + " sekarang", now.get(kind));
				}
			}
		} catch (Exception e) {
			Mineadd.LOG.error("[naik] GAGAL: kemajuan", e);
			Runtime.getRuntime().halt(1);
		}
	}

	private static Integer run(MinecraftServer server, String command) {
		Integer[] result = {null};
		server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withCallback((success, value) -> result[0] = success ? value : null), command);
		return result[0];
	}

	private static JsonObject rules(MinecraftServer server) {
		JsonObject out = new JsonObject();
		for (String[] names : RULES) {
			for (String name : names) {
				// Salah satu nama selalu gagal, karena milik versi Minecraft yang lain
				Integer value = run(server, "gamerule " + name);
				if (value != null) {
					out.addProperty(names[0], value);
				}
			}
		}
		return out;
	}

	/** Seorang pendamping dengan nyawa dan perlengkapan khusus, serta masakan di dalam wadah mod. */
	private static JsonObject yard(MinecraftServer server, DynamicOps<JsonElement> ops) {
		JsonObject out = new JsonObject();
		var level = server.overworld();
		var mobs = level.getEntitiesOfClass(Mob.class, new AABB(YARD).inflate(10), m -> m.isNoAi());
		if (mobs.isEmpty()) {
			out.add("mob", com.google.gson.JsonNull.INSTANCE);
		} else {
			Mob mob = mobs.get(0);
			out.addProperty("mob", mob.getName().getString() + " " + mob.getHealth() + "/" + mob.getMaxHealth() + " " + mob.getMainHandItem() + " " + mob.getItemBySlot(EquipmentSlot.CHEST));
		}
		for (int x : new int[] {3, 6}) {
			var block = level.getBlockEntity(new BlockPos(x, 101, -9));
			String inside = "tidak ada";
			if (block instanceof Container container) {
				inside = container.getItem(0) + " " + container.getItem(0).getHoverName().getString();
			} else if (block instanceof CookingPotBlockEntity pot) {
				inside = pot.dish() + " " + pot.dish().getHoverName().getString();
			}
			out.addProperty("wadah " + x, inside);
		}
		return out;
	}

	private static JsonObject read(ServerPlayer p, DynamicOps<JsonElement> ops) {
		JsonObject out = new JsonObject();
		for (String kind : KINDS) {
			out.add(kind, get(p, kind, ops));
		}
		var items = new com.google.gson.JsonArray();
		for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
			ItemStack stack = p.getInventory().getItem(i);
			if (!stack.isEmpty()) {
				items.add(ItemStack.CODEC.encodeStart(ops, stack).getOrThrow());
			}
		}
		out.add("item", items);
		return out;
	}

	@SuppressWarnings("unchecked")
	private static void put(ServerPlayer p, String kind, JsonElement json, DynamicOps<JsonElement> ops) {
		AttachmentType<Object> type = (AttachmentType<Object>) AttachmentRegistryImpl.get(Mineadd.id(kind));
		p.setAttached(type, ((Codec<Object>) type.persistenceCodec()).parse(ops, json).getOrThrow());
	}

	@SuppressWarnings("unchecked")
	private static JsonElement get(ServerPlayer p, String kind, DynamicOps<JsonElement> ops) {
		AttachmentType<Object> type = (AttachmentType<Object>) AttachmentRegistryImpl.get(Mineadd.id(kind));
		Object value = p.getAttached(type);
		return value == null ? com.google.gson.JsonNull.INSTANCE : ((Codec<Object>) type.persistenceCodec()).encodeStart(ops, value).getOrThrow();
	}
}
