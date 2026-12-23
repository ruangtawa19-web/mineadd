package com.mineadd.registry;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * Kotak piksel dengan warna bebas, dipakai semua skill dari Studio.
 *
 * @param color 0xRRGGBB
 * @param gravity positif = jatuh, negatif = naik
 */
public record SkillParticleOptions(int color, float scale, float gravity) implements ParticleOptions {
	public static final MapCodec<SkillParticleOptions> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
			Codec.INT.fieldOf("color").forGetter(SkillParticleOptions::color),
			Codec.FLOAT.optionalFieldOf("scale", 1f).forGetter(SkillParticleOptions::scale),
			Codec.FLOAT.optionalFieldOf("gravity", 0f).forGetter(SkillParticleOptions::gravity))
			.apply(i, SkillParticleOptions::new));
	public static final StreamCodec<RegistryFriendlyByteBuf, SkillParticleOptions> STREAM_CODEC = StreamCodec.composite(
			ByteBufCodecs.INT, SkillParticleOptions::color,
			ByteBufCodecs.FLOAT, SkillParticleOptions::scale,
			ByteBufCodecs.FLOAT, SkillParticleOptions::gravity,
			SkillParticleOptions::new);

	@Override
	public ParticleType<?> getType() {
		return ModParticles.SKILL;
	}
}
