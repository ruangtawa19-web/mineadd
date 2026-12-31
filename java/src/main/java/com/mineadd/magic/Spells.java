package com.mineadd.magic;

import com.mineadd.Balance;
import com.mineadd.entity.CompanionEntity;
import com.mineadd.item.BeginnerWandItem;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Pembantu untuk semua sihir dan skill: siapa yang kena, di mana lantainya, dan apa yang terhalang. */
public final class Spells {
	private Spells() {}

	public static List<LivingEntity> enemies(ServerLevel level, Vec3 at, double radius) {
		return level.getEntitiesOfClass(LivingEntity.class, AABB.ofSize(at, radius * 2, radius * 2, radius * 2),
				e -> e instanceof Enemy && e.isAlive() && e.getBoundingBox().distanceToSqr(at) <= radius * radius);
	}

	/** Pemain dan pendamping. */
	public static List<LivingEntity> friends(ServerLevel level, Vec3 at, double radius) {
		return level.getEntitiesOfClass(LivingEntity.class, AABB.ofSize(at, radius * 2, 8, radius * 2),
				e -> e.isAlive() && !e.isSpectator() && (e instanceof ServerPlayer || e instanceof CompanionEntity));
	}

	public static void toss(LivingEntity e, double up) {
		double weight = 1 - e.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE);
		if (weight > 0) {
			e.setDeltaMovement(e.getDeltaMovement().add(0, up * weight, 0));
			e.syncVelocity = true;
		}
	}

	/** Kaki musuh yang dibidik, atau lantai di titik yang dilihat. */
	public static Vec3 aim(ServerLevel level, ServerPlayer player) {
		LivingEntity target = BeginnerWandItem.aimed(level, player);
		if (target != null) {
			return floor(level, player, target.position());
		}
		Vec3 eye = player.getEyePosition(), look = player.getLookAngle();
		BlockHitResult hit = level.clip(new ClipContext(eye, eye.add(look.scale(Balance.SPELL_RANGE)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
		return floor(level, player, hit.getType() == HitResult.Type.MISS ? hit.getLocation() : hit.getLocation().subtract(look.scale(0.6)));
	}

	/** Lantai di sekitar titik itu: naik satu setengah blok, turun sampai enam belas. */
	public static Vec3 floor(ServerLevel level, LivingEntity user, Vec3 at) {
		BlockHitResult hit = level.clip(new ClipContext(at.add(0, 1.5, 0), at.add(0, -16, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, user));
		return hit.getType() == HitResult.Type.MISS || hit.isInside() ? at : hit.getLocation();
	}

	public static boolean blocked(ServerLevel level, LivingEntity user, Vec3 from, Vec3 to) {
		return level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, user)).getType() == HitResult.Type.BLOCK;
	}
}
