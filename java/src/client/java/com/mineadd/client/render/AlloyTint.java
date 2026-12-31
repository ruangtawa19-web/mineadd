package com.mineadd.client.render;

import com.mineadd.Mineadd;
import com.mineadd.furnace.Alloy;
import com.mineadd.furnace.Furnaces;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import net.minecraft.client.color.item.ItemTintSource;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.Registry;

import net.minecraft.util.ARGB;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** Mewarnai batangan paduan dari bahannya, dan kilaunya dari esensinya. */
public record AlloyTint(boolean shine) implements ItemTintSource {
	private static final MapCodec<AlloyTint> CODEC = Codec.BOOL.fieldOf("shine").xmap(AlloyTint::new, AlloyTint::shine);

	public static void register() {
		Registry.register(BuiltInClientRegistries.ITEM_TINT_SOURCE_TYPE, Mineadd.id("paduan"), CODEC);
	}

	@Override
	public int calculate(ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity owner) {
		Alloy alloy = stack.get(Furnaces.ALLOY);
		return alloy == null ? -1 : ARGB.opaque(shine ? alloy.shine() : alloy.color());
	}

	@Override
	public MapCodec<AlloyTint> type() {
		return CODEC;
	}
}
