package com.mineadd.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.mineadd.client.render.CaveFog;
import com.mineadd.client.vista.Horizon;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.fog.FogRenderer;
import net.minecraft.world.level.material.FogType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import com.llamalad7.mixinextras.sugar.Local;

/** Kabut berwarna di lantai gua, dan kabut tipis sejauh cakrawala di dunia desa. Di dalam air dan saat buta tetap memakai kabut bawaan. */
@Mixin(FogRenderer.class)
abstract class FogRendererMixin {
	@ModifyReturnValue(method = "setupFog", at = @At("RETURN"))
	private FogData mineadd$fog(FogData data, @Local(argsOnly = true) Camera camera) {
		if (Horizon.isActive() && camera.getFogType() == FogType.NONE) {
			// Kabut batas jarak pandang ikut dijauhkan, supaya dunia sungguhan menyambung ke cakrawala
			data.environmentalStart = data.renderDistanceStart = Horizon.HAZE_START;
			data.environmentalEnd = data.renderDistanceEnd = Horizon.HAZE_END;
			return data;
		}
		CaveFog fog = CaveFog.at(camera);
		if (fog != null) {
			data.color.set(fog.red(), fog.green(), fog.blue(), 1);
			data.environmentalStart = fog.start();
			data.environmentalEnd = fog.end();
		}
		return data;
	}
}
