package com.mineadd.magic.craft;

import com.mineadd.test.Cases;
import com.mineadd.test.Rig;
import net.minecraft.world.entity.EntityTypes;
import com.mineadd.Mineadd;
import com.mineadd.client.cutscene.CutsceneCamera;
import com.mineadd.client.ui.ComboScreen;
import com.mineadd.client.ui.CraftScreen;
import com.mineadd.item.BeginnerWandItem;
import com.mineadd.item.gear.Gear;
import com.mineadd.magic.BasicMagic;
import com.mineadd.magic.Vitals;
import com.mineadd.magic.fuse.Atom;
import com.mineadd.net.CutscenePayload;
import com.mineadd.registry.ModItems;
import com.mineadd.registry.ModParticles.Element;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.function.Consumer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.zombie.Husk;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import com.mojang.blaze3d.platform.InputConstants;

/** Memotret meja racik, layarnya, baris slotnya, dan semua bentuk di game asli: models/alat/racik.sh. Aktif hanya dengan -Dmineadd.autopilot=racik. */
public class CraftTour implements ClientModInitializer {
	private static final Vec3 STAND = new Vec3(0.5, -60, 0.5);
	private static final BlockPos BENCH = new BlockPos(0, -60, -3);
	/** Tick sesudah dipakai, saat bentuk ini paling kelihatan. */
	private static final int[] PEAK = {7, 3, 8, 15, 6, 7};
	private final Deque<Runnable> steps = new ArrayDeque<>();
	private int wait = 40, total;

	@Override
	public void onInitializeClient() {
		if ("racik".equals(System.getProperty("mineadd.autopilot"))) {
			ClientTickEvents.END_CLIENT_TICK.register(this::tick);
		}
	}

