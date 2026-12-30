package com.mineadd.hydra;

import com.mineadd.Balance;
import com.mineadd.combat.Might;
import com.mineadd.entity.boss.Hydra;
import com.mineadd.net.BannerPayload;
import com.mineadd.registry.ModMonsters;
import com.mineadd.showcase.HydraArrival;
import java.util.List;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/** Hydra di mangkuk tengah lantai seratus: bangkit saat ada yang turun ke sarangnya, tidur lagi kalau ditinggalkan. */
final class HydraLair {
	/** Sedekat ini ke pusat ia bangkit; sejauh ini orang masih dihitung ikut bertarung. */
	private static final double WAKE = 85, REACH = HydraCavern.RIDGE + 25;

	private final Runnable changed;
	private Hydra boss;
	private int lonely;
	/** Tick dunia saat ia boleh bangkit lagi. */
	long returns;

	HydraLair(Runnable changed) {
		this.changed = changed;
	}

	void tick(ServerLevel level) {
		List<ServerPlayer> near = level.players().stream().filter(p -> !p.isSpectator() && p.isAlive() && far(p) < REACH).toList();
		if (boss == null) {
			if (level.getGameTime() >= returns && near.stream().anyMatch(p -> far(p) < WAKE)) {
				wake(level, near);
			}
			return;
		}
		if (boss.isDeadOrDying()) {
			if (returns < level.getGameTime()) {
				returns = level.getGameTime() + Balance.HYDRA_BOSS_RETURN;
				changed.run();
			}
			if (boss.isRemoved()) {
				boss = null;
				// Baru diumumkan sesudah ia benar-benar diam
				banner(near, Component.translatable("mineadd.hydra.slain"), Component.translatable("mineadd.hydra.slain.sub"));
			}
			return;
		}
		lonely = near.isEmpty() ? lonely + 1 : 0;
		if (lonely > Balance.HYDRA_BOSS_SLEEP) {
			boss.discard();
		}
		if (boss.isRemoved()) {
			boss = null;
		}
	}

	private void wake(ServerLevel level, List<ServerPlayer> players) {
		Hydra hydra = ModMonsters.HYDRA.create(level, net.minecraft.world.entity.EntitySpawnReason.EVENT);
		if (hydra == null) {
			return;
		}
		Vec3 at = nest(level);
		ServerPlayer first = players.stream().min((a, b) -> Double.compare(far(a), far(b))).orElseThrow();
		Vec3 to = first.position().subtract(at);
		hydra.snapTo(at.x, at.y, at.z, (float) Math.toDegrees(Math.atan2(-to.x, to.z)), 0);
		hydra.setYBodyRot(hydra.getYRot());
		hydra.setYHeadRot(hydra.getYRot());
		hydra.settle(Might.toughness(players));
		hydra.setTarget(first);
		level.addFreshEntity(hydra);
		hydra.awaken(at, HydraCavern.NEST, 1);
		boss = hydra;
		lonely = 0;
		Component subtitle = Component.translatable("mineadd.hydra.awake");
		if (!HydraArrival.start(level, hydra, at, to.multiply(1, 0, 1).normalize(), subtitle)) {
			banner(players, hydra.getDisplayName(), subtitle);
		}
	}

	/** Lantai di pusat sarang, dalam koordinat dunia. */
	static Vec3 nest(ServerLevel level) {
		return Vec3.atBottomCenterOf(HydraFloors.world(HydraFloors.LAIR, new BlockPos(0, ground(HydraFloors.shape(level, HydraFloors.LAIR)), 0)));
	}

	/** Tinggi rata-rata lantai mangkuknya: Hydra terlalu besar untuk mengikuti tiap gundukan. */
	static int ground(HydraShape shape) {
		int sum = 0, count = 0;
		for (int x = -60; x <= 60; x += 6) {
			for (int z = -60; z <= 60; z += 6) {
				sum += shape.area(x, z, x, z).column(x, z).floor;
				count++;
			}
		}
		return Math.round((float) sum / count);
	}

	private static double far(ServerPlayer p) {
		return HydraFloors.floorAt(p.getBlockX()) == HydraFloors.LAIR ? Math.hypot(p.getX() - HydraFloors.centerX(HydraFloors.LAIR), p.getZ()) : 9999;
	}

	private static void banner(List<ServerPlayer> players, Component title, Component subtitle) {
		players.forEach(p -> ServerPlayNetworking.send(p, new BannerPayload(title, subtitle, HydraFloors.zone(HydraFloors.LAIR).color)));
	}

	boolean isFighting(ServerPlayer player) {
		return boss != null && far(player) < REACH;
	}

	Hydra boss() {
		return boss;
	}

	/** Bibir mangkuk di jalan masuknya: yang tumbang mulai lagi dari sini. */
	static BlockPos mouth(HydraShape shape) {
		BlockPos p = shape.route().stream().filter(b -> Math.hypot(b.getX(), b.getZ()) > HydraCavern.NEST + 12).reduce((a, b) -> b).orElseThrow();
		return HydraGenerator.stand(shape, p.getX(), p.getZ());
	}
}
