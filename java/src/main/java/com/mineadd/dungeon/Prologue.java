package com.mineadd.dungeon;

import com.mineadd.registry.Saves;
import com.mineadd.Balance;
import com.mineadd.Mineadd;
import com.mineadd.magic.Vitals;
import com.mineadd.registry.ModItems;
import com.mineadd.story.Descent;
import com.mineadd.story.Finale;
import com.mineadd.story.Invitation;
import com.mineadd.vista.Ending;
import com.mineadd.vista.Vista;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;

/**
 * Pintu masuk dan keluar dungeon, disimpan bersama world. Dungeon ada di dimensi sendiri,
 * jadi world pemain tidak pernah tertimpa bangunan.
 */
public final class Prologue extends SavedData {
	private static final Saves.Kind<Prologue> SAVE = Saves.kind("prologue", Prologue::new, Prologue::load, run -> run.save(new CompoundTag()));
	public static final ResourceKey<Level> DIMENSION = ResourceKey.create(Registries.DIMENSION, Mineadd.id("dungeon"));
	static final BlockPos ORIGIN = new BlockPos(0, 64, 0);
	private static final int CONFIRM_TICKS = 100;
	private static final int EMPTY_LIMIT = 200;
	/** Menunggu desa terbentuk paling lama selama ini, lalu langsung ke dungeon. */
	private static final int VILLAGE_PATIENCE = 1200;
	private static final int DEPART = 24;
	/** Server yang belum didatangi siapa pun berhenti menyiapkan desa sesudah ini. */
	private static final int PREPARE = 600;
	/** Pembuka world baru: layar hitam berjudul paling singkat selama ini, supaya adegan masuk dunia selesai dan petunjuknya terbaca. */
	private static final int OPENING = 150;

	/** Prolog mulai sendiri di world baru. Dimatikan oleh tur dan tes yang membuat world baru untuk hal lain. */
	public static boolean automatic = true;

	private record Return(ResourceKey<Level> level, Vec3 pos, float yaw) {}

	private final DungeonRun run = new DungeonRun(ORIGIN);
	private final Map<UUID, Return> returns = new HashMap<>();
	private final Map<UUID, Long> exitAsked = new HashMap<>();
	private int emptyTicks;
	private final Descent descent = new Descent();
	/** Tick sejak judul penutup tampil, -1 = belum. */
	private int ending = -1;
	private final Invitation invitation = new Invitation();
	/** Sudah pernah mendengar ajakan di desa, jadi berikutnya langsung ke dungeon. */
	private final Set<UUID> invited = new HashSet<>();
	/** World ini dibuat dengan versi yang prolognya mulai sendiri. World lama selalu false. */
	private boolean fresh;
	/** Di world baru: yang prolognya sudah pernah mulai, jadi tidak diulang. */
	private final Set<UUID> greeted = new HashSet<>();
	/** Menunggu desanya terbentuk di balik layar hitam, dan sudah berapa tick. */
	private final Map<UUID, Integer> waiting = new HashMap<>();
	/** Tick sejak rombongan sampai di gapura, -1 = belum. */
	private int departing = -1;

	public static Prologue get(MinecraftServer server) {
		return SAVE.of(server);
	}

	public DungeonRun run() {
		return run;
	}

	public Descent descent() {
		return descent;
	}

	/** Dipanggil saat server menyala. Waktu nol berarti world-nya baru saja dibuat. */
	void open(MinecraftServer server) {
		if (automatic && server.overworld().getGameTime() == 0) {
			fresh = true;
			setDirty();
		}
	}

	/** Pemain masuk ke world. Yang pertama kali datang ke world baru langsung memulai ceritanya. */
	void join(ServerPlayer player) {
		if (!isOpening(player)) {
			return;
		}
		if (player.gameMode.isSurvival()) {
			start(player);
		} else { // membangun di mode kreatif: jangan diganggu, sekarang maupun nanti
			greeted.add(player.getUUID());
			setDirty();
		}
	}

