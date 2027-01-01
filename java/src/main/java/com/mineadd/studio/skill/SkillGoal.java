package com.mineadd.studio.skill;

import com.mineadd.studio.StudioContent;
import com.mineadd.studio.StudioMob;
import com.mineadd.studio.StudioMobDef;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;

/** Mob dari Studio memilih skill yang cukup dekat dan sudah siap, berhenti sebentar, lalu merapal. */
public class SkillGoal extends Goal {
	/** Diam sebentar setelah skill keluar, jadi pemain punya celah membalas. */
	private static final int RECOVER_TICKS = 12;

	private final StudioMob mob;
	private final Map<ResourceLocation, Long> readyAt = new HashMap<>();
	private long nextCast;
	private StudioSkill skill;
	private int left;

	public SkillGoal(StudioMob mob) {
		this.mob = mob;
		// Jeda pertama setengahnya, supaya tidak langsung menyerang saat baru melihat pemain.
		nextCast = mob.level().getGameTime() + mob.def().skills().interval() / 2;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	@Override
	public boolean canUse() {
		LivingEntity target = mob.getTarget();
		long now = mob.level().getGameTime();
		if (target == null || !target.isAlive() || now < nextCast) {
			return false;
		}
		List<StudioSkill> ready = known().stream()
				.filter(s -> now >= readyAt.getOrDefault(s.id(), 0L) && inReach(s, target)).toList();
		if (ready.isEmpty()) {
			// Dicek dua kali per detik, bukan tiap tick.
			nextCast = now + 10;
			return false;
		}
		skill = ready.get(mob.getRandom().nextInt(ready.size()));
		return true;
	}

	private List<StudioSkill> known() {
		StudioMobDef.Skills skills = mob.def().skills();
		List<ResourceLocation> ids = new ArrayList<>(skills.always());
		for (StudioMobDef.Phase phase : skills.phases()) {
			if (mob.getHealth() <= mob.getMaxHealth() * phase.health()) {
				ids.addAll(phase.skills());
			}
		}
		return ids.stream().distinct().map(StudioContent::skill).filter(java.util.Objects::nonNull).toList();
	}

	private boolean inReach(StudioSkill s, LivingEntity target) {
		double distance = Math.max(0, mob.distanceTo(target) - (mob.getBbWidth() + target.getBbWidth()) / 2);
		return switch (s.kind()) {
			case SUMMON -> true;
			// Penyembuh tidak dibuang saat nyawa masih penuh.
			case BUFF -> s.heal() <= 0 || mob.getHealth() < mob.getMaxHealth() * 0.8f;
			case NOVA -> distance <= s.radius() * 0.8;
			default -> distance <= s.range() && mob.hasLineOfSight(target);
		};
	}

	@Override
	public boolean canContinueToUse() {
		return left > 0;
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void start() {
		LivingEntity target = mob.getTarget();
		long now = mob.level().getGameTime();
		left = skill.castTicks() + RECOVER_TICKS;
		nextCast = now + left + mob.def().skills().interval();
		readyAt.put(skill.id(), now + skill.cooldown());
		if (skill.kind() == StudioSkill.Kind.DASH) {
			left = skill.castTicks() + 1; // terjangannya sendiri yang menggerakkan mob
		}
		mob.getNavigation().stop();
		SkillCast.start((ServerLevel) mob.level(), mob, skill, target);
		mob.playSkillAnimation(skill);
	}

	@Override
	public void tick() {
		left--;
		LivingEntity target = mob.getTarget();
		if (target != null) {
			mob.getLookControl().setLookAt(target, 30, 30);
		}
	}
}
