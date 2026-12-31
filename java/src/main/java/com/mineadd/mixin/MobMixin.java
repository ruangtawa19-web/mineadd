package com.mineadd.mixin;

import com.mineadd.level.Levels;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.level.ServerLevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Mengingat asal tiap mob, supaya yang dari spawner tidak menaikkan level pemain. */
@Mixin(Mob.class)
abstract class MobMixin {
	@Inject(method = "finalizeSpawn", at = @At("HEAD"))
	private void mineadd$rememberBirth(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason reason, SpawnGroupData group, CallbackInfoReturnable<SpawnGroupData> cir) {
		Levels.born((Mob) (Object) this, level.getLevel(), reason);
	}
}
