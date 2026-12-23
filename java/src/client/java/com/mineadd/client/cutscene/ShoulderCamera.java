package com.mineadd.client.cutscene;

import com.mineadd.client.ui.Skin;
import com.mineadd.entity.GravewardenEntity;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Kamera belakang bahu di dalam dungeon. Menyala sendiri saat masuk, dan F5 tetap berfungsi seperti biasa.
 * Bidikan di tengah layar selalu menunjuk titik yang sama dengan arah pandang pemain.
 */
public final class ShoulderCamera {
	private static final double BACK = 3.2, BACK_BOSS = 4.6, RIGHT = 1.25, UP = 0.25, BOSS_RANGE = 14, WALL_GAP = 0.25;
	private static final double AIM_MIN = 5, AIM_MAX = 24;
	private static final int PUNCH_TICKS = 6;

	private static double back = BACK, backOld = BACK, aim = AIM_MAX, aimOld = AIM_MAX;
	private static int punch;
	private static boolean recoil;
	/** Sudut pandang sebelum masuk dungeon, null kalau sedang di luar. */
	private static CameraType before;

	private ShoulderCamera() {}

	public static void tick(Minecraft mc) {
		boolean inside = mc.player != null && Skin.inDungeon();
		if (inside && before == null) {
			before = mc.options.getCameraType();
			mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
		} else if (!inside && before != null && mc.player != null) {
			mc.options.setCameraType(before);
			before = null;
		}
		if (!inside) {
			return;
		}
		if (punch > 0) {
			punch--;
		}
		boolean boss = !mc.level.getEntitiesOfClass(GravewardenEntity.class, mc.player.getBoundingBox().inflate(BOSS_RANGE), Entity::isAlive).isEmpty();
		backOld = back;
		back = Mth.lerp(0.12, back, boss ? BACK_BOSS : BACK);
		Vec3 eye = mc.player.getEyePosition();
		aimOld = aim;
		aim = Mth.lerp(0.35, aim, Mth.clamp(reach(mc.level, mc.player, eye, eye.add(mc.player.getLookAngle().scale(AIM_MAX))), AIM_MIN, AIM_MAX));
	}

	/** Sentakan sebentar: maju saat pukulan kena, mundur saat merapal sihir. */
	public static void punch(boolean cast) {
		recoil = cast;
		punch = PUNCH_TICKS;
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
		float kick = punch <= 0 ? 0 : Mth.sin(Mth.PI * Mth.clamp((punch - partial) / PUNCH_TICKS, 0, 1));
		// Bahu dulu, baru mundur, supaya dinding di samping tidak membuat kamera masuk ke dalam blok
		Vec3 shoulder = slide(level, entity, eye, eye.add(right.scale(RIGHT)).add(0, UP, 0));
		Vec3 pos = slide(level, entity, shoulder, shoulder.subtract(look.scale(Mth.lerp(partial, backOld, back) + (recoil ? 0.6 : -0.45) * kick)));
		Vec3 d = eye.add(look.scale(Mth.lerp(partial, aimOld, aim))).subtract(pos);
		return new CutsceneCamera.Pose(pos, (float) Math.toDegrees(Math.atan2(-d.x, d.z)),
				(float) -Math.toDegrees(Math.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z))));
	}

	private static Vec3 slide(BlockGetter level, Entity entity, Vec3 from, Vec3 to) {
		Vec3 d = to.subtract(from);
		double free = reach(level, entity, from, to.add(d.normalize().scale(WALL_GAP))) - WALL_GAP;
		return from.add(d.normalize().scale(Mth.clamp(free, 0, d.length())));
	}

	private static double reach(BlockGetter level, Entity entity, Vec3 from, Vec3 to) {
		HitResult hit = level.clip(new ClipContext(from, to, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, entity));
		return hit.getLocation().distanceTo(from);
	}
}
