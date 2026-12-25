package com.mineadd.magic.craft;

import com.mineadd.Mineadd;
import com.mineadd.registry.ModParticles.Element;
import java.util.Map;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;

/** Yang membedakan elemen selain warnanya: masing-masing lebih kuat dalam satu keadaan. Bintang selalu sedikit lebih kuat, tanpa syarat. */
public final class Affinity {
	public static final float STRONG = 1.3f, STEADY = 1.1f, RESISTED = 0.5f;
	/** Yang selalu lemah terhadap elemen ini, apa pun keadaannya. */
	static final Map<Element, TagKey<EntityType<?>>> WEAK = Map.of(Element.FIRE, tag("api"), Element.HOLY, tag("suci"), Element.FROST, tag("es"),
			Element.STORM, tag("petir"), Element.STONE, tag("batu"), Element.WIND, tag("angin"));

	private static TagKey<EntityType<?>> tag(String name) {
		return TagKey.create(Registries.ENTITY_TYPE, Mineadd.id("lemah/" + name));
	}

	private Affinity() {}

	public static float of(Element element, LivingEntity user, LivingEntity target) {
		boolean strong = WEAK.containsKey(element) && target.getType().is(WEAK.get(element)) || switch (element) {
			case FROST -> target.fireImmune();
			case WATER -> target.fireImmune() || target.isOnFire();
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
