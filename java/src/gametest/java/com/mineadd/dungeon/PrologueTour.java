package com.mineadd.dungeon;

import com.mineadd.test.Rig;
import com.mineadd.Mineadd;
import com.mineadd.client.cutscene.CutsceneCamera;
import com.mineadd.entity.CompanionEntity;
import com.mineadd.registry.ModItems;
import com.mineadd.story.DeepPlace;
import com.mineadd.story.Descent;
import com.mineadd.vista.Vista;
import java.util.function.Consumer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.GenericMessageScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Memainkan prolog: mulai sendiri di world baru, ajakan di desa, lalu dari minibos kalah sampai penutup dan kembali ke dunia, dengan berlari sungguhan: models/alat/prolog.sh. Aktif hanya dengan -Dmineadd.autopilot=prolog. */
public class PrologueTour implements ClientModInitializer {
	private int wait = 40, total, state = -3, age, shots;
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
		if (++total > 20 * 780) {
			finish(mc, "waktu habis di langkah " + state + ", " + phase + ", " + stage);
		}
		if (failure != null) {
			finish(mc, failure);
		}
		if (wait-- > 0 || mc.gui.overlay() != null) {
			return;
		}
		wait = 0;
		if (mc.level == null) {
			if (mc.gui.screen() instanceof TitleScreen && state != -3) {
				mc.createWorldOpenFlows().openWorld("prolog", () -> failure = "world tidak bisa dibuka lagi");
				wait = 60;
			} else if (mc.gui.screen() instanceof TitleScreen) {
				mc.options.pauseOnLostFocus = false;
				mc.options.renderDistance().set(10);
				Rig.off(GameRules.SPAWN_MOBS);
				mc.createWorldOpenFlows().createFreshLevel("prolog", new LevelSettings("prolog", GameType.SURVIVAL, new LevelSettings.DifficultySettings(Difficulty.NORMAL, false, false), true, WorldDataConfiguration.DEFAULT),
						new WorldOptions(1, false, false), access -> access.lookupOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT).value().createWorldDimensions(), mc.gui.screen());
				wait = 60;
			}
			return;
		}
		if (mc.player == null) {
			return;
		}
		server(mc, p -> {
			phase = Prologue.get(p.level().getServer()).run().phase();
			stage = Prologue.get(p.level().getServer()).descent().stage();
		});
		age++;
		switch (state) {
			case -3 -> {
				if (age % 40 == 39) {
					shot(mc, "pembuka");
				}
				// Tidak menekan apa pun: di world baru ceritanya mulai sendiri
				if (Vista.isInside(mc.level) && mc.gui.screen() == null && !CutsceneCamera.isActive()) {
					Mineadd.LOG.info("[prolog] di desa {} tick sesudah masuk world", age);
					shot(mc, "mulai-sendiri");
					server(mc, p -> {
						if (!p.getInventory().getItem(0).is(ModItems.WAND_BEGINNER)) {
							failure = "tidak diberi tongkat";
						}
					});
					next(1);
				} else if (age > 1500) {
					failure = "prolog tidak mulai sendiri";
				}
			}
			case -2 -> {
				if (age % 25 == 1) {
					shot(mc, "awal"); // peralihan dari adegan masuk dunia, dan petunjuk cara melewatinya
				}
				if (age > 130) {
					next(40);
					quit(mc);
				}
			}
			case -1 -> {
				if (age > 100) {
					server(mc, p -> {
						int friends = p.level().getEntitiesOfClass(CompanionEntity.class, AABB.ofSize(Vista.arrival().pos(), 200, 80, 200)).size();
						if (!Vista.isInside(p.level()) || friends != 10 || p.getInventory().countItem(ModItems.WAND_BEGINNER) != 1) {
							failure = "masuk lagi di tengah ajakan: " + p.level().dimension().identifier() + ", " + friends + " pendamping, " + p.getInventory().countItem(ModItems.WAND_BEGINNER) + " tongkat";
						}
					});
					shot(mc, "masuk-lagi");
					next(5);
				}
			}
			case 0 -> next(1);
			case 1 -> {
				if (Vista.isInside(mc.level) && !CutsceneCamera.isActive()) {
					next(1);
				} else if (mc.level.dimension() == Prologue.DIMENSION) {
					failure = "melewati desa";
				}
			}
			case 2 -> {
				// Dengarkan semua ajakan dulu, lalu ikut berjalan ke gapura
				if (age % 150 == 60) {
					shot(mc, "desa");
				}
				if (age > 860) {
					mc.options.keyUp.setDown(true);
					Vec3 gate = Vista.exit().pos();
					double ahead = mc.player.getX() < Vista.arrival().pos().x + 12 ? 4 : 0; // memutari api unggun
					mc.player.setYRot((float) Math.toDegrees(Math.atan2(-6, gate.z + ahead - mc.player.getZ())));
				}
				if (mc.level.dimension() == Prologue.DIMENSION) {
					mc.options.keyUp.setDown(false);
					next(70);
				} else if (age > 1800) {
					failure = "tidak sampai di gapura, x " + (mc.player.getX() - Vista.arrival().pos().x);
				}
			}
			case 3 -> {
				shot(mc, "masuk-gua");
				server(mc, p -> {
					int left = Vista.level(p.level().getServer()).getEntitiesOfClass(CompanionEntity.class, AABB.ofSize(Vista.arrival().pos(), 200, 80, 200)).size();
					if (left > 0) {
						failure = left + " pendamping tertinggal di desa";
					}
					// Guanya dikelilingi CaveTour; dari sini langsung ke aula
					Prologue.get(p.level().getServer()).leave(p);
					if (p.level().dimension() != Level.OVERWORLD) {
						failure = "pulang ke " + p.level().dimension().identifier();
					}
					Prologue.get(p.level().getServer()).enter(p, false);
				});
				next(60);
			}
			case 4 -> {
				if (phase == DungeonRun.Phase.EXPLORE) {
					server(mc, p -> Prologue.get(p.level().getServer()).run().debugSpawnBoss(p.level()));
					next(10);
				}
			}
			case 5 -> {
				server(mc, p -> {
					var boss = Prologue.get(p.level().getServer()).run().boss(p.level());
					if (boss != null) {
						boss.kill(p.level());
					}
				});
				if (phase == DungeonRun.Phase.TREASURE) {
					server(mc, p -> p.teleportTo(p.level(), 74.5, 64, 2.5, java.util.Set.of(), -90, 0, true));
					next(50);
				}
			}
			case 6 -> {
				// Berdiri di depan tiap meja, tunggu kedua kalimatnya
				double[][] desks = {{75.5, -1.5, 180}, {79.5, -1.5, 180}, {75.5, 2.5, 0}, {79.5, 2.5, 0}};
				if (age % 250 == 1 && age / 250 < desks.length) {
					double[] d = desks[age / 250];
					server(mc, p -> p.teleportTo(p.level(), d[0], 64, d[1], java.util.Set.of(), (float) d[2], 8, true));
				} else if (age % 250 == 60 || age % 250 == 190) {
					shot(mc, "pelajaran");
				} else if (age > desks.length * 250) {
					server(mc, p -> p.teleportTo(p.level(), 88.5, 64, 0.5, java.util.Set.of(), -90, 0, true));
					next(40);
				}
			}
			case 7 -> {
				shot(mc, "lorong");
				server(mc, p -> {
					p.getAbilities().invulnerable = true;
					p.teleportTo(p.level(), 98.5, 64, 0.5, java.util.Set.of(), -90, 0, true);
				});
				next(1);
			}
			case 8 -> {
				int t = CutsceneCamera.currentTick();
				if (stage == Descent.Stage.ARRIVE) {
					server(mc, p -> p.getAbilities().invulnerable = false);
					next(1);
				} else if (t < 0 && age % 60 == 0) {
					shot(mc, "jebakan");
				}
			}
			case 9 -> {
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
			case 10 -> {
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
						Mob near = p.level().getEntitiesOfClass(Mob.class, new AABB(p.blockPosition()).inflate(120), m -> m.entityTags().contains(Descent.TAG) && m.getMaxHealth() > 10000)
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
			case 11 -> {
				shot(mc, "hitam");
				next(90);
			}
			case 12 -> {
				shot(mc, "judul");
				next(1);
			}
			case 13 -> {
				if (Vista.isInside(mc.level) && age % 200 == 0) {
					shot(mc, "penutup");
				}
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
			case 14 -> {
				next(40);
				quit(mc);
			}
			case 15 -> {
				if (mc.level.dimension() != Level.OVERWORLD || CutsceneCamera.isActive()) {
					failure = "prolog terulang saat masuk lagi";
				} else if (age > 200) {
					next(1);
				}
			}
			default -> {
				Mineadd.LOG.info("[prolog] SEMUA LANGKAH LULUS");
				mc.stop();
			}
		}
	}

	private static void quit(Minecraft mc) {
		mc.level.disconnect(Component.empty());
		mc.disconnect(new GenericMessageScreen(Component.empty()), false);
		mc.gui.setScreen(new TitleScreen());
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
		Screenshot.grab(mc.gameDirectory, "%02d-%s.png".formatted(shots++, name), mc.gameRenderer.mainRenderTarget(), 1, text -> {});
	}
}
