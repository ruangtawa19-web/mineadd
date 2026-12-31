package com.mineadd.quick;

import com.mineadd.test.Rig;
import com.mineadd.Mineadd;
import com.mineadd.client.menu.Entrance;
import com.mineadd.client.menu.HomeScreen;
import com.mineadd.client.menu.InventoryStyle;
import com.mineadd.client.menu.SceneInventoryScreen;
import com.mineadd.client.menu.Stage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import org.apache.commons.io.FileUtils;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.client.gui.screens.GenericMessageScreen;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.components.inventory.SlotGroup;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import com.mojang.blaze3d.platform.InputConstants;

/** Dari menu utama sampai semua gaya inventori, dengan klik sungguhan: models/alat/menu.sh. Aktif hanya dengan -Dmineadd.autopilot=menu. */
public class MenuTour implements ClientModInitializer {
	private static final String[] BAG = {"astralite_sword", "mythril_sword", "infernite_sword", "abyssite_sword", "warden_hammer", "orc_cleaver", "staff_ember", "staff_umbra", "azure_dagger",
			"azure_shard:48", "arcane_ingot:32", "solarite_ingot:11", "infernite_ingot:7", "abyssite_ingot:5", "mythril_ingot:3", "raw_astralite:8", "crystal_heart", "ember_core:6",
			"soul_flame:14", "venom_fang:27", "glow_horn:5", "potion_rage:3", "potion_shadow:2", "orc_burger:6", "orc_stew:4"};
	private static final String[] BELT = {"ember_greatsword", "staff_frost", "umbra_scythe", "crystal_bow", "potion_blood:12", "potion_mana:9", "orc_skewer:24", "mythril_pickaxe", "spell_scroll"};
	private final Deque<Runnable> steps = new ArrayDeque<>();
	private int wait = 40, frames, hovered, total, failed, falls, lands, reveals;
	private boolean planned;

	@Override
	public void onInitializeClient() {
		if ("menu".equals(System.getProperty("mineadd.autopilot"))) {
			ClientTickEvents.END_CLIENT_TICK.register(this::tick);
			LevelRenderEvents.END_MAIN.register(c -> frames++);
		}
	}

	private void tick(Minecraft mc) {
		if (++total > 20 * 400) {
			Mineadd.LOG.error("[menu] GAGAL: waktu habis di {}", mc.gui.screen());
			Runtime.getRuntime().halt(1);
		}
		if (mc.gui.overlay() != null) {
			return;
		}
		if (planned && mc.level == null && mc.gui.screen() instanceof LevelLoadingScreen && ++falls == 8) {
			shot(mc, "30-jatuh");
		}
		if (planned && Entrance.isPlaying() && mc.player != null) {
			if (mc.gui.screen() instanceof LevelLoadingScreen || falls > 0) {
				lands++;
			}
			if (lands == 4 || lands == 12) {
				shot(mc, "31-mendarat-" + (lands == 4 ? 1 : 2));
			}
			if (mc.gui.screen() == null && ++reveals == 45) {
				shot(mc, "32-terbuka");
			}
		}
		if (wait-- > 0) {
			return;
		}
		wait = 0;
		if (!planned) {
			if (mc.gui.screen() instanceof TitleScreen) {
				planned = true;
				plan(mc);
			}
			return;
		}
		if (!steps.isEmpty()) {
			steps.poll().run();
		}
	}

