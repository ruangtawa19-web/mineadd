package com.mineadd.client.render;

import com.mineadd.Mineadd;
import com.mineadd.client.ui.Fonts;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Quaternionf;

/** Papan nama melayang di atas tokoh: bingkai batu bertepi emas, nama, dan bar nyawa tipis. */
final class Nameplate {
	private static final ResourceLocation TEXTURE = Mineadd.id("textures/gui/nameplate.png");
	private static final float SIZE = 0.017f;
	/** Ujung papan 12 piksel, sisanya ditarik. Tekstur 64x32: papan di atas, isi bar di baris 24. */
	private static final int END = 12, HEIGHT = 22;

	private Nameplate() {}

	static void render(PoseStack pose, MultiBufferSource buffers, Font font, Quaternionf camera, Component name, float health, double height) {
		Component label = Fonts.name(name);
		int text = font.width(label), half = Math.max(26, text / 2 + 10);
		pose.pushPose();
		pose.translate(0, height, 0);
		pose.mulPose(camera);
		pose.scale(SIZE, -SIZE, SIZE);
		VertexConsumer out = buffers.getBuffer(RenderType.text(TEXTURE));
		PoseStack.Pose p = pose.last();
		quad(p, out, -half - END, -HEIGHT, END, HEIGHT, 0, 0, END, HEIGHT, 0);
		quad(p, out, -half, -HEIGHT, half * 2, HEIGHT, END, 0, 64 - END * 2, HEIGHT, 0);
		quad(p, out, half, -HEIGHT, END, HEIGHT, 64 - END, 0, END, HEIGHT, 0);
		quad(p, out, -half, -5, half * 2 * Mth.clamp(health, 0, 1), 2, 0, 24, 64, 2, 0.02f);
		pose.translate(0, 0, 0.04f);
		font.drawInBatch(label, -text / 2f, -7 - 7, 0xFFF7DC84, false, pose.last().pose(), buffers, Font.DisplayMode.NORMAL, 0, LightTexture.FULL_BRIGHT);
		pose.popPose();
	}

	private static void quad(PoseStack.Pose pose, VertexConsumer out, float x, float y, float w, float h, int u, int v, int uw, int vh, float z) {
		float u0 = u / 64f, u1 = (u + uw) / 64f, v0 = v / 32f, v1 = (v + vh) / 32f;
		vertex(pose, out, x, y, z, u0, v0);
		vertex(pose, out, x, y + h, z, u0, v1);
		vertex(pose, out, x + w, y + h, z, u1, v1);
		vertex(pose, out, x + w, y, z, u1, v0);
	}

	private static void vertex(PoseStack.Pose pose, VertexConsumer out, float x, float y, float z, float u, float v) {
		out.addVertex(pose, x, y, z).setColor(-1).setUv(u, v).setLight(LightTexture.FULL_BRIGHT);
	}
}
