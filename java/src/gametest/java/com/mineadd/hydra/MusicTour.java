package com.mineadd.hydra;

import com.mineadd.test.Cases;
import com.mineadd.Mineadd;
import com.mineadd.client.sound.Backsound;
import com.mineadd.client.sound.Backsound.Place;
import com.mineadd.client.ui.ComboScreen;
import com.mineadd.dungeon.CaveMood;
import com.mineadd.dungeon.Prologue;
import com.mineadd.registry.ModEntities;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.StructureTags;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.JukeboxBlockEntity;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.Vec3;

/** Mendatangi semua tempat yang punya musik dan memeriksa lagunya: models/alat/musik.sh. Aktif hanya dengan -Dmineadd.autopilot=musik. */
public class MusicTour implements ClientModInitializer {
	/** Awalan lagu tenang dan nama musik bawaan, yang berselang-seling dengan lagu medieval di alam terbuka. */
	private static final String PLAIN = "alami_|bawaan";
	private static final int LIMIT = 20 * 40;
	private final Deque<Runnable> steps = new ArrayDeque<>();
	private int wait = 40, total;
	private boolean started;

	@Override
	public void onInitializeClient() {
		if ("musik".equals(System.getProperty("mineadd.autopilot"))) {
			ClientTickEvents.END_CLIENT_TICK.register(this::tick);
		}
	}

	private void tick(Minecraft mc) {
		total++;
		if (wait-- > 0 || mc.gui.overlay() != null) {
			return;
		}
		wait = 0;
		if (!started) {
			if (mc.gui.screen() instanceof TitleScreen) {
				started = true;
				plan(mc);
			}
			return;
		}
		if (!steps.isEmpty()) {
			steps.poll().run();
		}
	}

