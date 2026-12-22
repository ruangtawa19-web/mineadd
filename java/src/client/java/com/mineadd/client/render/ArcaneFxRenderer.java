package com.mineadd.client.render;

import com.mineadd.Mineadd;
import com.mineadd.entity.ArcaneFxEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Lingkaran sihir datar di tanah bintang jatuh berbentuk balok, dan ledakan kotak. */
public class ArcaneFxRenderer extends EntityRenderer<ArcaneFxEntity> {
	private static final ResourceLocation CIRCLE = Mineadd.id("textures/entity/magic_circle.png");
	private static final ResourceLocation STAR = Mineadd.id("textures/entity/star.png");
	private static final float FALL_HEIGHT = 12;

	public ArcaneFxRenderer(EntityRendererProvider.Context context) {
		super(context);
	}

	@Override
	public ResourceLocation getTextureLocation(ArcaneFxEntity entity) {
		return entity.kind() == ArcaneFxEntity.Kind.CIRCLE ? CIRCLE : STAR;
	}

	@Override
	public void render(ArcaneFxEntity fx, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
		float age = fx.tickCount + partial;
		VertexConsumer out = buffers.getBuffer(RenderType.entityTranslucentEmissive(getTextureLocation(fx)));
		pose.pushPose();
		switch (fx.kind()) {
			case CIRCLE -> circle(fx, age, pose, out);
			case STAR -> star(fx, age, pose, out);
			case BLAST -> blast(fx, age, pose, out);
		}
		pose.popPose();
		super.render(fx, yaw, partial, pose, buffers, light);
	}

	private static void circle(ArcaneFxEntity fx, float age, PoseStack pose, VertexConsumer out) {
		float grow = Mth.clamp(age / 10, 0, 1);
		grow = 1 - (1 - grow) * (1 - grow);
		float alpha = Mth.clamp((fx.life() - age) / 10, 0, 1);
		float r = fx.size() * grow;
		// Dua lapis berputar berlawanan arah, lapis kedua lebih kecil dan sedikit di atas.
		pose.mulPose(Axis.YP.rotationDegrees(age * 2.5f));
		flat(pose, out, r, 0, alpha);
		pose.mulPose(Axis.YP.rotationDegrees(-age * 6));
		flat(pose, out, r * 0.6f, 0.04f, alpha);
	}

	private static void star(ArcaneFxEntity fx, float age, PoseStack pose, VertexConsumer out) {
		float s = fx.size();
		float fall = Mth.clamp(age / ArcaneFxEntity.STAR_FALL_TICKS, 0, 1);
		float after = Math.max(0, age - ArcaneFxEntity.STAR_FALL_TICKS);
		float alpha = Mth.clamp(1 - after / 6, 0, 1);
		float y = FALL_HEIGHT * (1 - fall * fall);
		if (after == 0) {
			box(pose, out, s / 2, y, y + s, 1);
		}
		// Ekor cahaya: balok tipis dari bintang ke atas, menyempit setelah mendarat.
		float tail = s * 0.38f * alpha;
		box(pose, out, tail, y + s * 0.5f, Math.max(y + s, FALL_HEIGHT * 0.9f), 0.65f * alpha);
	}

	/** Ledakan kotak: dua kubus yang membesar cepat lalu memudar. */
	private static void blast(ArcaneFxEntity fx, float age, PoseStack pose, VertexConsumer out) {
		float t = Mth.clamp(age / fx.life(), 0, 1);
		float r = fx.size() * (1 - (1 - t) * (1 - t));
		float alpha = (1 - t) * 0.7f;
		pose.mulPose(Axis.YP.rotationDegrees(45 * t));
		box(pose, out, r * 0.6f, 0.02f, r * 1.2f, alpha);
		pose.mulPose(Axis.YP.rotationDegrees(45));
		box(pose, out, r, 0.02f, r * 0.5f, alpha * 0.6f);
	}

	private static void flat(PoseStack pose, VertexConsumer out, float r, float y, float alpha) {
		PoseStack.Pose p = pose.last();
		vertex(p, out, -r, y, -r, 0, 0, alpha);
		vertex(p, out, -r, y, r, 0, 1, alpha);
		vertex(p, out, r, y, r, 1, 1, alpha);
		vertex(p, out, r, y, -r, 1, 0, alpha);
	}

	private static void box(PoseStack pose, VertexConsumer out, float r, float y0, float y1, float alpha) {
		PoseStack.Pose p = pose.last();
		float[][] c = {{-r, -r}, {-r, r}, {r, r}, {r, -r}};
		for (int i = 0; i < 4; i++) {
			float[] a = c[i];
			float[] b = c[(i + 1) % 4];
			vertex(p, out, a[0], y1, a[1], 0, 0, alpha);
			vertex(p, out, a[0], y0, a[1], 0, 1, alpha);
			vertex(p, out, b[0], y0, b[1], 1, 1, alpha);
			vertex(p, out, b[0], y1, b[1], 1, 0, alpha);
		}
		for (float y : new float[] {y0, y1}) {
			vertex(p, out, -r, y, -r, 0, 0, alpha);
			vertex(p, out, -r, y, r, 0, 1, alpha);
			vertex(p, out, r, y, r, 1, 1, alpha);
			vertex(p, out, r, y, -r, 1, 0, alpha);
		}
	}

	private static void vertex(PoseStack.Pose pose, VertexConsumer out, float x, float y, float z, float u, float v, float alpha) {
		out.addVertex(pose, x, y, z).setColor(1, 1, 1, alpha).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY)
				.setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0, 1, 0);
	}
}
