package com.mineadd.entity.monster;

import com.mineadd.entity.SkillFxEntity;
import com.mineadd.registry.ModEntities;
import com.mineadd.showcase.Fx;
import java.util.function.Consumer;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Genangan berbahaya yang tertinggal di lantai: awan racun, lava, debu. Tetap ada walau pembuatnya sudah mati. */
public final class MobZone extends SkillFxEntity {
	private static final int INTERVAL = 10;

	private final CaveMob owner;
	private final double radius;
	private final ParticleOptions particle;
	private final Consumer<LivingEntity> effect;

	private MobZone(CaveMob owner, double radius, ParticleOptions particle, Consumer<LivingEntity> effect) {
		super(ModEntities.SKILL_FX, owner.level());
		this.owner = owner;
		this.radius = radius;
		this.particle = particle;
		this.effect = effect;
	}

	public static void spawn(CaveMob owner, Vec3 at, double radius, int life, int color, ParticleOptions particle, Consumer<LivingEntity> effect) {
		new MobZone(owner, radius, particle, effect).appear(Kind.CIRCLE, at.add(0, 0.08, 0), Vec3.ZERO, color, (float) radius, 1, life);
	}

	@Override
	public void tick() {
		super.tick();
		if (isRemoved() || !(level() instanceof ServerLevel server)) {
			return;
		}
		if (tickCount % 2 == 0) {
			server.sendParticles(particle, getX(), getY() + 0.3, getZ(), 2, radius * 0.45, 0.25, radius * 0.45, 0.01);
		}
		if (tickCount % INTERVAL == 0) {
			owner.victims(position(), radius).stream().filter(e -> Math.abs(e.getY() - getY()) < 1.5).forEach(effect);
		}
	}
}
