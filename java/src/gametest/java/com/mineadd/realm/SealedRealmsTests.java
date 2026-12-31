package com.mineadd.realm;

import net.minecraft.world.entity.EntityTypes;
import com.mineadd.test.Cases;
import com.mineadd.Mineadd;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.animal.equine.Horse;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EndPortalFrameBlock;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Nether dan End tertutup dari semua arah, bisa dibuka lagi, dan bahannya punya sumber lain. Memakai gamerule satu server, jadi tiap tes punya batch sendiri. */
public class SealedRealmsTests {
	private static void open(MinecraftServer server, boolean open) {
		server.getGameRules().set(SealedRealms.OPEN, open, server);
	}

	/** Bingkai obsidian 4x5 lalu api di dalamnya. */
	private static boolean lights(GameTestHelper helper) {
		for (int x = 0; x < 4; x++) {
			for (int y = 1; y < 6; y++) {
				helper.setBlock(x, y, 2, x == 0 || x == 3 || y == 1 || y == 5 ? Blocks.OBSIDIAN : Blocks.AIR);
			}
		}
		helper.setBlock(1, 2, 2, Blocks.FIRE);
		return helper.getBlockState(new BlockPos(1, 3, 2)).is(Blocks.NETHER_PORTAL);
	}

	@GameTest(environment = Cases.BATCH + "tertutup_portal", maxTicks = 100)
	public void portalsStayDead(GameTestHelper helper) {
		helper.assertTrue(!lights(helper), "bingkai obsidian masih menyala jadi portal");
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		BlockPos frame = new BlockPos(5, 1, 5);
		helper.setBlock(frame, Blocks.END_PORTAL_FRAME);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.ENDER_EYE, 3));
		BlockPos at = helper.absolutePos(frame);
		player.getMainHandItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(at), net.minecraft.core.Direction.UP, at, false)));
		helper.assertTrue(player.getMainHandItem().getCount() == 3 && !helper.getBlockState(frame).getValue(EndPortalFrameBlock.HAS_EYE), "mata ender terpasang di portal yang mati");
		open(helper.getLevel().getServer(), true);
		player.level().getServer().getPlayerList().remove(player);
		boolean lit = lights(helper);
		open(helper.getLevel().getServer(), false);
		helper.assertTrue(lit, "gamerule tidak membuka portal lagi");
		helper.succeed();
	}

	@GameTest(environment = Cases.BATCH + "tertutup_masuk", maxTicks = 100)
	public void nobodyGetsIn(GameTestHelper helper) {
		MinecraftServer server = helper.getLevel().getServer();
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		for (ResourceKey<Level> key : List.of(Level.NETHER, Level.END)) {
			player.teleportTo(server.getLevel(key), 0, 100, 0, java.util.Set.of(), 0, 0, true);
			helper.assertTrue(player.level().dimension() == Level.OVERWORLD, "masih bisa masuk " + key.identifier());
		}
		server.getPlayerList().remove(player);
		helper.succeed();
	}

	private void broughtHome(GameTestHelper helper, ResourceKey<Level> key) {
		MinecraftServer server = helper.getLevel().getServer();
		ServerLevel away = server.getLevel(key);
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.getInventory().add(new ItemStack(Items.DIAMOND, 5));
		open(server, true);
		player.teleportTo(away, 0.5, 100, 0.5, java.util.Set.of(), 0, 0, true);
		boolean inside = player.level() == away;
		// Titik respawn di dimensi yang sama, seperti pemain yang memakai jangkar respawn
		player.setRespawnPosition(new ServerPlayer.RespawnConfig(net.minecraft.world.level.storage.LevelData.RespawnData.of(key, new BlockPos(0, 100, 0), 0, 0), true), false);
		Horse horse = EntityTypes.HORSE.create(away, net.minecraft.world.entity.EntitySpawnReason.EVENT);
		horse.snapTo(0.5, 100, 0.5);
		horse.setTamed(true);
		away.addFreshEntity(horse);
		boolean riding = player.startRiding(horse, true, true);
		player.igniteForSeconds(20);
		open(server, false);
		helper.assertTrue(inside && riding, "tes tidak sampai ke " + key.identifier());
		helper.runAfterDelay(5, () -> {
			helper.assertTrue(player.level().dimension() == Level.OVERWORLD, "pemain tertinggal di " + player.level().dimension().identifier());
			helper.assertTrue(player.isAlive() && !player.isOnFire() && !player.isInWall(), "pemain tidak selamat");
			helper.assertTrue(player.getInventory().countItem(Items.DIAMOND) == 5, "isi tas hilang");
			helper.assertTrue(player.getRootVehicle() instanceof Horse, "kudanya tertinggal");
			helper.assertTrue(player.getRespawnConfig() == null || player.getRespawnConfig().respawnData().dimension() == Level.OVERWORLD, "titik respawn masih di " + key.identifier());
			player.getRootVehicle().discard();
			server.getPlayerList().remove(player);
			helper.succeed();
		});
	}

	@GameTest(environment = Cases.BATCH + "tertutup_nether", maxTicks = 100)
	public void netherPlayerBroughtHome(GameTestHelper helper) {
		broughtHome(helper, Level.NETHER);
	}

	@GameTest(environment = Cases.BATCH + "tertutup_end", maxTicks = 100)
	public void endPlayerBroughtHome(GameTestHelper helper) {
		broughtHome(helper, Level.END);
	}

	/** Semua bahan pengganti benar-benar keluar dari tabelnya, dan semua resepnya terbaca. */
	@GameTest(environment = Cases.BATCH + "tertutup_bahan", maxTicks = 100)
	public void materialsHaveNewSources(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		MinecraftServer server = level.getServer();
		Set<Item> found = new java.util.HashSet<>();
		for (String name : List.of("lost_miner", "shard_archer", "spore_creeper", "cinder_skeleton", "ember_hound", "magma_creeper", "soul_lantern", "coral_crab")) {
			var victim = helper.spawnWithNoFreeWill(EntityTypes.PIG, new BlockPos(1, 2, 1));
			var params = new LootParams.Builder(level).withParameter(LootContextParams.THIS_ENTITY, victim).withParameter(LootContextParams.ORIGIN, victim.position())
					.withParameter(LootContextParams.DAMAGE_SOURCE, level.damageSources().generic()).create(LootContextParamSets.ENTITY);
			roll(server, "entities/" + name, params, found);
		}
		var chest = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, Vec3.ZERO).create(LootContextParamSets.CHEST);
		roll(server, "chests/cave_deep", chest, found);
		roll(server, "chests/hydra_abyss", chest, found);
		var missing = Stream.of(Items.QUARTZ, Items.NETHER_WART, Items.BLAZE_ROD, Items.BLAZE_POWDER, Items.WITHER_SKELETON_SKULL, Items.MAGMA_CREAM, Items.GHAST_TEAR, Items.SOUL_SAND,
				Items.SHULKER_SHELL, Items.DRAGON_BREATH, Items.NETHERITE_SCRAP, Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE, Items.ELYTRA).filter(i -> !found.contains(i)).toList();
		helper.assertTrue(missing.isEmpty(), "tidak pernah keluar: " + missing);
		Set<Item> made = server.getRecipeManager().getRecipes().stream().filter(r -> r.id().identifier().getNamespace().equals(Mineadd.ID) && r.id().identifier().getPath().startsWith("sealed/"))
				.map(r -> Cases.result(r.value(), helper.getLevel()).getItem()).collect(Collectors.toSet());
		helper.assertTrue(made.equals(Set.of(Items.NETHERRACK, Items.BLACKSTONE, Items.SOUL_SAND, Items.SOUL_SOIL, Items.END_STONE, Items.CRIMSON_NYLIUM, Items.WARPED_NYLIUM,
				Items.CRIMSON_FUNGUS, Items.WARPED_FUNGUS, Items.CHORUS_FLOWER, Items.QUARTZ)), "resep pengganti: " + made);
		helper.assertTrue(server.getAdvancements().get(net.minecraft.resources.Identifier.withDefaultNamespace("story/enter_the_nether")).value().display().orElseThrow().hidden(), "pencapaian Nether masih terlihat");
		helper.succeed();
	}

	private static void roll(MinecraftServer server, String table, LootParams params, Set<Item> found) {
		var loot = server.reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE, Mineadd.id(table)));
		for (int i = 0; i < 600; i++) {
			loot.getRandomItems(params, i).forEach(s -> found.add(s.getItem()));
		}
	}
}
