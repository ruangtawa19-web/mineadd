package com.mineadd.registry;

import com.mineadd.Mineadd;
import net.fabricmc.fabric.api.particle.v1.FabricParticleTypes;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;

public final class ModParticles {
	/** true = tetap tampil dari jauh dan saat setelan partikel "Minimal". */
	public static final SimpleParticleType ARCANE = FabricParticleTypes.simple(true);

	public static final ParticleType<SkillParticleOptions> SKILL =
			FabricParticleTypes.complex(true, SkillParticleOptions.CODEC, SkillParticleOptions.STREAM_CODEC);

	private ModParticles() {}

	public static void register() {
		Registry.register(BuiltInRegistries.PARTICLE_TYPE, Mineadd.id("arcane"), ARCANE);
		Registry.register(BuiltInRegistries.PARTICLE_TYPE, Mineadd.id("skill"), SKILL);
	}
}
