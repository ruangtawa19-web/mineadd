package com.mineadd.client.render;

import com.mineadd.entity.boss.Hydra;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.cache.object.GeoBone;

/**
 * Yang membuat Hydra terasa hidup di atas gerakan dari hydra.py: gelombang yang merambat di tiap leher dengan iramanya sendiri,
 * kepala yang mengikuti pemain satu per satu, rahang yang mengatup, dada yang bernapas, dan kaki yang melangkah saat badannya bergeser.
 * Leher yang sedang menyerang dibiarkan persis seperti animasinya, karena server menghitung kotak pukulnya dari sana.
 */
class HydraModel extends MineaddGeoRenderer.Model<Hydra> {
	private static final double SIGHT = 120;

	/** Keadaan satu Hydra di antara dua gambar. */
	private static final class Life {
		final float[] loose = {1, 1, 1, 1, 1, 1, 1}, yaw = new float[7], pitch = new float[7];
		float time = -1, step, stride, facing;
	}

	private final Map<Hydra, Life> lives = new WeakHashMap<>();

	HydraModel() {
		super("hydra");
	}

	@Override
	public void setCustomAnimations(Hydra hydra, long id, AnimationState<Hydra> state) {
		Life life = lives.computeIfAbsent(hydra, h -> new Life());
		float partial = state.getPartialTick(), now = hydra.tickCount + partial;
		float past = life.time < 0 ? 0 : Mth.clamp(now - life.time, 0, 5);
		life.time = now;
		String act = acting(hydra, id);
		boolean angry = hydra.isRaging();
		float t = now / 20 * (angry ? 1.5f : 1);
		Player prey = hydra.level().getNearestPlayer(hydra, SIGHT);
		for (int n = 0; n < Hydra.NECKS.length; n++) {
			float want = hydra.isDeadOrDying() ? 0 : free(act, n) ? 1 : 0;
			life.loose[n] += (want - life.loose[n]) * (1 - (float) Math.pow(want > 0 ? 0.88 : 0.6, past));
			sway(n, t, life.loose[n], angry);
			watch(hydra, life, n, prey, now, past, partial);
		}
		GeoBone chest = getAnimationProcessor().getBone("chest");
		if (chest != null) {
			float breath = hydra.isDeadOrDying() ? 0 : Mth.sin(t * 1.7f);
			chest.updateScale(1 + 0.014f * breath, 1 + 0.02f * breath, 1 + 0.014f * breath);
		}
		if (!hydra.isDeadOrDying()) {
			walk(hydra, life, past);
		}
	}

	private static String acting(Hydra hydra, long id) {
		AnimationController<?> acts = hydra.getAnimatableInstanceCache().getManagerForId(id).getAnimationControllers().get("act");
		return acts == null || !acts.isPlayingTriggeredAnimation() || acts.getCurrentAnimation() == null ? "" : acts.getCurrentAnimation().animation().name();
	}

	/** Leher ini tidak digerakkan jurus yang sedang berjalan. */
	private static boolean free(String act, int n) {
		if (act.startsWith("bite_") || act.startsWith("spit_")) {
			return !act.endsWith("_" + Hydra.NECKS[n]);
		}
		return switch (act) {
			case "", "attack", "brood", "tail" -> true;
			case "sweep", "doom" -> n != 0;
			default -> false;
		};
	}

