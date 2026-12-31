package com.mineadd.entity.boss;

import com.mineadd.entity.SkillFxEntity;
import com.mineadd.registry.ModBlocks;
import com.mineadd.registry.ModParticles;
import com.mineadd.registry.ModParticles.Element;
import com.mineadd.showcase.Fx;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Kepala Hydra, penjaga lantai 99: satu leher yang menembus lantai. Ia tidak berjalan, hanya menyelam dan menyembul di tempat
 * lain. Di fase dua tumbuh kepala kedua; nyawanya satu, jadi memukul yang mana saja sama.
 * Angka tick mengikuti detik gerakan di java/models/hydra_head.py.
 */
public class HydraHead extends HydraBoss {
	private static final int SIGN = 0xDC5AFF;
	private static final int BITE = 22, STUCK_END = 48;
	private static final double BITE_LENGTH = 14, BITE_WIDTH = 1.9;
	private static final int SWEEP = 20, SWEEP_END = 36;
	private static final double SWEEP_REACH = 12, SWEEP_ANGLE = 100;
	private static final int BREATHE = 24, BREATHE_END = 48, FESTER = 16;
	private static final double BREATH_NEAR = 4, BREATH_FAR = 24;
	private static final int UNDER = 16, MARK = 18, RISE = 40;
	private static final double RISE_RADIUS = 4;
	private static final int DIG = 20, DIG_END = 72, SPROUT = 14;
	private static final int CURL = 12, HEALED = 80;
	private static final double WOUND = 0.03, REGROWTH = 0.06;
	private static final float STUCK_WEAKNESS = 1.5f, CURL_WEAKNESS = 1.5f;
	/** Kepala kedua lebih lemah, karena ia menyerang bersamaan dengan yang pertama. */
	private static final double TWIN_DAMAGE = 0.6;

	/** Tempat yang akan meledak pada tick itu. */
	private record Burst(Vec3 at, int tick, double radius, double factor) {}

	private final BlockState stone = ModBlocks.HYDRA_ROCK.defaultBlockState(), shine = ModBlocks.HYDRA_GLOW.defaultBlockState();
	private final Skill bite, burrow, regrow;
	private final List<Burst> bursts = new ArrayList<>();
	private final List<LivingEntity> struck = new ArrayList<>();
	private HydraHead owner, twin;
	private Vec3 spot = Vec3.ZERO;
	private float before;

	public HydraHead(EntityType<? extends HydraHead> type, Level level) {
		super(type, level, new Move(12, 26, 0, 7, 12), new Voice(SoundEvents.ENDER_DRAGON_AMBIENT, SoundEvents.ENDER_DRAGON_HURT, SoundEvents.ENDER_DRAGON_DEATH, 0.7f));
		bite = skill("bite", 1, 3, 60, 3, 13, this::bite);
		skill("sweep", 1, 4, 52, 0, 10, true, true, this::sweep);
		skill("breath", 1, 8, 64, 5, 22, this::breath);
		burrow = skill("burrow", 1, 12, 64, 6, 48, this::burrow);
		skill("brood", 2, 8, 100, 0, 26, true, true, this::brood);
		regrow = skill("regrow", 2, 4, 100, 0, 40, false, false, this::regrow);
	}

	@Override
	protected Element element() {
		return Element.ARCANE;
	}

	@Override
	protected void attack(ServerLevel server, int tick) {
		if (tick == attack.hit()) {
			playSound(SoundEvents.EVOKER_FANGS_ATTACK, 3, 0.4f);
			Fx.hit(server, ahead(8).add(0, 1.2, 0), Element.STEEL, 1.4);
			strike(server, attack.max() + 2, 0.8, 1, Element.STEEL);
		}
	}

	/** Terkaman lurus sepanjang lehernya. Kalau sudah lewat, kepalanya tertancap sebentar. */
	private void bite(ServerLevel server, int tick) {
		if (tick == 4) {
			spot = forward();
			SkillFxEntity.spawn(server, SkillFxEntity.Kind.BEAM, position().add(0, 0.15, 0), spot, SIGN, 0.2f, (float) BITE_LENGTH, BITE - 4);
			for (double d = 4; d <= BITE_LENGTH; d += 3) {
				warn(server, position().add(spot.scale(d)), BITE_WIDTH, BITE - 4, SIGN);
			}
			playSound(SoundEvents.ENDER_DRAGON_GROWL, 2, 1.2f);
		} else if (tick == BITE) {
			Vec3 tip = position().add(spot.scale(BITE_LENGTH - 1));
			playSound(SoundEvents.EVOKER_FANGS_ATTACK, 4, 0.3f);
			Fx.boom(server, tip, 1);
			Fx.debris(server, tip, 40, 1.4);
			Fx.shake(server, tip, 26, 0.6f, 10);
			for (LivingEntity e : along(position(), spot, BITE_LENGTH, BITE_WIDTH)) {
				if (harm(e, 1.9)) {
					Fx.hit(server, e.getBoundingBox().getCenter(), Element.STEEL, 1.6);
					push(e, position(), 1);
				}
			}
		}
	}

