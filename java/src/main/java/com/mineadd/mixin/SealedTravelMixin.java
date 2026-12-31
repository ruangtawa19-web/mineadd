package com.mineadd.mixin;

import com.mineadd.realm.SealedRealms;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.portal.TeleportTransition;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Semua perpindahan dimensi lewat sini: portal, /tp, dan mod lain. */
@Mixin({Entity.class, ServerPlayer.class})
abstract class SealedTravelMixin {
	@Inject(method = "teleport", at = @At("HEAD"), cancellable = true)
	private void mineadd$stayOut(TeleportTransition to, CallbackInfoReturnable<Entity> info) {
		Entity self = (Entity) (Object) this;
		if (to.newLevel() != self.level() && SealedRealms.isSealed(to.newLevel())) {
			SealedRealms.explain(self);
			info.setReturnValue(null);
		}
	}
}
