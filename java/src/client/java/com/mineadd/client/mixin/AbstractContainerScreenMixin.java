package com.mineadd.client.mixin;

import com.mineadd.client.menu.SceneInventoryScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Sorotan putih 16x16 bawaan tidak cocok dengan kotak miring; layar kita menggambar sorotannya sendiri. */
@Mixin(AbstractContainerScreen.class)
abstract class AbstractContainerScreenMixin {
	@Inject(method = "renderSlotHighlight", at = @At("HEAD"), cancellable = true)
	private static void mineadd$ownHighlight(GuiGraphics g, int x, int y, int z, CallbackInfo ci) {
		if (Minecraft.getInstance().screen instanceof SceneInventoryScreen) {
			ci.cancel();
		}
	}
}
