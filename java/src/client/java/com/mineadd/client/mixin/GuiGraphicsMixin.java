package com.mineadd.client.mixin;

import com.mineadd.client.ui.Skin;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Semua gambar tampilan lewat dua method ini, jadi cukup namanya yang ditukar. */
@Mixin(GuiGraphics.class)
abstract class GuiGraphicsMixin {
	@ModifyVariable(method = {"blitSprite(Lnet/minecraft/resources/ResourceLocation;IIIII)V",
			"blitSprite(Lnet/minecraft/resources/ResourceLocation;IIIIIIIII)V"}, at = @At("HEAD"), argsOnly = true)
	private ResourceLocation mineadd$skin(ResourceLocation sprite) {
		return Skin.swap(sprite);
	}
}
