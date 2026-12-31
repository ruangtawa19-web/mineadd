package com.mineadd.test;

import com.mineadd.Mineadd;
import com.mineadd.dungeon.Prologue;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.Stream;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

/**
 * Memotret tempat yang sama dengan tiap shader di folder shaderpacks. Aktif hanya dengan
 * -Dmineadd.shadertour=true dan butuh Iris. Shader yang ditolak Iris membuat game keluar dengan kode 1.
 */
public class ShaderTour implements ClientModInitializer {
	private static final String[] SCENE = {
		"gamerule advance_time false", "gamerule advance_weather false", "gamerule spawn_mobs false", "gamemode spectator",
		"fill 4 -62 6 24 -61 26 water", "fill 6 -63 8 22 -63 24 sand",
		"fill -12 -60 14 -6 -57 20 oak_planks hollow", "fill -9 -60 14 -8 -59 14 air", "fill -11 -59 14 -11 -58 14 magenta_stained_glass",
		"setblock -9 -60 18 lantern", "setblock -5 -60 13 torch", "setblock 2 -60 12 glowstone", "setblock 3 -60 16 stone_bricks", "setblock 3 -59 16 lantern",
		"fill -4 -60 8 2 -60 11 short_grass", "setblock -2 -60 7 poppy", "setblock -4 -60 7 dandelion",
		"place feature minecraft:oak 0 -60 20", "place feature minecraft:oak -14 -60 10", "place feature minecraft:birch 14 -60 30", "place feature minecraft:oak 26 -60 16",
		"summon iron_golem 0 -60 14 {NoAI:1b,Rotation:[160f,0f]}", "summon sheep -3 -60 12 {NoAI:1b,Rotation:[200f,0f]}",
		"fill -40 -60 -30 -28 -54 -18 stone_bricks hollow", "setblock -31 -59 -21 lantern", "setblock -38 -59 -20 mineadd:crypt_rune", "setblock -36 -59 -20 mineadd:warden_rune",
	};

	private final Deque<Runnable> steps = new ArrayDeque<>();
	private int wait = 40;
	private int total;

	@Override
	public void onInitializeClient() {
		if (Boolean.getBoolean("mineadd.shadertour")) {
			Rig.eyes();
			ClientTickEvents.END_CLIENT_TICK.register(this::tick);
		}
	}

	private void tick(Minecraft mc) {
		if (++total > 20 * 900) {
			fail("waktu habis");
		}
		if (total == 1) {
			plan(mc);
		}
		if (wait-- > 0) {
			return;
		}
		if (total < 6000 && mc.level == null && !(mc.gui.screen() instanceof TitleScreen) && steps.size() > 1) {
			return; // masih memuat
		}
		try {
			steps.pop().run();
		} catch (RuntimeException e) {
			Mineadd.LOG.error("[tur] error", e);
			fail(e.toString());
		}
	}

