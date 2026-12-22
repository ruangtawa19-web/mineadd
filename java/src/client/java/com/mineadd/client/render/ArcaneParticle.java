package com.mineadd.client.render;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.core.particles.SimpleParticleType;

/** Kotak piksel ungu yang menyala dan menyusut. */
public class ArcaneParticle extends TextureSheetParticle {
	private final SpriteSet sprites;

	ArcaneParticle(ClientLevel level, double x, double y, double z, double dx, double dy, double dz, SpriteSet sprites) {
		super(level, x, y, z);
		this.sprites = sprites;
		xd = dx;
		yd = dy;
		zd = dz;
		friction = 0.86f;
		gravity = 0;
		hasPhysics = false; // tanpa cek tabrakan, jauh lebih ringan di HP
		quadSize = 0.09f + random.nextFloat() * 0.07f;
		lifetime = 12 + random.nextInt(10);
		float white = random.nextFloat() * 0.5f;
		setColor(0.72f + 0.28f * white, 0.40f + 0.6f * white, 1);
		setSpriteFromAge(sprites);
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

	public record Provider(SpriteSet sprites) implements ParticleProvider<SimpleParticleType> {
		@Override
		public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z,
				double dx, double dy, double dz) {
			return new ArcaneParticle(level, x, y, z, dx, dy, dz, sprites);
		}
	}
}
