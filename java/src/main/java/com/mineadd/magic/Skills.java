package com.mineadd.magic;

import com.mineadd.Balance;
import com.mineadd.dungeon.Prologue;
import com.mineadd.entity.ArcaneFxEntity;
import com.mineadd.hydra.HydraRun;
import com.mineadd.item.BeginnerWandItem;
import com.mineadd.net.HitPayload;
import com.mineadd.net.MovePayload;
import com.mineadd.registry.ModParticles;
import com.mineadd.registry.ModParticles.Element;
import com.mineadd.registry.ModSounds;
import com.mineadd.showcase.Fx;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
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
			case CHAIN -> wand && chain(level, player);
			case NOVA -> wand && nova(level, player);
			case METEOR, ICE, WARD, MEND, STORM, VOID, GALE, QUAKE, COMET -> wand && Spells.cast(level, player, skill);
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

	/** Rantai Bintang: musuh yang dibidik, lalu melompat ke yang terdekat berturut-turut, makin lemah. */
	private static boolean chain(ServerLevel level, ServerPlayer player) {
		LivingEntity target = BeginnerWandItem.aimed(level, player);
		if (target == null) {
			target = nearest(level, player, player.getEyePosition().add(player.getLookAngle().scale(5)), Balance.CHAIN_JUMP, List.of());
		}
		if (target == null) {
			player.sendOverlayMessage(Component.translatable("mineadd.skill.no_target"));
		}
		if (target == null || !Vitals.of(player).spend(player, Skill.CHAIN)) {
			return false;
		}
		Vec3 from = BeginnerWandItem.tip(player);
		Fx.cast(level, player, from, Element.ARCANE);
		List<LivingEntity> done = new ArrayList<>();
		for (float damage : Balance.CHAIN_DAMAGE) {
			Vec3 to = target.getBoundingBox().getCenter();
			for (int side = -1; side <= 1; side++) {
				Fx.arc(level, from, to, new Vec3(0, 0.35 * side, 0));
			}
			Fx.hit(level, to, Element.ARCANE, 1.3);
			Fx.burst(level, to, ModParticles.RUNE, 6, 0.4, 0.1);
			if (!done.isEmpty()) {
				// Lompatan berikutnya berbunyi menyusul dan makin tinggi; bunyi yang pertama sudah dari Fx.hit
				Vec3 at = to;
				float pitch = 1 + done.size() * 0.12f;
				Later.run(level, done.size() * 2, () -> Fx.sound(level, at, ModSounds.hit(Element.ARCANE), 0.9f, pitch));
			}
			target.damageCooldownTime = 0;
			target.hurtOrSimulate(level.damageSources().indirectMagic(player, player), damage * Wands.power(player, Element.ARCANE, null));
			done.add(target);
			target = nearest(level, player, to, Balance.CHAIN_JUMP, done);
			from = to;
			if (target == null) {
				break;
			}
		}
		HitPayload.send(player, HitPayload.SKILL);
		return true;
	}

	/** Ledakan Bintang: mendorong semua musuh di sekeliling pemain. */
	private static boolean nova(ServerLevel level, ServerPlayer player) {
		if (!Vitals.of(player).spend(player, Skill.NOVA)) {
			return false;
		}
		Vec3 at = player.position();
		ArcaneFxEntity.spawn(level, ArcaneFxEntity.Kind.CIRCLE, at.add(0, 0.07, 0), (float) Balance.NOVA_RADIUS * 0.8f, 16);
		ArcaneFxEntity.sigilHand(level, player, Element.ARCANE, BeginnerWandItem.tip(player), 0.62f, 16, false);
		Fx.shock(level, at, Element.ARCANE, Balance.NOVA_RADIUS);
		for (int i = 0; i < 10; i++) {
			double a = Math.PI * 2 * i / 10;
			Vec3 out = new Vec3(Math.cos(a), 0, Math.sin(a));
			Fx.arc(level, at.add(0, 0.6, 0), at.add(out.scale(Balance.NOVA_RADIUS)).add(0, 0.3, 0), new Vec3(0, 1.3, 0));
		}
		Fx.hit(level, at.add(0, 0.4, 0), Element.ARCANE, 1.2);
		Fx.sound(level, at, ModSounds.blast(Element.ARCANE), 1, 1);
		Fx.boom(level, at, 0.4f);
		for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(Balance.NOVA_RADIUS), BeginnerWandItem::canHurt)) {
			if (e.distanceTo(player) <= Balance.NOVA_RADIUS + e.getBbWidth() / 2) {
				e.damageCooldownTime = 0;
				e.hurtOrSimulate(level.damageSources().indirectMagic(player, player), Balance.NOVA_DAMAGE * Wands.power(player, Element.ARCANE, null));
				Vec3 away = e.position().subtract(at);
				e.knockback(1.5, -away.x, -away.z, e.damageSources().generic(), 0);
			}
		}
		HitPayload.send(player, HitPayload.SKILL);
		return true;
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

	private static boolean inDungeon(ServerLevel level) {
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

	private static LivingEntity nearest(ServerLevel level, ServerPlayer player, Vec3 at, double range, List<LivingEntity> skip) {
		return level.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(range),
						e -> BeginnerWandItem.canHurt(e) && e instanceof Enemy && !skip.contains(e)
								&& e.position().distanceTo(at) <= range + 1 && sees(level, player, at, e)).stream()
				.min(Comparator.comparingDouble(e -> e.distanceToSqr(at))).orElse(null);
	}

	private static boolean sees(ServerLevel level, ServerPlayer player, Vec3 from, LivingEntity to) {
		return level.clip(new ClipContext(from, to.getBoundingBox().getCenter(), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getType() == HitResult.Type.MISS;
	}
}
