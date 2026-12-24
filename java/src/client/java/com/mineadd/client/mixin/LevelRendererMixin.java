package com.mineadd.client.mixin;

import com.mineadd.client.render.CaveFog;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.LevelRenderer;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Tidak ada langit di dalam gua: bagian yang belum tergambar terlihat sebagai kabut, bukan petak hitam. */
@Mixin(LevelRenderer.class)
abstract class LevelRendererMixin {
	@Inject(method = "renderSky", at = @At("HEAD"), cancellable = true)
	private void mineadd$noSky(Matrix4f view, Matrix4f projection, float partial, Camera camera, boolean foggy, Runnable setupFog, CallbackInfo ci) {
		if (CaveFog.at(camera) != null) {
			ci.cancel();
		}
	}
}
