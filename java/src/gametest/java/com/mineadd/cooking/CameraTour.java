package com.mineadd.cooking;

import com.mineadd.test.Cases;
import com.mineadd.Mineadd;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.function.Consumer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;


/** Kamera awal per world dan kamera blok, diperiksa di game asli: models/alat/kamera.sh. Aktif hanya dengan -Dmineadd.autopilot=kamera. */
public class CameraTour implements ClientModInitializer {
	private static final BlockPos ROOM = new BlockPos(0, 220, 0), STATION = ROOM.offset(0, 1, 3);
	private final Deque<Runnable> steps = new ArrayDeque<>();
	private int wait = 40, total, worst;
	private boolean planned, watching;
	private volatile boolean busy, failed;

	@Override
	public void onInitializeClient() {
		if ("kamera".equals(System.getProperty("mineadd.autopilot"))) {
			// Tanpa Rig.off: di sini justru tampilan awalnya yang diperiksa
			ClientTickEvents.END_CLIENT_TICK.register(this::tick);
		}
	}

	private void tick(Minecraft mc) {
		if (++total > 20 * 150) {
			fail("waktu habis");
			Runtime.getRuntime().halt(1);
		}
		if (watching && mc.level != null) { // tiap tick: lensanya tidak boleh berada di dalam blok
			BlockPos lens = BlockPos.containing(mc.gameRenderer.mainCamera().position());
			if (mc.level.getBlockState(lens).isSolidRender()) {
				worst++;
			}
		}
		if (busy || wait-- > 0 || mc.gui.overlay() != null) {
			return;
		}
		wait = 0;
		if (!planned) {
			if (!(mc.gui.screen() instanceof TitleScreen)) {
				return;
			}
			planned = true;
			plan(mc);
		}
		steps.poll().run();
	}

	private void fail(String why) {
		Mineadd.LOG.error("[kamera] GAGAL: {}", why);
		failed = true;
	}

