package com.mineadd.client.render;

import com.mineadd.Mineadd;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import com.geckolib.animatable.GeoEntity;
import com.geckolib.animation.AnimationState;
import com.geckolib.cache.model.GeoBone;
import com.geckolib.constant.DataTickets;
import com.geckolib.model.GeoModel;
import com.geckolib.model.data.EntityModelData;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.layer.builtin.AutoGlowingGeoLayer;

/** Menggambar model buatan java/models: geo, animasi, tekstur, dan bagian menyala dengan nama yang sama. */
public class MineaddGeoRenderer<T extends LivingEntity & GeoEntity> extends GeoEntityRenderer<T> {
	public MineaddGeoRenderer(EntityRendererProvider.Context context, String name, float shadow) {
		this(context, new Model<>(name), shadow);
	}

	protected MineaddGeoRenderer(EntityRendererProvider.Context context, GeoModel<T> model, float shadow) {
		super(context, model);
		shadowRadius = shadow;
		addRenderLayer(new AutoGlowingGeoLayer<>(this));
	}

	protected static class Model<T extends LivingEntity & GeoEntity> extends GeoModel<T> {
		private final Identifier geo, animations, texture;

		Model(String name) {
			geo = Mineadd.id("geo/" + name + ".geo.json");
			animations = Mineadd.id("animations/" + name + ".animation.json");
			texture = Mineadd.id("textures/entity/" + name + ".png");
		}

		@Override
		public Identifier getModelResource(T entity) {
			return geo;
		}

		@Override
		public Identifier getTextureResource(T entity) {
			return texture;
		}

		@Override
		public Identifier getAnimationResource(T entity) {
			return animations;
		}

		/** Kepala menoleh ke arah pandang, ditambahkan di atas gerakan animasinya. */
		@Override
		public void setCustomAnimations(T entity, long id, AnimationState<T> state) {
			GeoBone head = getAnimationProcessor().getBone("head");
			EntityModelData look = state.getData(DataTickets.ENTITY_MODEL_DATA);
			if (head != null && look != null && entity.isAlive()) {
				head.setRotX(head.getRotX() + look.headPitch() * Mth.DEG_TO_RAD);
				head.setRotY(head.getRotY() + Math.clamp(look.netHeadYaw(), -60, 60) * Mth.DEG_TO_RAD);
			}
		}
	}
}
