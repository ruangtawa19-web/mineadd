package com.mineadd.vista;

import com.mineadd.net.CutscenePayload;
import com.mineadd.net.CutscenePayload.Caption;
import com.mineadd.net.CutscenePayload.Fade;
import com.mineadd.net.CutscenePayload.Shot;
import com.mineadd.net.VistaReadyPayload;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;

/**
 * Penutup prolog: satu gerak kamera tanpa putus dari desa pertama, menyusuri jalan dan sungai, ke kerajaan pertama, lalu naik sampai
 * seluruh dunia terlihat. Pemain ikut dibawa sebagai penonton yang tidak terlihat supaya potongan dunia di sekitar kamera dimuat.
 */
public final class Ending extends SavedData {
	/** Kamera di tick ini ada di pos dan melihat ke look. */
	private record Key(int tick, Vec3 pos, Vec3 look) {}

	private static final List<Key> PATH = List.of(
			key(0, -992, 88, 100, -905, 80, 58),
			key(110, -958, 104, 2, -884, 80, 58),
			key(210, -872, 112, 18, -690, 88, 26),
			key(340, -640, 120, 44, -300, 96, 8),
			key(460, -410, 100, 44, -190, 94, 0),
			key(550, -248, 106, 26, -60, 116, 0),
			key(650, -125, 132, 58, 0, 140, 0),
			key(740, 0, 156, 108, 4, 142, 0),
			key(820, 104, 178, 46, 0, 144, 0),
			key(900, 84, 204, -82, -4, 138, 0),
			key(990, -66, 236, -148, 0, 126, 10),
			key(1130, -330, 288, -10, 180, 134, -40),
			key(1240, -420, 304, 50, 240, 172, -90));
	private static final int LENGTH = 1240, SAMPLE = 4;
	/** Menunggu paling lama selama ini sampai semua pemain selesai memuat, lalu tetap mulai. */
	private static final int PATIENCE = 20 * 30;
	private static final int HOLD_CHUNKS = 9;
	private static final int BLACK = 0x000000;

	/** Tempat dan mode main sebelum dibawa ke dunia ini. */
	private record Return(ResourceKey<Level> level, Vec3 pos, float yaw, float pitch, GameType mode) {}

	private static final class Run {
		final List<UUID> players = new ArrayList<>();
		final Set<UUID> ready = new HashSet<>();
		final Runnable done;
		/** -1 = masih memuat di balik layar hitam. */
		int tick = -1, waited;

		Run(Runnable done) {
			this.done = done;
		}
	}

	private static Run running;

	private final Map<UUID, Return> returns = new HashMap<>();

	private static Key key(int tick, double x, double y, double z, double lx, double ly, double lz) {
		return new Key(tick, new Vec3(x, y, z), new Vec3(lx, ly, lz));
	}

	private static Ending get(MinecraftServer server) {
		return server.overworld().getDataStorage().computeIfAbsent(new Factory<>(Ending::new, Ending::load, null), "mineadd_horizon");
	}

