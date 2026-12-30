package com.mineadd.entity.boss;

import com.mineadd.entity.SkillFxEntity;
import com.mineadd.registry.ModBlocks;
import com.mineadd.registry.ModParticles;
import com.mineadd.registry.ModParticles.Element;
import com.mineadd.showcase.Fx;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Bayangan Tanpa Wajah, bos lantai 90: gerhana yang berjalan. Ia bersembunyi di antara gemanya sendiri, dan di fase dua
 * menatapnya pada saat yang salah melukai. Gema hanyalah hiasan yang bisa dipecahkan; semua damage dihitung bos yang asli.
 * Angka tick mengikuti detik gerakan di java/models/faceless_shade.py.
 */
public class FacelessShade extends HydraBoss {
	private static final int SIGN = 0x6EF0DC, TRUE = 0xFFF0A8;
	private static final int THROW = 20, TURN = 32, BACK = 40, CATCH = 50;
	private static final double FLIGHT = 17, BLADE = 1.4;
	private static final int[] GRASPS = {24, 38, 56};
	private static final double GRASP = 2.4, CLAP = 4;
	private static final int[] PRESSES = {28, 46};
	private static final int SECTORS = 8;
	private static final double SECTOR_REACH = 14;
	private static final int SPLIT = 8, REAP = 44, ECHOES = 5;
	private static final double CIRCLE = 8, REAP_LENGTH = 15, REAP_WIDTH = 1.3;
	/** Bagian nyawa yang harus hilang untuk membongkar penyamarannya. */
	private static final double UNMASK = 0.02;
	private static final int CALL = 8, MARCH = 30, ARRIVE = 54, LANES = 7;
	private static final double LANE = 2.6, MARCH_LENGTH = 26;
	private static final int OPENING = 10, STARE = 52, DIM = 58, BRIGHT = 100;
	private static final double GAZE_RANGE = 40, GAZE_COS = 0.35;
	private static final float DIM_WEAKNESS = 2;

	private record Line(Vec3 from, Vec3 way) {}

	private final BlockState stone = ModBlocks.UMBRA_ROCK.defaultBlockState(), shine = ModBlocks.UMBRA_GLOW.defaultBlockState();
	/** reaping dan run hanya dijalankan gema. */
	private final Skill mirror, gaze, reaping, run;
	private final List<FacelessShade> echoes = new ArrayList<>();
	private final List<Line> lines = new ArrayList<>();
	private final Set<LivingEntity> struck = new HashSet<>();
	private boolean echo;
	private Vec3 spot = Vec3.ZERO, from = Vec3.ZERO, end = Vec3.ZERO;
	private double turn;
	private float before;

	public FacelessShade(EntityType<? extends FacelessShade> type, Level level) {
		super(type, level, new Move(12, 24, 0, 3.6, 10), new Voice(SoundEvents.SCULK_CATALYST_BLOOM, SoundEvents.PHANTOM_HURT, SoundEvents.SCULK_SHRIEKER_SHRIEK, 0.4f));
		skill("crescent", 1, 8, 60, 2, 20, this::crescent);
		skill("grasp", 1, 8, 72, 0, 24, this::grasp);
		skill("sectors", 1, 8, 60, 0, 13, true, true, this::sectors);
		mirror = skill("mirror", 1, SPLIT, 60, 0, 26, true, true, this::mirror);
		skill("procession", 2, CALL, 68, 0, 26, true, true, this::procession);
		gaze = skill("gaze", 2, 6, 108, 0, 30, false, false, this::gaze);
		reaping = skill("reap", 0, 0, 52, 0, 0, (server, tick) -> { });
		run = skill("run", 0, 0, 58, 0, 0, this::run);
	}

	@Override
	protected Element element() {
		return Element.SPIRIT;
	}

