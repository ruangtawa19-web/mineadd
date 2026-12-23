package com.mineadd.client.render;

import com.mineadd.client.cutscene.CutsceneCamera;
import com.mineadd.entity.AriaEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;

public class AriaRenderer extends MineaddGeoRenderer<AriaEntity> {
	public AriaRenderer(EntityRendererProvider.Context context) {
		super(context, "aria", 0.5f);
	}

	@Override
	public boolean shouldShowName(AriaEntity entity) {
		return entity.distanceToSqr(entityRenderDispatcher.camera.getPosition()) < 24 * 24 && !CutsceneCamera.isActive();
	}
}
