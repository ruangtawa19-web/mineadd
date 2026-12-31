package com.mineadd.client.render;

import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;

/** Efek dibaca langsung dari entity-nya: isinya tidak berubah di antara dua tick. */
final class FxState<T> extends EntityRenderState {
	T fx;
	float partial, yaw;
	final BlockModelRenderState block = new BlockModelRenderState();
}
