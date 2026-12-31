package com.mineadd.client.cutscene;

import com.mineadd.Mineadd;
import com.mineadd.client.ui.Skin;
import com.mineadd.client.ui.WandHud;
import com.mineadd.entity.GravewardenEntity;
import com.mineadd.net.HitPayload;
import com.mineadd.net.ShakePayload;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import com.mojang.blaze3d.platform.InputConstants;

/**
 * Kamera belakang bahu di dalam dungeon. Pemain memilih belakang bahu atau mata pemain
 * dengan {@link #SWITCH} (F5 juga bisa), dan pilihan terakhir disimpan untuk kunjungan berikutnya.
 * Bidikan di tengah layar selalu menunjuk titik yang sama dengan arah pandang pemain.
 */
public final class ShoulderCamera {
	private static final double BACK = 3.2, BACK_BOSS = 4.6, RIGHT = 1.25, UP = 0.25, BOSS_RANGE = 14, WALL_GAP = 0.25;
	private static final double AIM_MIN = 5, AIM_MAX = 24;
	/** Per jenis HitPayload: jarak sentakan (minus = maju), geser ke samping, dan lamanya. */
	private static final double[] KICK = {-0.45, 0.5, 0.5, 0.95, 1.8, 1.2}, SWAY = {0, 0.16, -0.16, 0, 0, 0};
	private static final int[] KICK_TICKS = {6, 6, 6, 9, 14, 11};

	/** Ganti antara belakang bahu dan mata pemain. Tombolnya bisa diubah di menu Kontrol. */
	public static final KeyMapping SWITCH = new KeyMapping("key.mineadd.camera", InputConstants.KEY_V, com.mineadd.client.ui.VitalsHud.CATEGORY);
	private static final Path SAVED = FabricLoader.getInstance().getConfigDir().resolve("mineadd-camera.txt");

	private static double back = BACK, backOld = BACK, aim = AIM_MAX, aimOld = AIM_MAX;
	private static int punch, kind;
	/** Seberapa penuh Tombak Sihir diisi, 0 sampai 1. Kamera mendekat dan pandangan menyempit mengikutinya. */
	private static float charge, chargeOld;
	/** Sudut pandang sebelum masuk dungeon, null kalau sedang di luar. */
	private static CameraType before;
	private static CameraType saved = CameraType.THIRD_PERSON_BACK;

	private ShoulderCamera() {}

	public static void tick(Minecraft mc) {
		chargeOld = charge;
		charge = Mth.lerp(0.4f, charge, WandHud.charging(mc.player));
		if (punch > 0) {
			punch--;
		}
		boolean inside = mc.player != null && Skin.inDungeon();
		if (inside && before == null) {
			before = mc.options.getCameraType();
			saved = load();
			mc.options.setCameraType(saved);
			mc.player.sendOverlayMessage(Component.translatable("mineadd.camera.hint", SWITCH.getTranslatedKeyMessage()));
		} else if (!inside && before != null && mc.player != null) {
			mc.options.setCameraType(before);
			before = null;
		}
		if (!inside) {
			return;
		}
		while (SWITCH.consumeClick()) {
			boolean shoulder = mc.options.getCameraType() != CameraType.THIRD_PERSON_BACK;
			mc.options.setCameraType(shoulder ? CameraType.THIRD_PERSON_BACK : CameraType.FIRST_PERSON);
			mc.player.sendOverlayMessage(Component.translatable(shoulder ? "mineadd.camera.shoulder" : "mineadd.camera.eyes"));
		}
		CameraType now = mc.options.getCameraType();
		if (now != saved && now != CameraType.THIRD_PERSON_FRONT) {
			saved = now;
			save();
		}
		boolean boss = !mc.level.getEntitiesOfClass(GravewardenEntity.class, mc.player.getBoundingBox().inflate(BOSS_RANGE), Entity::isAlive).isEmpty();
		backOld = back;
		back = Mth.lerp(0.12, back, boss ? BACK_BOSS : BACK);
		Vec3 eye = mc.player.getEyePosition();
		aimOld = aim;
		aim = Mth.lerp(0.35, aim, Math.clamp(reach(mc.level, mc.player, eye, eye.add(mc.player.getLookAngle().scale(AIM_MAX))), AIM_MIN, AIM_MAX));
	}