	private void tick(Minecraft mc) {
		if (++total > 20 * 300) {
			Mineadd.LOG.error("[racik] GAGAL: waktu habis");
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
				mc.createWorldOpenFlows().createFreshLevel("racik", new LevelSettings("racik", GameType.SURVIVAL, new LevelSettings.DifficultySettings(Difficulty.NORMAL, false, false), true, WorldDataConfiguration.DEFAULT),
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

	/** Serangan biasa Tongkat Pemula dengan enam elemen: pukulan 1 sampai 3 dari samping dan dari mata pemain, diganti lewat jongkok + klik kiri sungguhan. Hanya dengan SIHIR=1. */
	private void planBasic(Minecraft mc) {
		add(20, () -> server(mc, p -> {
			p.teleportTo(p.level(), STAND.x, STAND.y, STAND.z, java.util.Set.of(), 0, 0, true);
			Cases.time(p.level(), 12500);
			p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.WAND_BEGINNER));
			husks(p, 3);
		}));
		for (int view = 0; view < 2; view++) {
			int from = view;
			add(5, () -> {
				CutsceneCamera.stop();
				if (from == 0) {
					look(STAND.add(-5.6, 3, -2.6), STAND.add(0, 1.3, 1.6));
				}
			});
			for (int i = 0; i < Atom.ELEMENTS.size(); i++) {
				Atom atom = Atom.ELEMENTS.get(i);
				add(2, () -> {
					if (BasicMagic.chosen(mc.player) != atom) {
						Mineadd.LOG.error("[racik] GAGAL: elemen tongkat {}, seharusnya {}", BasicMagic.chosen(mc.player), atom);
					}
				});
				for (int step = 1; step <= 3; step++) {
					String name = "sihir-%d-%d-%s-%d".formatted(from, i, atom.id(), step);
					add(4, () -> server(mc, p -> {
						Vitals.of(p).refill();
						BeginnerWandItem.strike(p.level(), p);
					}));
					add(12, () -> shot(mc, name));
				}
				add(25, () -> {});
				add(4, () -> mc.options.keyShift.setDown(true));
				add(1, () -> KeyMapping.click(InputConstants.getKey(mc.options.keyAttack.saveString())));
				add(6, () -> shot(mc, "sihir-%d-%d-%s-ganti".formatted(from, atom.ordinal(), atom.id())));
				add(4, () -> mc.options.keyShift.setDown(false));
			}
		}
	}

	private void plan(Minecraft mc) {
		if (System.getenv("SIHIR") != null) {
			planBasic(mc);
			add(20, () -> {
				Mineadd.LOG.info("[racik] SEMUA LANGKAH LULUS");
				mc.stop();
			});
			return;
		}
		add(15, () -> server(mc, p -> {
			p.teleportTo(p.level(), STAND.x, STAND.y, STAND.z, java.util.Set.of(), 0, 0, true);
			Cases.time(p.level(), 12500);
			p.level().setBlockAndUpdate(BENCH, CraftContent.BENCH.defaultBlockState());
			for (int i = 0; i < 4; i++) {
				p.setItemSlot(new EquipmentSlot[] {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}[i], new ItemStack(Gear.UMBRA_SET.get(i)));
			}
			CraftBook.set(p, 0, new Formula(Shape.SLASH, Element.FROST, List.of(Extra.CHILL), List.of(Boost.POWER)));
			CraftBook.set(p, 1, new Formula(Shape.SLAM, Element.FIRE, List.of(Extra.BURN), List.of()));
			CraftBook.set(p, 2, new Formula(Shape.SPIN, Element.SHADOW, List.of(), List.of()));
			p.getInventory().add(new ItemStack(Items.PAPER, 5));
			p.getInventory().add(new ItemStack(Items.LAPIS_LAZULI, 20));
			p.getInventory().add(CraftContent.scroll(new Formula(Shape.VORTEX, Element.WIND, List.of(Extra.LEECH), List.of(Boost.WIDE))));
		}));
		// Meja dari dekat, lalu layarnya
		add(8, () -> look(Vec3.atCenterOf(BENCH).add(1.3, 1.1, 1.5), Vec3.atCenterOf(BENCH)));
		add(1, () -> shot(mc, "meja-blok"));
		add(5, () -> {
			CutsceneCamera.stop();
			server(mc, p -> p.teleportTo(p.level(), STAND.x, STAND.y, STAND.z, java.util.Set.of(), 180, 20, true));
		});
		add(10, () -> mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(BENCH), Direction.UP, BENCH, false)));
		add(1, () -> {
			if (!(mc.gui.screen() instanceof CraftScreen)) {
				Mineadd.LOG.error("[racik] GAGAL: layar meja tidak terbuka");
			}
			shot(mc, "layar-0");
		});
		// Klik sungguhan: elemen es, bekukan, kuat dua kali; lalu yang terlalu berat; lalu racik
		int[][] clicks = {{6, 73}, {1, 133}, {0, 171}, {0, 171}};
		add(10, () -> press(mc, clicks[0]));
		add(10, () -> press(mc, clicks[1]));
		add(10, () -> press(mc, clicks[2]));
		add(10, () -> press(mc, clicks[3]));
		add(1, () -> shot(mc, "layar-1"));
		add(10, () -> press(mc, new int[] {2, 171}));
		add(10, () -> press(mc, new int[] {3, 35}));
		add(1, () -> shot(mc, "layar-2"));
		add(5, () -> {
			mc.gui.setScreen(null);
			mc.gui.setScreen(new ComboScreen());
		});
		add(1, () -> shot(mc, "layar-kombo"));
		// Daftar kombo saat Alt ditahan
		add(20, () -> {
			mc.gui.setScreen(null);
			server(mc, p -> {
				p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Gear.EMBER_GREATSWORD));
				p.teleportTo(p.level(), STAND.x, STAND.y, STAND.z, java.util.Set.of(), 0, 5, true);
			});
		});
		add(12, () -> key(mc, InputConstants.KEY_LALT, true));
		add(1, () -> shot(mc, "baris-kombo"));
		// Ketukan sungguhan: W dua kali selama Alt ditahan
		for (int i = 0; i < 4; i++) {
			boolean down = i % 2 == 0;
			add(2, () -> key(mc, InputConstants.KEY_W, down));
		}
		add(1, () -> shot(mc, "baris-jeda"));
		add(5, () -> key(mc, InputConstants.KEY_LALT, false));
		add(1, () -> server(mc, p -> {
			if (Vitals.of(p).energy() > Vitals.MAX - 5) {
				Mineadd.LOG.error("[racik] GAGAL: WW tidak mengeluarkan racikan pertama");
			}
		}));
		add(10, () -> server(mc, p -> {
			husks(p, 1);
		}));
		for (Shape shape : Shape.values()) {
			if (shape.spell) {
				continue;
			}
			for (int i = 0; i < 2; i++) {
				Element element = Formula.ELEMENTS.get((shape.ordinal() * 2 + i * 5) % Formula.ELEMENTS.size());
				add(7, () -> {
					look(STAND.add(-6.5, 3.4, -1.5), STAND.add(0, 1, 2.8));
					server(mc, p -> {
						Item held = shape.move.startsWith("dagger") ? Gear.AZURE_DAGGER : shape.move.startsWith("spear") ? Gear.THORN_SPEAR
								: shape.move.startsWith("hammer") ? Gear.WARDEN_HAMMER : shape.move.startsWith("axe") ? Gear.ORC_CLEAVER : shape.move.startsWith("sword") ? Gear.GRAVE_BLADE : Gear.EMBER_GREATSWORD;
						p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(held));
						p.teleportTo(p.level(), STAND.x, STAND.y, STAND.z, java.util.Set.of(), 0, 12, true);
						p.setDeltaMovement(Vec3.ZERO);
						Vitals.of(p).refill();
						CraftBook.set(p, 3, new Formula(shape, element, List.of(), List.of()));
					});
				});
				// Lewat jalur pemain sungguhan: paket dari client
				add(PEAK[shape.ordinal() - Shape.SLASH.ordinal()] + 1, () -> ClientPlayNetworking.send(new CraftPayloads.Use(3)));
				String name = "bentuk-%02d-%d".formatted(shape.ordinal(), i);
				add(1, () -> server(mc, p -> {
					if (Vitals.of(p).energy() >= Vitals.MAX) {
						Mineadd.LOG.error("[racik] GAGAL: {} tidak keluar", shape);
					}
				}));
				add(30, () -> shot(mc, name));
			}
		}
		add(20, () -> {
			Mineadd.LOG.info("[racik] SEMUA LANGKAH LULUS");
			mc.stop();
		});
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

	/** Klik kolom ke-n di baris setinggi y dari tepi atas layar meja. */
	private static void press(Minecraft mc, int[] at) {
		double x = (mc.gui.screen().width - 398) / 2.0 + 8 + at[0] * 19 + 9, y = Math.max(2, (mc.gui.screen().height - 226) / 2) + at[1] + 9;
		if (!mc.gui.screen().mouseClicked(new net.minecraft.client.input.MouseButtonEvent(x, y, new net.minecraft.client.input.MouseButtonInfo(1, 0)), false)) {
			Mineadd.LOG.error("[racik] GAGAL: klik {} {} tidak mengenai apa pun", at[0], at[1]);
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
		Screenshot.grab(mc.gameDirectory, name + ".png", mc.gameRenderer.mainRenderTarget(), 1, text -> Mineadd.LOG.info("[racik] {}", name));
	}
}