	/** Baru dicatat sesudah pemain benar-benar sampai, supaya keluar di tengah layar hitam tidak menghilangkan prolognya. */
	private void greet(ServerPlayer player) {
		if (!isOpening(player)) {
			return;
		}
		greeted.add(player.getUUID());
		setDirty();
		if (!player.getInventory().contains(new ItemStack(ModItems.WAND_BEGINNER))) {
			player.getInventory().add(new ItemStack(ModItems.WAND_BEGINNER));
			player.sendSystemMessage(Component.translatable("mineadd.prologue.skip").withStyle(ChatFormatting.GRAY));
		}
	}

	/** Di luar: masuk. Di dalam: keluar, dengan konfirmasi supaya tidak kepencet. */
	public void toggle(ServerPlayer player) {
		if (player.level().dimension() != DIMENSION && !isGuest(player)) {
			start(player);
			return;
		}
		long now = player.level().getServer().getTickCount();
		Long asked = exitAsked.put(player.getUUID(), now);
		if (asked != null && now - asked < CONFIRM_TICKS) {
			exitAsked.remove(player.getUUID());
			leave(player);
		} else {
			player.sendOverlayMessage(Component.translatable("mineadd.exit.confirm").withStyle(ChatFormatting.YELLOW));
		}
	}

	private void start(ServerPlayer player) {
		// Kalau teman sudah di dalam dungeon, langsung menyusul
		ServerLevel dungeon = player.level().getServer().getLevel(DIMENSION);
		if (invited.contains(player.getUUID()) || dungeon == null || Vista.level(player.level().getServer()) == null || !inside(dungeon).isEmpty()) {
			enter(player);
		} else {
			invite(player);
		}
	}

	/** Awal cerita: ke desa dulu. Perpindahannya menunggu sampai desanya terbentuk. */
	public void invite(ServerPlayer player) {
		remember(player);
		waiting.put(player.getUUID(), 0);
		int longest = VILLAGE_PATIENCE + 40;
		ServerPlayNetworking.send(player, isOpening(player) ? Finale.opening(longest) : Finale.black(longest));
	}

	/** Prolog yang mulai sendiri dan belum sampai di desanya. */
	private boolean isOpening(ServerPlayer player) {
		return automatic && fresh && !greeted.contains(player.getUUID());
	}

	/** Di desa sebagai bagian dari cerita, bukan berkunjung lewat perintah. */
	private boolean isGuest(ServerPlayer player) {
		return Vista.isInside(player.level()) && returns.containsKey(player.getUUID()) && !player.isSpectator() && !Ending.isPlaying();
	}

	private void tickVillage(MinecraftServer server) {
		ServerLevel village = Vista.level(server);
		if (village == null) {
			return;
		}
		if (fresh && greeted.isEmpty() && server.getPlayerCount() == 0 && server.getTickCount() < PREPARE) {
			Vista.build(village); // disiapkan selagi pemainnya masih di layar masuk dunia
		}
		waiting.keySet().removeIf(id -> server.getPlayerList().getPlayer(id) == null);
		for (UUID id : List.copyOf(waiting.keySet())) {
			ServerPlayer player = server.getPlayerList().getPlayer(id);
			int waited = waiting.merge(id, 1, Integer::sum);
			Vitals.of(player).protect(20);
			boolean ready = Vista.isReady(village);
			if (ready && isOpening(player) && waited < OPENING) {
				continue;
			}
			if (ready) {
				waiting.remove(id);
				Vista.Spot at = Vista.arrival();
				player.stopRiding();
				player.teleportTo(village, at.pos().x, at.pos().y, at.pos().z, java.util.Set.of(), at.yaw(), 0, true);
				Finale.open(List.of(player));
				greet(player);
				if (invitation.isStaged()) {
					invitation.title(List.of(player));
				}
			} else if (waited > VILLAGE_PATIENCE) {
				waiting.remove(id);
				enter(player);
				Finale.open(List.of(player));
			}
		}
		List<ServerPlayer> guests = village.players().stream().filter(p -> p.isAlive() && isGuest(p)).toList();
		if (guests.isEmpty()) {
			invitation.end();
			departing = -1;
			return;
		}
		if (departing < 0) {
			if (invitation.tick(village, guests)) {
				departing = 0;
				guests.forEach(p -> ServerPlayNetworking.send(p, Finale.close()));
			}
		} else if (++departing > DEPART) {
			departing = -1;
			invitation.end();
			for (ServerPlayer p : guests) {
				invited.add(p.getUUID());
				enter(p);
			}
			Finale.open(guests);
		}
	}