	private void plan(Minecraft mc) {
		mc.options.pauseOnLostFocus = false;
		mc.options.renderDistance().set(6);
		expect(mc, "menu utama", Place.TITLE, "menu", 160);
		steps.add(() -> mc.createWorldOpenFlows().createFreshLevel("musik", new LevelSettings("musik", GameType.CREATIVE, new LevelSettings.DifficultySettings(Difficulty.NORMAL, false, false), true, WorldDataConfiguration.DEFAULT),
				new WorldOptions(7, true, false), access -> access.lookupOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.NORMAL).value().createWorldDimensions(), mc.gui.screen()));
		until(() -> mc.player != null);
		wait(40);
		biome(mc, "plains");
		expect(mc, "siang", Place.DAY, "alam_|" + PLAIN, 100);
		String part = System.getenv("BAGIAN");
		if (!"dungeon".equals(part)) {
			nature(mc);
		}
		if ("alam".equals(part)) {
			finish(mc);
			return;
		}
		if (!"dungeon".equals(part)) {
			overworld(mc);
		}
		server(mc, p -> {
			p.getAbilities().flying = true;
			p.onUpdateAbilities();
			double y = 0;
			while (CaveMood.floorAt(new Vec3(-100, y, 0)) != CaveMood.SAFE && y < 2000) {
				y++;
			}
			p.teleportTo(p.level().getServer().getLevel(Prologue.DIMENSION), -100, y + 20, 0, java.util.Set.of(), 0, 0, true);
		});
		expect(mc, "padang kristal", Place.CALM, "aman", 60);
		for (var stop : new Object[][] {{2, Place.ROOTS, "dalam_1|gua_1"}, {5, Place.CALM, "aman"}, {12, Place.MOSS, "lumut|gua_4"}, {22, Place.TERRA, "tanah|gua_2"}, {32, Place.TIDE, "pasang|gua_3"},
				{42, Place.VENOM, "racun|lumut"}, {52, Place.FROST, "dalam_2|pasang"}, {62, Place.STORM, "badai|dalam_1"}, {72, Place.EMBER, "bara|tanah"}, {82, Place.UMBRA, "gelap|gua_2"}, {92, Place.SCALES, "dalam_3|bara"}, {60, Place.DEEP_BOSS, "bos_2|bos_5"}}) {
			server(mc, p -> HydraRun.get(p.level().getServer()).enter(p, (int) stop[0] - 1));
			if (stop[1] == Place.DEEP_BOSS) {
				wait(60);
				server(mc, p -> {
					BlockPos exit = HydraFloors.world(59, HydraFloors.shape(p.level(), 59).exit);
					p.teleportTo(exit.getX() + 12, exit.getY() + 6, exit.getZ());
				});
			}
			expect(mc, "lantai " + stop[0], (Place) stop[1], (String) stop[2], 60);
		}
		server(mc, p -> HydraRun.get(p.level().getServer()).enter(p, HydraFloors.LAIR));
		wait(60);
		server(mc, p -> p.teleportTo(HydraFloors.centerX(HydraFloors.LAIR) - 62, 78, 0));
		expect(mc, "lantai 100", Place.LAST, "bos_3|bos_6", 160);
		command(mc, "gamerule mineadd:nether_end true");
		server(mc, p -> p.teleportTo(p.level().getServer().getLevel(Level.NETHER), 0, 100, 0, java.util.Set.of(), 0, 0, true));
		expect(mc, "Nether memakai musik bawaan", null, "-", 60);
		server(mc, p -> {
			Cases.time(p.level().getServer().overworld(), 6000);
			p.teleportTo(p.level().getServer().overworld(), 0, 200, 0, java.util.Set.of(), 0, 0, true);
		});
		wait(60);
		biome(mc, "plains");
		expect(mc, "kembali", Place.DAY, "alam_|" + PLAIN, 60);
		steps.add(() -> {
			Backsound.enabled = false;
			mc.gui.setScreen(new ComboScreen());
		});
		expect(mc, "saklar dimatikan", null, "-", 20);
		steps.add(() -> shot(mc, "musik-layar"));
		wait(10);
		finish(mc);
	}

	private void finish(Minecraft mc) {
		steps.add(() -> {
			Mineadd.LOG.info("[musik] SEMUA LANGKAH LULUS");
			mc.stop();
		});
	}

	private void nature(Minecraft mc) {
		for (var stop : new Object[][] {{"desert", Place.DESERT, "gurun|alam_4|"}, {"snowy_plains", Place.SNOW, "salju|alam_3|"}, {"ocean", Place.SEA, "laut|alam_2|"}, {"forest", Place.FOREST, "hutan|alam_1|alam_3|"}}) {
			biome(mc, (String) stop[0]);
			expect(mc, "bioma " + stop[0], (Place) stop[1], stop[2] + PLAIN, 60);
		}
		command(mc, "weather rain");
		expect(mc, "hujan", Place.RAIN, "hujan|hutan|" + PLAIN, 60);
		command(mc, "weather clear");
		// Lagu dihentikan paksa sampai empat kali berganti dan musik bawaan ikut terpilih, sambil memeriksa kedua jenis berselang-seling
		biome(mc, "snowy_plains");
		expect(mc, "salju lagi", Place.SNOW, "salju|alam_3|" + PLAIN, 100);
		String[] last = {""};
		int[] heard = {0};
		until(() -> {
			String name = Backsound.playing();
			if (name.equals("-") || name.equals(last[0])) {
				return false;
			}
			if (!last[0].isEmpty() && Backsound.isPlain(name) == Backsound.isPlain(last[0])) {
				Mineadd.LOG.error("[musik] GAGAL berselang-seling: {} sesudah {}", name, last[0]);
				Runtime.getRuntime().halt(1);
			}
			Mineadd.LOG.info("[musik] berselang-seling: {} (detik {})", name, total / 20);
			last[0] = name;
			if (++heard[0] >= 4 && name.equals("bawaan")) {
				return true;
			}
			mc.getSoundManager().stop();
			return false;
		});
		expect(mc, "musik bawaan", Place.SNOW, "bawaan", 20 * 20);
	}

	private void overworld(Minecraft mc) {
		server(mc, p -> {
			ServerLevel level = p.level();
			level.getGameRules().set(GameRules.SPAWN_MOBS, false, p.level().getServer());
			BlockPos at = level.findNearestMapStructure(StructureTags.VILLAGE, p.blockPosition(), 100, false);
			level.getChunk(at);
			p.teleportTo(at.getX(), level.getHeight(Heightmap.Types.MOTION_BLOCKING, at.getX(), at.getZ()) + 1, at.getZ());
		});
		expect(mc, "desa", Place.VILLAGE, "desa_", 200);
		steps.add(() -> shot(mc, "musik-desa"));
		command(mc, "time set 18000");
		expect(mc, "desa malam", Place.VILLAGE_NIGHT, "desa_3|desa_2", 60);
		server(mc, p -> {
			p.getAbilities().flying = true;
			p.onUpdateAbilities();
			p.teleportTo(p.getX() + 300, 200, p.getZ() + 300);
		});
		expect(mc, "malam", Place.NIGHT, "malam|" + PLAIN, 120);
		server(mc, p -> room(p, 30));
		expect(mc, "gua Overworld", Place.CAVE, "gua_1|gua_3|gua_4", 100);
		server(mc, p -> {
			BlockPos box = p.blockPosition().offset(2, 0, 0);
			p.level().setBlockAndUpdate(box, Blocks.JUKEBOX.defaultBlockState());
			((JukeboxBlockEntity) p.level().getBlockEntity(box)).setTheItem(Items.MUSIC_DISC_CAT.getDefaultInstance());
		});
		expect(mc, "piringan hitam", Place.JUKEBOX, "-", 60);
		server(mc, p -> p.level().destroyBlock(p.blockPosition().offset(2, 0, 0), false));
		expect(mc, "piringan berhenti", Place.CAVE, "gua_1|gua_3|gua_4", 40);
		server(mc, p -> ModEntities.GRAVEWARDEN.spawn(p.level(), p.blockPosition().offset(3, 0, 0), EntitySpawnReason.COMMAND));
		// Lebih lama daripada lagunya untuk membuktikan sambungannya, lalu lebih lama daripada batas mengulang
		expect(mc, "bos", Place.BOSS, "bos_", 20 * 150);
		String[] first = {""};
		steps.add(() -> first[0] = Backsound.playing());
		until(() -> Backsound.playing().startsWith("bos_") && !Backsound.playing().equals(first[0]));
		expect(mc, "bos berganti lagu", Place.BOSS, "bos_", 100);
		server(mc, p -> p.level().getEntities(ModEntities.GRAVEWARDEN, e -> true).forEach(e -> e.discard()));
		expect(mc, "bos hilang", Place.CAVE, "gua_1|gua_3|gua_4", 40);
	}

	private static void room(ServerPlayer p, int y) {
		BlockPos at = new BlockPos(p.getBlockX(), y, p.getBlockZ());
		BlockPos.betweenClosed(at.offset(-7, -1, -7), at.offset(7, 7, 7)).forEach(b -> p.level().setBlockAndUpdate(b, (b.getY() < y ? Blocks.STONE : Blocks.AIR).defaultBlockState()));
		p.teleportTo(at.getX() + 0.5, y, at.getZ() + 0.5);
	}

	/** Tunggu sampai tempat dan lagunya benar, lalu dengarkan selama listen tick. songs: awalan nama, dipisah |. */
	private void expect(Minecraft mc, String what, Place place, String songs, int listen) {
		int[] age = {0};
		steps.add(new Runnable() {
			@Override
			public void run() {
				boolean right = Backsound.place() == place && (place == null || Backsound.playing().equals("-") || place.songs.contains(Backsound.playing())) && java.util.Arrays.stream(songs.split("\\|")).anyMatch(s -> Backsound.playing().startsWith(s));
				if (!right) {
					if (++age[0] > LIMIT) {
						Mineadd.LOG.error("[musik] GAGAL {}: {} memutar {}", what, Backsound.place(), Backsound.playing());
						Runtime.getRuntime().halt(1);
					}
					steps.addFirst(this);
					return;
				}
				Mineadd.LOG.info("[musik] {}: {} memutar {} sesudah {} tick (detik {})", what, place, Backsound.playing(), age[0], total / 20);
				wait = listen;
			}
		});
	}

	private void until(BooleanSupplier done) {
		steps.add(new Runnable() {
			@Override
			public void run() {
				if (!done.getAsBoolean()) {
					steps.addFirst(this);
				}
			}
		});
	}

	private void command(Minecraft mc, String text) {
		server(mc, p -> p.level().getServer().getCommands().performPrefixedCommand(p.createCommandSourceStack().withPermission(net.minecraft.server.permissions.LevelBasedPermissionSet.OWNER), text));
	}

	/** Mengganti bioma di sekitar pemain, jadi tidak perlu mencarinya. */
	private void biome(Minecraft mc, String name) {
		command(mc, "fillbiome ~-16 ~-14 ~-16 ~16 ~14 ~16 minecraft:" + name);
	}

	private void wait(int ticks) {
		steps.add(() -> wait = ticks);
	}

	private void server(Minecraft mc, Consumer<ServerPlayer> action) {
		steps.add(() -> {
			var server = mc.getSingleplayerServer();
			server.execute(() -> action.accept(server.getPlayerList().getPlayer(mc.player.getUUID())));
		});
	}

	private static void shot(Minecraft mc, String name) {
		Screenshot.grab(mc.gameDirectory, name + ".png", mc.gameRenderer.mainRenderTarget(), 1, text -> {});
	}
}
