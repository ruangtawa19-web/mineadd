package com.mineadd.vista;

import com.mineadd.test.Rig;
import com.mineadd.test.Rig;
import net.minecraft.world.entity.EntityTypes;
import com.mineadd.Mineadd;
import com.mineadd.client.cutscene.CutsceneCamera;
import com.mineadd.client.vista.Horizon;
import com.mineadd.registry.ModEntities;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.function.Consumer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.GenericMessageScreen;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

/** Memotret desa awal, desa pertama, dan kerajaan, lalu memutar penutup prolog sampai selesai: models/alat/desa.sh. Aktif hanya dengan -Dmineadd.autopilot=desa. */
public class VistaTour implements ClientModInitializer {
	/** Bagian yang dijalankan: huruf a = desa awal, d = desa pertama, k = kerajaan, c = cek dunia, p = penutup, q = keluar dari game di tengah penutup. */
	private static final String PARTS = System.getenv().getOrDefault("DESA", "adkcpq");
	private static final int CHUNKS = Integer.parseInt(System.getenv().getOrDefault("JARAK", "8"));
	private final Deque<Runnable> steps = new ArrayDeque<>();
	private int wait = 40, total;
	private static volatile boolean failed;
	private boolean finished, reopened;
	private int frames, frameTicks;
	private double startX;

	@Override
	public void onInitializeClient() {
		if ("desa".equals(System.getProperty("mineadd.autopilot"))) {
			Rig.eyes();
			ClientTickEvents.END_CLIENT_TICK.register(this::tick);
			LevelRenderEvents.END_MAIN.register(c -> frames++);
		}
	}