	private void create(Minecraft mc, String name) {
		add(100, () -> mc.createWorldOpenFlows().createFreshLevel(name, new LevelSettings(name, GameType.SURVIVAL, new LevelSettings.DifficultySettings(Difficulty.PEACEFUL, false, false), true, WorldDataConfiguration.DEFAULT),
				new WorldOptions(20261225, false, false), access -> access.lookupOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT).value().createWorldDimensions(), mc.gui.screen()));
	}

	private void view(Minecraft mc, CameraType want, String when) {
		add(5, () -> {
			if (mc.player == null || mc.options.getCameraType() != want) {
				fail(when + ": kamera " + mc.options.getCameraType() + ", seharusnya " + want);
			}
		});
	}

	private void leave(Minecraft mc) {
		add(60, () -> {
			mc.level.disconnect(net.minecraft.network.chat.Component.empty());
			mc.disconnectWithSavingScreen();
			mc.gui.setScreen(new TitleScreen());
		});
	}

	private static double away(Minecraft mc) {
		return mc.gameRenderer.mainCamera().position().distanceTo(mc.player.getEyePosition());
	}

	private void expect(Minecraft mc, String when, double min, double max) {
		add(1, () -> {
			double away = away(mc);
			Mineadd.LOG.info("[kamera] {}: {} blok dari mata", when, String.format("%.2f", away));
			if (away < min || away > max) {
				fail(when + ": jaraknya " + away);
			}
		});
	}

	private void plan(Minecraft mc) {
		mc.options.pauseOnLostFocus = false;
		mc.options.renderDistance().set(3);
		create(mc, "kamera1");
		view(mc, CameraType.THIRD_PERSON_BACK, "world baru");
		add(10, () -> mc.options.setCameraType(CameraType.FIRST_PERSON));
		leave(mc);
		add(1, () -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT)); // sisa dari world lain tidak boleh terbawa
		add(100, () -> mc.createWorldOpenFlows().openWorld("kamera1", () -> fail("batal dibuka")));
		view(mc, CameraType.FIRST_PERSON, "masuk lagi");
		// Tempat terbuka
		add(40, () -> server(mc, p -> room(p, false)));
		expect(mc, "sebelum dibuka", 0, 0.01);
		open(mc);
		expect(mc, "memilih bahan", 6, 8);
		add(5, () -> shot(mc, "1-jauh"));
		add(60, () -> press(mc, CookingStationMenu.COOK));
		expect(mc, "memasak", 0.5, 3);
		add(5, () -> shot(mc, "2-bahu"));
		add(5, () -> press(mc, CookingStationMenu.COOK));
		add(40, () -> { });
		expect(mc, "dihentikan", 6, 8);
		add(40, () -> mc.player.closeContainer());
		expect(mc, "ditutup", 0, 0.01);
		view(mc, CameraType.FIRST_PERSON, "ditutup");
		// Lorong selebar satu blok
		add(40, () -> server(mc, p -> room(p, true)));
		add(1, () -> watching = true);
		open(mc);
		add(5, () -> shot(mc, "3-sempit-jauh"));
		add(60, () -> press(mc, CookingStationMenu.COOK));
		add(5, () -> shot(mc, "4-sempit-bahu"));
		add(40, () -> mc.player.closeContainer());
		add(1, () -> {
			watching = false;
			if (worst > 0) {
				fail("lensa di dalam blok selama " + worst + " tick");
			}
		});
		// Dimatikan: kameranya diam, animasinya tetap jalan
		add(5, () -> com.mineadd.client.cutscene.BlockCamera.turn(false));
		add(40, () -> server(mc, p -> room(p, false)));
		open(mc);
		add(60, () -> press(mc, CookingStationMenu.COOK));
		expect(mc, "kamera blok mati", 0, 0.01);
		add(5, () -> {
			shot(mc, "5-mati");
			if (!com.mineadd.client.anim.PlayerMoves.playing(mc.player, 0)) {
				fail("animasinya ikut mati");
			}
		});
		add(5, () -> mc.player.closeContainer());
		leave(mc);
		create(mc, "kamera2");
		view(mc, CameraType.THIRD_PERSON_BACK, "world baru kedua");
		add(20, () -> {
			if (failed) {
				Runtime.getRuntime().halt(1);
			}
			Mineadd.LOG.info("[kamera] SEMUA LANGKAH LULUS");
			mc.stop();
		});
	}

	private void open(Minecraft mc) {
		add(40, () -> server(mc, p -> p.openMenu(station(p))));
	}

	private static CookingStationBlockEntity station(ServerPlayer p) {
		return (CookingStationBlockEntity) p.level().getBlockEntity(STATION);
	}

	private static void room(ServerPlayer p, boolean narrow) {
		ServerLevel level = p.level();
		for (BlockPos at : BlockPos.betweenClosed(ROOM.offset(-9, 0, -9), ROOM.offset(9, 5, 6))) {
			boolean wall = at.getY() == ROOM.getY() || narrow && (at.getX() != 0 || at.getY() > ROOM.getY() + 2 || at.getZ() < 0 || at.getZ() > 3);
			level.setBlock(at, (wall ? Blocks.STONE_BRICKS : Blocks.AIR).defaultBlockState(), 2);
		}
		level.setBlockAndUpdate(STATION, Kitchen.STATION.defaultBlockState().setValue(CookingStationBlock.FACING, Direction.NORTH));
		station(p).furnish();
		station(p).setMethod(Method.CUT);
		station(p).setItem(0, new ItemStack(Items.BEEF, 8));
		station(p).setItem(1, new ItemStack(Items.CARROT, 8));
		station(p).setItem(2, new ItemStack(Items.EGG, 8));
		p.teleportTo(level, 0.5, ROOM.getY() + 1, 1.5, java.util.Set.of(), 0, 25, true);
		Cases.time(level, 6000);
	}

	private static void press(Minecraft mc, int button) {
		mc.gameMode.handleInventoryButtonClick(mc.player.containerMenu.containerId, button);
	}

	private void add(int after, Runnable step) {
		steps.add(() -> {
			step.run();
			wait = after;
		});
	}

	private void server(Minecraft mc, Consumer<ServerPlayer> action) {
		var server = mc.getSingleplayerServer();
		busy = true;
		server.execute(() -> {
			try {
				action.accept(server.getPlayerList().getPlayer(mc.player.getUUID()));
			} catch (Exception e) {
				Mineadd.LOG.error("[kamera] GAGAL", e);
				failed = true;
			}
			busy = false;
		});
	}

	private static void shot(Minecraft mc, String name) {
		mc.gui.toastManager().clear();
		Screenshot.grab(mc.gameDirectory, name + ".png", mc.gameRenderer.mainRenderTarget(), 1, text -> Mineadd.LOG.info("[kamera] foto {}", name));
	}
}
