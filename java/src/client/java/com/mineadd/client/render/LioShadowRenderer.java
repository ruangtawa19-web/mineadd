package com.mineadd.client.render;

import com.mineadd.entity.LioShadowEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;

/** Model Lio yang sama, digelapkan jadi ungu tembus pandang. */
public class LioShadowRenderer extends MineaddGeoRenderer<LioShadowEntity> {
	private static final int TINT = ARGB.color(225, 200, 150, 255);

	public LioShadowRenderer(EntityRendererProvider.Context context) {
		super(context, "lio", 0.4f);
	}

	@Override
	public int getRenderColor(LioShadowEntity entity, Void none, float partial) {
		return TINT;
	}

	@Override
	public RenderType getRenderType(LivingEntityRenderState state, Identifier texture) {
		return RenderTypes.entityTranslucent(texture);
	}

	@Override
	public boolean shouldShowName(LioShadowEntity entity, double distance) {
		return false;
	}
}
