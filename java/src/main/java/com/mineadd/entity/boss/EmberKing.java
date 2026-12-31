package com.mineadd.entity.boss;

import com.mineadd.entity.monster.Wolves;
import com.mineadd.entity.SkillFxEntity;
import com.mineadd.entity.monster.CaveMob;
import com.mineadd.registry.ModBlocks;
import com.mineadd.registry.ModMonsters;
import com.mineadd.registry.ModParticles;
import com.mineadd.registry.ModParticles.Element;
import com.mineadd.showcase.Fx;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Raja Bara, bos lantai 80: lambat, tapi lantainya sendiri yang menyerang. Tiang basal, genangan bara, dan tanur yang meledak
 * dari dalam ke luar memaksa pemain terus memilih tempat berdiri. Sesudah tanur ia mendingin dan mengeras sebentar.
 * Angka tick mengikuti detik gerakan di java/models/ember_king.py.
 */
public class EmberKing extends HydraBoss {
	private static final int SIGN = 0xFF8C28, SAFE = 0xFFF0A8;
	private static final int FIRST = 18, SECOND = 32, SMASH = 50;
	private static final double SWING = 4.2, SMASH_RADIUS = 4;
	private static final int RISE = 20, ROWS = 8, ROW_GAP = 5, COLUMNS = 5;
	private static final double ROW_STEP = 2.6, COLUMN_STEP = 2.3, COLUMN_RADIUS = 1;
	private static final int[] HURLS = {20, 30, 40};
	private static final int FLIGHT = 18, POOL_LIFE = 70;
	private static final double COAL_RADIUS = 2, POOL_RADIUS = 1.6;
	private static final int BLOW = 24, BLOW_END = 56;
	private static final double BLOW_LENGTH = 15, BLOW_SPREAD = 40;
	private static final int ORDER = 20, HOUNDS = 3, MOST_HOUNDS = 4;
	private static final int INNER = 40, OUTER = 60, COLD = 68, WARM = 108;
	private static final double INNER_RADIUS = 5, OUTER_RADIUS = 13;
	private static final float COLD_WEAKNESS = 2;

	/** Bara yang tertinggal di lantai sampai waktu ini. */
	private record Pool(Vec3 at, int until) {}

	private final BlockState basalt = ModBlocks.EMBER_ROCK.defaultBlockState(), ember = ModBlocks.EMBER_GLOW.defaultBlockState();
	private final Skill kiln;
	private final List<Pool> pools = new ArrayList<>();
	private final List<CaveMob> hounds = new ArrayList<>();
	/** Letak tiang basal tiap baris. */
	private final List<List<Vec3>> rows = new ArrayList<>();
	private final Set<LivingEntity> struck = new HashSet<>();
	private Vec3 spot = Vec3.ZERO, from = Vec3.ZERO;

	public EmberKing(EntityType<? extends EmberKing> type, Level level) {
		super(type, level, new Move(15, 30, 0, 4.4, 16), new Voice(SoundEvents.PIGLIN_BRUTE_AMBIENT, SoundEvents.BLAZE_HURT, SoundEvents.WITHER_DEATH, 0.4f));
		skill("mace", 1, 2, 68, 0, 7, true, true, this::mace);
		skill("pipes", 1, 6, 64, 3, 22, true, true, this::pipes);
		skill("coals", 1, 4, 56, 3, 24, true, true, this::coals);
		skill("furnace", 1, 8, 72, 0, 13, true, true, this::furnace);
		skill("court", 2, 8, 48, 0, 30, false, false, this::court);
		kiln = skill("kiln", 2, 4, 120, 0, 22, true, true, this::kiln);
	}

	@Override
	protected Element element() {
		return Element.FIRE;
	}

	@Override
	protected void attack(ServerLevel server, int tick) {
		if (tick == attack.hit()) {
			swing(server, ahead(3), 3.6, 1);
		}
	}

	private void swing(ServerLevel server, Vec3 at, double radius, double factor) {
		Fx.cut(server, at.add(0, 1.6, 0), Element.RAGE, radius * 1.2, 0);
		Fx.burst(server, at.add(0, 1.2, 0), ModParticles.EMBER, 20, radius * 0.4, 0.12);
		playSound(SoundEvents.MACE_SMASH_AIR, 2, 0.6f);
		for (LivingEntity e : victims(at, radius)) {
			if (harm(e, factor)) {
				Fx.hit(server, e.getBoundingBox().getCenter(), element(), 1.2);
				push(e, position(), 1.1);
			}
		}
	}

