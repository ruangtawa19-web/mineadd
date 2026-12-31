package com.mineadd.magic.fuse;

import com.mineadd.Mineadd;
import com.mineadd.client.ui.CastScreen;
import com.mineadd.client.ui.GrimoireScreen;
import com.mineadd.item.gear.Gear;
import com.mineadd.test.Rig;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.function.Consumer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

/** Mengklik dan menyeret di layar Grimoire di game asli: models/alat/grimoire.sh. Aktif hanya dengan -Dmineadd.autopilot=grimoire. */
public class GrimoireTour implements ClientModInitializer {
	/** Letak di layar, dihitung dari pojok panelnya. */
	private static final int ROW_X = 320, FIRST_ROW = 87, ROW = 18, SEARCH_Y = 49;
	private final Deque<Runnable> steps = new ArrayDeque<>();
	private int wait = 40, total;
	private boolean failed;
	private volatile net.minecraft.world.entity.Mob caster;

	@Override
	public void onInitializeClient() {
		if ("grimoire".equals(System.getProperty("mineadd.autopilot"))) {
			ClientTickEvents.END_CLIENT_TICK.register(this::tick);
		}
	}

	private void tick(Minecraft mc) {
		if (++total > 20 * 260) {
			Mineadd.LOG.error("[grimoire] GAGAL: waktu habis");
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
				mc.createWorldOpenFlows().createFreshLevel("grimoire", new LevelSettings("grimoire", GameType.SURVIVAL, new LevelSettings.DifficultySettings(Difficulty.EASY, false, false), true, WorldDataConfiguration.DEFAULT),
						new WorldOptions(1, false, false), access -> access.lookupOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT).value().createWorldDimensions(), mc.gui.screen());
				wait = 60;
			}
			return;
		}
		if (steps.isEmpty()) {
			if (mc.gui.screen() != null) {
				return; // masih masuk dunia
			}
			plan(mc);
		}
		steps.poll().run();
	}

	private void plan(Minecraft mc) {
		add(3, () -> key(mc, InputConstants.KEY_I, true));
		add(5, () -> key(mc, InputConstants.KEY_I, false));
		add(1, () -> {
			if (!(mc.gui.screen() instanceof GrimoireScreen)) {
				fail("tombol I tidak membuka Grimoire");
				mc.gui.setScreen(new GrimoireScreen());
			}
		});
		add(2, () -> shot(mc, "0-awal"));
		// Seret api, lalu seret air ke atasnya
		drag(mc, ROW_X, FIRST_ROW, 90, 110);
		drag(mc, ROW_X, FIRST_ROW + ROW, 95, 112);
		add(12, () -> {});
		known(mc, "fire+water", true);
		add(2, () -> shot(mc, "1-uap"));
		// Klik satu lalu klik yang lain; daftarnya disaring dulu dengan kotak cari
		find(mc, "tanah");
		add(4, () -> click(mc, ROW_X, FIRST_ROW));
		find(mc, "api");
		add(20, () -> click(mc, ROW_X, FIRST_ROW));
		known(mc, "fire+earth", true);
		// Dengan papan ketik: panah lalu Enter
		find(mc, "angin");
		add(3, () -> tap(mc, InputConstants.KEY_DOWN));
		add(3, () -> tap(mc, InputConstants.KEY_RETURN));
		find(mc, "cahaya");
		add(20, () -> tap(mc, InputConstants.KEY_RETURN));
		known(mc, "wind+light", true);
		add(3, () -> server(mc, p -> {
			for (String pair : new String[] {"water earth", "water+earth earth", "water+earth wind", "fire+water fire+earth", "dash leap", "dash+leap fire", "spin slash", "dark dark", "water+earth water"}) {
				String[] parts = pair.split(" ");
				Grimoire.fuse(p, Thing.byId(parts[0]), Thing.byId(parts[1]));
			}
		}));
		find(mc, "");
		add(3, () -> click(mc, 7 + 246 - 40, 11)); // bersihkan meja
		// Pohon + tanaman = ultimate
		find(mc, "pohon");
		drag(mc, ROW_X, FIRST_ROW, 80, 130);
		find(mc, "tanaman");
		drag(mc, ROW_X, FIRST_ROW, 90, 133);
		add(12, () -> {});
		known(mc, "water+water+earth+earth+earth", true);
		find(mc, "");
		drag(mc, ROW_X, FIRST_ROW + ROW, 50, 180);
		drag(mc, ROW_X, FIRST_ROW + 2 * ROW, 150, 80);
		add(2, () -> shot(mc, "2-ultimate"));
		// Enam elemen ditolak dan keduanya tetap ada
		find(mc, "api");
		drag(mc, ROW_X, FIRST_ROW, 90, 130);
		add(12, () -> {});
		add(2, () -> shot(mc, "3-ditolak"));
		find(mc, "");
		add(3, () -> click(mc, 260 + 70, 10));
		add(2, () -> shot(mc, "4-ultimate-daftar"));
		add(3, () -> click(mc, 260 + 120, 10));
		add(2, () -> shot(mc, "5-skill"));
		add(3, () -> click(mc, 260 + 20, 23));
		add(2, () -> shot(mc, "6-combo"));
		// Petunjuk, lalu tab yang hanya dibaca
		add(3, () -> click(mc, 260 + 20, 10));
		add(3, () -> click(mc, 7 + 246 - 40, 11));
		add(8, () -> click(mc, 7 + 246 - 3 * 64 + 20, 11));
		add(2, () -> shot(mc, "6-petunjuk"));
		add(8, () -> server(mc, p -> {
			if (Hints.used(p).count() != 1) {
				fail("petunjuk tidak tercatat");
			}
			for (String id : new String[] {"iron", "iron+gold/fire", "copper+copper+diamond"}) {
				com.mineadd.registry.Discovered.add(p, "alloy", id);
			}
			for (String id : new String[] {"fire+iron", "water+wind+lapis/mineadd:hound_fang"}) {
				com.mineadd.registry.Discovered.add(p, "rune", id);
			}
			for (String id : new String[] {"boil:meat+vegetable+pepper/mineadd:orc#liver", "fry:egg+grain+chili", "steam:fish+ginger", "cut:fruit+fruit+milk", "grill:mushroom+garlic"}) {
				com.mineadd.registry.Discovered.add(p, "dish", id);
			}
			for (String id : new String[] {"minecraft:husk/m_grasp", "minecraft:stray/water+wind/damage"}) {
				com.mineadd.registry.Discovered.add(p, "bestiary", id);
			}
		}));
		add(3, () -> click(mc, 260 + 70, 23));
		add(2, () -> shot(mc, "6-tab-paduan"));
		add(3, () -> click(mc, 260 + 120, 23));
		add(2, () -> shot(mc, "6-tab-rune"));
		add(3, () -> click(mc, 260 + 20, 36));
		add(2, () -> shot(mc, "6-tab-masakan"));
		add(3, () -> click(mc, 260 + 70, 36));
		add(2, () -> shot(mc, "6-tab-bestiari"));
		add(3, () -> click(mc, 260 + 120, 36));
		add(3, () -> click(mc, 260 + 20, 10));
		add(2, () -> shot(mc, "6-murni"));
		add(3, () -> click(mc, 260 + 120, 36));
		cast(mc);
		add(10, () -> {
			if (failed) {
				Mineadd.LOG.error("[grimoire] GAGAL");
			} else {
				Mineadd.LOG.info("[grimoire] SEMUA LANGKAH LULUS");
			}
			mc.stop();
		});
	}

	/** Pasang magma ke tombol cepat dari layarnya, pakai sekali lewat tombolnya, lalu foto tiap kategori. */
	private void cast(Minecraft mc) {
		add(3, () -> click(mc, 260 + 20, 10));
		find(mc, "magma");
		add(4, () -> {
			Screen screen = mc.gui.screen();
			screen.mouseClicked(at(screen, ROW_X, FIRST_ROW + ROW, 3), false); // baris pertama Uap Magma, yang lebih baru
		});
		add(2, () -> {
			if (!(mc.gui.screen() instanceof CastScreen)) {
				fail("klik kanan tidak membuka layar pemasangan");
			}
			castClick(mc, 8 + 2 * 71 + 20, 34 + 2 * 24 + 10); // ultimate, dipasang dua kali
			castClick(mc, 10 + 10, 170 + 10);
			castClick(mc, 10 + 40 + 10, 170 + 10);
		});
		add(2, () -> {
			shot(mc, "7-ultimate");
			try {
				String saved = java.nio.file.Files.readString(net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("mineadd-kombo.json"));
				if (saved.split("/ultimate", -1).length != 2) {
					fail("ultimate terpasang tidak tepat satu: " + saved);
				}
			} catch (java.io.IOException e) {
				fail("kombo tidak tersimpan: " + e);
			}
		});
		add(2, () -> {
			castClick(mc, 8 + 71 + 20, 34 + 10); // proyektil
			castClick(mc, 10 + 4 * 40 + 10, 170 + 30 + 10); // tempat ke-12: tombol cepat pertama
		});
		add(2, () -> shot(mc, "7-pasang"));
		add(10, () -> {
			mc.gui.setScreen(null);
			server(mc, p -> {
				p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Gear.STAFF_FROST));
				p.teleportTo(p.level(), 0.5, -60, 0.5, java.util.Set.of(), 0, 8, true);
				Mob husk = EntityTypes.HUSK.create(p.level(), EntitySpawnReason.EVENT);
				husk.getAttribute(Attributes.MAX_HEALTH).setBaseValue(10_000);
				husk.setHealth(10_000);
				husk.setNoAi(true);
				husk.snapTo(0.5, -60, 7.5, 180, 0);
				p.level().addFreshEntity(husk);
			});
		});
		add(1, () -> key(mc, InputConstants.KEY_Z, true));
		add(8, () -> key(mc, InputConstants.KEY_Z, false));
		add(20, () -> shot(mc, "8-dipakai"));
		add(1, () -> server(mc, p -> {
			if (CastBook.resting(p, Cast.byId("fire+earth/damage")) == 0) {
				fail("tombol cepat tidak mengeluarkan sihirnya");
			}
		}));
		String[] things = {"fire+water", "fire+earth", "wind+light", "water+earth", "fire+earth", "water+earth+wind", "water+earth+earth", "wind+light", "fire+earth", "water+earth"};
		for (Kind kind : Kind.of(Kind.Of.SPELL)) {
			if (kind == Kind.ULTIMATE) {
				continue;
			}
			Cast cast = Cast.byId(things[kind.ordinal()] + "/" + kind.id());
			add(kind == Kind.BASIC ? 3 : kind == Kind.DAMAGE ? 5 : kind == Kind.AREA ? 30 : kind == Kind.DOMAIN ? 50 : kind == Kind.SUMMON ? 32 : 15, () -> server(mc, p -> FuseCast.start(p, cast, 1)));
			add(kind == Kind.AREA ? 90 : kind == Kind.DOMAIN ? 170 : 35, () -> shot(mc, "9-" + kind.ordinal() + "-" + kind.id()));
		}
		// Dari jauh, supaya seluruh lingkarannya terlihat: tandanya, tiap giliran, lalu ledakan akhirnya
		for (String id : new String[] {"fire+water+earth+wind+dark", "light"}) {
			Cast cast = Cast.byId(id + "/ultimate");
			add(20, () -> server(mc, p -> {
				p.teleportTo(p.level(), 0.5, -60, -9.5, java.util.Set.of(), 0, 3, true);
				FuseCast.start(p, cast, 1);
			}));
			int acts = cast.thing().atoms().size();
			add(FuseCast.OMEN - 20 + 9, () -> shot(mc, "a-" + acts + "-0"));
			for (int i = 1; i <= acts; i++) {
				String name = "a-" + acts + "-" + i;
				add(i < acts ? FuseCast.ACT : FuseCast.ACT + FuseCast.FINALE - 6, () -> shot(mc, name));
			}
			add(40, () -> shot(mc, "a-" + acts + "-akhir"));
		}
		moves(mc);
		chain(mc);
		skillful(mc);
		casters(mc);
		marks(mc);
	}

	/** Lesat di rank SSS, dipasang dari layarnya dan disambung sepuluh kali lewat tombolnya sendiri, memutar arah pandang tiap kali. */
	private void chain(Minecraft mc) {
		Cast dash = Cast.byId("dash/strike");
		add(5, () -> {
			server(mc, p -> {
				Practice.set(p, dash, Practice.need(97) + 200);
				p.teleportTo(p.level(), 0.5, -60, -20.5, java.util.Set.of(), 180, 4, true);
				com.mineadd.magic.Vitals.of(p).refill();
			});
			mc.gui.setScreen(new GrimoireScreen());
		});
		add(3, () -> click(mc, 260 + 120, 10));
		find(mc, "lesat");
		add(3, () -> {
			Screen screen = mc.gui.screen();
			for (int row = 0; row < 6 && mc.gui.screen() == screen; row++) { // yang bernama Lesat saja tidak selalu di baris pertama
				screen.mouseClicked(at(screen, ROW_X, FIRST_ROW + row * ROW, 3), false);
				if (mc.gui.screen() instanceof CastScreen opened && !opened.getTitle().getString().equals("Lesat")) {
					mc.gui.setScreen(screen);
				}
			}
			if (!(mc.gui.screen() instanceof CastScreen)) {
				fail("layar pemasangan Lesat tidak terbuka");
			}
		});
		add(2, () -> {
			castClick(mc, 8 + 71 + 20, 34 + 10); // serang
			castClick(mc, 10 + 4 * 40 + 10, 170 + 30 + 10);
		});
		add(2, () -> shot(mc, "c-0-level"));
		add(10, () -> mc.gui.setScreen(null));
		for (int i = 0; i < 10; i++) {
			int turn = i;
			add(2, () -> {
				mc.player.setYRot(180 + turn * 36);
				key(mc, InputConstants.KEY_Z, true);
			});
			add(6, () -> key(mc, InputConstants.KEY_Z, false));
			add(0, () -> {
				if (turn == 4) {
					shot(mc, "c-1-rantai");
				}
			});
		}
		add(3, () -> server(mc, p -> {
			float spent = com.mineadd.magic.Vitals.MAX - com.mineadd.magic.Vitals.of(p).energy();
			Mineadd.LOG.info("[grimoire] sepuluh lesatan memakai {} energi", spent);
			if (spent > 75 || spent < 40) {
				fail("rantai lesat putus atau tidak keluar, energi terpakai " + spent);
			}
		}));
	}

	/** Bidikan: tekan kombonya, foto penandanya, lalu klik kiri di bagian hijau. */
	private void skillful(Minecraft mc) {
		Cast cast = Cast.byId("water+earth+wind/damage");
		add(5, () -> mc.gui.setScreen(new CastScreen(null, cast.thing())));
		add(2, () -> shot(mc, "e-0-ahli"));
		add(2, () -> {
			castClick(mc, 8 + 71 + 20, 34 + 10); // proyektil
			castClick(mc, 10 + 4 * 40 + 10, 170 + 30 + 10);
		});
		add(2, () -> mc.gui.setScreen(new com.mineadd.client.ui.ComboScreen()));
		add(2, () -> shot(mc, "e-1-kombo"));
		add(20, () -> {
			mc.gui.setScreen(null);
			server(mc, p -> {
				p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Gear.STAFF_FROST));
				p.teleportTo(p.level(), 60.5, -60, 0.5, java.util.Set.of(), 0, 8, true);
				com.mineadd.magic.Vitals.of(p).refill();
				CastBook.clearAll();
			});
		});
		add(1, () -> key(mc, InputConstants.KEY_Z, true));
		add(9, () -> key(mc, InputConstants.KEY_Z, false));
		add(5, () -> shot(mc, "e-2-penanda"));
		add(2, () -> net.minecraft.client.KeyMapping.click(InputConstants.getKey(mc.options.keyAttack.saveString())));
		add(4, () -> {});
		add(1, () -> shot(mc, "e-3-tepat"));
		add(1, () -> server(mc, p -> {
			if (CastBook.resting(p, cast) == 0) {
				fail("klik kiri tidak melepas sihirnya");
			}
		}));
	}

	/** Mob yang mengucapkan sihir, lalu anomali dengan ultimatenya. */
	private void casters(Minecraft mc) {
		String[] ids = {"husk", "stray"};
		for (int i = 0; i < 2; i++) {
			int x = 120 + i * 40;
			boolean anomaly = i == 1;
			String name = "f-" + i, id = ids[i];
			add(30, () -> server(mc, p -> {
				p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
				p.teleportTo(p.level(), x + 0.5, -60, 0.5, java.util.Set.of(), 0, 2, true);
			}));
			add(1, () -> server(mc, p -> {
				p.setHealth(p.getMaxHealth());
				net.minecraft.world.entity.Mob mob = (net.minecraft.world.entity.Mob) net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getValue(net.minecraft.resources.Identifier.withDefaultNamespace(id))
						.spawn(p.level(), new net.minecraft.core.BlockPos(x, -60, 7), net.minecraft.world.entity.EntitySpawnReason.COMMAND);
				mob.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED).setBaseValue(0);
				mob.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, new ItemStack(net.minecraft.world.item.Items.IRON_HELMET)); // supaya tidak terbakar matahari
				if (anomaly) {
					MobMagic.transform(mob);
				} else {
					MobMagic.role(mob, MobMagic.Role.CASTER);
					MobMagic.equip(mob);
				}
				mob.setTarget(p);
				caster = mob;
			}));
			int[] waited = {0};
			add(1, new Runnable() {
				@Override
				public void run() { // tunggu ancang-ancangnya mulai
					if ((caster == null || !MobCastGoal.casting(caster)) && waited[0]++ < 200) {
						steps.addFirst(this);
					} else if (waited[0] >= 200) {
						fail(id + " tidak pernah memakai sihir");
					}
				}
			});
			add(anomaly ? 30 : 10, () -> {});
			add(anomaly ? 26 : 12, () -> shot(mc, name + "-ancang"));
			add(anomaly ? 50 : 6, () -> shot(mc, name + "-lepas"));
			add(12, () -> shot(mc, name + "-akibat"));
			add(5, () -> server(mc, p -> {
				Mineadd.LOG.info("[grimoire] {} memakai sihir, nyawa pemain {} dari {}", id, p.getHealth(), p.getMaxHealth());
				caster.discard();
				caster = null;
			}));
		}
	}

	/** Bekas jurus di padang rumput: baru, layu, lalu tanahnya kembali. */
	private void marks(Minecraft mc) {
		String[] ids = {"fire/aoe", "water/aoe", "wind+light/aoe", "dark/aoe", "earth/aoe", "water+water+earth/aoe", "water+earth+wind/aoe", "water+earth+earth/aoe", "earth+earth+earth+earth+earth/ultimate", "water+water+earth+earth+earth/ultimate"};
		for (int i = 0; i < ids.length; i++) {
			Cast cast = Cast.byId(ids[i]);
			int z = 60 + i * 30;
			add(30, () -> server(mc, p -> p.teleportTo(p.level(), 0.5, -57, z, java.util.Set.of(), 0, 30, true)));
			add(12, () -> server(mc, p -> Residue.leave(p, cast, cast.essence(), new net.minecraft.world.phys.Vec3(0.5, -60, z + 7), cast.kind().size, cast.isUltimate() ? 3 : 1, Residue.most(cast))));
			String name = "d-" + i;
			add(1, () -> shot(mc, name));
		}
		add(260, () -> server(mc, p -> p.teleportTo(p.level(), 0.5, -57, 60, java.util.Set.of(), 0, 30, true)));
		add(1, () -> shot(mc, "d-api-tua"));
		add(260, () -> {});
		add(1, () -> shot(mc, "d-api-hilang"));
		add(1, () -> {
			for (int x = -4; x <= 4; x++) {
				int light = mc.level.getBrightness(net.minecraft.world.level.LightLayer.BLOCK, new net.minecraft.core.BlockPos(x, -60, 67));
				if (light > 0) {
					fail("cahaya api tertinggal di client: " + light);
				}
			}
		});
	}

	/** Tiap gerakan dan tiap cara combo dari belakang pemainnya, dengan tembok di z = 12. Badannya harus berakhir di ujung jalurnya dan tidak ditarik balik. */
	private void moves(Minecraft mc) {
		add(5, () -> {
			mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK);
			server(mc, p -> {
				p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(net.minecraft.world.item.Items.IRON_SWORD));
				net.minecraft.core.BlockPos.betweenClosed(-8, -60, 12, 8, -54, 12).forEach(b -> p.level().setBlock(b, net.minecraft.world.level.block.Blocks.STONE_BRICKS.defaultBlockState(), 2));
			});
		});
		String[] ids = {"pull/strike", "dodge/strike", "leap/strike", "dash/strike", "spin/strike", "slash/strike", "thrust/strike", "leap+slam/strike", "dash+leap/strike", "dash+spin+slash/control", "slash+thrust/support",
				"dash+slash/master", "dash+fire/trail", "leap+slam+water+earth/tip", "spin+slash+wind+light/touch", "dash+spin+dark/cloak", "dash+slash+fire+wind/calamity"};
		for (int i = 0; i < ids.length; i++) {
			Cast cast = Cast.byId(Thing.byId(ids[i].split("/")[0]) == null ? "" : ids[i]);
			String name = "b-" + (char) ('a' + i) + "-";
			if (cast == null) {
				fail("tidak dikenal: " + ids[i]);
				continue;
			}
			int[] length = {0};
			net.minecraft.world.phys.Vec3[] end = {null};
			add(20, () -> server(mc, p -> p.teleportTo(p.level(), 0.5, -60, 0.5, java.util.Set.of(), 0, 4, true)));
			add(2, () -> server(mc, p -> {
				Course course = Course.plan(p, cast);
				length[0] = course.points.size();
				end[0] = course.end();
				FuseCast.start(p, cast, 1);
			}));
			steps.add(() -> wait = Math.max(3, length[0] / 2));
			add(1, () -> shot(mc, name + "tengah"));
			steps.add(() -> wait = Math.max(1, length[0] - length[0] / 2 - 4));
			add(1, () -> {
				shot(mc, name + "ujung");
				double off = mc.player.position().distanceTo(end[0]);
				Mineadd.LOG.info("[grimoire] {} {} tick, meleset {}", cast.id(), length[0], off);
				if (off > 3) {
					fail(cast.id() + " meleset " + off + " dari ujung jalurnya");
				}
			});
			steps.add(() -> wait = cast.kind() == Kind.CALAMITY ? 60 : 12);
			add(1, () -> shot(mc, name + "sesudah"));
		}
		add(1, () -> mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON));
	}

	private static void castClick(Minecraft mc, int x, int y) {
		Screen screen = mc.gui.screen();
		screen.mouseClicked(new MouseButtonEvent((screen.width - 300) / 2 + x, Math.max(2, (screen.height - 236) / 2) + y, new MouseButtonInfo(1, 0)), false);
	}

	private void fail(String why) {
		failed = true;
		Mineadd.LOG.error("[grimoire] GAGAL: {}", why);
	}

	private void known(Minecraft mc, String id, boolean wanted) {
		add(3, () -> server(mc, p -> {
			if (Grimoire.knows(p, Thing.byId(id)) != wanted) {
				fail(id + (wanted ? " tidak ditemukan" : " seharusnya tidak ada"));
			}
		}));
	}

	private void find(Minecraft mc, String text) {
		add(2, () -> {
			click(mc, ROW_X, SEARCH_Y);
			mc.gui.screen().children().stream().filter(EditBox.class::isInstance).map(EditBox.class::cast).forEach(box -> box.setValue(text));
		});
	}

	private static MouseButtonEvent at(Screen screen, int x, int y) {
		return at(screen, x, y, 1);
	}

	private static MouseButtonEvent at(Screen screen, int x, int y, int button) {
		return new MouseButtonEvent((screen.width - 416) / 2 + x, Math.max(2, (screen.height - 232) / 2) + y, new MouseButtonInfo(button, 0));
	}

	private static void click(Minecraft mc, int x, int y) {
		Screen screen = mc.gui.screen();
		screen.mouseClicked(at(screen, x, y), false);
		screen.mouseReleased(at(screen, x, y));
	}

	private void drag(Minecraft mc, int fromX, int fromY, int toX, int toY) {
		add(1, () -> mc.gui.screen().mouseClicked(at(mc.gui.screen(), fromX, fromY), false));
		for (int i = 1; i <= 4; i++) {
			int part = i;
			add(1, () -> mc.gui.screen().mouseDragged(at(mc.gui.screen(), fromX + (toX - fromX) * part / 4, fromY + (toY - fromY) * part / 4), (toX - fromX) / 4.0, (toY - fromY) / 4.0));
		}
		add(1, () -> mc.gui.screen().mouseReleased(at(mc.gui.screen(), toX, toY)));
	}

	private static void tap(Minecraft mc, int key) {
		mc.gui.screen().keyPressed(new KeyEvent(key, key, 0, false));
	}

	private static void key(Minecraft mc, int key, boolean down) {
		mc.keyboardHandler.keyPress(mc.getWindow().handle(), down ? 1 : 0, new KeyEvent(key, key, 0, false));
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
		Screenshot.grab(mc.gameDirectory, name + ".png", mc.gameRenderer.mainRenderTarget(), 1, text -> Mineadd.LOG.info("[grimoire] {}", name));
	}
}
