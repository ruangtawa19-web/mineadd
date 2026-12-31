package com.mineadd.magic.fuse;

import com.mineadd.entity.monster.CaveMob;
import com.mineadd.magic.Later;
import com.mineadd.magic.Spells;
import com.mineadd.magic.art.Rank;
import com.mineadd.magic.craft.ElementFx;
import com.mineadd.registry.ModParticles.Element;
import com.mineadd.registry.ModSounds;
import com.mineadd.showcase.Fx;
import com.mineadd.showcase.Showcase;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.phys.Vec3;

/** Mob berhenti, mengambil ancang-ancang yang terlihat dan terdengar, lalu mengeluarkan jurusnya ke titik yang sudah dikunci sebelumnya, jadi selalu bisa dihindari. */
final class MobCastGoal extends Goal {
	/** Sasarannya dikunci sekian tick sebelum keluar. */
	private static final int LOCK = 7, ULTIMATE_WINDUP = 44, REST = 50;
	private static final double CROWD = 24, HEIGHT = 8;
	private static final float LEAST = 3;
	/** Yang sedang mengucapkan sihir. */
	private static final Set<Mob> CASTING = new HashSet<>();

	private final Mob mob;
	private final Map<String, Long> resting = new HashMap<>();
	private long free;
	private MobMagic.Move move;
	private Cast cast;
	private int tick, windup;
	private Vec3 locked;

