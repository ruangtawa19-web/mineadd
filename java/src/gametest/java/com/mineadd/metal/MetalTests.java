package com.mineadd.metal;

import net.minecraft.world.entity.EntityTypes;
import com.mineadd.test.Cases;
import com.mineadd.Mineadd;
import com.mineadd.dungeon.DungeonEvents;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalBlockTags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Bijih langka, beliung, pedang, dan Tungku Lebur. */
public class MetalTests {
	private static ServerPlayer miner(GameTestHelper helper, ItemStack tool) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		Vec3 at = helper.absoluteVec(new Vec3(4.5, 2, 0.5));
		player.snapTo(at.x, at.y, at.z, 0, 0); // menghadap +z
		player.setYHeadRot(0); // arah kepalanya diacak saat pemain dibuat
		player.setGameMode(GameType.SURVIVAL);
		player.setItemInHand(InteractionHand.MAIN_HAND, tool);
		return player;
	}

	private static int dropped(GameTestHelper helper, Item item) {
		return helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(BlockPos.ZERO)).inflate(12), e -> e.getItem().is(item)).stream().mapToInt(e -> e.getItem().getCount()).sum();
	}

	@GameTest(maxTicks = 100)
	public void everythingIsObtainable(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		var recipes = level.recipeAccess();
		var access = level.registryAccess();
		// Tungku biasa tidak boleh lagi mengeluarkan ingot dari bijih
		Map<Item, Item> blooms = Map.of(Items.RAW_IRON, Metals.IRON_BLOOM, Items.IRON_ORE, Metals.IRON_BLOOM, Items.DEEPSLATE_IRON_ORE, Metals.IRON_BLOOM, Items.RAW_GOLD, Metals.GOLD_BLOOM,
				Items.NETHER_GOLD_ORE, Metals.GOLD_BLOOM, Items.RAW_COPPER, Metals.COPPER_BLOOM);
		blooms.forEach((from, to) -> {
			for (var type : List.of(RecipeType.SMELTING, RecipeType.BLASTING)) {
				var made = recipes.getRecipeFor(type, new SingleRecipeInput(new ItemStack(from)), level).orElseThrow().value().assemble(new SingleRecipeInput(new ItemStack(from)));
				helper.assertTrue(made.is(to), from + " di " + type + " jadi " + made);
			}
		});
		for (var type : List.of(RecipeType.SMELTING, RecipeType.BLASTING)) {
			for (var r : recipes.getAllOfType(type)) {
				Item made = Cases.result(r.value(), helper.getLevel()).getItem();
				helper.assertFalse(List.of(Items.IRON_INGOT, Items.GOLD_INGOT, Items.COPPER_INGOT).contains(made), r.id() + " masih mengeluarkan ingot");
			}
		}
		helper.assertTrue(recipes.getAllOfType(SmelterRecipe.TYPE).size() == 3 + Metal.values().length, "resep lebur " + recipes.getAllOfType(SmelterRecipe.TYPE).size());
		for (Item item : Metals.items()) {
			boolean mined = Metals.RAW.containsValue(item);
			boolean made = recipes.getRecipes().stream().anyMatch(r -> Cases.result(r.value(), helper.getLevel()).is(item));
			helper.assertTrue(mined != made, item + " tidak bisa dibuat");
		}
		for (Block ore : Metals.ores()) {
			var state = ore.defaultBlockState();
			helper.assertTrue(state.is(ConventionalBlockTags.ORES) && state.is(BlockTags.MINEABLE_WITH_PICKAXE), "tag " + ore);
			boolean iron = new ItemStack(Items.IRON_PICKAXE).isCorrectToolForDrops(state), diamond = new ItemStack(Items.DIAMOND_PICKAXE).isCorrectToolForDrops(state);
			Metal metal = List.of(Metal.values()).stream().filter(m -> BuiltInRegistries.BLOCK.getKey(ore).getPath().contains(m.id)).findFirst().orElseThrow();
			helper.assertTrue(diamond && iron != metal.high && !new ItemStack(Items.STONE_PICKAXE).isCorrectToolForDrops(state), "alat untuk " + ore);
			var drops = Block.getDrops(state, level, helper.absolutePos(BlockPos.ZERO), null, null, new ItemStack(Items.DIAMOND_PICKAXE));
			helper.assertTrue(drops.size() == 1 && drops.getFirst().is(Metals.RAW.get(metal)), ore + " menjatuhkan " + drops);
		}
		helper.assertTrue(Metals.MYTHRIL_ORE.defaultBlockState().is(DungeonEvents.MINEABLE) && !Blocks.STONE.defaultBlockState().is(DungeonEvents.MINEABLE), "tag dungeon");
		helper.succeed();
	}

	@GameTest(maxTicks = 100)
	public void oresStayInTheirBiomes(GameTestHelper helper) {
		Map<String, List<String>> home = Map.of("glacium", List.of("frozen_peaks", "jagged_peaks", "snowy_slopes"), "solarite", List.of("desert", "badlands", "wooded_badlands"),
				"viridium", List.of("lush_caves"), "abyssite", List.of("deep_dark"), "infernite", List.of("eroded_badlands"), "astralite", List.of("mushroom_fields"));
		for (var biome : helper.getLevel().registryAccess().lookupOrThrow(Registries.BIOME).listElements().toList()) {
			var steps = biome.value().getGenerationSettings().features();
			int step = GenerationStep.Decoration.UNDERGROUND_ORES.ordinal();
			home.forEach((metal, biomes) -> {
				boolean has = steps.size() > step && steps.get(step).stream().anyMatch(f -> f.is(Mineadd.id("ore/" + metal)));
				boolean should = biome.key().identifier().getNamespace().equals("minecraft") && biomes.contains(biome.key().identifier().getPath());
				helper.assertTrue(has == should, metal + " di " + biome.key().identifier() + ": " + has);
			});
		}
		helper.succeed();
	}

	@GameTest(maxTicks = 700)
	public void smelterRefines(GameTestHelper helper) {
		BlockPos at = new BlockPos(1, 2, 1), rare = new BlockPos(3, 2, 1);
		helper.setBlock(at, Metals.SMELTER);
		helper.setBlock(rare, Metals.SMELTER);
		SmelterBlockEntity iron = helper.getBlockEntity(at, SmelterBlockEntity.class), star = helper.getBlockEntity(rare, SmelterBlockEntity.class);
		// Tiga besi kasar cukup untuk satu ingot saja; satu harus tersisa
		iron.setItem(SmelterBlockEntity.METAL, new ItemStack(Metals.IRON_BLOOM, 3));
		iron.setItem(SmelterBlockEntity.MIX, new ItemStack(Items.CHARCOAL, 5));
		iron.setItem(SmelterBlockEntity.FUEL, new ItemStack(Items.LAVA_BUCKET));
		star.setItem(SmelterBlockEntity.METAL, new ItemStack(Metals.RAW.get(Metal.GLACIUM), 2));
		star.setItem(SmelterBlockEntity.MIX, new ItemStack(Items.IRON_INGOT));
		star.setItem(SmelterBlockEntity.FUEL, new ItemStack(Items.COAL));
		helper.assertTrue(iron.canPlaceItemThroughFace(SmelterBlockEntity.METAL, new ItemStack(Metals.IRON_BLOOM), Direction.UP) && !iron.canPlaceItem(SmelterBlockEntity.METAL, new ItemStack(Items.RAW_IRON))
				&& !iron.canPlaceItem(SmelterBlockEntity.OUT, new ItemStack(Items.IRON_INGOT)), "isi slot");
		helper.runAfterDelay(190, () -> helper.assertTrue(iron.getItem(SmelterBlockEntity.OUT).isEmpty(), "terlalu cepat"));
		helper.runAfterDelay(430, () -> {
			ItemStack out = iron.getItem(SmelterBlockEntity.OUT), made = star.getItem(SmelterBlockEntity.OUT);
			helper.assertTrue(out.is(Items.IRON_INGOT) && out.getCount() == 1 && iron.getItem(SmelterBlockEntity.METAL).getCount() == 1 && iron.getItem(SmelterBlockEntity.MIX).getCount() == 4, "besi: " + out + iron.getItem(0));
			helper.assertTrue(iron.getItem(SmelterBlockEntity.FUEL).is(Items.BUCKET), "ember hilang");
			helper.assertTrue(made.is(Metals.INGOTS.get(Metal.GLACIUM)) && star.getItem(SmelterBlockEntity.METAL).isEmpty() && star.getItem(SmelterBlockEntity.MIX).isEmpty(), "glasium: " + made);
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 100)
	public void shiftClickKeepsEverything(GameTestHelper helper) {
		BlockPos at = new BlockPos(1, 2, 1);
		helper.setBlock(at, Metals.SMELTER);
		SmelterBlockEntity smelter = helper.getBlockEntity(at, SmelterBlockEntity.class);
		ServerPlayer player = miner(helper, ItemStack.EMPTY);
		player.getInventory().setItem(9, new ItemStack(Items.COAL, 10));
		player.getInventory().setItem(10, new ItemStack(Metals.GOLD_BLOOM, 7));
		player.getInventory().setItem(11, new ItemStack(Items.COAL, 5));
		player.getInventory().setItem(12, new ItemStack(Items.DIRT, 3));
		SmelterMenu menu = (SmelterMenu) smelter.createMenu(1, player.getInventory());
		for (int i = 4; i < 8; i++) {
			menu.quickMoveStack(player, i);
		}
		String now = smelter.getItem(0) + " " + smelter.getItem(1) + " " + smelter.getItem(2);
		boolean right = smelter.getItem(0).getCount() == 7 && smelter.getItem(1).getCount() == 5 && smelter.getItem(2).getCount() == 10 && player.getInventory().countItem(Items.DIRT) == 3;
		for (int i = 0; i < 3; i++) {
			menu.quickMoveStack(player, i);
		}
		boolean back = smelter.isEmpty() && player.getInventory().countItem(Items.COAL) == 15 && player.getInventory().countItem(Metals.GOLD_BLOOM) == 7;
		player.discard();
		helper.assertTrue(right, now);
		helper.assertTrue(back, "barang hilang saat dikembalikan");
		helper.succeed();
	}

	private static void wall(GameTestHelper helper, Block block) {
		BlockPos.betweenClosed(2, 1, 3, 6, 5, 4).forEach(p -> helper.setBlock(p, block));
	}

	@GameTest(environment = Cases.BATCH + "metal_pickaxe", maxTicks = 100)
	public void pickaxePerks(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		wall(helper, Blocks.STONE);
		helper.setBlock(5, 4, 3, Blocks.FURNACE);
		helper.setBlock(3, 2, 3, Blocks.OBSIDIAN);
		ItemStack wide = new ItemStack(Metals.PICKAXES.get(Metal.ABYSSITE));
		ServerPlayer player = miner(helper, wide);
		player.gameMode.destroyBlock(helper.absolutePos(new BlockPos(4, 3, 3)));
		long gone = BlockPos.betweenClosedStream(2, 1, 3, 6, 5, 4).filter(p -> helper.getBlockState(p).isAir()).count();
		String left = BlockPos.betweenClosedStream(3, 2, 3, 5, 4, 3).filter(p -> !helper.getBlockState(p).isAir()).map(p -> p.toShortString() + " " + helper.getBlockState(p)).toList().toString();
		int worn = wide.getDamageValue();
		boolean kept = helper.getBlockState(new BlockPos(5, 4, 3)).is(Blocks.FURNACE) && helper.getBlockState(new BlockPos(3, 2, 3)).is(Blocks.OBSIDIAN);
		wall(helper, Blocks.STONE);
		player.setShiftKeyDown(true);
		player.gameMode.destroyBlock(helper.absolutePos(new BlockPos(4, 3, 3)));
		long single = BlockPos.betweenClosedStream(2, 1, 3, 6, 5, 4).filter(p -> helper.getBlockState(p).isAir()).count();
		player.setShiftKeyDown(false);

		// Lava di belakang blok membeku
		wall(helper, Blocks.STONE);
		helper.setBlock(4, 3, 4, Blocks.LAVA);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Metals.PICKAXES.get(Metal.GLACIUM)));
		player.gameMode.destroyBlock(helper.absolutePos(new BlockPos(4, 3, 3)));
		boolean frozen = helper.getBlockState(new BlockPos(4, 3, 4)).is(Blocks.OBSIDIAN);

		ItemStack leaf = new ItemStack(Metals.PICKAXES.get(Metal.VIRIDIUM));
		leaf.setDamageValue(100);
		player.setItemInHand(InteractionHand.MAIN_HAND, leaf);
		helper.setBlock(4, 3, 3, Blocks.IRON_ORE);
		player.gameMode.destroyBlock(helper.absolutePos(new BlockPos(4, 3, 3)));
		int healed = 101 - leaf.getDamageValue();

		// Infernit: berlebih tanpa Silk Touch, tepat satu dengan Silk Touch
		ItemStack fire = new ItemStack(Metals.PICKAXES.get(Metal.INFERNITE)), silk = fire.copy();
		silk.enchant(level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SILK_TOUCH), 1);
		int[] got = new int[2];
		for (int i = 0; i < 2; i++) {
			player.setItemInHand(InteractionHand.MAIN_HAND, i == 0 ? fire : silk);
			for (int n = 0; n < 60; n++) {
				helper.setBlock(4, 3, 3, Metals.GLACIUM_ORE);
				player.gameMode.destroyBlock(helper.absolutePos(new BlockPos(4, 3, 3)));
			}
			got[i] = dropped(helper, i == 0 ? Metals.RAW.get(Metal.GLACIUM) : Metals.GLACIUM_ORE.asItem());
		}
		level.getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(BlockPos.ZERO)).inflate(12)).forEach(ItemEntity::discard);
		player.discard();
		helper.assertTrue(gone == 7 && worn == 7 && kept, "3x3 menghancurkan " + gone + ", aus " + worn + ", tungku dan obsidian utuh " + kept + ", tersisa " + left);
		helper.assertTrue(single == 1, "jongkok menghancurkan " + single);
		helper.assertTrue(frozen, "lava tidak membeku");
		helper.assertTrue(healed == MetalPickaxe.REPAIR, "pulih " + healed);
		helper.assertTrue(got[0] > 65 && got[0] < 105 && got[1] == 60, "infernit " + got[0] + ", silk " + got[1]);
		helper.succeed();
	}

	@GameTest(environment = Cases.BATCH + "metal_sword", maxTicks = 100)
	public void swordPerks(GameTestHelper helper) {
		ServerPlayer player = miner(helper, ItemStack.EMPTY);
		LivingEntity husk = helper.spawnWithNoFreeWill(EntityTypes.HUSK, new BlockPos(4, 2, 3)), beside = helper.spawnWithNoFreeWill(EntityTypes.HUSK, new BlockPos(5, 2, 3));
		LivingEntity cow = helper.spawnWithNoFreeWill(EntityTypes.COW, new BlockPos(3, 2, 3));
		for (Metal metal : Metal.values()) {
			ItemStack sword = new ItemStack(Metals.SWORDS.get(metal));
			husk.setHealth(20);
			sword.getItem().hurtEnemy(sword, husk, player);
			if (metal == Metal.SOLARITE) {
				helper.assertTrue(husk.getHealth() < 20, "solarit tidak melukai mayat hidup");
				sword.getItem().hurtEnemy(sword, cow, player);
			}
		}
		boolean effects = husk.hasEffect(MobEffects.SLOWNESS) && husk.hasEffect(MobEffects.LEVITATION) && husk.isOnFire();
		boolean shock = beside.getHealth() < 20 && cow.getHealth() == cow.getMaxHealth();
		player.discard();
		helper.assertTrue(effects, "efek pedang tidak lengkap: " + husk.getActiveEffects());
		helper.assertTrue(shock, "gelombang abisit: husk " + beside.getHealth() + ", sapi " + cow.getHealth());
		helper.succeed();
	}
}
