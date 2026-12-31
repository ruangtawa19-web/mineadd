package com.mineadd.client.cutscene;

import com.mineadd.net.CutscenePayload;
import com.mineadd.net.CutscenePayload.Fade;
import com.mineadd.net.CutscenePayload.Shot;
import java.util.List;
import com.mineadd.client.ui.Banner;
import com.mineadd.client.ui.Fonts;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Memutar CutscenePayload: posisi kamera, bar hitam, judul, dan fade. */
public final class CutsceneCamera {
	public record Pose(Vec3 pos, float yaw, float pitch) {}

	private static final int BAR_TICKS = 8;
	/** Sejauh ini dari lensa, badan yang lebih dekat daripada yang disorot dianggap menghalangi. */
	private static final double LENS_CLEAR = 4.5;
	private static CutscenePayload active;
	private static Vec3 lens = Vec3.ZERO;
	private static double focus;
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

	/** Kemunculan bos mengunci pemain; saat ultimate semua tetap bebas bergerak. */
	public static boolean locksPlayer() {
		return active != null && active.caption().grand();
	}

	/** Layarnya sedang tertutup penuh oleh warna fade. */
	public static boolean isCovered() {
		return active != null && active.fades().stream().anyMatch(f -> fadeAlpha(f, tick) >= 1);
	}

	/** Arah pandang sudut terakhir (yang dari atas), dipakai selama adegan supaya arah jalan tidak berubah di tengah. */
	public static float yaw() {
		Shot last = active.shots().getLast();
		Vec3 d = last.lookAt().subtract(last.pos());
		return (float) Math.toDegrees(Math.atan2(-d.x, d.z));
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
		if (shot.ease() != 0 && index > 0) {
			float t = Math.clamp((now - shot.tick()) / Math.abs(shot.ease()), 0, 1);
			t = shot.ease() < 0 ? t : t * t * (3 - 2 * t);
			pos = shots.get(index - 1).pos().lerp(pos, t);
			look = shots.get(index - 1).lookAt().lerp(look, t);
		}
		Vec3 d = look.subtract(pos);
		lens = pos;
		focus = d.length();
		float yaw = (float) Math.toDegrees(Math.atan2(-d.x, d.z));
		float pitch = (float) -Math.toDegrees(Math.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z)));
		return new Pose(pos, yaw, pitch);
	}

	public static boolean blocksLens(Entity entity) {
		if (active == null || !(entity instanceof LivingEntity)) {
			return false;
		}
		double distance = entity.getBoundingBox().getCenter().distanceTo(lens);
		return distance < LENS_CLEAR && distance < focus - 0.9;
	}

	public static void render(GuiGraphicsExtractor g, float partial) {
		if (active == null) {
			return;
		}
		float now = tick + partial;
		int w = g.guiWidth();
		int h = g.guiHeight();

		float open = Math.min(Math.clamp(now / BAR_TICKS, 0, 1), Math.clamp((active.length() - now) / BAR_TICKS, 0, 1));
		int bar = Math.round(h * 0.11f * open);
		g.fill(0, 0, w, bar, 0xFF000000);
		g.fill(0, h - bar, w, h, 0xFF000000);

		// Layar polos tanpa sudut kamera: judulnya di atas warna itu, bukan di bawahnya
		boolean card = active.shots().getFirst().tick() > active.length();
		if (!card) {
			renderTitle(g, now, w, h);
		}
		for (Fade f : active.fades()) {
			float alpha = fadeAlpha(f, now);
			if (alpha > 0) {
				g.fill(0, 0, w, h, (Math.round(alpha * 255) << 24) | (f.rgb() & 0xFFFFFF));
			}
		}
		if (card) {
			renderTitle(g, now, w, h);
		}
	}

	private static void renderTitle(GuiGraphicsExtractor g, float now, int w, int h) {
		float age = now - active.caption().tick();
		Font font = Minecraft.getInstance().font;
		if (active.caption().grand()) {
			Banner.render(g, font, active.title(), active.subtitle(), 0x86F2E6, age, h * (active.shots().getFirst().tick() > active.length() ? 0.48f : 0.72f));
			return;
		}
		int a = Math.round(255 * Math.min(Math.clamp(age / 6, 0, 1), Math.clamp((52 - age) / 8, 0, 1)));
		if (a < 8) {
			return; // font Minecraft menganggap alpha sangat kecil sebagai penuh
		}
		float slide = 1 - Math.clamp(age / 8, 0, 1);
		float x = w * 0.06f - slide * slide * 40;
		int base = Math.round(h * 0.78f);
		Component name = Fonts.title(active.title()), skill = Fonts.name(active.subtitle());
		int line = Math.round((Math.max(font.width(name), font.width(skill)) + 30) * (1 - slide));
		int left = Math.round(x);
		g.fillGradient(0, base - 44, left + line + 30, base + 26, 0, a * 5 / 8 << 24);
		Fonts.outlined(g, font, name, left, base, a << 24 | 0xF7DC84);
		g.fill(left, base + 5, left + line, base + 6, a << 24 | 0xE0B04E);
		g.fill(left, base + 6, left + line * 2 / 3, base + 7, a << 24 | 0x8A5A2B);
		Fonts.outlined(g, font, skill, left + 1, base + 20, a << 24 | 0xE6E8F0);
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
