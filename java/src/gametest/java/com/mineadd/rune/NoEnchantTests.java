package com.mineadd.rune;

import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Unit;
import net.minecraft.world.Difficulty;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.providers.VanillaEnchantmentProviders;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.VillagerTrade;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Tidak ada jalan untuk mendapat enchant baru, tapi benda yang sudah berenchant tidak rusak. */
public class NoEnchantTests {
	private static Holder<Enchantment> sharpness(ServerLevel level) {
		return level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SHARPNESS);
	}

	private static ItemStack sharp(ServerLevel level, int power) {
		ItemStack sword = new ItemStack(Items.IRON_SWORD);
		sword.enchant(sharpness(level), power);
		return sword;
	}

	private static boolean magic(ItemStack stack) {
		return stack.isEnchanted() || stack.is(Items.ENCHANTED_BOOK);
	}

	@GameTest(maxTicks = 200)
	public void lootIsPlain(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		var tables = level.getServer().reloadableRegistries();
		int tried = 0, items = 0, books = 0;
		for (Identifier id : tables.lookup().lookupOrThrow(Registries.LOOT_TABLE).listElementIds().map(ResourceKey::identifier).toList()) {
			boolean fishing = id.getPath().startsWith("gameplay/fishing"), gear = id.getPath().startsWith("equipment/");
			if (!id.getPath().startsWith("chests/") && !fishing && !gear) {
				continue;
			}
			tried++;
			LootTable table = tables.getLootTable(ResourceKey.create(Registries.LOOT_TABLE, id));
			LootParams.Builder params = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(helper.absolutePos(BlockPos.ZERO)));
			if (fishing) {
				params.withParameter(LootContextParams.TOOL, new ItemStack(Items.FISHING_ROD));
			} else if (gear) {
				params.withParameter(LootContextParams.THIS_ENTITY, helper.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL));
			}
			for (int i = 0; i < 40; i++) {
				for (ItemStack stack : table.getRandomItems(params.create(fishing ? LootContextParamSets.FISHING : gear ? LootContextParamSets.EQUIPMENT : LootContextParamSets.CHEST))) {
					helper.assertTrue(!magic(stack), id + " memberi " + stack + " berenchant");
					items++;
					books += stack.is(Items.BOOK) ? 1 : 0;
				}
			}
		}
		helper.assertTrue(tried > 50 && items > 5000 && books > 20, tried + " tabel, " + items + " benda, " + books + " buku");
		helper.succeed();
	}

	@GameTest(maxTicks = 200)
	public void villagersSellPlainThings(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		Villager villager = helper.spawn(EntityTypes.VILLAGER, new BlockPos(1, 1, 1));
		LootContext context = new LootContext.Builder(new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, villager.position()).withParameter(LootContextParams.THIS_ENTITY, villager)
				.withParameter(LootContextParams.ADDITIONAL_COST_COMPONENT_ALLOWED, Unit.INSTANCE).create(LootContextParamSets.VILLAGER_TRADE)).create(java.util.Optional.empty());
		List<String> sold = new ArrayList<>();
		for (Holder.Reference<VillagerTrade> trade : level.registryAccess().lookupOrThrow(Registries.VILLAGER_TRADE).listElements().toList()) {
			String id = trade.key().identifier().getPath();
			MerchantOffer offer = trade.value().getOffer(context);
			if (offer != null) {
				helper.assertTrue(!magic(offer.getResult()), id + " menjual " + offer.getResult());
				sold.add(id);
			}
			helper.assertTrue(!id.contains("enchanted_book") || offer == null, id + " masih ada");
		}
		helper.assertTrue(sold.contains("armorer/4/emerald_enchanted_diamond_leggings") && sold.contains("fletcher/4/emerald_enchanted_bow"), "barang bagus ikut hilang: " + sold);
		// Dagangan yang tersimpan dari world lama
		villager.getOffers().clear();
		villager.getOffers().add(new MerchantOffer(new ItemCost(Items.EMERALD), new ItemStack(Items.ENCHANTED_BOOK), 3, 1, 0));
		villager.getOffers().add(new MerchantOffer(new ItemCost(Items.EMERALD), sharp(level, 3), 3, 1, 0));
		var offers = villager.getOffers();
		helper.assertTrue(offers.size() == 1 && offers.getFirst().getResult().is(Items.IRON_SWORD) && !offers.getFirst().getResult().isEnchanted(), "dagangan lama: " + offers.size());
		villager.discard();
		helper.succeed();
	}

	@GameTest(maxTicks = 100)
	public void tableAndAnvilRefuse(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		var recipes = level.getServer().getRecipeManager();
		helper.assertTrue(recipes.byKey(ResourceKey.<Recipe<?>>create(Registries.RECIPE, Identifier.withDefaultNamespace("enchanting_table"))).isEmpty()
				&& recipes.byKey(ResourceKey.<Recipe<?>>create(Registries.RECIPE, Identifier.withDefaultNamespace("anvil"))).isPresent(), "resep meja enchant");
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		try {
			BlockPos spot = new BlockPos(2, 1, 2), at = helper.absolutePos(spot);
			helper.setBlock(spot, Blocks.ENCHANTING_TABLE);
			level.getBlockState(at).useWithoutItem(level, player, new BlockHitResult(Vec3.atCenterOf(at), net.minecraft.core.Direction.UP, at, false));
			helper.assertTrue(player.containerMenu == player.inventoryMenu, "meja enchant terbuka");

			AnvilMenu anvil = new AnvilMenu(1, player.getInventory(), ContainerLevelAccess.create(level, at));
			ItemStack book = new ItemStack(Items.ENCHANTED_BOOK);
			EnchantmentHelper.updateEnchantments(book, e -> e.set(sharpness(level), 4));
			anvil.getSlot(0).set(new ItemStack(Items.IRON_SWORD));
			anvil.getSlot(1).set(book);
			anvil.setItemName("Coba");
			helper.assertTrue(anvil.getSlot(2).getItem().isEmpty(), "buku enchant diterima: " + anvil.getSlot(2).getItem());
			// Memperbaiki: enchant lama tetap, milik benda kedua tidak ikut
			ItemStack worn = sharp(level, 1), other = sharp(level, 5);
			worn.setDamageValue(200);
			anvil.getSlot(0).set(worn);
			anvil.getSlot(1).set(other);
			ItemStack fixed = anvil.getSlot(2).getItem();
			helper.assertTrue(fixed.getDamageValue() < 200 && EnchantmentHelper.getItemEnchantmentLevel(sharpness(level), fixed) == 1 && fixed.get(DataComponents.CUSTOM_NAME) != null, "perbaikan: " + fixed);
		} finally {
			player.discard();
		}
		helper.succeed();
	}

	@GameTest(maxTicks = 100)
	public void mobsWearPlainGear(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		DifficultyInstance hard = new DifficultyInstance(Difficulty.HARD, 10_000_000, 10_000_000, 1);
		ItemStack sword = new ItemStack(Items.IRON_SWORD), axe = new ItemStack(Items.DIAMOND_AXE);
		for (int i = 0; i < 20; i++) {
			EnchantmentHelper.enchantItemFromProvider(sword, level.registryAccess(), VanillaEnchantmentProviders.MOB_SPAWN_EQUIPMENT, hard, level.getRandom());
			EnchantmentHelper.enchantItemFromProvider(sword, level.registryAccess(), VanillaEnchantmentProviders.RAID_VINDICATOR, hard, level.getRandom());
		}
		EnchantmentHelper.enchantItemFromProvider(axe, level.registryAccess(), VanillaEnchantmentProviders.ENDERMAN_LOOT_DROP, hard, level.getRandom());
		helper.assertTrue(!sword.isEnchanted() && axe.isEnchanted(), "mob " + sword.isEnchanted() + ", enderman " + axe.isEnchanted());
		helper.succeed();
	}
}
