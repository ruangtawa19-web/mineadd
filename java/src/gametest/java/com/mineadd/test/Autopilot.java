package com.mineadd.test;

import net.minecraft.world.entity.EntityTypes;
import com.mineadd.Mineadd;
import com.mineadd.client.cutscene.CutsceneCamera;
import com.mineadd.dungeon.DungeonRun;
import com.mineadd.dungeon.Prologue;
import com.mineadd.entity.CompanionEntity;
import com.mineadd.entity.GravewardenEntity;
import com.mineadd.magic.Skill;
import com.mineadd.magic.Vitals;
import com.mineadd.registry.ModItems;
import com.mineadd.client.studio.StudioScreen;
import com.mineadd.studio.StudioContent;
import com.mineadd.studio.StudioMob;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumSet;
import java.util.List;
import java.util.function.Consumer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.Vec3;

/**
 * Memainkan prolog sendiri di client asli dan mengambil screenshot. Aktif hanya dengan
 * -Dmineadd.autopilot=true. Kalau ada langkah yang gagal, game keluar dengan kode 1.
 */
public class Autopilot implements ClientModInitializer {
	private static final String[] SKILL_KEYS = {"key.keyboard.z", "key.keyboard.g"};
	private static final Skill[] QUICK = {Skill.DODGE, Skill.BLINK};
	private static final String[] COMBOS = {"WA fire/damage", "WS water/damage", "AS earth/guard", "SD light/heal", "WAD wind/area", "WAS dark/stun", "WSD wind/aoe", "ASD earth/aoe", "WASD fire/ultimate", "WD light/damage", "AD dark/aoe"};
	private Vec3 comboStart, beforeSkills = Vec3.ZERO;
	private volatile String failure;
	/** Skill yang pernah terlihat keluar. Hanya disentuh server. */
	private final EnumSet<Skill> seen = EnumSet.noneOf(Skill.class);
	private int step;
	private int wait = 40;
	private int total;
	private int bossShots;
	private int lastShot = -1;
	private int ultimates;
	private int frame;

	@Override
	public void onInitializeClient() {
		if (Boolean.getBoolean("mineadd.autopilot")) {
			ClientTickEvents.END_CLIENT_TICK.register(this::tick);
		}
	}

