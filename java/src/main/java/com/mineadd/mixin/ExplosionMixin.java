package com.mineadd.mixin;

import com.mineadd.hydra.HydraRun;
import com.mineadd.vista.Vista;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Ledakan di dungeon seratus lantai dan di dunia desa tetap melukai, tapi tidak melubangi bangunannya. */
@Mixin(Explosion.class)
abstract class ExplosionMixin {
	@Shadow
	@Final
	private Level level;
	@Shadow
	@Final
	private ObjectArrayList<BlockPos> toBlow;

	@Inject(method = "explode", at = @At("TAIL"))
	private void mineadd$keepRock(CallbackInfo ci) {
		if (HydraRun.isInside(level) || Vista.isInside(level)) {
			toBlow.clear();
		}
	}
}
