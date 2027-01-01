package com.mineadd.client.render;

import com.mineadd.registry.SkillParticleOptions;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.renderer.LightTexture;

/** Butiran skill dari Studio: gambarnya putih, jadi warna, ukuran, dan jatuhnya bebas. */
public class SkillParticle extends TextureSheetParticle {
	private final SpriteSet sprites;

	private SkillParticle(ClientLevel level, double x, double y, double z, double dx, double dy, double dz,
			SkillParticleOptions options, SpriteSet sprites) {
		super(level, x, y, z);
		this.sprites = sprites;
		xd = dx;
		yd = dy;
		zd = dz;
		friction = 0.86f;
		gravity = options.gravity();
		hasPhysics = false; // tanpa cek tabrakan, jauh lebih ringan di HP
		quadSize = (0.13f + random.nextFloat() * 0.08f) * options.scale();
		lifetime = 12 + random.nextInt(10);
		// Sebagian butiran lebih terang supaya tidak terlihat satu warna rata.
		float white = random.nextFloat() * 0.45f;
		int c = options.color();
		setColor(mix(c >> 16, white), mix(c >> 8, white), mix(c, white));
		setSpriteFromAge(sprites);
	}

	private static float mix(int channel, float white) {
		float v = (channel & 255) / 255f;
		return v + (1 - v) * white;
	}

	@Override
	public void tick() {
		super.tick();
		if (!removed) {
			setSpriteFromAge(sprites);
		}
	}

	@Override
	protected int getLightColor(float partial) {
		return LightTexture.FULL_BRIGHT;
	}

	@Override
	public ParticleRenderType getRenderType() {
		return ParticleRenderType.PARTICLE_SHEET_OPAQUE;
	}

	public record Provider(SpriteSet sprites) implements ParticleProvider<SkillParticleOptions> {
		@Override
		public Particle createParticle(SkillParticleOptions options, ClientLevel level, double x, double y, double z,
				double dx, double dy, double dz) {
			return new SkillParticle(level, x, y, z, dx, dy, dz, options, sprites);
		}
	}
}
