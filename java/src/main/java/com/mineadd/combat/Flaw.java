package com.mineadd.combat;

import com.mineadd.entity.monster.CaveMob;
import com.mineadd.registry.ModEntities;
import com.mineadd.registry.ModMonsters;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Keadaan yang membuat pukulan pemain menjadi critical. Tiap monster punya satu; bos dungeon punya jendela lengahnya sendiri (OPENING). */
public enum Flaw {
	OPENING, ELEMENT, BACK, HEAD, AIR, WINDUP, RECOVER, BURNING, COLD;

	private static final Map<EntityType<?>, Flaw> OF = new HashMap<>();

	static {
		put(BACK, ModEntities.GRAVEWARDEN, ModMonsters.CAVE_GOBLIN, ModMonsters.KILLER_ANT, ModMonsters.GRAVE_KNIGHT, ModMonsters.GARGOYLE, ModMonsters.CORAL_CRAB);
		put(HEAD, ModMonsters.LOST_MINER, ModMonsters.CINDER_SKELETON, ModMonsters.HYDRA_SPAWN);
		put(AIR, ModMonsters.HORN_RABBIT, ModMonsters.MOSS_SPIDER);
		put(WINDUP, ModMonsters.SHARD_ARCHER, ModMonsters.SPORE_CREEPER, ModMonsters.SOUL_LANTERN, ModMonsters.PLAGUE_TOAD);
		put(RECOVER, ModMonsters.ORC, ModMonsters.SHADE_STALKER, ModMonsters.STONE_PANGOLIN, ModMonsters.STORM_IBEX);
		put(BURNING, ModMonsters.ROOT_ZOMBIE, ModMonsters.SNOW_APE);
		put(COLD, ModMonsters.SLAG_ZOMBIE, ModMonsters.MAGMA_CREEPER, ModMonsters.EMBER_HOUND);
	}

	private static void put(Flaw flaw, EntityType<?>... types) {
		for (EntityType<?> type : types) {
			OF.put(type, flaw);
		}
	}

	/** null = tidak punya, misalnya mob Minecraft biasa. */
	public static Flaw of(EntityType<?> type) {
		return OF.get(type);
	}

	public String key() {
		return "mineadd.flaw." + name().toLowerCase(java.util.Locale.ROOT);
	}

	boolean isOpen(LivingEntity victim, LivingEntity attacker) {
		return switch (this) {
			case BACK -> attacker.position().subtract(victim.position()).multiply(1, 0, 1).normalize().dot(Vec3.directionFromRotation(0, victim.yBodyRot)) < -0.35;
			case HEAD -> {
				AABB box = victim.getBoundingBox();
				Vec3 eye = attacker.getEyePosition();
				yield box.setMinY(box.maxY - box.getYsize() * 0.32).inflate(0.12).clip(eye, eye.add(attacker.getLookAngle().scale(48))).isPresent();
			}
			case AIR -> !victim.onGround() && !victim.isInWater();
			case WINDUP -> victim instanceof CaveMob mob && mob.isWindingUp();
			case RECOVER -> victim instanceof CaveMob mob && mob.isRecovering();
			case BURNING -> victim.isOnFire();
			case COLD -> victim.isInWaterOrRain() || victim.hasEffect(MobEffects.MOVEMENT_SLOWDOWN) || victim.getTicksFrozen() > 0;
			case OPENING, ELEMENT -> false;
		};
	}
}