	public void enter(ServerPlayer player) {
		enter(player, true);
	}

	/** @param fromTop false = lewati lantai gua dan langsung ke aula, untuk mencoba bosnya */
	public void enter(ServerPlayer player, boolean fromTop) {
		ServerLevel dungeon = player.level().getServer().getLevel(DIMENSION);
		if (dungeon == null) {
			player.sendSystemMessage(Component.translatable("mineadd.error.no_dimension").withStyle(ChatFormatting.RED));
			return;
		}
		// Kalau teman masih di dalam, ikut bergabung. Kalau kosong, mulai dari awal.
		if (inside(dungeon).isEmpty() || run.phase() == DungeonRun.Phase.IDLE && !descent.isActive()) {
			descent.cancel(dungeon);
			ending = -1;
			if (fromTop) {
				run.beginFromTop(dungeon);
			} else {
				run.begin(dungeon);
			}
		}
		if (!isGuest(player)) { // dari desa: pulangnya tetap ke tempat sebelum desa
			remember(player);
		}
		Vec3 start = descent.isActive() ? descent.checkpoint() : run.playerStart();
		player.stopRiding();
		player.teleportTo(dungeon, start.x, start.y, start.z, java.util.Set.of(), -90, 0, true); // -90 = menghadap +X
		greet(player);
		if (!descent.isActive()) {
			run.welcome(player);
		}
	}

	private void remember(ServerPlayer player) {
		returns.put(player.getUUID(), new Return(player.level().dimension(), player.position(), player.getYRot()));
		setDirty();
	}

	public void leave(ServerPlayer player) {
		Return back = returns.remove(player.getUUID());
		setDirty();
		ServerLevel target = back == null ? null : player.level().getServer().getLevel(back.level);
		if (target != null) {
			player.teleportTo(target, back.pos.x, back.pos.y, back.pos.z, java.util.Set.of(), back.yaw, 0, true);
		} else {
			ServerLevel overworld = player.level().getServer().overworld();
			Vec3 spawn = Vec3.atBottomCenterOf(overworld.getRespawnData().pos());
			player.teleportTo(overworld, spawn.x, spawn.y, spawn.z, java.util.Set.of(), 0, 0, true);
		}
		ServerLevel dungeon = player.level().getServer().getLevel(DIMENSION);
		if (dungeon != null && inside(dungeon).isEmpty()) {
			run.stop(dungeon);
			descent.cancel(dungeon);
		}
	}

	public void tick(MinecraftServer server) {
		tickVillage(server);
		ServerLevel dungeon = server.getLevel(DIMENSION);
		if (dungeon != null && descent.isActive()) {
			tickDescent(dungeon);
			return;
		}
		if (dungeon == null) {
			return;
		}
		if (run.phase() == DungeonRun.Phase.IDLE) {
			// Keluar dari game saat ceritanya berjalan, dan temannya menamatkannya: jangan terkurung di dungeon yang sudah selesai
			inside(dungeon).stream().filter(p -> returns.containsKey(p.getUUID()) && !p.isSpectator()).forEach(this::leave);
			return;
		}
		List<ServerPlayer> players = inside(dungeon);
		if (!players.isEmpty()) {
			emptyTicks = 0;
			if (run.needsDeep()) {
				run.deepReady(descent.prepare(dungeon, Balance.BUILD_MILLIS));
			}
			run.tick(dungeon, players);
			setDirty();
			if (run.trapSprung()) {
				run.stop(dungeon);
				descent.begin(dungeon, players);
			}
		} else if (++emptyTicks > EMPTY_LIMIT) {
			// Semua mati atau keluar: bersihkan, supaya masuk berikutnya mulai dari awal.
			emptyTicks = 0;
			run.stop(dungeon);
			setDirty();
		}
	}

