package com.mineadd.story;

import com.mineadd.net.CutscenePayload;
import com.mineadd.net.CutscenePayload.Fade;
import com.mineadd.net.CutscenePayload.Shot;
import com.mineadd.vista.Ending;
import java.util.List;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/** Sesudah layar hitam: judul penutup, lalu pemandangan desa dan kerajaan. */
public final class Finale {
	/** Adegan penutup. done dipanggil saat layar sudah hitam lagi. */
	public interface Scene {
		void play(MinecraftServer server, List<ServerPlayer> players, Runnable done);
	}

	public static Scene scene = (server, players, done) -> {
		if (!Ending.play(server, players, done)) {
			done.run();
		}
	};

	private static final Vec3 NOWHERE = Vec3.ZERO;
	public static final int TITLE = 110;

	private Finale() {}

	/** Layar hitam seketika selama ini, pemain terkunci. */
	public static CutscenePayload black(int ticks) {
		return card(ticks, Component.empty(), Component.empty(), 9999, 0);
	}

	/** Layar hitam pembuka world baru: judul dan cara melewatinya. */
	public static CutscenePayload opening(int ticks) {
		return card(ticks, Component.translatable("mineadd.title.opening"), Component.translatable("mineadd.title.opening.sub"), 35, 0);
	}

	/** Hitam dengan judul di tengah. out = lama gambarnya kembali di ujung. */
	private static CutscenePayload card(int ticks, Component title, Component subtitle, int at, int out) {
		return new CutscenePayload(ticks, title, subtitle, new CutscenePayload.Caption(at, true), List.of(new Shot(9999, 0, NOWHERE, NOWHERE.add(1, 0, 0))),
				List.of(new Fade(0, 0x000000, 0, ticks - out, out)));
	}

	/** Putih yang menelan layar sebelum pindah tempat; adegan berikutnya menggantikannya selagi masih putih. */
	public static CutscenePayload flash() {
		return new CutscenePayload(120, Component.empty(), Component.empty(), new CutscenePayload.Caption(9999, true), List.of(new Shot(9999, 0, NOWHERE, NOWHERE.add(1, 0, 0))),
				List.of(new Fade(0, 0xFFFFFF, 10, 110, 0)));
	}

	/** Perlahan menjadi hitam dan tetap hitam sampai adegan berikutnya menggantikannya. */
	public static CutscenePayload close() {
		return new CutscenePayload(120, Component.empty(), Component.empty(), new CutscenePayload.Caption(9999, true), List.of(new Shot(9999, 0, NOWHERE, NOWHERE.add(1, 0, 0))),
				List.of(new Fade(0, 0x000000, 16, 104, 0)));
	}

	/** Judul penutup di atas hitam, selama TITLE tick. */
	public static void title(List<ServerPlayer> players) {
		CutscenePayload card = card(TITLE + 60, Component.translatable("mineadd.title.end"), Component.translatable("mineadd.title.end.sub"), 10, 0);
		players.forEach(p -> ServerPlayNetworking.send(p, card));
	}

	/** Gambarnya kembali pelan-pelan dari hitam. */
	public static void open(List<ServerPlayer> players) {
		CutscenePayload card = card(50, Component.empty(), Component.empty(), 9999, 30);
		players.forEach(p -> ServerPlayNetworking.send(p, card));
	}
}
