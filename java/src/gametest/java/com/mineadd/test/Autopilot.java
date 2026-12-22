package com.mineadd.test;

import com.mineadd.Mineadd;
import com.mineadd.client.cutscene.CutsceneCamera;
import com.mineadd.dungeon.DungeonRun;
import com.mineadd.dungeon.Prologue;
import com.mineadd.entity.GravewardenEntity;
import com.mineadd.registry.ModItems;
import java.util.function.Consumer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

/**
 * Memainkan prolog sendiri di client asli dan mengambil screenshot. Aktif hanya dengan
 * -Dmineadd.autopilot=true. Kalau ada langkah yang gagal, game keluar dengan kode 1.
 */
public class Autopilot implements ClientModInitializer {
	private int step;
	private int wait = 40;
	private int total;
	private int lastShot = -1;

	@Override
	public void onInitializeClient() {
		if (Boolean.getBoolean("mineadd.autopilot")) {
			ClientTickEvents.END_CLIENT_TICK.register(this::tick);
		}
	}

	private void tick(Minecraft mc) {
		if (++total > 20 * 240) {
			finish(mc, "waktu habis di langkah " + step);
			return;
		}
		if (wait-- > 0) {
			return;
		}
		wait = 0;
		try {
			run(mc);
		} catch (Exception e) {
			Mineadd.LOG.error("[autopilot] error", e);
			finish(mc, "error di langkah " + step);
		}
	}

	private void next(int delay) {
		Mineadd.LOG.info("[autopilot] langkah {} selesai", step);
		step++;
		wait = delay;
	}

	private void run(Minecraft mc) {
		switch (step) {
			case 0 -> {
				if (mc.screen instanceof TitleScreen || mc.screen != null && mc.level == null && total > 200) {
					mc.options.pauseOnLostFocus = false;
					mc.options.renderDistance().set(6);
					mc.createWorldOpenFlows().createFreshLevel("autopilot",
							new LevelSettings("autopilot", GameType.SURVIVAL, false, Difficulty.NORMAL, true,
									new GameRules(), WorldDataConfiguration.DEFAULT),
							new WorldOptions(1, false, false),
							access -> access.registryOrThrow(Registries.WORLD_PRESET)
									.getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions(),
							mc.screen);
					next(60);
				}
			}
			case 1 -> {
				if (mc.player != null && mc.screen == null) {
					server(mc, p -> {
						p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.WAND_BEGINNER));
						Prologue.get(p.server).toggle(p);
					});
					next(100);
				}
			}
			case 2 -> {
				if (mc.level != null && mc.level.dimension() == Prologue.DIMENSION && mc.screen == null) {
					shot(mc, "01-pintu-masuk");
					next(70);
				}
			}
			case 3 -> {
				// Gelombang pertama sudah muncul. Tembak lewat tombol "use" yang asli.
				mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND);
				next(3);
			}
			case 4 -> {
				shot(mc, "02-gelombang-dan-sihir");
				server(mc, p -> {
					p.getAbilities().invulnerable = true;
					p.teleportTo((ServerLevel) p.level(), 30.5, 64, 0.5, -90, 0);
				});
				next(45);
			}
			case 5 -> {
				shot(mc, "03-gravewarden");
				server(mc, p -> {
					GravewardenEntity boss = Prologue.get(p.server).run().boss((ServerLevel) p.level());
					boss.setHealth(boss.getMaxHealth() * 0.49f);
				});
				next(0);
			}
			case 6 -> {
				int t = CutsceneCamera.currentTick();
				for (int at : new int[] {20, 34, 56, 76, 95, 118, 128}) {
					if (t >= at && lastShot < at) {
						lastShot = at;
						shot(mc, String.format("04-ultimate-%03d", at));
						break;
					}
				}
				if (lastShot >= 128 && !CutsceneCamera.isActive()) {
					next(20);
				}
			}
			case 7 -> {
				shot(mc, "05-setelah-ultimate");
				server(mc, p -> Prologue.get(p.server).run().boss((ServerLevel) p.level()).kill());
				next(60);
			}
			case 8 -> {
				var server = mc.getSingleplayerServer();
				if (Prologue.get(server).run().phase() != DungeonRun.Phase.TREASURE) {
					finish(mc, "fase harta tidak terbuka");
					return;
				}
				server(mc, p -> p.teleportTo((ServerLevel) p.level(), 45.5, 64, 0.5, -90, 0));
				next(30);
			}
			case 9 -> {
				shot(mc, "06-ruang-harta");
				server(mc, p -> Prologue.get(p.server).leave(p));
				next(60);
			}
			case 10 -> {
				if (mc.level != null && mc.level.dimension() == net.minecraft.world.level.Level.OVERWORLD) {
					shot(mc, "07-kembali");
					next(10);
				}
			}
			default -> finish(mc, null);
		}
	}

	private static void server(Minecraft mc, Consumer<ServerPlayer> action) {
		var server = mc.getSingleplayerServer();
		server.execute(() -> action.accept(server.getPlayerList().getPlayer(mc.player.getUUID())));
	}

	private static void shot(Minecraft mc, String name) {
		Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(),
				text -> Mineadd.LOG.info("[autopilot] {} ({} fps)", text.getString(), mc.getFps()));
	}

	private void finish(Minecraft mc, String error) {
		if (error != null) {
			Mineadd.LOG.error("[autopilot] GAGAL: {}", error);
			Runtime.getRuntime().halt(1);
		}
		Mineadd.LOG.info("[autopilot] SEMUA LANGKAH LULUS");
		mc.stop();
		wait = Integer.MAX_VALUE;
	}
}
