package com.mineadd.client.mixin;

import com.mineadd.client.vista.Horizon;
import net.minecraft.client.Options;
import net.minecraft.client.renderer.state.OptionsRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Di dunia desa, bangunan langsung tampil utuh: kalau memudar masuk, yang terlihat potongan pucat di atas cakrawala. */
@Mixin(Options.class)
abstract class OptionsMixin {
	@Inject(method = "extractRenderState", at = @At("TAIL"))
	private void mineadd$noFade(OptionsRenderState state, CallbackInfo ci) {
		if (Horizon.isActive()) {
			state.chunkSectionFadeInTime = 0;
		}
	}
}
