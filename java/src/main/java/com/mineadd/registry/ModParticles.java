package com.mineadd.registry;

import com.mineadd.Mineadd;
import net.fabricmc.fabric.api.particle.v1.FabricParticleTypes;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;

public final class ModParticles {
	/** true = tetap tampil dari jauh dan saat setelan partikel "Minimal". */
	public static final SimpleParticleType ARCANE = FabricParticleTypes.simple(true);

	private ModParticles() {}

	public static void register() {
		Registry.register(BuiltInRegistries.PARTICLE_TYPE, Mineadd.id("arcane"), ARCANE);
	}
}