	MobCastGoal(Mob mob) {
		this.mob = mob;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	/** Yang memanggil roh, membuat wilayah, atau hanya menguatkan tidak punya arti untuk mob. */
	static boolean usable(Cast cast) {
		return switch (cast.kind()) {
			case BASIC, DAMAGE, AOE, AREA, STUN, HEAL, GUARD, ULTIMATE -> cast.thing().isSpell();
			case STRIKE -> cast.thing().isSkill();
			default -> false;
		};
	}

	static boolean casting(Mob mob) {
		return CASTING.contains(mob);
	}

	static int windup(Cast cast) {
		return cast == null ? 24 : switch (cast.kind()) {
			case BASIC -> 12;
			case ULTIMATE -> ULTIMATE_WINDUP;
			case AREA, STUN -> 24;
			default -> 18;
		};
	}

	/** Serangannya jatuh di lantai, jadi lingkarannya muncul lebih dulu di sana. */
	private static boolean ground(Cast cast) {
		return cast == null || switch (cast.kind()) {
			case AOE, AREA, STUN, ULTIMATE -> true;
			default -> false;
		};
	}

	private long now() {
		return mob.level().getGameTime();
	}

	@Override
	public boolean canUse() {
		LivingEntity target = mob.getTarget();
		if (target == null || !target.isAlive() || now() < free || !MobMagic.may(mob) || Showcase.holds(mob) || mob instanceof CaveMob cave && cave.isActing()) {
			return false;
		}
		MobMagic.Kit kit = MobMagic.kit(mob);
		double far = mob.distanceTo(target);
		if (kit == null || Math.abs(mob.getY() - target.getY()) > HEIGHT || mob.level().getNearestPlayer(mob, MobMagic.rules().near()) == null || !mob.hasLineOfSight(target)) {
			return false;
		}
		CASTING.removeIf(m -> !m.isAlive() || m.isRemoved());
		if (CASTING.stream().filter(m -> m.level() == mob.level() && m.distanceToSqr(mob) < CROWD * CROWD).count() >= MobMagic.rules().crowd()) {
			return false;
		}
		if (MobMagic.isAnomaly(mob) && fits(kit.ultimate(), far)) {
			move = kit.ultimate();
			return true;
		}
		List<MobMagic.Move> ready = kit.moves().stream().filter(m -> fits(m, far)).toList();
		// Yang menunggu nyawanya sedikit didahulukan: itu penyembuhnya
		move = ready.stream().filter(m -> m.below() < 1).findFirst().orElse(ready.isEmpty() ? null : ready.get(mob.getRandom().nextInt(ready.size())));
		return move != null;
	}

	private boolean fits(MobMagic.Move move, double far) {
		return far >= move.min() && far <= move.max() && mob.getHealth() <= mob.getMaxHealth() * move.below() && now() >= resting.getOrDefault(move.id(), 0L);
	}

	@Override
	public boolean canContinueToUse() {
		return tick <= windup && mob.getTarget() != null && mob.getTarget().isAlive() && !mob.isDeadOrDying();
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void start() {
		cast = move.cast();
		windup = windup(cast);
		tick = 0;
		locked = null;
		CASTING.add(mob);
		mob.getNavigation().stop();
		Fx.sound(level(), mob.position(), cast != null && cast.isUltimate() ? ModSounds.BEAST_ROAR : ModSounds.CHARGE, 0.9f, cast == null ? 0.6f : 1);
	}

	/** Ditinggal di tengah ancang-ancang: tidak jadi, dan boleh dicoba lagi sebentar kemudian. */
	@Override
	public void stop() {
		CASTING.remove(mob);
		free = now() + REST + mob.getRandom().nextInt(REST);
	}

	private ServerLevel level() {
		return (ServerLevel) mob.level();
	}

	private ElementFx fx() {
		return ElementFx.of(cast == null ? Element.SHADOW : cast.first());
	}

	private float size() {
		return cast == null ? 1.6f : cast.kind().size * Growth.SIZE.at(cast, rank());
	}

	private Rank rank() {
		return MobMagic.isAnomaly(mob) ? MobMagic.rules().anomaly().rank() : Rank.D;
	}

	@Override
	public void tick() {
		LivingEntity target = mob.getTarget();
		if (target == null) {
			return;
		}
		mob.getNavigation().stop();
		// Serangan lantai dikunci lebih awal, bersama lingkaran peringatannya
		int lock = ground(cast) ? windup / 3 : windup - LOCK;
		if (tick == lock) {
			locked = target.position();
			if (ground(cast)) {
				locked = Spells.floor(level(), mob, locked);
				fx().circle(level(), locked, size(), windup - tick + 2);
			}
		}
		face(locked == null ? target.position() : locked);
		if (tick % 3 == 0) {
			Fx.ring(level(), mob.position().add(0, 0.2 + mob.getBbHeight() * tick / windup, 0), mob.getBbWidth() * 0.9, 8, fx().main);
		}
		if (tick++ == windup) {
			release();
		}
	}

	/** Badan, kepala, dan arah jurusnya sama: ke dada sasarannya. */
	private void face(Vec3 at) {
		Vec3 to = at.add(0, 1, 0).subtract(mob.getEyePosition());
		mob.setYRot((float) Math.toDegrees(Math.atan2(-to.x, to.z)));
		mob.setXRot((float) -Math.toDegrees(Math.atan2(to.y, to.horizontalDistance())));
		mob.yBodyRot = mob.yHeadRot = mob.getYRot();
	}

	private void release() {
		resting.put(move.id(), now() + move.rest());
		float damage = (float) Math.max(LEAST, mob.getAttributes().hasAttribute(Attributes.ATTACK_DAMAGE) ? mob.getAttributeValue(Attributes.ATTACK_DAMAGE) : 0) * move.damage();
		mob.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, true);
		if (cast == null) {
			grasp(damage);
			return;
		}
		FuseCast.of(mob, cast, damage, rank(), locked).run();
	}

	/** Duri bayangan menahan yang masih berdiri di lingkarannya sebentar. */
	private void grasp(float damage) {
		ServerLevel level = level();
		Vec3 at = locked;
		for (int i = 0; i < 6; i++) {
			double a = Math.PI * i / 3;
			fx().spike(level, Spells.floor(level, mob, at.add(Math.cos(a), 0, Math.sin(a))), 1.5, 26);
		}
		Fx.sound(level, at, ModSounds.SPIKE, 1, 0.6f);
		for (LivingEntity e : Spells.friends(level, at, size())) {
			if (e.position().subtract(at).horizontalDistance() <= size() && Math.abs(e.getY() - at.y) < 1.5 && e.hurtOrSimulate(level.damageSources().indirectMagic(mob, mob), damage)) {
				e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 24, 6), mob);
				Bestiary.met(e, mob, move.id());
				Later.run(level, 1, () -> Fx.burst(level, e.position().add(0, 0.3, 0), fx().main, 10, 0.4, 0.03));
			}
		}
	}

	/** Tanda bahwa ini anomali: aura yang terus berputar, juga saat ia belum melihat siapa pun. */
	static final class Aura extends Goal {
		private static final int EVERY = 5;
		private final Mob mob;

		Aura(Mob mob) {
			this.mob = mob;
			setFlags(EnumSet.noneOf(Flag.class));
		}

		@Override
		public boolean canUse() {
			return MobMagic.isAnomaly(mob) && MobMagic.kit(mob) != null;
		}

		@Override
		public boolean requiresUpdateEveryTick() {
			return true;
		}

		@Override
		public void tick() {
			if (mob.tickCount % EVERY != 0) {
				return;
			}
			ElementFx fx = ElementFx.of(MobMagic.kit(mob).ultimate().cast().first());
			double turn = mob.tickCount * 0.25, wide = mob.getBbWidth() * 0.8 + 0.3;
			for (int i = 0; i < 3; i++) {
				double a = turn + i * Math.PI * 2 / 3;
				Fx.burst((ServerLevel) mob.level(), mob.position().add(Math.cos(a) * wide, mob.getBbHeight() * (0.2 + i * 0.35), Math.sin(a) * wide), i == 1 ? fx.second : fx.main, 1, 0.05, 0.01);
			}
		}
	}
}
