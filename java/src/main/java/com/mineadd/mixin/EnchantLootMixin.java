package com.mineadd.mixin;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.functions.EnchantRandomlyFunction;
import net.minecraft.world.level.storage.loot.functions.EnchantWithLevelsFunction;
import net.minecraft.world.level.storage.loot.functions.SetEnchantmentsFunction;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Peti, pancingan, dan perlengkapan mob: bendanya tetap keluar, enchant-nya tidak. Buku enchant jadi buku biasa.
 * Dagangan villager dilewatkan, karena yang tanpa enchant dibuang oleh datanya sendiri; {@link VillagerTradeMixin} yang membersihkannya.
 */
@Mixin({EnchantRandomlyFunction.class, EnchantWithLevelsFunction.class, SetEnchantmentsFunction.class})
abstract class EnchantLootMixin {
	@Inject(method = "run", at = @At("HEAD"), cancellable = true)
	private void mineadd$plain(ItemStack stack, LootContext context, CallbackInfoReturnable<ItemStack> info) {
		if (!context.hasParameter(LootContextParams.ADDITIONAL_COST_COMPONENT_ALLOWED)) {
			info.setReturnValue(stack);
		}
	}
}
