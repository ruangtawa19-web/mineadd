package com.mineadd.magic.art;

import com.mineadd.test.Cases;
import com.mineadd.test.Rig;
import net.minecraft.world.entity.EntityTypes;
import com.mineadd.Mineadd;
import com.mineadd.client.cutscene.CutsceneCamera;
import com.mineadd.client.render.GradeTag;
import com.mineadd.client.ui.ArtScreen;
import com.mineadd.client.ui.ComboScreen;
import com.mineadd.item.gear.Gear;
import com.mineadd.magic.Vitals;
import com.mineadd.magic.Wands;
import com.mineadd.magic.Weapon;
import com.mineadd.net.CutscenePayload;
import com.mineadd.registry.ModItems;
import com.mineadd.registry.ModParticles.Element;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.function.Consumer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.zombie.Husk;
import net.minecraft.world.entity.monster.skeleton.Skeleton;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.Vec3;
import com.mojang.blaze3d.platform.InputConstants;

/** Memotret Buku Jurus, tongkat, dan semua bentuk jurus baru di game asli: models/alat/jurus.sh. Aktif hanya dengan -Dmineadd.autopilot=jurus. */
public class ArtTour implements ClientModInitializer {
	private static final Vec3 STAND = new Vec3(0.5, -60, 0.5);
	/** PENDEK=1: layar dan tangkis saja, tanpa foto semua bentuk. */
	private static final boolean SHORT = System.getenv("PENDEK") != null;
	private final Deque<Runnable> steps = new ArrayDeque<>();
	private int wait = 40, total;

	@Override
	public void onInitializeClient() {
		if ("jurus".equals(System.getProperty("mineadd.autopilot"))) {
			ClientTickEvents.END_CLIENT_TICK.register(this::tick);
		}
	}

