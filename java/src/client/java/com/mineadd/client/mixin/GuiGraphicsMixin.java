package com.mineadd.client.mixin;

import net.minecraft.client.gui.GuiPipeline;
import com.mineadd.client.ui.Skin;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Semua gambar tampilan lewat dua method ini, jadi cukup namanya yang ditukar. */
@Mixin(GuiGraphicsExtractor.class)
abstract class GuiGraphicsMixin {
	@ModifyVariable(method = {"blitSprite(Lnet/minecraft/client/gui/GuiPipeline;Lnet/minecraft/resources/Identifier;IIIII)V",
			"blitSprite(Lnet/minecraft/client/gui/GuiPipeline;Lnet/minecraft/resources/Identifier;IIIIIIIII)V"}, at = @At("HEAD"), argsOnly = true)
	private Identifier mineadd$skin(Identifier sprite) {
		return Skin.swap(sprite);
	}
}
