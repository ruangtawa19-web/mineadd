package com.mineadd.client.render;

import com.mineadd.client.ui.Fonts;
import com.mineadd.combat.Flaw;
import com.mineadd.net.DamagePayload;
import com.mojang.blaze3d.vertex.PoseStack;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** Angka damage yang terlempar dari badan yang kena. Yang mengenai pemain ini sendiri muncul di samping bar nyawanya. */
public final class DamageNumbers {
	private static final int LIFE = 26, MOST = 60, CRIT = 0xFF5A2A;
	private static final DecimalFormat WHOLE = new DecimalFormat("#,##0", DecimalFormatSymbols.getInstance(Locale.GERMANY)), // titik pemisah ribuan, seperti di Indonesia
			SMALL = new DecimalFormat("0.#", DecimalFormatSymbols.getInstance(Locale.GERMANY));
	private static final RandomSource RANDOM = RandomSource.create();
	private static final List<Popup> WORLD = new ArrayList<>(), SELF = new ArrayList<>();
	public static boolean enabled = true;

	private static final class Popup {
		final Component text;
		final float size;
		final int rgb;
		Vec3 at;
		final Vec3 drift;
		int age;

		Popup(String text, float size, int rgb, Vec3 at, Vec3 drift) {
			this.text = Fonts.name(Component.literal(text));
			this.size = size;
			this.rgb = rgb;
			this.at = at;
			this.drift = drift;
		}
	}

	private DamageNumbers() {}

	public static void add(DamagePayload hit) {
		Minecraft mc = Minecraft.getInstance();
		Entity victim = mc.level == null || !enabled ? null : mc.level.getEntity(hit.victim());
		if (victim == null) {
			return;
		}
		String text = hit.amount() < 9.95f ? SMALL.format(Math.max(0.1f, hit.amount())) : WHOLE.format(hit.amount());
		if (victim == mc.player) {
			SELF.add(new Popup("-" + text, 1, 0xF4715C, Vec3.ZERO, new Vec3(RANDOM.nextInt(17) - 8, 0, 0)));
			return;
		}
		// 10 = biasa, 100 ke atas = dua kali lebih besar
		float weight = Math.clamp((float) Math.log10(Math.max(1, hit.amount())) / 2, 0, 1);
		int rgb = switch (hit.kind()) {
			case DamagePayload.TAKEN -> 0xF4715C;
			case DamagePayload.OTHER -> 0xA9B4D0;
			default -> weight > 0.68f ? 0xFFB43C : 0xFFF3C4;
		};
		float size = (hit.kind() == DamagePayload.OTHER ? 0.6f : 0.85f) + weight * (hit.kind() == DamagePayload.OTHER ? 0.3f : 0.75f);
		double turn = RANDOM.nextDouble() * Math.PI * 2, wide = victim.getBbWidth() * 0.35;
		Vec3 out = new Vec3(Math.cos(turn), 0, Math.sin(turn));
		// Badan raksasa: di tinggi mata pemain, bukan di atas kepalanya yang bisa di luar layar
		double height = Math.min(victim.getBbHeight() * 0.8, 3.2);
		boolean crit = hit.reason() >= 0;
		if (crit) {
			rgb = hit.kind() == DamagePayload.OTHER ? 0xD98A6A : CRIT;
			size *= 1.35f;
			text += "!";
		}
		WORLD.add(new Popup(text, size, rgb, victim.position().add(out.scale(wide)).add(0, height, 0), out.scale(0.045).add(0, 0.16, 0)));
		// Alasannya hanya untuk pemukulnya: dari situ ia belajar kelemahan monster ini
		if (crit && hit.kind() == DamagePayload.MINE) {
			Popup number = WORLD.getLast();
			WORLD.add(new Popup(Component.translatable(Flaw.values()[hit.reason()].key()).getString(), 0.5f, 0xFFE3A0, number.at.subtract(0, 0.42 * size, 0), number.drift));
			mc.level.playLocalSound(victim, SoundEvents.PLAYER_ATTACK_CRIT, SoundSource.PLAYERS, 0.8f, 1.1f);
		}
		while (WORLD.size() > MOST) {
			WORLD.remove(0);
		}
	}

