package com.mineadd.entity.monster;

import com.mineadd.registry.ModParticles.Element;
import com.mineadd.showcase.Fx;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

/** Creeper gua: menanduk dulu, lalu mengembung dan meledak. Bloknya tidak rusak; yang tertinggal genangan. */
abstract class Boomer extends CaveMob {
	private static final Voice VOICE = new Voice(null, SoundEvents.CREEPER_HURT, SoundEvents.CREEPER_DEATH, 0.8f);
	protected static final double RADIUS = 3.6;
	private final Element element;
	private final int color;

	Boomer(EntityType<? extends Boomer> type, Level level, Element element, int color) {
		super(type, level, new Move(9, 18, 0, 1, 16), new Move(30, 32, 0, 2.2, 0), VOICE);
		this.element = element;
		this.color = color;
	}

	/** Genangan yang ditinggalkannya. */
	protected abstract void leave(ServerLevel server);

	protected void afflict(LivingEntity e) {}

	@Override
	protected void special(ServerLevel server, int tick) {
		if (tick == 0) {
			warn(server, position(), RADIUS, special.hit(), color);
			Fx.sound(server, position(), SoundEvents.CREEPER_PRIMED, 1.2f, 0.7f);
		} else if (tick == special.hit()) {
			Fx.shock(server, position(), element, RADIUS);
			Fx.hit(server, getBoundingBox().getCenter(), element, 2);
			Fx.debris(server, position(), 20, 1);
			Fx.boom(server, position(), 0.6f);
			for (LivingEntity e : victims(position(), RADIUS)) {
				if (hasLineOfSight(e) && harm(e, 2)) {
					push(e, position(), 1);
					afflict(e);
				}
			}
			leave(server);
			discard();
		}
	}
}
