package com.mineadd.client.render;

import com.geckolib.renderer.base.GeoRenderState;
import com.mineadd.entity.GravewardenEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;

public class GravewardenRenderer extends MineaddGeoRenderer<GravewardenEntity> {
	public GravewardenRenderer(EntityRendererProvider.Context context) {
		super(context, "gravewarden", 1.1f);
	}

	/** Robohnya sudah digerakkan animasi, jadi badan tidak ikut dimiringkan seperti mob biasa. */
	@Override
	protected float getDeathMaxRotation(GeoRenderState state) {
		return 0;
	}
}