	private void tick(Minecraft mc) {
		if (++total > 20 * 420) {
			Mineadd.LOG.error("[jurus] GAGAL: waktu habis");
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
				mc.createWorldOpenFlows().createFreshLevel("jurus", new LevelSettings("jurus", GameType.SURVIVAL, new LevelSettings.DifficultySettings(Difficulty.NORMAL, false, false), true, WorldDataConfiguration.DEFAULT),
						new WorldOptions(1, false, false), access -> access.lookupOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT).value().createWorldDimensions(), mc.gui.screen());
				wait = 60;
			}
			return;
		}
		if (steps.isEmpty()) {
			if (mc.gui.screen() != null) {
				return; // layar masuk dunia masih tampil di mesin lambat, tombol belum sampai ke permainan
			}
			plan(mc);
		}
		steps.poll().run();
	}

	private static Item weapon(Weapon weapon) {
		return switch (weapon) {
			case STAFF -> Gear.WANDS.getLast();
			case SWORD -> Items.DIAMOND_SWORD;
			case GREATSWORD -> Gear.EMBER_GREATSWORD;
			case DAGGER -> Gear.AZURE_DAGGER;
			case AXE -> Items.DIAMOND_AXE;
			case HAMMER -> Gear.WARDEN_HAMMER;
			case SPEAR -> Gear.THORN_SPEAR;
			case SCYTHE -> Gear.UMBRA_SCYTHE;
			case BOW -> Gear.CRYSTAL_BOW;
			case CROSSBOW -> Items.CROSSBOW;
		};
	}

	/** Tick saat ketukan tengahnya paling kelihatan, dihitung dari saat dipakai. */
	private static int peak(Form form) {
		List<Beat> hits = form.beats.stream().filter(b -> b.part() > 0).toList();
		int late = form == Form.SKY_HAMMER || form == Form.DRAGON_DIVE || form == Form.GRENADE_BOLT ? 13 : form == Form.ARROW_RAIN || form == Form.SWORD_RAIN ? 5 : form == Form.BOLT_MINE ? 10 : 2;
		return hits.get(hits.size() / 2).delay() + late;
	}

	private void hold(Minecraft mc, Item item) {
		server(mc, p -> p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item)));
	}

	private void plan(Minecraft mc) {
		add(15, () -> server(mc, p -> {
			p.teleportTo(p.level(), STAND.x, STAND.y, STAND.z, java.util.Set.of(), 0, 0, true);
			Cases.time(p.level(), 12500);
			for (int i = 0; i < 4; i++) {
				p.setItemSlot(new EquipmentSlot[] {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}[i], new ItemStack(Gear.UMBRA_SET.get(i)));
			}
			for (int i = 0; i < 27 && i < Gear.WANDS.size(); i++) {
				p.getInventory().setItem(9 + i, new ItemStack(Gear.WANDS.get(Gear.WANDS.size() - 1 - i)));
			}
			Mastery.set(p, new Art(Form.METEOR, Element.FIRE), 1000);
			Mastery.set(p, new Art(Form.TORNADO, Element.WIND, Element.FROST), 340);
			Mastery.set(p, new Art(Form.TIDE, Element.WATER), 170);
			Mastery.set(p, new Art(Form.BLADE_DANCE, Element.STEEL), 75);
			Mastery.set(p, new Art(Form.TWIN_CUT, Element.HOLY), 31);
			Mastery.set(p, new Art(Form.BOLT, Element.SHADOW), 6);
		}));
		// Layar: dibuka dengan tombol U sungguhan, lalu diklik
		add(10, () -> hold(mc, ModItems.WAND_BEGINNER));
		add(3, () -> key(mc, InputConstants.KEY_U, true));
		add(5, () -> key(mc, InputConstants.KEY_U, false));
		add(1, () -> {
			if (!(mc.gui.screen() instanceof ArtScreen)) {
				Mineadd.LOG.error("[jurus] GAGAL: tombol U tidak membuka Buku Jurus");
				mc.gui.setScreen(new ArtScreen(null));
			}
		});
		add(3, () -> shot(mc, "layar-0-spell"));
		add(3, () -> press(mc, 8 + 3 * 17 + 8, 38)); // elemen angin
		add(3, () -> press(mc, 8 + 62 + 72 + 30, 56)); // gabungan kedua
		add(3, () -> press(mc, 8 + 62 + 5 * 20 + 9, 68 + 4 * 26 + 9)); // bentuk keenam di baris area
		add(3, () -> press(mc, 226 + 13, 232 - 60)); // pasang ke WA
		add(3, () -> shot(mc, "layar-1-gabungan"));
		add(3, () -> press(mc, 8 + 19 + 9, 15)); // pedang
		add(3, () -> press(mc, 8 + 17 + 8, 38));
		add(3, () -> shot(mc, "layar-2-pedang"));
		add(3, () -> press(mc, 8 + 9 * 19 + 9, 15));
		add(3, () -> shot(mc, "layar-3-busur-silang"));
		add(3, () -> press(mc, 8 + 10 * 19 + 9, 15));
		add(3, () -> shot(mc, "layar-4-jurusku"));
		add(20, () -> {
			mc.gui.setScreen(null);
			mc.gui.setScreen(new ComboScreen());
		});
		add(3, () -> shot(mc, "layar-5-kombo"));
		add(3, () -> {
			mc.gui.setScreen(null);
			mc.gui.setScreen(new InventoryScreen(mc.player));
		});
		add(3, () -> shot(mc, "layar-6-tongkat"));
		// Bawaan pedang: W dan A diketuk bersamaan, tanpa Alt
		add(10, () -> {
			mc.gui.setScreen(null);
			hold(mc, Items.DIAMOND_SWORD);
		});
		add(12, () -> key(mc, InputConstants.KEY_LALT, true));
		add(1, () -> shot(mc, "layar-7-daftar-pedang"));
		add(10, () -> {
			key(mc, InputConstants.KEY_LALT, false);
			server(mc, p -> Vitals.of(p).refill());
		});
		tap(mc, "pedang", true);
		add(10, () -> hold(mc, Items.DIAMOND_AXE)); // alat kerja: ketukan tanpa Alt tidak boleh memicu skill
		tap(mc, "kapak", false);
		parry(mc);
		for (int i = 0; i < 12 && !SHORT; i++) {
			int at = i;
			add(6, () -> {
				look(STAND.add(-1.7, 1.7, 2.4), STAND.add(0, 1.2, 0));
				hold(mc, Gear.WANDS.get(Gear.WANDS.size() - 12 + at));
			});
			add(1, () -> shot(mc, "legenda-%02d".formatted(at)));
		}
		add(5, () -> server(mc, p -> husks(p, 1)));
		int n = 0;
		for (Form form : Form.values()) {
			if (form.shape != null || SHORT) {
				continue;
			}
			List<Element> own = List.of(Element.values()).stream().filter(form::allows).toList();
			Element element = own.get(n++ * 5 % own.size());
			Art art = form.spell() && n % 2 == 0 ? Art.all().stream().filter(a -> a.form() == form && a.second() != null).toList().get(n % 12) : new Art(form, element);
			add(8, () -> {
				look(STAND.add(-6.5, 3.4, -1.5), STAND.add(0, 1, 2.8));
				server(mc, p -> {
					p.level().getEntitiesOfClass(Husk.class, p.getBoundingBox().inflate(60)).forEach(Entity::discard);
					husks(p, 1);
					p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(weapon(form.weapon)));
					p.teleportTo(p.level(), STAND.x, STAND.y, STAND.z, java.util.Set.of(), 0, 12, true);
					p.setDeltaMovement(Vec3.ZERO);
					Vitals.of(p).refill();
				});
			});
			add(peak(form) + 1, () -> ClientPlayNetworking.send(new ArtBook.Use(art.id())));
			add(Math.max(5, form.beats.getLast().delay() + 28 - peak(form)), () -> shot(mc, "bentuk-%02d-%s".formatted(form.ordinal(), form.id())));
			// Pemain sungguhan ikut melesat dan melompat: jurusnya tetap harus mengenai musuh di depan
			add(1, () -> server(mc, p -> {
				float most = 0, all = 0;
				for (Husk husk : p.level().getEntitiesOfClass(Husk.class, p.getBoundingBox().inflate(60))) {
					most = Math.max(most, husk.getMaxHealth() - husk.getHealth());
					all += husk.getMaxHealth() - husk.getHealth();
				}
				if (form.area == Area.CHAIN) { // yang berantai membagi pukulannya ke semua musuh
					most = all;
				}
				float promised = form.damage() * (form.spell() ? Wands.power(p, art.first(), art.second()) : com.mineadd.magic.craft.Blow.weapon(p));
				Mineadd.LOG.info("[jurus] {} kena {} dari {}", art.id(), most, promised);
				if (most < promised * 0.6f) {
					Mineadd.LOG.error("[jurus] GAGAL: {} hanya kena {} dari {}", art.id(), most, promised);
				}
			}));
		}
		add(20, () -> {
			Mineadd.LOG.info("[jurus] SEMUA LANGKAH LULUS");
			mc.stop();
		});
	}

	/** Klik kanan sungguhan dengan pedang tepat sebelum panah sampai: pemain utuh, pemanahnya yang kena. */
	private void parry(Minecraft mc) {
		add(8, () -> {
			look(STAND.add(-3.2, 2.2, -1.6), STAND.add(0, 1.2, 1.6));
			hold(mc, Items.DIAMOND_SWORD);
			server(mc, p -> {
				p.teleportTo(p.level(), STAND.x, STAND.y, STAND.z, java.util.Set.of(), 0, 0, true);
				p.setHealth(p.getMaxHealth());
				Vitals.of(p).refill();
				Skeleton archer = EntityTypes.SKELETON.create(p.level(), net.minecraft.world.entity.EntitySpawnReason.EVENT);
				archer.setNoAi(true);
				archer.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
				archer.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Gear.GRAVE_BLADE)); // rank A, di atas pedang berlian
				archer.snapTo(STAND.x, STAND.y, STAND.z + 7, 180, 0);
				p.level().addFreshEntity(archer);
			});
		});
		add(20, () -> look(STAND.add(1.1, 2.1, 2), STAND.add(0, 1.6, 7)));
		add(1, () -> {
			if (GradeTag.shown() != Rank.A) {
				Mineadd.LOG.error("[jurus] GAGAL: rank musuh yang tampil {}, seharusnya A", GradeTag.shown());
			}
			shot(mc, "layar-9-rank-musuh");
		});
		add(4, () -> look(STAND.add(-3.2, 2.2, -1.6), STAND.add(0, 1.2, 1.6)));
		add(2, () -> KeyMapping.click(InputConstants.getKey(mc.options.keyUse.saveString())));
		add(4, () -> server(mc, p -> {
			Arrow arrow = EntityTypes.ARROW.create(p.level(), net.minecraft.world.entity.EntitySpawnReason.EVENT);
			arrow.setOwner(p.level().getEntitiesOfClass(Skeleton.class, p.getBoundingBox().inflate(20)).getFirst());
			arrow.setPos(STAND.add(0, 1.4, 2.6));
			arrow.shoot(0, 0, -1, 1.4f, 0);
			p.level().addFreshEntity(arrow);
		}));
		add(20, () -> shot(mc, "layar-8-tangkis"));
		add(3, () -> server(mc, p -> {
			Skeleton archer = p.level().getEntitiesOfClass(Skeleton.class, p.getBoundingBox().inflate(20)).getFirst();
			boolean hit = archer.getHealth() < archer.getMaxHealth(), whole = p.getHealth() == p.getMaxHealth();
			archer.discard();
			if (hit && whole) {
				Mineadd.LOG.info("[jurus] tangkis dengan klik kanan berhasil");
			} else {
				Mineadd.LOG.error("[jurus] GAGAL: tangkis, pemanah kena {}, pemain utuh {}", hit, whole);
			}
		}));
	}

	/** Ketukan W dan A sungguhan. */
	private void tap(Minecraft mc, String what, boolean expected) {
		add(5, () -> server(mc, p -> Vitals.of(p).refill()));
		add(2, () -> {
			key(mc, InputConstants.KEY_W, true);
			key(mc, InputConstants.KEY_A, true);
		});
		add(5, () -> {
			key(mc, InputConstants.KEY_W, false);
			key(mc, InputConstants.KEY_A, false);
		});
		add(15, () -> server(mc, p -> {
			if (Vitals.of(p).energy() < Vitals.MAX - 5 != expected) {
				Mineadd.LOG.error("[jurus] GAGAL: ketukan WA dengan {}, energi {}", what, Vitals.of(p).energy());
			}
		}));
	}

	/** Klik di x, y dari pojok kiri atas panelnya. */
	private static void press(Minecraft mc, int x, int y) {
		if (!mc.gui.screen().mouseClicked(new net.minecraft.client.input.MouseButtonEvent((mc.gui.screen().width - 416) / 2 + x, Math.max(2, (mc.gui.screen().height - 232) / 2) + y, new net.minecraft.client.input.MouseButtonInfo(1, 0)), false)) {
			Mineadd.LOG.error("[jurus] GAGAL: klik {} {} tidak mengenai apa pun", x, y);
		}
	}

	/** Tiga husk diam, yang terdekat away + 2 blok di depan. */
	private static void husks(ServerPlayer p, double away) {
		for (int i = 0; i < 3; i++) {
			Husk husk = EntityTypes.HUSK.create(p.level(), net.minecraft.world.entity.EntitySpawnReason.EVENT);
			husk.setNoAi(true);
			husk.snapTo(STAND.x + new double[] {0, 1.5, -1.5}[i], STAND.y, STAND.z + new double[] {3, 4, 4}[i] + away - 1, 180, 0);
			husk.setYHeadRot(180);
			husk.setYBodyRot(180);
			husk.getAttribute(Attributes.MAX_HEALTH).setBaseValue(9000);
			husk.setHealth(9000);
			p.level().addFreshEntity(husk);
		}
	}

	private static void key(Minecraft mc, int key, boolean down) {
		mc.keyboardHandler.keyPress(mc.getWindow().handle(), down ? 1 : 0, new net.minecraft.client.input.KeyEvent(key, key, 0, false));
	}

	private static void look(Vec3 from, Vec3 to) {
		CutsceneCamera.play(new CutscenePayload(2000, Component.empty(), Component.empty(), new CutscenePayload.Caption(5000, false),
				List.of(new CutscenePayload.Shot(0, 0, from, to)), List.of()));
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
		Screenshot.grab(mc.gameDirectory, name + ".png", mc.gameRenderer.mainRenderTarget(), 1, text -> Mineadd.LOG.info("[jurus] {}", name));
	}
}
