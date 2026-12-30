package com.mineadd.mixin;

import net.minecraft.server.level.ServerLevel;
import com.mineadd.realm.SealedRealms;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.EnderEyeItem;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Mata ender tidak bisa dipasang di bingkai portal End, supaya tidak terbuang untuk portal yang mati. */
@Mixin(EnderEyeItem.class)
abstract class EnderEyeItemMixin {
	@Inject(method = "useOn", at = @At("HEAD"), cancellable = true)
	private void mineadd$keepEye(UseOnContext context, CallbackInfoReturnable<InteractionResult> info) {
		Level level = context.getLevel();
		if (level instanceof ServerLevel server && level.getBlockState(context.getClickedPos()).is(Blocks.END_PORTAL_FRAME) && !SealedRealms.isOpen(server)) {
			SealedRealms.explain(context.getPlayer());
			info.setReturnValue(InteractionResult.FAIL);
		}
	}
}
