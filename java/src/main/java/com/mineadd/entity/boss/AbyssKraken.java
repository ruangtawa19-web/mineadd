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
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Gurita Palung, bos lantai 40: lambat, tapi delapan lengannya sampai ke mana-mana. Ia menarik mangsanya ke mulut, bukan
 * mengejarnya, dan di fase dua lengannya tumbuh dari lantai. Di dalam air ia melayang mengikuti ketinggian mangsanya, dan
 * semua jurusnya kena di sekitar ketinggian itu: selain menjauh, pemain bisa lolos dengan berenang ke atas atau ke bawah.
 * Angka tick mengikuti detik gerakan di java/models/abyss_kraken.py.
 */
public class AbyssKraken extends HydraBoss {
	private static final int SIGN = 0x46DCF4, INK = 0x1A0E17;
	private static final int SLAM = 26;
	private static final double SLAM_LENGTH = 15, SLAM_WIDTH = 1.5, SLAM_SPREAD = 28;
	private static final int SWEEP = 20, SWEEP_END = 32;
	private static final double SWEEP_REACH = 11, SWEEP_ANGLE = 100;
	private static final int GRAB = 28;
	private static final double GRAB_RADIUS = 2.6, GRAB_PULL = 0.16;
	private static final int[] SPITS = {20, 26, 32};
	private static final int INK_FLIGHT = 18;
	private static final double INK_RADIUS = 2.6;
	private static final int WHIRL = 20, WHIRL_END = 68, CLOSE = 76;
	private static final double WHIRL_REACH = 18, WHIRL_PULL = 0.055, CLOSE_RADIUS = 6.5;
	private static final int SINK = 20, SINK_END = 80, SPROUT = 16;
	private static final int CRUSH = 30, LIMP_END = 50;
	private static final double CRUSH_RADIUS = 7, WAVE_SPEED = 0.7, WAVE_REACH = 18;
	private static final float LIMP_WEAKNESS = 1.8f;

	/** Mulutnya setinggi ini dari kakinya: di air badannya diatur supaya mangsanya sejajar mulut. */
	private static final double MOUTH = 1.6;
	private static final double SWIM = 0.17, RISE = 0.15, TURN = 0.12;
	/** Setebal ini ke atas dan ke bawah serangan mendatarnya di dalam air. */
	private static final double DEPTH = 2.6;

	/** Lengan yang akan menembus lantai pada tick itu. */
	private record Burst(Vec3 at, int tick) {}

	private final BlockState flesh = ModBlocks.KRAKEN_FLESH.defaultBlockState(), shine = ModBlocks.TIDE_GLOW.defaultBlockState();
	private final Skill crush;
	private final List<Burst> bursts = new ArrayList<>();
	private final Set<LivingEntity> struck = new HashSet<>();
	private Vec3 spot = Vec3.ZERO;

	public AbyssKraken(EntityType<? extends AbyssKraken> type, Level level) {
		super(type, level, new Move(12, 26, 0, 5, 14), new Voice(SoundEvents.ELDER_GUARDIAN_AMBIENT, SoundEvents.ELDER_GUARDIAN_HURT, SoundEvents.ELDER_GUARDIAN_DEATH, 0.45f));
		skill("slam", 1, 8, 52, 3, 14, this::slam);
		skill("sweep", 1, 5, 48, 0, 10, true, true, this::sweep);
		skill("grab", 1, 10, 56, 5, 26, this::grab);
		skill("ink", 1, 8, 52, 5, 26, true, true, this::ink);
		skill("whirl", 2, 10, 100, 0, 18, true, true, this::whirl);
		skill("forest", 2, 8, 96, 0, 30, true, true, this::forest);
		crush = skill("crush", 1, 10, 60, 0, 14, true, true, this::crush);
	}

	@Override
	protected void registerGoals() {
		super.registerGoals();
		goalSelector.removeAllGoals(goal -> goal instanceof FloatGoal);
	}

