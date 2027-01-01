package com.mineadd.client.render;

import com.mineadd.entity.boss.Hydra;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.util.Color;

/** Leher yang sudah putus tidak digambar; yang tersisa hanya pangkalnya. */
public class HydraRenderer extends CaveMobRenderer<Hydra> {
	public HydraRenderer(EntityRendererProvider.Context context) {
		super(context, new HydraModel(), 2);
	}

	@Override
	public void preRender(PoseStack pose, Hydra hydra, BakedGeoModel model, MultiBufferSource source, VertexConsumer buffer, boolean again, float partial, int light, int overlay, int color) {
		for (int i = 0; i < Hydra.NECKS.length; i++) {
			boolean cut = hydra.isCut(i);
			model.getBone(Hydra.NECKS[i] + "_1").ifPresent(bone -> bone.setHidden(cut));
		}
		super.preRender(pose, hydra, model, source, buffer, again, partial, light, overlay, color);
	}

	/** Badannya digelapkan supaya siluetnya hitam di sarang yang terang ungu; yang menyala digambar terpisah di reRender. */
	@Override
	public Color getRenderColor(Hydra hydra, float partial, int light) {
		return Color.ofRGB(0.74f, 0.72f, 0.82f);
	}

	/** Lapisan menyalanya berdenyut seperti jantung, lebih cepat saat ia mengamuk, dan padam saat ia mati. */
	@Override
	public void reRender(BakedGeoModel model, PoseStack pose, MultiBufferSource source, Hydra hydra, RenderType type, VertexConsumer buffer, float partial, int light, int overlay, int color) {
		float t = (hydra.tickCount + partial) / 20 * (hydra.isRaging() ? 2 : 1);
		float beat = 0.87f + 0.13f * Mth.sin(t * 2.6f), life = 1 - Mth.clamp((hydra.deathTime - 100) / 50f, 0, 1);
		int glow = Math.round(255 * beat * life);
		super.reRender(model, pose, source, hydra, type, buffer, partial, light, overlay, FastColor.ARGB32.color(255, glow, glow, glow));
	}
}
