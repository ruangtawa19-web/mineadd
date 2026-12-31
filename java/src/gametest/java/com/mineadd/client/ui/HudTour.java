package com.mineadd.client.ui;

import com.mineadd.test.Rig;
import com.mineadd.Mineadd;
import com.mineadd.item.gear.Gear;
import com.mineadd.magic.Vitals;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.function.Consumer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

/** Memotret HUD di semua keadaannya: models/alat/hud.sh. Aktif hanya dengan -Dmineadd.autopilot=hud. */
public class HudTour implements ClientModInitializer {
	private final Deque<Runnable> steps = new ArrayDeque<>();
	private static final EquipmentSlot[] ARMOR = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
	private int wait = 40, total, failed;

	@Override
	public void onInitializeClient() {
		if ("hud".equals(System.getProperty("mineadd.autopilot"))) {
			ClientTickEvents.END_CLIENT_TICK.register(this::tick);
		}
	}

	private void tick(Minecraft mc) {
		if (++total > 20 * 120) {
			Mineadd.LOG.error("[hud] GAGAL: waktu habis");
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
				mc.createWorldOpenFlows().createFreshLevel("hud", new LevelSettings("hud", GameType.SURVIVAL, new LevelSettings.DifficultySettings(Difficulty.NORMAL, false, false), true, WorldDataConfiguration.DEFAULT),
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
		int[] values = {0, 20, 9_999, 10_000, 12_540, 70_000, 840_000, 999_999, 1_000_000, 1_250_000, 150_000_000};
		String[] texts = {"0", "20", "9999", "10K", "12.5K", "70K", "840K", "999K", "1M", "1.2M", "150M"};
		for (int i = 0; i < values.length; i++) {
			if (!StatusPanel.number(values[i]).equals(texts[i])) {
				failed++;
				Mineadd.LOG.error("[hud] GAGAL: {} ditulis {}, seharusnya {}", values[i], StatusPanel.number(values[i]), texts[i]);
			}
		}
		add(30, () -> server(mc, p -> p.giveExperienceLevels(42)));
		add(1, () -> shot(mc, "0-biasa"));
		add(40, () -> server(mc, p -> {
			var bag = p.getInventory();
			bag.setItem(0, new ItemStack(Gear.UMBRA_SCYTHE));
			bag.setItem(1, new ItemStack(Items.TORCH, 16));
			bag.setItem(20, new ItemStack(Gear.ORC_STEAK, 7));
			bag.setItem(Inventory.SLOT_OFFHAND, new ItemStack(Items.SHIELD));
			for (int i = 0; i < 4; i++) {
				p.setItemSlot(ARMOR[i], new ItemStack(Gear.UMBRA_SET.get(i)));
			}
			p.getFoodData().setFoodLevel(13);
			p.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 9999, 0));
			p.setHealth(13);
			p.giveExperiencePoints(60);
			Vitals.of(p).capMana(70);
		}));
		add(1, () -> shot(mc, "1-tempur"));
		add(30, () -> server(mc, p -> {
			p.removeAllEffects();
			p.addEffect(new MobEffectInstance(MobEffects.POISON, 9999, 0));
			p.addEffect(new MobEffectInstance(MobEffects.HUNGER, 9999, 0));
			p.setHealth(4);
		}));
		add(1, () -> shot(mc, "2-racun-sekarat"));
		add(40, () -> server(mc, p -> {
			p.removeAllEffects();
			p.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);
			p.setHealth(640);
			command(p, "summon mineadd:gravewarden ~ ~ ~9 {NoAI:1b}");
		}));
		add(1, () -> shot(mc, "3-bos"));
		add(40, () -> server(mc, p -> {
			command(p, "kill @e[type=mineadd:gravewarden]");
			command(p, "fill ~-4 ~ ~-4 ~4 ~5 ~4 water");
			p.setAirSupply(120);
		}));
		add(1, () -> shot(mc, "4-menyelam"));
		add(20, () -> server(mc, p -> {
			command(p, "fill ~-5 ~ ~-5 ~5 ~6 ~5 air");
			command(p, "summon horse ~ ~ ~ {Tame:1b,Tags:[\"tur\"]}");
			command(p, "ride @s mount @e[tag=tur,limit=1]");
		}));
		add(10, () -> {});
		add(1, () -> shot(mc, "5-kuda"));
		add(20, () -> server(mc, p -> p.setGameMode(GameType.CREATIVE)));
		add(1, () -> shot(mc, "6-kreatif"));
		add(20, () -> {
			if (failed == 0) {
				Mineadd.LOG.info("[hud] SEMUA LANGKAH LULUS");
			}
			mc.stop();
		});
	}

	private static void command(ServerPlayer p, String text) {
		p.level().getServer().getCommands().performPrefixedCommand(p.createCommandSourceStack().withPermission(net.minecraft.server.permissions.LevelBasedPermissionSet.OWNER), text);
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
		Screenshot.grab(mc.gameDirectory, name + ".png", mc.gameRenderer.mainRenderTarget(), 1, text -> Mineadd.LOG.info("[hud] {}", name));
	}
}