	private boolean swims() {
		return isInWater();
	}

	@Override
	public boolean isPushedByFluid() {
		return false;
	}

	@Override
	public boolean isNoGravity() {
		return super.isNoGravity() || swims();
	}

	/** Berenangnya diatur sendiri, bukan dilompatkan seperti monster darat yang tercebur. */
	@Override
	protected void jumpInLiquid(TagKey<Fluid> fluid) {}

	@Override
	protected String stance(boolean moving) {
		return swims() ? moving ? "swim" : "hover" : super.stance(moving);
	}

	@Override
	protected void customServerAiStep(ServerLevel level) {
		super.customServerAiStep(level);
		if (swims() && !isDeadOrDying()) {
			getNavigation().stop();
			setDeltaMovement(getDeltaMovement().lerp(course(), TURN));
		}
	}

	/** Arah berenang sekarang. Selama menyerang ia hanya menyamakan ketinggian, sampai arah serangannya terkunci. */
	private Vec3 course() {
		LivingEntity target = getTarget();
		if (guarded() || target != null && current() != null && tickInMove() >= current().hit() - 8) {
			return Vec3.ZERO;
		}
		if (target == null || !mayChase(target)) {
			Vec3 to = home() == null ? Vec3.ZERO : home().add(0, 5, 0).subtract(position());
			return to.length() < 1 ? Vec3.ZERO : to.normalize().scale(SWIM * 0.6);
		}
		Vec3 to = target.position().subtract(position());
		double up = Math.clamp((to.y - MOUTH) * 0.1, -RISE, RISE);
		boolean near = current() != null || gap(target) < attack.max() * 0.7;
		return near ? new Vec3(0, up, 0) : to.multiply(1, 0, 1).normalize().scale(SWIM).add(0, up, 0);
	}

	@Override
	public void travel(Vec3 input) {
		if (!swims() || !isControlledByLocalInstance()) {
			super.travel(input);
			return;
		}
		if (isDeadOrDying()) {
			setDeltaMovement(0, -0.07, 0); // tenggelam ke dasar
		}
		move(MoverType.SELF, getDeltaMovement());
		calculateEntityAnimation(true);
	}

	@Override
	protected boolean isLevel(LivingEntity target) {
		return swims() ? off(target) < DEPTH : super.isLevel(target);
	}

	/** Yang menyerang dari badannya sendiri menunggu sampai ketinggiannya sejajar. */
	@Override
	protected boolean ready(Skill skill, LivingEntity target) {
		return !swims() || switch (skill.name()) {
			case "slam", "sweep", "crush" -> off(target) < DEPTH;
			case "whirl" -> off(target) < 8;
			default -> true;
		};
	}

	/** Beda tinggi antara sasaran dan mulutnya. */
	private double off(LivingEntity e) {
		return Math.abs(e.getY() - getY() - MOUTH);
	}

	/** Titik di ketinggian serangan mendatarnya. */
	private Vec3 plane() {
		return swims() ? position().add(0, MOUTH, 0) : position();
	}

	@Override
	protected Vec3 targetSpot(double otherwise) {
		return swims() ? getTarget() == null ? plane().add(forward().scale(otherwise)) : getTarget().position() : super.targetSpot(otherwise);
	}

	/** Di darat bongkahan batu, di air gelembung dan pasir yang teraduk. */
	private void churn(ServerLevel server, Vec3 at, int count, double spread) {
		if (swims()) {
			Fx.burst(server, at.add(0, 0.4, 0), ModParticles.FLAKE, count, spread, 0.12);
		} else {
			Fx.debris(server, at, count, spread);
		}
	}

	@Override
	protected Element element() {
		return Element.FROST;
	}

