package com.mineadd.quick;

import com.mineadd.magic.Weapon;
import com.mineadd.studio.skill.SkillWandItem;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.DiggerItem;
import net.minecraft.world.item.ItemStack;

/** Memilih senjata berikutnya untuk tombol ganti senjata. */
public final class WeaponCycle {
	private WeaponCycle() {}

	/** Kapak dan cangkul biasa dihitung alat, kecuali yang diberi tag gerakan senjata. */
	public static boolean fights(ItemStack stack) {
		Weapon weapon = Weapon.of(stack);
		return stack.getItem() instanceof SkillWandItem || weapon != null && (!(stack.getItem() instanceof DiggerItem) || stack.is(weapon.tag));
	}

	/**
	 * Hotbar dulu, supaya isi tas tidak teracak; tas hanya kalau tidak ada senjata lain di hotbar.
	 * @param last tempat hotbar senjata yang terakhir dipegang, dipakai saat tangan memegang benda lain
	 * @param swapped tempat di tas yang terakhir ditukar, supaya semua senjata di tas dapat giliran
	 * @return tempatnya di tas, -1 kalau tidak ada
	 */
	public static int next(Inventory bag, int last, int swapped) {
		int hotbar = Inventory.getSelectionSize(), rest = Inventory.INVENTORY_SIZE - hotbar;
		if (last != bag.selected && fights(bag.getItem(last)) && !fights(bag.getSelected())) {
			return last;
		}
		for (int i = 1; i < hotbar; i++) {
			int slot = (bag.selected + i) % hotbar;
			if (fights(bag.getItem(slot))) {
				return slot;
			}
		}
		for (int i = 1; i <= rest; i++) {
			int slot = hotbar + (swapped - hotbar + i) % rest;
			if (fights(bag.getItem(slot))) {
				return slot;
			}
		}
		return -1;
	}
}
