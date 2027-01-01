package com.mineadd.quick;

import com.mineadd.Balance;
import com.mineadd.item.gear.Gear;
import com.mineadd.item.gear.GearBalance;
import com.mineadd.magic.Vitals;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Tombol makan, minum, dan ganti senjata: yang dipilih benar, langsung selesai, dan jedanya tidak bisa dilewati. */
public class QuickTests implements FabricGameTest {
	private static ServerPlayer player(GameTestHelper helper, int food) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.getAbilities().instabuild = false;
		player.getInventory().clearContent();
		player.getFoodData().setFoodLevel(food);
		player.getFoodData().setSaturation(0);
		return player;
	}

	/** Pemain tiruan dikeluarkan lagi: yang tertinggal ikut memengaruhi tes lain yang berjalan sesudahnya. */
	private static void done(GameTestHelper helper, ServerPlayer player) {
		helper.getLevel().getServer().getPlayerList().remove(player);
		helper.succeed();
	}

	private static void put(ServerPlayer player, int slot, Item item, int count) {
		player.getInventory().setItem(slot, new ItemStack(item, count));
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200)
	public void eatsAtOnceThenRests(GameTestHelper helper) {
		ServerPlayer player = player(helper, 6);
		put(player, 0, Gear.AZURE_DAGGER, 1);
		put(player, 20, Items.COOKED_BEEF, 5);
		helper.assertTrue(QuickItem.FOOD.use(player), "langsung makan dari tas");
		helper.assertTrue(player.getFoodData().getFoodLevel() == 14 && player.getInventory().getItem(20).getCount() == 4, "satu steak habis, lapar terisi 8");
		helper.assertTrue(player.getMainHandItem().is(Gear.AZURE_DAGGER), "senjata tetap di tangan");
		helper.assertTrue(!QuickItem.FOOD.use(player) && player.getInventory().getItem(20).getCount() == 4, "ditekan beruntun tidak makan lagi");
		helper.runAfterDelay(Balance.MEAL_REST - 10, () -> helper.assertTrue(!QuickItem.FOOD.use(player), "jedanya belum habis"));
		helper.runAfterDelay(Balance.MEAL_REST + 5, () -> {
			player.getFoodData().setFoodLevel(10);
			helper.assertTrue(QuickItem.FOOD.use(player), "bisa makan lagi sesudah jeda");
			done(helper, player);
		});
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void picksSensibleFood(GameTestHelper helper) {
		ServerPlayer player = player(helper, 14);
		put(player, 1, Items.ROTTEN_FLESH, 9);
		put(player, 2, Items.GOLDEN_APPLE, 9);
		put(player, 3, Gear.ORC_MEAT, 9);
		put(player, 4, Items.CHORUS_FRUIT, 9);
		helper.assertTrue(QuickItem.FOOD.find(player) == -1, "yang beracun dan yang berharga tidak pernah dimakan otomatis");
		put(player, 5, Gear.HERO_FEAST, 1);
		helper.assertTrue(QuickItem.FOOD.find(player) == 5, "masakan berefek dipakai kalau hanya itu");
		put(player, 6, Items.COOKED_BEEF, 1);
		put(player, 7, Items.BREAD, 1);
		put(player, 8, Items.COOKIE, 1);
		helper.assertTrue(QuickItem.FOOD.find(player) == 7, "lapar 6: roti (5) pas, steak (8) terbuang");
		player.getFoodData().setFoodLevel(5);
		helper.assertTrue(QuickItem.FOOD.find(player) == 6, "lapar 15: steak");
		player.getFoodData().setFoodLevel(20);
		helper.assertTrue(!QuickItem.FOOD.use(player), "kenyang: tidak ada yang terbuang");
		done(helper, player);
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void bowlComesBack(GameTestHelper helper) {
		ServerPlayer player = player(helper, 5);
		put(player, 0, Items.MUSHROOM_STEW, 1);
		helper.assertTrue(QuickItem.FOOD.use(player) && player.getInventory().getItem(0).is(Items.BOWL), "mangkuknya kembali");
		done(helper, player);
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void potionsKeepTheirCooldown(GameTestHelper helper) {
		ServerPlayer player = player(helper, 20);
		put(player, 0, Gear.AZURE_DAGGER, 1);
		put(player, 30, Gear.POTION_BLOOD, 3);
		put(player, 31, Gear.POTION_MANA, 3);
		helper.assertTrue(!QuickItem.BLOOD.use(player) && !QuickItem.MANA.use(player), "darah dan mana penuh: ramuannya tidak terbuang");
		player.setHealth(4);
		Vitals.of(player).capMana(10);
		helper.assertTrue(QuickItem.BLOOD.use(player), "langsung minum");
		helper.assertTrue(player.getHealth() == 4 + GearBalance.BLOOD_HEAL && player.getInventory().getItem(30).getCount() == 2, "darah pulih, satu ramuan habis");
		helper.assertTrue(player.getInventory().countItem(Items.GLASS_BOTTLE) == 1, "botolnya kembali");
		helper.assertTrue(!QuickItem.BLOOD.use(player) && !QuickItem.MANA.use(player), "jeda bersama semua ramuan tetap berlaku");
		helper.assertTrue(player.getInventory().getItem(31).getCount() == 3, "ramuan mana tidak terpotong");
		done(helper, player);
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void deadPlayersCannotDrink(GameTestHelper helper) {
		ServerPlayer player = player(helper, 5);
		put(player, 0, Gear.POTION_BLOOD, 1);
		player.setHealth(0);
		helper.assertTrue(!QuickItem.BLOOD.use(player), "tidak bisa hidup lagi lewat ramuan");
		done(helper, player);
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void weaponsTakeTurns(GameTestHelper helper) {
		ServerPlayer player = player(helper, 20);
		Inventory bag = player.getInventory();
		int end = Inventory.INVENTORY_SIZE - 1;
		helper.assertTrue(WeaponCycle.next(bag, 0, end) == -1, "tas kosong");
		put(player, 0, Gear.UMBRA_SCYTHE, 1);
		put(player, 1, Items.IRON_AXE, 1);
		put(player, 2, Items.TORCH, 1);
		put(player, 4, Gear.STAFF_FROST, 1);
		put(player, 12, Gear.WARDEN_HAMMER, 1);
		bag.selected = 0;
		helper.assertTrue(WeaponCycle.next(bag, 0, end) == 4, "kapak biasa dan obor dilewati, tas tidak disentuh");
		bag.selected = 4;
		helper.assertTrue(WeaponCycle.next(bag, 4, end) == 0, "berputar kembali");
		bag.selected = 2;
		helper.assertTrue(WeaponCycle.next(bag, 0, end) == 0, "dari obor kembali ke senjata terakhir");
		// Hanya satu senjata di hotbar: semua yang di tas mendapat giliran
		put(player, 4, Items.TORCH, 1);
		put(player, 20, Gear.THORN_SPEAR, 1);
		bag.selected = 0;
		helper.assertTrue(WeaponCycle.next(bag, 0, end) == 12, "ambil dari tas");
		helper.assertTrue(WeaponCycle.next(bag, 0, 12) == 20, "lalu yang berikutnya");
		helper.assertTrue(WeaponCycle.next(bag, 0, 20) == 12, "lalu berputar");
		put(player, 20, Items.TORCH, 1);
		helper.assertTrue(WeaponCycle.next(bag, 0, 12) == 12, "dua senjata saja: bolak-balik");
		done(helper, player);
	}
}
