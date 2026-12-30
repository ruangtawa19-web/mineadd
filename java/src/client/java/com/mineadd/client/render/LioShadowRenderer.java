package com.mineadd.client.render;

import com.mineadd.entity.LioShadowEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.Identifier;
import com.geckolib.util.Color;

/** Model Lio yang sama, digelapkan jadi ungu tembus pandang. */
public class LioShadowRenderer extends MineaddGeoRenderer<LioShadowEntity> {
	private static final Color TINT = Color.ofRGBA(200, 150, 255, 225);

	public LioShadowRenderer(EntityRendererProvider.Context context) {
		super(context, "lio", 0.4f);
	}

	@Override
	public Color getRenderColor(LioShadowEntity entity, float partial, int light) {
		return TINT;
	}

	@Override
	public RenderType getRenderType(LioShadowEntity entity, Identifier texture, MultiBufferSource buffers, float partial) {
		return RenderType.entityTranslucent(texture);
	}

	@Override
	public boolean shouldShowName(LioShadowEntity entity) {
		return false;
	}
}
