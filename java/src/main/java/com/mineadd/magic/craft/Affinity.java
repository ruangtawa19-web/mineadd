package com.mineadd.magic.craft;

import com.mineadd.Mineadd;
import com.mineadd.registry.ModParticles.Element;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;

/** Yang membedakan elemen selain warnanya: masing-masing lebih kuat dalam satu keadaan. Bintang selalu sedikit lebih kuat, tanpa syarat. */
final class Affinity {
	static final float STRONG = 1.3f, STEADY = 1.1f, RESISTED = 0.5f;
	private static final TagKey<EntityType<?>> FLAMMABLE = TagKey.create(Registries.ENTITY_TYPE, Mineadd.id("lemah/api")),
			UNHOLY = TagKey.create(Registries.ENTITY_TYPE, Mineadd.id("lemah/suci"));

	private Affinity() {}

	static float of(Element element, LivingEntity user, LivingEntity target) {
		boolean strong = switch (element) {
			case FIRE -> target.getType().is(FLAMMABLE);
			case FROST -> target.fireImmune();
			case HOLY -> target.getType().is(UNHOLY);
			case STORM -> target.isInWaterOrRain() || target.getArmorValue() >= 5;
			case WIND -> !target.onGround();
			case SHADOW -> target.level().getMaxLocalRawBrightness(target.blockPosition()) <= 7;
			case SOUL -> target.getHealth() >= target.getMaxHealth() * 0.7f;
			case SPIRIT -> target.getHealth() <= target.getMaxHealth() * 0.3f;
			case RAGE -> user.getHealth() <= user.getMaxHealth() * 0.5f;
			case STONE -> target.hasEffect(MobEffects.MOVEMENT_SLOWDOWN);
			default -> false;
		};
		return strong ? STRONG : element == Element.ARCANE ? STEADY : element == Element.FIRE && target.fireImmune() ? RESISTED : 1;
	}
}
