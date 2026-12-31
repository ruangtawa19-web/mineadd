package com.mineadd.magic;

import com.mineadd.Balance;
import com.mineadd.net.StreakPayload;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/**
 * Kombo satu pemain, dihitung di server. Dua hal: langkah di rantai pukulan senjata (bercabang di langkah 3 dan 6, lihat {@link Finisher}),
 * dan jumlah kena berturut-turut yang menambah damage. Skill dan racikan menyambung keduanya, tidak memutusnya.
 */
public final class Streak {
	/** Panjang satu putaran rantai; sesudahnya mulai lagi dari 1 tanpa memutus hitungan kena. */
	public static final int LENGTH = 6;
	/** Kena beruntun dari satu serangan area dihitung sekali. */
	private static final int GAP = 4;
	private static final Map<ServerPlayer, Streak> ALL = new WeakHashMap<>();

	private int step, hits;
	/** Jam dunia: sampai kapan pukulan berikutnya masih menyambung, mulai kapan ia boleh keluar, dan kena terakhir. */
	private long until = Long.MIN_VALUE / 2, next = Long.MIN_VALUE / 2, hitAt = Long.MIN_VALUE / 2;
	/** Jenis skill yang sudah disambung di kombo ini. */
	private final Set<String> links = new HashSet<>();
	private String last = "";
	private Vec3 before, moving = Vec3.ZERO;
	private StreakPayload sent = StreakPayload.NONE;

	private Streak() {}

	public static Streak of(ServerPlayer player) {
		return ALL.computeIfAbsent(player, p -> new Streak());
	}

	/** Dipanggil saat server berhenti: jam dunia berikutnya mulai dari angka lain. */
	public static void clearAll() {
		ALL.clear();
	}

	public static void tickAll(MinecraftServer server) {
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			of(player).tick(player);
		}
	}

	private void tick(ServerPlayer player) {
		// Dihaluskan, karena posisi dari client tidak selalu tiba tepat satu kali tiap tick
		moving = before == null ? Vec3.ZERO : moving.add(player.position().subtract(before)).scale(0.5);
		before = player.position();
		long now = now(player);
		if (hits > 0 && now - hitAt > Balance.STREAK_WINDOW) {
			hits = 0;
			links.clear();
		}
		if (step > 0 && now > until) {
			step = 0;
		}
		StreakPayload state = new StreakPayload(step, hits, Math.round((bonus() - 1) * 100), links.size());
		if (!state.equals(sent) && ServerPlayNetworking.canSend(player, StreakPayload.TYPE)) {
			ServerPlayNetworking.send(player, state);
			sent = state;
		}
	}

	private static long now(ServerPlayer player) {
		return player.level().getGameTime();
	}

	/** Id jurus yang terakhir keluar, kosong kalau belum ada. */
	public String last() {
		return last;
	}

	/** Pukulan berikutnya di rantai. wait = lama gerakannya; sesudah itu masih ada COMBO_WINDOW untuk menyambung. @return langkah ke berapa, 1 sampai {@link #LENGTH} */
	public int advance(ServerPlayer player, int wait) {
		long now = now(player);
		step = now <= until && step < LENGTH ? step + 1 : 1;
		next = now + wait;
		until = next + Balance.COMBO_WINDOW;
		return step;
	}

	/** Gerakan pukulan sebelumnya sudah cukup jauh. */
	public boolean canStep(ServerPlayer player) {
		return next <= now(player);
	}

	public void hold(ServerPlayer player, int ticks) {
		next = now(player) + ticks;
	}

	/** Skill, sihir, atau racikan keluar. Rantainya ditahan sampai gerakannya selesai; jenis yang belum dipakai di kombo ini menambah hitungan. */
	public void link(ServerPlayer player, String kind) {
		last = kind;
		long now = now(player);
		if (step > 0) {
			until = Math.max(until, now + Balance.LINK_HOLD);
		}
		if (hits > 0) {
			hitAt = now;
			if (links.add(kind)) {
				hits += Balance.LINK_HITS;
			}
		}
	}

	/** Serangan pemain ini mengenai musuh. */
	public void landed(ServerPlayer player) {
		long now = now(player);
		if (now - hitAt >= GAP || hits == 0) {
			hits++;
			hitAt = now;
		}
	}

	/** Pemain terluka, atau jurusnya tidak mengenai siapa pun: hitungannya mulai lagi dari nol. */
	public void lose() {
		hits = 0;
		links.clear();
	}

	/** Pengali damage dari kombo yang sedang berjalan. */
	public float bonus() {
		return 1 + Math.min(Balance.STREAK_MAX, hits * Balance.STREAK_STEP);
	}

	public int hits() {
		return hits;
	}

	/** Arah jalan pemain di dunia, halus selama beberapa tick. */
	Vec3 moving() {
		return moving;
	}
}
