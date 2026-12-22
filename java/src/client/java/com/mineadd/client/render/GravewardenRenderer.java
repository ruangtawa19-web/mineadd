package com.mineadd.client.render;

import com.mineadd.Mineadd;
import com.mineadd.entity.GravewardenEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;

/** Sementara memakai model pemain yang diperbesar. Model khusus menyusul. */
public class GravewardenRenderer extends HumanoidMobRenderer<GravewardenEntity, PlayerModel<GravewardenEntity>> {
	private static final ResourceLocation TEXTURE = Mineadd.id("textures/entity/gravewarden.png");
	private static final float SCALE = 1.8f;

	public GravewardenRenderer(EntityRendererProvider.Context context) {
		super(context, new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER), false), 0.9f);
	}

	@Override
	protected void scale(GravewardenEntity entity, PoseStack pose, float partial) {
		pose.scale(SCALE, SCALE, SCALE);
	}

	@Override
	public ResourceLocation getTextureLocation(GravewardenEntity entity) {
		return TEXTURE;
	}
}
