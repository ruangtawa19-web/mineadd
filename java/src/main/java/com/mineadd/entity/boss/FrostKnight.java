package com.mineadd.entity.boss;

import com.mineadd.entity.SkillFxEntity;
import com.mineadd.registry.ModParticles;
import com.mineadd.registry.ModParticles.Element;
import com.mineadd.showcase.Fx;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Ksatria Beku, bos lantai 60: duel satu lawan satu. Memukulnya saat ia memasang kuda-kuda dibalas dari belakang; yang sabar
 * menunggu mendapat celah panjang. Tiap pukulannya membekukan.
 * Angka tick mengikuti detik gerakan di java/models/frost_knight.py.
 */
public class FrostKnight extends HydraBoss {
	private static final int SIGN = 0xA6E4FA, GAP = 0xFFE08A;
	private static final int FIRST = 16, SECOND = 28, THIRD = 44;
	private static final int DRAW = 30, SHATTER = 40;
	private static final double DRAW_LENGTH = 16, DRAW_WIDTH = 1.6;
	private static final int CLOSE = 20, CLOSED = 50;
	private static final double CAGE = 9, GAP_ANGLE = 32;
	private static final int GUARD = 8, LOWER = 44, OPEN = 48, SHUT = 70;
	private static final float OPEN_WEAKNESS = 2;
	private static final int RIPOSTE = 8;
	private static final int FLASH = 30, FLASH_GAP = 12, FLASHES = 4;
	private static final double FLASH_REACH = 10, FLASH_WIDTH = 1.3;
	private static final int FALL = 24, CROSS = 54, SWORDS = 5;
	private static final double ARM = 7, SWORD_RADIUS = 1.8;
	private static final int CHILL = 70;

	private record Line(Vec3 from, Vec3 way) {}

	private final BlockState ice = Blocks.PACKED_ICE.defaultBlockState(), deep = Blocks.BLUE_ICE.defaultBlockState();
	private final Skill counter, riposte;
	private final Set<LivingEntity> struck = new HashSet<>();
	private final List<Line> lines = new ArrayList<>();
	private final List<Vec3> swords = new ArrayList<>();
	private Vec3 spot = Vec3.ZERO, from = Vec3.ZERO;
	private double gap;
	private LivingEntity rival;

	public FrostKnight(EntityType<? extends FrostKnight> type, Level level) {
		super(type, level, new Move(12, 24, 0, 3.4, 12), new Voice(SoundEvents.STRAY_AMBIENT, SoundEvents.PLAYER_HURT_FREEZE, SoundEvents.WITHER_SKELETON_DEATH, 0.5f));
		skill("combo", 1, 2, 60, 0, 7, this::combo);
		skill("draw", 1, 10, 54, 4, 15, this::draw);
		skill("cage", 1, 8, 68, 0, 26, true, true, this::cage);
		counter = skill("counter", 1, 4, 76, 0, 12, false, false, this::counter);
		skill("flash", 2, 8, 88, 0, 26, true, true, this::flash);
		skill("winter", 2, 8, 80, 0, 28, true, true, this::winter);
		riposte = skill("riposte", 0, 0, 26, 0, 0, this::riposte);
	}

	@Override
	protected Element element() {
		return Element.FROST;
	}

	/** Tiap luka darinya menambah beku. */
	@Override
	protected boolean harm(LivingEntity e, double factor) {
		boolean hurt = super.harm(e, factor);
		if (hurt && e.canFreeze()) {
			e.setTicksFrozen(Math.min(e.getTicksRequiredToFreeze() + 40, e.getTicksFrozen() + CHILL));
		}
		return hurt;
	}

	@Override
	protected void attack(ServerLevel server, int tick) {
		if (tick == attack.hit()) {
			slash(server, ahead(2.6), 2.8, 1, -30);
		}
	}

