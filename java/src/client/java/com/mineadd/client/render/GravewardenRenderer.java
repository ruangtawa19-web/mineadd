package com.mineadd.client.render;

import com.mineadd.Mineadd;
import com.mineadd.entity.GravewardenEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

public class GravewardenRenderer extends GeoEntityRenderer<GravewardenEntity> {
	public GravewardenRenderer(EntityRendererProvider.Context context) {
		super(context, new Model());
		shadowRadius = 1.1f;
		addRenderLayer(new AutoGlowingGeoLayer<>(this));
	}

	/** Robohnya sudah digerakkan animasi, jadi badan tidak ikut dimiringkan seperti mob biasa. */
	@Override
	protected float getDeathMaxRotation(GravewardenEntity entity) {
		return 0;
	}

	private static final class Model extends GeoModel<GravewardenEntity> {
		@Override
		public ResourceLocation getModelResource(GravewardenEntity entity) {
			return Mineadd.id("geo/gravewarden.geo.json");
		}

		@Override
		public ResourceLocation getTextureResource(GravewardenEntity entity) {
			return Mineadd.id("textures/entity/gravewarden.png");
		}

		@Override
		public ResourceLocation getAnimationResource(GravewardenEntity entity) {
			return Mineadd.id("animations/gravewarden.animation.json");
		}
	}
}
