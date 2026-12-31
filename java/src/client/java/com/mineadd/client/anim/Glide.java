package com.mineadd.client.anim;

import com.mineadd.magic.fuse.CastBook;
import java.util.List;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;

/** Badan pemain ini mengikuti jalur skill dari server, satu titik tiap tick. Digerakkan di client sendiri, jadi mulus dan tidak ditarik balik. */
public final class Glide {
	/** Selisih tempat berdiri di awal dihilangkan pelan-pelan selama ini. */
	private static final int BLEND = 4;
	/** Dipindahkan sesuatu yang lain sejauh ini: jalurnya ditinggalkan. */
	private static final double ASTRAY = 8;

	private static List<Vec3> path = List.of();
	private static int next;
	private static Vec3 off = Vec3.ZERO;

	private Glide() {}

	public static void register() {
		ClientPlayNetworking.registerGlobalReceiver(CastBook.Glide.TYPE, (payload, context) -> {
			path = payload.path();
			next = 0;
			off = path.isEmpty() ? Vec3.ZERO : context.player().position().subtract(path.getFirst());
		});
		ClientTickEvents.END_CLIENT_TICK.register(mc -> tick(mc.player)); // sesudah tick pemain, supaya gambarnya bergerak halus dari titik sebelumnya
	}

	public static void clear() {
		path = List.of();
	}

	private static void tick(LocalPlayer player) {
		if (next >= path.size()) {
			return;
		}
		if (player == null || !player.isAlive() || player.isPassenger() || player.position().distanceTo(path.get(next)) > ASTRAY) {
			clear();
			return;
		}
		Vec3 at = path.get(next), to = at.add(off.scale(Math.max(0, 1 - (next + 1) / (double) BLEND)));
		player.setPos(player.level().noCollision(player, player.getBoundingBox().move(to.subtract(player.position())).deflate(1e-3)) ? to : at);
		next++;
		// Di ujungnya masih membawa sedikit laju terakhirnya
		player.setDeltaMovement(next < path.size() || next < 2 ? Vec3.ZERO : at.subtract(path.get(next - 2)).scale(0.25));
		player.resetFallDistance();
	}
}
