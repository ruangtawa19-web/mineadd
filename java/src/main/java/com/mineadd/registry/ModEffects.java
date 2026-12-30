package com.mineadd.registry;

import net.minecraft.server.level.ServerLevel;
import com.mineadd.Mineadd;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

public final class ModEffects {
	/** Berkah Palung: di laut bosnya pemain bisa bernapas dan berenang secepat berlari. */
	public static final Holder<MobEffect> SEA_BREATH = Registry.registerForHolder(BuiltInRegistries.MOB_EFFECT, Mineadd.id("sea_breath"), new SeaBreath()
			.addAttributeModifier(Attributes.WATER_MOVEMENT_EFFICIENCY, Mineadd.id("sea_breath"), 1, AttributeModifier.Operation.ADD_VALUE));

	private static final class SeaBreath extends MobEffect {
		SeaBreath() {
			super(MobEffectCategory.BENEFICIAL, 0x46DCF4);
		}

		@Override
		public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
			return true;
		}

		@Override
		public boolean applyEffectTick(ServerLevel level, LivingEntity entity, int amplifier) {
			entity.setAirSupply(entity.getMaxAirSupply());
			return true;
		}
	}

	private ModEffects() {}

	public static void register() {}
}
