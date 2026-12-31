package com.mineadd.mixin;

import net.minecraft.server.level.ServerLevel;
import com.mineadd.realm.SealedRealms;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EndPortalBlock;
import net.minecraft.world.level.block.NetherPortalBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Portal lama tetap berdiri tapi mati. Client tidak tahu gamerule-nya, jadi di sana efek mualnya selalu dilewati. */
@Mixin({NetherPortalBlock.class, EndPortalBlock.class})
abstract class SealedPortalMixin {
	@Inject(method = "entityInside", at = @At("HEAD"), cancellable = true)
	private void mineadd$dead(BlockState state, Level level, BlockPos pos, Entity entity, InsideBlockEffectApplier effects, boolean precise, CallbackInfo info) {
		if (!(level instanceof ServerLevel server) || !SealedRealms.isOpen(server)) {
			SealedRealms.explain(entity);
			info.cancel();
		}
	}
}
