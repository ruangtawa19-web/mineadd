package com.mineadd.client.render;

import com.geckolib.renderer.base.GeoRenderState;
import com.mineadd.entity.boss.HydraBoss;
import com.mineadd.entity.monster.CaveMob;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;

public class CaveMobRenderer<T extends CaveMob> extends MineaddGeoRenderer<T> {
	public CaveMobRenderer(EntityRendererProvider.Context context, String name, float shadow) {
		super(context, name, shadow);
	}

	/** Bos roboh selama tiga detik; merahnya cukup sekejap di awal. */
	@Override
	public int getPackedOverlay(T entity, Void none, float u, float partial) {
		return entity instanceof HydraBoss && entity.deathTime > 8 ? OverlayTexture.NO_OVERLAY : super.getPackedOverlay(entity, none, u, partial);
	}

	/** Robohnya sudah digerakkan animasi. */
	@Override
	protected float getDeathMaxRotation(GeoRenderState state) {
		return 0;
	}
}
