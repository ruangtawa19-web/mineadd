package com.mineadd.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.mineadd.rune.NoEnchants;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.item.trading.MerchantOffers;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Villager dari world lama masih menyimpan dagangan berenchant. */
@Mixin(AbstractVillager.class)
abstract class AbstractVillagerMixin {
	@ModifyReturnValue(method = "getOffers", at = @At("RETURN"))
	private MerchantOffers mineadd$plain(MerchantOffers offers) {
		offers.removeIf(offer -> !NoEnchants.sell(offer.getResult()));
		return offers;
	}
}
