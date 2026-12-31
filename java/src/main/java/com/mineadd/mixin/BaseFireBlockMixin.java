package com.mineadd.mixin;

import net.minecraft.server.level.ServerLevel;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.mineadd.realm.SealedRealms;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Bingkai obsidian tidak menyala jadi portal. Di client selalu seperti biasa, karena server yang memutuskan. */
@Mixin(BaseFireBlock.class)
abstract class BaseFireBlockMixin {
	@ModifyReturnValue(method = "inPortalDimension", at = @At("RETURN"))
	private static boolean mineadd$sealed(boolean original, Level level) {
		return original && (!(level instanceof ServerLevel server) || SealedRealms.isOpen(server));
	}
}
