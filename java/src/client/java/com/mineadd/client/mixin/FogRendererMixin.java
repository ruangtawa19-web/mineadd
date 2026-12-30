package com.mineadd.client.mixin;

import com.mineadd.client.render.CaveFog;
import com.mineadd.client.vista.Horizon;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.fog.FogRenderer;
import net.minecraft.world.level.material.FogType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Kabut berwarna di lantai gua, dan kabut tipis sejauh cakrawala di dunia desa. Di dalam air dan saat buta tetap memakai kabut bawaan. */
@Mixin(FogRenderer.class)
abstract class FogRendererMixin {
	@Shadow
	private static float fogRed;
	@Shadow
	private static float fogGreen;
	@Shadow
	private static float fogBlue;

	@Inject(method = "setupColor", at = @At("TAIL"))
	private static void mineadd$color(Camera camera, float partial, ClientLevel level, int chunks, float darken, CallbackInfo ci) {
		CaveFog fog = CaveFog.at(camera);
		if (fog != null) {
			fogRed = fog.red();
			fogGreen = fog.green();
			fogBlue = fog.blue();
			RenderSystem.clearColor(fogRed, fogGreen, fogBlue, 0);
		}
	}

	@Inject(method = "setupFog", at = @At("TAIL"))
	private static void mineadd$distance(Camera camera, FogRenderer.FogMode mode, float viewDistance, boolean thick, float partial, CallbackInfo ci) {
		if (mode == FogRenderer.FogMode.FOG_TERRAIN && Horizon.isActive() && camera.getFluidInCamera() == FogType.NONE) {
			RenderSystem.setShaderFogStart(Horizon.HAZE_START);
			RenderSystem.setShaderFogEnd(Horizon.HAZE_END);
			return;
		}
		CaveFog fog = CaveFog.at(camera);
		if (fog != null) {
			RenderSystem.setShaderFogStart(fog.start());
			RenderSystem.setShaderFogEnd(Math.min(fog.end(), viewDistance));
		}
	}
}
