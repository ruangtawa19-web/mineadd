package com.mineadd.client.cutscene;

import com.mineadd.Mineadd;
import com.mineadd.client.ui.Skin;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.world.level.storage.LevelResource;

/**
 * Tampilan F5 per world. World yang baru dibuat mulai dari orang ketiga di belakang; sesudah itu pilihan terakhir pemain yang dipakai.
 * Disimpan di folder world-nya sendiri, jadi ikut saat world disalin atau dihapus. Di server orang lain tidak mengubah apa pun.
 */
public final class WorldCamera {
	private static final String FILE = "mineadd-kamera.txt";
	/** World yang umurnya belum sampai segini saat dimasuki dianggap baru dibuat. */
	private static final int NEW = 200;
	private static IntegratedServer world;
	private static Path file;
	private static CameraType saved;

	private WorldCamera() {}

	/** Sebelum {@link ShoulderCamera#tick}, yang mengingat tampilan ini selama pemain di dungeon. */
	public static void tick(Minecraft mc) {
		if (mc.player == null || mc.getSingleplayerServer() == null) {
			return;
		}
		if (world != mc.getSingleplayerServer()) { // bukan dari kabar keluar world: satu tick sesudahnya pemain lamanya kadang masih ada
			world = mc.getSingleplayerServer();
			ShoulderCamera.clear();
			file = mc.getSingleplayerServer().getWorldPath(LevelResource.ROOT).resolve(FILE);
			CameraType start = load(mc.options.getCameraType(), mc.getSingleplayerServer().overworld().getGameTime() < NEW);
			mc.options.setCameraType(start);
			save(start);
		} else if (!Skin.inDungeon() && !ShoulderCamera.isInside() && mc.options.getCameraType() != saved) {
			save(mc.options.getCameraType());
		}
	}

	private static CameraType load(CameraType now, boolean fresh) {
		if (!Files.exists(file)) {
			return fresh ? CameraType.THIRD_PERSON_BACK : now;
		}
		try {
			return CameraType.valueOf(Files.readString(file).strip());
		} catch (IOException | IllegalArgumentException e) {
			Mineadd.LOG.warn("Pilihan kamera world ini tidak bisa dibaca", e);
			return now;
		}
	}

	private static void save(CameraType type) {
		saved = type;
		try {
			Files.writeString(file, type.name());
		} catch (IOException e) {
			Mineadd.LOG.warn("Pilihan kamera world ini tidak bisa disimpan", e);
		}
	}
}