	static void register() {
		ServerTickEvents.END_SERVER_TICK.register(Ending::tick);
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> running = null);
		// Keluar dari game di tengah adegan: saat masuk lagi langsung dikembalikan ke tempat semula
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
			ServerPlayer player = handler.getPlayer();
			if (Vista.isInside(player.level()) && player.isSpectator()) {
				leave(player);
			}
		});
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
			if (running != null) {
				running.players.remove(handler.getPlayer().getUUID());
			}
		});
		ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> running == null || !running.players.contains(entity.getUUID()));
		ServerPlayNetworking.registerGlobalReceiver(VistaReadyPayload.TYPE, (payload, context) -> {
			if (running != null) {
				running.ready.add(context.player().getUUID());
			}
		});
	}

	public static boolean isPlaying() {
		return running != null;
	}

	/**
	 * Putar penutup. Layar pemain hitam selama memuat, dan hitam lagi saat selesai: di saat itu semua sudah kembali ke tempat semula,
	 * lalu done dipanggil. Sesudahnya layar terbuka sendiri dalam satu detik, kecuali done mengirim adegan lain atau memindahkan pemain
	 * dengan layar hitamnya sendiri. Kalau semua pemain keluar di tengah jalan, done tetap dipanggil. false = tidak bisa dimulai.
	 */
	public static boolean play(MinecraftServer server, List<ServerPlayer> players, Runnable done) {
		ServerLevel level = Vista.level(server);
		List<ServerPlayer> present = players.stream().filter(ServerPlayer::isAlive).toList();
		if (level == null || running != null || present.isEmpty()) {
			return false;
		}
		running = new Run(done);
		Key start = PATH.getFirst();
		for (ServerPlayer player : present) {
			// Layar hitam dikirim lebih dulu, supaya perpindahannya tidak terlihat
			send(player, curtain(start, PATIENCE + 200, 0));
			remember(player);
			player.stopRiding();
			player.closeContainer();
			player.setGameMode(GameType.SPECTATOR);
			player.teleportTo(level, start.pos.x, start.pos.y, start.pos.z, java.util.Set.of(), -90, 0, true);
			running.players.add(player.getUUID());
		}
		return true;
	}

	/** Catat tempat pulang, kecuali kalau pemain sudah berada di dunia ini dan sudah punya catatan. */
	static void remember(ServerPlayer player) {
		Ending ending = get(player.level().getServer());
		if (!Vista.isInside(player.level()) || !ending.returns.containsKey(player.getUUID())) {
			ending.returns.put(player.getUUID(), new Return(player.level().dimension(), player.position(), player.getYRot(), player.getXRot(), player.gameMode.getGameModeForPlayer()));
			ending.setDirty();
		}
	}

	/** Kembalikan pemain ke tempat dan mode main semula. */
	static boolean leave(ServerPlayer player) {
		Ending ending = get(player.level().getServer());
		Return back = ending.returns.remove(player.getUUID());
		ending.setDirty();
		ServerLevel level = back == null ? null : player.level().getServer().getLevel(back.level);
		player.resetFallDistance();
		player.setDeltaMovement(Vec3.ZERO);
		if (level != null) {
			player.teleportTo(level, back.pos.x, back.pos.y, back.pos.z, java.util.Set.of(), back.yaw, back.pitch, true);
			player.setGameMode(back.mode);
			return true;
		}
		if (!Vista.isInside(player.level())) {
			return false;
		}
		ServerLevel home = player.level().getServer().overworld();
		Vec3 spawn = Vec3.atBottomCenterOf(home.getSharedSpawnPos());
		player.teleportTo(home, spawn.x, spawn.y, spawn.z, java.util.Set.of(), 0, 0, true);
		player.setGameMode(player.level().getServer().getDefaultGameType());
		return true;
	}

	private static void tick(MinecraftServer server) {
		Run run = running;
		ServerLevel level = run == null ? null : Vista.level(server);
		if (level == null) {
			return;
		}
		List<ServerPlayer> players = run.players.stream().map(server.getPlayerList()::getPlayer).filter(p -> p != null).toList();
		if (players.isEmpty() || run.tick > LENGTH) {
			finish(run, players);
			return;
		}
		if (run.tick < 0) {
			if (run.waited++ % 100 == 0) {
				Vista.along(samples().stream().map(Key::pos).toList(), 70).forEach(p -> Vista.hold(level, p, HOLD_CHUNKS));
			}
			boolean loaded = Vista.isLoaded(level, BlockPos.containing(PATH.getFirst().pos), 6) && run.ready.containsAll(run.players);
			if (loaded || run.waited > PATIENCE) {
				run.tick = 0;
				CutscenePayload flight = flight();
				players.forEach(p -> send(p, flight));
			}
			return;
		}
		if (run.tick % 200 == 0) {
			Vista.along(samples().stream().filter(k -> k.tick >= run.tick).map(Key::pos).toList(), 70).forEach(p -> Vista.hold(level, p, HOLD_CHUNKS));
		}
		if (run.tick % 2 == 0) {
			Key now = at(run.tick);
			for (ServerPlayer player : players) {
				player.connection.teleport(now.pos.x, now.pos.y, now.pos.z, -90, 0);
				level.getChunkSource().move(player);
			}
		}
		run.tick++;
	}

	private static void finish(Run run, List<ServerPlayer> players) {
		running = null;
		for (ServerPlayer player : players) {
			send(player, curtain(null, 30, 20));
			leave(player);
		}
		run.done.run();
	}

	private static void send(ServerPlayer player, CutscenePayload payload) {
		if (ServerPlayNetworking.canSend(player, CutscenePayload.TYPE)) {
			ServerPlayNetworking.send(player, payload);
		}
	}

	/** Layar hitam selama hold tick, lalu terbuka selama out tick. eye = tempat kamera menunggu di baliknya, null = tetap di mata pemain. */
	private static CutscenePayload curtain(Key eye, int hold, int out) {
		return new CutscenePayload(hold + out, Component.empty(), Component.empty(), new Caption(hold + out + 1, true),
				List.of(eye == null ? new Shot(9999, 0, Vec3.ZERO, new Vec3(1, 0, 0)) : new Shot(0, 0, eye.pos, eye.look)), List.of(new Fade(0, BLACK, 0, hold, out)));
	}

	private static CutscenePayload flight() {
		List<Shot> shots = new ArrayList<>();
		for (Key k : samples()) {
			shots.add(new Shot(Math.max(0, k.tick - SAMPLE), k.tick == 0 ? 0 : -SAMPLE, k.pos, k.look));
		}
		return new CutscenePayload(LENGTH, Component.translatable("mineadd.ending.title"), Component.translatable("mineadd.ending.sub"), new Caption(1070, true),
				shots, List.of(new Fade(0, BLACK, 0, 10, 40), new Fade(LENGTH - 50, BLACK, 45, 60, 0)));
	}

	private static List<Key> samples() {
		List<Key> out = new ArrayList<>();
		for (int t = 0; t <= LENGTH; t += SAMPLE) {
			out.add(at(t));
		}
		return out;
	}

	/** Lengkungan mulus yang melewati semua titik di PATH. */
	private static Key at(double tick) {
		int i = 0;
		while (i < PATH.size() - 2 && PATH.get(i + 1).tick <= tick) {
			i++;
		}
		Key a = PATH.get(i), b = PATH.get(i + 1), before = PATH.get(Math.max(0, i - 1)), after = PATH.get(Math.min(PATH.size() - 1, i + 2));
		double span = b.tick - a.tick, t = Math.clamp((tick - a.tick) / span, 0, 1);
		return new Key((int) tick, bend(t, span, a.pos, b.pos, slope(before, a, b, false), slope(a, b, after, false)),
				bend(t, span, a.look, b.look, slope(before, a, b, true), slope(a, b, after, true)));
	}

	/** Kecepatan di titik tengah; nol di awal dan akhir supaya kamera berangkat dan berhenti pelan. */
	private static Vec3 slope(Key from, Key at, Key to, boolean look) {
		if (from == at || at == to) {
			return Vec3.ZERO;
		}
		return (look ? to.look.subtract(from.look) : to.pos.subtract(from.pos)).scale(1.0 / (to.tick - from.tick));
	}

	private static Vec3 bend(double t, double span, Vec3 a, Vec3 b, Vec3 va, Vec3 vb) {
		double t2 = t * t, t3 = t2 * t;
		return a.scale(2 * t3 - 3 * t2 + 1).add(va.scale((t3 - 2 * t2 + t) * span)).add(b.scale(-2 * t3 + 3 * t2)).add(vb.scale((t3 - t2) * span));
	}

	@Override
	public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
		returns.forEach((id, r) -> {
			CompoundTag t = new CompoundTag();
			t.putString("level", r.level.identifier().toString());
			t.putDouble("x", r.pos.x);
			t.putDouble("y", r.pos.y);
			t.putDouble("z", r.pos.z);
			t.putFloat("yaw", r.yaw);
			t.putFloat("pitch", r.pitch);
			t.putInt("mode", r.mode.getId());
			tag.put(id.toString(), t);
		});
		return tag;
	}

	private static Ending load(CompoundTag tag, HolderLookup.Provider registries) {
		Ending ending = new Ending();
		for (String id : tag.keySet()) {
			CompoundTag t = tag.getCompoundOrEmpty(id);
			ending.returns.put(UUID.fromString(id), new Return(ResourceKey.create(Registries.DIMENSION, Identifier.parse(t.getStringOr("level", ""))),
					new Vec3(t.getDoubleOr("x", 0), t.getDoubleOr("y", 0), t.getDoubleOr("z", 0)), t.getFloatOr("yaw", 0), t.getFloatOr("pitch", 0), GameType.byId(t.getIntOr("mode", 0))));
		}
		return ending;
	}
}
