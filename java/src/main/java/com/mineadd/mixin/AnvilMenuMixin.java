package com.mineadd.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Anvil hanya memperbaiki dan memberi nama: buku enchant ditolak, dan enchant benda kedua tidak ikut pindah. */
@Mixin(AnvilMenu.class)
abstract class AnvilMenuMixin {
	@ModifyExpressionValue(method = "createResult", at = @At(value = "INVOKE", ordinal = 0, target = "Lnet/minecraft/world/item/ItemStack;has(Lnet/minecraft/core/component/DataComponentType;)Z"))
	private boolean mineadd$noBooks(boolean book) {
		return false;
	}

	@ModifyExpressionValue(method = "createResult", at = @At(value = "INVOKE", ordinal = 1, target = "Lnet/minecraft/world/item/enchantment/EnchantmentHelper;getEnchantmentsForCrafting(Lnet/minecraft/world/item/ItemStack;)Lnet/minecraft/world/item/enchantment/ItemEnchantments;"))
	private ItemEnchantments mineadd$noTransfer(ItemEnchantments second) {
		return ItemEnchantments.EMPTY;
	}
}
