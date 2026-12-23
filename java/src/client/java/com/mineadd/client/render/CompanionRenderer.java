package com.mineadd.client.render;

import com.mineadd.client.cutscene.CutsceneCamera;
import com.mineadd.entity.CompanionEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.network.chat.Component;

public class CompanionRenderer<T extends CompanionEntity> extends MineaddGeoRenderer<T> {
	public CompanionRenderer(EntityRendererProvider.Context context, String name) {
		super(context, name, 0.5f);
	}

	@Override
	public boolean shouldShowName(T entity) {
		return entity.distanceToSqr(entityRenderDispatcher.camera.getPosition()) < 24 * 24 && !CutsceneCamera.isActive();
	}

	@Override
	protected void renderNameTag(T entity, Component name, PoseStack pose, MultiBufferSource buffers, int light, float partial) {
		Nameplate.render(pose, buffers, getFont(), entityRenderDispatcher.cameraOrientation(), name, entity.getHealth() / entity.getMaxHealth(), entity.getBbHeight() + 0.95);
	}
}