	public static void clear() {
		WORLD.clear();
		SELF.clear();
	}

	public static void tick() {
		WORLD.removeIf(p -> ++p.age > LIFE);
		SELF.removeIf(p -> ++p.age > LIFE);
	}

	/** Melompat naik lalu melambat, mengikuti waktu supaya halus di antara tick. */
	private static Vec3 place(Popup p, float t) {
		double slow = 1 - Math.pow(0.86, t);
		return p.at.add(p.drift.x * t, p.drift.y * slow / 0.15, p.drift.z * t);
	}

	private static float pop(float t) {
		return t < 2 ? Mth.lerp(t / 2, 0.3f, 1.55f) : t < 6 ? Mth.lerp((t - 2) / 4, 1.55f, 1) : 1;
	}

	private static int alpha(float t) {
		return Math.clamp((int) (255 * (LIFE - t) / 8), 0, 255);
	}

	public static void renderWorld(WorldRenderContext context) {
		PoseStack pose = context.matrixStack();
		if (WORLD.isEmpty() || pose == null || Minecraft.getInstance().options.hideGui) {
			return;
		}
		Font font = Minecraft.getInstance().font;
		MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
		Vec3 eye = context.camera().getPosition();
		float partial = context.tickCounter().getGameTimeDeltaPartialTick(false);
		for (boolean edge : new boolean[] {true, false}) { // semua tepi gelap dulu, supaya tidak menimpa angkanya
			for (Popup p : WORLD) {
				float t = p.age + partial;
				if (alpha(t) >= 8) { // di bawah ini Minecraft menggambarnya penuh
					draw(p, t, edge, context, eye, font, buffers);
				}
			}
			buffers.endBatch();
		}
	}

	private static void draw(Popup p, float t, boolean edge, WorldRenderContext context, Vec3 eye, Font font, MultiBufferSource buffers) {
		PoseStack pose = context.matrixStack();
		int alpha = alpha(t);
		Vec3 at = place(p, t).subtract(eye);
		// Mengecil lebih lambat daripada jaraknya, supaya tetap terbaca dari jauh
		float scale = 0.026f * p.size * pop(t) * (float) Math.max(1, Math.sqrt(at.length() / 6)), x = -font.width(p.text) / 2f;
		pose.pushPose();
		pose.translate(at.x, at.y, at.z);
		pose.mulPose(context.camera().rotation());
		pose.scale(scale, -scale, scale);
		for (int side = 0; side < (edge ? 4 : 1); side++) {
			float dx = !edge ? 0 : side == 0 ? -1 : side == 1 ? 1 : 0, dy = !edge ? 0 : side == 2 ? -1 : side == 3 ? 1 : 0;
			font.drawInBatch(p.text, x + dx, dy, alpha << 24 | (edge ? 0x0B0C12 : p.rgb), false, pose.last().pose(), buffers, Font.DisplayMode.SEE_THROUGH, 0, LightTexture.FULL_BRIGHT);
		}
		pose.popPose();
	}

	public static void renderSelf(GuiGraphicsExtractor g, float partial) {
		Font font = Minecraft.getInstance().font;
		for (Popup p : SELF) {
			float t = p.age + partial;
			int alpha = alpha(t);
			if (alpha < 8) {
				continue;
			}
			g.pose().pushPose();
			g.pose().translate(g.guiWidth() / 2f - 52 + p.drift.x, g.guiHeight() - 64 - 22 * (1 - Math.pow(0.86, t)), 0);
			float size = pop(t);
			g.pose().scale(size, size, 1);
			Fonts.centered(g, font, p.text, 0, 0, alpha << 24 | p.rgb);
			g.pose().popPose();
		}
	}
}
