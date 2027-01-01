package com.mineadd.client.studio;

import com.mineadd.studio.StudioMob;
import com.mineadd.studio.StudioMobDef;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.cache.GeckoLibCache;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.loading.math.MathParser;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

/** Menggambar model Blockbench dari paket Studio lewat GeckoLib. */
public class StudioMobRenderer extends GeoEntityRenderer<StudioMob> {
	private final StudioMobDef def;
	/** Dibuat saat mob pertama kali terlihat, supaya paket dengan ribuan mob tidak memperlambat pembukaan game. */
	private StudioTexture texture;

	public StudioMobRenderer(EntityRendererProvider.Context context, StudioMobDef def) {
		super(context, new Model(def));
		this.def = def;
		((Model) model).renderer = this;
		shadowRadius = Math.min(def.shape().width() * 0.6f, 2);
		withScale(def.scale());
		addRenderLayer(new GlowLayer(this));
	}

	private StudioTexture texture() {
		if (texture == null) {
			texture = StudioTexture.load(def.model().texture());
		}
		return texture;
	}

	@Override
	public void render(StudioMob mob, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
		// GeckoLib melempar error kalau model gagal dimuat (alasannya sudah dia tulis di log). Jangan sampai game ikut mati.
		if (GeckoLibCache.getBakedModels().containsKey(def.model().geo())) {
			super.render(mob, yaw, partial, pose, buffers, light);
		}
	}

	private static final class Model extends GeoModel<StudioMob> {
		private final StudioMobDef def;
		private StudioMobRenderer renderer;

		Model(StudioMobDef def) {
			this.def = def;
		}

		@Override
		public ResourceLocation getModelResource(StudioMob mob) {
			return def.model().geo();
		}

		@Override
		public ResourceLocation getTextureResource(StudioMob mob) {
			return renderer.texture().base();
		}

		@Override
		public ResourceLocation getAnimationResource(StudioMob mob) {
			return def.model().animations();
		}

		@Override
		public void applyMolangQueries(AnimationState<StudioMob> state, double animTime) {
			// Mob yang diperbesar melangkah lebih jauh, jadi irama kakinya dibagi ukurannya.
			double distance = state.getLimbSwing() / def.scale();
			MathParser.setVariable("query.modified_distance_moved", () -> distance);
			MathParser.setVariable("query.modified_move_speed", state::getLimbSwingAmount);
		}
	}

	private static final class GlowLayer extends GeoRenderLayer<StudioMob> {
		private final StudioMobRenderer owner;

		GlowLayer(StudioMobRenderer owner) {
			super(owner);
			this.owner = owner;
		}

		@Override
		public void render(PoseStack pose, StudioMob mob, BakedGeoModel model, RenderType type, MultiBufferSource buffers,
				VertexConsumer buffer, float partial, int light, int overlay) {
			ResourceLocation glow = owner.texture().glow();
			if (glow == null || mob.isInvisible()) {
				return;
			}
			RenderType glowType = RenderType.entityTranslucentEmissive(glow);
			owner.reRender(model, pose, buffers, mob, glowType, buffers.getBuffer(glowType), partial,
					LightTexture.FULL_BRIGHT, overlay, 0xffffffff);
		}
	}
}
