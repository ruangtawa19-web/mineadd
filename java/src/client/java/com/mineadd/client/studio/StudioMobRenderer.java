package com.mineadd.client.studio;

import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.loading.math.MolangQueries;
import com.geckolib.constant.DataTickets;
import com.geckolib.cache.GeckoLibResources;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import com.mineadd.studio.StudioMob;
import com.mineadd.studio.StudioMobDef;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.Identifier;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.layer.GeoRenderLayer;

/** Menggambar model Blockbench dari paket Studio lewat GeckoLib. */
public class StudioMobRenderer extends GeoEntityRenderer<StudioMob, LivingEntityRenderState> {
	private final StudioMobDef def;
	/** Dibuat saat mob pertama kali terlihat, supaya paket dengan ribuan mob tidak memperlambat pembukaan game. */
	private StudioTexture texture;

	public StudioMobRenderer(EntityRendererProvider.Context context, StudioMobDef def) {
		super(context, new Model(def));
		this.def = def;
		((Model) model).renderer = this;
		shadowRadius = Math.min(def.shape().width() * 0.6f, 2);
		withScale(def.scale());
		withRenderLayer(new GlowLayer(this));
	}

	private StudioTexture texture() {
		if (texture == null) {
			texture = StudioTexture.load(def.model().texture());
		}
		return texture;
	}

	@Override
	public void submit(LivingEntityRenderState state, PoseStack pose, SubmitNodeCollector out, CameraRenderState camera) {
		// Model yang gagal dimuat (alasannya sudah ditulis GeckoLib di log) dilewati, supaya log tidak penuh setiap gambar.
		if (GeckoLibResources.getBakedModels().cache().containsKey(def.model().geo())) {
			super.submit(state, pose, out, camera);
		}
	}

	/** Mob yang diperbesar melangkah lebih jauh, jadi irama kakinya dibagi ukurannya. */
	public static void registerQueries() {
		MolangQueries.<StudioMob>setActorVariable("query.modified_distance_moved", actor -> walk(actor.renderState()).walkAnimationPos / actor.animatable().def().scale());
		MolangQueries.<StudioMob>setActorVariable("query.modified_move_speed", actor -> walk(actor.renderState()).walkAnimationSpeed);
	}

	private static LivingEntityRenderState walk(GeoRenderState state) {
		return (LivingEntityRenderState) state;
	}

	private static final class Model extends GeoModel<StudioMob> {
		private final StudioMobDef def;
		private StudioMobRenderer renderer;

		Model(StudioMobDef def) {
			this.def = def;
		}

		@Override
		public Identifier getModelResource(GeoRenderState state) {
			return def.model().geo();
		}

		@Override
		public Identifier getTextureResource(GeoRenderState state) {
			return renderer.texture().base();
		}

		@Override
		public Identifier getAnimationResource(StudioMob mob) {
			return def.model().animations();
		}
	}

	private static final class GlowLayer extends GeoRenderLayer<StudioMob, Void, LivingEntityRenderState> {
		private final StudioMobRenderer owner;

		GlowLayer(StudioMobRenderer owner) {
			super(owner);
			this.owner = owner;
		}

		@Override
		public void submitRenderTask(RenderPassInfo<LivingEntityRenderState> pass, SubmitNodeCollector out) {
			Identifier glow = owner.texture().glow();
			LivingEntityRenderState state = pass.renderState();
			if (glow == null || state.isInvisible) {
				return;
			}
			int light = pass.packedLight(), color = pass.renderColor();
			state.addGeckolibData(DataTickets.PACKED_LIGHT, LightCoordsUtil.FULL_BRIGHT);
			state.addGeckolibData(DataTickets.RENDER_COLOR, -1);
			owner.submitRenderTasks(pass, out.order(1), RenderTypes.entityTranslucentEmissive(glow));
			state.addGeckolibData(DataTickets.PACKED_LIGHT, light);
			state.addGeckolibData(DataTickets.RENDER_COLOR, color);
		}
	}
}
