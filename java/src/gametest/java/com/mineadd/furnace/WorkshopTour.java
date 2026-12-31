package com.mineadd.furnace;

import com.mineadd.Mineadd;
import com.mineadd.item.gear.Gear;
import com.mineadd.magic.fuse.Atom;
import com.mineadd.registry.Discovered;
import com.mineadd.rune.Carved;
import com.mineadd.rune.Rune;
import com.mineadd.rune.RuneMenu;
import com.mineadd.rune.RuneTableBlockEntity;
import com.mineadd.rune.Runes;
import com.mineadd.test.Rig;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

/** Foto blok bengkel dan layarnya di game asli: models/alat/bengkel.sh. Aktif hanya dengan -Dmineadd.autopilot=bengkel. */
public class WorkshopTour implements ClientModInitializer {
	private static final BlockPos AT = new BlockPos(0, -60, 3);
	private final Deque<Runnable> steps = new ArrayDeque<>();
	private int wait = 40, total;
	private boolean failed;

	@Override
	public void onInitializeClient() {
		if ("bengkel".equals(System.getProperty("mineadd.autopilot"))) {
			ClientTickEvents.END_CLIENT_TICK.register(this::tick);
		}
	}

	private void tick(Minecraft mc) {
		if (++total > 20 * 200) {
			Mineadd.LOG.error("[bengkel] GAGAL: waktu habis");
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
				mc.createWorldOpenFlows().createFreshLevel("bengkel", new LevelSettings("bengkel", GameType.SURVIVAL, new LevelSettings.DifficultySettings(Difficulty.EASY, false, false), true, WorldDataConfiguration.DEFAULT),
						new WorldOptions(1, false, false), access -> access.lookupOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT).value().createWorldDimensions(), mc.gui.screen());
				wait = 60;
			}
			return;
		}
		if (steps.isEmpty()) {
			if (mc.gui.screen() != null) {
				return;
			}
			furnace(mc);
			runes(mc);
			add(1, () -> {
				Mineadd.LOG.info(failed ? "[bengkel] ADA YANG GAGAL" : "[bengkel] SEMUA LANGKAH LULUS");
				Runtime.getRuntime().halt(failed ? 1 : 0);
			});
		}
		steps.poll().run();
	}

	private void furnace(Minecraft mc) {
		add(20, () -> server(mc, p -> {
			p.teleportTo(p.level(), 1, -60, 0.2, Set.of(), 0, 28, true);
			p.level().setBlockAndUpdate(AT, Furnaces.FURNACE.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH));
			p.level().setBlockAndUpdate(AT.east(), Furnaces.PUMP.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.WEST));
			int slot = 0;
			for (String id : List.of("iron", "iron+gold", "copper+lapis/water", "gold+emerald+emerald/wind", "redstone+redstone+amethyst/fire", "diamond+diamond+diamond/light", "lapis+amethyst/dark")) {
				p.getInventory().setItem(slot++, Furnaces.bar(Alloy.byId(id), 1));
			}
			for (Atom atom : Atom.ELEMENTS) {
				p.getInventory().setItem(9 + atom.ordinal(), new ItemStack(Furnaces.ESSENCES.get(atom), 5));
			}
			p.getInventory().setItem(15, new ItemStack(Furnaces.FURNACE));
			p.getInventory().setItem(16, new ItemStack(Furnaces.PUMP));
		}));
		add(2, () -> shot(mc, "0-mati"));
		add(5, () -> server(mc, p -> {
			FurnaceBlockEntity furnace = (FurnaceBlockEntity) p.level().getBlockEntity(AT);
			furnace.setItem(0, new ItemStack(Items.IRON_INGOT, 5));
			furnace.setItem(1, new ItemStack(Items.GOLD_INGOT, 8));
			furnace.setItem(FurnaceBlockEntity.FUEL, new ItemStack(Items.COAL, 8));
			p.openMenu(furnace);
		}));
		add(2, () -> shot(mc, "1-kurang-panas"));
		add(5, () -> server(mc, p -> {
			((FurnaceBlockEntity) p.level().getBlockEntity(AT)).setItem(FurnaceBlockEntity.FUEL, new ItemStack(Items.COAL_BLOCK, 3));
			p.level().setBlockAndUpdate(AT.east(), p.level().getBlockState(AT.east()).setValue(PumpBlock.BLOWING, true));
			for (int i = 0; i < 1000; i++) { // supaya fotonya tidak menunggu satu menit
				((FurnaceBlockEntity) p.level().getBlockEntity(AT)).tick();
			}
		}));
		add(2, () -> shot(mc, "2-melebur"));
		add(5, () -> server(mc, p -> {
			FurnaceBlockEntity furnace = (FurnaceBlockEntity) p.level().getBlockEntity(AT);
			for (int i = 0; i < 1000; i++) {
				furnace.tick();
			}
			p.containerMenu.quickMoveStack(p, FurnaceBlockEntity.OUT);
			if (!Discovered.of(p, FurnaceMenu.KIND).containsKey("iron+gold")) {
				fail("paduannya tidak tercatat");
			}
			furnace.setItem(0, new ItemStack(Items.IRON_INGOT, 5));
			furnace.setItem(1, new ItemStack(Items.GOLD_INGOT, 8));
		}));
		add(2, () -> {
			if (!Discovered.of(mc.player, FurnaceMenu.KIND).containsKey("iron+gold")) {
				fail("temuannya tidak sampai ke client");
			}
			shot(mc, "3-dikenal");
		});
		add(60, () -> mc.player.closeContainer());
		add(30, () -> shot(mc, "4-menyala"));
	}

	private void runes(Minecraft mc) {
		add(20, () -> server(mc, p -> {
			p.level().setBlockAndUpdate(AT, Runes.TABLE.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH));
			p.level().setBlockAndUpdate(AT.east(), Blocks.AIR.defaultBlockState());
			p.teleportTo(p.level(), 0.5, -60, 0.6, Set.of(), 0, 35, true);
			p.getInventory().clearContent();
			int slot = 0;
			for (String id : List.of("fire+fire+iron", "water+lapis", "earth+gold+copper", "wind+emerald/mineadd:hound_fang", "light+redstone", "dark+dark+amethyst", "fire+water+light+dark")) {
				p.getInventory().setItem(slot++, Runes.item(new Carved(Rune.byId(id), 3), 1));
			}
			slot = 9;
			for (var powder : Runes.POWDERS.values()) {
				p.getInventory().setItem(slot++, new ItemStack(powder, 8));
			}
			ItemStack blade = new ItemStack(Gear.EMBER_GREATSWORD);
			blade.set(Runes.SET, List.of(new Carved(Rune.byId("earth+wind+diamond+amethyst"), 5), new Carved(Rune.byId("dark/mineadd:hound_fang"), 3)));
			p.getInventory().setItem(20, blade);
		}));
		add(2, () -> shot(mc, "5-meja-rune"));
		add(8, () -> server(mc, p -> {
			RuneTableBlockEntity table = (RuneTableBlockEntity) p.level().getBlockEntity(AT);
			table.setItem(RuneTableBlockEntity.PLATE, Furnaces.bar(Alloy.byId("iron+gold"), 4));
			table.setItem(RuneTableBlockEntity.PART, new ItemStack(Furnaces.ESSENCES.get(Atom.FIRE), 4));
			table.setItem(RuneTableBlockEntity.PART + 1, new ItemStack(Runes.POWDERS.get(Base.IRON), 4));
			table.setItem(RuneTableBlockEntity.PART + 2, new ItemStack(Gear.HOUND_FANG, 4));
			p.openMenu(table);
		}));
		add(70, () -> mc.gameMode.handleInventoryButtonClick(mc.player.containerMenu.containerId, RuneMenu.CARVE));
		add(2, () -> shot(mc, "6-mengukir"));
		add(200, () -> {});
		add(8, () -> server(mc, p -> {
			p.containerMenu.quickMoveStack(p, RuneTableBlockEntity.OUT);
			if (!Discovered.of(p, Runes.KIND).containsKey("fire+iron/mineadd:hound_fang")) {
				fail("runenya tidak jadi");
			}
		}));
		add(2, () -> shot(mc, "7-rune-dikenal"));
		add(8, () -> server(mc, p -> {
			RuneTableBlockEntity table = (RuneTableBlockEntity) p.level().getBlockEntity(AT);
			table.setItem(RuneTableBlockEntity.GEAR, p.getInventory().getItem(20).copy());
			table.setItem(RuneTableBlockEntity.RUNE, Runes.item(new Carved(Rune.byId("fire"), 2), 1));
			table.setItem(RuneTableBlockEntity.FEE, new ItemStack(Furnaces.ESSENCES.get(Atom.WATER), 3));
		}));
		add(2, () -> shot(mc, "8-terpasang"));
		add(30, () -> mc.player.closeContainer());
	}

	private void fail(String why) {
		Mineadd.LOG.error("[bengkel] GAGAL: {}", why);
		failed = true;
	}

	/** Jalankan step, lalu tunggu sekian tick. */
	private void add(int after, Runnable step) {
		steps.add(() -> {
			step.run();
			wait = after;
		});
	}

	private static void server(Minecraft mc, Consumer<ServerPlayer> action) {
		mc.getSingleplayerServer().execute(() -> action.accept(mc.getSingleplayerServer().getPlayerList().getPlayers().getFirst()));
	}

	private static void shot(Minecraft mc, String name) {
		Screenshot.grab(mc.gameDirectory, name + ".png", mc.gameRenderer.mainRenderTarget(), 1, text -> Mineadd.LOG.info("[bengkel] {}", name));
	}
}
