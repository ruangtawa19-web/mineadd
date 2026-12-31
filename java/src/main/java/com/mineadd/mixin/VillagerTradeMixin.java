package com.mineadd.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.mineadd.rune.NoEnchants;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.VillagerTrade;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Villager menjual barang polos dengan harga dasarnya, dan tidak menjual buku enchant. */
@Mixin(VillagerTrade.class)
abstract class VillagerTradeMixin {
	@ModifyExpressionValue(method = "getOffer", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;remove(Lnet/minecraft/core/component/DataComponentType;)Ljava/lang/Object;"))
	private Object mineadd$basePrice(Object surcharge) {
		return null;
	}

	@ModifyReturnValue(method = "getOffer", at = @At("RETURN"))
	private MerchantOffer mineadd$plain(MerchantOffer offer) {
		return offer == null || NoEnchants.sell(offer.getResult()) ? offer : null;
	}
}
