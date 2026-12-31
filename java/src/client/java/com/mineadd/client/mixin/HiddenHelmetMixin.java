package com.mineadd.client.mixin;

import com.mineadd.client.menu.ScenePose;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Selagi pemain digambar di layar inventori, kepalanya dianggap kosong supaya wajahnya terlihat.
 * Bukan di HumanoidArmorLayer: GeckoLib membungkus panggilan yang sama, dan urutan keduanya berubah tiap kali game dibuka.
 * Hanya pemain sisi client; pemain di server terpasang di thread lain dan tidak boleh ikut terpengaruh.
 */
@Mixin(LivingEntity.class)
abstract class HiddenHelmetMixin {
	@Inject(method = "getItemBySlot", at = @At("HEAD"), cancellable = true)
	private void mineadd$bareHead(EquipmentSlot slot, CallbackInfoReturnable<ItemStack> cir) {
		if (slot == EquipmentSlot.HEAD && (Object) this instanceof AbstractClientPlayer && ScenePose.hidesHelmet()) {
			cir.setReturnValue(ItemStack.EMPTY);
		}
	}
}