	/** Dua ayunan lebar, lalu hantaman jauh ke depan. */
	private void mace(ServerLevel server, int tick) {
		if (tick == 2) {
			spot = forward();
			warn(server, position().add(spot.scale(3)), SWING, FIRST - 2, SIGN);
		} else if (tick == FIRST || tick == SECOND) {
			swing(server, position().add(spot.scale(3)), SWING, 1);
			if (tick == FIRST) {
				warn(server, position().add(spot.scale(3)), SWING, SECOND - FIRST, SIGN);
			} else {
				from = position().add(spot.scale(5.5));
				warn(server, from, SMASH_RADIUS, SMASH - SECOND, SIGN);
			}
		} else if (tick == SMASH) {
			blast(server, from, SMASH_RADIUS, 1.7, 0.6);
			Fx.boom(server, from, 1);
			Fx.shake(server, from, 26, 0.6f, 12);
			thorns(server, from, SMASH_RADIUS * 0.8, 10, 0.4f, 1.6f, basalt, ember);
		}
	}

	/** Tiang basal naik baris demi baris. Tiap baris punya satu celah, dan celahnya bergeser satu langkah saja. */
	private void pipes(ServerLevel server, int tick) {
		if (tick == 6) {
			struck.clear();
			spot = forward();
			from = position();
			Vec3 side = spot.yRot((float) Math.PI / 2);
			rows.clear();
			int[] gaps = gaps((int) Math.round((targetSpot(8).subtract(from).horizontalDistance() - 3) / ROW_STEP));
			for (int row = 0; row < ROWS; row++) {
				List<Vec3> columns = new ArrayList<>();
				Vec3 middle = from.add(spot.scale(3 + row * ROW_STEP));
				for (int c = 0; c < COLUMNS; c++) {
					if (c != gaps[row]) {
						columns.add(middle.add(side.scale((c - COLUMNS / 2) * COLUMN_STEP)));
					}
				}
				rows.add(columns);
				columns.forEach(at -> warn(server, at, COLUMN_RADIUS, RISE - 6, SIGN));
			}
			playSound(SoundEvents.NOTE_BLOCK_BASS.value(), 4, 0.5f);
		} else if (tick == RISE) {
			Fx.shake(server, position(), 26, 0.4f, ROWS * ROW_GAP);
			playSound(SoundEvents.MACE_SMASH_GROUND, 2, 0.6f);
		}
		int beat = tick - RISE;
		if (beat < 0 || beat % ROW_GAP != 0 || beat / ROW_GAP >= rows.size()) {
			return;
		}
		int row = beat / ROW_GAP;
		for (Vec3 at : rows.get(row)) {
			SkillFxEntity.thorn(server, random.nextInt(3) == 0 ? ember : basalt, at, 0.75f, 3 + random.nextFloat() * 1.5f, 24);
			Fx.burst(server, at.add(0, 0.4, 0), ModParticles.EMBER, 5, 0.5, 0.1);
			for (LivingEntity e : victims(at, COLUMN_RADIUS)) {
				if (Math.abs(e.getY() - at.y) < 3 && struck.add(e) && harm(e, 1.7)) {
					e.setDeltaMovement(e.getDeltaMovement().add(0, 0.7, 0));
					e.syncVelocity = true;
				}
			}
		}
		Fx.sound(server, from.add(spot.scale(3 + row * ROW_STEP)), SoundEvents.NOTE_BLOCK_BASS.value(), 3, 0.5f + row * 0.12f);
	}

	/** Lajur kosong tiap baris. Di baris tempat sasaran berdiri celahnya tidak pernah lurus di depannya, jadi diam saja tidak selamat. */
	private int[] gaps(int near) {
		int[] gaps = new int[ROWS];
		do {
			gaps[0] = random.nextInt(COLUMNS);
			for (int i = 1; i < ROWS; i++) {
				gaps[i] = Math.clamp(gaps[i - 1] + (random.nextBoolean() ? 1 : -1), 0, COLUMNS - 1);
			}
		} while (gaps[Math.clamp(near, 0, ROWS - 1)] == COLUMNS / 2);
		return gaps;
	}

