package com.mineadd.magic;

import com.mineadd.Balance;
import com.mineadd.entity.ArcaneFxEntity;
import com.mineadd.entity.ArcaneFxEntity.Kind;
import com.mineadd.entity.CompanionEntity;
import com.mineadd.entity.GravewardenEntity;
import com.mineadd.item.BeginnerWandItem;
import com.mineadd.net.HitPayload;
import com.mineadd.registry.ModParticles;
import com.mineadd.registry.ModParticles.Element;
import com.mineadd.registry.ModSounds;
import com.mineadd.showcase.Fx;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Sembilan skill kombo, satu untuk tiap elemen. Biayanya di {@link Skill}, angkanya di {@link Balance}. */
public final class Spells {
	private Spells() {}

	/** @return false kalau tidak jadi, tanpa biaya */
	static boolean cast(ServerLevel level, ServerPlayer player, Skill skill) {
		List<LivingEntity> near = skill == Skill.STORM ? targets(level, player) : List.of();
		if (skill == Skill.STORM && near.isEmpty()) {
			player.sendOverlayMessage(Component.translatable("mineadd.skill.no_target"));
			return false;
		}
		if (!Vitals.of(player).spend(player, skill)) {
			return false;
		}
		switch (skill) {
			case METEOR -> meteor(level, player);
			case ICE -> ice(level, player);
			case WARD -> ward(level, player);
			case MEND -> mend(level, player);
			case STORM -> storm(level, player, near);
			case VOID -> hollow(level, player);
			case GALE -> gale(level, player);
			case QUAKE -> quake(level, player);
			case COMET -> comet(level, player);
			default -> throw new IllegalArgumentException(skill.name());
		}
		Fx.cast(level, player, BeginnerWandItem.tip(player), switch (skill) {
			case METEOR -> Element.FIRE;
			case ICE -> Element.FROST;
			case MEND -> Element.HOLY;
			case STORM -> Element.STORM;
			case VOID -> Element.SHADOW;
			case GALE -> Element.WIND;
			case QUAKE -> Element.STONE;
			default -> Element.ARCANE;
		}, skill != Skill.WARD && skill != Skill.MEND && skill != Skill.STORM);
		HitPayload.send(player, HitPayload.SKILL);
		return true;
	}

	/** Meteor Api: bola api kecil menggantung sebentar, lalu jatuh dan membakar. */
	private static void meteor(ServerLevel level, ServerPlayer player) {
		Vec3 at = aim(level, player);
		int fall = 20;
		ArcaneFxEntity.spawn(level, Kind.FIRE_CIRCLE, at.add(0, 0.06, 0), (float) Balance.METEOR_RADIUS * 0.8f, fall + 4);
		ArcaneFxEntity.spawn(level, Kind.SUN, at, 1.1f, fall);
		ArcaneFxEntity.sigil(level, Kind.SIGIL_SKY, Element.FIRE, at.add(0, ArcaneFxEntity.SUN_HEIGHT + 1.5, 0), 2.6f, fall + 4);
		for (int t = 2; t < fall; t += 3) {
			Later.run(level, t, () -> Fx.burst(level, at.add(0, 0.3, 0), ModParticles.EMBER, 5, 1.4, 0.04));
		}
		Later.run(level, fall - ArcaneFxEntity.SUN_FALL_TICKS, () -> Fx.sound(level, at, ModSounds.FALL, 1.4f, 1));
		Later.run(level, fall, () -> {
			ArcaneFxEntity.spawn(level, Kind.FIRE_BLAST, at, (float) Balance.METEOR_RADIUS, 13);
			Fx.hit(level, at.add(0, 1.2, 0), Element.FIRE, 3);
			Fx.shock(level, at, Element.FIRE, Balance.METEOR_RADIUS);
			Fx.burst(level, at.add(0, 0.6, 0), ModParticles.CINDER, 26, 1, 0.1);
			Fx.debris(level, at, 16, 0.8);
			Fx.boom(level, at, 1.3f);
			area(level, player, Element.FIRE, at, Balance.METEOR_RADIUS, Balance.METEOR_DAMAGE, e -> e.igniteForSeconds(4));
		});
	}

