package com.mineadd.client.mixin;

import com.mineadd.client.cutscene.CutsceneCamera;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.GameRenderer;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
abstract class GameRendererMixin {
	@Inject(method = "renderItemInHand", at = @At("HEAD"), cancellable = true)
	private void mineadd$hideHand(Camera camera, float partial, Matrix4f projection, CallbackInfo ci) {
		if (CutsceneCamera.isActive()) {
			ci.cancel();
		}
	}
}
