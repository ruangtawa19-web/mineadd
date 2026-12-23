package com.mineadd.client.render;

import com.mineadd.client.cutscene.CutsceneCamera;
import com.mineadd.entity.CompanionEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;

public class CompanionRenderer<T extends CompanionEntity> extends MineaddGeoRenderer<T> {
	public CompanionRenderer(EntityRendererProvider.Context context, String name) {
		super(context, name, 0.5f);
	}

	@Override
	public boolean shouldShowName(T entity) {
		return entity.distanceToSqr(entityRenderDispatcher.camera.getPosition()) < 24 * 24 && !CutsceneCamera.isActive();
	}
}
