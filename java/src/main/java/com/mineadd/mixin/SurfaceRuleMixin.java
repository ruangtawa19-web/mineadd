package com.mineadd.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mineadd.studio.world.StudioBiomes;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.SurfaceRules;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Tanah bioma dari Mineadd Studio. */
@Mixin(NoiseBasedChunkGenerator.class)
public class SurfaceRuleMixin {
	@ModifyExpressionValue(
			method = {
				"buildSurface(Lnet/minecraft/world/level/chunk/ChunkAccess;Lnet/minecraft/world/level/levelgen/WorldGenerationContext;Lnet/minecraft/world/level/levelgen/RandomState;Lnet/minecraft/world/level/StructureManager;Lnet/minecraft/world/level/biome/BiomeManager;Lnet/minecraft/core/Registry;Lnet/minecraft/world/level/levelgen/blending/Blender;)V",
				"applyCarvers"
			},
			at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/levelgen/NoiseGeneratorSettings;surfaceRule()Lnet/minecraft/world/level/levelgen/SurfaceRules$RuleSource;"),
			require = 2)
	private SurfaceRules.RuleSource mineadd$studioGround(SurfaceRules.RuleSource original) {
		return StudioBiomes.ground(original);
	}
}
