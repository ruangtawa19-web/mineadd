package com.mineadd.lab;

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
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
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
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

/** Memotret ketiga stasiun dan layarnya sambil memakainya lewat klik sungguhan: models/alat/matriks.sh. Aktif hanya dengan -Dmineadd.autopilot=matriks. */
public class LabTour implements ClientModInitializer {
	private static final BlockPos ROOM = new BlockPos(0, 100, 0), MEGA = ROOM.offset(2, 1, 5), MASTER = ROOM.offset(0, 1, 5), SMELTER = ROOM.offset(-2, 1, 5);
	private final Deque<Runnable> steps = new ArrayDeque<>();
	private int wait = 40, total;
	private boolean planned;
	private volatile boolean busy, failed;

	@Override
	public void onInitializeClient() {
		if ("matriks".equals(System.getProperty("mineadd.autopilot"))) {
			ClientTickEvents.END_CLIENT_TICK.register(this::tick);
		}
	}

	private void tick(Minecraft mc) {
		mc.gui.toastManager().clear();
		if (busy) {
			return;
		}
		if (++total > 20 * 200) {
			Mineadd.LOG.error("[matriks] GAGAL: waktu habis");
			Runtime.getRuntime().halt(1);
		}
		if (wait-- > 0 || mc.gui.overlay() != null) {
			return;
		}
		wait = 0;
		if (mc.level == null) {
			if (mc.gui.screen() instanceof TitleScreen) {
				mc.options.pauseOnLostFocus = false;
				mc.options.renderDistance().set(4);
				Rig.off(GameRules.ADVANCE_TIME, GameRules.SPAWN_MOBS);
				mc.createWorldOpenFlows().createFreshLevel("matriks", new LevelSettings("matriks", GameType.CREATIVE, new LevelSettings.DifficultySettings(Difficulty.PEACEFUL, false, false), true, WorldDataConfiguration.DEFAULT),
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
		add(60, () -> server(mc, LabTour::room));
		add(1, () -> Rig.hide(true));
		add(1, () -> shot(mc, "ruang"));
		add(30, () -> server(mc, p -> p.teleportTo(p.level(), MASTER.getX() + 0.5, MASTER.getY() + 1, MASTER.getZ() - 1.6, java.util.Set.of(), 0, 48, true)));
		add(1, () -> shot(mc, "ruang-dekat"));
		add(1, () -> Rig.hide(false));

		// 5x5: klik resep di daftar, lalu Eksperimen
		open(mc, MEGA, List.of(new ItemStack(Lab.RUNE_STEEL, 24), new ItemStack(Lab.SUN_BRONZE, 12), new ItemStack(Items.LAPIS_LAZULI, 24), new ItemStack(Items.STICK, 8)));
		add(5, () -> shot(mc, "mega-1-kosong"));
		fill(mc, MatrixRecipe.TYPE, "matrix/runeblade");
		add(5, () -> shot(mc, "mega-2-terisi"));
		add(10, () -> mc.gameMode.handleInventoryButtonClick(mc.player.containerMenu.containerId, LabMenu.ACT));
		add(5, () -> shot(mc, "mega-3-jadi"));
		add(8, () -> click(mc, 36, 12)); // tab catatan
		add(5, () -> shot(mc, "mega-4-catatan"));
		add(8, () -> click(mc, 58, 12));
		add(5, () -> shot(mc, "mega-5-panduan"));
		add(8, () -> click(mc, 15, 12));
		add(5, () -> mc.player.closeContainer());

		// 7x7: tahu Bintang Jatuh tapi bahannya kurang, jadi sisanya tampil samar
		add(5, () -> server(mc, p -> LabBook.teach(p, Mineadd.id("matrix/starfall"))));
		open(mc, MASTER, List.of(new ItemStack(Lab.STAR_METAL, 5), new ItemStack(Items.DIAMOND, 7), new ItemStack(Lab.RUNE_STEEL, 24), new ItemStack(Items.BLAZE_ROD, 2)));
		fill(mc, MatrixRecipe.TYPE, "matrix/starfall");
		add(5, () -> shot(mc, "master-1-kurang"));
		add(10, () -> server(mc, p -> {
			MatrixBlockEntity matrix = (MatrixBlockEntity) p.level().getBlockEntity(MASTER);
			List.of(new ItemStack(Lab.STAR_METAL, 9), new ItemStack(Gear.ARCANE_INGOT, 9), new ItemStack(Gear.CRYSTAL_HEART, 2)).forEach(p.getInventory()::add);
			matrix.setItem(matrix.cells + MatrixBlockEntity.RUNE, new ItemStack(Lab.RUNE_STORM));
			matrix.setItem(matrix.cells + MatrixBlockEntity.TOOL, new ItemStack(Lab.HAMMER));
			matrix.setItem(matrix.cells + MatrixBlockEntity.CATALYST, new ItemStack(Items.AMETHYST_SHARD, 5));
			matrix.setItem(matrix.cells + MatrixBlockEntity.MODIFIER, new ItemStack(Gear.CRYSTAL_HEART));
		}));
		fill(mc, MatrixRecipe.TYPE, "matrix/starfall");
		add(5, () -> shot(mc, "master-2-lengkap"));
		add(5, () -> mc.player.closeContainer());

		open(mc, SMELTER, List.of(new ItemStack(Items.IRON_INGOT, 12), new ItemStack(Items.COAL, 20), new ItemStack(Items.LAPIS_LAZULI, 12)));
		add(5, () -> shot(mc, "alloy-1-kosong"));
		fill(mc, AlloyRecipe.TYPE, "alloy/rune_steel");
		fill(mc, AlloyRecipe.TYPE, "alloy/rune_steel");
		add(5, () -> server(mc, p -> {
			AlloyBlockEntity smelter = (AlloyBlockEntity) p.level().getBlockEntity(SMELTER);
			smelter.setItem(AlloyBlockEntity.FUEL, new ItemStack(Items.COAL, 9));
			smelter.setItem(AlloyBlockEntity.COOL, new ItemStack(Items.ICE, 4));
			smelter.setItem(AlloyBlockEntity.VALVE, new ItemStack(Lab.VALVE));
		}));
		add(220, () -> mc.gameMode.handleInventoryButtonClick(mc.player.containerMenu.containerId, LabMenu.ACT));
		add(290, () -> shot(mc, "alloy-2-melebur"));
		add(5, () -> shot(mc, "alloy-3-jadi"));
		add(5, () -> mc.player.closeContainer());

		add(10, () -> server(mc, p -> {
			p.getInventory().clearContent();
			for (int i = 0; i < Lab.items().size(); i++) {
				p.getInventory().setItem(i, new ItemStack(Lab.items().get(i)));
			}
		}));
		add(1, () -> org.lwjgl.sdl.SDLMouse.SDL_WarpMouseInWindow(mc.getWindow().handle(), 5, 5));
		add(20, () -> mc.gui.setScreen(new InventoryScreen(mc.player)));
		add(5, () -> shot(mc, "tas"));
		add(5, () -> mc.player.closeContainer());
		add(10, () -> server(mc, p -> {
			p.getInventory().clearContent();
			p.teleportTo(p.level(), ROOM.getX() + 0.5, ROOM.getY() + 1, ROOM.getZ() + 0.5, java.util.Set.of(), 0, 5, true);
		}));
		for (Item item : List.of(Lab.RUNEBLADE, Lab.SUN_SPEAR, Lab.STORM_SABER, Lab.MAGMA_CLEAVER, Lab.VOID_GLAIVE, Lab.PRISM_BLADE, Lab.STARFALL, Lab.HAMMER)) {
			add(22, () -> server(mc, p -> p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item))));
			add(1, () -> shot(mc, "senjata-" + Lab.items().indexOf(item)));
		}
		add(20, () -> {
			if (failed) {
				Mineadd.LOG.error("[matriks] GAGAL");
				Runtime.getRuntime().halt(1);
			}
			Mineadd.LOG.info("[matriks] SEMUA LANGKAH LULUS");
			mc.stop();
		});
	}

	private void open(Minecraft mc, BlockPos at, List<ItemStack> bag) {
		add(15, () -> server(mc, p -> {
			p.setGameMode(GameType.SURVIVAL);
			p.getInventory().clearContent();
			for (int i = 0; i < bag.size(); i++) {
				p.getInventory().setItem(9 + i, bag.get(i).copy());
			}
			if (p.level().getBlockEntity(at) instanceof MatrixBlockEntity matrix) {
				matrix.setItem(matrix.cells + MatrixBlockEntity.ENERGY, new ItemStack(Items.AMETHYST_SHARD, 16));
			}
			p.openMenu((net.minecraft.world.MenuProvider) p.level().getBlockEntity(at));
		}));
		add(30, () -> { });
	}

	/** Klik sungguhan di ikon resepnya, seperti pemain. */
	private <I extends net.minecraft.world.item.crafting.RecipeInput, R extends LabRecipe<I>> void fill(Minecraft mc, net.minecraft.world.item.crafting.RecipeType<R> type, String id) {
		add(10, () -> {
			var all = LabRecipe.sorted(mc.level, type);
			int side = mc.player.containerMenu instanceof MatrixMenu menu ? menu.side : 7;
			var listed = all.stream().filter(r -> !(r.value() instanceof MatrixRecipe m) || m.size() <= side).toList();
			for (int i = 0; i < listed.size(); i++) {
				if (listed.get(i).id().identifier().equals(Mineadd.id(id))) {
					click(mc, 16 + i % 5 * 20, 48 + i / 5 * 20);
				}
			}
		});
	}

	/** x dan y dihitung dari pojok kiri atas panel buku. */
	private static void click(Minecraft mc, int x, int y) {
		int left = (mc.gui.screen().width - 398) / 2, top = (mc.gui.screen().height - 236) / 2;
		mc.gui.screen().mouseClicked(new net.minecraft.client.input.MouseButtonEvent(left + x, top + y, new net.minecraft.client.input.MouseButtonInfo(0, 0)), false);
		mc.gui.screen().mouseReleased(new net.minecraft.client.input.MouseButtonEvent(left + x, top + y, new net.minecraft.client.input.MouseButtonInfo(0, 0)));
	}

	private static void room(ServerPlayer p) {
		ServerLevel level = p.level();
		for (BlockPos at : BlockPos.betweenClosed(ROOM.offset(-7, 0, -4), ROOM.offset(7, 0, 9))) {
			level.setBlockAndUpdate(at, Blocks.POLISHED_ANDESITE.defaultBlockState());
		}
		for (Block block : List.of(Lab.MEGA_MATRIX, Lab.MASTER_MATRIX)) {
			level.setBlockAndUpdate(block == Lab.MEGA_MATRIX ? MEGA : MASTER, block.defaultBlockState());
		}
		level.setBlockAndUpdate(SMELTER, Lab.ALLOY_SMELTER.defaultBlockState().setValue(AlloyBlock.FACING, Direction.NORTH));
		Cases.time(level, 6000);
		p.getAbilities().flying = false;
		p.teleportTo(level, ROOM.getX() + 0.5, ROOM.getY() + 1, ROOM.getZ() + 1.2, java.util.Set.of(), 0, 22, true);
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
				Mineadd.LOG.error("[matriks] GAGAL", e);
				failed = true;
			}
			busy = false;
		});
	}

	private static void shot(Minecraft mc, String name) {
		Screenshot.grab(mc.gameDirectory, name + ".png", mc.gameRenderer.mainRenderTarget(), 1, text -> Mineadd.LOG.info("[matriks] foto {}", name));
	}
}
