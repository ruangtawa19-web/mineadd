package com.mineadd.quick;

import com.mineadd.test.Rig;
import com.mineadd.Mineadd;
import com.mineadd.item.gear.Gear;
import com.mineadd.magic.Vitals;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.function.Consumer;
import java.util.function.Predicate;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import com.mojang.blaze3d.platform.InputConstants;

/** Menekan tombol cepat sungguhan di game asli lalu memeriksa hasilnya di server: models/alat/cepat.sh. Aktif hanya dengan -Dmineadd.autopilot=cepat. */
public class QuickTour implements ClientModInitializer {
	private final Deque<Runnable> steps = new ArrayDeque<>();
	private int wait = 40, total, failed;

	@Override
	public void onInitializeClient() {
		if ("cepat".equals(System.getProperty("mineadd.autopilot"))) {
			ClientTickEvents.END_CLIENT_TICK.register(this::tick);
		}
	}

	private void tick(Minecraft mc) {
		if (++total > 20 * 120) {
			Mineadd.LOG.error("[cepat] GAGAL: waktu habis");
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
				Rig.off(GameRules.ADVANCE_TIME, GameRules.SPAWN_MOBS, GameRules.NATURAL_HEALTH_REGENERATION);
				mc.createWorldOpenFlows().createFreshLevel("cepat", new LevelSettings("cepat", GameType.SURVIVAL, new LevelSettings.DifficultySettings(Difficulty.NORMAL, false, false), true, WorldDataConfiguration.DEFAULT),
						new WorldOptions(1, false, false), access -> access.lookupOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT).value().createWorldDimensions(), mc.gui.screen());
				wait = 60;
			}
			return;
		}
		if (steps.isEmpty()) {
			plan(mc);
		}
		steps.poll().run();
	}

	private void plan(Minecraft mc) {
		add(20, () -> server(mc, p -> {
			var bag = p.getInventory();
			bag.setItem(0, new ItemStack(Gear.UMBRA_SCYTHE));
			bag.setItem(1, new ItemStack(Items.TORCH, 16));
			bag.setItem(2, new ItemStack(Gear.STAFF_FROST));
			bag.setItem(12, new ItemStack(Gear.WARDEN_HAMMER));
			bag.setItem(20, new ItemStack(Gear.ORC_STEAK, 7));
			bag.setItem(21, new ItemStack(Gear.POTION_BLOOD, 3));
			bag.setItem(22, new ItemStack(Gear.POTION_MANA, 3));
			p.getFoodData().setFoodLevel(6);
			p.getFoodData().setSaturation(0);
			p.setHealth(5);
			Vitals.of(p).capMana(5);
		}));
		add(1, () -> shot(mc, "0-sebelum"));
		press(mc, InputConstants.KEY_H);
		check(mc, "H langsung makan", p -> p.getFoodData().getFoodLevel() == 15 && p.getInventory().getItem(20).getCount() == 6);
		press(mc, InputConstants.KEY_H);
		check(mc, "H lagi ditahan jeda", p -> p.getInventory().getItem(20).getCount() == 6);
		press(mc, InputConstants.KEY_N);
		check(mc, "N langsung minum", p -> p.getHealth() >= 15 && p.getInventory().getItem(21).getCount() == 2);
		add(1, () -> shot(mc, "1-sesudah"));
		press(mc, InputConstants.KEY_Y);
		check(mc, "Y ditahan jeda ramuan", p -> p.getInventory().getItem(22).getCount() == 3);
		add(1, () -> shot(mc, "2-ditolak"));
		press(mc, InputConstants.KEY_GRAVE);
		check(mc, "ganti ke tongkat di hotbar", p -> p.getMainHandItem().is(Gear.STAFF_FROST));
		press(mc, InputConstants.KEY_2);
		check(mc, "pegang obor", p -> p.getMainHandItem().is(Items.TORCH));
		press(mc, InputConstants.KEY_GRAVE);
		check(mc, "kembali ke senjata terakhir", p -> p.getMainHandItem().is(Gear.STAFF_FROST));
		add(5, () -> server(mc, p -> p.getInventory().setItem(0, ItemStack.EMPTY)));
		press(mc, InputConstants.KEY_GRAVE);
		check(mc, "tukar dengan senjata di tas", p -> p.getMainHandItem().is(Gear.WARDEN_HAMMER) && p.getInventory().getItem(12).is(Gear.STAFF_FROST));
		add(1, () -> shot(mc, "3-dari-tas"));
		add(150, () -> {}); // sisa jeda ramuan 10 detik
		press(mc, InputConstants.KEY_Y);
		check(mc, "Y minum sesudah jeda", p -> p.getInventory().getItem(22).getCount() == 2);
		add(20, () -> {
			if (failed == 0) {
				Mineadd.LOG.info("[cepat] SEMUA LANGKAH LULUS");
			}
			mc.stop();
		});
	}

	private void press(Minecraft mc, int key) {
		add(1, () -> mc.keyboardHandler.keyPress(mc.getWindow().handle(), 1, new net.minecraft.client.input.KeyEvent(key, key, 0, false)));
		add(8, () -> mc.keyboardHandler.keyPress(mc.getWindow().handle(), 0, new net.minecraft.client.input.KeyEvent(key, key, 0, false)));
	}

	private void check(Minecraft mc, String what, Predicate<ServerPlayer> test) {
		add(2, () -> server(mc, p -> {
			if (test.test(p)) {
				Mineadd.LOG.info("[cepat] LULUS: {}", what);
			} else {
				failed++;
				Mineadd.LOG.error("[cepat] GAGAL: {} (di tangan {}, lapar {}, darah {}, mana {})", what, p.getMainHandItem(), p.getFoodData().getFoodLevel(), p.getHealth(), Vitals.of(p).mana());
			}
		}));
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
		Screenshot.grab(mc.gameDirectory, name + ".png", mc.gameRenderer.mainRenderTarget(), 1, text -> Mineadd.LOG.info("[cepat] {}", name));
	}
}
