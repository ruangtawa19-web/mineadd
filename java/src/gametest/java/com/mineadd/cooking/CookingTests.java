package com.mineadd.cooking;

import com.mineadd.cooking.CookingPotBlock.Soup;
import com.mineadd.item.gear.Gear;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Panci masak: dipakai lewat klik kanan sungguhan, dari bahan mentah sampai mangkuk terisi. */
public class CookingTests implements FabricGameTest {
	private static final BlockPos FIRE = new BlockPos(1, 1, 1), POT = FIRE.above();

	private static CookingPotBlockEntity place(GameTestHelper helper, boolean lit) {
		helper.setBlock(FIRE, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, lit));
		helper.setBlock(POT, Cooking.POT.defaultBlockState());
		helper.assertTrue(helper.getBlockState(POT).getValue(CookingPotBlock.HANGING), "tiang tidak muncul");
		return helper.getBlockEntity(POT);
	}

	private static void click(GameTestHelper helper, Player player, ItemStack held) {
		player.setItemInHand(InteractionHand.MAIN_HAND, held);
		BlockPos at = helper.absolutePos(POT);
		BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false);
		var state = helper.getLevel().getBlockState(at);
		if (!state.useItemOn(held, helper.getLevel(), player, InteractionHand.MAIN_HAND, hit).consumesAction()) {
			state.useWithoutItem(helper.getLevel(), player, hit);
		}
	}

	private static void add(GameTestHelper helper, Player player, Item... items) {
		for (Item item : items) {
			click(helper, player, new ItemStack(item));
		}
	}

	private static Soup soup(GameTestHelper helper) {
		return helper.getBlockState(POT).getValue(CookingPotBlock.SOUP);
	}

	private void cooks(GameTestHelper helper, Item dish, Item... parts) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		CookingPotBlockEntity pot = place(helper, true);
		add(helper, player, parts);
		helper.assertTrue(player.getMainHandItem().isEmpty(), "bahan terakhir tidak terpakai");
		helper.runAfterDelay(CookingPotBlockEntity.COOK_TIME - 20, () -> helper.assertTrue(soup(helper) == Soup.BOILING, "belum mendidih: " + soup(helper)));
		helper.runAfterDelay(CookingPotBlockEntity.COOK_TIME + 5, () -> {
			helper.assertTrue(soup(helper) == Soup.DONE && pot.dish().is(dish), "jadi " + pot.dish() + ", " + soup(helper));
			ItemStack bowls = new ItemStack(Items.BOWL, 3);
			for (int i = 0; i < 3; i++) {
				click(helper, player, bowls);
			}
			helper.assertTrue(player.getInventory().countItem(dish) == 2 && bowls.getCount() == 1 && soup(helper) == Soup.EMPTY, "porsi " + player.getInventory().countItem(dish) + ", mangkuk sisa " + bowls.getCount());
			helper.succeed();
		});
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 260)
	public void potStew(GameTestHelper helper) {
		cooks(helper, Gear.ORC_STEW, Items.POTATO, Gear.ORC_MEAT, Items.CARROT);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 260)
	public void potCurry(GameTestHelper helper) {
		cooks(helper, Gear.ORC_CURRY, Gear.ORC_MEAT, Items.CARROT, Items.POTATO, Items.BLAZE_POWDER);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 260)
	public void potRabbit(GameTestHelper helper) {
		cooks(helper, Gear.RABBIT_SOUP, Items.RABBIT, Gear.AZURE_SHARD, Items.BROWN_MUSHROOM);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 260)
	public void potCaveSoup(GameTestHelper helper) {
		cooks(helper, Gear.CAVE_SOUP, Items.RED_MUSHROOM, Gear.VENOM_FANG, Items.BROWN_MUSHROOM);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 260)
	public void potFeast(GameTestHelper helper) {
		cooks(helper, Gear.HERO_FEAST, Gear.ORC_STEAK, Items.COOKED_RABBIT, Items.GOLDEN_CARROT, Items.POTATO);
	}

	/** Tanpa api tidak matang; begitu api menyala baru mendidih. Bahan yang ditambah mengulang waktu masak. */
	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 700)
	public void potNeedsFire(GameTestHelper helper) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		CookingPotBlockEntity pot = place(helper, false);
		add(helper, player, Gear.ORC_MEAT, Items.CARROT, Items.POTATO);
		helper.runAfterDelay(220, () -> {
			helper.assertTrue(soup(helper) == Soup.RAW && pot.dish().isEmpty(), "matang tanpa api");
			helper.setBlock(FIRE, Blocks.CAMPFIRE);
		});
		helper.runAfterDelay(400, () -> add(helper, player, Items.BLAZE_POWDER));
		helper.runAfterDelay(450, () -> helper.assertTrue(pot.dish().isEmpty(), "bahan baru tidak mengulang waktu masak"));
		helper.runAfterDelay(620, () -> {
			helper.assertTrue(pot.dish().is(Gear.ORC_CURRY), "jadi " + pot.dish());
			helper.succeed();
		});
	}

	/** Bahan tidak hilang: ditolak saat penuh, bisa diambil lagi, dan jatuh saat panci dibongkar. Isi panci selamat sesudah dunia ditutup. */
	@GameTest(template = EMPTY_STRUCTURE)
	public void potKeepsItems(GameTestHelper helper) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		CookingPotBlockEntity pot = place(helper, true);
		ItemStack carrots = new ItemStack(Items.CARROT, 7);
		for (int i = 0; i < 7; i++) {
			click(helper, player, carrots);
		}
		helper.assertTrue(carrots.getCount() == 2, "wortel sisa " + carrots.getCount());
		ItemStack stone = new ItemStack(Items.STONE, 3);
		click(helper, player, stone);
		helper.assertTrue(stone.getCount() == 3, "batu ikut masuk");
		click(helper, player, ItemStack.EMPTY);
		helper.assertTrue(player.getMainHandItem().is(Items.CARROT) && player.getMainHandItem().getCount() == 1, "bahan tidak kembali");
		var registries = helper.getLevel().registryAccess();
		CookingPotBlockEntity copy = new CookingPotBlockEntity(pot.getBlockPos(), pot.getBlockState());
		copy.loadWithComponents(pot.saveWithoutMetadata(registries), registries);
		helper.assertTrue(copy.contents().stream().filter(s -> s.is(Items.CARROT)).count() == 4, "isi hilang sesudah disimpan");
		helper.getLevel().destroyBlock(helper.absolutePos(POT), true);
		helper.succeedWhen(() -> {
			for (Item item : List.of(Items.CARROT, Cooking.POT_ITEM)) {
				helper.assertItemEntityCountIs(item, POT, 3, item == Items.CARROT ? 4 : 1);
			}
		});
	}
}
