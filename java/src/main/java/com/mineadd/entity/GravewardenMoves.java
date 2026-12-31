package com.mineadd.entity;

import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import com.mineadd.Balance;
import com.mineadd.entity.ArcaneFxEntity.Kind;
import com.mineadd.registry.ModBlocks;
import com.mineadd.registry.ModParticles;
import com.mineadd.registry.ModParticles.Element;
import com.mineadd.registry.ModSounds;
import com.mineadd.showcase.Fx;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Delapan jurus Gravewarden yang memakai gerakan sendiri. Setiap jurus: sasarannya dikunci, tandanya muncul di lantai,
 * kena tepat di tempat bertanda, lalu bosnya terbuka sebentar. Angka tick mengikuti detik gerakan di java/models/gravewarden.py.
 */
final class GravewardenMoves {
	/** Arah jurus dikunci di tick ini; sesudahnya bos tidak berbelok mengikuti sasaran. */
	private static final int LOCK = 4;
	private static final int SWEEP_FIRST = 14, SWEEP_SECOND = 26, SWEEP_END = 46;
	private static final int LEAP_LOCK = 10, LEAP_UP = 13, LEAP_LAND = 26, LEAP_END = 48;
	private static final int CHARGE_GO = 16, CHARGE_STOP = 30, CHARGE_END = 58;
	private static final int SPIN_GO = 18, SPIN_TURN = 12, SPIN_STOP = 54, SPIN_END = 72;
	private static final int BREATH_GO = 20, BREATH_STOP = 44, BREATH_END = 56;
	private static final int[] RAIN_CALL = {4, 18}, RAIN_FALL = {30, 44};
	private static final int RAIN_END = 58;
	private static final int[] CROSS_HIT = {20, 36};
	private static final int CROSS_END = 54;
	private static final int BURIAL_GO = 16, BURIAL_STEP = 5, BURIAL_END = 50;

	/** Setengah lebar sapuan depan dan semburan, dalam derajat. */
	private static final double SWEEP_ARC = 100, BREATH_SWING = 50, BREATH_WIDTH = 13;
	private static final double CHARGE_WIDTH = 1.7;

	/** Nisan yang sedang atau akan jatuh. */
	private record Stone(Vec3 at, double height, int drop, int land) {}

	private final GravewardenEntity boss;
	private final List<Stone> stones = new ArrayList<>();
	private final Set<Entity> struck = new HashSet<>();
	private Vec3 aim = new Vec3(0, 0, 1);
	/** Titik kena lompatan, dan tempat bos menuju saat bergerak. */
	private Vec3 spot = Vec3.ZERO, goal = Vec3.ZERO;

	GravewardenMoves(GravewardenEntity boss) {
		this.boss = boss;
	}

	void start() {
		stones.clear();
		struck.clear();
		aim = Vec3.directionFromRotation(0, boss.getYRot());
	}

	/** Hasilnya true kalau jurusnya selesai. */
	boolean tick(ServerLevel level, GravewardenEntity.Special kind, int tick, LivingEntity target) {
		if (tick <= LOCK && target != null) {
			Vec3 to = target.position().subtract(boss.position()).multiply(1, 0, 1);
			if (to.lengthSqr() > 0.01) {
				aim = to.normalize();
			}
		}
		float yaw = (float) Math.toDegrees(Math.atan2(-aim.x, aim.z));
		boss.setYRot(yaw);
		boss.setYBodyRot(yaw);
		boss.setYHeadRot(yaw);
		return switch (kind) {
			case SWEEP -> sweep(level, tick);
			case LEAP -> leap(level, tick, target);
			case CHARGE -> charge(level, tick);
			case SPIN -> spin(level, tick, target);
			case BREATH -> breath(level, tick);
			case RAIN -> rain(level, tick);
			case CROSS -> cross(level, tick);
			case BURIAL -> burial(level, tick);
			default -> true;
		};
	}

