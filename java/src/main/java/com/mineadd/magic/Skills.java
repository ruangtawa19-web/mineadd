package com.mineadd.magic;

import com.mineadd.Balance;
import com.mineadd.dungeon.Prologue;
import com.mineadd.entity.ArcaneFxEntity;
import com.mineadd.item.BeginnerWandItem;
import com.mineadd.net.HitPayload;
import com.mineadd.registry.ModItems;
import com.mineadd.registry.ModParticles;
import com.mineadd.registry.ModParticles.Element;
import com.mineadd.showcase.Fx;
import com.mineadd.showcase.Showcase;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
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
		ServerLevel level = player.serverLevel();
		boolean wand = player.isHolding(ModItems.WAND_BEGINNER);
		if (!player.isAlive() || player.isSpectator() || Showcase.isRunning(level) || !Vitals.of(player).ready(player, skill)) {
			return false;
		}
		return switch (skill) {
			case LANCE -> false; // lewat menahan klik kanan, lihat BeginnerWandItem
			case CHAIN -> wand && chain(level, player);
			case NOVA -> wand && nova(level, player);
			case DODGE -> (wand || level.dimension() == Prologue.DIMENSION) && dodge(level, player, direction);
		};
	}

	/** Rantai Bintang: musuh yang dibidik, lalu melompat ke yang terdekat berturut-turut, makin lemah. */
	private static boolean chain(ServerLevel level, ServerPlayer player) {
		LivingEntity target = BeginnerWandItem.aimed(level, player);
		if (target == null) {
			target = nearest(level, player, player.getEyePosition().add(player.getLookAngle().scale(5)), Balance.CHAIN_JUMP, List.of());
		}
		if (target == null) {
			player.displayClientMessage(Component.translatable("mineadd.skill.no_target"), true);
		}
		if (target == null || !Vitals.of(player).spend(player, Skill.CHAIN)) {
			return false;
		}
		Vec3 from = BeginnerWandItem.tip(player);
		List<LivingEntity> done = new ArrayList<>();
		for (float damage : Balance.CHAIN_DAMAGE) {
			Vec3 to = target.getBoundingBox().getCenter();
			for (int side = -1; side <= 1; side++) {
				Fx.arc(level, from, to, new Vec3(0, 0.35 * side, 0));
			}
			Fx.hit(level, to, Element.ARCANE, 1.3);
			Fx.burst(level, to, ModParticles.RUNE, 6, 0.4, 0.1);
			Fx.sound(level, to, SoundEvents.AMETHYST_BLOCK_CHIME, 1.6f, 1 + done.size() * 0.2f);
			target.invulnerableTime = 0;
			target.hurt(level.damageSources().indirectMagic(player, player), damage);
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
		Fx.shock(level, at, Element.ARCANE, Balance.NOVA_RADIUS);
		for (int i = 0; i < 10; i++) {
			double a = Math.PI * 2 * i / 10;
			Vec3 out = new Vec3(Math.cos(a), 0, Math.sin(a));
			Fx.arc(level, at.add(0, 0.6, 0), at.add(out.scale(Balance.NOVA_RADIUS)).add(0, 0.3, 0), new Vec3(0, 1.3, 0));
		}
		Fx.sound(level, at, SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, 1.2f, 0.8f);
		Fx.sound(level, at, SoundEvents.AMETHYST_CLUSTER_BREAK, 1.6f, 0.7f);
		for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(Balance.NOVA_RADIUS), BeginnerWandItem::canHurt)) {
			if (e.distanceTo(player) <= Balance.NOVA_RADIUS + e.getBbWidth() / 2) {
				e.invulnerableTime = 0;
				e.hurt(level.damageSources().indirectMagic(player, player), Balance.NOVA_DAMAGE);
				Vec3 away = e.position().subtract(at);
				e.knockback(1.5, -away.x, -away.z);
			}
		}
		Fx.shake(level, at, 10, 0.3f, 8);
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
		player.hurtMarked = true; // supaya kecepatannya sampai ke client
		Fx.burst(level, player.position().add(0, 0.9, 0), ModParticles.ARCANE, 14, 0.3, 0.05);
		Fx.debris(level, player.position(), 5, 0.3);
		Fx.sound(level, player.position(), SoundEvents.PLAYER_ATTACK_SWEEP, 0.8f, 1.7f);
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