	/** Barisan Es: duri es tumbuh lurus ke depan mengikuti lantai, yang kena membeku pelan. */
	private static void ice(ServerLevel level, ServerPlayer player) {
		Vec3 front = Vec3.directionFromRotation(0, player.getYRot()), side = new Vec3(-front.z, 0, front.x), from = player.position();
		Set<LivingEntity> done = new HashSet<>();
		for (int i = 0; i < Balance.ICE_STEPS; i++) {
			int step = i;
			Later.run(level, i * 2, () -> {
				Vec3 want = from.add(front.scale(1.8 + step * 1.45));
				if (blocked(level, player, from.add(0, 1.2, 0), want.add(0, 1.2, 0))) {
					return;
				}
				for (int s = -1; s <= 1; s++) {
					Vec3 at = floor(level, player, want.add(side.scale(s * (0.7 + step * 0.08))));
					ArcaneFxEntity.spawn(level, Kind.ICE_SPIKE, at, (s == 0 ? 0.62f : 0.4f) + step * 0.035f, 26 - step);
				}
				Vec3 at = floor(level, player, want);
				Fx.burst(level, at.add(0, 0.5, 0), ModParticles.SHARD, 5, 0.4, 0.05);
				Fx.burst(level, at.add(0, 0.8, 0), ModParticles.FLAKE, 4, 0.7, 0.02);
				Fx.sound(level, at, ModSounds.SPIKE, 0.8f, 0.9f + step * 0.06f);
				for (LivingEntity e : enemies(level, at.add(0, 1, 0), 1.9)) {
					if (done.add(e)) {
						hurt(level, player, Element.FROST, e, Balance.ICE_DAMAGE);
						e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, Balance.ICE_SLOW, 2));
						Fx.hit(level, e.getBoundingBox().getCenter(), Element.FROST, 1.3);
					}
				}
			});
		}
	}

	/** Perisai Bintang: kubah sebentar yang mendorong musuh, lalu lapisan pelindung untuk semua kawan di dalamnya. */
	private static void ward(ServerLevel level, ServerPlayer player) {
		Vec3 at = player.position();
		ArcaneFxEntity.spawn(level, Kind.DOME, at, 3.2f, 22);
		ArcaneFxEntity.spawn(level, Kind.CIRCLE, at.add(0, 0.07, 0), 2.6f, 26);
		Fx.shock(level, at, Element.ARCANE, 4.5);
		Fx.sound(level, at, ModSounds.WARD, 1.2f, 1);
		for (LivingEntity friend : friends(level, at, Balance.WARD_RADIUS)) {
			friend.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, Balance.WARD_TICKS, Balance.WARD_POWER, false, false, true));
			friend.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, Balance.WARD_TICKS, 0, false, false, true));
			Fx.burst(level, friend.position().add(0, 1, 0), ModParticles.RUNE, 6, 0.5, 0.02);
		}
		for (LivingEntity e : enemies(level, at.add(0, 1, 0), 4)) {
			Vec3 away = e.position().subtract(at);
			e.knockback(1.4, -away.x, -away.z, e.damageSources().generic(), 0);
		}
	}

	private static void mend(ServerLevel level, ServerPlayer player) {
		Vec3 at = player.position();
		ArcaneFxEntity.spawn(level, Kind.HOLY_CIRCLE, at.add(0, 0.06, 0), 4, 34);
		ArcaneFxEntity.spawn(level, Kind.LOTUS, at, 1.6f, 34);
		Fx.sound(level, at, ModSounds.MEND, 1.2f, 1);
		for (LivingEntity friend : friends(level, at, Balance.MEND_RADIUS)) {
			friend.heal(friend instanceof CompanionEntity ? Balance.MEND_COMPANION : Balance.MEND_PLAYER);
			friend.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 80, 1, false, false, true));
			ArcaneFxEntity.spawn(level, Kind.LIGHT_PILLAR, friend.position(), 0.5f, 24);
			Fx.burst(level, friend.position().add(0, 1.4, 0), ModParticles.HEART, 3, 0.4, 0);
			Fx.burst(level, friend.position().add(0, 0.8, 0), ModParticles.PETAL, 6, 0.5, 0.05);
		}
	}

	/** Badai Petir: menyambar musuh di sekitar satu per satu, dari yang terdekat. */
	private static void storm(ServerLevel level, ServerPlayer player, List<LivingEntity> targets) {
		ArcaneFxEntity.spawn(level, Kind.STORM_CIRCLE, player.position().add(0, 0.06, 0), 2.4f, 24);
		for (int i = 0; i < targets.size(); i++) {
			LivingEntity e = targets.get(i);
			Later.run(level, 5 + i * 3, () -> {
				if (!e.isAlive() || e.level() != level) {
					return;
				}
				Vec3 at = e.position();
				ArcaneFxEntity.spawn(level, Kind.LIGHTNING, at, 1.2f, 9);
				Fx.hit(level, e.getBoundingBox().getCenter(), Element.STORM, 1.7);
				Fx.shock(level, at, Element.STORM, 2.4);
				Fx.burst(level, at.add(0, 0.3, 0), ModParticles.SPARK, 14, 0.4, 0.35);
				if (e == targets.getFirst() || e == targets.getLast()) {
					Fx.sound(level, at, ModSounds.blast(Element.STORM), 0.9f, e == targets.getLast() ? 0.95f : 1.15f);
				}
				Fx.shake(level, at, 14, 0.25f, 6);
				hurt(level, player, Element.STORM, e, Balance.STORM_DAMAGE);
			});
		}
	}

	/** Lubang Bayangan: menyedot musuh ke satu titik, lalu meledak. */
	private static void hollow(ServerLevel level, ServerPlayer player) {
		Vec3 at = aim(level, player);
		ArcaneFxEntity.spawn(level, Kind.SHADOW_POOL, at.add(0, 0.05, 0), (float) Balance.VOID_RADIUS * 0.8f, Balance.VOID_TICKS + 6);
		Fx.sound(level, at, ModSounds.PULL, 1.3f, 1);
		for (int t = 2; t < Balance.VOID_TICKS; t += 2) {
			int tick = t;
			Later.run(level, t, () -> {
				double turn = tick * 0.35;
				for (int arm = 0; arm < 3; arm++) {
					double a = turn + Math.PI * 2 * arm / 3, r = Balance.VOID_RADIUS * (1 - (double) tick / Balance.VOID_TICKS * 0.6);
					Vec3 edge = new Vec3(Math.cos(a) * r, 0.4 + arm * 0.5, Math.sin(a) * r);
					Vec3 in = edge.scale(-0.13);
					level.sendParticles(ModParticles.SMOKE, at.x + edge.x, at.y + edge.y, at.z + edge.z, 0, in.x, 0.02, in.z, 1);
				}
				for (LivingEntity e : enemies(level, at.add(0, 1, 0), Balance.VOID_RADIUS)) {
					if (e instanceof GravewardenEntity) {
						continue; // terlalu berat untuk ditarik
					}
					Vec3 to = at.subtract(e.position()).multiply(1, 0, 1);
					double weight = 1 - e.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE);
					if (to.lengthSqr() > 0.5) {
						Vec3 pull = to.normalize().scale(0.24 * weight);
						e.setDeltaMovement(e.getDeltaMovement().multiply(0.6, 1, 0.6).add(pull));
						e.syncVelocity = true;
					}
				}
			});
		}
		Later.run(level, Balance.VOID_TICKS, () -> {
			ArcaneFxEntity.spawn(level, Kind.SHADOW_BLAST, at, 4.5f, 14);
			Fx.hit(level, at.add(0, 1.2, 0), Element.SHADOW, 3);
			Fx.shock(level, at, Element.SHADOW, Balance.VOID_RADIUS * 0.8);
			Fx.burst(level, at.add(0, 1, 0), ModParticles.EYE, 5, 1.4, 0);
			Fx.boom(level, at, 1);
			area(level, player, Element.SHADOW, at, Balance.VOID_RADIUS * 0.75, Balance.VOID_DAMAGE, e -> {});
		});
	}

	/** Sabit Angin: tiga sabit berturut-turut melesat ke depan dan melempar musuh ke atas. */
	private static void gale(ServerLevel level, ServerPlayer player) {
		for (int w = 0; w < Balance.GALE_WAVES; w++) {
			int wave = w;
			Later.run(level, w * 5, () -> {
				if (!player.isAlive() || player.level() != level) {
					return;
				}
				Vec3 from = player.getEyePosition().add(0, -0.3, 0), look = player.getLookAngle();
				Set<LivingEntity> done = new HashSet<>();
				Fx.sound(level, from, ModSounds.SLASH, 1, 0.9f + wave * 0.15f);
				for (int i = 1; i <= Balance.GALE_REACH; i++) {
					Vec3 at = from.add(look.scale(i * 1.7));
					int step = i;
					Later.run(level, i, () -> {
						if (blocked(level, player, from, at)) {
							return;
						}
						Fx.cut(level, at, Element.WIND, 1.3 + step * 0.12, wave == 2 ? 90 : wave * 130 - 65);
						Fx.burst(level, at, ModParticles.DUST, 1, 0.3, 0.02);
						for (LivingEntity e : enemies(level, at, 2)) {
							if (done.add(e)) {
								hurt(level, player, Element.WIND, e, Balance.GALE_DAMAGE);
								Fx.hit(level, e.getBoundingBox().getCenter(), Element.WIND, 1.2);
								toss(e, wave == 2 ? 0.5 : 0.15);
							}
						}
					});
				}
			});
		}
	}

	/** Amukan Batu: tiga lingkaran tebing kecil naik dari dekat ke jauh. */
	private static void quake(ServerLevel level, ServerPlayer player) {
		Vec3 at = player.position();
		Set<LivingEntity> done = new HashSet<>();
		ArcaneFxEntity.spawn(level, Kind.CRACK, at.add(0, 0.05, 0), 6.5f, 40);
		for (int r = 0; r < 3; r++) {
			double radius = 2.4 + r * 2;
			int ring = r;
			Later.run(level, r * 4, () -> {
				int rocks = 7 + ring * 4;
				for (int i = 0; i < rocks; i++) {
					double a = Math.PI * 2 * i / rocks + ring * 0.4;
					Vec3 want = at.add(Math.cos(a) * radius, 0, Math.sin(a) * radius);
					if (!blocked(level, player, at.add(0, 1, 0), want.add(0, 1, 0))) {
						ArcaneFxEntity.spawn(level, Kind.SPIKE, floor(level, player, want), 0.4f + ring * 0.12f + i % 3 * 0.06f, 18);
					}
				}
				Fx.shock(level, at, Element.STONE, radius + 1);
				Fx.debris(level, at, 14 + ring * 10, radius * 0.6);
				Fx.sound(level, at, ring == 2 ? ModSounds.blast(Element.STONE) : ModSounds.hit(Element.STONE), 1, 1.1f - ring * 0.08f);
				Fx.shake(level, at, 16, 0.25f + ring * 0.1f, 7);
				for (LivingEntity e : enemies(level, at.add(0, 0.5, 0), radius + 1)) {
					if (done.add(e)) {
						hurt(level, player, Element.STONE, e, Balance.QUAKE_DAMAGE);
						Fx.hit(level, e.getBoundingBox().getCenter(), Element.STONE, 1.3);
						toss(e, 0.55);
					}
				}
			});
		}
		Fx.boom(level, at, 0.8f);
	}

	/** Kiamat Bintang: skill terbesar pemain. Hujan bintang, lalu satu bintang raksasa. */
	private static void comet(ServerLevel level, ServerPlayer player) {
		Vec3 at = aim(level, player);
		int first = 14, gap = 3, fall = ArcaneFxEntity.STAR_FALL_TICKS, last = first + Balance.COMET_STARS * gap + 12;
		ArcaneFxEntity.spawn(level, Kind.CIRCLE, at.add(0, 0.07, 0), (float) Balance.COMET_RADIUS, last + 6);
		Fx.sound(level, at, ModSounds.WARD, 1.4f, 0.7f);
		for (int i = 0; i < Balance.COMET_STARS; i++) {
			double a = i * 2.4, dist = 1.4 + i % 3 * 1.6;
			Vec3 star = floor(level, player, at.add(Math.cos(a) * dist, 0, Math.sin(a) * dist));
			int land = first + i * gap;
			Later.run(level, land - fall, () -> ArcaneFxEntity.spawn(level, Kind.STAR, star, 0.8f, fall + 5));
			Later.run(level, land, () -> {
				ArcaneFxEntity.spawn(level, Kind.BLAST, star, 1.8f, 8);
				Fx.hit(level, star.add(0, 0.7, 0), Element.ARCANE, 1.5);
				Fx.shock(level, star, Element.ARCANE, 2.4);
				Fx.shake(level, star, 24, 0.2f, 5);
				area(level, player, Element.ARCANE, star, 2.6, Balance.COMET_STAR_DAMAGE, e -> {});
			});
		}
		ArcaneFxEntity.sigil(level, Kind.SIGIL_SKY, Element.ARCANE, at.add(0, 11, 0), 5, last + 4);
		Later.run(level, last - fall, () -> {
			ArcaneFxEntity.spawn(level, Kind.STAR, at, 2.6f, fall + 6);
			Fx.sound(level, at, ModSounds.FALL, 1.6f, 0.8f);
		});
		Later.run(level, last, () -> {
			ArcaneFxEntity.spawn(level, Kind.BLAST, at, (float) Balance.COMET_RADIUS, 16);
			Fx.hit(level, at.add(0, 1.8, 0), Element.ARCANE, 4.2);
			Fx.shock(level, at, Element.ARCANE, Balance.COMET_RADIUS);
			Fx.arcane(level, at.add(0, 1, 0), 60, 1.2, 0.5);
			Fx.burst(level, at.add(0, 1, 0), ModParticles.RUNE, 24, 1.6, 0.2);
			Fx.boom(level, at, 2);
			Fx.shake(level, at, 40, 0.8f, 20);
			area(level, player, Element.ARCANE, at, Balance.COMET_RADIUS, Balance.COMET_DAMAGE, e -> toss(e, 0.4));
		});
	}

	// Pembantu

	public static List<LivingEntity> enemies(ServerLevel level, Vec3 at, double radius) {
		return level.getEntitiesOfClass(LivingEntity.class, AABB.ofSize(at, radius * 2, radius * 2, radius * 2),
				e -> e instanceof Enemy && e.isAlive() && e.getBoundingBox().distanceToSqr(at) <= radius * radius);
	}

	/** Pemain dan pendamping. */
	public static List<LivingEntity> friends(ServerLevel level, Vec3 at, double radius) {
		return level.getEntitiesOfClass(LivingEntity.class, AABB.ofSize(at, radius * 2, 8, radius * 2),
				e -> e.isAlive() && !e.isSpectator() && (e instanceof ServerPlayer || e instanceof CompanionEntity));
	}

	private static List<LivingEntity> targets(ServerLevel level, ServerPlayer player) {
		return enemies(level, player.getEyePosition(), Balance.STORM_RANGE).stream().filter(player::hasLineOfSight)
				.sorted(Comparator.comparingDouble(player::distanceToSqr)).limit(Balance.STORM_TARGETS).toList();
	}

	private static void area(ServerLevel level, ServerPlayer player, Element element, Vec3 at, double radius, float damage, Consumer<LivingEntity> also) {
		for (LivingEntity e : enemies(level, at.add(0, 0.5, 0), radius)) {
			if (!blocked(level, player, at.add(0, 1, 0), e.getBoundingBox().getCenter())) {
				hurt(level, player, element, e, damage);
				also.accept(e);
			}
		}
	}

	/** Tongkat di tangan ikut memperkuat. */
	private static void hurt(ServerLevel level, ServerPlayer player, Element element, LivingEntity e, float damage) {
		e.damageCooldownTime = 0; // pukulan skill datang rapat, semuanya harus kena
		e.hurtOrSimulate(level.damageSources().indirectMagic(player, player), damage * Wands.power(player, element, null));
	}

	public static void toss(LivingEntity e, double up) {
		double weight = 1 - e.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE);
		if (weight > 0) {
			e.setDeltaMovement(e.getDeltaMovement().add(0, up * weight, 0));
			e.syncVelocity = true;
		}
	}

	/** Kaki musuh yang dibidik, atau lantai di titik yang dilihat. */
	public static Vec3 aim(ServerLevel level, ServerPlayer player) {
		LivingEntity target = BeginnerWandItem.aimed(level, player);
		if (target != null) {
			return floor(level, player, target.position());
		}
		Vec3 eye = player.getEyePosition(), look = player.getLookAngle();
		BlockHitResult hit = level.clip(new ClipContext(eye, eye.add(look.scale(Balance.SPELL_RANGE)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
		return floor(level, player, hit.getType() == HitResult.Type.MISS ? hit.getLocation() : hit.getLocation().subtract(look.scale(0.6)));
	}

	/** Lantai di sekitar titik itu: naik satu setengah blok, turun sampai enam belas. */
	public static Vec3 floor(ServerLevel level, ServerPlayer player, Vec3 at) {
		BlockHitResult hit = level.clip(new ClipContext(at.add(0, 1.5, 0), at.add(0, -16, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
		return hit.getType() == HitResult.Type.MISS || hit.isInside() ? at : hit.getLocation();
	}

	public static boolean blocked(ServerLevel level, ServerPlayer player, Vec3 from, Vec3 to) {
		return level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getType() == HitResult.Type.BLOCK;
	}
}
