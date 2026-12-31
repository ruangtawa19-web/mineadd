package com.mineadd.client.mixin;

import net.minecraft.client.Minecraft;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.serialization.Lifecycle;
import net.minecraft.client.gui.screens.worldselection.WorldOpenFlows;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Dimensi tambahan apa pun membuat Minecraft memperingatkan "pengaturan eksperimental" saat dunia dibuat dan dibuka.
 * Peringatan fitur eksperimental milik paket data (layar lain) dan peringatan dunia usang tetap muncul.
 */
@Mixin(WorldOpenFlows.class)
abstract class WorldOpenFlowsMixin {
	@ModifyVariable(method = "confirmWorldCreation", at = @At("HEAD"), argsOnly = true)
	private static Lifecycle mineadd$create(Lifecycle lifecycle) {
		return calm(lifecycle);
	}

	@ModifyExpressionValue(method = "openWorldCheckWorldStemCompatibility",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/storage/WorldData;worldGenSettingsLifecycle()Lcom/mojang/serialization/Lifecycle;"))
	private Lifecycle mineadd$open(Lifecycle lifecycle) {
		return calm(lifecycle);
	}

	private static Lifecycle calm(Lifecycle lifecycle) {
		return lifecycle == Lifecycle.experimental() ? Lifecycle.stable() : lifecycle;
	}
}
