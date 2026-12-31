package com.mineadd.client.studio;

import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import com.mineadd.studio.StudioMob;
import com.mineadd.studio.StudioMobDef;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.Identifier;

/** Model zombie untuk mob yang tidak punya model atau modelnya rusak. */
public class StudioFallbackRenderer extends HumanoidMobRenderer<StudioMob, HumanoidRenderState, HumanoidModel<HumanoidRenderState>> {
	private static final Identifier TEXTURE = Identifier.withDefaultNamespace("textures/entity/zombie/zombie.png");
	private final float scale;

	public StudioFallbackRenderer(EntityRendererProvider.Context context, StudioMobDef def) {
		super(context, new HumanoidModel<>(context.bakeLayer(ModelLayers.ZOMBIE)), Math.min(def.scale() * 0.5f, 2));
		scale = def.scale();
	}

	@Override
	public HumanoidRenderState createRenderState() {
		return new HumanoidRenderState();
	}

	@Override
	protected void scale(HumanoidRenderState state, PoseStack pose) {
		pose.scale(scale, scale, scale);
	}

	@Override
	public Identifier getTextureLocation(HumanoidRenderState state) {
		return TEXTURE;
	}
}
