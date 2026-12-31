package com.mineadd.showcase;

import com.mineadd.Balance;
import com.mineadd.entity.ArcaneFxEntity;
import com.mineadd.entity.ArcaneFxEntity.Kind;
import com.mineadd.entity.EldwynEntity;
import com.mineadd.entity.GuardianEntity;
import com.mineadd.registry.ModEntities;
import com.mineadd.registry.ModParticles.Element;
import com.mineadd.registry.ModParticles;
import com.mineadd.registry.ModSounds;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Ultimate Eldwyn, "Gerbang Penjaga": gerbang batu naik dari lantai, golem roh keluar menghantam, lalu tetap bertarung 20 detik. */
public final class EldwynGuardianGate {
	public static final int LENGTH = 146;
	/** Golem butuh 24 tick untuk berjalan keluar, dan kepalannya jatuh 52 tick setelah muncul (java/models/guardian.py). */
	private static final int THUD = 18, EMERGE = 68, WALK = 24, IMPACT = EMERGE + 52;
	private static final double GATE_DISTANCE = 7, STAND = 3.6;

	private EldwynGuardianGate() {}

	public static boolean cast(ServerLevel level, EldwynEntity caster, LivingEntity target) {
		Stage stage = Stage.open(level, caster, target);
		if (stage == null) {
			return false;
		}
		Vec3 home = caster.position(), ground = stage.ground;
		stage.at(THUD, () -> {
			ArcaneFxEntity.spawn(level, Kind.SPIRIT_CIRCLE, home.add(0, 0.05, 0), 2.4f, 34);
			Fx.sound(level, home, SoundEvents.DEEPSLATE.breakSound().orElseThrow().value(), 3, 0.5f);
			Fx.sound(level, home, SoundEvents.BELL_RESONATE, 2, 0.8f);
			Fx.shake(level, home, 48, 0.3f, 8);
		});
		for (int t = THUD; t < Stage.CUT; t += 2) {
			stage.at(t, () -> Fx.burst(level, home.add(0, 0.9, 0), ModParticles.SPIRIT, 4, 0.7, 0.02));
		}

		Vec3 away = gateSide(stage), gate = ground.add(away.scale(GATE_DISTANCE)), toTarget = away.scale(-1);
		stage.at(Stage.CUT, () -> {
			ArcaneFxEntity.spawn(level, Kind.SPIRIT_CIRCLE, gate.add(0, 0.05, 0), 4.5f, LENGTH - Stage.CUT - 8);
			ArcaneFxEntity.spawn(level, Kind.GATE, gate, 1, LENGTH - Stage.CUT - 4, yaw(toTarget));
			Fx.sound(level, gate, SoundEvents.WARDEN_EMERGE, 2, 0.8f);
			Fx.shake(level, gate, 48, 0.35f, ArcaneFxEntity.GATE_RISE_TICKS);
		});
		for (int t = Stage.CUT; t < Stage.CUT + ArcaneFxEntity.GATE_RISE_TICKS; t += 3) {
			stage.at(t, () -> Fx.debris(level, gate, 24, 1.8));
		}
		stage.at(Stage.CUT + ArcaneFxEntity.GATE_OPEN_TICK, () -> {
			Fx.sound(level, gate, SoundEvents.IRON_DOOR_OPEN, 3, 0.4f);
			Fx.sound(level, gate, SoundEvents.PORTAL_TRIGGER, 0.6f, 1.4f);
		});

		GuardianEntity guardian = new GuardianEntity(ModEntities.GUARDIAN, level);
		stage.at(EMERGE, () -> {
			caster.entityTags().forEach(guardian::addTag); // ikut dibersihkan bersama dungeon
			float yaw = yaw(toTarget);
			guardian.snapTo(gate.x, gate.y, gate.z, yaw, 0);
			guardian.setYBodyRot(yaw);
			guardian.setYHeadRot(yaw);
			level.addFreshEntity(guardian);
			guardian.playUltimate();
		});
		for (int i = 1; i <= WALK; i++) {
			Vec3 spot = gate.add(toTarget.scale((GATE_DISTANCE - STAND) * i / WALK));
			boolean step = i % 8 == 0;
			stage.at(EMERGE + i, () -> {
				guardian.setPos(spot);
				if (step) {
					Fx.sound(level, spot, SoundEvents.RAVAGER_STEP, 3, 0.5f);
					Fx.debris(level, spot, 16, 0.8);
					Fx.shake(level, spot, 48, 0.3f, 5);
				}
			});
		}
		stage.at(EMERGE + 29, () -> {
			Fx.sound(level, ground, SoundEvents.RAVAGER_ROAR, 3, 0.5f);
			Fx.burst(level, guardian.position().add(0, 2, 0), ModParticles.LEAF, 30, 1.2, 0.1);
		});
		stage.at(IMPACT, () -> {
			ArcaneFxEntity.spawn(level, Kind.SPIRIT_BLAST, ground, 7, 16);
			for (int i = 0; i < 10; i++) {
				double angle = Math.PI * 2 * i / 10;
				ArcaneFxEntity.spawn(level, Kind.SPIKE, ground.add(Math.cos(angle) * 3.6, 0, Math.sin(angle) * 3.6), 0.45f + i % 3 * 0.12f, 16);
			}
			Fx.debris(level, ground, 80, 2);
			Fx.hit(level, ground.add(0, 2, 0), Element.SPIRIT, 4.5);
			Fx.shock(level, ground, Element.SPIRIT, Balance.GATE_RADIUS);
			Fx.burst(level, ground.add(0, 1, 0), ModParticles.LEAF, 60, 1.8, 0.25);
			Fx.burst(level, ground.add(0, 1, 0), ModParticles.SPIRIT, 50, 1.8, 0.2);
			Fx.sound(level, ground, ModSounds.BOOM, 3, 0.5f);
			Fx.sound(level, ground, ModSounds.blast(Element.SPIRIT), 3, 0.5f);
			Fx.shake(level, ground, 48, 0.9f, 24);
			stage.hit(ground, Balance.GATE_RADIUS, Balance.GATE_DAMAGE);
		});
		stage.lookOffset = away.scale(2.4); // golem dan gerbangnya ikut di tengah layar
		return stage.play("guardian_gate", LENGTH, IMPACT, 0xE4FFB0, 0.8, 1.2);
	}

	/** Gerbang berdiri di samping sasaran, atau di sisi lain yang masih lega. */
	private static Vec3 gateSide(Stage stage) {
		Vec3 from = stage.ground.add(0, 1.5, 0), side = new Vec3(-stage.facing.z, 0, stage.facing.x), best = side;
		double room = 0;
		for (Vec3 way : new Vec3[] {side, side.scale(-1), stage.facing, stage.facing.scale(-1)}) {
			HitResult hit = stage.level.clip(new ClipContext(from, from.add(way.scale(GATE_DISTANCE + 2)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, stage.target));
			if (hit.getType() == HitResult.Type.MISS) {
				return way;
			}
			double distance = hit.getLocation().distanceTo(from);
			if (distance > room) {
				room = distance;
				best = way;
			}
		}
		return best;
	}

	private static float yaw(Vec3 direction) {
		return (float) Math.toDegrees(Math.atan2(-direction.x, direction.z));
	}
}
