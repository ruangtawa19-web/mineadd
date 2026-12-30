package com.mineadd.hydra;

import com.mineadd.registry.Near;
import com.mineadd.Balance;
import com.mineadd.registry.ModBlocks;
import com.mineadd.registry.ModParticles;
import com.mineadd.registry.ModParticles.Element;
import com.mineadd.showcase.Fx;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Bahaya khas tiap zona dungeon Hydra. Ada dua macam: serangan bertanda lingkaran di tanah yang bisa dihindari
 * ({@link Strike}), dan suasana yang menghukum cara main tertentu (racun, beku, gelap). Tidak disimpan.
 */
final class HydraHazards {
	private static final int QUIET = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
	private static final int PIT_DEPTH = 3, PIT_OPEN = 100;

	enum Strike {
		/** Sulur menjerat kaki. */
		SNARE(ModParticles.LEAF, Element.SPIRIT, SoundEvents.VINE.breakSound().orElseThrow().value(), 0.4),
		/** Lantai runtuh jadi lubang tiga blok, lalu naik lagi. */
		COLLAPSE(ModParticles.DUST, Element.STONE, SoundEvents.DEEPSLATE.breakSound().orElseThrow().value(), 0),
		/** Air menyembur dan melempar ke atas. */
		GEYSER(ModParticles.FLAKE, Element.FROST, SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 0.6),
		LIGHTNING(ModParticles.SPARK, Element.STORM, SoundEvents.LIGHTNING_BOLT_THUNDER, 1.2),
		/** Lava menyembur dari bawah. */
		ERUPTION(ModParticles.EMBER, Element.FIRE, SoundEvents.FIRECHARGE_USE, 0.8);

		final ParticleOptions sign;
		final Element element;
		final SoundEvent sound;
		/** Bagian dari Balance.HYDRA_STRIKE. */
		final double damage;

		Strike(ParticleOptions sign, Element element, SoundEvent sound, double damage) {
			this.sign = sign;
			this.element = element;
			this.sound = sound;
			this.damage = damage;
		}
	}

	private static final class Warning {
		Strike strike;
		Vec3 at;
		int floor, age;
	}

	private record Pit(Map<BlockPos, BlockState> hole, Vec3 at, long until) {}

	private static final class Exposure {
		int strike = Balance.HYDRA_STRIKE_EVERY, poison, still;
		Vec3 last = Vec3.ZERO;
	}

	private final List<Warning> warnings = new ArrayList<>();
	private final List<Pit> pits = new ArrayList<>();
	private final Map<UUID, Exposure> exposures = new HashMap<>();

	void tick(ServerLevel level) {
		warnings.removeIf(w -> advance(level, w));
		pits.removeIf(p -> level.getGameTime() >= p.until && close(level, p));
	}

	/** Pemain berpindah lantai: mulai dari nol lagi. */
	void reset(ServerPlayer player) {
		exposures.remove(player.getUUID());
	}