	private void sway(int n, float t, float loose, boolean angry) {
		float pace = 0.85f + 0.13f * (n * 3 % 7), size = (angry ? 6.5f : 4.5f) * loose * Mth.DEG_TO_RAD;
		for (int i = 0; i < 4; i++) {
			GeoBone bone = getAnimationProcessor().getBone(Hydra.NECKS[n] + "_" + i);
			if (bone != null) {
				float wave = t * pace - i * 0.95f + n * 1.7f, share = 0.45f + 0.3f * i;
				bone.setRotX(bone.getRotX() + Mth.sin(wave) * size * share);
				bone.setRotZ(bone.getRotZ() + Mth.sin(wave * 0.73f + 1) * size * share);
			}
		}
		GeoBone jaw = getAnimationProcessor().getBone(Hydra.NECKS[n] + "_jaw");
		if (jaw != null) {
			// Sesekali mengatup cepat, seperti menggertak
			float snap = Math.max(0, Mth.sin(t * (0.5f + n * 0.07f) + n * 2.3f) - 0.9f) * 10;
			jaw.setRotX(jaw.getRotX() + (snap * Mth.abs(Mth.sin(t * 9)) * 16 + Mth.sin(t * 1.7f + n) * 3) * loose * Mth.DEG_TO_RAD);
		}
	}

	/** Tiap kepala menatap pemain dengan kelambatannya sendiri, dan sesekali melirik ke tempat lain. */
	private void watch(Hydra hydra, Life life, int n, Player prey, float now, float past, float partial) {
		float yaw = 0, pitch = 0;
		if (prey != null && Mth.sin(now * 0.021f + n * 2.4f) > -0.75f) {
			Vec3 to = prey.getPosition(partial).subtract(hydra.getPosition(partial));
			double lean = Math.toRadians(new float[] {0, 28, -28, 58, -58, 88, -88}[n]);
			double yawOf = Math.toRadians(hydra.yBodyRot), reach = n == 0 ? 6 : 28;
			// Kira-kira letak kepalanya saat diam: condong ke sisinya sendiri
			Vec3 from = new Vec3(-Math.sin(yawOf + lean), 0, Math.cos(yawOf + lean)).scale(reach);
			Vec3 way = to.subtract(from);
			yaw = Mth.clamp(Mth.wrapDegrees((float) Math.toDegrees(Math.atan2(-way.x, way.z)) - hydra.yBodyRot), -42, 42);
			pitch = Mth.clamp((float) Math.toDegrees(Math.atan2((n == 0 ? 56 : 40) - to.y, way.horizontalDistance())) - 8, -20, 34);
		}
		float follow = 1 - (float) Math.pow(0.86 + 0.012 * (n * 2 % 7), past);
		life.yaw[n] += (yaw - life.yaw[n]) * follow;
		life.pitch[n] += (pitch - life.pitch[n]) * follow;
		GeoBone head = getAnimationProcessor().getBone(Hydra.NECKS[n] + "_head");
		if (head != null) {
			head.setRotY(head.getRotY() - life.yaw[n] * life.loose[n] * Mth.DEG_TO_RAD);
			head.setRotX(head.getRotX() - life.pitch[n] * life.loose[n] * Mth.DEG_TO_RAD);
		}
	}

	/** Kaki bersilangan melangkah sejauh badannya bergeser atau menoleh, jadi tidak meluncur. */
	private void walk(Hydra hydra, Life life, float past) {
		float moved = (float) Math.hypot(hydra.getX() - hydra.xo, hydra.getZ() - hydra.zo) + Math.abs(Mth.wrapDegrees(hydra.yBodyRot - life.facing)) * 0.12f;
		life.facing += Mth.wrapDegrees(hydra.yBodyRot - life.facing) * Math.min(1, past);
		life.step += moved * past * 0.42f;
		life.stride += (Math.min(1, moved * 5) - life.stride) * (1 - (float) Math.pow(0.85, past));
		String[] legs = {"r_fore", "l_hind", "l_fore", "r_hind"};
		for (int i = 0; i < legs.length; i++) {
			GeoBone leg = getAnimationProcessor().getBone(legs[i]);
			if (leg != null) {
				float phase = life.step + (i < 2 ? 0 : Mth.PI);
				leg.setRotX(Mth.sin(phase) * 17 * life.stride * Mth.DEG_TO_RAD);
				leg.setPosY(Math.max(0, Mth.cos(phase)) * 5 * life.stride);
			}
		}
	}
}