	private void tick(Minecraft mc) {
		if (++total > 20 * (System.getenv("MINEADD_KATALOG") != null ? 480 : 370)) {
			finish(mc, "waktu habis di langkah " + step);
			return;
		}
		if (total % 200 == 0) {
			Mineadd.LOG.info("[autopilot] langkah {}: {} fps, layar {}, dimensi {}, posisi {}, nyawa {}", step, mc.getFps(),
					mc.gui.screen() == null ? "-" : mc.gui.screen().getTitle().getString() + " " + mc.gui.screen().getClass().getName(),
					mc.level == null ? "-" : mc.level.dimension().identifier(),
					mc.player == null ? "-" : mc.player.blockPosition().toShortString(), mc.player == null ? "-" : mc.player.getHealth());
		}
		if (failure != null) {
			finish(mc, failure);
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

	/** Semua kombo bawaan lewat tombol keyboard yang sebenarnya: kebanyakan diketuk bersamaan, tiap yang ketiga sambil menahan Alt. @return true kalau sudah semua */
	private boolean combos(Minecraft mc, int t) {
		int each = 84, i = t / each, now = t % each;
		if (i == COMBOS.length) {
			if (now == 0) {
				KeyMapping.click(InputConstants.getKey("key.keyboard.j"));
			}
			if (now == 6) {
				shot(mc, "023-layar-kombo");
				if (!(mc.gui.screen() instanceof com.mineadd.client.ui.ComboScreen)) {
					failure = "layar kombo tidak terbuka";
				}
				// Pasang sihir cahaya, kotak ketiga di baris kedua, ke WA; tempatnya bertukar dengan sihir api
				if (mc.gui.screen() != null) {
					mc.gui.screen().mouseClicked(new net.minecraft.client.input.MouseButtonEvent((mc.gui.screen().width - 428) / 2 + 289 + 2 * 24, Math.max(32, (mc.gui.screen().height - 175) / 2) + 5 + 24, new net.minecraft.client.input.MouseButtonInfo(1, 0)), false);
					mc.gui.screen().onClose();
				}
				try {
					String saved = java.nio.file.Files.readString(net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("mineadd-kombo.json"));
					if (!saved.contains("\"WA\":\"sihir:light/damage\"") || !saved.contains("\"WD\":\"sihir:fire/damage\"")) {
						failure = "memilih skill tidak tersimpan: " + saved;
					}
				} catch (java.io.IOException e) {
					failure = "pilihan skill tidak tersimpan: " + e;
				}
			}
			return now > 8;
		}
		String letters = COMBOS[i].substring(0, COMBOS[i].indexOf(' '));
		String cast = COMBOS[i].substring(letters.length() + 1);
		if (now == 0) {
			server(mc, p -> {
				Vitals.of(p).refill();
				p.teleportTo(p.level(), p.getX(), p.getY(), p.getZ(), java.util.Set.of(), -90, 10, true);
				p.level().getEntitiesOfClass(net.minecraft.world.entity.monster.zombie.Husk.class, p.getBoundingBox().inflate(30)).forEach(net.minecraft.world.entity.Entity::discard);
				for (int n = 0; n < 4; n++) {
					Mob husk = EntityTypes.HUSK.create(p.level(), net.minecraft.world.entity.EntitySpawnReason.EVENT);
					husk.snapTo(p.position().add(5 + n * 1.5, 0, n % 2 * 3 - 1.5));
					husk.setNoAi(true);
					husk.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(200);
					husk.setHealth(200);
					p.level().addFreshEntity(husk);
				}
			});
			comboStart = mc.player.position();
			mc.options.setCameraType(i % 4 == 1 ? CameraType.FIRST_PERSON : CameraType.THIRD_PERSON_BACK); // dari kedua kamera, supaya gerakan tangannya juga terlihat
		}
		boolean alt = i % 3 == 2;
		if (alt) {
			hold("key.keyboard.left.alt", now, 4, 16);
		}
		for (int k = 0; k < letters.length(); k++) {
			hold("key.keyboard." + Character.toLowerCase(letters.charAt(k)), now, 6 + (alt ? k : k / 2), alt ? 15 : 10);
		}
		if (now == 14) {
			shot(mc, "022-kombo-%02d-%s-0".formatted(i, cast.replace('/', '-')));
			if (mc.player.position().distanceTo(comboStart) > (alt ? 0.3 : 1.2)) {
				failure = "huruf kombo menggerakkan pemain " + mc.player.position().distanceTo(comboStart);
			}
		}
		// Lebih dari 10 tick sesudah hurufnya dilepas: di 2 fps satu gambar memuat 10 tick, dan pemeriksaannya bisa mendahului paket skillnya
		if (now == 34) {
			server(mc, p -> {
				if (!com.mineadd.magic.Streak.of(p).last().equals(cast)) {
					failure = "kombo " + letters + " mengeluarkan " + com.mineadd.magic.Streak.of(p).last() + ", bukan " + cast;
				}
			});
		}
		for (int after : cast.endsWith("ultimate") ? new int[] {30, 60, 72, 78} : new int[] {19, 25, 36, 40}) {
			if (now == after) {
				shot(mc, "022-kombo-%02d-%s-%d".formatted(i, cast.replace('/', '-'), after));
			}
		}
		return false;
	}

	/** Rantai enam pukulan lewat tombol sungguhan: tongkat dengan tusukan, skill di tengah, lalu sapuan; sesudahnya tombak sambil diam. @return true kalau sudah semua */
	private boolean chain(Minecraft mc, int t) {
		int half = 150, now = t % half;
		boolean wand = t < half;
		if (now == 0) {
			mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
			server(mc, p -> {
				Vitals.of(p).refill();
				com.mineadd.magic.Streak.clearAll(); // di fps rendah hitungan dari senjata sebelumnya belum tentu sudah habis
				p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(wand ? ModItems.WAND_BEGINNER : com.mineadd.item.gear.Gear.THORN_SPEAR));
				p.teleportTo(p.level(), beforeSkills.x, beforeSkills.y, beforeSkills.z, java.util.Set.of(), -90, 10, true);
				p.level().getEntitiesOfClass(net.minecraft.world.entity.monster.zombie.Husk.class, p.getBoundingBox().inflate(40)).forEach(net.minecraft.world.entity.Entity::discard);
				for (int n = 0; n < 3; n++) {
					Mob husk = EntityTypes.HUSK.create(p.level(), net.minecraft.world.entity.EntitySpawnReason.EVENT);
					husk.snapTo(p.position().add((wand ? 7 : 2.5) + n * 1.8, 0, n == 0 ? 0 : n * 3 - 4.5));
					husk.setNoAi(true);
					husk.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(500);
					husk.setHealth(500);
					husk.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1); // supaya tetap dalam jangkauan tombak
					p.level().addFreshEntity(husk);
				}
			});
		}
		int[] presses = wand ? new int[] {20, 34, 48, 78, 92, 106} : new int[] {20, 40, 60, 80, 100, 120};
		for (int i = 0; i < presses.length; i++) {
			hold(wand ? "key.mouse.right" : "key.mouse.left", now, presses[i], presses[i] + 2);
			int step = i + 1;
			if (now == presses[i] + 5) {
				shot(mc, "024-rantai-%s-%d".formatted(wand ? "tongkat" : "tombak", step));
				server(mc, p -> Mineadd.LOG.info("[autopilot] rantai {} pukulan {}: {} kena, cabang {}, energi {}, mana {}", wand ? "tongkat" : "tombak", step,
						com.mineadd.magic.Streak.of(p).hits(), com.mineadd.magic.Finisher.choose(p), Vitals.of(p).energy(), Vitals.of(p).mana()));
			}
			if (now == presses[i] + 8 && step % 3 == 0) {
				shot(mc, "024-rantai-%s-%d-akhir".formatted(wand ? "tongkat" : "tombak", step));
			}
		}
		if (wand) {
			hold("key.keyboard.w", now, 40, 54);
			hold("key.keyboard.d", now, 98, 112);
			hold("key.keyboard.s", now, 61, 64);
			hold("key.keyboard.d", now, 61, 64);
			if (now == 70) {
				shot(mc, "024-rantai-tongkat-3-skill");
			}
		}
		if (now == (wand ? 116 : 130)) {
			com.mineadd.net.StreakPayload seen = com.mineadd.client.ui.WandHud.streak();
			Mineadd.LOG.info("[autopilot] kombo di layar: {}", seen);
			// Di bawah 10 fps (shader tanpa kartu grafis) klik tiba bergerombol dan satu bisa jatuh sebelum temponya selesai; di sana cukup dipastikan rantainya tidak kembali ke awal
			int lost = mc.getFps() < 10 ? 2 : 0;
			if (seen.step() < 6 - lost || seen.links() != (wand ? 1 : 0) || seen.hits() < (wand ? 7 : 6) - lost) {
				failure = "rantai pukulan putus: " + seen;
			}
		}
		if (t == 2 * half - 1) {
			server(mc, p -> {
				p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.WAND_BEGINNER));
				p.level().getEntitiesOfClass(net.minecraft.world.entity.monster.zombie.Husk.class, p.getBoundingBox().inflate(40)).forEach(net.minecraft.world.entity.Entity::discard);
			});
			return true;
		}
		return false;
	}

	private static void hold(String key, int now, int down, int up) {
		if (now == down) {
			KeyMapping.set(InputConstants.getKey(key), true);
			KeyMapping.click(InputConstants.getKey(key));
		} else if (now == up) {
			KeyMapping.set(InputConstants.getKey(key), false);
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
				if (mc.gui.overlay() != null) {
					return;
				}
				if (mc.gui.screen() instanceof TitleScreen && lastShot == -1 && mc.gui.screen().children().size() > 0) {
					// Tombolnya baru muncul penuh setelah pudar selesai
					lastShot = -2;
					wait = 60;
					return;
				}
				if (mc.gui.screen() instanceof TitleScreen && lastShot == -2) {
					lastShot = -3;
					shot(mc, "00-menu-utama");
					var before = mc.gui.screen();
					CreateWorldScreen.openFresh(mc, () -> mc.gui.setScreen(before));
					wait = 40;
					return;
				}
				if (mc.gui.screen() instanceof CreateWorldScreen && lastShot == -3) {
					lastShot = -4;
					shot(mc, "001-buat-dunia");
					mc.gui.setScreen(new OptionsScreen(new TitleScreen(), mc.options));
					wait = 20;
					return;
				}
				if (lastShot == -4) {
					lastShot = 0;
					shot(mc, "002-pengaturan");
					mc.gui.setScreen(new TitleScreen());
				}
				if (mc.gui.screen() instanceof TitleScreen || mc.gui.screen() != null && mc.level == null && total > 200) {
					mc.options.pauseOnLostFocus = false;
					mc.options.renderDistance().set(6);
					mc.createWorldOpenFlows().createFreshLevel("autopilot",
							new LevelSettings("autopilot", GameType.SURVIVAL, new LevelSettings.DifficultySettings(Difficulty.NORMAL, false, false), true, WorldDataConfiguration.DEFAULT),
							new WorldOptions(1, false, false),
							access -> access.lookupOrThrow(Registries.WORLD_PRESET)
									.getOrThrow(WorldPresets.FLAT).value().createWorldDimensions(),
							mc.gui.screen());
					next(60);
				}
			}
			case 1 -> {
				if (mc.player != null && mc.gui.screen() == null) {
					server(mc, p -> {
						// Komputer tes yang lambat bisa kalah sebelum sempat bergerak.
						p.getAbilities().invulnerable = true;
						p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.WAND_BEGINNER));
						Prologue.get(p.level().getServer()).enter(p, false); // langsung ke aula; guanya dikelilingi CaveTour
					});
					next(100);
				}
			}
			case 2 -> {
				if (mc.level != null && mc.level.dimension() == Prologue.DIMENSION && mc.gui.screen() == null) {
					shot(mc, "01-pintu-masuk");
					next(70);
				}
			}
			case 3 -> {
				if (System.getenv("MINEADD_KATALOG") != null) {
					if (System.getenv("MINEADD_KATALOG").equals("gerak") ? MoveCatalog.done(mc) : FxCatalog.done(mc)) {
						finish(mc, null); // katalog menghapus semua pendamping, jadi ceritanya tidak bisa dilanjutkan
					}
					return;
				}
				// Tombol ganti kamera: ke mata pemain, lalu kembali ke belakang bahu
				if (lastShot < 2) {
					CameraType want = lastShot == 0 ? CameraType.THIRD_PERSON_BACK : CameraType.FIRST_PERSON;
					if (mc.options.getCameraType() != want) {
						finish(mc, "kamera " + mc.options.getCameraType() + ", seharusnya " + want);
						return;
					}
					shot(mc, "015-kamera-" + ++lastShot);
					KeyMapping.click(InputConstants.getKey("key.keyboard.v"));
					wait = 10;
					return;
				}
				// Tiga pukulan beruntun, lalu Tombak Bintang, lewat tombol "use" yang asli
				int t = frame++;
				if (t == 0) {
					server(mc, p -> {
						for (int i = 0; i < 3; i++) {
							Mob husk = EntityTypes.HUSK.create(p.level(), net.minecraft.world.entity.EntitySpawnReason.EVENT);
							husk.snapTo(p.position().add(6 + i * 2, 0, i % 2 * 1.2 - 0.3));
							husk.setNoAi(true);
							p.level().addFreshEntity(husk);
						}
						p.teleportTo(p.level(), p.getX(), p.getY(), p.getZ(), java.util.Set.of(), -90, 4, true);
					});
				}
				boolean charging = t >= 90 && t < 125;
				mc.options.keyUse.setDown(t == 10 || t == 27 || t == 44 || charging);
				for (int at : new int[] {12, 15, 29, 32, 46, 49, 52, 105, 123, 127, 130, 134}) {
					if (t == at) {
						shot(mc, "02-tongkat-%03d".formatted(at));
					}
				}
				if (t == 148) {
					server(mc, p -> {
						for (int i = 0; i < 4; i++) {
							Mob husk = EntityTypes.HUSK.create(p.level(), net.minecraft.world.entity.EntitySpawnReason.EVENT);
							husk.snapTo(p.position().add(5 + i * 2.5, 0, i % 2 * 3 - 1.5));
							husk.setNoAi(true);
							p.level().addFreshEntity(husk);
						}
					});
				}
				// Skill lewat tombolnya masing-masing, sesudah kombo selesai
				for (int i = 0; i < SKILL_KEYS.length; i++) {
					int press = 150 + i * 32;
					if (t == press) {
						KeyMapping.click(InputConstants.getKey(SKILL_KEYS[i]));
					}
					// Dilihat tiap tick: jeda menghindar hanya 12 tick, dan di 2 fps server bisa melewatinya di antara dua gambar
					if (t > press && t <= press + 30) {
						Skill skill = QUICK[i];
						boolean last = t == press + 30;
						server(mc, p -> {
							if (Vitals.of(p).last() == skill) {
								seen.add(skill);
							}
							if (last && !seen.contains(skill)) {
								failure = "tombol " + skill + " tidak bekerja";
							}
						});
					}
					for (int after : new int[] {4, 7, 12}) {
						if (t == press + after) {
							shot(mc, "021-skill-%d-%02d".formatted(i + 1, after));
						}
					}
				}
				// Berjalan serong dengan huruf yang sama tidak boleh dianggap kombo
				hold("key.keyboard.w", t, 216, 228);
				hold("key.keyboard.d", t, 216, 228);
				if (t == 236) {
					server(mc, p -> {
						if (com.mineadd.magic.Streak.of(p).last().equals("light/damage")) {
							failure = "berjalan serong mengeluarkan skill";
						}
					});
				}
				if (t == 149) {
					server(mc, p -> beforeSkills = p.position());
				}
				if (t == 240) {
					server(mc, p -> p.teleportTo(p.level(), beforeSkills.x, beforeSkills.y, beforeSkills.z, java.util.Set.of(), -90, 10, true));
				}
				if (t < 250) {
					return;
				}
				int chain = 250 + COMBOS.length * 84 + 9;
				if (t < chain) {
					combos(mc, t - 250);
					return;
				}
				if (!chain(mc, t - chain)) {
					return;
				}
				frame = 0;
				next(3);
			}
			case 4 -> {
				shot(mc, "02-gelombang-dan-sihir");
				server(mc, p -> {
					p.teleportTo((ServerLevel) p.level(), 43.5, 64, 0.5, java.util.Set.of(), -90, 0, true);
				});
				lastShot = 0;
				next(1);
			}
			case 5 -> {
				if (bossShots == 0 && (CutsceneCamera.isActive() || lastShot < 130)) {
					int t = CutsceneCamera.currentTick();
					for (int at : new int[] {14, 28, 40, 52, 64, 78, 90, 104, 109, 116, 124, 130}) {
						if (t >= at && lastShot < at) {
							lastShot = at;
							shot(mc, String.format("025-muncul-%03d", at));
							break;
						}
					}
					return;
				}
				// Beberapa saat dari pertarungannya, supaya ayunan dan hantamannya ikut terlihat.
				lastShot = 0;
				shot(mc, "03-gravewarden-" + ++bossShots);
				if (bossShots < 12) {
					server(mc, p -> {
						ServerLevel level = (ServerLevel) p.level();
						DungeonRun run = Prologue.get(p.level().getServer()).run();
						if (bossShots == 1) {
							run.aria(level).teleportTo(49.5, 64, 2.5);
						}
						Vec3 boss = run.boss(level).position().add(0, 1.8, 0), look = boss.subtract(44.5, 65.6, -6.5);
						p.teleportTo(level, 44.5, 64, -6.5, java.util.Set.of(), (float) Math.toDegrees(Math.atan2(-look.x, look.z)), (float) -Math.toDegrees(Math.atan2(look.y, look.horizontalDistance())), true);
						GravewardenEntity warden = run.boss(level);
						switch (bossShots) {
							case 2 -> warden.startSpecial(GravewardenEntity.Special.SPIKES);
							case 5 -> warden.startSpecial(GravewardenEntity.Special.GRAVES);
							case 8 -> warden.startSpecial(GravewardenEntity.Special.SLAM);
							case 10 -> warden.roar();
							default -> { }
						}
					});
					wait = 13;
					return;
				}
				server(mc, p -> {
					GravewardenEntity boss = Prologue.get(p.level().getServer()).run().boss((ServerLevel) p.level());
					boss.setHealth(boss.getMaxHealth() * 0.19f);
				});
				next(0);
			}
			case 6 -> {
				// Lima ultimate berurutan: satu tamu, Garran, Kael, Toren, Aria.
				int t = CutsceneCamera.currentTick();
				// Di mesin lambat adegan berikutnya bisa mulai sebelum yang lama selesai di client, jadi waktu yang mundur juga berarti ganti adegan
				if (lastShot > 0 && (!CutsceneCamera.isActive() || t < lastShot)) {
					lastShot = 0;
					ultimates++;
				}
				for (int at : new int[] {20, 36, 60, 78, 95, 106, 122}) {
					if (t >= at && lastShot < at) {
						lastShot = at;
						shot(mc, String.format("04-ultimate-%d-%03d", ultimates + 1, at));
						break;
					}
				}
				if (ultimates == 5) {
					next(20);
				}
			}
			case 7 -> {
				shot(mc, "05-setelah-ultimate");
				server(mc, p -> {
					GravewardenEntity boss = Prologue.get(p.level().getServer()).run().boss((ServerLevel) p.level());
					if (boss != null) {
						// Tumbang di dungeon: bangkit di pintu masuk dengan nyawa penuh dan barang utuh, bosnya memulihkan diri
						float before = boss.getHealth();
						p.getAbilities().invulnerable = false;
						p.damageCooldownTime = 0;
						p.hurtOrSimulate(boss.damageSources().mobAttack(boss), 1000);
						p.getAbilities().invulnerable = true;
						if (!p.isAlive() || p.getHealth() < p.getMaxHealth() || p.getX() > 10 || p.getMainHandItem().isEmpty() || boss.getHealth() <= before) {
							failure = "tumbang di dungeon: nyawa " + p.getHealth() + ", x " + p.getX() + ", bos " + before + " ke " + boss.getHealth();
						}
						boss.kill(p.level());
					}
				});
				next(60);
			}
			case 8 -> {
				var server = mc.getSingleplayerServer();
				if (Prologue.get(server).run().phase() != DungeonRun.Phase.TREASURE) {
					finish(mc, "fase harta tidak terbuka");
					return;
				}
				server(mc, p -> p.teleportTo((ServerLevel) p.level(), 69.5, 64, 0.5, java.util.Set.of(), -90, 0, true));
				next(100);
			}
			case 9 -> {
				long blocking = mc.level.getEntitiesOfClass(CompanionEntity.class, mc.player.getBoundingBox().inflate(12), c -> c.blocksView(mc.player)).size();
				// Pemain baru dipindah jauh, jadi pendamping boleh masih lewat di depannya, tapi harus menyingkir dalam 5 detik
				if (blocking > 2 && frame++ < 100) {
					return;
				}
				Mineadd.LOG.info("[autopilot] {} pendamping menutupi pandangan, menyingkir dalam {} tick", blocking, frame);
				frame = 0;
				shot(mc, "06-ruang-harta");
				if (blocking > 2) {
					finish(mc, blocking + " pendamping menutupi pandangan");
					return;
				}
				if (System.getenv("MINEADD_PANORAMA") != null) {
					// Latar menu utama: enam arah dari tengah arena. Hasilnya di build/autopilot/screenshots.
					mc.player.snapTo(43.5, 65.2, 0.5, -90, 0);
					for (var entity : mc.level.entitiesForRendering()) {
						if (entity instanceof Mob) {
							entity.setPosRaw(entity.getX(), -40, entity.getZ());
							entity.setOldPosAndRot();
						}
					}
					mc.grabPanoramixScreenshot(mc.gameDirectory);
				}
				server(mc, p -> Prologue.get(p.level().getServer()).leave(p));
				next(60);
			}
			case 10 -> {
				if (mc.level != null && mc.level.dimension() == net.minecraft.world.level.Level.OVERWORLD) {
					shot(mc, "07-kembali");
					server(mc, p -> {
						Cases.time(p.level(), 6000);
						p.teleportTo(p.level(), 0.5, -60, 0.5, java.util.Set.of(), 0, 0, true);
						studioMob(p, "naga_es", -7, 22, false);
						studioMob(p, "golem_batu", 5, 8, false);
					});
					Rig.hide(true);
					next(60);
				}
			}
			case 11 -> {
				shot(mc, "08-studio-siang");
				server(mc, p -> {
					Cases.time(p.level(), 18000);
					studioMob(p, "serigala_gua", 0, 5, false);
				});
				next(60);
			}
			case 12 -> {
				shot(mc, "09-studio-malam");
				server(mc, p -> {
					clearStudioMobs(p);
					Cases.time(p.level(), 6000);
					// Naga berjalan dari kanan ke kiri lalu menyerang iron golem yang diam.
					IronGolem victim = EntityTypes.IRON_GOLEM.create(p.level(), net.minecraft.world.entity.EntitySpawnReason.EVENT);
					victim.snapTo(5, -60, 22);
					victim.setNoAi(true);
					p.level().addFreshEntity(victim);
					studioMob(p, "naga_es", -7, 22, true).setTarget(victim);
				});
				next(30);
			}
			case 13 -> {
				if (++frame <= 12) {
					shot(mc, String.format("10-studio-serang-%02d", frame));
					wait = 7;
				} else {
					next(0);
				}
			}
			case 14 -> {
				server(mc, p -> {
					clearStudioMobs(p);
					for (String id : new String[] {"kristal_es", "sup_naga", "tongkat_es", "naga_es_spawn_egg",
							"golem_batu_spawn_egg", "serigala_gua_spawn_egg"}) {
						p.getInventory().add(new ItemStack(BuiltInRegistries.ITEM.getValue(
								Identifier.fromNamespaceAndPath("tesstudio", id))));
					}
				});
				Rig.hide(false);
				next(20);
			}
			case 15 -> {
				mc.gui.setScreen(new InventoryScreen(mc.player));
				next(10);
			}
			case 16 -> {
				shot(mc, "11-studio-item");
				mc.gui.setScreen(null);
				next(5);
			}
			case 17 -> {
				mc.gui.setScreen(new StudioScreen(null));
				next(10);
			}
			case 18 -> {
				shot(mc, "12-layar-studio");
				drop(mc, StudioContent.folder().resolve("tes-studio.zip"));
				next(25);
			}
			case 19 -> {
				shot(mc, "13-konfirmasi-pasang");
				if (!(mc.gui.screen() instanceof ConfirmScreen)) {
					finish(mc, "konfirmasi pasang paket tidak muncul");
					return;
				}
				pressFirstButton(mc);
				next(25);
			}
			case 20 -> {
				shot(mc, "14-paket-siap");
				if (!Files.exists(StudioContent.folder().resolve(".baru/studio-tesstudio.zip"))) {
					finish(mc, "paket yang diseret tidak tersalin");
					return;
				}
				next(5);
			}
			default -> finish(mc, null);
		}
	}

	/** Meniru file yang diseret dari Explorer, lewat jalur yang sama dengan milik Minecraft. */
	private static void drop(Minecraft mc, Path file) {
		mc.mouseHandler.onDrop(List.of(file.toString()));
	}

	private static void pressFirstButton(Minecraft mc) {
		mc.gui.screen().children().stream().filter(Button.class::isInstance).map(Button.class::cast).findFirst().orElseThrow().onPress(new net.minecraft.client.input.KeyEvent(InputConstants.KEY_RETURN, InputConstants.KEY_RETURN, 0, false));
	}

	private static Mob studioMob(ServerPlayer p, String id, double x, double z, boolean ai) {
		Mob mob = (Mob) BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.fromNamespaceAndPath("tesstudio", id))
				.create(p.level(), net.minecraft.world.entity.EntitySpawnReason.EVENT);
		mob.snapTo(x, -60, z, 180, 0);
		mob.setYHeadRot(180);
		mob.setYBodyRot(180);
		mob.setNoAi(!ai);
		p.level().addFreshEntity(mob);
		return mob;
	}

	private static void clearStudioMobs(ServerPlayer p) {
		p.level().getEntitiesOfClass(StudioMob.class, p.getBoundingBox().inflate(100)).forEach(Mob::discard);
	}

	private static void server(Minecraft mc, Consumer<ServerPlayer> action) {
		var server = mc.getSingleplayerServer();
		server.execute(() -> action.accept(server.getPlayerList().getPlayer(mc.player.getUUID())));
	}

	private static void shot(Minecraft mc, String name) {
		Screenshot.grab(mc.gameDirectory, name + ".png", mc.gameRenderer.mainRenderTarget(), 1,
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
