package com.mineadd.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelSubmitContext;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.phys.Vec3;

/** Tulisan bertepi gelap yang melayang di dunia dan selalu menghadap kamera. */
final class WorldText {
	private static final int EDGE = 0x0B0C12;

	private WorldText() {}

	/** @param at letaknya terhadap kamera */
	static void submit(LevelSubmitContext context, Camera camera, Component text, Vec3 at, float size, int alpha, int rgb) {
		PoseStack pose = context.poseStack();
		// Mengecil lebih lambat daripada jaraknya, supaya tetap terbaca dari jauh
		float scale = 0.026f * size * (float) Math.max(1, Math.sqrt(at.length() / 6)), x = -Minecraft.getInstance().font.width(text) / 2f;
		pose.pushPose();
		pose.translate(at.x, at.y, at.z);
		pose.rotate(camera.rotation());
		pose.scale(scale, -scale, scale);
		for (int side = 0; side < 5; side++) { // empat tepi gelap, lalu hurufnya
			float dx = side == 0 ? -1 : side == 1 ? 1 : 0, dy = side == 2 ? -1 : side == 3 ? 1 : 0;
			if (side == 4) {
				pose.translate(0, 0, 1.5f); // tiap petak huruf diurutkan ulang menurut jarak, jadi huruf harus lebih dekat daripada tepinya
			}
			context.submitNodeCollector().submitText(pose, x + dx, dy, text.getVisualOrderText(), false, Font.DisplayMode.SEE_THROUGH, LightCoordsUtil.FULL_BRIGHT, alpha << 24 | (side < 4 ? EDGE : rgb), 0, 0);
		}
		pose.popPose();
	}
}
