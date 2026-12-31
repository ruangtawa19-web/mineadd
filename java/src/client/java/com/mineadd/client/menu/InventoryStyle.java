package com.mineadd.client.menu;

import net.minecraft.client.Minecraft;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mineadd.Mineadd;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.network.chat.Component;

/** Tampilan inventori yang dipilih pemain sebelum masuk dunia. Disimpan di config/mineadd-inventori.json. */
public enum InventoryStyle {
	LEMBAH, RAK, GELAR,
	/** Inventori bawaan Minecraft, lengkap dengan buku resepnya. */
	KLASIK;

	private static final Path SAVED = FabricLoader.getInstance().getConfigDir().resolve("mineadd-inventori.json");
	private static InventoryStyle current = LEMBAH;
	private static boolean chosen, helmet;

	static {
		if (Files.exists(SAVED)) {
			try {
				JsonObject json = JsonParser.parseString(Files.readString(SAVED)).getAsJsonObject();
				current = valueOf(json.get("gaya").getAsString().toUpperCase(Locale.ROOT));
				helmet = json.has("helm") && json.get("helm").getAsBoolean();
				chosen = true;
			} catch (Exception e) { // berkas yang diedit tangan bisa berisi apa saja
				Mineadd.LOG.warn("Pilihan inventori tidak bisa dibaca, pemain ditanya lagi", e);
			}
		}
	}

	public static InventoryStyle current() {
		return current;
	}

	/** Pemain sudah pernah memilih, jadi tidak perlu ditanya lagi sebelum masuk dunia. */
	public static boolean isChosen() {
		return chosen;
	}

	public static boolean showsHelmet() {
		return helmet;
	}

	public static void choose(InventoryStyle style) {
		current = style;
		chosen = true;
		save();
	}

	public static void helmet(boolean show) {
		helmet = show;
		if (chosen) {
			save();
		}
	}

	private static void save() {
		JsonObject json = new JsonObject();
		json.addProperty("gaya", current.id());
		json.addProperty("helm", helmet);
		try {
			Files.writeString(SAVED, json.toString());
		} catch (IOException e) {
			Mineadd.LOG.warn("Pilihan inventori tidak bisa disimpan", e);
		}
	}

	public String id() {
		return name().toLowerCase(Locale.ROOT);
	}

	public Component title() {
		return Component.translatable("mineadd.inventory." + id());
	}

	public Component about() {
		return Component.translatable("mineadd.inventory." + id() + ".about");
	}
}