	private void plan(Minecraft mc) {
		mc.options.pauseOnLostFocus = false;
		mc.options.renderDistance().set(4);
		check(mc, "menu utama Mineadd", () -> mc.gui.screen() instanceof HomeScreen);
		point(mc, -150, 210);
		snap(mc, "01-menu", 15);
		point(mc, 60, 215);
		snap(mc, "02-menu-sorot", 15);
		click(mc, -150, 210);
		check(mc, "ditanya gaya inventori dulu", () -> mc.gui.screen().getClass().getSimpleName().equals("StyleScreen"));
		point(mc, 0, 100);
		snap(mc, "10-pilih-inventori", 10);
		click(mc, 0, 100);
		check(mc, "gaya tersimpan", () -> InventoryStyle.current() == InventoryStyle.RAK && InventoryStyle.isChosen());
		check(mc, "belum ada dunia: langsung membuat dunia", () -> mc.gui.screen() instanceof CreateWorldScreen);
		add(20, () -> {
			Rig.off(GameRules.ADVANCE_TIME, GameRules.SPAWN_MOBS);
			mc.createWorldOpenFlows().createFreshLevel("lembah", new LevelSettings("Lembah Sakura", GameType.SURVIVAL, new LevelSettings.DifficultySettings(Difficulty.PEACEFUL, false, false), true, WorldDataConfiguration.DEFAULT),
					new WorldOptions(1, false, false), access -> access.lookupOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT).value().createWorldDimensions(), mc.gui.screen());
		});
		until(() -> mc.player != null && mc.gui.screen() == null);
		until(() -> !Entrance.isPlaying());
		check(mc, "adegan masuk dunia terpotret", () -> falls >= 1 && lands >= 12);
		add(15, () -> server(mc, MenuTour::equip));
		for (InventoryStyle style : new InventoryStyle[] {InventoryStyle.LEMBAH, InventoryStyle.RAK, InventoryStyle.GELAR}) {
			tryStyle(mc, style);
		}
		add(5, () -> InventoryStyle.choose(InventoryStyle.KLASIK));
		press(mc, InputConstants.KEY_E);
		check(mc, "inventori biasa", () -> mc.gui.screen() instanceof InventoryScreen);
		snap(mc, "50-biasa", 5);
		press(mc, InputConstants.KEY_E);
		add(5, () -> InventoryStyle.choose(InventoryStyle.LEMBAH));
		add(10, () -> server(mc, p -> p.setGameMode(GameType.CREATIVE)));
		press(mc, InputConstants.KEY_E);
		check(mc, "kreatif tetap memakai layar kreatif", () -> mc.gui.screen() instanceof CreativeModeInventoryScreen);
		add(5, () -> mc.gui.setScreen(null));
		add(10, () -> server(mc, p -> p.setGameMode(GameType.SURVIVAL)));
		add(10, () -> mc.gui.setScreen(new PauseScreen(true)));
		snap(mc, "51-jeda", 5);
		add(20, () -> {
			mc.level.disconnect(Component.empty());
			mc.disconnect(new GenericMessageScreen(Component.empty()), false);
			mc.gui.setScreen(new TitleScreen());
		});
		add(5, () -> copies(mc));
		click(mc, -150, 210);
		add(30, () -> {});
		check(mc, "langsung ke pilih dunia", () -> mc.gui.screen().getClass().getSimpleName().equals("WorldsScreen"));
		point(mc, -64, 190);
		snap(mc, "20-pilih-dunia", 20);
		click(mc, 28, 76);
		add(20, () -> {});
		snap(mc, "21-pilih-dunia-geser", 5);
		add(1, () -> falls = lands = reveals = 100);
		click(mc, -64, 130);
		until(() -> mc.player != null && mc.gui.screen() == null && !Entrance.isPlaying());
		check(mc, "dunia kedua terbuka", () -> mc.getSingleplayerServer().getWorldData().getLevelName().equals("Puncak Salju"));
		add(20, () -> {
			if (failed > 0) {
				Mineadd.LOG.error("[menu] GAGAL: {} langkah", failed);
				Runtime.getRuntime().halt(1);
			}
			Mineadd.LOG.info("[menu] SEMUA LANGKAH LULUS");
			mc.stop();
		});
	}

	/** Satu gaya: foto, lalu pindah barang, belah, shift-klik, racik, tombol angka, dan buang. */
	private void tryStyle(Minecraft mc, InventoryStyle style) {
		String name = "4" + style.ordinal() + "-" + style.id();
		add(5, () -> {
			InventoryStyle.choose(style);
			server(mc, MenuTour::equip);
		});
		point(mc, 20, 20);
		press(mc, InputConstants.KEY_E);
		check(mc, name + " terbuka", () -> mc.gui.screen() instanceof SceneInventoryScreen);
		snap(mc, name + "-1", 15);
		hover(mc, 9);
		snap(mc, name + "-2-sorot", 6);
		add(12, () -> {});
		snap(mc, name + "-3-keterangan", 2);
		slot(mc, 9, 0);
		slot(mc, 34, 0);
		check(mc, name + " barang pindah", () -> has(mc, 34, "astralite_sword", 1) && mc.player.inventoryMenu.slots.get(9).getItem().isEmpty());
		slot(mc, 18, 1);
		check(mc, name + " klik kanan membelah", () -> mc.player.inventoryMenu.getCarried().getCount() == 24);
		slot(mc, 9, 0);
		check(mc, name + " separuhnya ditaruh", () -> has(mc, 9, "azure_shard", 24) && has(mc, 18, "azure_shard", 24));
		slot(mc, 35, 0);
		slot(mc, 1, 0);
		check(mc, name + " bahan racikan masuk", () -> !mc.player.inventoryMenu.slots.get(0).getItem().isEmpty());
		snap(mc, name + "-4-racik", 3);
		slot(mc, 0, 0);
		check(mc, name + " hasil racikan diambil", () -> mc.player.inventoryMenu.getCarried().is(Items.OAK_PLANKS));
		slot(mc, 35, 0);
		check(mc, name + " papan ditaruh", () -> mc.player.inventoryMenu.slots.get(35).getItem().is(Items.OAK_PLANKS));
		hover(mc, 10);
		press(mc, InputConstants.KEY_2);
		check(mc, name + " tombol angka menukar", () -> has(mc, 37, "mythril_sword", 1) && has(mc, 10, "staff_frost", 1));
		slot(mc, 5, 0);
		check(mc, name + " helm dilepas", () -> mc.player.getItemBySlot(EquipmentSlot.HEAD).isEmpty());
		slot(mc, 5, 0);
		check(mc, name + " helm dipakai lagi", () -> !mc.player.getItemBySlot(EquipmentSlot.HEAD).isEmpty());
		slot(mc, 11, 0);
		click(mc, style == InventoryStyle.LEMBAH ? -60 : style == InventoryStyle.RAK ? -170 : -60, style == InventoryStyle.RAK ? 160 : 60);
		check(mc, name + " klik pemandangan membuang barang", () -> mc.player.inventoryMenu.getCarried().isEmpty() && mc.player.inventoryMenu.slots.get(11).getItem().isEmpty());
		press(mc, InputConstants.KEY_E);
		check(mc, name + " tertutup", () -> mc.gui.screen() == null);
	}

	private static void equip(ServerPlayer p) {
		var bag = p.getInventory();
		bag.clearContent();
		for (int i = 0; i < BAG.length; i++) {
			bag.setItem(9 + i, stack(BAG[i]));
		}
		bag.setItem(35, new ItemStack(Items.OAK_LOG, 5));
		for (int i = 0; i < BELT.length; i++) {
			bag.setItem(i, stack(BELT[i]));
		}
		p.setItemSlot(EquipmentSlot.HEAD, stack("grave_helmet"));
		p.setItemSlot(EquipmentSlot.CHEST, stack("umbra_chestplate"));
		p.setItemSlot(EquipmentSlot.LEGS, stack("umbra_leggings"));
		p.setItemSlot(EquipmentSlot.FEET, stack("umbra_boots"));
		p.setItemSlot(EquipmentSlot.OFFHAND, stack("grave_shield"));
		p.addEffect(new MobEffectInstance(MobEffects.SPEED, 2400, 1));
		p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 2400));
	}

	private static ItemStack stack(String text) {
		String[] part = text.split(":");
		Item item = BuiltInRegistries.ITEM.getValue(Mineadd.id(part[0]));
		if (item == Items.AIR) {
			Mineadd.LOG.error("[menu] GAGAL: tidak ada item {}", text);
		}
		return new ItemStack(item, part.length > 1 ? Integer.parseInt(part[1]) : 1);
	}

	private static boolean has(Minecraft mc, int slot, String item, int count) {
		ItemStack stack = mc.player.inventoryMenu.slots.get(slot).getItem();
		return stack.is(BuiltInRegistries.ITEM.getValue(Mineadd.id(item))) && stack.getCount() == count;
	}

	/** Menyalin dunia yang baru dibuat dengan nama lain, supaya daftar dunianya berisi. */
	private static void copies(Minecraft mc) {
		Path saves = mc.getLevelSource().getBaseDir();
		String[] names = {"Puncak Salju", "Gurun Lama", "Benteng Tua", "Hutan"};
		try {
			for (int i = 0; i < names.length; i++) {
				Path to = saves.resolve("salinan" + i);
				Files.createDirectories(to);
				FileUtils.copyDirectory(saves.resolve("lembah/data").toFile(), to.resolve("data").toFile());
				CompoundTag root = NbtIo.readCompressed(saves.resolve("lembah/level.dat"), NbtAccounter.unlimitedHeap());
				root.getCompoundOrEmpty("Data").putString("LevelName", names[i]);
				root.getCompoundOrEmpty("Data").putLong("LastPlayed", System.currentTimeMillis() - (i + 1) * 90_000_000L);
				NbtIo.writeCompressed(root, to.resolve("level.dat"));
			}
		} catch (IOException e) {
			Mineadd.LOG.error("[menu] GAGAL menyalin dunia", e);
		}
	}

	private void slot(Minecraft mc, int slot, int button) {
		hover(mc, slot);
		add(1, () -> mouse(mc, button, 1));
		add(3, () -> mouse(mc, button, 0));
	}

	private void hover(Minecraft mc, int slot) {
		add(3, () -> {
			SlotWidget s = mc.gui.screen().children().stream().filter(SlotGroup.class::isInstance).flatMap(group -> ((SlotGroup) group).children().stream()).filter(at -> at.slot().index == slot).findFirst().orElseThrow();
			cursor(mc, s.getX() + s.getWidth() / 2.0, s.getY() + s.getHeight() / 2.0);
			hovered = frames;
		});
		until(() -> frames >= hovered + 2); // kotak yang disorot baru diketahui sesudah digambar
	}

	private void point(Minecraft mc, float x, float y) {
		add(3, () -> {
			Stage stage = new Stage(mc.getWindow().getGuiScaledWidth(), mc.getWindow().getGuiScaledHeight());
			cursor(mc, stage.x(x), stage.y(y));
		});
	}

	private void click(Minecraft mc, float x, float y) {
		point(mc, x, y);
		add(1, () -> mouse(mc, 0, 1));
		add(3, () -> mouse(mc, 0, 0));
	}

	private static void cursor(Minecraft mc, double x, double y) {
		// Jendela di xvfb tidak pernah fokus, jadi pendengarnya dipanggil langsung
		double scale = mc.getWindow().getGuiScale();
		mc.mouseHandler.onMove(mc.getWindow().handle(), x * scale, y * scale, 0, 0);
	}

	/** Lewat jendela sungguhan, sama seperti klik pemain. */
	private static void mouse(Minecraft mc, int button, int action) {
		mc.mouseHandler.onButton(mc.getWindow().handle(), new MouseButtonInfo(button == 0 ? InputConstants.MOUSE_BUTTON_LEFT : InputConstants.MOUSE_BUTTON_RIGHT, 0), action);
	}

	private void press(Minecraft mc, int key) {
		add(1, () -> mc.keyboardHandler.keyPress(mc.getWindow().handle(), 1, new net.minecraft.client.input.KeyEvent(key, key, 0, false)));
		add(6, () -> mc.keyboardHandler.keyPress(mc.getWindow().handle(), 0, new net.minecraft.client.input.KeyEvent(key, key, 0, false)));
	}

	private void snap(Minecraft mc, String name, int before) {
		add(before, () -> {});
		add(1, () -> shot(mc, name));
	}

	/** Server boleh terlambat menjawab sampai 3 detik, misalnya saat shader membuat gambarnya berat. */
	private void check(Minecraft mc, String what, BooleanSupplier test) {
		int[] left = {60};
		until(() -> test.getAsBoolean() || --left[0] < 0);
		add(1, () -> {
			if (test.getAsBoolean()) {
				Mineadd.LOG.info("[menu] LULUS: {}", what);
			} else {
				failed++;
				Mineadd.LOG.error("[menu] GAGAL: {} (layar {}, di kursor {})", what, mc.gui.screen(), mc.player == null ? "-" : mc.player.inventoryMenu.getCarried());
				shot(mc, "gagal-" + failed);
			}
		});
	}

	private void until(BooleanSupplier done) {
		steps.add(new Runnable() {
			@Override
			public void run() {
				if (!done.getAsBoolean()) {
					steps.addFirst(this);
				}
			}
		});
	}

	private void add(int after, Runnable step) {
		steps.add(() -> {
			step.run();
			wait = after;
		});
	}

	private static void server(Minecraft mc, Consumer<ServerPlayer> action) {
		var server = mc.getSingleplayerServer();
		server.execute(() -> action.accept(server.getPlayerList().getPlayer(mc.player.getUUID())));
	}

	private static void shot(Minecraft mc, String name) {
		mc.gui.toastManager().clear();
		Screenshot.grab(mc.gameDirectory, name + ".png", mc.gameRenderer.mainRenderTarget(), 1, text -> Mineadd.LOG.info("[menu] {}", name));
	}
}