	/** Tiga genggam bara dari perutnya sendiri; tempat jatuhnya tetap panas beberapa detik. */
	private void coals(ServerLevel server, int tick) {
		for (int hurl : HURLS) {
			if (tick != hurl) {
				continue;
			}
			Vec3 center = targetSpot(8), hand = position().add(forward().scale(1.4)).add(0, 4.6, 0);
			double turn = random.nextDouble() * Math.PI * 2;
			for (int i = 0; i < 3; i++) {
				double a = turn + Math.PI * i, d = i == 0 ? 0 : 5;
				Vec3 at = center.add(Math.cos(a) * d, 0, Math.sin(a) * d);
				warn(server, at, COAL_RADIUS, FLIGHT, SIGN);
				lob(at, hand, ember, 0.9f, FLIGHT, ModParticles.EMBER, hit -> {
					blast(server, hit, COAL_RADIUS, 0.8, 0.2);
					pools.add(new Pool(hit, tickCount + POOL_LIFE));
				});
			}
			playSound(SoundEvents.BLAZE_SHOOT, 2, 0.5f);
		}
	}

	/** Menghirup, lalu menyemburkan api yang menyapu dari kanan ke kiri. */
	private void furnace(ServerLevel server, int tick) {
		if (tick == 8) {
			struck.clear();
			spot = forward();
			for (int i = -2; i <= 2; i++) {
				Vec3 way = spot.yRot((float) Math.toRadians(i * BLOW_SPREAD / 2));
				warn(server, position().add(way.scale(8)), 2.4, BLOW - 8 + (i + 2) * 8, SIGN);
			}
			playSound(SoundEvents.WARDEN_SONIC_CHARGE, 2, 0.4f);
		} else if (tick > 8 && tick < BLOW && tick % 3 == 0) {
			Fx.ring(server, position().add(0, 2.5, 0), 3.4 - (tick - 8) * 0.18, 14, ModParticles.EMBER);
		}
		if (tick < BLOW || tick > BLOW_END) {
			return;
		}
		double angle = Mth.lerp((tick - BLOW) / (double) (BLOW_END - BLOW), -BLOW_SPREAD, BLOW_SPREAD);
		Vec3 way = spot.yRot((float) Math.toRadians(angle)), mouth = position().add(way.scale(2)).add(0, 3.6, 0);
		for (double d = 1; d < BLOW_LENGTH; d += 2) {
			Vec3 at = mouth.add(way.scale(d)).add(0, -Math.min(2.6, d * 0.5), 0);
			Fx.burst(server, at, tick % 2 == 0 ? ModParticles.EMBER : ModParticles.CINDER, 4, 0.3 + d * 0.08, 0.05);
		}
		if (tick % 4 == 0) {
			SkillFxEntity.spawn(server, SkillFxEntity.Kind.BEAM, mouth, way.add(0, -0.2, 0).normalize(), SIGN, 0.55f, (float) BLOW_LENGTH, 5);
			playSound(SoundEvents.FIRECHARGE_USE, 2, 0.5f);
		}
		for (LivingEntity e : along(position(), way, BLOW_LENGTH, 1.3)) {
			if (struck.add(e) && harm(e, 1.8)) {
				push(e, position(), 0.5);
			}
		}
	}

	/** Anjing-anjing bara bangkit dari lantai. */
	private void court(ServerLevel server, int tick) {
		if (tick == 8) {
			hounds.removeIf(h -> !h.isAlive());
			for (int i = 0; i < HOUNDS; i++) {
				warn(server, den(i), 1.4, ORDER - 8, SIGN);
			}
		} else if (tick == ORDER) {
			Fx.shake(server, position(), 24, 0.4f, 8);
			playSound(Wolves.HOWL, 4, 0.5f);
			for (int i = 0; i < HOUNDS && hounds.size() < MOST_HOUNDS; i++) {
				Vec3 at = den(i);
				Fx.debris(server, at, 20, 0.6);
				Fx.burst(server, at.add(0, 0.6, 0), ModParticles.EMBER, 24, 0.5, 0.15);
				CaveMob hound = minion(server, ModMonsters.EMBER_HOUND, at.add(0, 0.2, 0), 0);
				if (hound != null) {
					hounds.add(hound);
				}
			}
		}
	}