	private boolean sweep(ServerLevel level, int tick) {
		if (tick == 0) {
			Fx.sound(level, boss.position(), SoundEvents.WARDEN_SNIFF, 2, 0.6f);
		}
		if (tick >= LOCK && tick < SWEEP_SECOND && tick % 3 == 1) {
			fan(level, Balance.SWEEP_RADIUS, SWEEP_ARC);
		}
		if (tick == SWEEP_FIRST || tick == SWEEP_SECOND) {
			struck.clear();
			boolean second = tick == SWEEP_SECOND;
			Vec3 at = boss.position().add(aim.scale(2.4)).add(0, 1.3, 0);
			Fx.cut(level, at, Element.WIND, 3.2, second ? -80 : 80);
			for (int i = -4; i <= 4; i++) {
				Fx.burst(level, boss.position().add(turn(aim, i * 22).scale(Balance.SWEEP_RADIUS - 0.8)).add(0, 1.1, 0), ModParticles.WISP, 2, 0.25, 0.03);
			}
			Fx.sound(level, boss.position(), ModSounds.SLASH, 1.8f, second ? 0.6f : 0.45f);
			Fx.shake(level, boss.position(), 16, 0.2f, 6);
			for (LivingEntity e : boss.victims(boss.position(), Balance.SWEEP_RADIUS)) {
				if (angle(e.position()) <= SWEEP_ARC) {
					strike(level, e, Balance.SWEEP_DAMAGE, 1);
				}
			}
		}
		// Melangkah maju di antara dua sapuan, jadi mundur sedikit saja tidak cukup
		if (tick > SWEEP_FIRST + 4 && tick < SWEEP_SECOND - 2) {
			glide(aim.scale(0.2));
		}
		return tick >= SWEEP_END;
	}

	private boolean leap(ServerLevel level, int tick, LivingEntity target) {
		if (tick == 0) {
			Fx.sound(level, boss.position(), SoundEvents.WARDEN_ANGRY, 2, 0.6f);
		}
		if (tick == LEAP_LOCK) {
			Vec3 to = target == null ? aim.scale(6) : target.position().subtract(boss.position()).multiply(1, 0, 1);
			double far = to.length();
			if (far > 0.1) {
				aim = to.scale(1 / far);
			}
			double hit = open(level, Math.clamp(far, 2, Balance.LEAP_RANGE));
			spot = boss.position().add(aim.scale(hit));
			goal = boss.position().add(aim.scale(Math.max(0, hit - 2.2)));
			ArcaneFxEntity.spawn(level, Kind.SOUL_CIRCLE, spot.add(0, 0.07, 0), (float) Balance.LEAP_RADIUS, LEAP_LAND - LEAP_LOCK);
		} else if (tick > LEAP_LOCK && tick < LEAP_LAND && tick % 3 == 0) {
			Fx.ring(level, spot.add(0, 0.15, 0), Balance.LEAP_RADIUS, 14, ModParticles.WISP);
		}
		if (tick == LEAP_UP) {
			Fx.debris(level, boss.position(), 40, 1);
			Fx.shock(level, boss.position(), Element.STONE, 2.5);
			Fx.sound(level, boss.position(), ModSounds.BOOM, 1, 1.2f);
		}
		if (tick > LEAP_UP && tick < LEAP_LAND) {
			glide(goal.subtract(boss.position()).scale(1.0 / (LEAP_LAND - tick)));
		} else if (tick == LEAP_LAND) {
			glide(Vec3.ZERO);
			Fx.debris(level, spot, 70, 1.5);
			Fx.burst(level, spot.add(0, 0.4, 0), ModParticles.BONE, 14, 1, 0.2);
			Fx.shock(level, spot, Element.SOUL, Balance.LEAP_RADIUS);
			Fx.hit(level, spot.add(0, 0.8, 0), Element.STONE, 1.8);
			Fx.boom(level, spot, 1);
			for (int i = 0; i < 6; i++) {
				ArcaneFxEntity.spawn(level, Kind.SPIKE, spot.add(turn(aim, i * 60 + 30).scale(2.4)), 0.3f + i % 2 * 0.12f, 16);
			}
			for (LivingEntity e : boss.victims(spot, Balance.LEAP_RADIUS)) {
				strike(level, e, Balance.LEAP_DAMAGE, 1.2);
			}
		}
		return tick >= LEAP_END;
	}

