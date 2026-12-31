package com.mineadd.cooking;

import com.mineadd.test.Cases;
import com.mineadd.test.Rig;
import com.mineadd.Mineadd;
import com.mineadd.item.gear.Gear;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.function.Consumer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

/** Memotret stasiun masak dan layarnya, dengan klik lewat tombol sungguhan: models/alat/dapur.sh. Aktif hanya dengan -Dmineadd.autopilot=dapur. */
public class StationTour implements ClientModInitializer {
	private static final BlockPos ROOM = new BlockPos(0, 220, 0), STATION = ROOM.offset(0, 1, 5);
	private final Deque<Runnable> steps = new ArrayDeque<>();
	private int wait = 40, total;
	private boolean planned;
	private volatile boolean busy, failed;

	@Override
	public void onInitializeClient() {
		if ("dapur".equals(System.getProperty("mineadd.autopilot"))) {
			ClientTickEvents.END_CLIENT_TICK.register(this::tick);
		}
	}

	private void tick(Minecraft mc) {
		if (busy) {
			return;
		}
		if (++total > 20 * 220) {
			Mineadd.LOG.error("[dapur] GAGAL: waktu habis");
			Runtime.getRuntime().halt(1);
		}
		if (wait-- > 0 || mc.gui.overlay() != null) {
			return;
		}
		wait = 0;
		if (mc.level == null) {
			if (mc.gui.screen() instanceof TitleScreen) {
				mc.options.pauseOnLostFocus = false;
				mc.options.renderDistance().set(3);
				Rig.off(GameRules.ADVANCE_TIME, GameRules.SPAWN_MOBS);
				mc.createWorldOpenFlows().createFreshLevel("dapur", new LevelSettings("dapur", GameType.CREATIVE, new LevelSettings.DifficultySettings(Difficulty.PEACEFUL, false, false), true, WorldDataConfiguration.DEFAULT),
						new WorldOptions(20261225, false, false), access -> access.lookupOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT).value().createWorldDimensions(), mc.gui.screen());
				wait = 40;
			}
			return;
		}
		if (!planned) {
			planned = true;
			plan(mc);
		}
		steps.poll().run();
	}

	private void plan(Minecraft mc) {
		add(60, () -> server(mc, StationTour::room));
		look(mc, "blok-1", 0.5, 1.1, 2.9, 0, 22);
		look(mc, "blok-2", 2.6, 1.6, 3.2, 48, 28);
		look(mc, "blok-3", -1.1, 1.2, 3.5, -40, 30);
		add(10, () -> server(mc, p -> {
			// Dari kiri ke kanan layar: level 1, 5, dan 10
			int[] rank = {1, 5, 10};
			for (int i = 0; i < 3; i++) {
				BlockPos at = STATION.offset(-3 - i * 2, 0, 0);
				p.level().setBlockAndUpdate(at, Kitchen.STATION.defaultBlockState());
				CookingStationBlockEntity station = (CookingStationBlockEntity) p.level().getBlockEntity(at);
				station.furnish();
				station.setRank(rank[i]);
			}
		}));
		look(mc, "blok-3b", -4.5, 1.2, 1.9, 0, 14);
		look(mc, "blok-3c", -5.6, 1.1, 3.1, 25, 16);
		look(mc, "blok-4", 7, 1, 2.6, 0, 12);
		add(10, () -> server(mc, p -> {
			p.setGameMode(GameType.SURVIVAL);
			p.teleportTo(p.level(), ROOM.getX() + 0.5, ROOM.getY() + 1, ROOM.getZ() + 3, java.util.Set.of(), 0, 20, true);
			Item[] bag = {Kitchen.RICE, Items.EGG, Kitchen.CHILI, Kitchen.GARLIC, Gear.ORC_MEAT, Items.CARROT, Items.WHEAT, Items.DRIED_KELP, Items.BOWL, Items.PORKCHOP};
			for (int i = 0; i < bag.length; i++) {
				p.getInventory().setItem(9 + i, new ItemStack(bag[i], 12));
			}
			station(p).clearContent();
			p.openMenu(station(p));
		}));
		add(25, () -> { });
		add(5, () -> shot(mc, "layar-1-kosong"));
		add(5, () -> click(mc, "mineadd.station.recipes"));
		add(10, () -> {
			// Klik resep di daftar kanan: bahannya masuk, alatnya ditandai merah
			int i = index(mc, Kitchen.RAMEN), left = 6, top = (mc.gui.screen().height - 224) / 2;
			mc.gui.screen().mouseClicked(new net.minecraft.client.input.MouseButtonEvent(left + 222 + i % 5 * 18 + 8, top + 20 + i / 5 * 18 + 8, new net.minecraft.client.input.MouseButtonInfo(1, 0)), false);
		});
		add(25, () -> { });
		add(5, () -> shot(mc, "layar-2-alat-kurang"));
		add(10, () -> server(mc, p -> {
			station(p).furnish();
			station(p).setItem(CookingStationBlockEntity.FUEL, new ItemStack(Items.COAL, 9));
		}));
		add(5, () -> press(mc, CookingStationMenu.FILL + index(mc, Kitchen.RAMEN) * 2 + 1));
		add(5, () -> press(mc, CookingStationMenu.COOK));
		add(60, () -> { });
		add(5, () -> shot(mc, "layar-3a-memanaskan"));
		for (int i = 1; i <= 6; i++) {
			String name = "layar-3b-memasak-" + i;
			add(i == 6 ? 5 : 26, () -> shot(mc, name));
		}
		add(170, () -> { });
		add(5, () -> shot(mc, "layar-4-jadi"));
		add(5, () -> {
			CookingStationMenu menu = (CookingStationMenu) mc.player.containerMenu;
			ItemStack out = menu.slots.get(CookingStationBlockEntity.OUT).getItem();
			Mineadd.LOG.info("[dapur] jadi {}", out);
			failed |= !out.is(Kitchen.RAMEN);
			mc.player.closeContainer();
		});
		for (Method method : new Method[] {Method.FRY, Method.GRILL, Method.STEAM, Method.CUT}) {
			add(10, () -> server(mc, p -> {
				CookingStationBlockEntity station = station(p);
				station.clearContent();
				station.furnish();
				station.setItem(0, new ItemStack(Items.BEEF, 8));
				station.setItem(1, new ItemStack(Items.CARROT, 8));
				station.setItem(2, new ItemStack(Items.EGG, 8));
				p.openMenu(station);
			}));
			add(5, () -> press(mc, CookingStationMenu.METHOD + method.ordinal()));
			add(5, () -> press(mc, CookingStationMenu.COOK));
			add(method == Method.CUT ? 40 : 50, () -> { });
			for (int i = 1; i <= 3; i++) {
				String name = "masak-" + method.id() + "-" + i;
				add(18, () -> shot(mc, name));
			}
			add(5, () -> mc.player.closeContainer());
		}
		// Hidangan dari rumus: belum dikenal, ditinggal di api, diambil, lalu dikenal
		add(10, () -> server(mc, p -> {
			CookingStationBlockEntity station = station(p);
			station.clearContent();
			station.furnish();
			station.setItem(0, new ItemStack(Items.BEEF, 8));
			station.setItem(1, new ItemStack(Items.CARROT, 8));
			station.setItem(2, new ItemStack(Kitchen.PEPPER, 8));
			station.setItem(3, Kitchen.part(new Part(Mineadd.id("orc"), Part.Kind.LIVER, false), 8));
			p.openMenu(station);
		}));
		add(5, () -> press(mc, CookingStationMenu.METHOD + Method.BOIL.ordinal()));
		add(5, () -> shot(mc, "layar-4b-belum-dikenal"));
		add(560, () -> press(mc, CookingStationMenu.COOK));
		add(5, () -> shot(mc, "layar-4c-ditinggal"));
		add(10, () -> mc.gameMode.handleContainerInput(mc.player.containerMenu.containerId, CookingStationBlockEntity.OUT, 0, net.minecraft.world.inventory.ContainerInput.QUICK_MOVE, mc.player));
		add(5, () -> {
			failed |= mc.player.getInventory().getNonEquipmentItems().stream().noneMatch(s -> s.has(Kitchen.DISH) && s.get(Kitchen.DISH).id().equals("boil:meat+vegetable+pepper/mineadd:orc#liver"));
			shot(mc, "layar-4d-dikenal");
		});
		add(5, () -> server(mc, p -> station(p).setItem(2, new ItemStack(Items.SPIDER_EYE))));
		add(5, () -> {
			shot(mc, "layar-4e-beracun");
			mc.player.closeContainer();
		});
		// Layar upgrade: bahannya kurang, naik lewat tombol, lalu level tertinggi
		add(10, () -> server(mc, p -> {
			p.getInventory().clearContent();
			p.getInventory().add(new ItemStack(Items.COPPER_INGOT, 30));
			p.getInventory().add(new ItemStack(Items.IRON_INGOT, 5));
			p.openMenu(station(p));
		}));
		add(5, () -> click(mc, "mineadd.station.level.short"));
		add(5, () -> shot(mc, "layar-6-upgrade"));
		add(10, () -> click(mc, "mineadd.station.upgrade.do"));
		add(5, () -> {
			failed |= ((CookingStationMenu) mc.player.containerMenu).level() != 2;
			shot(mc, "layar-7-level-2");
		});
		add(10, () -> server(mc, p -> {
			station(p).setRank(9);
			for (ItemStack part : Upgrade.cost(10)) {
				p.getInventory().add(part.copy());
			}
		}));
		add(5, () -> shot(mc, "layar-8-level-9"));
		add(10, () -> click(mc, "mineadd.station.upgrade.do"));
		add(5, () -> shot(mc, "layar-9-level-10"));
		add(5, () -> mc.gui.screen().onClose());
		add(5, () -> {
			shot(mc, "layar-9b-kembali");
			failed |= !(mc.player.containerMenu instanceof CookingStationMenu);
			mc.player.closeContainer();
		});
		// Semua barang di tas, dan satu di tangan
		add(20, () -> server(mc, p -> {
			p.getInventory().clearContent();
			for (int i = 0; i < 36; i++) {
				Food[] food = Food.values();
				Method method = Method.values()[i % 5];
				Part.Kind kind = Part.Kind.values()[i % 5];
				p.getInventory().setItem(i, i >= 31 ? Kitchen.part(new Part(Mineadd.id("orc"), kind, i % 2 == 0), 1) : i == 30 ? new ItemStack(Kitchen.GRILL)
						: Kitchen.dish(new Dish(method, List.of(food[i % 9], food[(i + 4) % 9], food[9 + i % 8]), i % 4 == 0 ? new Part(Mineadd.id("orc"), kind, false) : null), 1));
			}
		}));
		add(5, () -> mc.gui.setScreen(new InventoryScreen(mc.player)));
		add(5, () -> shot(mc, "layar-5-tas"));
		add(20, () -> {
			if (failed) {
				Mineadd.LOG.error("[dapur] GAGAL");
				Runtime.getRuntime().halt(1);
			}
			Mineadd.LOG.info("[dapur] SEMUA LANGKAH LULUS");
			mc.stop();
		});
	}

	private static int index(Minecraft mc, Item dish) {
		List<StationRecipe> all = StationRecipe.all(mc.level);
		return all.indexOf(all.stream().filter(r -> r.result().is(dish)).findFirst().orElseThrow());
	}

	private static void press(Minecraft mc, int button) {
		mc.gameMode.handleInventoryButtonClick(mc.player.containerMenu.containerId, button);
	}

	private static void click(Minecraft mc, String key) {
		mc.gui.screen().children().stream().filter(c -> c instanceof AbstractWidget w && w.getMessage().getContents() instanceof TranslatableContents t && t.getKey().equals(key))
				.map(AbstractWidget.class::cast).findFirst().ifPresentOrElse(w -> mc.gui.screen().mouseClicked(new net.minecraft.client.input.MouseButtonEvent(w.getX() + 5, w.getY() + 5, new net.minecraft.client.input.MouseButtonInfo(1, 0)), false), () -> Mineadd.LOG.error("[dapur] tombol {} tidak ada", key));
	}

	private static CookingStationBlockEntity station(ServerPlayer p) {
		return (CookingStationBlockEntity) p.level().getBlockEntity(STATION);
	}

	private void look(Minecraft mc, String name, double x, double y, double z, float yaw, float pitch) {
		add(25, () -> server(mc, p -> p.teleportTo(p.level(), ROOM.getX() + x, ROOM.getY() + y, ROOM.getZ() + z, java.util.Set.of(), yaw, pitch, true)));
		add(1, () -> Rig.hide(true));
		add(2, () -> shot(mc, name));
		add(1, () -> Rig.hide(false));
	}

	private static void room(ServerPlayer p) {
		ServerLevel level = p.level().getServer().overworld();
		for (BlockPos at : BlockPos.betweenClosed(ROOM.offset(-9, 0, -2), ROOM.offset(11, 0, 9))) {
			level.setBlockAndUpdate(at, Blocks.POLISHED_ANDESITE.defaultBlockState());
		}
		for (BlockPos at : BlockPos.betweenClosed(ROOM.offset(-9, 1, 7), ROOM.offset(11, 4, 7))) {
			level.setBlockAndUpdate(at, Blocks.STONE_BRICKS.defaultBlockState());
		}
		var state = Kitchen.STATION.defaultBlockState().setValue(CookingStationBlock.FACING, Direction.NORTH);
		level.setBlockAndUpdate(STATION, state);
		station(p).furnish();
		station(p).setItem(0, new ItemStack(Items.BEEF, 4));
		station(p).setItem(1, new ItemStack(Items.POTATO, 4));
		station(p).toggle();
		level.setBlockAndUpdate(STATION.offset(-3, 0, 0), state); // tanpa alat, padam
		// Tanaman dari muda sampai matang
		Block[] crops = {Kitchen.PEPPER_CROP, Kitchen.SHALLOT_CROP, Kitchen.GINGER_CROP, Kitchen.TURMERIC_CROP, Kitchen.CINNAMON_CROP};
		for (int i = 0; i < crops.length; i++) {
			for (int k = 0; k < 4; k++) {
				BlockPos at = ROOM.offset(5 + k, 0, 6 - i);
				level.setBlock(at, Blocks.FARMLAND.defaultBlockState(), 2);
				level.setBlock(at.above(), ((CropBlock) crops[i]).getStateForAge(new int[] {0, 3, 5, 7}[k]), 2);
			}
		}
		Cases.time(level, 6000);
	}

	private void add(int after, Runnable step) {
		steps.add(() -> {
			step.run();
			wait = after;
		});
	}

	private void server(Minecraft mc, Consumer<ServerPlayer> action) {
		var server = mc.getSingleplayerServer();
		busy = true;
		server.execute(() -> {
			try {
				action.accept(server.getPlayerList().getPlayer(mc.player.getUUID()));
			} catch (Exception e) {
				Mineadd.LOG.error("[dapur] GAGAL", e);
				failed = true;
			}
			busy = false;
		});
	}

	private static void shot(Minecraft mc, String name) {
		mc.gui.toastManager().clear();
		Screenshot.grab(mc.gameDirectory, name + ".png", mc.gameRenderer.mainRenderTarget(), 1, text -> Mineadd.LOG.info("[dapur] foto {}", name));
	}
}
