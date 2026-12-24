package com.mineadd.client.render;

import com.mineadd.entity.boss.Hydra;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.cache.object.BakedGeoModel;

/** Leher yang sudah putus tidak digambar; yang tersisa hanya pangkalnya. */
public class HydraRenderer extends CaveMobRenderer<Hydra> {
	public HydraRenderer(EntityRendererProvider.Context context) {
		super(context, "hydra", 2);
	}

	@Override
	public void preRender(PoseStack pose, Hydra hydra, BakedGeoModel model, MultiBufferSource source, VertexConsumer buffer, boolean again, float partial, int light, int overlay, int color) {
		for (int i = 0; i < Hydra.NECKS.length; i++) {
			boolean cut = hydra.isCut(i);
			model.getBone(Hydra.NECKS[i] + "_1").ifPresent(bone -> bone.setHidden(cut));
		}
		super.preRender(pose, hydra, model, source, buffer, again, partial, light, overlay, color);
	}
}
