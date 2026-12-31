package com.mineadd.magic;

import com.mineadd.Balance;
import com.mineadd.dungeon.Prologue;
import com.mineadd.hydra.HydraRun;
import com.mineadd.net.MovePayload;
import com.mineadd.registry.ModParticles;
import com.mineadd.registry.ModSounds;
import com.mineadd.showcase.Fx;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Skill yang dipicu tombol. Client hanya meminta; siap atau tidaknya selalu diperiksa di sini. */
public final class Skills {
	private Skills() {}

	/** direction: arah menghindar, mendatar. @return false kalau tidak jadi, tanpa biaya */
	public static boolean use(ServerPlayer player, Skill skill, Vec3 direction) {
		ServerLevel level = player.level();
		boolean wand = Wands.holds(player);
		if (!player.isAlive() || player.isSpectator() || !Vitals.of(player).ready(player, skill)) {
			return false;
		}
		boolean cast = switch (skill) {
			case LANCE -> false; // lewat menahan klik kanan, lihat BeginnerWandItem
			case DODGE -> (wand || inDungeon(level)) && dodge(level, player, direction);
			case PARRY -> Parry.raise(level, player);
			case BLINK -> (wand || inDungeon(level)) && blink(level, player, direction);
		};
		if (cast) {
			MovePayload.send(player, skill, direction);
			if (!skill.evades()) {
				Streak.of(player).link(player, skill.id());
			}
		}
		return cast;
	}

	/** Lompatan rendah ke satu arah. Kebal sebentar di awalnya, jadi serangan bos bisa ditembus kalau waktunya pas. */
	private static boolean dodge(ServerLevel level, ServerPlayer player, Vec3 direction) {
		Vec3 flat = direction.multiply(1, 0, 1);
		if (!Double.isFinite(flat.lengthSqr()) || flat.lengthSqr() < 1e-4) {
			flat = Vec3.directionFromRotation(0, player.getYRot()).scale(-1);
		}
		if (player.isPassenger() || !Vitals.of(player).spend(player, Skill.DODGE)) {
			return false;
		}
		Vitals.of(player).protect(Balance.DODGE_SAFE);
		player.stopUsingItem();
		player.setDeltaMovement(flat.normalize().scale(Balance.DODGE_SPEED).add(0, 0.18, 0));
		player.syncVelocity = true; // supaya kecepatannya sampai ke client
		Fx.burst(level, player.position().add(0, 0.9, 0), ModParticles.ARCANE, 14, 0.3, 0.05);
		Fx.debris(level, player.position(), 5, 0.3);
		Fx.sound(level, player.position(), ModSounds.DODGE, 0.8f, 1);
		return true;
	}

	public static boolean inDungeon(ServerLevel level) {
		return level.dimension() == Prologue.DIMENSION || HydraRun.isInside(level);
	}

	/** Kedip Bintang: pindah sekejap ke arah jalan, atau ke depan kalau diam. Berhenti di depan tembok, naik paling tinggi satu blok tiap langkah. */
	private static boolean blink(ServerLevel level, ServerPlayer player, Vec3 direction) {
		Vec3 flat = direction.multiply(1, 0, 1);
		if (!Double.isFinite(flat.lengthSqr()) || flat.lengthSqr() < 1e-4) {
			flat = Vec3.directionFromRotation(0, player.getYRot());
		}
		Vec3 from = player.position(), to = from, stride = flat.normalize().scale(0.25);
		AABB body = player.getBoundingBox().move(from.scale(-1));
		for (double gone = 0; gone < Balance.BLINK_REACH; gone += 0.25) {
			Vec3 next = to.add(stride);
			if (!level.noCollision(player, body.move(next))) {
				next = next.add(0, 1, 0);
				if (!level.noCollision(player, body.move(next))) {
					break;
				}
			}
			to = next;
		}
		if (player.isPassenger() || to.distanceToSqr(from) < 1) {
			return false;
		}
		if (!Vitals.of(player).spend(player, Skill.BLINK)) {
			return false;
		}
		Vitals.of(player).protect(Balance.DODGE_SAFE);
		player.stopUsingItem();
		player.teleportTo(to.x, to.y, to.z);
		player.resetFallDistance();
		Vec3 waist = new Vec3(0, 0.9, 0);
		Fx.burst(level, from.add(waist), ModParticles.ARCANE, 18, 0.35, 0.05);
		Fx.burst(level, to.add(waist), ModParticles.RUNE, 8, 0.4, 0.1);
		Fx.arc(level, from.add(waist), to.add(waist), Vec3.ZERO);
		Fx.sound(level, to, ModSounds.BLINK, 0.9f, 1);
		return true;
	}
}
