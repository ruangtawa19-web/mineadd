package com.mineadd.entity.boss;

import com.mineadd.entity.SkillFxEntity;
import com.mineadd.entity.monster.CaveMob;
import com.mineadd.entity.monster.MobBolt;
import com.mineadd.entity.monster.MobZone;
import com.mineadd.registry.ModMonsters;
import com.mineadd.registry.ModParticles;
import com.mineadd.registry.ModParticles.Element;
import com.mineadd.showcase.Fx;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Ratu Laba-laba, bos lantai 20: mengurung ruang gerak dengan jaring dan genangan bisa, lalu menerkam. Di fase dua ia
 * bertelur, dan perutnya yang terangkat saat itu adalah titik lemahnya.
 * Angka tick mengikuti detik gerakan di java/models/spider_queen.py.
 */
public class SpiderQueen extends HydraBoss {
	private static final int SIGN = 0xB6F25A, WEB = 0xE8EBDD, VENOM = 0x9BE83C;
	private static final int REAP = 22, CROSS = 34;
	private static final int LEAP = 14, LAND = 30;
	private static final double LAND_RADIUS = 4, LEAP_HEIGHT = 5;
	private static final int SPIN = 22, SPIN_FLIGHT = 14;
	private static final double WEB_RADIUS = 2.6;
	private static final int SPRAY = 20, SPRAY_GAP = 12, SPRAY_FLIGHT = 20;
	/** Perutnya terangkat dari dan sampai tick ini. */
	private static final int OPEN = 18, SHUT = 88, BROOD = 5;
	private static final float EGG_WEAKNESS = 2;
	private static final double EGG_BREAK = 0.08;
	/** Di atas langit-langit dari HIGH sampai FALL; titik jatuhnya dikunci di DROP. */
	private static final int HIGH = 12, DROP = 44, FALL = 68;
	private static final double FALL_RADIUS = 4.5;
	private static final int TOUCH = 18;

	private final BlockState silk = Blocks.COBWEB.defaultBlockState();
	private final Skill brood, drop;
	private final List<CaveMob> children = new ArrayList<>();
	private Vec3 from = Vec3.ZERO, spot = Vec3.ZERO;
	private float before;

	public SpiderQueen(EntityType<? extends SpiderQueen> type, Level level) {
		super(type, level, new Move(12, 24, 0, 3.6, 16), new Voice(SoundEvents.SPIDER_AMBIENT, SoundEvents.SPIDER_HURT, SoundEvents.SPIDER_DEATH, 0.45f));
		skill("reap", 1, 1, 48, 0, 6, this::reap);
		skill("pounce", 1, 8, 44, 5, 24, this::pounce);
		skill("web", 1, 8, 38, 3, 26, this::web);
		skill("venom", 1, 12, 60, 2, 26, true, true, this::venom);
		brood = skill("brood", 2, 4, 100, 0, 32, false, false, this::brood);
		drop = skill("drop", 2, DROP, 88, 0, 32, this::drop);
	}

	@Override
	protected Element element() {
		return Element.SPIRIT;
	}

