package com.mineadd.hydra;

import com.mineadd.Balance;
import com.mineadd.showcase.Fx;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Monster dungeon Hydra lahir dari dinding di sekitar pemain. Dindingnya dicari langsung di dunia dengan berjalan dari kaki
 * pemain, jadi selalu tersambung dengannya. Tidak disimpan: lubangnya ditutup sebelum server berhenti.
 */
final class HydraBirths {
	/** Tanpa pemberitahuan ke blok tetangga, supaya kristal dan sulur di dinding tidak rontok. */
	private static final int QUIET = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
	private static final int REACH = 18, NEAREST = 5;

	private static final class Birth {
		int floor, id, age;
		Map<BlockPos, BlockState> hole;
		Vec3 at;
		Direction out;
	}

	private final List<Birth> births = new ArrayList<>();
	private final List<Mob> alive = new ArrayList<>();

	void tick(ServerLevel level) {
		births.removeIf(b -> advance(level, b));
		if (level.getGameTime() % 20 == 0) {
			// Yang tertinggal jauh kembali menjadi batu, supaya jatah monster hidup ada di dekat pemain
			alive.removeIf(m -> {
				if (!m.isRemoved() && level.getNearestPlayer(m, Balance.HYDRA_FORGET) == null) {
					m.discard();
				}
				return m.isRemoved() || !m.isAlive();
			});
		}
	}

