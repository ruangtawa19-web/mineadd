package com.mineadd.magic;

import com.mineadd.Balance;
import com.mineadd.item.BeginnerWandItem;
import com.mineadd.net.MovePayload;
import com.mineadd.registry.ModParticles;
import com.mineadd.registry.ModParticles.Element;
import com.mineadd.registry.ModSounds;
import com.mineadd.showcase.Fx;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Cabang rantai pukulan. Di langkah 3 (kecil) dan 6 (besar), arah jalan pemain memilih penutupnya. */
public enum Finisher {
	/** Diam atau mundur: ledakan di sekitar sasaran. */
	BLAST("staff3", "nova", ModSounds.END_BLAST),
	/** Maju: menembus semua musuh segaris, dan yang dibidik terluka lebih parah. */
	THRUST("spear1", "lance", ModSounds.END_THRUST),
	/** Ke samping: sapuan lebar di depan pemain yang mendorong. */
	SWEEP("scythe1", "gale", ModSounds.END_SWEEP);

	private final String small, big;
	private final SoundEvent sound;

	Finisher(String small, String big, SoundEvent sound) {
		this.small = small;
		this.big = big;
		this.sound = sound;
	}

	public static boolean at(int step) {
		return step % 3 == 0;
	}

	public static Finisher choose(ServerPlayer player) {
		return choose(Streak.of(player).moving(), player.getYRot());
	}

	/** way = pergeseran per tick di dunia. */
	public static Finisher choose(Vec3 way, float yaw) {
		Vec3 ahead = Vec3.directionFromRotation(0, yaw), flat = new Vec3(way.x, 0, way.z);
		double forward = flat.dot(ahead), side = Math.abs(flat.dot(Vec3.directionFromRotation(0, yaw + 90)));
		if (flat.length() < Balance.BRANCH_SPEED || forward < 0 && -forward >= side) {
			return BLAST;
		}
		return side > forward ? SWEEP : THRUST;
	}

	/**
	 * Damage tambahan dari penutup; pukulan biasanya sendiri sudah dihitung pemanggil.
	 *
	 * @param target yang kena pukulannya, boleh null
	 * @param at     titik kenanya
	 * @param reach  sejauh apa tusukannya menembus
	 * @param base   damage sekali pukul senjatanya
	 */
	public void land(ServerLevel level, ServerPlayer player, LivingEntity target, Vec3 at, double reach, float base, Element element, int step) {
		boolean large = step == Streak.LENGTH;
		float damage = base * (large ? Balance.FINISH_BIG : Balance.FINISH_SMALL);
		Vec3 body = player.position().add(0, 1, 0), look = Vec3.directionFromRotation(0, player.getYRot());
		MovePayload.send(player, large ? big : small);
		switch (this) {
			case BLAST -> {
				double radius = large ? 3.5 : 2.2;
				for (LivingEntity foe : near(level, at, radius)) {
					if (foe != target) {
						hurt(level, player, foe, damage);
					}
				}
				Fx.hit(level, at, element, radius * 0.6);
				ground(level, player, at, element, radius);
			}
			case THRUST -> {
				Vec3 eye = player.getEyePosition(), far = eye.add(player.getLookAngle().scale(reach));
				Vec3 end = level.clip(new ClipContext(eye, far, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getLocation();
				for (LivingEntity foe : level.getEntitiesOfClass(LivingEntity.class, new AABB(eye, end).inflate(1.5), BeginnerWandItem::canHurt)) {
					if (foe == target || foe.getBoundingBox().inflate(0.6).clip(eye, end).isPresent()) {
						hurt(level, player, foe, foe == target ? damage * Balance.THRUST_TARGET : damage);
						Fx.hit(level, foe.getBoundingBox().getCenter(), element, large ? 1.3 : 0.9);
					}
				}
				Vec3 tip = BeginnerWandItem.tip(player), path = end.subtract(tip);
				int steps = Math.max(1, (int) (path.length() / 0.5));
				for (int i = 0; i <= steps; i++) {
					Fx.burst(level, tip.add(path.scale((double) i / steps)), element.streak, large ? 2 : 1, 0.06, 0.04);
				}
			}
			case SWEEP -> {
				double radius = large ? 5 : 3.5;
				for (LivingEntity foe : near(level, body, radius)) {
					Vec3 to = foe.position().subtract(player.position()).multiply(1, 0, 1);
					if (foe != target && to.normalize().dot(look) > 0.1) {
						hurt(level, player, foe, damage);
						foe.knockback(large ? 0.7 : 0.35, -to.x, -to.z, foe.damageSources().generic(), 0);
					}
				}
				Element cut = element.cut == null ? Element.WIND : element;
				for (int turn = -50; turn <= 50; turn += 50) {
					Vec3 out = Vec3.directionFromRotation(0, player.getYRot() + turn);
					Fx.cut(level, body.add(out.scale(radius * 0.55)), cut, large ? 1.5 : 1.1, 90);
					Fx.burst(level, body.add(out.scale(radius * 0.8)), element.streak, 3, 0.2, 0.15);
				}
			}
		}
		Fx.sound(level, at, sound, large ? 1 : 0.75f, large ? 0.94f : 1.12f);
		if (large) {
			Fx.boom(level, at, 0.45f);
			Fx.burst(level, at, ModParticles.RUNE, 8, 0.5, 0.12);
		} else {
			Fx.shake(level, at, 21, 0.28f, 8); // tanpa dentuman: yang kecil terdengar tiap tiga pukulan
		}
	}

	private static List<LivingEntity> near(ServerLevel level, Vec3 at, double radius) {
		return level.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(radius + 1),
				e -> BeginnerWandItem.canHurt(e) && e.getBoundingBox().getCenter().distanceTo(at) <= radius + e.getBbWidth() / 2);
	}

	private static void hurt(ServerLevel level, ServerPlayer player, LivingEntity foe, float damage) {
		foe.setInvulnerableTime(0); // pukulannya sendiri baru saja kena, dan damage kedua yang lebih kecil akan hilang
		foe.hurtOrSimulate(level.damageSources().indirectMagic(player, player), damage);
	}

	/** Gelombang di lantai di bawah titik itu, kalau lantainya dekat. */
	public static void ground(ServerLevel level, ServerPlayer player, Vec3 at, Element element, double radius) {
		HitResult floor = level.clip(new ClipContext(at, at.add(0, -3, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
		if (floor.getType() == HitResult.Type.BLOCK) {
			Fx.shock(level, floor.getLocation(), element, radius);
		}
	}
}
