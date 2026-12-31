package com.mineadd.mixin;

import com.mineadd.registry.OldWorlds;
import com.mojang.datafixers.DataFixer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.datafix.DataFixTypes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Isi milik mod ikut diterjemahkan saat world Minecraft lama dibuka; lihat {@link OldWorlds}. */
@Mixin(DataFixTypes.class)
public class DataFixTypesMixin {
	private static final String UPDATE = "update(Lcom/mojang/datafixers/DataFixer;Lnet/minecraft/nbt/CompoundTag;II)Lnet/minecraft/nbt/CompoundTag;";

	@Inject(method = UPDATE, at = @At("HEAD"))
	private void mineadd$before(DataFixer fixer, CompoundTag tag, int from, int to, CallbackInfoReturnable<CompoundTag> cir) {
		OldWorlds.before((DataFixTypes) (Object) this, tag, from, to);
	}

	@Inject(method = UPDATE, at = @At("RETURN"))
	private void mineadd$after(DataFixer fixer, CompoundTag tag, int from, int to, CallbackInfoReturnable<CompoundTag> cir) {
		OldWorlds.after((DataFixTypes) (Object) this, fixer, cir.getReturnValue(), from, to);
	}
}