	private Vec3 den(int i) {
		return position().add(forward().yRot((float) Math.toRadians((i - 1) * 60)).scale(4));
	}

	public List<CaveMob> hounds() {
		return hounds;
	}

	/** Meledak di sekitarnya, lalu di luar lingkaran itu. Mundur dulu, baru masuk. */
	private void kiln(ServerLevel server, int tick) {
		if (tick == 4) {
			from = position();
			warn(server, from, INNER_RADIUS, INNER - 4, SIGN);
			playSound(SoundEvents.WARDEN_SONIC_CHARGE, 3, 0.4f);
		} else if (tick < INNER && tick % 5 == 0) {
			Fx.ring(server, from.add(0, 0.3, 0), INNER_RADIUS, 24, ModParticles.EMBER);
		} else if (tick == INNER) {
			blast(server, from, INNER_RADIUS, 1.9, 0.6);
			Fx.boom(server, from, 2);
			Fx.shake(server, from, 36, 0.6f, 12);
			warn(server, from, INNER_RADIUS - 0.6, OUTER - INNER, SAFE);
			for (int i = 0; i < 12; i++) {
				Vec3 way = new Vec3(1, 0, 0).yRot((float) (Math.PI * i / 6));
				warn(server, from.add(way.scale(9)), 3.6, OUTER - INNER, SIGN);
			}
		} else if (tick == OUTER) {
			Fx.shock(server, from, element(), OUTER_RADIUS);
			Fx.shake(server, from, 44, 0.8f, 16);
			Fx.sound(server, from, SoundEvents.GENERIC_EXPLODE.value(), 4, 0.5f);
			for (double r = INNER_RADIUS + 1.5; r < OUTER_RADIUS; r += 3) {
				thorns(server, from, r, (int) (r * 2), 0.45f, 2.6f, ember, basalt);
			}
			for (LivingEntity e : victims(from, OUTER_RADIUS)) {
				if (e.position().subtract(from).horizontalDistance() > INNER_RADIUS && Math.abs(e.getY() - from.y) < 3 && harm(e, 2)) {
					e.setDeltaMovement(e.getDeltaMovement().add(0, 0.6, 0));
					e.syncVelocity = true;
				}
			}
		} else if (tick == COLD) {
			playSound(SoundEvents.FIRE_EXTINGUISH, 3, 0.5f);
		} else if (tick > COLD && tick < WARM && tick % 6 == 0) {
			Fx.burst(server, position().add(0, 3, 0), ModParticles.SMOKE, 8, 1.2, 0.04);
		}
	}

	@Override
	protected void customServerAiStep(ServerLevel level) {
		super.customServerAiStep(level);
		pools.removeIf(p -> tickCount > p.until);
		if (tickCount % 5 != 0 || !(level() instanceof ServerLevel server)) {
			return;
		}
		Set<LivingEntity> burned = new HashSet<>();
		for (Pool p : pools) {
			Fx.burst(server, p.at.add(0, 0.2, 0), ModParticles.EMBER, 5, POOL_RADIUS * 0.5, 0.02);
			Fx.ring(server, p.at.add(0, 0.1, 0), POOL_RADIUS, 8, ModParticles.CINDER);
			if (tickCount % 15 == 0) {
				burned.addAll(victims(p.at, POOL_RADIUS));
			}
		}
		burned.stream().filter(e -> e.onGround() || e.isNoGravity()).forEach(e -> harm(e, 0.25));
	}

	@Override
	protected float weakness() {
		return skill() == kiln && actTick() >= COLD && actTick() < WARM ? COLD_WEAKNESS : super.weakness();
	}

	@Override
	protected void enrage(ServerLevel server) {
		for (int r = 4; r <= 10; r += 3) {
			thorns(server, position(), r, r * 3, 0.5f, 2.6f, ember, basalt);
		}
	}

	/** Pengawalnya ikut padam atau pergi bersamanya. */
	@Override
	public void remove(Entity.RemovalReason reason) {
		hounds.forEach(m -> {
			if (reason == RemovalReason.KILLED && level() instanceof ServerLevel server) {
				m.kill(server);
			} else {
				m.discard();
			}
		});
		super.remove(reason);
	}
}