	@Override
	protected void attack(ServerLevel server, int tick) {
		if (tick == attack.hit()) {
			Fx.cut(server, ahead(3).add(0, 1.6, 0), Element.STEEL, 3.4, 20);
			playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.4f, 0.6f);
			strike(server, attack.max() + 1, 0.4, 1, Element.STEEL);
		}
	}

	/** Satu sapuan, lalu kedua sabit bersilang lebih jauh ke depan. */
	private void reap(ServerLevel server, int tick) {
		if (tick == 5) {
			spot = forward();
			warn(server, position().add(spot.scale(5.5)), 4, REAP - 5, SIGN);
			playSound(SoundEvents.SPIDER_AMBIENT, 2, 0.4f);
		} else if (tick == REAP) {
			slash(server, position().add(spot.scale(5.5)), 4, 1.2, 20);
			warn(server, position().add(spot.scale(7)), 4.6, CROSS - REAP, SIGN);
		} else if (tick == CROSS) {
			Vec3 at = position().add(spot.scale(7));
			slash(server, at, 4.6, 1.5, 40);
			Fx.cut(server, at.add(0, 1.6, 0), Element.STEEL, 6, 140);
			Fx.shake(server, at, 16, 0.3f, 8);
		}
	}

	private void slash(ServerLevel server, Vec3 at, double radius, double factor, double roll) {
		Fx.cut(server, at.add(0, 1.6, 0), Element.STEEL, 6, roll);
		playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 2, 0.5f);
		for (LivingEntity e : victims(at, radius)) {
			if (harm(e, factor)) {
				Fx.hit(server, e.getBoundingBox().getCenter(), Element.STEEL, 0.8);
				push(e, position(), 0.6);
			}
		}
	}

	private void pounce(ServerLevel server, int tick) {
		if (tick == 8) {
			spot = targetSpot(8);
			warn(server, spot, LAND_RADIUS, LAND - 8, SIGN);
			playSound(SoundEvents.SPIDER_AMBIENT, 2, 0.6f);
		} else if (tick == LEAP) {
			from = position();
			Fx.debris(server, from, 30, 1.6);
			playSound(SoundEvents.RAVAGER_ATTACK, 2, 0.6f);
		}
		if (tick >= LEAP && tick < LAND) {
			double a = (tick + 1 - LEAP) / (double) (LAND - LEAP);
			// Menuju titik di lengkungnya, jadi dinding tetap menahannya
			setDeltaMovement(from.lerp(spot, a).add(0, Math.sin(Math.PI * a) * LEAP_HEIGHT, 0).subtract(position()));
		} else if (tick == LAND) {
			setDeltaMovement(Vec3.ZERO);
			blast(server, spot, LAND_RADIUS, 1.6, 0.4);
			Fx.boom(server, spot, 1);
			if (phase() == 2) {
				snare(server, spot);
			}
		}
	}

	private void web(ServerLevel server, int tick) {
		int side = phase() == 2 ? 2 : 1;
		if (tick == 8) {
			spot = targetSpot(10);
			fan(side).forEach(at -> warn(server, at, WEB_RADIUS, SPIN + SPIN_FLIGHT - 8, WEB));
			playSound(SoundEvents.SPIDER_STEP, 2, 0.4f);
		} else if (tick == SPIN) {
			playSound(SoundEvents.LLAMA_SPIT, 2, 0.5f);
			for (Vec3 at : fan(side)) {
				lob(at, ahead(2).add(0, 2, 0), silk, 1.1f, SPIN_FLIGHT, ModParticles.MOTE, hit -> {
					for (LivingEntity e : victims(hit, WEB_RADIUS)) {
						harm(e, 0.8);
					}
					snare(server, hit);
				});
			}
		}
	}

	/** Titik jatuh jaring: sasaran di tengah, sisanya menutup kanan kirinya. */
	private List<Vec3> fan(int side) {
		List<Vec3> spots = new ArrayList<>();
		Vec3 way = spot.subtract(position());
		for (int i = -side; i <= side; i++) {
			spots.add(position().add(way.yRot((float) Math.toRadians(i * 32))));
		}
		return spots;
	}

	/** Bentangan jaring di lantai: melambat selama di atasnya. */
	private void snare(ServerLevel server, Vec3 at) {
		Fx.burst(server, at.add(0, 0.3, 0), ModParticles.MOTE, 24, 1.2, 0.05);
		Fx.sound(server, at, SoundEvents.WOOL_PLACE, 1.6f, 0.6f);
		MobZone.spawn(this, at, WEB_RADIUS, 120, WEB, ModParticles.MOTE, e -> e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 25, 2), this));
	}

	/** Tiga semburan; tiap semburan satu di kaki sasaran, sisanya acak di sekitarnya. */
	private void venom(ServerLevel server, int tick) {
		int beat = tick - SPRAY;
		if (beat < 0 || beat > SPRAY_GAP * 2 || beat % SPRAY_GAP != 0) {
			return;
		}
		playSound(SoundEvents.LLAMA_SPIT, 2, 0.4f);
		Vec3 center = targetSpot(8), mouth = ahead(getBbWidth() * 0.6).add(0, getBbHeight() * 0.8, 0);
		for (int i = 0; i < (phase() == 2 ? 6 : 4); i++) {
			double a = random.nextDouble() * Math.PI * 2, d = i == 0 ? 0 : 3.5 + random.nextDouble() * 4;
			Vec3 at = center.add(Math.cos(a) * d, 0, Math.sin(a) * d);
			warn(server, at, 1.8, SPRAY_FLIGHT, SIGN);
			lob(at, mouth, null, 0.45f, SPRAY_FLIGHT, ModParticles.LEAF, hit -> {
				blast(server, hit, 1.8, 0.8, 0.1);
				MobZone.spawn(this, hit, 1.8, 70, VENOM, ModParticles.LEAF, e -> e.addEffect(new MobEffectInstance(MobEffects.POISON, 50), this));
			});
		}
	}

	private interface Splash {
		void at(Vec3 hit);
	}

	/** Lemparan melengkung yang mendarat di at tepat sesudah time tick, kalau tidak ada yang menghalangi. block null = gumpalan bisa. */
	private void lob(Vec3 at, Vec3 from, BlockState block, float size, int time, ParticleOptions trail, Splash splash) {
		double gravity = 0.06;
		Vec3 way = at.subtract(from).scale(1.0 / time).add(0, gravity * (time - 1) / 2, 0);
		MobBolt bolt = block == null ? MobBolt.spit(this, from, way, VENOM, size, element(), trail) : MobBolt.hurl(this, from, way, block, size, element(), trail);
		bolt.falling(gravity).then((level, victim) -> splash.at(victim == null ? at : new Vec3(victim.getX(), at.y, victim.getZ())));
	}

	/** Anak-anaknya menetas satu per satu selama perutnya terangkat. */
	private void brood(ServerLevel server, int tick) {
		if (tick == OPEN) {
			before = getHealth();
			playSound(SoundEvents.TURTLE_LAY_EGG, 3, 0.4f);
		}
		if (tick < OPEN || tick >= SHUT) {
			return;
		}
		children.removeIf(c -> !c.isAlive());
		Vec3 belly = ahead(-getBbWidth() * 0.75);
		if (tick % 10 == 0) {
			Fx.burst(server, belly.add(0, 1.5, 0), ModParticles.LEAF, 8, 0.8, 0.05);
		}
		if ((tick - OPEN) % 20 == 10 && children.size() < BROOD) {
			hatch(server, belly);
		}
		if (before - getHealth() > getMaxHealth() * EGG_BREAK) {
			Fx.hit(server, belly.add(0, 2, 0), element(), 2.5);
			Fx.sound(server, belly, SoundEvents.TURTLE_EGG_BREAK, 3, 0.5f);
			stun();
		}
	}

	private void hatch(ServerLevel server, Vec3 at) {
		CaveMob child = ModMonsters.MOSS_SPIDER.create(server);
		if (child == null) {
			return;
		}
		// Ikut sekuat lantainya, karena ibunya sudah dikuatkan
		double grown = getAttributeBaseValue(Attributes.ATTACK_DAMAGE) / ModMonsters.SPIDER_QUEEN_DAMAGE;
		child.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(child.getAttributeBaseValue(Attributes.ATTACK_DAMAGE) * grown);
		child.moveTo(at.x, at.y + 0.5, at.z, getYRot() + 180, 0);
		child.setDeltaMovement(random.nextGaussian() * 0.2, 0.35, random.nextGaussian() * 0.2);
		child.setTarget(getTarget());
		server.addFreshEntity(child);
		children.add(child);
		Fx.burst(server, at.add(0, 0.8, 0), ModParticles.LEAF, 20, 0.5, 0.1);
		Fx.sound(server, at, SoundEvents.TURTLE_EGG_HATCH, 2, 0.6f);
	}

	public List<CaveMob> children() {
		return children;
	}

	/** Naik lewat benang, mengintai dari atas, lalu menjatuhkan diri. */
	private void drop(ServerLevel server, int tick) {
		if (tick == HIGH) {
			thread(server, position());
			Fx.debris(server, position(), 30, 1.6);
			playSound(SoundEvents.RAVAGER_ATTACK, 2, 0.7f);
		} else if (tick > HIGH + 8 && tick < DROP && tick % 6 == 0) {
			// Bayangannya mengikuti sasaran sampai titiknya dikunci
			warn(server, targetSpot(4), 2, 6, WEB);
			Fx.sound(server, targetSpot(4), SoundEvents.SPIDER_STEP, 1.5f, 0.5f);
		} else if (tick == DROP) {
			spot = targetSpot(4);
			warn(server, spot, FALL_RADIUS, FALL - DROP, SIGN);
			setPos(spot);
		} else if (tick == FALL - 6) {
			thread(server, spot);
		} else if (tick == FALL) {
			blast(server, spot, FALL_RADIUS, 2, 0.6);
			Fx.boom(server, spot, 2);
			Fx.shake(server, spot, 30, 0.6f, 14);
		}
	}

	private static void thread(ServerLevel server, Vec3 at) {
		SkillFxEntity.spawn(server, SkillFxEntity.Kind.BEAM, at.add(0, 2, 0), new Vec3(0, 1, 0), WEB, 0.12f, 24, 14);
	}

	/** Sedang di atas langit-langit: tidak bisa dipukul maupun ditabrak. */
	private boolean away() {
		return skill() == drop && actTick() > HIGH && actTick() < FALL;
	}

	@Override
	protected boolean guarded() {
		return super.guarded() || away();
	}

	@Override
	protected float weakness() {
		return skill() == brood && actTick() >= OPEN && actTick() < SHUT ? EGG_WEAKNESS : super.weakness();
	}

	/** Ia turun dari langit-langit, bukan dari lantai. */
	@Override
	protected void emerge(ServerLevel server, int tick) {
		if (tick == 8) {
			thread(server, position());
		} else if (tick == TOUCH) {
			Fx.boom(server, position(), 2);
			Fx.debris(server, position(), 60, 2);
			Fx.shock(server, position(), Element.STONE, 7);
			Fx.shake(server, position(), 40, 0.6f, 16);
		} else if (tick == 44) {
			Fx.sound(server, position(), SoundEvents.RAVAGER_ROAR, 3, 0.7f);
			Fx.shock(server, position(), element(), 10);
		}
	}

	@Override
	protected void enrage(ServerLevel server) {
		for (int i = 0; i < 6; i++) {
			double a = Math.PI * 2 * i / 6;
			snare(server, position().add(Math.cos(a) * 9, 0, Math.sin(a) * 9));
		}
	}

	/** Anak-anaknya ikut mati atau pergi bersamanya. */
	@Override
	public void remove(Entity.RemovalReason reason) {
		children.forEach(reason == RemovalReason.KILLED ? LivingEntity::kill : Entity::discard);
		super.remove(reason);
	}

	/** Modelnya naik jauh di atas badannya saat bergantung. */
	@Override
	public AABB getBoundingBoxForCulling() {
		return super.getBoundingBoxForCulling().expandTowards(0, 30, 0);
	}
}
