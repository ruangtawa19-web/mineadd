package com.mineadd.client.mixin;

import com.mineadd.client.menu.Menus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(Minecraft.class)
abstract class MinecraftMixin {
	@ModifyVariable(method = "setScreen", at = @At("HEAD"), argsOnly = true)
	private Screen mineadd$ownMenus(Screen screen) {
		return Menus.swap((Minecraft) (Object) this, screen);
	}

	/** Tanpa dunia, Minecraft membuat menu utamanya sendiri di tengah setScreen. */
	@ModifyVariable(method = "setScreen", at = @At(value = "FIELD", target = "Lnet/minecraft/client/Minecraft;screen:Lnet/minecraft/client/gui/screens/Screen;", opcode = org.objectweb.asm.Opcodes.PUTFIELD), argsOnly = true)
	private Screen mineadd$ownTitle(Screen screen) {
		return Menus.swap((Minecraft) (Object) this, screen);
	}
}
