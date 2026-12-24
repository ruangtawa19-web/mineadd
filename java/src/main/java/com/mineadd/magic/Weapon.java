package com.mineadd.magic;

import com.mineadd.Mineadd;
import java.util.Locale;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MaceItem;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.TridentItem;

/** Jenis senjata, untuk memilih gerakan pemain. Tag mineadd:gerak/... menang; tanpa tag ditebak dari kelas itemnya, jadi senjata mod lain ikut. */
public enum Weapon {
	SWORD(SwordItem.class), GREATSWORD(null), DAGGER(null), AXE(AxeItem.class), HAMMER(MaceItem.class), SPEAR(TridentItem.class), SCYTHE(HoeItem.class), STAFF(null),
	BOW(BowItem.class), CROSSBOW(CrossbowItem.class);

	private final Class<? extends Item> kind;
	public final TagKey<Item> tag = TagKey.create(Registries.ITEM, Mineadd.id("gerak/" + id()));

	Weapon(Class<? extends Item> kind) {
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
			if (weapon.kind != null && weapon.kind.isInstance(stack.getItem())) {
				return weapon;
			}
		}
		return null;
	}
}
