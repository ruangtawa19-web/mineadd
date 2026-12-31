package com.mineadd.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import java.util.ArrayList;
import java.util.List;
import com.mineadd.hydra.HydraRun;
import com.mineadd.vista.Vista;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ServerExplosion;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/** Ledakan di dungeon seratus lantai dan di dunia desa tetap melukai, tapi tidak melubangi bangunannya. */
@Mixin(ServerExplosion.class)
abstract class ExplosionMixin {
	@Shadow
	@Final
	private ServerLevel level;

	@ModifyReturnValue(method = "calculateExplodedPositions", at = @At("RETURN"))
	private List<BlockPos> mineadd$keepRock(List<BlockPos> toBlow) {
		return HydraRun.isInside(level) || Vista.isInside(level) ? new ArrayList<>() : toBlow;
	}
}