	private void tick(Minecraft mc) {
		if (++total > 20 * 540) {
			Mineadd.LOG.error("[desa] GAGAL: waktu habis");
			Runtime.getRuntime().halt(1);
		}
		if (wait-- > 0 || mc.gui.overlay() != null) {
			return;
		}
		wait = 0;
		if (mc.level == null) {
			if (mc.gui.screen() instanceof TitleScreen) {
				if (reopened) {
					mc.createWorldOpenFlows().openWorld("desa", () -> check("world terbuka lagi", false));
					wait = 60;
					return;
				}
				mc.options.pauseOnLostFocus = false;
				mc.options.renderDistance().set(CHUNKS);
				mc.createWorldOpenFlows().createFreshLevel("desa", new LevelSettings("desa", GameType.CREATIVE, new LevelSettings.DifficultySettings(Difficulty.NORMAL, false, false), true, WorldDataConfiguration.DEFAULT),
						new WorldOptions(1, false, false), access -> access.lookupOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT).value().createWorldDimensions(), mc.gui.screen());
				wait = 60;
			}
			return;
		}
		if (mc.player == null || mc.gui.screen() instanceof LevelLoadingScreen) {
			return;
		}
		if (steps.isEmpty()) {
			plan(mc);
		}
		steps.poll().run();
	}

	private void plan(Minecraft mc) {
		add(5, () -> server(mc, p -> startX = p.getX()));
		if (PARTS.contains("a")) {
			view(mc, "awal-1-datang", Vista.arrival(), 1.6, 4, true);
			add(20, () -> server(mc, VistaTour::friends));
			settle(mc, "awal-2-kawan");
			view(mc, "awal-3-gapura", new Vista.Spot(Vista.exit().pos().add(-26, 3, 6), -100), 1.6, 4, false);
			view(mc, "awal-4-atas", new Vista.Spot(Vista.arrival().pos().add(-64, 44, 46), -125), 0, 30, false);
			view(mc, "awal-5-jalan", new Vista.Spot(Vista.arrival().pos().add(-26, 2, 2), -95), 0, 0, false);
		}
		if (PARTS.contains("d")) {
			view(mc, "desa-1-atas", spot(-985, 104, 130, -128), 0, 24, false);
			view(mc, "desa-2-jalan", spot(-945, 74, 60, -90), 0, -2, false);
			view(mc, "desa-3-samping", spot(-880, 90, 128, 165), 0, 18, false);
		}
		if (PARTS.contains("k")) {
			view(mc, "raja-1-gerbang", spot(-290, 92, 34, -106), 0, -6, false);
			view(mc, "raja-2-alun", spot(-172, 74, 0, -90), 0, -22, false);
			view(mc, "raja-3-pelabuhan", spot(110, 96, 330, 155), 0, 0, false);
			view(mc, "raja-4-istana", spot(-52, 106, -8, -100), 0, -30, false);
			view(mc, "raja-5-atas", spot(-150, 190, -170, -40), 0, 34, false);
			view(mc, "raja-6-jembatan", spot(-430, 80, 46, -125), 0, 4, false);
		}
		if (PARTS.contains("c")) {
			add(20, () -> server(mc, VistaTour::inspect));
		}
		if (PARTS.contains("p")) {
			add(40, () -> server(mc, p -> {
				Ending.leave(p);
				p.setGameMode(GameType.SURVIVAL);
				p.teleportTo(p.level().getServer().overworld(), startX, -60, 0.5, java.util.Set.of(), 0, 0, true);
			}));
			add(1, () -> server(mc, p -> check("penutup dimulai", Ending.play(p.level().getServer(), List.of(p), () -> {
				finished = true;
				check("sudah pulang saat selesai", p.level().dimension() == Level.OVERWORLD && p.gameMode.getGameModeForPlayer() == GameType.SURVIVAL && Math.abs(p.getX() - startX) < 1);
			}))));
			for (int shot = 0; shot < 26; shot++) {
				int at = shot * 50 + 5;
				steps.add(new Runnable() {
					@Override
					public void run() {
						if (CutsceneCamera.currentTick() < at || CutsceneCamera.isCovered() && at < 1200) {
							if (!finished) {
								steps.addFirst(this);
							}
							return;
						}
						if (at < 1200) {
							shot(mc, "penutup-%04d".formatted(at));
						}
					}
				});
			}
			steps.add(new Runnable() {
				@Override
				public void run() {
					if (!finished) {
						steps.addFirst(this);
					}
				}
			});
			add(90, () -> {});
			add(20, () -> {
				check("layar terbuka lagi", !CutsceneCamera.isActive());
				shot(mc, "selesai");
			});
		}
		if (PARTS.contains("q")) {
			add(40, () -> server(mc, p -> {
				Ending.leave(p);
				p.setGameMode(GameType.SURVIVAL);
				p.teleportTo(p.level().getServer().overworld(), startX, -60, 0.5, java.util.Set.of(), 70, 0, true);
			}));
			add(400, () -> server(mc, p -> Ending.play(p.level().getServer(), List.of(p), () -> {})));
			add(20, () -> {
				check("keluar saat adegan berjalan", Vista.isInside(mc.level));
				reopened = true;
				mc.level.disconnect(Component.empty());
				mc.disconnect(new GenericMessageScreen(Component.empty()), false);
				mc.gui.setScreen(new TitleScreen());
			});
			add(5, () -> server(mc, p -> Mineadd.LOG.info("[desa] masuk lagi di {} {}, arah {}, mode {}, asal x {}", p.level().dimension().identifier(), p.position(), p.getYRot(), p.gameMode.getGameModeForPlayer(), startX)));
			add(40, () -> server(mc, p -> check("masuk lagi: pulang ke tempat semula", p.level().dimension() == Level.OVERWORLD && p.gameMode.getGameModeForPlayer() == GameType.SURVIVAL
					&& Math.abs(p.getX() - startX) < 1 && Math.abs(p.getYRot() - 70) < 1 && !Ending.isPlaying())));
			add(5, () -> check("layar tidak tertinggal hitam", !CutsceneCamera.isActive()));
		}
		add(20, () -> {
			Mineadd.LOG.info("[desa] SELESAI");
			if (failed) {
				Runtime.getRuntime().halt(1);
			}
			mc.stop();
		});
	}

	/** Dunia sungguhan cocok dengan rumus yang dipakai cakrawala dan dengan titik-titik untuk alur prolog. */
	private static void inspect(ServerPlayer player) {
		ServerLevel level = Vista.level(player.level().getServer());
		List<Vista.Spot> spots = new ArrayList<>(Vista.companions());
		spots.add(Vista.arrival());
		spots.add(Vista.exit());
		check("dua belas titik bisa diinjak", spots.stream().allMatch(s -> {
			BlockPos feet = BlockPos.containing(s.pos());
			level.getChunk(feet);
			return level.noCollision(EntityTypes.PLAYER.getDimensions().makeBoundingBox(s.pos())) && level.getBlockState(feet.below()).isFaceSturdy(level, feet.below(), Direction.UP);
		}));
		boolean same = true;
		// Padang, laut, pegunungan, dan halaman istana
		for (int[] at : new int[][] {{-600, 200}, {300, 900}, {-500, -2600}, {-40, 0}}) {
			level.getChunk(at[0] >> 4, at[1] >> 4);
			for (int i = 0; i < 16; i++) {
				BlockPos top = new BlockPos((at[0] & ~15) + i, 0, (at[1] & ~15) + i);
				top = top.atY(Relief.height(top.getX(), top.getZ()));
				BlockState above = level.getBlockState(top.above());
				same &= !level.getBlockState(top).isAir() && (above.isAir() || !above.isSolidRender() || above.is(BlockTags.LOGS) || top.getX() > -60 && top.getX() < 60);
			}
		}
		check("tanah sama dengan cakrawala", same);
	}

	private static void friends(ServerPlayer player) {
		List<EntityType<? extends Mob>> all = List.of(ModEntities.ARIA, ModEntities.GARRAN, ModEntities.KAEL, ModEntities.TOREN, ModEntities.SELIN, ModEntities.MIRA, ModEntities.NESHA, ModEntities.RHODAN, ModEntities.LIO, ModEntities.ELDWYN);
		for (int i = 0; i < 10; i++) {
			Vista.Spot spot = Vista.companions().get(i);
			Mob mob = all.get(i).create(player.level(), net.minecraft.world.entity.EntitySpawnReason.EVENT);
			mob.setNoAi(true);
			mob.snapTo(spot.pos().x, spot.pos().y, spot.pos().z, spot.yaw(), 0);
			mob.setYHeadRot(spot.yaw());
			mob.setYBodyRot(spot.yaw());
			player.level().addFreshEntity(mob);
		}
	}

	private static Vista.Spot spot(double x, double y, double z, float yaw) {
		return new Vista.Spot(new net.minecraft.world.phys.Vec3(x, y, z), yaw);
	}

	private void view(Minecraft mc, String name, Vista.Spot spot, double up, float pitch, boolean ground) {
		add(10, () -> server(mc, p -> {
			p.setGameMode(ground ? GameType.CREATIVE : GameType.SPECTATOR);
			p.teleportTo(Vista.level(p.level().getServer()), spot.pos().x, spot.pos().y + (ground ? 0 : up), spot.pos().z, java.util.Set.of(), spot.yaw(), pitch, true);
		}));
		settle(mc, name);
	}

	/** Tunggu sampai semua sudah tergambar, lalu potret. */
	private void settle(Minecraft mc, String name) {
		int[] calm = {0, 0};
		steps.add(new Runnable() {
			@Override
			public void run() {
				boolean still = Horizon.isBuilt() && mc.gui.screen() == null && mc.levelRenderer.hasRenderedAllSections() && Horizon.drawnChunks >= CHUNKS * CHUNKS / 2;
				calm[0] = still ? calm[0] + 1 : 0;
				if (calm[0] < 120 && ++calm[1] < 900) {
					steps.addFirst(this);
					return;
				}
				Rig.hide(true);
				frames = 0;
				frameTicks = (int) (System.nanoTime() / 1_000_000);
				wait = 10;
			}
		});
		add(3, () -> {
			int ms = (int) (System.nanoTime() / 1_000_000) - frameTicks;
			Mineadd.LOG.info("[desa] {}: {} ms per frame, cakrawala {} segi empat, {} potongan terlihat", name, ms / Math.max(1, frames), Horizon.quads, Horizon.drawn);
			shot(mc, name);
			Rig.hide(false);
		});
	}

	private static void check(String what, boolean good) {
		if (good) {
			Mineadd.LOG.info("[desa] LULUS: {}", what);
		} else {
			Mineadd.LOG.error("[desa] GAGAL: {}", what);
			failed = true;
		}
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
		Screenshot.grab(mc.gameDirectory, name + ".png", mc.gameRenderer.mainRenderTarget(), 1, text -> Mineadd.LOG.info("[desa] {}", name));
	}
}
