package com.mineadd.client.mixin;

import com.mineadd.client.render.CaveFog;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SkyRenderer;
import net.minecraft.client.renderer.state.level.SkyRenderState;
import net.minecraft.world.level.dimension.DimensionType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Tidak ada langit di dalam gua: bagian yang belum tergambar terlihat sebagai kabut, bukan petak hitam. */
@Mixin(SkyRenderer.class)
abstract class SkyRendererMixin {
	// RETURN, bukan TAIL: cabang langit End keluar lebih dulu
	@Inject(method = "extractRenderState", at = @At("RETURN"))
	private void mineadd$noSky(ClientLevel level, float partial, Camera camera, SkyRenderState state, CallbackInfo ci) {
		if (CaveFog.at(camera) != null) {
			state.skybox = DimensionType.Skybox.NONE;
		}
	}
}
