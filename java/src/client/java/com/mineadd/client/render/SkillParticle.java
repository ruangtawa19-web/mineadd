package com.mineadd.client.render;

import com.mineadd.registry.SkillParticleOptions;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SpriteSet;

/** Butiran skill dari Studio: sama dengan {@link ArcaneParticle}, tapi warna, ukuran, dan jatuhnya bebas. */
public class SkillParticle extends ArcaneParticle {
	private SkillParticle(ClientLevel level, double x, double y, double z, double dx, double dy, double dz,
			SkillParticleOptions options, SpriteSet sprites) {
		super(level, x, y, z, dx, dy, dz, sprites);
		gravity = options.gravity();
		quadSize *= options.scale();
		// Sebagian butiran lebih terang supaya tidak terlihat satu warna rata.
		float white = random.nextFloat() * 0.45f;
		int c = options.color();
		setColor(mix(c >> 16, white), mix(c >> 8, white), mix(c, white));
	}

	private static float mix(int channel, float white) {
		float v = (channel & 255) / 255f;
		return v + (1 - v) * white;
	}

	public record Provider(SpriteSet sprites) implements ParticleProvider<SkillParticleOptions> {
		@Override
		public Particle createParticle(SkillParticleOptions options, ClientLevel level, double x, double y, double z,
				double dx, double dy, double dz) {
			return new SkillParticle(level, x, y, z, dx, dy, dz, options, sprites);
		}
	}
}
