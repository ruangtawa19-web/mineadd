package com.mineadd.client.mixin;

import com.mineadd.client.sound.Backsound;
import net.minecraft.client.sounds.MusicManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Musik bawaan diam selama Backsound yang memilih lagunya. */
@Mixin(MusicManager.class)
abstract class MusicManagerMixin {
	@Shadow
	public abstract void stopPlaying();

	@Inject(method = "tick", at = @At("HEAD"), cancellable = true)
	private void mineadd$backsound(CallbackInfo ci) {
		if (Backsound.takesOver()) {
			stopPlaying();
			ci.cancel();
		}
	}
}
