package com.mineadd.client.render;

import com.mineadd.entity.monster.CaveMob;
import net.minecraft.client.renderer.entity.EntityRendererProvider;

public class CaveMobRenderer<T extends CaveMob> extends MineaddGeoRenderer<T> {
	public CaveMobRenderer(EntityRendererProvider.Context context, String name, float shadow) {
		super(context, name, shadow);
	}

	/** Robohnya sudah digerakkan animasi. */
	@Override
	protected float getDeathMaxRotation(T entity) {
		return 0;
	}
}
