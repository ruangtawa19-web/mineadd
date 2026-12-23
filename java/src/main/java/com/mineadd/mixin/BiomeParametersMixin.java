package com.mineadd.mixin;

import com.mineadd.studio.world.StudioBiomes;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.biome.MultiNoiseBiomeSourceParameterList;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Memberi tempat untuk bioma dari Mineadd Studio di overworld. */
@Mixin(MultiNoiseBiomeSourceParameterList.class)
public class BiomeParametersMixin {
	@Shadow
	@Final
	@Mutable
	private Climate.ParameterList<Holder<Biome>> parameters;

	@Inject(method = "<init>", at = @At("RETURN"))
	private void mineadd$addStudioBiomes(MultiNoiseBiomeSourceParameterList.Preset preset, HolderGetter<Biome> biomes, CallbackInfo ci) {
		if (preset == MultiNoiseBiomeSourceParameterList.Preset.OVERWORLD) {
			parameters = StudioBiomes.split(parameters, biomes);
		}
	}
}
