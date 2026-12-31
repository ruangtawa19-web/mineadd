package com.mineadd.rune;

import com.mineadd.Mineadd;
import com.mineadd.magic.Grade;
import com.mineadd.magic.Wands;
import com.mineadd.magic.art.Rank;
import java.util.Locale;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.Equippable;

/** Jenis benda tempat rune dipasang; rune yang sama berefek lain di tiap jenis. */
public enum Place {
	BLADE(Group.WEAPON), BOW(Group.WEAPON), STAFF(Group.WEAPON), HEAD(Group.ARMOR), CHEST(Group.ARMOR), LEGS(Group.ARMOR), FEET(Group.ARMOR), TOOL(Group.TOOL);

	public enum Group {
		WEAPON, ARMOR, TOOL;

		public String id() {
			return name().toLowerCase(Locale.ROOT);
		}

		public Component title() {
			return Component.translatable("mineadd.rune.group." + id());
		}
	}

	public final Group group;

	Place(Group group) {
		this.group = group;
	}

	String id() {
		return name().toLowerCase(Locale.ROOT);
	}

	/** @return null kalau tidak bisa dipasangi rune: benda bawaan Minecraft, perisai, dan yang bukan perlengkapan */
	public static Place of(ItemStack stack) {
		if (stack.isEmpty() || !BuiltInRegistries.ITEM.getKey(stack.getItem()).getNamespace().equals(Mineadd.ID)) {
			return null;
		}
		Equippable worn = stack.get(DataComponents.EQUIPPABLE);
		if (worn != null) {
			return worn.slot() == EquipmentSlot.HEAD ? HEAD : worn.slot() == EquipmentSlot.CHEST ? CHEST : worn.slot() == EquipmentSlot.LEGS ? LEGS : worn.slot() == EquipmentSlot.FEET ? FEET : null;
		}
		return Wands.of(stack.getItem()) != null ? STAFF : stack.getItem() instanceof BowItem ? BOW : stack.is(ItemTags.PICKAXES) ? TOOL
				: stack.has(DataComponents.WEAPON) ? BLADE : null;
	}

	/** Slot runenya, 0 sampai 3: senjata menurut rank, zirah dan alat menurut kelangkaannya. */
	public static int slots(ItemStack stack) {
		Place place = of(stack);
		if (place == null) {
			return 0;
		}
		if (place.group == Group.WEAPON) {
			Rank rank = Grade.of(stack);
			return rank.compareTo(Rank.SS) >= 0 ? 3 : rank.compareTo(Rank.A) >= 0 ? 2 : 1;
		}
		return switch (stack.getRarity()) {
			case COMMON, UNCOMMON -> 1;
			case RARE -> 2;
			case EPIC -> 3;
		};
	}
}
