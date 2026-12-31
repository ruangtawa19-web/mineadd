package com.mineadd.client.render;

import com.mineadd.Mineadd;
import com.mineadd.rune.Carved;
import com.mineadd.rune.Rune;
import com.mineadd.rune.Runes;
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

/** Mewarnai rune: batunya dari serbuk, ukirannya dari esensi, uratnya dari katalis. */
public record RuneTint(String part) implements ItemTintSource {
	private static final MapCodec<RuneTint> CODEC = Codec.STRING.fieldOf("part").xmap(RuneTint::new, RuneTint::part);

	public static void register() {
		Registry.register(BuiltInClientRegistries.ITEM_TINT_SOURCE_TYPE, Mineadd.id("rune"), CODEC);
	}

	@Override
	public int calculate(ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity owner) {
		Carved carved = stack.get(Runes.CARVED);
		if (carved == null) {
			return -1;
		}
		Rune rune = carved.rune();
		return ARGB.opaque(part.equals("glyph") ? rune.glyph() : part.equals("vein") ? rune.vein() : rune.stone());
	}

	@Override
	public MapCodec<RuneTint> type() {
		return CODEC;
	}
}
