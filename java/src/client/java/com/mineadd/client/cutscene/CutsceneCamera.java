package com.mineadd.client.cutscene;

import com.mineadd.net.CutscenePayload;
import com.mineadd.net.CutscenePayload.Fade;
import com.mineadd.net.CutscenePayload.Shot;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Memutar CutscenePayload: posisi kamera, bar hitam, judul, dan fade. */
public final class CutsceneCamera {
	public record Pose(Vec3 pos, float yaw, float pitch) {}

	private static final int BAR_TICKS = 8;
	private static CutscenePayload active;
	private static int tick;

	private CutsceneCamera() {}

	public static void play(CutscenePayload payload) {
		active = payload;
		tick = 0;
	}

	public static void stop() {
		active = null;
	}

	public static boolean isActive() {
		return active != null;
	}

	public static int currentTick() {
		return active == null ? -1 : tick;
	}

	public static void tick() {
		if (active != null && ++tick > active.length()) {
			active = null;
		}
	}

	/** null = belum ada shot, jadi kamera tetap milik pemain. */
	public static Pose pose(float partial) {
		if (active == null) {
			return null;
		}
		float now = tick + partial;
		List<Shot> shots = active.shots();
		int index = -1;
		for (int i = 0; i < shots.size() && shots.get(i).tick() <= now; i++) {
			index = i;
		}
		if (index < 0) {
			return null;
		}
		Shot shot = shots.get(index);
		Vec3 pos = shot.pos();
		Vec3 look = shot.lookAt();
		if (shot.ease() > 0 && index > 0) {
			float t = Mth.clamp((now - shot.tick()) / shot.ease(), 0, 1);
			t = t * t * (3 - 2 * t);
			pos = shots.get(index - 1).pos().lerp(pos, t);
			look = shots.get(index - 1).lookAt().lerp(look, t);
		}
		Vec3 d = look.subtract(pos);
		float yaw = (float) Math.toDegrees(Math.atan2(-d.x, d.z));
		float pitch = (float) -Math.toDegrees(Math.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z)));
		return new Pose(pos, yaw, pitch);
	}

	public static void render(GuiGraphics g, float partial) {
		if (active == null) {
			return;
		}
		float now = tick + partial;
		int w = g.guiWidth();
		int h = g.guiHeight();

		float open = Math.min(Mth.clamp(now / BAR_TICKS, 0, 1), Mth.clamp((active.length() - now) / BAR_TICKS, 0, 1));
		int bar = Math.round(h * 0.11f * open);
		g.fill(0, 0, w, bar, 0xFF000000);
		g.fill(0, h - bar, w, h, 0xFF000000);

		renderTitle(g, now, w, h);
		for (Fade f : active.fades()) {
			float alpha = fadeAlpha(f, now);
			if (alpha > 0) {
				g.fill(0, 0, w, h, (Math.round(alpha * 255) << 24) | (f.rgb() & 0xFFFFFF));
			}
		}
	}

	private static void renderTitle(GuiGraphics g, float now, int w, int h) {
		float alpha = Math.min(Mth.clamp((now - 10) / 6, 0, 1), Mth.clamp((62 - now) / 8, 0, 1));
		int a = Math.round(alpha * 255);
		if (a < 8) {
			return; // font Minecraft menganggap alpha sangat kecil sebagai penuh
		}
		Font font = Minecraft.getInstance().font;
		int x = Math.round(w * 0.07f);
		int y = Math.round(h * 0.62f);
		g.pose().pushPose();
		g.pose().translate(x - (1 - Mth.clamp((now - 10) / 8, 0, 1)) * 24, y, 0);
		g.fill(-6, -2, -3, 38, (a << 24) | 0xC886FF);
		g.pose().pushPose();
		g.pose().scale(2.5f, 2.5f, 1);
		g.drawString(font, active.title(), 0, 0, (a << 24) | 0xFFFFFF, true);
		g.pose().popPose();
		g.drawString(font, active.subtitle(), 1, 26, (a << 24) | 0xD9A6FF, true);
		g.pose().popPose();
	}

	private static float fadeAlpha(Fade f, float now) {
		float t = now - f.tick();
		if (t < 0 || t > f.in() + f.hold() + f.out()) {
			return 0;
		}
		if (t < f.in()) {
			return t / f.in();
		}
		if (t < f.in() + f.hold()) {
			return 1;
		}
		return 1 - (t - f.in() - f.hold()) / Math.max(1, f.out());
	}
}
