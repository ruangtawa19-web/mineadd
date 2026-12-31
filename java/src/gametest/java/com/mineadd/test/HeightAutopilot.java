package com.mineadd.test;

import com.mineadd.Mineadd;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

/**
 * Batas bangun: TINGGI=buat membuat dunia dan menaruh penanda di dekat batas lama, TINGGI=buka membuka dunia yang sama
 * dan memeriksa isinya utuh lalu membangun di batas baru. Aktif hanya dengan -Dmineadd.autopilot=tinggi.
 */
public class HeightAutopilot implements ClientModInitializer {
	private static final String WORLD = "tinggi";
	private static final BlockPos OLD_TOP = new BlockPos(4, 318, 4), DEEP = new BlockPos(4, -60, 4);
	private final boolean create = "buat".equals(System.getenv("TINGGI"));
	private int step, wait = 40, total, settle = 100;
	private volatile String result;

	@Override
	public void onInitializeClient() {
		if ("tinggi".equals(System.getProperty("mineadd.autopilot")) && System.getenv("TINGGI") != null) {
			Rig.eyes();
			ClientTickEvents.END_CLIENT_TICK.register(this::tick);
		}
	}

	private void tick(Minecraft mc) {
		if (++total > 20 * 120) {
			finish(mc, "waktu habis di langkah " + step);
		}
		if (wait-- > 0) {
			return;
		}
		wait = 0;
		switch (step) {
			case 0 -> {
				if (mc.gui.overlay() != null || !(mc.gui.screen() instanceof TitleScreen)) {
					return;
				}
				mc.options.pauseOnLostFocus = false;
				mc.options.renderDistance().set(8);
				if (create) {
					mc.createWorldOpenFlows().createFreshLevel(WORLD, new LevelSettings(WORLD, GameType.CREATIVE, new LevelSettings.DifficultySettings(Difficulty.PEACEFUL, false, false), true, WorldDataConfiguration.DEFAULT), new WorldOptions(7, true, false),
							access -> access.lookupOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.NORMAL).value().createWorldDimensions(), mc.gui.screen());
				} else {
					mc.createWorldOpenFlows().openWorld(WORLD, () -> finish(mc, "dunia lama tidak bisa dibuka"));
				}
				next(100);
			}
			case 1 -> {
				if (mc.player != null && mc.gui.screen() == null) {
					var server = mc.getSingleplayerServer();
					server.execute(() -> result = check(server.getPlayerList().getPlayer(mc.player.getUUID())));
					next(100);
				}
			}
			case 2 -> {
				// Keluar selagi chunk tujuan masih dibuat bisa membuat Minecraft macet saat menyimpan, jadi tunggu sampai tergambar
				if (result == null || mc.player.getY() < 990 && !create || !mc.levelRenderer.hasRenderedAllSections() && total < 20 * 60) {
					settle = 100;
					return;
				}
				if (settle-- > 0) {
					return;
				}
				Mineadd.LOG.info("[tinggi] pemain di {}, berdiri di atas {}", mc.player.blockPosition().toShortString(), mc.level.getBlockState(mc.player.blockPosition().below()));
				long used = Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory();
				Mineadd.LOG.info("[tinggi] batas atas {}, {} fps, memori {} MB", (mc.level.getMaxY() + 1), mc.getFps(), used >> 20);
				Screenshot.grab(mc.gameDirectory, (create ? "lama" : "baru") + ".png", mc.gameRenderer.mainRenderTarget(), 1, text -> {});
				next(20);
			}
			default -> finish(mc, result.isEmpty() ? null : result);
		}
	}

	private void next(int delay) {
		step++;
		wait = delay;
	}

	/** @return kosong kalau semuanya benar */
	private String check(ServerPlayer player) {
		ServerLevel level = player.level();
		int ground = level.getChunkAt(DEEP).getHeight(Heightmap.Types.WORLD_SURFACE, DEEP.getX() + 3, DEEP.getZ() + 3);
		if (create) {
			level.setBlockAndUpdate(OLD_TOP, Blocks.GOLD_BLOCK.defaultBlockState());
			level.setBlockAndUpdate(DEEP, Blocks.DIAMOND_BLOCK.defaultBlockState());
			Mineadd.LOG.info("[tinggi] tanah di {}", ground);
			return "";
		}
		if (!level.getBlockState(OLD_TOP).is(Blocks.GOLD_BLOCK) || !level.getBlockState(DEEP).is(Blocks.DIAMOND_BLOCK)) {
			return "isi dunia lama berubah: " + level.getBlockState(OLD_TOP) + ", " + level.getBlockState(DEEP);
		}
		Mineadd.LOG.info("[tinggi] isi dunia lama utuh, tanah di {}", ground);
		int top = level.getMaxY();
		for (int x = -3; x <= 3; x++) {
			for (int z = -3; z <= 3; z++) {
				level.setBlockAndUpdate(new BlockPos(x, top - 8, z), Blocks.QUARTZ_BLOCK.defaultBlockState());
			}
		}
		level.setBlockAndUpdate(new BlockPos(2, top - 7, 3), Blocks.SEA_LANTERN.defaultBlockState());
		BlockPos highest = new BlockPos(-2, top, 3);
		boolean placed = level.setBlockAndUpdate(highest, Blocks.GOLD_BLOCK.defaultBlockState()), over = level.setBlockAndUpdate(highest.above(), Blocks.GOLD_BLOCK.defaultBlockState());
		player.teleportTo(level, 0.5, top - 7, -3, java.util.Set.of(), 0, 12, true);
		return top < 1000 ? "batas atas hanya " + top : placed && !over ? "" : "blok teratas " + placed + ", di atasnya " + over;
	}

	private void finish(Minecraft mc, String error) {
		if (error != null) {
			Mineadd.LOG.error("[tinggi] GAGAL: {}", error);
			Runtime.getRuntime().halt(1);
		}
		Mineadd.LOG.info("[tinggi] LULUS");
		mc.stop();
		wait = Integer.MAX_VALUE;
	}
}