	/** Waktunya dinding di sekitar pemain ini retak. */
	void hunt(ServerLevel level, ServerPlayer player, int floor) {
		if (level.getDifficulty() == Difficulty.PEACEFUL || !level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING) || player.isSpectator()) {
			return;
		}
		long near = alive.stream().filter(m -> m.isAlive() && m.distanceToSqr(player) < 48 * 48).count();
		int room = Math.min(Balance.hydraCrowd(floor) - (int) near, Balance.HYDRA_ALIVE - alive.size() - cracking());
		crack(level, player, floor, Math.min(room, Balance.hydraGroup(floor)));
	}

	/** @return yang benar-benar mulai retak */
	int crack(ServerLevel level, ServerPlayer player, int floor, int count) {
		if (HydraFloors.zone(floor).monsters.isEmpty()) {
			return 0;
		}
		int done = 0;
		for (int i = 0; i < 60 && done < count; i++) {
			Birth b = find(level, player.blockPosition(), level.getRandom());
			if (b != null) {
				b.floor = floor;
				b.id = 0x48590000 + level.getRandom().nextInt(0x7FF) * 32;
				births.add(b);
				done++;
			}
		}
		return done;
	}

	int cracking() {
		return (int) births.stream().filter(b -> b.age < Balance.BIRTH_CRACK).count();
	}

	int open() {
		return births.size();
	}

	List<Mob> alive() {
		return alive;
	}

	/** Berjalan lurus dari kaki pemain ke arah acak sampai menabrak dinding tegak. null = tidak ketemu atau tidak cocok. */
	private Birth find(ServerLevel level, BlockPos feet, RandomSource random) {
		double angle = random.nextDouble() * Math.PI * 2, dx = Math.cos(angle), dz = Math.sin(angle);
		BlockPos at = feet;
		for (int far = 1; far <= REACH; far++) {
			BlockPos next = new BlockPos(feet.getX() + (int) Math.round(dx * far), at.getY(), feet.getZ() + (int) Math.round(dz * far));
			BlockPos step = step(level, next);
			if (step != null) {
				at = step;
				continue;
			}
			if (at.distSqr(feet) < NEAREST * NEAREST) {
				return null;
			}
			Direction in = Direction.getNearest(dx, 0, dz);
			return birth(level, at, in);
		}
		return null;
	}

	/** Tempat berpijak di kolom ini, naik satu atau turun sampai tiga blok. null = tertutup, jurang, atau berair. */
	private static BlockPos step(ServerLevel level, BlockPos p) {
		for (int y = 1; y >= -3; y--) {
			BlockPos q = p.above(y);
			if (!level.isLoaded(q) || !level.getFluidState(q).isEmpty()) {
				return null;
			}
			if (passable(level, q) && passable(level, q.above()) && !passable(level, q.below())) {
				return level.getFluidState(q.below()).isEmpty() ? q : null;
			}
		}
		return null;
	}

	private static boolean passable(ServerLevel level, BlockPos p) {
		return level.getBlockState(p).getCollisionShape(level, p).isEmpty();
	}

	private Birth birth(ServerLevel level, BlockPos foot, Direction in) {
		BlockPos base = foot.relative(in);
		Direction side = in.getClockWise();
		Map<BlockPos, BlockState> hole = new LinkedHashMap<>();
		// Dua blok dalamnya, supaya yang lebar seperti laba-laba muat tanpa terjepit
		for (BlockPos q : BlockPos.betweenClosed(base.relative(side, -1), base.relative(side).relative(in).above(2))) {
			BlockPos p = q.immutable();
			BlockState state = level.getBlockState(p);
			if (!level.isLoaded(p) || state.hasBlockEntity()) {
				return null;
			}
			// Lubang di sebelah kolam akan mengalirkan isinya
			for (Direction d : Direction.values()) {
				if (!level.getFluidState(p.relative(d)).isEmpty()) {
					return null;
				}
			}
			if (!state.isAir()) {
				hole.put(p, state);
			}
		}
		Vec3 at = Vec3.atBottomCenterOf(base).relative(in, 0.5);
		// Harus dinding sungguhan, bukan batu runcing yang berdiri sendiri, dan lantainya tidak berlubang
		if (hole.size() < 15 || hole.values().stream().filter(s -> s.isSolidRender()).count() < 14
				|| !level.getBlockState(base.below()).isSolidRender() || !level.getBlockState(base.relative(in).below()).isSolidRender()
				// Lubang yang berdekatan akan saling menambal dan mengubur monsternya
				|| births.stream().anyMatch(b -> b.at.distanceToSqr(at) < 36)) {
			return null;
		}
		Birth b = new Birth();
		b.hole = hole;
		b.at = at;
		b.out = in.getOpposite();
		return b;
	}

	/** @return lubangnya sudah menutup lagi */
	private boolean advance(ServerLevel level, Birth b) {
		int age = b.age++;
		if (age < Balance.BIRTH_CRACK) {
			if (age % 3 == 0) {
				progress(level, b, age * 10 / Balance.BIRTH_CRACK);
			}
			if (age % 8 == 0) {
				Fx.debris(level, b.at.add(b.out.getStepX(), 0.8, b.out.getStepZ()), 6, 0.4);
				Fx.sound(level, b.at, SoundEvents.DEEPSLATE.breakSound().orElseThrow().value(), 1.2f, 0.5f + age * 0.01f);
			}
			return false;
		}
		if (age == Balance.BIRTH_CRACK) {
			burst(level, b);
			return false;
		}
		if (age < Balance.BIRTH_CRACK + Balance.BIRTH_HEAL) {
			return false;
		}
		if (!level.getEntitiesOfClass(LivingEntity.class, AABB.ofSize(b.at.add(0, 1.5, 0), 3, 3, 3)).isEmpty()) {
			b.age = Balance.BIRTH_CRACK + Balance.BIRTH_HEAL - 20; // jangan mengubur siapa pun, coba lagi sebentar lagi
			return false;
		}
		heal(level, b);
		Fx.sound(level, b.at, SoundEvents.DEEPSLATE.placeSound().orElseThrow().value(), 1, 0.6f);
		return true;
	}

	private static void progress(ServerLevel level, Birth b, int stage) {
		int i = 0;
		for (BlockPos p : b.hole.keySet()) {
			level.destroyBlockProgress(b.id + i++, p, stage);
		}
	}

	private void burst(ServerLevel level, Birth b) {
		progress(level, b, -1);
		b.hole.keySet().forEach(p -> level.setBlock(p, Blocks.AIR.defaultBlockState(), QUIET));
		Fx.debris(level, b.at.add(b.out.getStepX() * 0.8, 0.8, b.out.getStepZ() * 0.8), 28, 0.5);
		Fx.sound(level, b.at, SoundEvents.DEEPSLATE.breakSound().orElseThrow().value(), 2, 0.5f);
		List<EntityType<? extends Mob>> types = HydraFloors.zone(b.floor).monsters;
		Mob mob = types.get(level.getRandom().nextInt(types.size())).create(level, net.minecraft.world.entity.EntitySpawnReason.EVENT);
		if (mob == null) {
			return;
		}
		mob.snapTo(b.at.x, b.at.y, b.at.z, b.out.toYRot(), 0);
		mob.finalizeSpawn(level, level.getCurrentDifficultyAt(mob.blockPosition()), EntitySpawnReason.EVENT, null);
		strengthen(mob, b.floor);
		mob.setDeltaMovement(b.out.getStepX() * 0.45, 0.2, b.out.getStepZ() * 0.45);
		mob.setTarget(level.getNearestPlayer(b.at.x, b.at.y, b.at.z, 40, true));
		level.addFreshEntity(mob);
		alive.add(mob);
	}

	/** Makin dalam makin tebal, makin sakit, dan makin cepat. */
	static void strengthen(Mob mob, int floor) {
		scale(mob, Attributes.MAX_HEALTH, 1 + Balance.HYDRA_HEALTH * HydraFloors.depth(floor));
		scale(mob, Attributes.ATTACK_DAMAGE, 1 + Balance.HYDRA_DAMAGE * HydraFloors.depth(floor));
		scale(mob, Attributes.MOVEMENT_SPEED, 1 + Balance.HYDRA_SPEED * HydraFloors.depth(floor));
		mob.setHealth(mob.getMaxHealth());
	}

	private static void scale(Mob mob, Holder<Attribute> attribute, double by) {
		AttributeInstance value = mob.getAttribute(attribute);
		if (value != null) {
			value.setBaseValue(value.getBaseValue() * by);
		}
	}

	private static void heal(ServerLevel level, Birth b) {
		progress(level, b, -1);
		b.hole.forEach((p, state) -> level.setBlock(p, state, QUIET));
	}

	/** Tutup semua lubang sekarang juga. */
	void healAll(ServerLevel level) {
		births.forEach(b -> {
			if (b.age > Balance.BIRTH_CRACK) {
				heal(level, b);
			}
		});
		births.clear();
	}
}
