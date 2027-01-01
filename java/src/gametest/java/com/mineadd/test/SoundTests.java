package com.mineadd.test;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mineadd.Mineadd;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.sounds.SoundEvent;

/** Suara yang berkasnya hilang tidak membuat game gagal, hanya diam. Jadi harus diperiksa di sini. */
public class SoundTests implements FabricGameTest {
	private static JsonObject json(String path) throws IOException {
		try (InputStreamReader in = new InputStreamReader(Mineadd.class.getResourceAsStream(path), StandardCharsets.UTF_8)) {
			return JsonParser.parseReader(in).getAsJsonObject();
		}
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void everySoundHasFilesSubtitleAndReach(GameTestHelper helper) throws IOException {
		JsonObject table = json("/assets/mineadd/sounds.json"), id = json("/assets/mineadd/lang/id_id.json"), en = json("/assets/mineadd/lang/en_us.json");
		int count = 0;
		for (SoundEvent event : BuiltInRegistries.SOUND_EVENT) {
			if (!event.getLocation().getNamespace().equals(Mineadd.ID)) {
				continue;
			}
			String name = event.getLocation().getPath();
			count++;
			helper.assertTrue(table.has(name), name + " tidak ada di sounds.json");
			JsonObject def = table.getAsJsonObject(name);
			String subtitle = def.get("subtitle").getAsString();
			helper.assertTrue(id.has(subtitle) && en.has(subtitle), subtitle + " belum diterjemahkan");
			for (JsonElement e : def.getAsJsonArray("sounds")) {
				JsonObject sound = e.getAsJsonObject();
				String file = sound.get("name").getAsString().replace("mineadd:", "");
				helper.assertTrue(Mineadd.class.getResource("/assets/mineadd/sounds/" + file + ".ogg") != null, "berkas suara hilang: " + file);
				// Server berhenti mengirim suara di jarak ini, client mengecilkannya sampai nol di jarak yang sama
				helper.assertTrue(sound.get("attenuation_distance").getAsFloat() == event.getRange(1), name + ": jarak di suara.py dan ModSounds berbeda");
			}
		}
		helper.assertTrue(count >= 48, "hanya " + count + " suara terdaftar");
		helper.succeed();
	}
}