	private void slash(ServerLevel server, Vec3 at, double radius, double factor, double roll) {
		Fx.cut(server, at.add(0, 1.4, 0), Element.WIND, radius * 1.2, roll);
		Fx.burst(server, at.add(0, 1, 0), ModParticles.FLAKE, 12, radius * 0.4, 0.1);
		playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.8f, 0.7f);
		for (LivingEntity e : victims(at, radius)) {
			if (harm(e, factor)) {
				Fx.hit(server, e.getBoundingBox().getCenter(), Element.STEEL, 1);
				push(e, position(), 0.4);
			}
		}
	}

	/** Tiga tebasan sambil maju; yang ketiga paling berat dan paling lama ancang-ancangnya. */
	private void combo(ServerLevel server, int tick) {
		if (tick == 2) {
			spot = forward();
			warn(server, position().add(spot.scale(4)), 2.4, FIRST - 2, SIGN);
		} else if (tick == FIRST) {
			slash(server, position().add(spot.scale(3)), 2.4, 0.9, -30);
			warn(server, position().add(spot.scale(5)), 2.8, SECOND - FIRST, SIGN);
		} else if (tick == SECOND) {
			slash(server, position().add(spot.scale(3)), 2.8, 1, 80);
			warn(server, position().add(spot.scale(6.4)), 3.8, THIRD - SECOND, SIGN);
		} else if (tick == THIRD) {
			Vec3 at = position().add(spot.scale(4));
			blast(server, at, 3.8, 1.7, 0.4);
			thorns(server, at, 2.6, 9, 0.35f, 2.2f, ice, deep);
			Fx.shake(server, at, 18, 0.4f, 10);
		}
		if (tick >= FIRST - 4 && tick < FIRST || tick >= SECOND - 4 && tick < SECOND || tick >= THIRD - 4 && tick < THIRD) {
			setDeltaMovement(spot.x * 0.5, getDeltaMovement().y, spot.z * 0.5);
		}
	}

	/** Melesat menembus sasaran, lalu jejaknya membeku dan pecah. */
	private void draw(ServerLevel server, int tick) {
		if (tick == 10) {
			spot = forward();
			from = position();
			sign(server, from, spot, DRAW_LENGTH, DRAW - 10);
			playSound(SoundEvents.TRIDENT_RETURN, 2, 0.5f);
		} else if (tick == DRAW) {
			playSound(SoundEvents.TRIDENT_RIPTIDE_3.value(), 2, 1.2f);
			SkillFxEntity.spawn(server, SkillFxEntity.Kind.BEAM, from.add(0, 1.4, 0), spot, SIGN, 0.4f, (float) DRAW_LENGTH, 8);
			cleave(server, from, spot, DRAW_LENGTH, DRAW_WIDTH, 1.7);
		} else if (tick == SHATTER) {
			for (double d = 1; d < DRAW_LENGTH; d += 1.3) {
				stab(server, from.add(spot.scale(d)), 0.4f, 1.6f + random.nextFloat(), ice, deep);
			}
			Fx.sound(server, from.add(spot.scale(DRAW_LENGTH / 2)), SoundEvents.GLASS.breakSound().orElseThrow().value(), 3, 0.6f);
			cleave(server, from, spot, DRAW_LENGTH, DRAW_WIDTH, 0.8);
		}
		if (tick >= DRAW && tick < DRAW + 3) {
			setDeltaMovement(spot.scale(DRAW_LENGTH / 3));
		} else if (tick == DRAW + 3) {
			setDeltaMovement(Vec3.ZERO);
		}
	}

	/** Garis tipis di lantai: tebasan akan lewat di situ. */
	private static void sign(ServerLevel server, Vec3 from, Vec3 way, double length, int ticks) {
		SkillFxEntity.spawn(server, SkillFxEntity.Kind.BEAM, from.add(0, 0.15, 0), way, SIGN, 0.12f, (float) length, ticks);
	}

	private void cleave(ServerLevel server, Vec3 from, Vec3 way, double length, double width, double factor) {
		for (LivingEntity e : along(from, way, length, width)) {
			if (harm(e, factor)) {
				Fx.hit(server, e.getBoundingBox().getCenter(), Element.STEEL, 1.2);
			}
		}
	}

	/** Lingkaran bilah es yang menutup. Celahnya satu, ditandai emas. */
	private void cage(ServerLevel server, int tick) {
		if (tick == 8) {
			struck.clear();
			spot = targetSpot(6);
			gap = random.nextDouble() * 360;
			warn(server, spot, CAGE, CLOSE - 8, SIGN);
			Vec3 out = new Vec3(1, 0, 0).yRot((float) Math.toRadians(-gap));
			for (double d = 3; d <= CAGE; d += 3) {
				warn(server, spot.add(out.scale(d)), 1.2, CLOSED - 8, GAP);
			}
			playSound(SoundEvents.GLASS.breakSound().orElseThrow().value(), 2, 0.5f);
		}
		if (tick < CLOSE || tick > CLOSED) {
			return;
		}
		double r = Mth.lerp((tick - CLOSE) / (double) (CLOSED - CLOSE), CAGE, 0.6);
		if (tick % 3 == 2) {
			int count = Math.max(5, (int) (r * 5));
			for (int i = 0; i < count; i++) {
				double a = 360.0 * i / count;
				if (Math.abs(Mth.wrapDegrees(a - gap)) > GAP_ANGLE) {
					SkillFxEntity.thorn(server, i % 3 == 0 ? deep : ice, spot.add(new Vec3(r, 0, 0).yRot((float) Math.toRadians(-a))), 0.35f, 2.4f, 9);
				}
			}
			Fx.sound(server, spot, SoundEvents.GLASS.placeSound().orElseThrow().value(), 2, 0.6f + (tick - CLOSE) * 0.02f);
		}
		for (LivingEntity e : victims(spot, r + 1)) {
			Vec3 to = e.position().subtract(spot);
			double side = Mth.wrapDegrees(Math.toDegrees(Math.atan2(to.z, to.x)) - gap);
			if (Math.abs(to.horizontalDistance() - r) < 0.9 && (Math.abs(side) > GAP_ANGLE || r < 1.5) && struck.add(e)) {
				harm(e, 1.8);
			}
		}
	}

	/** Kuda-kuda diam. Yang memukulnya sekarang dibalas; kalau tidak ada, ia sendiri yang terbuka. */
	private void counter(ServerLevel server, int tick) {
		if (tick == GUARD) {
			playSound(SoundEvents.TRIDENT_RETURN, 3, 0.4f);
			warn(server, position(), 2.6, LOWER - GUARD, GAP);
		} else if (tick > GUARD && tick < LOWER && tick % 6 == 0) {
			Fx.burst(server, position().add(0, 2.4, 0), ModParticles.FLAKE, 5, 0.8, 0.02);
		} else if (tick == LOWER) {
			playSound(SoundEvents.STRAY_HURT, 2, 0.4f);
		}
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
		if (skill() == counter && actTick() >= GUARD && actTick() < LOWER && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)
				&& source.getEntity() instanceof LivingEntity attacker && isVictim(attacker)) {
			rival = attacker;
			playSound(SoundEvents.SHIELD_BLOCK, 2, 0.6f);
			start(riposte);
			return false;
		}
		return super.hurtServer(level, source, amount);
	}

	/** Muncul di belakang penyerangnya. Tandanya pendek, tapi pemain tahu apa yang baru dipukulnya. */
	private void riposte(ServerLevel server, int tick) {
		if (tick == 1 && rival != null && rival.isAlive() && rival.distanceTo(this) < 24) {
			Fx.burst(server, position().add(0, 1.6, 0), ModParticles.FLAKE, 40, 0.8, 0.1);
			Vec3 look = rival.getLookAngle().multiply(1, 0, 1).normalize();
			blink(server, rival.position().subtract(look.scale(2.8)));
			Vec3 to = rival.position().subtract(position());
			float yaw = (float) Math.toDegrees(Math.atan2(-to.x, to.z));
			setYRot(yaw);
			setYBodyRot(yaw);
			setYHeadRot(yaw);
			spot = rival.position();
			warn(server, spot, 2.8, RIPOSTE - 1, SIGN);
			Fx.sound(server, position(), SoundEvents.TRIDENT_RIPTIDE_3.value(), 2, 1.4f);
		} else if (tick == RIPOSTE && rival != null) {
			slash(server, spot, 2.8, 1.8, 80);
			rival = null;
		}
	}

	/** Pindah seketika, kalau tempatnya muat. */
	private void blink(ServerLevel server, Vec3 to) {
		if (server.noCollision(this, getBoundingBox().move(to.subtract(position())).deflate(0.1))) {
			teleportTo(to.x, to.y, to.z);
		}
	}

	/** Empat garis ditunjukkan sekaligus, lalu ditebas berurutan. */
	private void flash(ServerLevel server, int tick) {
		if (tick == 8) {
			lines.clear();
			Vec3 center = targetSpot(8);
			double turn = random.nextDouble() * Math.PI;
			for (int i = 0; i < FLASHES; i++) {
				Vec3 way = new Vec3(1, 0, 0).yRot((float) (turn + Math.PI * i * 0.75));
				Line line = new Line(center.subtract(way.scale(FLASH_REACH)), way);
				lines.add(line);
				sign(server, line.from, way, FLASH_REACH * 2, FLASH + i * FLASH_GAP - 8);
			}
			playSound(SoundEvents.TRIDENT_RETURN, 3, 0.4f);
		}
		int beat = tick - FLASH;
		if (beat < 0 || beat % FLASH_GAP != 0 || beat / FLASH_GAP >= lines.size()) {
			return;
		}
		Line line = lines.get(beat / FLASH_GAP);
		blink(server, line.from.add(line.way.scale(FLASH_REACH * 1.8)));
		SkillFxEntity.spawn(server, SkillFxEntity.Kind.BEAM, line.from.add(0, 1.4, 0), line.way, SIGN, 0.45f, (float) FLASH_REACH * 2, 8);
		playSound(SoundEvents.TRIDENT_RIPTIDE_3.value(), 2, 1.3f);
		cleave(server, line.from, line.way, FLASH_REACH * 2, FLASH_WIDTH, 1);
	}

	/** Pedang es jatuh dan tertancap, lalu pecah bersilang ke empat arah. */
	private void winter(ServerLevel server, int tick) {
		if (tick == 8) {
			swords.clear();
			Vec3 center = targetSpot(6);
			double turn = random.nextDouble() * Math.PI;
			for (int i = 0; i < SWORDS; i++) {
				double a = turn + Math.PI * 2 * i / (SWORDS - 1), d = i == 0 ? 0 : 6 + random.nextDouble() * 3;
				Vec3 at = center.add(Math.cos(a) * d, 0, Math.sin(a) * d);
				swords.add(at);
				warn(server, at, SWORD_RADIUS, FALL - 8, SIGN);
			}
		} else if (tick == FALL) {
			for (Vec3 at : swords) {
				blast(server, at, SWORD_RADIUS, 1.1, 0.2);
				SkillFxEntity.spawn(server, SkillFxEntity.Kind.BEAM, at, new Vec3(0, 1, 0), SIGN, 0.15f, 16, 8);
				SkillFxEntity.thorn(server, ice, at, 0.45f, 4.6f, CROSS - FALL + 4);
			}
		} else if (tick == FALL + 6) {
			swords.forEach(at -> arms().forEach(way -> sign(server, at, way, ARM, CROSS - FALL - 6)));
			playSound(SoundEvents.BEACON_POWER_SELECT, 3, 0.6f);
		} else if (tick == CROSS) {
			struck.clear();
			Fx.shake(server, position(), 36, 0.6f, 14);
			for (Vec3 at : swords) {
				Fx.sound(server, at, SoundEvents.GLASS.breakSound().orElseThrow().value(), 2, 0.5f);
				for (Vec3 way : arms()) {
					for (double d = 0.8; d < ARM; d += 1.4) {
						stab(server, at.add(way.scale(d)), 0.4f, 2.4f - (float) d * 0.2f, ice, deep);
					}
					for (LivingEntity e : along(at, way, ARM, 1.1)) {
						if (struck.add(e)) {
							harm(e, 1.6);
						}
					}
				}
			}
		}
	}

	private static List<Vec3> arms() {
		return List.of(new Vec3(1, 0, 0), new Vec3(0, 0, 1), new Vec3(-1, 0, 0), new Vec3(0, 0, -1));
	}

	@Override
	protected float weakness() {
		return skill() == counter && actTick() >= OPEN && actTick() < SHUT ? OPEN_WEAKNESS : super.weakness();
	}

	/** Berlutut di dalam bongkahan es sampai arenanya didatangi. */
	@Override
	protected void emerge(ServerLevel server, int tick) {
		if (tick == 1) {
			for (int i = 0; i < 10; i++) {
				double a = Math.PI * 2 * i / 10;
				SkillFxEntity.thorn(server, i % 3 == 0 ? deep : ice, position().add(Math.cos(a) * 1.5, 0, Math.sin(a) * 1.5), 0.6f, 4 + i % 2, 20);
			}
		} else if (tick == 18) {
			Fx.shock(server, position(), element(), 7);
			Fx.burst(server, position().add(0, 2, 0), ModParticles.FLAKE, 120, 1.6, 0.25);
			Fx.sound(server, position(), SoundEvents.GLASS.breakSound().orElseThrow().value(), 4, 0.4f);
			Fx.boom(server, position(), 1);
		} else if (tick == 44) {
			Fx.sound(server, position(), SoundEvents.TRIDENT_THUNDER.value(), 2, 0.6f);
			Fx.shock(server, position(), element(), 10);
		}
	}

	@Override
	protected void enrage(ServerLevel server) {
		for (int r = 4; r <= 10; r += 3) {
			thorns(server, position(), r, r * 3, 0.4f, 2.6f, ice, deep);
		}
	}
}
