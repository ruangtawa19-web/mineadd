package com.mineadd.dungeon;

import com.mineadd.test.Rig;
import com.mineadd.Mineadd;
import com.mineadd.client.cutscene.CutsceneCamera;
import com.mineadd.entity.CompanionEntity;
import com.mineadd.entity.GravewardenEntity;
import com.mineadd.entity.GravewardenEntity.Special;
import com.mineadd.net.CutscenePayload;
import com.mineadd.registry.ModEntities;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.Vec3;

/** Memotret tiap jurus Gravewarden dari samping di game asli: models/alat/bos.sh. Aktif hanya dengan -Dmineadd.autopilot=bos. */
public class GravewardenTour implements ClientModInitializer {
	/** Foto tiap sekian tick, dan jumlahnya tiap jurus. */
	private static final int EVERY = 4, SHOTS = 18;
	private final Deque<Runnable> steps = new ArrayDeque<>();
	private int wait = 40, total;

	@Override
	public void onInitializeClient() {
		if ("bos".equals(System.getProperty("mineadd.autopilot"))) {
			ClientTickEvents.END_CLIENT_TICK.register(this::tick);
		}
	}

	private void tick(Minecraft mc) {
		if (++total > 20 * 300) {
			Mineadd.LOG.error("[bos] GAGAL: waktu habis");
			Runtime.getRuntime().halt(1);
		}
		if (wait-- > 0 || mc.gui.overlay() != null) {
			return;
		}
		wait = 0;
		if (mc.level == null) {
			if (mc.gui.screen() instanceof TitleScreen) {
				mc.options.pauseOnLostFocus = false;
				mc.options.renderDistance().set(6);
				mc.createWorldOpenFlows().createFreshLevel("bos", new LevelSettings("bos", GameType.CREATIVE, new LevelSettings.DifficultySettings(Difficulty.NORMAL, false, false), true, WorldDataConfiguration.DEFAULT),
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
		add(100, () -> server(mc, p -> Prologue.get(p.level().getServer()).enter(p)));
		add(60, () -> server(mc, p -> {
			ServerLevel level = p.level();
			DungeonRun run = Prologue.get(p.level().getServer()).run();
			run.debugSpawnBoss(level);
			level.getEntitiesOfClass(CompanionEntity.class, run.boss(level).getBoundingBox().inflate(90)).forEach(Entity::discard);
			CompanionEntity victim = ModEntities.GARRAN.create(level, net.minecraft.world.entity.EntitySpawnReason.EVENT);
			victim.setNoAi(true);
			victim.snapTo(46.5, 64, 0.5, -90, 0);
			level.addFreshEntity(victim);
			p.teleportTo(level, 36.5, 64, 12.5, java.util.Set.of(), -90, 0, true);
		}));
		String only = System.getenv("JURUS");
		for (Special kind : Special.values()) {
			if (only != null && !List.of(only.split(",")).contains(kind.name())) {
				continue;
			}
			add(6, () -> {
				Rig.hide(true);
				boolean far = kind == Special.LEAP || kind == Special.CHARGE, wide = far || kind == Special.RAIN || kind == Special.CROSS || kind == Special.BURIAL || kind == Special.BREATH;
				Vec3 look = new Vec3(far ? 45 : 47.5, 65.4, 0.5);
				CutsceneCamera.play(new CutscenePayload(400, Component.empty(), Component.empty(), new CutscenePayload.Caption(500, false),
						List.of(new CutscenePayload.Shot(0, 0, look.add(wide ? new Vec3(-4, 5, 9) : new Vec3(-3, 2.6, 6.2)), look)), List.of()));
				server(mc, p -> {
					ServerLevel level = p.level();
					GravewardenEntity boss = Prologue.get(p.level().getServer()).run().boss(level);
					boss.snapTo(50.5, 64, 0.5, 90, 0);
					boss.setHealth(boss.getMaxHealth());
					// Yang tumbang kembali sendiri lewat DungeonRun; di foto cukup satu yang diam
					level.getEntitiesOfClass(CompanionEntity.class, boss.getBoundingBox().inflate(90), c -> !c.isNoAi()).forEach(Entity::discard);
					CompanionEntity victim = level.getEntities(ModEntities.GARRAN, c -> c.isAlive() && c.isNoAi()).getFirst();
					victim.setHealth(victim.getMaxHealth());
					victim.snapTo(far ? 43.5 : 46.5, 64, 0.5, -90, 0);
					boss.setTarget(victim);
				});
			});
			add(0, () -> server(mc, p -> Prologue.get(p.level().getServer()).run().boss(p.level()).startSpecial(kind)));
			for (int i = 0; i < SHOTS; i++) {
				String name = "%s-%02d".formatted(kind.name().toLowerCase(Locale.ROOT), (i + 1) * EVERY);
				add(EVERY - 1, () -> {});
				add(0, () -> Screenshot.grab(mc.gameDirectory, name + ".png", mc.gameRenderer.mainRenderTarget(), 1, m -> {}));
			}
		}
		add(20, () -> {
			Mineadd.LOG.info("[bos] SEMUA LANGKAH LULUS");
			mc.stop();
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
}
