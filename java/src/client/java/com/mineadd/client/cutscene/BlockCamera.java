package com.mineadd.client.cutscene;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import com.mineadd.Mineadd;
import com.mineadd.client.cutscene.CutsceneCamera.Pose;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.Vec3;

/**
 * Kamera saat memakai blok: jauh di belakang pemain selama memilih bahan, ke bahu kanan selama prosesnya berjalan, lalu kembali ke tampilan sebelumnya.
 * Hanya gambarnya yang berpindah; pemain dan pilihan F5-nya tidak disentuh. Angkanya di config/mineadd-kamera-blok.json, dibaca ulang tiap blok dibuka.
 */
public final class BlockCamera {
	/** jauh, tinggi, serong (derajat ke kanan supaya badan pemain tidak menutupi bloknya); bahu_* = letak dari mata pemain; detik = lama berpindah. */
	private record Settings(boolean nyala, double jauh, double tinggi, double serong, double bahu_mundur, double bahu_kanan, double bahu_naik, double detik) {
		static final Settings DEFAULT = new Settings(true, 7, 1.8, 28, 0.2, 0.5, 0.6, 0.7);
	}

	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path SAVED = FabricLoader.getInstance().getConfigDir().resolve("mineadd-kamera-blok.json");
	/** Sedekat ini ke mata pemain, badannya tidak digambar supaya kepalanya tidak menutupi layar. */
	private static final double HEAD = 0.6;
	/** Sedekat ini dari tengah blok, tangan pemain sampai ke mejanya. */
	private static final double AT_WORK = 1.05;
	private static Settings settings;

	private enum Mode { OFF, FAR, NEAR, BACK }

	private static Mode mode = Mode.OFF;
	private static AbstractContainerMenu menu;
	private static BlockPos block;
	/** Bagian kiri layar yang tertutup panel, 0 sampai 1. */
	private static float covered, coveredNow;
	private static Pose from, last;
	private static long since;
	private static boolean outside;

	private BlockCamera() {}

	/** Dipanggil layar bloknya tiap tick. near = prosesnya sedang berjalan. */
	public static void show(AbstractContainerMenu open, BlockPos at, float panel, boolean near) {
		if (menu != open) {
			settings = load();
			menu = open;
			coveredNow = panel;
		}
		block = at;
		covered = panel;
		if (settings.nyala()) {
			go(near ? Mode.NEAR : Mode.FAR);
		}
	}

	private static void go(Mode to) {
		if (mode != to) {
			from = mode == Mode.OFF ? null : last;
			mode = to;
			since = Util.getMillis();
		}
	}

	/** Bloknya ditutup dengan cara apa pun: kembali ke tampilan semula. */
	public static void tick(Minecraft mc) {
		coveredNow = Mth.lerp(0.3f, coveredNow, covered);
		if (menu != null && (mc.player == null || mc.player.containerMenu != menu)) {
			menu = null;
			if (mode != Mode.OFF) {
				go(Mode.BACK);
			}
		}
	}

	public static void clear() {
		menu = null;
		mode = Mode.OFF;
	}

	public static boolean isActive() {
		return mode != Mode.OFF;
	}

	/** Kamera di luar kepala pemain, jadi badannya digambar. */
	public static boolean isOutside() {
		return outside;
	}

	public static boolean isOn() {
		return (settings == null ? settings = load() : settings).nyala();
	}

	public static void turn(boolean on) {
		isOn();
		settings = new Settings(on, settings.jauh, settings.tinggi, settings.serong, settings.bahu_mundur, settings.bahu_kanan, settings.bahu_naik, settings.detik);
		save(settings);
	}

	/** base = kamera yang dipakai kalau tidak ada blok yang dibuka. */
	public static Pose pose(BlockGetter level, Entity player, Pose base, float partial) {
		if (mode == Mode.OFF || CutsceneCamera.isActive() || player != Minecraft.getInstance().player) {
			mode = CutsceneCamera.isActive() ? Mode.OFF : mode;
			return null;
		}
		float t = settings.detik() <= 0 ? 1 : (float) Math.clamp((Util.getMillis() - since) / (settings.detik() * 1000), 0, 1);
		if (mode == Mode.BACK && t >= 1) {
			mode = Mode.OFF;
			return null;
		}
		if (from == null) {
			from = base;
		}
		Vec3 eye = player.getEyePosition(partial);
		Pose to = mode == Mode.BACK ? base : target(eye);
		t = t * t * (3 - 2 * t);
		Vec3 pos = from.pos().lerp(to.pos(), t);
		if (mode != Mode.BACK || t < 0.9f) {
			pos = ShoulderCamera.slide(level, player, eye, pos);
		}
		last = new Pose(pos, Mth.rotLerp(t, from.yaw(), to.yaw()), Mth.lerp(t, from.pitch(), to.pitch()));
		outside = pos.distanceTo(eye) > HEAD;
		return last;
	}

	/** Pemain digambar melangkah sejauh ini ke bloknya selama memasak; letak sebenarnya tidak berubah. */
	public static float step(Vec3 toBlock) {
		return (float) Math.max(0, toBlock.horizontalDistance() - AT_WORK);
	}

	private static Pose target(Vec3 eye) {
		Vec3 work = Vec3.atCenterOf(block).add(0, 0.5, 0), ahead = work.subtract(eye).multiply(1, 0, 1).normalize();
		Vec3 right = new Vec3(-ahead.z, 0, ahead.x);
		if (mode == Mode.NEAR) {
			Vec3 pos = eye.add(ahead.scale(step(work.subtract(eye)))).subtract(ahead.scale(settings.bahu_mundur())).add(right.scale(settings.bahu_kanan())).add(0, settings.bahu_naik(), 0);
			return look(pos, work, 0);
		}
		double angle = Math.toRadians(settings.serong());
		Vec3 back = ahead.scale(-Math.cos(angle)).add(right.scale(Math.sin(angle)));
		return look(eye.add(back.scale(settings.jauh())).add(0, settings.tinggi(), 0), eye.lerp(work, 0.5).add(0, -0.4, 0), coveredNow);
	}

	/** Menoleh sedikit ke kiri, supaya yang dilihat jatuh di tengah bagian layar yang tidak tertutup panel. */
	private static Pose look(Vec3 pos, Vec3 at, float panel) {
		Vec3 d = at.subtract(pos);
		Minecraft mc = Minecraft.getInstance();
		double wide = Math.tan(Math.toRadians(mc.options.fov().get()) / 2) * mc.getWindow().getWidth() / mc.getWindow().getHeight();
		return new Pose(pos, (float) Math.toDegrees(Math.atan2(-d.x, d.z) - Math.atan(panel * wide)), (float) -Math.toDegrees(Math.atan2(d.y, d.horizontalDistance())));
	}

	private static Settings load() {
		if (!Files.exists(SAVED)) {
			save(Settings.DEFAULT); // supaya ada yang bisa disetel
			return Settings.DEFAULT;
		}
		try {
			Settings read = GSON.fromJson(Files.readString(SAVED), Settings.class);
			return read == null ? Settings.DEFAULT : read;
		} catch (IOException | JsonParseException e) {
			Mineadd.LOG.warn("mineadd-kamera-blok.json tidak bisa dibaca, memakai angka bawaan", e);
			return Settings.DEFAULT;
		}
	}

	private static void save(Settings now) {
		try {
			Files.writeString(SAVED, GSON.toJson(now));
		} catch (IOException e) {
			Mineadd.LOG.warn("mineadd-kamera-blok.json tidak bisa disimpan", e);
		}
	}
}
