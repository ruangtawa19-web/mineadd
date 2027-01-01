package com.mineadd.cooking;

import com.mineadd.Mineadd;
import com.mojang.serialization.Codec;
import java.util.Locale;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.TagKey;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/** Alat masak, satu slot per jenis. Tidak habis dipakai, dan terlihat di model stasiunnya. Urutan = urutan slot. */
public enum Tool implements StringRepresentable {
	KNIFE, BOARD, POT, WOK, STEAMER, MORTAR;

	public static final Codec<Tool> CODEC = StringRepresentable.fromEnum(Tool::values);
	public final TagKey<Item> tag = TagKey.create(Registries.ITEM, Mineadd.id("tool/" + getSerializedName()));
	/** Terpasang di stasiun atau tidak. */
	public final BooleanProperty placed = BooleanProperty.create(getSerializedName());

	/** Alat yang bisa menampung masakan di atas api. */
	boolean vessel() {
		return this == POT || this == WOK || this == STEAMER;
	}

	public static boolean any(ItemStack stack) {
		for (Tool tool : values()) {
			if (stack.is(tool.tag)) {
				return true;
			}
		}
		return false;
	}

	public Component title() {
		return Component.translatable("mineadd.tool." + getSerializedName());
	}

	@Override
	public String getSerializedName() {
		return name().toLowerCase(Locale.ROOT);
	}
}
