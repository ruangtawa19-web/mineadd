package com.mineadd.showcase;

import com.mineadd.entity.boss.Hydra;
import com.mineadd.net.CutscenePayload;
import com.mineadd.net.CutscenePayload.Fade;
import com.mineadd.net.CutscenePayload.Shot;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

/**
 * Kamera kemunculan Hydra: lantai kosong yang bergetar, kepala yang menembus satu per satu, badannya, lalu raungan tujuh kepala.
 * Gerakan dan efeknya sendiri ada di Hydra.emerge, jadi kemunculannya tetap utuh kalau adegan ini tidak bisa diputar.
 */
public final class HydraArrival {
	private static final double RANGE = 130;

	private HydraArrival() {}

	/** front = arah hadap Hydra. */
	public static boolean start(ServerLevel level, Hydra hydra, Vec3 at, Vec3 front, Component subtitle) {
		Vec3 side = new Vec3(-front.z, 0, front.x);
		int length = Hydra.ARRIVAL, risen = Hydra.RISEN, roars = Hydra.ROARS;
		List<Shot> shots = List.of(
				// Lantai yang bergetar, lalu kepala pertama
				new Shot(4, 0, point(at, front, side, 62, 20, 3), at.add(0, 5, 0)),
				new Shot(5, 26, point(at, front, side, 56, 14, 3), at.add(0, 5, 0)),
				new Shot(31, 22, point(at, front, side, 62, -14, 6), at.add(0, 8, 0)),
				// Raja, dari bawah
				new Shot(57, 0, point(at, front, side, 62, 12, 3), at.add(0, 10, 0)),
				new Shot(58, 28, point(at, front, side, 68, 8, 3), at.add(0, 18, 0)),
				// Badannya terangkat, dari samping
				new Shot(87, 0, point(at, front, side, 44, -52, 8), at.add(0, 14, 0)),
				new Shot(88, 36, point(at, front, side, 58, -44, 6), at.add(0, 30, 0)),
				// Tujuh kepala meraung ke arah kamera
				new Shot(risen + 13, 0, point(at, front, side, 82, 26, 4), at.add(0, 33, 0)),
				new Shot(roars, 34, point(at, front, side, 72, 20, 5), at.add(0, 38, 0)));
		CutscenePayload camera = new CutscenePayload(length, hydra.getDisplayName(), subtitle, new CutscenePayload.Caption(roars + 2, true), shots,
				List.of(new Fade(0, 0x000000, 3, 3, 14), new Fade(roars, 0xDC5AFF, 1, 1, 8), new Fade(length - 7, 0x000000, 5, 2, 6)));
		return Showcase.start(level, at, RANGE, new Showcase.Script(camera, List.of()), null, null);
	}

	private static Vec3 point(Vec3 at, Vec3 front, Vec3 side, double ahead, double aside, double up) {
		return at.add(front.scale(ahead)).add(side.scale(aside)).add(0, up, 0);
	}
}
