package com.mineadd.dungeon;

import com.mineadd.Mineadd;
import com.mineadd.client.cutscene.CutsceneCamera;
import com.mineadd.registry.ModItems;
import com.mineadd.story.DeepPlace;
import com.mineadd.story.Descent;
import java.util.function.Consumer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.AABB;

/** Memainkan prolog dari minibos kalah sampai kembali ke dunia, dengan berlari sungguhan: models/alat/prolog.sh. Aktif hanya dengan -Dmineadd.autopilot=prolog. */
public class PrologueTour implements ClientModInitializer {
	private int wait = 40, total, state, age, shots;
	private volatile Descent.Stage stage = Descent.Stage.OFF;
	private volatile DungeonRun.Phase phase = DungeonRun.Phase.IDLE;
	private volatile String failure;
	private int lastCamera = -1;

	@Override
	public void onInitializeClient() {
		if ("prolog".equals(System.getProperty("mineadd.autopilot"))) {
			ClientTickEvents.END_CLIENT_TICK.register(this::tick);
		}
	}

	private void tick(Minecraft mc) {
		if (++total > 20 * 480) {
			finish(mc, "waktu habis di langkah " + state + ", " + phase + ", " + stage);
		}
		if (failure != null) {
			finish(mc, failure);
		}
		if (wait-- > 0 || mc.getOverlay() != null) {
			return;
		}
		wait = 0;
		if (mc.level == null) {
			if (mc.screen instanceof TitleScreen) {
				mc.options.pauseOnLostFocus = false;
				mc.options.renderDistance().set(10);
				GameRules rules = new GameRules();
				rules.getRule(GameRules.RULE_DOMOBSPAWNING).set(false, null);
				mc.createWorldOpenFlows().createFreshLevel("prolog", new LevelSettings("prolog", GameType.SURVIVAL, false, Difficulty.NORMAL, true, rules, WorldDataConfiguration.DEFAULT),
						new WorldOptions(1, false, false), access -> access.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions(), mc.screen);
				wait = 60;
			}
			return;
		}
		if (mc.player == null) {
			return;
		}
		server(mc, p -> {
			phase = Prologue.get(p.server).run().phase();
			stage = Prologue.get(p.server).descent().stage();
		});
		age++;
		switch (state) {
			case 0 -> {
				server(mc, p -> {
					p.getInventory().setItem(0, new ItemStack(ModItems.WAND_BEGINNER));
					Prologue.get(p.server).enter(p, false);
				});
				next(60);
			}
			case 1 -> {
				if (phase == DungeonRun.Phase.EXPLORE) {
					server(mc, p -> Prologue.get(p.server).run().debugSpawnBoss(p.serverLevel()));
					next(10);
				}
			}
			case 2 -> {
				server(mc, p -> {
					var boss = Prologue.get(p.server).run().boss(p.serverLevel());
					if (boss != null) {
						boss.kill();
					}
				});
				if (phase == DungeonRun.Phase.TREASURE) {
					server(mc, p -> p.teleportTo(p.serverLevel(), 74.5, 64, 2.5, -90, 0));
					next(50);
				}
			}
			case 3 -> {
				// Berdiri di depan tiap meja, tunggu kedua kalimatnya
				double[][] desks = {{75.5, -1.5, 180}, {79.5, -1.5, 180}, {75.5, 2.5, 0}, {79.5, 2.5, 0}};
				if (age % 250 == 1 && age / 250 < desks.length) {
					double[] d = desks[age / 250];
					server(mc, p -> p.teleportTo(p.serverLevel(), d[0], 64, d[1], (float) d[2], 8));
				} else if (age % 250 == 60 || age % 250 == 190) {
					shot(mc, "pelajaran");
				} else if (age > desks.length * 250) {
					server(mc, p -> p.teleportTo(p.serverLevel(), 88.5, 64, 0.5, -90, 0));
					next(40);
				}
			}
			case 4 -> {
				shot(mc, "lorong");
				server(mc, p -> {
					p.getAbilities().invulnerable = true;
					p.teleportTo(p.serverLevel(), 98.5, 64, 0.5, -90, 0);
				});
				next(1);
			}
			case 5 -> {
				int t = CutsceneCamera.currentTick();
				if (stage == Descent.Stage.ARRIVE) {
					server(mc, p -> p.getAbilities().invulnerable = false);
					next(1);
				} else if (t < 0 && age % 60 == 0) {
					shot(mc, "jebakan");
				}
			}
			case 6 -> {
				int t = CutsceneCamera.currentTick();
				for (int at : new int[] {18, 45, 75, 104, 126, 133, 150, 166}) {
					if (t >= at && lastCamera < at) {
						lastCamera = at;
						shot(mc, "tiba-%03d".formatted(at));
						break;
					}
				}
				if (stage == Descent.Stage.FLEE) {
					next(1);
				}
			}
			case 7 -> {
				// Berlari lurus dengan tombol asli
				boolean run = stage == Descent.Stage.FLEE || stage == Descent.Stage.QUIET;
				mc.options.keyUp.setDown(run && !CutsceneCamera.isActive());
				mc.options.keySprint.setDown(run);
				if (run) {
					mc.player.setYRot((float) Math.toDegrees(Math.atan2(-14, 0.5 - mc.player.getZ())));
					mc.player.setXRot(0);
				}
				if (age % 40 == 1) {
					server(mc, p -> {
						Mob near = p.serverLevel().getEntitiesOfClass(Mob.class, new AABB(p.blockPosition()).inflate(120), m -> m.getTags().contains(Descent.TAG) && m.getMaxHealth() > 10000)
								.stream().min((a, b) -> Double.compare(a.distanceToSqr(p), b.distanceToSqr(p))).orElse(null);
						Mineadd.LOG.info("[prolog] {} x {} y {} nyawa {} lapar {}, pengejar terdekat {} blok", stage, (int) p.getX() - DeepPlace.ORIGIN.getX(), (int) p.getY() - DeepPlace.ORIGIN.getY(), p.getHealth(),
								p.getFoodData().getFoodLevel(), near == null ? "-" : (int) near.distanceTo(p) + " (" + near.getType().toShortString() + ")");
					});
				}
				if (age % (stage == Descent.Stage.FLEE ? 70 : 90) == 5) {
					shot(mc, stage.name().toLowerCase());
				}
				if (stage == Descent.Stage.BLACK) {
					mc.options.keyUp.setDown(false);
					next(20);
				}
			}
			case 8 -> {
				shot(mc, "hitam");
				next(90);
			}
			case 9 -> {
				shot(mc, "judul");
				next(1);
			}
			case 10 -> {
				if (mc.level.dimension() == Level.OVERWORLD && !CutsceneCamera.isActive()) {
					shot(mc, "kembali");
					server(mc, p -> {
						if (stage != Descent.Stage.OFF || !p.getInventory().getItem(0).is(ModItems.WAND_BEGINNER) || p.getHealth() <= 0) {
							failure = "sesudah prolog: " + stage + ", barang " + p.getInventory().getItem(0);
						}
					});
					next(20);
				}
			}
			default -> {
				Mineadd.LOG.info("[prolog] SEMUA LANGKAH LULUS");
				mc.stop();
			}
		}
	}

	private void next(int after) {
		state++;
		age = 0;
		wait = after;
	}

	private static void finish(Minecraft mc, String why) {
		Mineadd.LOG.error("[prolog] GAGAL: {}", why);
		Runtime.getRuntime().halt(1);
	}

	private static void server(Minecraft mc, Consumer<ServerPlayer> action) {
		var server = mc.getSingleplayerServer();
		server.execute(() -> server.getPlayerList().getPlayers().forEach(action));
	}

	private void shot(Minecraft mc, String name) {
		Screenshot.grab(mc.gameDirectory, "%02d-%s.png".formatted(shots++, name), mc.getMainRenderTarget(), text -> {});
	}
}
