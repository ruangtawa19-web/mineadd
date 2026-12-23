package com.mineadd.studio.skill;

import com.mineadd.entity.CompanionEntity;
import com.mineadd.entity.SkillFxEntity;
import com.mineadd.showcase.Fx;
import com.mineadd.showcase.Showcase;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Satu skill yang sedang berjalan, dari merapal sampai efeknya habis. Semua hitungannya di server. */
public final class SkillCast {
	private static final Map<ServerLevel, List<SkillCast>> RUNNING = new WeakHashMap<>();
	/** Arah dikunci sekian tick sebelum lepas, supaya sinar dan semburan masih bisa dihindari. */
	private static final int AIM_LOCK = 6;
	private static final int CONE_TICKS = 10;
	private static final int DASH_TICKS = 8;
	private static final int METEOR_FALL = 14;
	private static final double METEOR_RADIUS = 2;
	private static final int TRAP_ARM_TICKS = 15;
	private static final double PROJECTILE_SPEED = 0.9;
	/** Batas makhluk sejenis di sekitar pemanggil, supaya HP dan server tidak kewalahan. */
	private static final int SUMMON_LIMIT = 12;

	private final ServerLevel level;
	private final LivingEntity caster;
	private final StudioSkill skill;
	private final List<Shot> shots = new ArrayList<>();
	private final Set<Entity> alreadyHit = new HashSet<>();
	private LivingEntity target;
	private Vec3 direction;
	/** Titik di tanah untuk skill area. */
	private Vec3 ground;
	/** Dihitung sejak mulai merapal. */
	private int tick;
	private boolean finished;

	private static final class Shot {
		private Vec3 at;
		private final Vec3 step;
		private final SkillFxEntity fx;
		private double left;

		private Shot(Vec3 at, Vec3 step, SkillFxEntity fx, double left) {
			this.at = at;
			this.step = step;
			this.fx = fx;
			this.left = left;
		}
	}

	private SkillCast(ServerLevel level, LivingEntity caster, StudioSkill skill, LivingEntity target) {
		this.level = level;
		this.caster = caster;
		this.skill = skill;
		this.target = target;
	}