	@Override
	protected void attack(ServerLevel server, int tick) {
		if (tick == attack.hit()) {
			Fx.cut(server, ahead(2.6).add(0, 1.6, 0), Element.SHADOW, 3.4, -30);
			playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 2, 0.5f);
			strike(server, attack.max() + 1, 0.4, 1, Element.SHADOW);
		}
	}

	/** Sabitnya terbang lurus, lalu pulang lewat tempat sasaran berdiri saat ia berbalik. */
	private void crescent(ServerLevel server, int tick) {
		if (tick == 8) {
			struck.clear();
			from = position();
			spot = forward();
			end = from.add(spot.scale(FLIGHT));
			sign(server, from, spot, FLIGHT, THROW - 8);
			playSound(SoundEvents.TRIDENT_RETURN, 2, 0.4f);
		} else if (tick == TURN) {
			struck.clear();
			Vec3 aim = targetSpot(8).subtract(end).multiply(1, 0, 1);
			spot = aim.length() < 1 ? spot.scale(-1) : aim.normalize();
			sign(server, end, spot, FLIGHT + 4, BACK - TURN);
			playSound(SoundEvents.TRIDENT_RETURN, 2, 0.6f);
		} else if (tick == CATCH) {
			playSound(SoundEvents.ARMOR_EQUIP_NETHERITE.value(), 2, 0.8f);
		}
		if (tick >= THROW && tick < TURN) {
			blade(server, from, FLIGHT * (tick - THROW) / (TURN - THROW), FLIGHT / (TURN - THROW));
		} else if (tick >= BACK && tick < CATCH) {
			blade(server, end, (FLIGHT + 4) * (tick - BACK) / (CATCH - BACK), (FLIGHT + 4) / (CATCH - BACK));
		} else if (tick >= TURN && tick < BACK && tick % 2 == 0) {
			Fx.cut(server, end.add(0, 1.4, 0), Element.SHADOW, 3, tick * 45);
		}
	}

	private void blade(ServerLevel server, Vec3 start, double d, double step) {
		Vec3 at = start.add(spot.scale(d));
		Fx.cut(server, at.add(0, 1.4, 0), Element.SHADOW, 3.2, tickInMove() * 50);
		Fx.burst(server, at.add(0, 1, 0), ModParticles.SPIRIT, 4, 0.4, 0.05);
		if (tickInMove() % 3 == 0) {
			Fx.sound(server, at, SoundEvents.PLAYER_ATTACK_SWEEP, 1.4f, 0.6f);
		}
		cleave(server, new Line(at, spot), step, BLADE, 1.4);
	}

	private void cleave(ServerLevel server, Line line, double length, double width, double factor) {
		for (LivingEntity e : along(line.from, line.way, length, width)) {
			if (struck.add(e) && harm(e, factor)) {
				Fx.hit(server, e.getBoundingBox().getCenter(), Element.SHADOW, 1.2);
			}
		}
	}

	private static void sign(ServerLevel server, Vec3 from, Vec3 way, double length, int ticks) {
		SkillFxEntity.spawn(server, SkillFxEntity.Kind.BEAM, from.add(0, 0.15, 0), way, SIGN, 0.14f, (float) length, ticks);
	}

	/** Tangan-tangannya muncul dari lantai di bawah sasaran: satu, satu lagi, lalu keduanya sekaligus. */
	private void grasp(ServerLevel server, int tick) {
		int last = GRASPS.length - 1;
		if (tick == 10) {
			reach(server, GRASP, GRASPS[0] - tick);
		}
		for (int i = 0; i <= last; i++) {
			if (tick != GRASPS[i]) {
				continue;
			}
			double radius = i == last ? CLAP : GRASP;
			blast(server, spot, radius, i == last ? 1.6 : 1.1, 0.5);
			// Lima jari yang mengatup di atas lingkarannya
			thorns(server, spot, radius * 0.8, i == last ? 10 : 5, 0.5f, i == last ? 4 : 3, stone, shine);
			Fx.sound(server, spot, SoundEvents.SCULK_CLICKING, 3, 0.4f);
			if (i < last) {
				reach(server, i + 1 == last ? CLAP : GRASP, GRASPS[i + 1] - tick);
			}
		}
	}

	private void reach(ServerLevel server, double radius, int ticks) {
		spot = targetSpot(6);
		warn(server, spot, radius, ticks, SIGN);
		Fx.shadow(server, spot, 16);
	}

	/** Lantai terbelah jadi delapan juring. Empat meledak, lalu empat sisanya: pindah satu juring di antaranya. */
	private void sectors(ServerLevel server, int tick) {
		if (tick == 8) {
			from = position();
			Vec3 way = forward();
			turn = Math.toDegrees(Math.atan2(way.z, way.x)) - 180.0 / SECTORS;
			outline(server, 0, PRESSES[0] - tick);
		}
		for (int half = 0; half < 2; half++) {
			if (tick != PRESSES[half]) {
				continue;
			}
			Fx.shake(server, from, 30, 0.5f, 10);
			playSound(SoundEvents.WARDEN_SONIC_BOOM, 2, 0.7f);
			for (int s = half; s < SECTORS; s += 2) {
				for (double d = 2.5; d < SECTOR_REACH; d += 2.2) {
					int count = Math.max(1, (int) (d * 0.35));
					for (int i = 0; i < count; i++) {
						stab(server, from.add(ray(s + (i + 0.5) / count).scale(d)), 0.45f, 2.2f, shine, stone);
					}
				}
			}
			for (LivingEntity e : victims(from, SECTOR_REACH)) {
				Vec3 to = e.position().subtract(from);
				double angle = Math.toDegrees(Math.atan2(to.z, to.x)) - turn;
				int sector = Math.floorMod((int) Math.floor(angle / (360.0 / SECTORS)), SECTORS);
				if (sector % 2 == half && Math.abs(to.y) < 3 && harm(e, 1.7)) {
					e.setDeltaMovement(e.getDeltaMovement().add(0, 0.5, 0));
					e.syncVelocity = true;
				}
			}
			if (half == 0) {
				outline(server, 1, PRESSES[1] - tick);
			}
		}
	}

	/** Arah batas juring ke sekian, boleh pecahan. */
	private Vec3 ray(double sector) {
		double a = Math.toRadians(turn + sector * 360 / SECTORS);
		return new Vec3(Math.cos(a), 0, Math.sin(a));
	}

	private void outline(ServerLevel server, int half, int ticks) {
		for (int s = half; s < SECTORS; s += 2) {
			sign(server, from, ray(s), SECTOR_REACH, ticks);
			sign(server, from, ray(s + 1), SECTOR_REACH, ticks);
			for (double d = 4; d < SECTOR_REACH; d *= 1.55) {
				warn(server, from.add(ray(s + 0.5).scale(d)), d * 0.36, ticks, SIGN);
			}
		}
	}

	/** Lima sosok mengepung sasaran dan menebas ke tengah. Yang asli berdiri di lingkaran terang; memukulnya membubarkan semuanya. */
	private void mirror(ServerLevel server, int tick) {
		if (tick == SPLIT) {
			struck.clear();
			lines.clear();
			before = getHealth();
			Vec3 center = targetSpot(6);
			Fx.shadow(server, position(), 40);
			double start = random.nextDouble() * Math.PI * 2;
			for (int i = 0; i < ECHOES; i++) {
				double a = start + Math.PI * 2 * i / ECHOES;
				Vec3 out = new Vec3(Math.cos(a), 0, Math.sin(a)), at = center.add(out.scale(CIRCLE));
				if (i == 0) {
					blink(server, at);
					at = position();
					face(center);
					out = at.subtract(center).multiply(1, 0, 1).normalize();
				} else {
					echo(server, at, out.scale(-1), reaping);
				}
				lines.add(new Line(at, out.scale(-1)));
				sign(server, at, out.scale(-1), REAP_LENGTH, REAP - SPLIT);
			}
			warn(server, position(), 1.6, REAP - SPLIT, TRUE);
			playSound(SoundEvents.ILLUSIONER_MIRROR_MOVE, 3, 0.5f);
		} else if (tick > SPLIT && tick < REAP && before - getHealth() > getMaxHealth() * UNMASK) {
			Fx.hit(server, position().add(0, 3, 0), element(), 2.5);
			playSound(SoundEvents.GLASS.breakSound().orElseThrow().value(), 3, 0.5f);
			scatter();
			stun();
		} else if (tick == REAP) {
			echoes.removeIf(e -> !e.isAlive());
			for (int i = 0; i < lines.size(); i++) {
				Line line = lines.get(i);
				// Gema yang sudah dipecahkan tidak ikut menebas
				if (i > 0 && echoes.stream().noneMatch(e -> e.position().distanceToSqr(line.from) < 1)) {
					continue;
				}
				for (double d = 2; d < REAP_LENGTH; d += 3.2) {
					Fx.cut(server, line.from.add(line.way.scale(d)).add(0, 1.4, 0), Element.SHADOW, 3, -30);
				}
				cleave(server, line, REAP_LENGTH, REAP_WIDTH, 1.9);
			}
			playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 3, 0.4f);
			Fx.shake(server, position(), 30, 0.5f, 10);
		} else if (tick == mirror.move().length() - 2) {
			scatter();
		}
	}

	/** Barisan gema berlari menyeberangi arena. Satu lajur dibiarkan kosong. */
	private void procession(ServerLevel server, int tick) {
		if (tick == CALL) {
			struck.clear();
			lines.clear();
			spot = forward();
			Vec3 side = spot.yRot((float) Math.PI / 2), start = targetSpot(8).subtract(spot.scale(MARCH_LENGTH / 2));
			int middle = LANES / 2, gap = middle + (random.nextBoolean() ? 1 : -1) * (1 + random.nextInt(middle));
			for (int i = 0; i < LANES; i++) {
				if (i != gap) {
					Vec3 at = start.add(side.scale((i - middle) * LANE));
					lines.add(new Line(at, spot));
					sign(server, at, spot, MARCH_LENGTH, MARCH - CALL);
					echo(server, at, spot, run);
				}
			}
			playSound(SoundEvents.ILLUSIONER_PREPARE_MIRROR, 3, 0.4f);
		} else if (tick >= MARCH && tick < ARRIVE) {
			double step = MARCH_LENGTH / (ARRIVE - MARCH), d = step * (tick - MARCH);
			for (FacelessShade e : echoes) {
				if (e.isAlive()) {
					cleave(server, new Line(e.position(), spot), step + 0.6, 0.8, 1.9);
				}
			}
			if (tick % 4 == 0) {
				Fx.sound(server, position().add(spot.scale(d)), SoundEvents.PHANTOM_SWOOP, 2, 0.5f);
			}
		} else if (tick == ARRIVE) {
			scatter();
		}
	}

	/** Gerakan gema yang berlari; damage-nya dihitung yang asli. */
	private void run(ServerLevel server, int tick) {
		if (tick >= MARCH - CALL && tick < ARRIVE - CALL) {
			Vec3 at = position().add(forward().scale(MARCH_LENGTH / (ARRIVE - MARCH)));
			setPos(at);
			Fx.shadow(server, at, 2);
		}
	}

	/** Koronanya membuka, lalu semua yang sedang menatapnya terluka. Berpaling cukup untuk selamat. Sesudahnya ia padam. */
	private void gaze(ServerLevel server, int tick) {
		Vec3 face = position().add(0, getBbHeight() * 0.85, 0);
		if (tick == OPENING) {
			for (Player p : server.players()) {
				if (p.distanceToSqr(this) < GAZE_RANGE * GAZE_RANGE) {
					p.sendOverlayMessage(Component.translatable("mineadd.hydra.gaze"));
				}
			}
			playSound(SoundEvents.WARDEN_SONIC_CHARGE, 4, 0.4f);
		} else if (tick > OPENING && tick < STARE && tick % 6 == 0) {
			Fx.burst(server, face, ModParticles.EYE, 4, 1.6, 0.02);
			Fx.ring(server, position().add(0, 0.2, 0), 2 + (tick - OPENING) * 0.2, 28, ModParticles.SPIRIT);
			Fx.sound(server, face, SoundEvents.WARDEN_HEARTBEAT, 4, 0.6f + tick * 0.01f);
		} else if (tick == STARE) {
			Fx.hit(server, face, element(), 5);
			Fx.shock(server, position(), element(), 16);
			Fx.shake(server, position(), GAZE_RANGE, 0.6f, 12);
			Fx.sound(server, position(), SoundEvents.WARDEN_SONIC_BOOM, 4, 0.6f);
			for (LivingEntity e : victims(position(), GAZE_RANGE)) {
				// Pendamping dan golem tidak tahu harus berpaling, jadi hanya pemain yang diuji
				if (e instanceof Player && meets(e, face) && harm(e, 2.6)) {
					e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 40), this);
				}
			}
		} else if (tick == DIM) {
			playSound(SoundEvents.BEACON_DEACTIVATE, 3, 0.5f);
		}
	}

	private boolean meets(LivingEntity e, Vec3 face) {
		return e.getLookAngle().dot(face.subtract(e.getEyePosition()).normalize()) > GAZE_COS && hasLineOfSight(e);
	}

	/** Satu gema di sini, menghadap way, menjalankan gerakan ini lalu hilang. */
	private void echo(ServerLevel server, Vec3 at, Vec3 way, Skill skill) {
		FacelessShade e = (FacelessShade) getType().create(server, net.minecraft.world.entity.EntitySpawnReason.EVENT);
		if (e == null) {
			return;
		}
		e.echo = true;
		e.noPhysics = true;
		e.setNoGravity(true);
		e.targetSelector.removeAllGoals(g -> true);
		e.goalSelector.removeAllGoals(g -> true);
		e.snapTo(at.x, at.y, at.z, 0, 0);
		e.face(at.add(way));
		server.addFreshEntity(e);
		e.start(skill == run ? e.run : e.reaping);
		echoes.add(e);
		Fx.shadow(server, at, 16);
	}

	private void scatter() {
		echoes.forEach(FacelessShade::pop);
		echoes.clear();
	}

	private void pop() {
		if (!isRemoved() && level() instanceof ServerLevel server) {
			Fx.shadow(server, position(), 24);
			Fx.burst(server, position().add(0, 2.4, 0), ModParticles.SPIRIT, 16, 0.8, 0.1);
			discard();
		}
	}

	public List<FacelessShade> echoes() {
		return echoes;
	}

	@Override
	public boolean isEcho() {
		return echo;
	}

	private void blink(ServerLevel server, Vec3 to) {
		if (server.noCollision(this, getBoundingBox().move(to.subtract(position())).deflate(0.1))) {
			teleportTo(to.x, to.y, to.z);
		}
	}

	@Override
	protected void customServerAiStep(ServerLevel level) {
		super.customServerAiStep(level);
		if (echo && !isActing()) {
			pop();
		} else if (!echo && !echoes.isEmpty() && (skill() == null || skill().phase() == 0)) {
			// Jurusnya terpotong, misalnya oleh raungan pergantian fase
			scatter();
		}
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
		if (!echo) {
			return super.hurtServer(level, source, amount);
		}
		playSound(SoundEvents.GLASS.breakSound().orElseThrow().value(), 1.6f, 0.8f);
		pop();
		return false;
	}

	@Override
	protected float weakness() {
		return skill() == gaze && actTick() >= DIM && actTick() < BRIGHT ? DIM_WEAKNESS : super.weakness();
	}

	/** Merembes naik dari genangan bayangan. */
	@Override
	protected void emerge(ServerLevel server, int tick) {
		if (tick < 36 && tick % 3 == 0) {
			Fx.shadow(server, position(), 14);
			Fx.ring(server, position().add(0, 0.1, 0), 4 - tick * 0.08, 24, ModParticles.SPIRIT);
		}
		if (tick == 2) {
			playSound(SoundEvents.SCULK_SHRIEKER_SHRIEK, 3, 0.4f);
		} else if (tick == 44) {
			Fx.sound(server, position(), SoundEvents.WARDEN_SONIC_BOOM, 3, 0.5f);
			Fx.shake(server, position(), 40, 0.6f, 20);
			Fx.shock(server, position(), element(), 12);
		}
	}

	@Override
	protected void enrage(ServerLevel server) {
		for (int r = 4; r <= 10; r += 3) {
			thorns(server, position(), r, r * 3, 0.4f, 2.8f, stone, shine);
		}
	}

	@Override
	public void remove(Entity.RemovalReason reason) {
		echoes.forEach(Entity::discard);
		super.remove(reason);
	}

	/** Tangannya melayang jauh dari kotaknya. */
	@Override
	public AABB getBoundingBoxForCulling() {
		return super.getBoundingBoxForCulling().inflate(3);
	}
}