	private boolean charge(ServerLevel level, int tick) {
		if (tick == LOCK) {
			double far = open(level, Balance.CHARGE_RANGE);
			spot = boss.position();
			goal = spot.add(aim.scale(far));
			for (double d = 1.5; d <= far; d += 2.6) {
				ArcaneFxEntity.spawn(level, Kind.SOUL_CIRCLE, spot.add(aim.scale(d)).add(0, 0.07, 0), 1.3f, CHARGE_GO - LOCK + (int) d);
			}
			Fx.sound(level, spot, SoundEvents.RAVAGER_ROAR, 1.8f, 0.6f);
		}
		if (tick > LOCK && tick < CHARGE_GO) {
			if (tick % 3 == 0) {
				Vec3 side = turn(aim, 90).scale(CHARGE_WIDTH);
				double far = goal.distanceTo(spot);
				for (double d = 0.5; d <= far; d += 1.5) {
					Fx.burst(level, spot.add(aim.scale(d)).add(side).add(0, 0.15, 0), ModParticles.WISP, 1, 0.05, 0);
					Fx.burst(level, spot.add(aim.scale(d)).subtract(side).add(0, 0.15, 0), ModParticles.WISP, 1, 0.05, 0);
				}
				Fx.debris(level, boss.position(), 8, 0.6);
			}
		} else if (tick >= CHARGE_GO && tick < CHARGE_STOP) {
			glide(goal.subtract(boss.position()).scale(1.0 / (CHARGE_STOP - tick)));
			if (tick % 2 == 0) {
				Fx.debris(level, boss.position(), 14, 0.8);
				Fx.burst(level, boss.position().add(0, 1.6, 0), ModParticles.WISP, 3, 0.6, 0.02);
				Fx.sound(level, boss.position(), SoundEvents.RAVAGER_STEP, 1.8f, 0.6f);
			}
			for (LivingEntity e : boss.victims(boss.position().add(aim.scale(0.8)), CHARGE_WIDTH + 0.5)) {
				if (struck.add(e)) {
					strike(level, e, Balance.CHARGE_DAMAGE, 2);
				}
			}
		} else if (tick == CHARGE_STOP) {
			glide(Vec3.ZERO);
			Vec3 at = boss.position().add(aim.scale(1.4));
			Fx.debris(level, at, 50, 1);
			Fx.shock(level, at, Element.STONE, 3);
			Fx.boom(level, at, 0.6f);
		}
		return tick >= CHARGE_END;
	}

	private boolean spin(ServerLevel level, int tick, LivingEntity target) {
		if (tick == 0) {
			Fx.sound(level, boss.position(), SoundEvents.WARDEN_SONIC_CHARGE, 1.5f, 0.9f);
		}
		if (tick >= LOCK && tick < SPIN_STOP && tick % 4 == 0) {
			Fx.ring(level, boss.position().add(0, 0.15, 0), Balance.SPIN_RADIUS, 18, ModParticles.WISP);
		}
		if (tick < SPIN_GO) {
			return false;
		}
		if (tick < SPIN_STOP) {
			int turning = tick - SPIN_GO;
			Vec3 to = target == null ? Vec3.ZERO : target.position().subtract(boss.position()).multiply(1, 0, 1);
			glide(to.length() < 1.5 ? Vec3.ZERO : to.normalize().scale(Balance.SPIN_SPEED));
			// Ekor di ujung palu, berputar bersama gerakannya (dari kanan bos, ke arah depannya)
			for (int i = 0; i < 3; i++) {
				Vec3 tip = turn(aim, -90 + (turning + i / 3.0) * 360 / SPIN_TURN).scale(Balance.SPIN_RADIUS - 0.7);
				Fx.burst(level, boss.position().add(tip).add(0, 1.4, 0), ModParticles.WISP, 1, 0.12, 0);
			}
			if (turning % SPIN_TURN == 2) {
				Fx.sound(level, boss.position(), ModSounds.SLASH, 1.8f, 0.5f);
				Fx.shock(level, boss.position(), Element.STONE, Balance.SPIN_RADIUS * 0.8);
				Fx.debris(level, boss.position(), 16, 2);
				for (LivingEntity e : boss.victims(boss.position(), Balance.SPIN_RADIUS)) {
					strike(level, e, Balance.SPIN_DAMAGE, 0.8);
				}
			}
		} else if (tick == SPIN_STOP) {
			glide(Vec3.ZERO);
			Fx.debris(level, boss.position(), 30, 1);
			Fx.sound(level, boss.position(), SoundEvents.ANVIL_LAND, 0.8f, 0.5f);
		}
		return tick >= SPIN_END;
	}