	/** Tampilan F5 sedang dipinjam kamera dungeon. */
	static boolean isInside() {
		return before != null;
	}

	/** Keluar dari world: pilihan world ini tidak terbawa ke world berikutnya. */
	public static void clear() {
		before = null;
	}

	private static CameraType load() {
		try {
			return Files.readString(SAVED).strip().equals("eyes") ? CameraType.FIRST_PERSON : CameraType.THIRD_PERSON_BACK;
		} catch (IOException e) {
			return CameraType.THIRD_PERSON_BACK; // belum pernah memilih
		}
	}

	private static void save() {
		try {
			Files.writeString(SAVED, saved.isFirstPerson() ? "eyes" : "shoulder");
		} catch (IOException e) {
			Mineadd.LOG.warn("Pilihan kamera tidak bisa disimpan", e);
		}
	}

	/** Sentakan sebentar: maju saat pukulan kena, mundur saat merapal sihir, paling jauh saat Tombak Sihir dilepas. */
	public static void punch(int hit) {
		if (hit == HitPayload.HIT && kind >= HitPayload.FINISHER && punch > 0) {
			return; // sentakan besar tidak dipotong pukulan pendamping yang menyusul
		}
		kind = hit;
		if (Minecraft.getInstance().options.getCameraType().isFirstPerson()) {
			ScreenShake.add(new ShakePayload(hit >= HitPayload.FINISHER ? 0.25f : 0.12f, KICK_TICKS[hit])); // dari mata pemain, sentakan posisi tidak terasa
		}
		punch = KICK_TICKS[hit];
	}

	private static float kick(float partial) {
		return punch <= 0 ? 0 : Mth.sin(Mth.PI * Math.clamp((punch - partial) / KICK_TICKS[kind], 0, 1));
	}

	/** Pengali lebar pandangan: menyempit saat mengisi, melebar sekejap saat dilepas. */
	public static double zoom(float partial) {
		double effect = Minecraft.getInstance().options.fovEffectScale().get();
		return 1 + effect * ((kind == HitPayload.LANCE ? 0.12 * kick(partial) : 0) - 0.16 * Mth.lerp(partial, chargeOld, charge));
	}

	public static boolean isActive() {
		return Minecraft.getInstance().options.getCameraType() == CameraType.THIRD_PERSON_BACK && Skin.inDungeon() && !CutsceneCamera.isActive();
	}

	/** Posisi dan arah kamera, atau null kalau kamera biasa yang dipakai. */
	public static CutsceneCamera.Pose pose(BlockGetter level, Entity entity, float partial) {
		if (!isActive() || entity != Minecraft.getInstance().player) {
			return null;
		}
		Vec3 eye = entity.getEyePosition(partial), look = entity.getViewVector(partial);
		Vec3 right = Vec3.directionFromRotation(0, entity.getViewYRot(partial) + 90);
		float kick = kick(partial), full = Mth.lerp(partial, chargeOld, charge);
		// Bahu dulu, baru mundur, supaya dinding di samping tidak membuat kamera masuk ke dalam blok
		Vec3 shoulder = slide(level, entity, eye, eye.add(right.scale(RIGHT - 0.3 * full + SWAY[kind] * kick)).add(0, UP, 0));
		Vec3 pos = slide(level, entity, shoulder, shoulder.subtract(look.scale(Mth.lerp(partial, backOld, back) * (1 - 0.4 * full) + KICK[kind] * kick)));
		Vec3 d = eye.add(look.scale(Mth.lerp(partial, aimOld, aim))).subtract(pos);
		return new CutsceneCamera.Pose(pos, (float) Math.toDegrees(Math.atan2(-d.x, d.z)),
				(float) -Math.toDegrees(Math.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z))));
	}

	static Vec3 slide(BlockGetter level, Entity entity, Vec3 from, Vec3 to) {
		Vec3 d = to.subtract(from);
		double free = reach(level, entity, from, to.add(d.normalize().scale(WALL_GAP))) - WALL_GAP;
		return from.add(d.normalize().scale(Math.clamp(free, 0, d.length())));
	}

	private static double reach(BlockGetter level, Entity entity, Vec3 from, Vec3 to) {
		HitResult hit = level.clip(new ClipContext(from, to, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, entity));
		return hit.getLocation().distanceTo(from);
	}
}
