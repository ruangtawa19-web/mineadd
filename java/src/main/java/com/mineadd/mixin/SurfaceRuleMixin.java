package com.mineadd.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.mineadd.studio.world.StudioBiomes;
import java.util.Set;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.material.rule.MaterialRule;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Tanah bioma dari Mineadd Studio. */
@Mixin(NoiseBasedChunkGenerator.class)
public class SurfaceRuleMixin {
	@ModifyExpressionValue(method = "buildTerrain", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/levelgen/NoiseGeneratorSettings;materialRule()Lnet/minecraft/core/Holder;"))
	private Holder<MaterialRule> mineadd$studioGround(Holder<MaterialRule> original, @Local(argsOnly = true) Set<Holder<Biome>> present) {
		MaterialRule ground = StudioBiomes.ground(original.value(), present);
		return ground == original.value() ? original : Holder.direct(ground);
	}
}
