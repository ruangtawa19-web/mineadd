package com.mineadd.lab;

import com.mineadd.item.gear.WeaponItem;
import com.mineadd.magic.Vitals;
import com.mineadd.metal.MetalStrikes;
import com.mineadd.registry.ModParticles.Element;
import com.mineadd.showcase.Fx;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** Efek khas senjata paduan saat kena. 20 tick = 1 detik; angka masih tebakan. */
final class LabStrikes {
	static final float MANA = 3, SUN = 4, SPARK = 4, SPLASH = 4, STAR = 6;
	static final int JUMPS = 2;

	private LabStrikes() {}

	static void rune(ServerLevel level, LivingEntity target, Player player, ItemStack stack) {
		if (player instanceof ServerPlayer sp) {
			Vitals.of(sp).gainMana(MANA);
		}
		MetalStrikes.cut(level, target, Element.ARCANE);
	}

	static void sun(ServerLevel level, LivingEntity target, Player player, ItemStack stack) {
		if (target.isInvertedHealAndHarm()) {
			MetalStrikes.extra(level, target, player, SUN);
		}
		MetalStrikes.cut(level, target, Element.HOLY);
	}

	/** Petir melompat ke dua musuh terdekat. */
	static void storm(ServerLevel level, LivingEntity target, Player player, ItemStack stack) {
		Vec3 at = middle(target);
		near(level, target, 4).stream().limit(JUMPS).forEach(foe -> {
			Fx.line(level, at, middle(foe));
			hurt(level, foe, player, SPARK);
		});
		MetalStrikes.cut(level, target, Element.STORM);
	}

	static void magma(ServerLevel level, LivingEntity target, Player player, ItemStack stack) {
		target.igniteForTicks(100);
		for (LivingEntity foe : near(level, target, 2.5)) {
			hurt(level, foe, player, SPLASH);
			foe.igniteForTicks(60);
		}
		MetalStrikes.cut(level, target, Element.FIRE);
		Fx.hit(level, middle(target), Element.FIRE, 1.4);
	}

	/** Menyedot sasaran mendekat; bos yang tidak bisa terdorong juga tidak tertarik. */
	static void hollow(ServerLevel level, LivingEntity target, Player player, ItemStack stack) {
		target.addEffect(new MobEffectInstance(MobEffects.WITHER, 60, 1), player);
		if (target.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE) < 1 && target.distanceTo(player) > 2.5) {
			Vec3 pull = player.position().subtract(target.position()).normalize().scale(0.6);
			target.push(pull.x, 0.1, pull.z);
			target.syncVelocity = true;
		}
		MetalStrikes.cut(level, target, Element.SHADOW);
	}

	/** Bergiliran acak: membakar, membekukan, atau melemahkan. */
	static void prism(ServerLevel level, LivingEntity target, Player player, ItemStack stack) {
		Element element = List.of(Element.FIRE, Element.FROST, Element.HOLY).get(level.getRandom().nextInt(3));
		switch (element) {
			case FIRE -> target.igniteForTicks(80);
			case FROST -> target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 60, 2), player);
			default -> target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 80, 1), player);
		}
		MetalStrikes.cut(level, target, element);
	}

	/** Pecahan bintang melukai semua musuh di sekitar sasaran. */
	static void star(ServerLevel level, LivingEntity target, Player player, ItemStack stack) {
		near(level, target, 3).forEach(foe -> hurt(level, foe, player, STAR));
		MetalStrikes.cut(level, target, Element.ARCANE);
		Fx.shock(level, target.position(), Element.ARCANE, 3);
		Fx.hit(level, middle(target), Element.ARCANE, 1.6);
	}

	private static Vec3 middle(LivingEntity e) {
		return e.getBoundingBox().getCenter();
	}

	private static List<LivingEntity> near(ServerLevel level, LivingEntity target, double radius) {
		return WeaponItem.foes(level, middle(target), radius, target).stream().sorted(java.util.Comparator.comparingDouble(e -> e.distanceToSqr(target))).toList();
	}

	private static void hurt(ServerLevel level, LivingEntity foe, Player player, float amount) {
		foe.hurtOrSimulate(level.damageSources().indirectMagic(player, player), amount);
	}
}
