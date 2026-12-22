package com.mineadd.client.render;

import com.mineadd.Mineadd;
import com.mineadd.entity.AriaEntity;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;

/** Sementara memakai model pemain. Model khusus menyusul. */
public class AriaRenderer extends HumanoidMobRenderer<AriaEntity, PlayerModel<AriaEntity>> {
	private static final ResourceLocation TEXTURE = Mineadd.id("textures/entity/aria.png");

	public AriaRenderer(EntityRendererProvider.Context context) {
		super(context, new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER), false), 0.5f);
	}

	@Override
	public ResourceLocation getTextureLocation(AriaEntity entity) {
		return TEXTURE;
	}

	@Override
	protected boolean shouldShowName(AriaEntity entity) {
		return entity.distanceToSqr(entityRenderDispatcher.camera.getPosition()) < 24 * 24
				&& !com.mineadd.client.cutscene.CutsceneCamera.isActive();
	}
}
