package com.mineadd.level;

import com.mineadd.test.Cases;
import com.mineadd.test.Rig;
import net.minecraft.world.entity.EntityTypes;
import com.mineadd.Mineadd;
import com.mineadd.item.gear.Gear;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.function.Consumer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

/** Memotret level di game asli dan mencoba spawner sungguhan: models/alat/level.sh. Aktif hanya dengan -Dmineadd.autopilot=level. */
public class LevelTour implements ClientModInitializer {
	private static final double X = 0.5, Y = -60, Z = 0.5;
	private final Deque<Runnable> steps = new ArrayDeque<>();
	private int wait = 40, total;
	private float view;

	@Override
	public void onInitializeClient() {
		if ("level".equals(System.getProperty("mineadd.autopilot"))) {
			ClientTickEvents.END_CLIENT_TICK.register(this::tick);
		}
	}

	private void tick(Minecraft mc) {
		if (++total > 20 * 170) {
			Mineadd.LOG.error("[level] GAGAL: waktu habis");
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
				mc.createWorldOpenFlows().createFreshLevel("level", new LevelSettings("level", GameType.SURVIVAL, new LevelSettings.DifficultySettings(Difficulty.NORMAL, false, false), true, WorldDataConfiguration.DEFAULT),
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
		add(30, () -> server(mc, p -> {
			p.teleportTo(p.level(), X, Y, Z, java.util.Set.of(), 0, 10, true);
			Cases.time(p.level(), 14000);
			p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Gear.GRAVE_BLADE));
		}));
		add(12, () -> server(mc, p -> slay(p, EntityTypes.HUSK, 3)));
		add(60, () -> {
			view = mc.player.getFieldOfViewModifier(true, 1);
			shot(mc, "1-dapat-xp");
		});
		add(8, () -> server(mc, p -> slay(p, EntityTypes.RAVAGER, 3)));
		add(60, () -> shot(mc, "2-naik-level"));
		add(20, () -> server(mc, p -> {
			p.level().getServer().getCommands().performPrefixedCommand(p.createCommandSourceStack(), "level atur 9");
			slay(p, EntityTypes.RAVAGER, 4);
		}));
		add(80, () -> shot(mc, "3-kelipatan-sepuluh"));
		add(8, () -> server(mc, p -> {
			p.level().getServer().getCommands().performPrefixedCommand(p.createCommandSourceStack(), "level atur 60");
			p.setHealth(p.getMaxHealth());
			slay(p, EntityTypes.HUSK, 1);
			p.level().getServer().getCommands().performPrefixedCommand(p.createCommandSourceStack(), "level");
		}));
		add(20, () -> {
			shot(mc, "4-terlalu-lemah");
			if (Math.abs(mc.player.getFieldOfViewModifier(true, 1) - view) > 0.001f) {
				Mineadd.LOG.error("[level] GAGAL: pandangan melebar karena level, {} jadi {}", view, mc.player.getFieldOfViewModifier(true, 1));
			}
		});
		// Spawner sungguhan
		add(160, () -> server(mc, p -> {
			p.level().getServer().getCommands().performPrefixedCommand(p.createCommandSourceStack(), "level atur 1");
			BlockPos at = p.blockPosition().offset(0, 0, 5);
			p.level().setBlockAndUpdate(at, Blocks.SPAWNER.defaultBlockState());
			SpawnerBlockEntity cage = (SpawnerBlockEntity) p.level().getBlockEntity(at);
			cage.setEntityId(EntityTypes.HUSK, p.getRandom());
		}));
		add(20, () -> server(mc, p -> {
			var born = p.level().getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(16));
			born.forEach(m -> m.hurtOrSimulate(p.damageSources().playerAttack(p), 9000));
			int xp = Levels.of(p).xp();
			if (born.isEmpty() || xp != 0) {
				Mineadd.LOG.error("[level] GAGAL: spawner melahirkan {}, XP {}", born.size(), xp);
			} else {
				Mineadd.LOG.info("[level] {} mob dari spawner, XP {}", born.size(), xp);
			}
		}));
		add(20, () -> {
			Mineadd.LOG.info("[level] SELESAI");
			mc.stop();
		});
	}

	private static void slay(ServerPlayer p, EntityType<? extends Mob> type, int count) {
		for (int i = 0; i < count; i++) {
			Mob mob = type.spawn(p.level(), p.blockPosition().offset(i * 2 - 2, 0, 5), EntitySpawnReason.NATURAL);
			mob.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0);
			mob.hurtOrSimulate(p.damageSources().playerAttack(p), 9000);
		}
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
		Screenshot.grab(mc.gameDirectory, name + ".png", mc.gameRenderer.mainRenderTarget(), 1, text -> Mineadd.LOG.info("[level] {}", name));
	}
}