	private void plan(Minecraft mc) {
		add(80, () -> {
			mc.options.pauseOnLostFocus = false;
			Rig.hide(true);
			mc.options.renderDistance().set(8);
			mc.createWorldOpenFlows().createFreshLevel("tur",
					new LevelSettings("tur", GameType.CREATIVE, new LevelSettings.DifficultySettings(Difficulty.PEACEFUL, false, false), true, WorldDataConfiguration.DEFAULT),
					new WorldOptions(1, false, false),
					access -> access.lookupOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT).value().createWorldDimensions(), mc.gui.screen());
		});
		add(60, () -> commands(mc, SCENE));
		List<String> packs;
		try (Stream<Path> files = Files.list(mc.gameDirectory.toPath().resolve("shaderpacks"))) {
			packs = files.map(f -> f.getFileName().toString()).filter(f -> f.endsWith(".zip")).sorted().toList();
		} catch (IOException e) {
			throw new IllegalStateException(e);
		}
		for (String pack : packs) {
			String name = pack.replace(".zip", "");
			add(40, () -> use(mc, pack));
			look(mc, name + "-1-siang", 3000, "-3 -56 0 -20 18");
			look(mc, name + "-2-senja", 12200, "16 -58 14 80 3");
			look(mc, name + "-3-malam", 16000, "-3 -56 0 -5 14");
			look(mc, name + "-4-ruang", 6000, "-38 -58 -28 -40 8");
			if (name.equals("cerah") || name.equals("horor")) {
				look(mc, name + "-5-bawah-air", 4000, "6 -62.6 8 -40 0");
				add(200, () -> commands(mc, "gamerule mineadd:nether_end true", "execute in minecraft:the_nether run tp @s 0 66 -8 0 10"));
				add(60, () -> commands(mc, "fill -9 60 -9 9 74 14 air", "fill -9 60 -9 9 60 14 netherrack", "fill -4 60 4 0 60 9 lava", "setblock 4 61 6 glowstone", "setblock 6 61 9 shroomlight"));
				shot(mc, name + "-6-nether");
				add(300, () -> commands(mc, "execute in minecraft:the_end run tp @s 30 72 30 135 15"));
				shot(mc, name + "-7-end");
				add(20, () -> commands(mc, "execute in minecraft:overworld run tp @s -3 -56 0 0 0", "gamemode creative"));
				add(120, () -> server(mc, p -> Prologue.get(p.level().getServer()).enter(p, false)));
				shot(mc, name + "-8-dungeon");
				add(60, () -> server(mc, p -> Prologue.get(p.level().getServer()).leave(p)));
				add(20, () -> commands(mc, "gamemode spectator"));
			}
		}
		add(Integer.MAX_VALUE, () -> {
			Mineadd.LOG.info("[tur] SEMUA SHADER LULUS");
			mc.stop();
		});
	}

	private void add(int after, Runnable step) {
		steps.add(() -> {
			step.run();
			wait = after;
		});
	}

	private void look(Minecraft mc, String name, int time, String place) {
		add(40, () -> commands(mc, "time set " + time, "execute in minecraft:overworld run tp @s " + place));
		shot(mc, name);
	}

	private void shot(Minecraft mc, String name) {
		add(2, () -> {
			check(name);
			Screenshot.grab(mc.gameDirectory, name + ".png", mc.gameRenderer.mainRenderTarget(), 1, text -> Mineadd.LOG.info("[tur] {} ({} fps)", text.getString(), mc.getFps()));
		});
	}

	private static void commands(Minecraft mc, String... commands) {
		server(mc, p -> {
			for (String command : commands) {
				p.level().getServer().getCommands().performPrefixedCommand(p.createCommandSourceStack().withPermission(net.minecraft.server.permissions.LevelBasedPermissionSet.OWNER), command);
			}
		});
	}

	private static void server(Minecraft mc, Consumer<ServerPlayer> action) {
		var server = mc.getSingleplayerServer();
		server.execute(() -> action.accept(server.getPlayerList().getPlayer(mc.player.getUUID())));
	}

	// Iris tidak ikut saat kompilasi, jadi dipanggil lewat namanya.
	private static Object iris(Object target, String owner, String method) {
		try {
			return Class.forName("net.irisshaders.iris." + owner).getMethod(method).invoke(target);
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException(e);
		}
	}

	private static void use(Minecraft mc, String pack) {
		try {
			Files.writeString(mc.gameDirectory.toPath().resolve("config/iris.properties"), "shaderPack=" + pack + "\nenableShaders=true\n");
		} catch (IOException e) {
			throw new IllegalStateException(e);
		}
		iris(null, "Iris", "reload");
		if (!pack.equals(iris(null, "Iris", "getCurrentPackName"))) {
			fail(pack + " tidak dimuat Iris");
		}
	}

	/** Shader yang gagal dikompilasi diganti Iris dengan tampilan biasa tanpa menghentikan game. */
	private static void check(String name) {
		Object pipeline = iris(iris(null, "Iris", "getPipelineManager"), "pipeline.PipelineManager", "getPipelineNullable");
		if (pipeline == null || !pipeline.getClass().getSimpleName().equals("IrisRenderingPipeline")) {
			fail(name + ": shader ditolak Iris, lihat catatan di atas");
		}
	}

	private static void fail(String why) {
		Mineadd.LOG.error("[tur] GAGAL: {}", why);
		Runtime.getRuntime().halt(1);
	}
}