	private boolean breath(ServerLevel level, int tick) {
		Vec3 chest = boss.position().add(0, 1.9, 0);
		if (tick == 0) {
			Fx.sound(level, chest, SoundEvents.WARDEN_SONIC_CHARGE, 2, 1.1f);
		}
		if (tick < BREATH_GO) {
			if (tick >= LOCK && tick % 3 == 1) {
				fan(level, Balance.BREATH_RANGE, BREATH_SWING + BREATH_WIDTH);
				Fx.burst(level, chest.add(aim.scale(0.8)), ModParticles.SPIRIT, 3, 0.5, 0.02);
			}
			return false;
		}
		if (tick < BREATH_STOP) {
			double now = Mth.lerp((tick - BREATH_GO) / (double) (BREATH_STOP - BREATH_GO), BREATH_SWING, -BREATH_SWING);
			Vec3 flame = turn(aim, now);
			for (double d = 1.2; d <= Balance.BREATH_RANGE; d += 1.1) {
				Vec3 at = chest.add(flame.scale(d)).add(0, -d * 0.14, 0);
				if (!level.getBlockState(BlockPos.containing(at)).isAir()) {
					break;
				}
				Fx.burst(level, at, ModParticles.WISP, 2, 0.1 + d * 0.07, 0.03);
			}
			if (tick % 3 == 0) {
				Fx.hit(level, chest.add(flame.scale(4.5)).add(0, -0.7, 0), Element.SOUL, 1.1);
			}
			if (tick % 6 == 2) {
				Fx.sound(level, chest, SoundEvents.BLAZE_SHOOT.value(), 1.4f, 0.5f);
			}
			for (LivingEntity e : boss.victims(boss.position(), Balance.BREATH_RANGE)) {
				if (Math.abs(Mth.wrapDegrees(bearing(e.position()) - now)) <= BREATH_WIDTH && boss.hasLineOfSight(e) && struck.add(e)) {
					strike(level, e, Balance.BREATH_DAMAGE, 0.5);
				}
			}
		}
		return tick >= BREATH_END;
	}

	private boolean rain(ServerLevel level, int tick) {
		for (int wave = 0; wave < RAIN_CALL.length; wave++) {
			if (tick == RAIN_CALL[wave]) {
				callStones(level, tick, RAIN_FALL[wave]);
			}
		}
		for (Stone s : stones) {
			if (tick == s.drop) {
				drop(level, s.at.add(0, s.height, 0));
			} else if (tick == s.land) {
				Fx.debris(level, s.at, 16, 0.8);
				Fx.hit(level, s.at.add(0, 0.7, 0), Element.STONE, 1.3);
				Fx.burst(level, s.at.add(0, 0.4, 0), ModParticles.BONE, 4, 0.5, 0.15);
				for (LivingEntity e : boss.victims(s.at, Balance.TOMB_RADIUS)) {
					if (struck.add(e)) {
						strike(level, e, Balance.TOMB_DAMAGE, 0.4);
					}
				}
			}
		}
		if (tick == RAIN_FALL[0] || tick == RAIN_FALL[1]) {
			struck.clear(); // satu gelombang paling banyak sekali kena
			Fx.sound(level, boss.position(), ModSounds.BOOM, 1.4f, 0.8f);
			Fx.shake(level, boss.position(), 32, 0.4f, 10);
		}
		return tick >= RAIN_END;
	}

