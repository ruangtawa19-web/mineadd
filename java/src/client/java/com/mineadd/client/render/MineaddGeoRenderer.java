package com.mineadd.client.render;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.constant.DataTickets;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.renderer.layer.builtin.AutoGlowingGeoLayer;
import com.mineadd.Mineadd;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;

/** Menggambar model buatan java/models: geo, animasi, tekstur, dan bagian menyala dengan nama yang sama. */
public class MineaddGeoRenderer<T extends LivingEntity & GeoEntity> extends GeoEntityRenderer<T, LivingEntityRenderState> {
	public MineaddGeoRenderer(EntityRendererProvider.Context context, String name, float shadow) {
		super(context, new Model<>(name));
		shadowRadius = shadow;
		withRenderLayer(new AutoGlowingGeoLayer<>(this) {
			@Override
			public void submitRenderTask(RenderPassInfo<LivingEntityRenderState> pass, SubmitNodeCollector out) {
				LivingEntityRenderState state = pass.renderState();
				int body = pass.renderColor();
				state.addGeckolibData(DataTickets.RENDER_COLOR, glowColor(state, body));
				super.submitRenderTask(pass, out);
				state.addGeckolibData(DataTickets.RENDER_COLOR, body);
			}
		});
	}

	/** Warna lapisan yang menyala; bawaannya sama dengan badannya. */
	protected int glowColor(LivingEntityRenderState state, int body) {
		return body;
	}

	/** Kepala menoleh ke arah pandang, ditambahkan di atas gerakan animasinya. */
	@Override
	public void adjustModelBonesForRender(RenderPassInfo<LivingEntityRenderState> pass, BoneSnapshots bones) {
		LivingEntityRenderState state = pass.renderState();
		if (!state.getOrDefaultGeckolibData(DataTickets.IS_DEAD_OR_DYING, false)) {
			bones.ifPresent("head", head -> head.setRotX(head.getRotX() - state.xRot * Mth.DEG_TO_RAD)
					.setRotY(head.getRotY() - Math.clamp(state.yRot, -60, 60) * Mth.DEG_TO_RAD));
		}
	}

	private static final class Model<T extends LivingEntity & GeoEntity> extends GeoModel<T> {
		private final Identifier model, texture;

		Model(String name) {
			model = Mineadd.id(name);
			texture = Mineadd.id("textures/entity/" + name + ".png");
		}

		@Override
		public Identifier getModelResource(GeoRenderState state) {
			return model;
		}

		@Override
		public Identifier getTextureResource(GeoRenderState state) {
			return texture;
		}

		@Override
		public Identifier getAnimationResource(T entity) {
			return model;
		}
	}
}