	/** Kalau semua keluar dari game di tengah cerita, ceritanya menunggu dan lanjut dari titik amannya. */
	private void tickDescent(ServerLevel dungeon) {
		List<ServerPlayer> players = inside(dungeon);
		if (players.isEmpty()) {
			return;
		}
		setDirty();
		if (ending >= 0) {
			tickEnding(dungeon, players);
			return;
		}
		descent.tick(dungeon, players);
		if (descent.isOver()) {
			ending = 0;
			Finale.title(players);
		}
	}

	private void tickEnding(ServerLevel dungeon, List<ServerPlayer> players) {
		if (++ending != Finale.TITLE) {
			return;
		}
		players.forEach(p -> ServerPlayNetworking.send(p, Finale.black(400)));
		Finale.scene.play(dungeon.getServer(), players, () -> {
			players.stream().filter(p -> !p.hasDisconnected()).forEach(this::leave);
			Finale.open(players.stream().filter(p -> !p.hasDisconnected()).toList());
			ending = -1;
		});
	}

	/** Pemain tumbang di dungeon ini, di bagian mana pun ceritanya. */
	void fall(ServerPlayer player) {
		if (descent.isActive()) {
			descent.fall(player.level(), player);
		} else {
			run.fall(player.level(), player);
		}
	}

	private static List<ServerPlayer> inside(ServerLevel dungeon) {
		return dungeon.players().stream().filter(Player::isAlive).toList();
	}

	public CompoundTag save(CompoundTag tag) {
		CompoundTag runTag = new CompoundTag();
		run.save(runTag);
		tag.put("run", runTag);
		CompoundTag story = new CompoundTag();
		descent.save(story);
		tag.put("story", story);
		CompoundTag all = new CompoundTag();
		returns.forEach((id, r) -> {
			CompoundTag t = new CompoundTag();
			t.putString("level", r.level.identifier().toString());
			t.putDouble("x", r.pos.x);
			t.putDouble("y", r.pos.y);
			t.putDouble("z", r.pos.z);
			t.putFloat("yaw", r.yaw);
			all.put(id.toString(), t);
		});
		tag.put("returns", all);
		tag.putString("invited", String.join(",", invited.stream().map(UUID::toString).toList()));
		tag.putBoolean("fresh", fresh);
		tag.putString("greeted", String.join(",", greeted.stream().map(UUID::toString).toList()));
		return tag;
	}

	private static Prologue load(CompoundTag tag) {
		Prologue p = new Prologue();
		p.run.load(tag.getCompoundOrEmpty("run"));
		p.descent.load(tag.getCompoundOrEmpty("story"));
		if (!tag.getStringOr("invited", "").isEmpty()) {
			Stream.of(tag.getStringOr("invited", "").split(",")).map(UUID::fromString).forEach(p.invited::add);
		}
		p.fresh = tag.getBooleanOr("fresh", false);
		if (!tag.getStringOr("greeted", "").isEmpty()) {
			Stream.of(tag.getStringOr("greeted", "").split(",")).map(UUID::fromString).forEach(p.greeted::add);
		}
		CompoundTag all = tag.getCompoundOrEmpty("returns");
		for (String id : all.keySet()) {
			CompoundTag t = all.getCompoundOrEmpty(id);
			p.returns.put(UUID.fromString(id), new Return(
					ResourceKey.create(Registries.DIMENSION, Identifier.parse(t.getStringOr("level", ""))),
					new Vec3(t.getDoubleOr("x", 0), t.getDoubleOr("y", 0), t.getDoubleOr("z", 0)), t.getFloatOr("yaw", 0)));
		}
		return p;
	}
}