	/** Satu nisan untuk tiap sasaran, pemain lebih dulu, ditambah beberapa di sekitar bos supaya larinya harus dipilih. */
	private void callStones(ServerLevel level, int now, int land) {
		List<Vec3> spots = new ArrayList<>();
		List<LivingEntity> near = boss.victims(boss.position(), 26);
		near.sort(Comparator.comparing(e -> !(e instanceof Player)));
		near.stream().limit(5).forEach(e -> spots.add(e.position()));
		double base = boss.getRandom().nextDouble() * 360;
		for (int i = 0; i < 4; i++) {
			spots.add(boss.position().add(turn(aim, base + i * 90).scale(4 + boss.getRandom().nextDouble() * 7)));
		}
		for (Vec3 at : spots) {
			if (!level.getBlockState(BlockPos.containing(at)).getCollisionShape(level, BlockPos.containing(at)).isEmpty()) {
				continue; // di dalam tiang
			}
			HitResult roof = level.clip(new ClipContext(at.add(0, 0.5, 0), at.add(0, 13, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, boss));
			double height = Math.max(1, roof.getLocation().y - at.y - 1.1);
			while (fallTicks(height) > land - now) {
				height--;
			}
			stones.add(new Stone(at, height, land - fallTicks(height), land));
			ArcaneFxEntity.spawn(level, Kind.SOUL_CIRCLE, at.add(0, 0.07, 0), (float) Balance.TOMB_RADIUS, land - now);
		}
		Fx.sound(level, boss.position(), SoundEvents.BELL_BLOCK, 2.5f, 0.5f);
		Fx.sound(level, boss.position(), ModSounds.FALL, 1.5f, 0.6f);
	}

	/** Lama balok jatuh setinggi ini: gravitasi 0,04 dan hambatan 0,98 tiap tick, sama dengan FallingBlockEntity. */
	private static int fallTicks(double height) {
		int ticks = 0;
		for (double speed = 0; height > 0; ticks++) {
			speed += 0.04;
			height -= speed;
			speed *= 0.98;
		}
		return ticks;
	}

	/** Balok nisan yang hancur saat mendarat. Lewat NBT karena FallingBlockEntity.fall menghapus blok di titik awalnya, misalnya kandil. */
	private static void drop(ServerLevel level, Vec3 at) {
		CompoundTag tag = new CompoundTag();
		tag.put("BlockState", NbtUtils.writeBlockState(ModBlocks.GRAVESTONE.defaultBlockState()));
		tag.putInt("Time", 1);
		tag.putBoolean("DropItem", false);
		tag.putBoolean("CancelDrop", true);
		Entity stone = EntityTypes.FALLING_BLOCK.create(level, EntitySpawnReason.EVENT);
		if (stone != null) {
			stone.load(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), tag));
			stone.snapTo(at);
			level.addFreshEntity(stone);
		}
	}

	private boolean cross(ServerLevel level, int tick) {
		if (tick == 0) {
			Fx.sound(level, boss.position(), SoundEvents.DEEPSLATE.breakSound().orElseThrow().value(), 2, 0.5f);
		}
		for (int set = 0; set < 2; set++) {
			int hit = CROSS_HIT[set], from = set == 0 ? LOCK : CROSS_HIT[0] + 2;
			if (tick >= from && tick < hit && (tick - from) % 3 == 0) {
				for (int arm = 0; arm < 4; arm++) {
					for (int i = tick % 2; i < Balance.CROSS_COUNT; i += 2) {
						Fx.burst(level, thorn(set, arm, i).add(0, 0.15, 0), ModParticles.WISP, 1, 0.12, 0);
					}
				}
			}
			if (tick == hit) {
				struck.clear();
				Fx.debris(level, boss.position(), 40, 1.4);
				Fx.shock(level, boss.position(), Element.SOUL, 3);
				Fx.boom(level, boss.position(), 0.6f);
			}
			int index = (tick - hit) * 2;
			if (tick < hit || index >= Balance.CROSS_COUNT) {
				continue;
			}
			for (int arm = 0; arm < 4; arm++) {
				for (int i = index; i < Math.min(index + 2, Balance.CROSS_COUNT); i++) {
					Vec3 at = thorn(set, arm, i);
					if (!level.getBlockState(BlockPos.containing(at.add(0, 0.5, 0))).isAir()) {
						continue;
					}
					ArcaneFxEntity.spawn(level, Kind.SPIKE, at, 0.36f + i % 3 * 0.1f, 14);
					for (LivingEntity e : boss.victims(at, 1.3)) {
						if (struck.add(e)) {
							strike(level, e, Balance.CROSS_DAMAGE, 0.4);
						}
					}
				}
			}
		}
		return tick >= CROSS_END;
	}

	private Vec3 thorn(int set, int arm, int index) {
		return boss.position().add(turn(aim, arm * 90 + set * 45).scale(1.9 + index * 1.2));
	}

	private boolean burial(ServerLevel level, int tick) {
		if (tick == LOCK) {
			Fx.sound(level, boss.position(), SoundEvents.AMBIENT_SOUL_SAND_VALLEY_MOOD.value(), 2.5f, 0.6f);
			Fx.sound(level, boss.position(), SoundEvents.WARDEN_HEARTBEAT, 3, 0.6f);
		}
		double[] rings = Balance.BURIAL_RINGS;
		int last = BURIAL_GO + (rings.length - 1) * BURIAL_STEP;
		if (tick >= LOCK && tick < last && tick % 3 == 1) {
			for (int i = 0; i < rings.length; i++) {
				if (tick < BURIAL_GO + i * BURIAL_STEP) {
					grave(rings[i], 2.2, at -> Fx.burst(level, at.add(0, 0.15, 0), ModParticles.WISP, 1, 0.1, 0));
				}
			}
			// Jalan keluarnya ditandai emas
			for (double d = 1.5; d <= rings[0]; d += 1.7) {
				Fx.burst(level, boss.position().add(aim.scale(-d)).add(0, 0.2, 0), ModParticles.MOTE, 2, 0.35, 0);
			}
		}
		int ring = (tick - BURIAL_GO) / BURIAL_STEP;
		if (tick >= BURIAL_GO && tick <= last && (tick - BURIAL_GO) % BURIAL_STEP == 0) {
			double r = rings[ring];
			grave(r, 2.4, at -> {
				if (level.getBlockState(BlockPos.containing(at.add(0, 0.5, 0))).isAir()) {
					ArcaneFxEntity.spawn(level, Kind.SPIKE, at, 0.5f, 13);
					Fx.debris(level, at, 3, 0.4);
				}
			});
			Fx.sound(level, boss.position(), ModSounds.BOOM, 1.2f, 0.7f + ring * 0.12f);
			Fx.shake(level, boss.position(), 24, 0.2f + ring * 0.08f, 6);
			for (LivingEntity e : boss.victims(boss.position(), r + 1.25)) {
				double d = e.position().subtract(boss.position()).horizontalDistance();
				if (d >= r - 1.25 && angle(e.position()) < 180 - Balance.BURIAL_GAP && struck.add(e)) {
					strike(level, e, Balance.BURIAL_DAMAGE, 0.6);
				}
			}
		}
		return tick >= BURIAL_END;
	}

	/** Titik-titik di lingkaran sejauh radius dari bos, dengan celah di belakangnya. */
	private void grave(double radius, double apart, Consumer<Vec3> each) {
		double wide = 180 - Balance.BURIAL_GAP, step = Math.toDegrees(apart / radius);
		int half = (int) (wide / step);
		for (int i = -half; i <= half; i++) {
			each.accept(boss.position().add(turn(aim, i * wide / Math.max(1, half)).scale(radius)));
		}
	}

	private void strike(ServerLevel level, LivingEntity e, float damage, double push) {
		if (e.hurtOrSimulate(boss.damageSources().mobAttack(boss), damage)) {
			GravewardenEntity.push(e, boss.position(), push);
			Fx.hit(level, e.getBoundingBox().getCenter(), Element.SOUL, 0.9);
		}
	}

	/** Bergerak mendatar sejauh ini di tick ini saja; tinggi tetap mengikuti gravitasi, dinding tetap menahan. */
	private void glide(Vec3 step) {
		boss.setDeltaMovement(step.x, boss.getDeltaMovement().y, step.z);
	}

	/** Tanda juring di lantai: busur luar dan kedua tepinya. */
	private void fan(ServerLevel level, double radius, double half) {
		Vec3 at = boss.position().add(0, 0.15, 0);
		for (double a = -half; a <= half; a += Math.toDegrees(0.9 / radius)) {
			Fx.burst(level, at.add(turn(aim, a).scale(radius)), ModParticles.WISP, 1, 0.04, 0);
		}
		for (double d = 1; d < radius; d += 1) {
			Fx.burst(level, at.add(turn(aim, half).scale(d)), ModParticles.WISP, 1, 0.04, 0);
			Fx.burst(level, at.add(turn(aim, -half).scale(d)), ModParticles.WISP, 1, 0.04, 0);
		}
	}

	/** Jarak lurus ke depan sebelum tiang atau dinding, disisakan setengah badan. Diperiksa di tengah dan kedua sisi badannya. */
	private double open(ServerLevel level, double far) {
		Vec3 from = boss.position().add(0, 0.9, 0), side = turn(aim, 90).scale(boss.getBbWidth() / 2);
		double free = far;
		for (int i = -1; i <= 1; i++) {
			Vec3 start = from.add(side.scale(i));
			HitResult wall = level.clip(new ClipContext(start, start.add(aim.scale(far + 1)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, boss));
			if (wall.getType() != HitResult.Type.MISS) {
				free = Math.min(free, wall.getLocation().distanceTo(start) - 1);
			}
		}
		return Math.max(0, free);
	}

	/** Derajat positif = ke kiri bos. */
	private static Vec3 turn(Vec3 direction, double degrees) {
		return direction.yRot((float) Math.toRadians(degrees));
	}

	/** Arah titik ini dari depan bos: positif di kirinya, 180 tepat di belakang. */
	private double bearing(Vec3 at) {
		Vec3 to = at.subtract(boss.position());
		return Math.toDegrees(Math.atan2(aim.z * to.x - aim.x * to.z, aim.x * to.x + aim.z * to.z));
	}

	private double angle(Vec3 at) {
		return Math.abs(bearing(at));
	}
}
