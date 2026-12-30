package com.mineadd.magic;

import com.mineadd.Mineadd;
import java.util.Locale;
import net.minecraft.core.registries.Registries;
import java.util.function.Predicate;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.MaceItem;
import net.minecraft.world.item.TridentItem;

/** Jenis senjata, untuk memilih gerakan pemain. Tag mineadd:gerak/... menang; tanpa tag ditebak dari tag dan kelas bawaan, jadi senjata mod lain ikut. */
public enum Weapon {
	SWORD(s -> s.is(ItemTags.SWORDS)), GREATSWORD(null), DAGGER(null), AXE(s -> s.is(ItemTags.AXES)), HAMMER(s -> s.getItem() instanceof MaceItem),
	SPEAR(s -> s.getItem() instanceof TridentItem || s.is(ItemTags.SPEARS)), SCYTHE(s -> s.is(ItemTags.HOES)), STAFF(null),
	BOW(s -> s.getItem() instanceof BowItem), CROSSBOW(s -> s.getItem() instanceof CrossbowItem);

	private final Predicate<ItemStack> kind;
	public final TagKey<Item> tag = TagKey.create(Registries.ITEM, Mineadd.id("gerak/" + id()));

	Weapon(Predicate<ItemStack> kind) {
		this.kind = kind;
	}

	public String id() {
		return name().toLowerCase(Locale.ROOT);
	}

	/** @return null kalau bukan senjata */
	public static Weapon of(ItemStack stack) {
		if (stack.isEmpty()) {
			return null;
		}
		for (Weapon weapon : values()) {
			if (stack.is(weapon.tag)) {
				return weapon;
			}
		}
		for (Weapon weapon : values()) {
			if (weapon.kind != null && weapon.kind.test(stack)) {
				return weapon;
			}
		}
		return null;
	}
}
