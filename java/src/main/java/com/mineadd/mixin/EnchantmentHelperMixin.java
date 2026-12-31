package com.mineadd.mixin;

import net.minecraft.core.HolderGetter;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.providers.EnchantmentProvider;
import net.minecraft.world.item.enchantment.providers.VanillaEnchantmentProviders;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Mob muncul dengan perlengkapan polos. Enderman dikecualikan: itu alat bayangan supaya blok yang dibawanya jatuh utuh. */
@Mixin(EnchantmentHelper.class)
abstract class EnchantmentHelperMixin {
	@Inject(method = "enchantItemFromProvider", at = @At("HEAD"), cancellable = true)
	private static void mineadd$plain(ItemStack stack, HolderGetter.Provider registries, ResourceKey<EnchantmentProvider> provider, DifficultyInstance difficulty, RandomSource random, CallbackInfo info) {
		if (provider != VanillaEnchantmentProviders.ENDERMAN_LOOT_DROP) {
			info.cancel();
		}
	}
}
