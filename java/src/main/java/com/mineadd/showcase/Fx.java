package com.mineadd.showcase;

import com.mineadd.net.ShakePayload;
import com.mineadd.registry.ModBlocks;
import com.mineadd.registry.ModParticles;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** Pembantu efek dari sisi server: partikel, suara, guncangan. */
public final class Fx {
	/** Cahaya roh Eldwyn dan amarah Rhodan. */
	public static final ParticleOptions SPIRIT = new DustParticleOptions(new Vector3f(0.75f, 1, 0.38f), 1.3f);
	public static final ParticleOptions RAGE = new DustParticleOptions(new Vector3f(1, 0.28f, 0.12f), 1.5f);

	private Fx() {}

	public static void burst(ServerLevel level, Vec3 at, ParticleOptions type, int count, double spread, double speed) {
		level.sendParticles(type, at.x, at.y, at.z, count, spread, spread, spread, speed);
	}

	public static void arcane(ServerLevel level, Vec3 at, int count, double spread, double speed) {
		burst(level, at, ModParticles.ARCANE, count, spread, speed);
	}

	/** Pecahan lantai yang terlempar. */
	public static void debris(ServerLevel level, Vec3 at, int count, double spread) {
		level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ModBlocks.WARDEN_BRICKS.defaultBlockState()),
				at.x, at.y + 0.2, at.z, count, spread, 0.1, spread, 0.2);
	}

	/** Kepulan saat Lio atau klonnya muncul dan lenyap. */
	public static void shadow(ServerLevel level, Vec3 at, int count) {
		burst(level, at, ParticleTypes.LARGE_SMOKE, count, 0.3, 0.02);
		arcane(level, at, count, 0.35, 0.08);
	}

	public static void line(ServerLevel level, Vec3 from, Vec3 to) {
		Vec3 delta = to.subtract(from);
		int steps = Math.max(1, (int) (delta.length() / 0.35));
		for (int i = 0; i <= steps; i++) {
			Vec3 p = from.add(delta.scale((double) i / steps));
			level.sendParticles(ModParticles.ARCANE, p.x, p.y, p.z, 1, 0.03, 0.03, 0.03, 0);
		}
	}

	public static void ring(ServerLevel level, Vec3 center, double radius, int points, ParticleOptions type) {
		for (int i = 0; i < points; i++) {
			double a = Math.PI * 2 * i / points;
			level.sendParticles(type, center.x + Math.cos(a) * radius, center.y, center.z + Math.sin(a) * radius,
					1, 0, 0, 0, 0);
		}
	}

	public static void sound(ServerLevel level, Vec3 at, SoundEvent sound, float volume, float pitch) {
		level.playSound(null, at.x, at.y, at.z, sound, SoundSource.HOSTILE, volume, pitch);
	}

	public static void shake(ServerLevel level, Vec3 center, double range, float strength, int ticks) {
		for (ServerPlayer p : level.players()) {
			if (p.distanceToSqr(center) < range * range && ServerPlayNetworking.canSend(p, ShakePayload.TYPE)) {
				ServerPlayNetworking.send(p, new ShakePayload(strength, ticks));
			}
		}
	}
}