	void threaten(ServerLevel level, ServerPlayer player, int floor) {
		if (player.getAbilities().invulnerable || level.getDifficulty() == Difficulty.PEACEFUL) {
			return;
		}
		Exposure e = exposures.computeIfAbsent(player.getUUID(), id -> new Exposure());
		HydraZone zone = HydraFloors.zone(floor);
		if (!zone.strikes.isEmpty() && --e.strike <= 0) {
			e.strike = Balance.HYDRA_STRIKE_EVERY - floor + level.getRandom().nextInt(40);
			if (player.onGround()) {
				warn(player.position(), zone.strikes.get(level.getRandom().nextInt(zone.strikes.size())), floor);
			}
		}
		if (level.getGameTime() % 20 != 0) {
			return;
		}
		switch (zone) {
			case VENOM -> breathe(level, player, e);
			case FROST -> freeze(player, e);
			case UMBRA -> {
				if (level.getGameTime() % 600 < 20) {
					player.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 160, 0, false, false));
					player.sendOverlayMessage(Component.translatable("mineadd.hydra.dark").withStyle(ChatFormatting.DARK_AQUA));
				}
			}
			default -> { }
		}
	}

	/** Kristal penunjuk jalan membersihkan udara di sekitarnya, jadi yang menjauh dari jalan utama keracunan. */
	private static void breathe(ServerLevel level, ServerPlayer player, Exposure e) {
		boolean clean = Near.find(player.blockPosition(), 5, 3, p -> level.getBlockState(p).is(ModBlocks.CRYSTAL_CLUSTER)).isPresent();
		e.poison = clean ? 0 : e.poison + 1;
		if (e.poison == Balance.HYDRA_BREATH - 5) {
			player.sendOverlayMessage(Component.translatable("mineadd.hydra.air").withStyle(ChatFormatting.GREEN));
		}
		if (e.poison >= Balance.HYDRA_BREATH) {
			player.addEffect(new MobEffectInstance(MobEffects.POISON, 60, 0));
		}
	}

	private static void freeze(ServerPlayer player, Exposure e) {
		boolean moved = player.position().distanceToSqr(e.last) > 2.25;
		e.last = player.position();
		e.still = moved ? Math.max(0, e.still - 2) : e.still + 1;
		if (e.still == Balance.HYDRA_STILL) {
			player.sendOverlayMessage(Component.translatable("mineadd.hydra.cold").withStyle(ChatFormatting.AQUA));
		}
		if (e.still >= Balance.HYDRA_STILL && player.canFreeze()) {
			// Di luar salju angka ini turun 40 tiap detik. Selama di atas ambang penuh, permainan sendiri yang melukai
			player.setTicksFrozen(Math.min(player.getTicksRequiredToFreeze() + 60, player.getTicksFrozen() + 100));
		}
	}

	void warn(Vec3 at, Strike strike, int floor) {
		Warning w = new Warning();
		w.strike = strike;
		w.at = at;
		w.floor = floor;
		warnings.add(w);
	}

	/** @return sudah menyambar */
	private boolean advance(ServerLevel level, Warning w) {
		if (w.age++ < Balance.HYDRA_WARNING) {
			if (w.age % 4 == 1) {
				Fx.ring(level, w.at.add(0, 0.15, 0), Balance.HYDRA_STRIKE_RADIUS, 16, w.strike.sign);
				Fx.burst(level, w.at.add(0, 0.2, 0), w.strike.sign, 3, 0.7, 0.02);
			}
			if (w.age % 10 == 1) {
				Fx.sound(level, w.at, SoundEvents.NOTE_BLOCK_BASEDRUM.value(), 0.8f, 0.6f + w.age * 0.02f);
			}
			return false;
		}
		Fx.shock(level, w.at, w.strike.element, Balance.HYDRA_STRIKE_RADIUS);
		Fx.burst(level, w.at.add(0, 1, 0), w.strike.sign, 40, 0.8, 0.25);
		Fx.sound(level, w.at, w.strike.sound, 1.2f, 0.9f);
		if (w.strike == Strike.LIGHTNING) {
			for (int i = 0; i < 40; i++) {
				Fx.burst(level, w.at.add(0, i * 0.5, 0), ModParticles.SPARK, 2, 0.15, 0.02);
			}
			Fx.shake(level, w.at, 24, 0.4f, 8);
		}
		float damage = (float) (Balance.HYDRA_STRIKE * w.strike.damage * (1 + Balance.HYDRA_DAMAGE * HydraFloors.depth(w.floor)));
		for (ServerPlayer p : level.players()) {
			if (p.getAbilities().invulnerable || Math.abs(p.getY() - w.at.y) > 2.5 || Math.hypot(p.getX() - w.at.x, p.getZ() - w.at.z) > Balance.HYDRA_STRIKE_RADIUS) {
				continue;
			}
			if (damage > 0) {
				p.hurtOrSimulate(w.strike == Strike.LIGHTNING ? level.damageSources().lightningBolt() : w.strike == Strike.ERUPTION ? level.damageSources().inFire() : level.damageSources().magic(), damage);
			}
			switch (w.strike) {
				case SNARE -> p.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 50, 5));
				case ERUPTION -> p.igniteForSeconds(4);
				case GEYSER -> {
					p.setDeltaMovement(p.getDeltaMovement().add(0, 1.0, 0));
					p.syncVelocity = true;
				}
				default -> { }
			}
		}
		if (w.strike == Strike.COLLAPSE) {
			collapse(level, w.at);
		}
		return true;
	}

	private void collapse(ServerLevel level, Vec3 at) {
		BlockPos top = BlockPos.containing(at.x, at.y - 0.01, at.z);
		if (pits.stream().anyMatch(p -> p.at.distanceToSqr(at) < 64)) {
			return;
		}
		Map<BlockPos, BlockState> hole = new HashMap<>();
		for (BlockPos p : BlockPos.betweenClosed(top.offset(-2, 1 - PIT_DEPTH, -2), top.offset(2, 0, 2))) {
			for (Direction d : Direction.values()) {
				if (!level.getFluidState(p.relative(d)).isEmpty()) {
					return; // kolam di sebelahnya akan tumpah
				}
			}
			BlockState state = level.getBlockState(p);
			if (!state.isSolidRender() || p.getY() == top.getY() && !level.getBlockState(p.above()).isAir()) {
				continue;
			}
			hole.put(p.immutable(), state);
		}
		// Dasarnya harus padat, supaya tidak ada yang jatuh ke gua lain atau ke luar dunia
		if (hole.keySet().stream().anyMatch(p -> !hole.containsKey(p.below()) && !level.getBlockState(p.below()).isSolidRender())) {
			return;
		}
		hole.keySet().forEach(p -> level.setBlock(p, Blocks.AIR.defaultBlockState(), QUIET));
		Fx.debris(level, at, 40, 1.6);
		pits.add(new Pit(hole, at, level.getGameTime() + PIT_OPEN));
	}

	/** Lantainya naik lagi dan mengangkat siapa pun yang masih di dalam, jadi tidak ada yang terkubur. */
	private static boolean close(ServerLevel level, Pit pit) {
		double top = pit.at.y;
		for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(pit.at.x - 3.5, top - PIT_DEPTH - 0.5, pit.at.z - 3.5, pit.at.x + 3.5, top, pit.at.z + 3.5))) {
			e.teleportTo(e.getX(), top + 0.1, e.getZ());
			e.resetFallDistance();
		}
		pit.hole.forEach((p, state) -> level.setBlock(p, state, QUIET));
		Fx.debris(level, pit.at, 20, 1.6);
		Fx.sound(level, pit.at, SoundEvents.DEEPSLATE.placeSound().orElseThrow().value(), 1.2f, 0.6f);
		return true;
	}

	boolean calm() {
		return warnings.isEmpty() && pits.isEmpty();
	}

	/** Pulihkan semua lubang sekarang juga. */
	void healAll(ServerLevel level) {
		warnings.clear();
		pits.forEach(p -> close(level, p));
		pits.clear();
	}
}