	/** Lehernya menyapu setengah lingkaran di depan, terlalu tebal untuk dilompati: mundur, atau lari ke belakangnya. */
	private void sweep(ServerLevel server, int tick) {
		if (tick == 5) {
			struck.clear();
			spot = forward();
			warn(server, position(), SWEEP_REACH, SWEEP - 5, SIGN);
			playSound(SoundEvents.ENDER_DRAGON_GROWL, 2, 0.8f);
		}
		if (tick < SWEEP || tick > SWEEP_END) {
			return;
		}
		double angle = SWEEP_ANGLE - 2 * SWEEP_ANGLE * (tick - SWEEP) / (SWEEP_END - SWEEP);
		Vec3 way = spot.yRot((float) Math.toRadians(angle));
		for (double d = 4; d <= SWEEP_REACH; d += 4) {
			Fx.debris(server, position().add(way.scale(d)), 6, 0.6);
		}
		if (tick % 4 == 0) {
			playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 3, 0.3f);
		}
		for (LivingEntity e : along(position(), way, SWEEP_REACH, 1.8)) {
			if (!struck.contains(e) && e.getY() < getY() + 3 && harm(e, 1.5)) {
				struck.add(e);
				push(e, position(), 2);
			}
		}
	}

	/** Semburan yang merambat dari dekat ke jauh; jejaknya meledak sesaat kemudian. */
	private void breath(ServerLevel server, int tick) {
		if (tick == 8) {
			bursts.clear();
			struck.clear();
			spot = forward();
			SkillFxEntity.spawn(server, SkillFxEntity.Kind.BEAM, position().add(0, 0.15, 0), spot, SIGN, 0.2f, (float) BREATH_FAR, BREATHE - 8);
			playSound(SoundEvents.WARDEN_SONIC_CHARGE, 3, 0.6f);
		}
		if (tick >= BREATHE && tick <= BREATHE_END) {
			double d = BREATH_NEAR + (BREATH_FAR - BREATH_NEAR) * (tick - BREATHE) / (BREATHE_END - BREATHE);
			Vec3 at = position().add(spot.scale(d)), mouth = position().add(spot.scale(3)).add(0, 7, 0), way = at.subtract(mouth);
			if (tick % 2 == 0) {
				SkillFxEntity.spawn(server, SkillFxEntity.Kind.BEAM, mouth, way.normalize(), SIGN, 0.6f, (float) way.length(), 3);
				Fx.arcane(server, at.add(0, 0.4, 0), 8, 0.6, 0.1);
			}
			if (tick % 5 == 0) {
				Fx.sound(server, at, SoundEvents.DRAGON_FIREBALL_EXPLODE, 1.4f, 1.2f);
			}
			if (tick % 3 == 0) {
				plant(server, at, tick, tick + FESTER, 2, 0.9);
			}
			for (LivingEntity e : victims(at, 1.6)) {
				if (!struck.contains(e) && harm(e, 1.4)) {
					struck.add(e);
				}
			}
		}
		burst(server, tick);
	}

	/** Menyelam, lalu menyembul tepat di bawah sasarannya. Tak tersentuh selama di bawah. */
	private void burrow(ServerLevel server, int tick) {
		if (tick == UNDER) {
			Fx.debris(server, position(), 80, 2.4);
			Fx.boom(server, position(), 1);
			playSound(SoundEvents.WARDEN_DIG, 3, 0.6f);
		} else if (tick == MARK) {
			Vec3 to = targetSpot(10);
			if (level().noCollision(this, getBoundingBox().move(to.subtract(position())).deflate(0.6))) {
				setPos(to);
			}
			spot = position();
			warn(server, spot, RISE_RADIUS, RISE - MARK, SIGN);
		} else if (tick > MARK && tick < RISE && tick % 3 == 0) {
			Fx.debris(server, spot, 16, 1.6);
			Fx.sound(server, spot, SoundEvents.DEEPSLATE.breakSound().orElseThrow().value(), 2, 0.5f);
		} else if (tick == RISE) {
			blast(server, spot, RISE_RADIUS, 2, 1);
			Fx.boom(server, spot, 2);
			Fx.shake(server, spot, 36, 0.8f, 16);
			thorns(server, spot, RISE_RADIUS, 14, 0.5f, 2.4f, stone, shine);
			playSound(SoundEvents.ENDER_DRAGON_GROWL, 4, 0.7f);
		}
	}

	/** Leher-leher kecil menembus lantai dalam dua lengan spiral, dan satu lagi selalu mengejar sasaran. */
	private void brood(ServerLevel server, int tick) {
		if (tick == 8) {
			bursts.clear();
		} else if (tick == DIG) {
			Fx.shake(server, position(), 36, 0.4f, DIG_END - DIG);
			playSound(SoundEvents.WARDEN_DIG, 4, 0.5f);
		}
		if (tick >= DIG && tick < DIG_END) {
			int k = (tick - DIG) / 3;
			if ((tick - DIG) % 3 == 0) {
				for (int arm = 0; arm < 2; arm++) {
					double a = k * 0.8 + arm * Math.PI, r = 4 + k * 0.6;
					plant(server, position().add(Math.cos(a) * r, 0, Math.sin(a) * r), tick, tick + SPROUT, 1.7, 0.5);
				}
			}
			if ((tick - DIG) % 12 == 0) {
				plant(server, targetSpot(8), tick, tick + SPROUT, 2, 0.5);
			}
		}
		burst(server, tick);
	}

	private void plant(ServerLevel server, Vec3 at, int now, int tick, double radius, double factor) {
		bursts.add(new Burst(at, tick, radius, factor));
		warn(server, at, radius, tick - now, SIGN);
	}

	private void burst(ServerLevel server, int tick) {
		for (Burst b : bursts) {
			if (b.tick == tick) {
				blast(server, b.at, b.radius, b.factor, 0.4);
				SkillFxEntity.thorn(server, stone, b.at, 0.8f, 4 + random.nextFloat() * 1.5f, 14);
				SkillFxEntity.thorn(server, shine, b.at, 0.4f, 5.5f, 14);
			}
		}
	}

	/** Lukanya menutup, kecuali lehernya dipukul cukup keras sebelum selesai. */
	private void regrow(ServerLevel server, int tick) {
		if (tick == CURL) {
			before = getHealth();
			playSound(SoundEvents.BEACON_ACTIVATE, 4, 0.4f);
		} else if (tick > CURL && tick < HEALED) {
			if (tick % 5 == 0) {
				Fx.ring(server, position().add(0, 0.4 + tick * 0.06, 0), 3.4, 20, ModParticles.HEART);
				Fx.arcane(server, position().add(0, 4, 0), 12, 1.8, 0.05);
			}
			if (before - getHealth() > getMaxHealth() * WOUND) {
				Fx.hit(server, position().add(0, 5, 0), element(), 3);
				playSound(SoundEvents.ENDER_DRAGON_HURT, 4, 0.6f);
				stun();
			}
		} else if (tick == HEALED) {
			heal((float) (getMaxHealth() * REGROWTH));
			Fx.shock(server, position(), element(), 8);
			playSound(SoundEvents.TOTEM_USE, 2, 0.5f);
		}
	}

	/** Kepala kedua tumbuh di sisi lain sasaran. */
	@Override
	protected void enrage(ServerLevel server) {
		thorns(server, position(), 6, 20, 0.6f, 3, stone, shine);
		if (isEcho()) {
			return;
		}
		Vec3 center = targetSpot(8), out = center.subtract(position()).multiply(1, 0, 1).normalize();
		for (int i = 0; i < 8 && twin == null; i++) {
			// 0, 45, -45, 90, ... derajat dari sisi seberang
			Vec3 at = center.add(out.yRot((float) Math.toRadians(45 * ((i + 1) / 2) * (i % 2 == 0 ? 1 : -1))).scale(10));
			if (level().noCollision(this, getBoundingBox().move(at.subtract(position())).deflate(0.6))) {
				grow(server, at, center);
			}
		}
	}

	private void grow(ServerLevel server, Vec3 at, Vec3 center) {
		HydraHead head = (HydraHead) getType().create(server, net.minecraft.world.entity.EntitySpawnReason.EVENT);
		if (head == null) {
			return;
		}
		head.owner = this;
		head.xpReward = 0;
		head.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(getAttributeBaseValue(Attributes.ATTACK_DAMAGE) * TWIN_DAMAGE);
		head.snapTo(at.x, at.y, at.z, 0, 0);
		head.face(center);
		head.setTarget(getTarget());
		server.addFreshEntity(head);
		head.awaken(at, 64, 1);
		twin = head;
	}

	public HydraHead twin() {
		return twin;
	}

	@Override
	protected boolean isEcho() {
		return owner != null;
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
		if (owner == null || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
			return super.hurtServer(level, source, amount);
		}
		return !guarded() && owner.hurtOrSimulate(source, amount * weakness());
	}

	@Override
	protected boolean shouldDropLoot(ServerLevel level) {
		return owner == null && super.shouldDropLoot(level);
	}

	/** Kedua leher rebah bersama. */
	@Override
	public void die(DamageSource source) {
		super.die(source);
		if (twin != null && twin.isAlive()) {
			twin.kill((ServerLevel) level());
		}
	}

	@Override
	public void remove(Entity.RemovalReason reason) {
		if (twin != null) {
			twin.discard();
		}
		super.remove(reason);
	}

	@Override
	protected boolean guarded() {
		return super.guarded() || skill() == burrow && actTick() >= UNDER && actTick() < RISE;
	}

	@Override
	protected float weakness() {
		Skill s = skill();
		return s == bite && actTick() > BITE && actTick() < STUCK_END ? STUCK_WEAKNESS : s == regrow && actTick() >= CURL && actTick() < HEALED ? CURL_WEAKNESS : super.weakness();
	}

	/** Lehernya menjangkau jauh dari kotaknya. */
	@Override
	public AABB drawnBox(AABB body) {
		return super.drawnBox(body).inflate(16, 6, 16);
	}
}