	public static void register() {
		ServerTickEvents.END_WORLD_TICK.register(SkillCast::tickAll);
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> RUNNING.clear());
	}

	/** @param target sasaran untuk mob; null untuk pemain, yang membidik dengan pandangannya */
	public static void start(ServerLevel level, LivingEntity caster, StudioSkill skill, LivingEntity target) {
		SkillCast cast = new SkillCast(level, caster, skill, target);
		cast.aim();
		cast.ground = cast.findGround();
		cast.telegraph();
		RUNNING.computeIfAbsent(level, l -> new ArrayList<>()).add(cast);
	}

	private static void tickAll(ServerLevel level) {
		List<SkillCast> running = RUNNING.get(level);
		// Adegan ultimate membekukan pemain, jadi skill ikut berhenti sementara.
		if (running == null || running.isEmpty() || Showcase.isRunning(level)) {
			return;
		}
		// Disalin karena serangan bisa memicu skill lain.
		for (SkillCast cast : List.copyOf(running)) {
			cast.step();
		}
		running.removeIf(cast -> cast.finished);
	}

	private void step() {
		boolean gone = !caster.isAlive() || caster.level() != level;
		int after = tick - skill.castTicks();
		if (gone && after <= 0) {
			end();
			return;
		}
		if (after < 0) {
			if (after < -AIM_LOCK || target == null) {
				aim();
			}
			charge();
		} else {
			if (after == 0) {
				release();
			}
			update(after, gone);
		}
		tick++;
	}

	private void end() {
		finished = true;
		shots.forEach(s -> s.fx.discard());
		shots.clear();
	}

	// ---------- membidik ----------

	private Vec3 hand() {
		return caster.getEyePosition().add(direction.scale(caster.getBbWidth() / 2 + 0.4)).add(0, -0.25, 0);
	}

	private void aim() {
		if (target != null && target.isAlive()) {
			Vec3 to = target.getBoundingBox().getCenter().subtract(caster.getEyePosition());
			direction = to.lengthSqr() < 1e-4 ? caster.getLookAngle() : to.normalize();
		} else {
			direction = caster.getLookAngle();
		}
	}

	private Vec3 findGround() {
		if (!skill.kind().aimsAtGround()) {
			return caster.position();
		}
		Vec3 at;
		if (target != null) {
			at = target.position();
			Vec3 flat = at.subtract(caster.position());
			if (skill.kind() == StudioSkill.Kind.WALL) {
				// Dinding muncul di antara keduanya.
				at = caster.position().add(flat.scale(Math.min(1, 3 / Math.max(0.1, flat.length()))));
			}
		} else {
			Vec3 eye = caster.getEyePosition();
			at = level.clip(new ClipContext(eye, eye.add(direction.scale(skill.range())), ClipContext.Block.COLLIDER,
					ClipContext.Fluid.NONE, caster)).getLocation().subtract(direction.scale(0.1));
		}
		return floor(at);
	}

	/** Lantai di bawah titik ini, paling jauh 12 blok. */
	private Vec3 floor(Vec3 at) {
		HitResult down = level.clip(new ClipContext(at.add(0, 0.6, 0), at.add(0, -12, 0), ClipContext.Block.COLLIDER,
				ClipContext.Fluid.NONE, caster));
		return down.getType() == HitResult.Type.MISS ? at : down.getLocation();
	}

	/** Tanda bahaya sebelum serangan keluar. */
	private void telegraph() {
		int life = skill.castTicks() + 8;
		if (skill.castTicks() == 0) {
			return;
		}
		switch (skill.kind()) {
			case AREA, RAIN, TRAP -> circle(ground, skill.radius(), life);
			case NOVA -> circle(caster.position(), skill.radius(), life);
			default -> circle(caster.position(), Math.max(0.9, caster.getBbWidth() * 0.8), life);
		}
		sound(caster.position(), SoundEvents.EVOKER_PREPARE_ATTACK, 0.7f, 1.4f);
	}

	private void circle(Vec3 at, double radius, int life) {
		SkillFxEntity.spawn(level, SkillFxEntity.Kind.CIRCLE, at.add(0, 0.06, 0), skill.color(), (float) radius, 0, life);
	}

	private void charge() {
		RandomSource random = caster.getRandom();
		double r = caster.getBbWidth() / 2 + 0.5;
		double a = random.nextDouble() * Math.PI * 2;
		Vec3 p = caster.position().add(Math.cos(a) * r, 0.1, Math.sin(a) * r);
		level.sendParticles(skill.particle(1, -0.25f), p.x, p.y, p.z, 1, 0, 0, 0, 0);
	}

	// ---------- serangan ----------

	private void release() {
		if (!skill.kind().aimsAtGround() && target == null) {
			aim();
		}
		sound(caster.position(), SoundEvents.EVOKER_CAST_SPELL, 1, 1.1f);
		switch (skill.kind()) {
			case PROJECTILE -> shoot();
			case BEAM -> beam();
			case NOVA -> explode(caster.position(), skill.radius(), true);
			case CHAIN -> chain();
			case DASH -> dash();
			case BUFF -> buff();
			case SUMMON -> summon();
			case WALL -> raiseWall();
			case CONE, AREA, RAIN, TRAP -> { }
		}
	}

	/** @param after tick sejak dilepas, mulai dari 0 */
	private void update(int after, boolean gone) {
		int duration = (int) (skill.seconds() * 20);
		switch (skill.kind()) {
			case PROJECTILE -> {
				shots.removeIf(this::moveShot);
				if (shots.isEmpty()) {
					end();
				}
			}
			case CONE -> {
				if (gone || after >= CONE_TICKS) {
					end();
				} else {
					cone();
				}
			}
			case AREA -> {
				if (after >= duration) {
					end();
				} else {
					area(after);
				}
			}
			case RAIN -> rain(after);
			case WALL -> {
				if (after >= duration) {
					end();
				} else {
					wall(after);
				}
			}
			case TRAP -> trap(after, duration);
			case DASH -> {
				if (gone || after >= DASH_TICKS) {
					end();
				} else {
					burst(caster.position().add(0, caster.getBbHeight() / 2, 0), 8, 0.3, 0.02);
					foes(caster.position().add(0, 0.8, 0), Math.max(1.4, skill.radius())).forEach(this::hitOnce);
				}
			}
			case BEAM, NOVA, CHAIN, BUFF, SUMMON -> end();
		}
	}

	private void shoot() {
		Vec3 from = hand();
		float size = (float) Math.clamp(0.25 + skill.radius() * 0.1, 0.3, 1.2);
		int life = (int) (skill.range() / PROJECTILE_SPEED) + 5;
		for (int i = 0; i < skill.count(); i++) {
			// Peluru lebih dari satu menyebar seperti kipas, 10 derajat tiap peluru.
			Vec3 dir = direction.yRot((float) Math.toRadians((i - (skill.count() - 1) / 2.0) * 10));
			SkillFxEntity fx = SkillFxEntity.spawn(level, SkillFxEntity.Kind.ORB, from, skill.color(), size, 0, life);
			shots.add(new Shot(from, dir.scale(PROJECTILE_SPEED), fx, skill.range()));
		}
	}

	/** @return true kalau pelurunya sudah selesai */
	private boolean moveShot(Shot shot) {
		Vec3 next = shot.at.add(shot.step);
		HitResult wall = level.clip(new ClipContext(shot.at, next, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, caster));
		boolean blocked = wall.getType() != HitResult.Type.MISS;
		if (blocked) {
			next = wall.getLocation();
		}
		Vec3 from = shot.at;
		Vec3 to = next;
		LivingEntity hit = foesIn(new AABB(from, to).inflate(0.8)).stream()
				.filter(e -> crosses(e, from, to, 0.35)).min(Comparator.comparingDouble(e -> e.distanceToSqr(from))).orElse(null);
		shot.at = next;
		shot.left -= shot.step.length();
		shot.fx.setPos(next);
		level.sendParticles(skill.particle(1, 0), next.x, next.y, next.z, 3, 0.1, 0.1, 0.1, 0.01);
		level.sendParticles(skill.particle2(0.7f, 0), next.x, next.y, next.z, 1, 0.1, 0.1, 0.1, 0.01);
		if (hit == null && !blocked && shot.left > 0) {
			return false;
		}
		shot.fx.discard();
		if (hit != null) {
			hit(hit, shot.at, 1);
			alreadyHit.add(hit);
		}
		if (hit != null || blocked) {
			explode(next.subtract(shot.step.normalize().scale(0.2)), skill.radius(), false);
		}
		return true;
	}

	private void beam() {
		Vec3 from = hand();
		Vec3 end = level.clip(new ClipContext(from, from.add(direction.scale(skill.range())), ClipContext.Block.COLLIDER,
				ClipContext.Fluid.NONE, caster)).getLocation();
		double wide = Math.min(2, skill.radius() * 0.5);
		SkillFxEntity.spawn(level, SkillFxEntity.Kind.BEAM, from, direction, skill.color(), (float) Math.max(0.12, wide * 0.5),
				(float) from.distanceTo(end), 9);
		for (LivingEntity e : foesIn(new AABB(from, end).inflate(wide + 1))) {
			if (crosses(e, from, end, wide)) {
				hit(e, from, 1);
			}
		}
		burst(end, 16, 0.2, 0.15);
	}

	private void cone() {
		RandomSource random = caster.getRandom();
		Vec3 from = hand();
		double spread = Math.atan2(skill.radius(), skill.range());
		for (int i = 0; i < 14; i++) {
			Vec3 dir = direction.xRot((float) ((random.nextDouble() - 0.5) * spread * 1.6))
					.yRot((float) ((random.nextDouble() - 0.5) * spread * 2));
			double speed = skill.range() * (0.09 + random.nextDouble() * 0.05);
			level.sendParticles(i % 3 == 0 ? skill.particle2(1.6f, 0) : skill.particle(1.8f, 0), from.x, from.y, from.z, 0,
					dir.x * speed, dir.y * speed, dir.z * speed, 1);
		}
		for (LivingEntity e : foes(from, skill.range())) {
			Vec3 to = e.getBoundingBox().getCenter().subtract(from);
			double reach = e.getBbWidth() / 2 / Math.max(0.5, to.length());
			if (to.length() < 1 || Math.acos(Math.clamp(to.normalize().dot(direction), -1, 1)) < spread + reach) {
				hitOnce(e);
			}
		}
	}

	private void area(int after) {
		double r = skill.radius();
		RandomSource random = caster.getRandom();
		if (after % 20 == 0) {
			circle(ground, r, 26);
		}
		for (int i = 0; i < Math.min(12, 2 + r); i++) {
			double a = random.nextDouble() * Math.PI * 2;
			double d = Math.sqrt(random.nextDouble()) * r;
			level.sendParticles(i % 3 == 0 ? skill.particle2(1.2f, -0.2f) : skill.particle(1.2f, -0.2f),
					ground.x + Math.cos(a) * d, ground.y + 0.1, ground.z + Math.sin(a) * d, 1, 0, 0, 0, 0.02);
		}
		if (after % 20 == 10) {
			foes(ground.add(0, 1, 0), r).forEach(e -> hit(e, ground, 1));
		}
	}

	private void rain(int after) {
		int gap = 4;
		int n = after / gap;
		if (after % gap == 0 && n < skill.count()) {
			RandomSource random = caster.getRandom();
			double a = random.nextDouble() * Math.PI * 2;
			// Yang pertama selalu tepat di titik bidik.
			double d = n == 0 ? 0 : Math.sqrt(random.nextDouble()) * skill.radius();
			Vec3 at = floor(ground.add(Math.cos(a) * d, 2, Math.sin(a) * d));
			circle(at, METEOR_RADIUS * 0.8, METEOR_FALL + 4);
			SkillFxEntity fx = SkillFxEntity.spawn(level, SkillFxEntity.Kind.METEOR, at, skill.color(), 0.7f, 14, METEOR_FALL);
			shots.add(new Shot(at, Vec3.ZERO, fx, METEOR_FALL));
		}
		shots.removeIf(shot -> {
			if (--shot.left > 0) {
				return false;
			}
			shot.fx.discard();
			explode(shot.at, METEOR_RADIUS, false);
			return true;
		});
		alreadyHit.clear();
		if (shots.isEmpty() && n >= skill.count()) {
			end();
		}
	}

	private List<Vec3> wallPoints() {
		Vec3 side = new Vec3(-direction.z, 0, direction.x);
		side = side.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : side.normalize();
		List<Vec3> out = new ArrayList<>();
		for (double d = -skill.radius(); d <= skill.radius(); d += 1) {
			out.add(ground.add(side.scale(d)));
		}
		return out;
	}

	private void raiseWall() {
		for (Vec3 p : wallPoints()) {
			SkillFxEntity.spawn(level, SkillFxEntity.Kind.PILLAR, floor(p.add(0, 1, 0)), skill.color(), 0.5f, 3,
					(int) (skill.seconds() * 20));
		}
	}

	private void wall(int after) {
		if (after % 10 != 0) {
			return;
		}
		Set<LivingEntity> touched = new HashSet<>();
		for (Vec3 p : wallPoints()) {
			level.sendParticles(skill.particle2(1, -0.1f), p.x, p.y + 1.5, p.z, 2, 0.3, 1, 0.3, 0);
			touched.addAll(foesIn(new AABB(p.x - 0.8, p.y - 0.5, p.z - 0.8, p.x + 0.8, p.y + 3, p.z + 0.8)));
		}
		touched.forEach(e -> hit(e, ground, 0.5f));
	}

	private void trap(int after, int duration) {
		if (after % 20 == 0) {
			circle(ground, 1, 24);
		}
		if (after < TRAP_ARM_TICKS) {
			return;
		}
		if (!foes(ground.add(0, 0.5, 0), 1.2).isEmpty()) {
			explode(ground, skill.radius(), false);
			end();
		} else if (after >= duration) {
			end();
		}
	}

	private void chain() {
		Vec3 from = hand();
		Set<LivingEntity> done = new HashSet<>();
		LivingEntity next = target != null && target.isAlive() && target.distanceTo(caster) <= skill.range() + 2 ? target
				: foes(caster.getEyePosition(), skill.range()).stream()
						.filter(e -> looksAt(e, 0.9) && caster.hasLineOfSight(e))
						.min(Comparator.comparingDouble(e -> e.distanceToSqr(caster))).orElse(null);
		float power = 1;
		for (int i = 0; i < skill.count() && next != null; i++) {
			Vec3 to = next.getBoundingBox().getCenter();
			zigzag(from, to);
			hit(next, from, power);
			done.add(next);
			power *= 0.85f;
			from = to;
			Vec3 at = to;
			next = foes(at, skill.radius()).stream().filter(e -> !done.contains(e))
					.min(Comparator.comparingDouble(e -> e.distanceToSqr(at))).orElse(null);
		}
		if (done.isEmpty()) {
			zigzag(from, from.add(direction.scale(Math.min(6, skill.range()))));
		}
	}

	/** Kilat patah-patah dari beberapa balok. */
	private void zigzag(Vec3 from, Vec3 to) {
		RandomSource random = caster.getRandom();
		int parts = Math.max(2, (int) (from.distanceTo(to) / 1.6));
		Vec3 last = from;
		for (int i = 1; i <= parts; i++) {
			Vec3 p = from.lerp(to, (double) i / parts);
			if (i < parts) {
				p = p.offsetRandom(random, 0.9f);
			}
			SkillFxEntity.spawn(level, SkillFxEntity.Kind.BEAM, last, p.subtract(last), skill.color(), 0.07f,
					(float) last.distanceTo(p), 7);
			last = p;
		}
	}

	private void dash() {
		Vec3 flat = new Vec3(direction.x, 0, direction.z);
		flat = flat.lengthSqr() < 1e-4 ? direction : flat.normalize();
		// Gesekan udara menghabiskan kira-kira 9% kecepatan per tick.
		double speed = Math.min(3.5, skill.range() * 0.16);
		caster.setDeltaMovement(flat.scale(speed).add(0, 0.25, 0));
		caster.hurtMarked = true;
		caster.fallDistance = 0;
	}

	private void buff() {
		List<LivingEntity> friends = new ArrayList<>(level.getEntitiesOfClass(LivingEntity.class,
				caster.getBoundingBox().inflate(skill.radius()), e -> e != caster && isFriend(e)));
		friends.add(caster);
		for (LivingEntity e : friends) {
			if (skill.heal() > 0) {
				e.heal(skill.heal());
			}
			if (skill.effect() != null) {
				e.addEffect(skill.newEffect(), caster);
			}
			circle(e.position(), e.getBbWidth() * 0.5 + 0.7, 24);
			level.sendParticles(skill.particle(1.3f, -0.4f), e.getX(), e.getY() + 0.3, e.getZ(), 18,
					e.getBbWidth() * 0.5, 0.3, e.getBbWidth() * 0.5, 0.02);
		}
	}

	private void summon() {
		EntityType<?> type = skill.summonType();
		if (type == null) {
			return;
		}
		int free = SUMMON_LIMIT - level.getEntitiesOfClass(LivingEntity.class, caster.getBoundingBox().inflate(32),
				e -> e.getType() == type).size();
		RandomSource random = caster.getRandom();
		for (int i = 0; i < Math.min(free, skill.count()); i++) {
			double a = Math.PI * 2 * i / skill.count() + random.nextDouble();
			double r = caster.getBbWidth() / 2 + 1.5;
			Vec3 at = floor(caster.position().add(Math.cos(a) * r, 1, Math.sin(a) * r));
			if (!level.noCollision(type.getSpawnAABB(at.x, at.y, at.z))) {
				at = caster.position();
			}
			if (!(type.create(level) instanceof Mob mob)) {
				return;
			}
			mob.moveTo(at.x, at.y, at.z, random.nextFloat() * 360, 0);
			mob.finalizeSpawn(level, level.getCurrentDifficultyAt(BlockPos.containing(at)), MobSpawnType.MOB_SUMMONED, null);
			mob.setTarget(target);
			level.addFreshEntity(mob);
			circle(at, 1, 20);
			burst(at.add(0, 0.8, 0), 14, 0.3, 0.08);
		}
	}

	// ---------- kena ----------

	private void explode(Vec3 at, double radius, boolean big) {
		SkillFxEntity.spawn(level, SkillFxEntity.Kind.BLAST, at, skill.color(), (float) radius, 0, big ? 14 : 9);
		burst(at.add(0, 0.3, 0), (int) Math.min(60, 14 + radius * 6), 0.25, 0.08 + radius * 0.035);
		sound(at, SoundEvents.GENERIC_EXPLODE.value(), 0.6f, 1.5f);
		if (radius >= 3) {
			Fx.shake(level, at, radius * 4, 0.5f, 8);
		}
		for (LivingEntity e : foes(at.add(0, 0.5, 0), radius)) {
			if (!alreadyHit.contains(e)) {
				hit(e, at, 1);
			}
		}
	}

	private void hitOnce(LivingEntity e) {
		if (alreadyHit.add(e)) {
			hit(e, caster.position(), 1);
		}
	}

	private void hit(LivingEntity e, Vec3 from, float power) {
		if (skill.damage() > 0) {
			// Tanpa ini, serangan yang datang beruntun ditelan jeda kebal bawaan Minecraft.
			e.invulnerableTime = 0;
			if (!e.hurt(level.damageSources().indirectMagic(caster, caster), skill.damage() * power)) {
				return;
			}
		}
		if (skill.effect() != null) {
			e.addEffect(skill.newEffect(), caster);
		}
		if (skill.fireSeconds() > 0) {
			e.igniteForSeconds(skill.fireSeconds());
		}
		if (skill.knockback() != 0) {
			Vec3 away = e.position().subtract(from);
			away = new Vec3(away.x, 0, away.z);
			if (away.lengthSqr() > 1e-4) {
				double resist = 1 - e.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE);
				Vec3 push = away.normalize().scale(skill.knockback() * resist);
				e.push(push.x, Math.min(0.4, Math.abs(skill.knockback()) * 0.3) * resist, push.z);
				e.hurtMarked = true;
			}
		}
		Vec3 c = e.getBoundingBox().getCenter();
		level.sendParticles(skill.particle2(1, 0.2f), c.x, c.y, c.z, 6, 0.2, 0.3, 0.2, 0.08);
	}

	// ---------- kawan dan lawan ----------

	private boolean isFriend(LivingEntity e) {
		if (e == caster) {
			return true;
		}
		if (caster instanceof Player) {
			return e instanceof Player || e instanceof CompanionEntity
					|| e instanceof OwnableEntity pet && caster.getUUID().equals(pet.getOwnerUUID());
		}
		return e.getType() == caster.getType() || e.isAlliedTo(caster);
	}

	private boolean isFoe(LivingEntity e) {
		if (!e.isAlive() || e.isSpectator() || e == caster) {
			return false;
		}
		if (caster instanceof Player player) {
			return e instanceof Player other ? player.canHarmPlayer(other) && level.getServer().isPvpAllowed() : !isFriend(e);
		}
		// Mob hanya melukai pemain, companion, dan sasarannya, bukan sesama monster di dekatnya.
		return e instanceof Player || e instanceof CompanionEntity || e == target;
	}

	private List<LivingEntity> foesIn(AABB box) {
		return level.getEntitiesOfClass(LivingEntity.class, box, this::isFoe);
	}

	/** Lawan yang badannya masuk ke bola ini dan tidak terhalang dinding. */
	private List<LivingEntity> foes(Vec3 at, double radius) {
		return level.getEntitiesOfClass(LivingEntity.class, AABB.ofSize(at, radius * 2, radius * 2, radius * 2),
				e -> isFoe(e) && e.getBoundingBox().distanceToSqr(at) <= radius * radius && open(at, e));
	}

	private boolean open(Vec3 at, LivingEntity e) {
		for (Vec3 to : new Vec3[] {e.getBoundingBox().getCenter(), e.getEyePosition()}) {
			if (level.clip(new ClipContext(at, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, caster)).getType()
					== HitResult.Type.MISS) {
				return true;
			}
		}
		return false;
	}

	private static boolean crosses(LivingEntity e, Vec3 from, Vec3 to, double wide) {
		AABB box = e.getBoundingBox().inflate(wide);
		return box.contains(from) || box.clip(from, to).isPresent();
	}

	private boolean looksAt(LivingEntity e, double minDot) {
		return e.getBoundingBox().getCenter().subtract(caster.getEyePosition()).normalize().dot(direction) > minDot;
	}

	private void burst(Vec3 at, int count, double spread, double speed) {
		Fx.burst(level, at, skill.particle(1.3f, 0.1f), count, spread, speed);
		Fx.burst(level, at, skill.particle2(1, 0.1f), count / 3, spread, speed);
	}

	private void sound(Vec3 at, net.minecraft.sounds.SoundEvent sound, float volume, float pitch) {
		level.playSound(null, at.x, at.y, at.z, sound, caster.getSoundSource(), volume, pitch);
	}
}
