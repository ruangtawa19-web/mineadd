package com.mineadd.metal;

import com.mineadd.item.gear.WeaponItem;
import com.mineadd.magic.Vitals;
import com.mineadd.registry.ModParticles;
import com.mineadd.registry.ModParticles.Element;
import com.mineadd.showcase.Fx;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** Efek khas pedang tiap logam saat kena. 20 tick = 1 detik. */
public final class MetalStrikes {
	static final float SUN_DAMAGE = 5, SHOCK_DAMAGE = 4, LEAF_HEAL = 1, MANA = 4;
	static final double SHOCK_RADIUS = 2.5;

	private MetalStrikes() {}

	static WeaponItem.Hit of(Metal metal) {
		return switch (metal) {
			case GLACIUM -> (level, target, player, stack) -> {
				target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 60, 2), player);
				cut(level, target, metal.element);
			};
			case SOLARITE -> (level, target, player, stack) -> {
				if (target.isInvertedHealAndHarm()) {
					extra(level, target, player, SUN_DAMAGE);
				}
				cut(level, target, metal.element);
			};
			case VIRIDIUM -> (level, target, player, stack) -> {
				player.heal(LEAF_HEAL);
				Fx.burst(level, target.getBoundingBox().getCenter(), ModParticles.LEAF, 8, 0.3, 0.08);
				cut(level, target, metal.element);
			};
			case ABYSSITE -> (level, target, player, stack) -> {
				WeaponItem.foes(level, target.getBoundingBox().getCenter(), SHOCK_RADIUS, target).forEach(foe -> foe.hurtOrSimulate(level.damageSources().indirectMagic(player, player), SHOCK_DAMAGE));
				cut(level, target, metal.element);
			};
			case INFERNITE -> (level, target, player, stack) -> {
				target.igniteForTicks(100);
				cut(level, target, metal.element);
			};
			case ASTRALITE -> (level, target, player, stack) -> {
				if (target.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE) < 1) { // bos tidak boleh tertahan di udara oleh pukulan beruntun
					target.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 14, 2), player);
				}
				cut(level, target, metal.element);
			};
			case MYTHRIL -> (level, target, player, stack) -> {
				if (player instanceof ServerPlayer sp) {
					Vitals.of(sp).gainMana(MANA);
				}
				cut(level, target, metal.element);
			};
		};
	}

	/** Hanya beberapa elemen punya gambar sabetan; sisanya memakai sabetan angin ditambah benturan warnanya sendiri. */
	public static void cut(ServerLevel level, LivingEntity target, Element element) {
		Vec3 at = target.getBoundingBox().getCenter();
		Fx.cut(level, at, element.cut == null ? Element.WIND : element, 1.3, level.getRandom().nextInt(180));
		if (element.cut == null) {
			Fx.hit(level, at, element, 0.7);
		}
	}

	/** Damage kedua dalam pukulan yang sama; tanpa ini tertahan jeda kebal sasaran. */
	public static void extra(ServerLevel level, LivingEntity target, Player player, float amount) {
		target.setInvulnerableTime(0);
		target.hurtOrSimulate(level.damageSources().indirectMagic(player, player), amount);
	}
}
