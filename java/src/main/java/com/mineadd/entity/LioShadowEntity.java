package com.mineadd.entity;

import com.mineadd.registry.ModEntities;
import com.mineadd.showcase.Showcase;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/** Klon bayangan Lio. Hanya tampilan: digerakkan LioShadowDance, tidak punya AI, dan lenyap begitu adegannya selesai. */
public class LioShadowEntity extends PathfinderMob implements GeoEntity {
	private final AnimatableInstanceCache animationCache = GeckoLibUtil.createInstanceCache(this);

	public LioShadowEntity(EntityType<? extends LioShadowEntity> type, Level level) {
		super(type, level);
		setNoAi(true);
		setInvulnerable(true);
		setSilent(true);
	}

	public static AttributeSupplier.Builder attributes() {
		return createMobAttributes();
	}

	public static LioShadowEntity spawn(ServerLevel level, Vec3 at, Vec3 facing) {
		LioShadowEntity shadow = new LioShadowEntity(ModEntities.LIO_SHADOW, level);
		shadow.setPos(at);
		shadow.face(facing);
		level.addFreshEntity(shadow);
		return shadow;
	}

	public void face(Vec3 direction) {
		float yaw = (float) Math.toDegrees(Math.atan2(-direction.x, direction.z));
		setYRot(yaw);
		setYBodyRot(yaw);
		setYHeadRot(yaw);
	}

	public void stab() {
		triggerAnim("action", "cast");
	}

	@Override
	public void tick() {
		super.tick();
		if (level() instanceof ServerLevel server && !Showcase.isRunning(server)) {
			discard();
		}
	}

	@Override
	public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
		controllers.add(new AnimationController<>(this, "action", 1, state -> state.setAndContinue(RawAnimation.begin().thenLoop("idle")))
				.triggerableAnim("cast", RawAnimation.begin().thenPlay("cast")));
	}

	@Override
	public AnimatableInstanceCache getAnimatableInstanceCache() {
		return animationCache;
	}

	@Override
	public boolean hurt(DamageSource source, float amount) {
		return false;
	}

	@Override
	public boolean isPushable() {
		return false;
	}

	@Override
	protected void pushEntities() {}
}
