package com.mineadd.client.cutscene;

import com.mineadd.net.ShakePayload;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;

/** Guncangan kamera. Mengikuti setelan "Distortion Effects" untuk pemain yang mudah pusing. */
public final class ScreenShake {
	private static float strength;
	private static int left;
	private static int total = 1;
	private static int age;

	private ScreenShake() {}

	public static void add(ShakePayload payload) {
		if (current(0) > payload.strength()) {
			return; // guncangan yang lebih kuat masih berjalan
		}
		strength = payload.strength();
		left = total = Math.max(1, payload.ticks());
	}

	public static void tick() {
		age++;
		if (left > 0) {
			left--;
		}
	}

	public static void clear() {
		left = 0;
	}

	private static float current(float partial) {
		return left <= 0 ? 0 : strength * Math.clamp((left - partial) / total, 0, 1);
	}

	/** Simpangan sudut dalam derajat. axis hanya membedakan yaw dan pitch. */
	public static float angle(int axis, float partial) {
		float power = current(partial);
		if (power <= 0) {
			return 0;
		}
		float scale = Minecraft.getInstance().options.screenEffectScale().get().floatValue();
		float t = age + partial;
		return (Mth.sin(t * 2.3f + axis * 1.7f) + Mth.sin(t * 3.7f + axis * 4.1f)) * 2.2f * power * scale;
	}
}