	@Override
	protected void attack(ServerLevel server, int tick) {
		if (tick == attack.hit()) {
			playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 3, 0.4f);
			Fx.hit(server, ahead(5).add(0, 1, 0), Element.STEEL, 1.2);
			churn(server, ahead(5), 16, 1);
			strike(server, attack.max() + 1.5, 0.5, 1, Element.STEEL);
		}
	}

	/** Tiga lengan menghantam tiga jalur sekaligus. */
	private void slam(ServerLevel server, int tick) {
		if (tick == 8) {
			clear();
			spot = forward();
			for (int i = -1; i <= 1; i++) {
				for (double d = 3; d <= SLAM_LENGTH; d += 3) {
					warn(server, plane().add(lane(i).scale(d)), SLAM_WIDTH, SLAM - 8, SIGN);
				}
			}
			playSound(SoundEvents.ELDER_GUARDIAN_AMBIENT, 3, 0.5f);
		} else if (tick == SLAM) {
			playSound(SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 3, 0.4f);
			Fx.shake(server, position(), 34, 0.6f, 12);
			for (int i = -1; i <= 1; i++) {
				Vec3 way = lane(i);
				for (double d = 3; d <= SLAM_LENGTH; d += 2) {
					churn(server, plane().add(way.scale(d)), 12, 0.8);
				}
				Fx.boom(server, plane().add(way.scale(SLAM_LENGTH)), 1);
				for (LivingEntity e : along(plane(), way, SLAM_LENGTH + 1, SLAM_WIDTH)) {
					if (struck.add(e) && harm(e, 1.7)) {
						push(e, position(), 0.8);
					}
				}
			}
		}
	}

	private Vec3 lane(int i) {
		return spot.yRot((float) Math.toRadians(i * SLAM_SPREAD));
	}

	/** Dua lengan depan menyapu dari kirinya ke kanannya: mundur, atau lompati. Di air: berenang ke atas atau ke bawahnya. */
	private void sweep(ServerLevel server, int tick) {
		if (tick == 5) {
			clear();
			spot = forward();
			warn(server, plane(), SWEEP_REACH, SWEEP - 5, SIGN);
			playSound(SoundEvents.ELDER_GUARDIAN_FLOP, 3, 0.4f);
		}
		if (tick < SWEEP || tick > SWEEP_END) {
			return;
		}
		Vec3 way = spot.yRot((float) Math.toRadians(SWEEP_ANGLE - 2 * SWEEP_ANGLE * (tick - SWEEP) / (SWEEP_END - SWEEP)));
		for (double d = 4; d <= SWEEP_REACH; d += 3) {
			churn(server, plane().add(way.scale(d)), 6, 0.6);
		}
		if (tick % 4 == 0) {
			playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 3, 0.3f);
		}
		for (LivingEntity e : along(plane(), way, SWEEP_REACH, 2)) {
			if ((swims() ? off(e) < 2 : e.getY() < getY() + 0.9) && struck.add(e) && harm(e, 1.4)) {
				push(e, position(), 1.8);
			}
		}
	}

	/** Satu lengan menembus lantai di bawah sasaran dan melemparnya ke arah mulut. */
	private void grab(ServerLevel server, int tick) {
		if (tick == 10) {
			spot = targetSpot(8);
			warn(server, spot, GRAB_RADIUS, GRAB - 10, SIGN);
			playSound(SoundEvents.WARDEN_DIG, 2, 0.5f);
		} else if (tick > 10 && tick < GRAB && tick % 3 == 0) {
			churn(server, spot, 10, 0.9);
			Fx.sound(server, spot, SoundEvents.DEEPSLATE.breakSound().orElseThrow().value(), 1.6f, 0.5f);
		} else if (tick == GRAB) {
			Fx.boom(server, spot, 1);
			Fx.debris(server, spot, 40, 1.2);
			sprout(server, spot, 5);
			for (LivingEntity e : victims(spot, GRAB_RADIUS)) {
				if (harm(e, 1.5)) {
					Vec3 pull = plane().subtract(e.position()).scale(GRAB_PULL);
					e.setDeltaMovement(pull.x, swims() ? pull.y : 0.5, pull.z);
					e.syncVelocity = true;
				}
			}
		}
	}

	/** Tiga gumpalan tinta. Yang kena sulit melihat beberapa detik. */
	private void ink(ServerLevel server, int tick) {
		for (int i = 0; i < SPITS.length; i++) {
			if (tick == SPITS[i]) {
				double a = random.nextDouble() * Math.PI * 2, d = i == 0 ? 0 : 3 + random.nextDouble() * 2;
				Vec3 at = targetSpot(8).add(Math.cos(a) * d, 0, Math.sin(a) * d);
				warn(server, at, INK_RADIUS, INK_FLIGHT, SIGN);
				playSound(SoundEvents.SQUID_SQUIRT, 3, 0.4f);
				lob(at, position().add(forward().scale(2.6)).add(0, 3, 0), INK, 1.1f, INK_FLIGHT, ModParticles.FLAKE, to -> splash(server, to));
			}
		}
	}

	private void splash(ServerLevel server, Vec3 at) {
		Fx.shock(server, at, Element.ARCANE, INK_RADIUS);
		Fx.sound(server, at, SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 1.6f, 0.5f);
		for (LivingEntity e : victims(at, INK_RADIUS)) {
			if (harm(e, 0.8)) {
				e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 60), this);
			}
		}
	}

	/** Pusaran menarik semua ke mulutnya; lari melawan arusnya sebelum lengannya menutup. */
	private void whirl(ServerLevel server, int tick) {
		if (tick == 10) {
			clear();
			warn(server, plane(), CLOSE_RADIUS, CLOSE - 10, SIGN);
			playSound(SoundEvents.ELDER_GUARDIAN_CURSE, 2, 0.5f);
		}
		if (tick >= WHIRL && tick < WHIRL_END) {
			if (tick % 3 == 0) {
				double r = WHIRL_REACH * (1 - (tick - WHIRL) % 24 / 24.0);
				Fx.ring(server, plane().add(0, 0.4, 0), Math.max(3, r), 36, ModParticles.FLAKE);
			}
			if (tick % 8 == 0) {
				playSound(SoundEvents.PLAYER_SPLASH, 3, 0.5f);
			}
			for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, AABB.ofSize(plane(), WHIRL_REACH * 2, swims() ? 20 : 5, WHIRL_REACH * 2), this::isVictim)) {
				Vec3 in = plane().subtract(e.position()).multiply(1, swims() ? 1 : 0, 1);
				if (in.length() > WHIRL_REACH) {
					continue;
				}
				if (in.length() > 3 && !(e instanceof Player)) {
					e.move(MoverType.SELF, in.normalize().scale(WHIRL_PULL * 2));
				} else if (in.length() > 3) {
					e.setDeltaMovement(e.getDeltaMovement().add(in.normalize().scale(WHIRL_PULL)));
					e.syncVelocity = true;
				}
			}
		} else if (tick == CLOSE) {
			blast(server, plane(), CLOSE_RADIUS, 2, 0.8);
			Fx.boom(server, position(), 2);
			Fx.shake(server, position(), 36, 0.8f, 14);
		}
	}

	/** Lengan bermunculan dari lantai: satu mengejar sasaran, sisanya acak di sekelilingnya. */
	private void forest(ServerLevel server, int tick) {
		if (tick == 8) {
			clear();
		} else if (tick == SINK) {
			Fx.shake(server, position(), 36, 0.4f, SINK_END - SINK);
			playSound(SoundEvents.WARDEN_DIG, 4, 0.5f);
		}
		if (tick >= SINK && tick < SINK_END) {
			if ((tick - SINK) % 9 == 0) {
				plant(server, targetSpot(8), tick);
			}
			if (tick % 3 == 0) {
				double a = random.nextDouble() * Math.PI * 2, d = 3.5 + random.nextDouble() * 8;
				plant(server, targetSpot(8).add(Math.cos(a) * d, swims() ? random.nextDouble() * 6 - 3 : 0, Math.sin(a) * d), tick);
			}
		}
		for (Burst b : bursts) {
			if (b.tick == tick) {
				blast(server, b.at, 1.9, 0.6, 0.6);
				sprout(server, b.at, 4);
			}
		}
	}

	private void plant(ServerLevel server, Vec3 at, int tick) {
		bursts.add(new Burst(at, tick + SPROUT));
		warn(server, at, 1.9, SPROUT, SIGN);
	}

	/** Lengan yang menyembul: ruas besar ke kecil, ujungnya bercahaya. Di air ia tetap tumbuh dari dasar laut, setinggi apa pun sasarannya. */
	private void sprout(ServerLevel server, Vec3 at, float height) {
		float wide = 1;
		if (swims()) {
			Vec3 bed = server.clip(new ClipContext(at.add(0, 0.5, 0), at.add(0, -70, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getLocation();
			height = height * 0.5f + (float) (at.y - bed.y);
			wide = 1 + height / 16;
			at = bed;
		}
		SkillFxEntity.thorn(server, flesh, at, 1.1f * wide, height * 0.6f, 16);
		SkillFxEntity.thorn(server, flesh, at, 0.7f * wide, height, 16);
		SkillFxEntity.thorn(server, shine, at, 0.3f * wide, height * 1.2f, 16);
	}

	/** Mengangkat seluruh badannya lalu jatuh. Gelombangnya rendah: lompat, atau di air berenang naik turun. */
	private void crush(ServerLevel server, int tick) {
		if (tick == 10) {
			clear();
			warn(server, plane(), CRUSH_RADIUS, CRUSH - 10, SIGN);
			playSound(SoundEvents.ELDER_GUARDIAN_AMBIENT, 3, 0.4f);
		} else if (tick == CRUSH) {
			blast(server, plane(), CRUSH_RADIUS, 1.8, 0.7);
			struck.addAll(victims(plane(), CRUSH_RADIUS));
			Fx.boom(server, position(), 2);
			Fx.shake(server, position(), 40, 0.8f, 16);
		}
		double r = CRUSH_RADIUS + (tick - CRUSH) * WAVE_SPEED;
		if (tick <= CRUSH || r > WAVE_REACH) {
			return;
		}
		if (tick % 3 == 0) {
			int count = (int) (r * 2.6);
			for (int k = 0; k < count; k++) {
				double a = Math.PI * 2 * k / count;
				SkillFxEntity.thorn(server, shine, plane().add(Math.cos(a) * r, 0, Math.sin(a) * r), 0.4f, 0.9f, 7);
			}
		}
		for (LivingEntity e : victims(plane(), r + 1)) {
			double d = e.position().subtract(position()).horizontalDistance();
			if (Math.abs(d - r) < 0.8 && (swims() ? off(e) < 1.6 : e.getY() < getY() + 0.6) && struck.add(e) && harm(e, 1)) {
				push(e, position(), 0.8);
			}
		}
	}

	private void clear() {
		bursts.clear();
		struck.clear();
	}

	/** Sesudah menjatuhkan badannya, mantelnya terbuka sebentar. */
	@Override
	protected float weakness() {
		return skill() == crush && actTick() > CRUSH && actTick() < LIMP_END ? LIMP_WEAKNESS : super.weakness();
	}

	@Override
	protected void enrage(ServerLevel server) {
		for (int i = 0; i < 8; i++) {
			double a = Math.PI * i / 4;
			sprout(server, position().add(Math.cos(a) * 8, 0, Math.sin(a) * 8), 6);
		}
	}

	/** Lengannya jauh lebih panjang dari kotaknya. */
	@Override
	public AABB getBoundingBoxForCulling() {
		return super.getBoundingBoxForCulling().inflate(12, 8, 12);
	}
}
