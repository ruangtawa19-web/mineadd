package com.mineadd.entity.boss;

import com.mineadd.combat.Crits;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Bagian tubuh Hydra yang bisa dipukul: kepala, kaki depan, atau jantung kepala yang sudah putus. Tidak digambar; Hydra yang
 * memindahkannya tiap tick. Kotak raksasa di badannya sendiri tidak bisa dipakai, karena Minecraft hanya mencari sasaran yang
 * pusatnya dekat dengan pemain.
 */
public class HydraPart extends Monster {
	public enum Kind { HEAD, LEG, HEART }

	private Hydra owner;
	private Kind kind = Kind.HEAD;
	private int index;

	public HydraPart(EntityType<? extends HydraPart> type, Level level) {
		super(type, level);
		setNoAi(true);
		setNoGravity(true);
		noPhysics = true;
		xpReward = 0;
	}

	public static AttributeSupplier.Builder attributes() {
		return Monster.createMonsterAttributes().add(Attributes.ARMOR, 10).add(Attributes.KNOCKBACK_RESISTANCE, 1);
	}

	HydraPart bind(Hydra hydra, Kind as, int number, double size, double health) {
		owner = hydra;
		kind = as;
		index = number;
		getAttribute(Attributes.SCALE).setBaseValue(size);
		getAttribute(Attributes.MAX_HEALTH).setBaseValue(health);
		setHealth(getMaxHealth());
		refreshDimensions();
		return this;
	}

	public Kind kind() {
		return kind;
	}

	/** Nomor leher atau kakinya. */
	public int index() {
		return index;
	}

	/** Kepala yang terkulai saat Hydra roboh. */
	public boolean isOpen() {
		return kind == Kind.HEAD && owner != null && owner.isToppled() && owner.canWound(this);
	}

	public Hydra owner() {
		return owner;
	}

	/** Menaruh pusat kotaknya di sini. */
	void center(Vec3 at) {
		setPos(at.x, at.y - getBbHeight() / 2, at.z);
	}

	@Override
	public void tick() {
		super.tick();
		if (!level().isClientSide() && (owner == null || owner.isRemoved())) {
			discard();
		}
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
		if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
			return super.hurtServer(level, source, amount);
		}
		if (owner == null || !(level() instanceof ServerLevel) || owner.isAllied(source.getEntity())) {
			return false;
		}
		if (!owner.canWound(this)) {
			owner.deflect(this);
			return false;
		}
		// Api membakar luka kepala yang putus jauh lebih cepat
		boolean hit = super.hurtServer(level, source, kind == Kind.HEART && Crits.isFire(source) ? amount * Hydra.FIRE_ON_HEART : amount);
		if (hit && !isRemoved()) {
			owner.wounded(source.getEntity());
		}
		return hit;
	}

	/** Bagian tubuh tidak mati sendiri; Hydra yang memutuskan apa yang terjadi. */
	@Override
	public void die(DamageSource source) {
		if (owner == null || owner.isRemoved()) {
			discard();
			return;
		}
		owner.broken(this);
	}

	@Override
	protected void tickDeath() {}

	@Override
	public boolean fireImmune() {
		return kind != Kind.HEART;
	}

	@Override
	public boolean isPushable() {
		return false;
	}

	@Override
	protected boolean shouldDespawnInPeaceful() {
		return false;
	}

	@Override
	public boolean shouldBeSaved() {
		return false;
	}

	@Override
	public boolean isInWall() {
		return false;
	}

	@Override
	protected SoundEvent getAmbientSound() {
		return null;
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return SoundEvents.ENDER_DRAGON_HURT;
	}

	@Override
	public float getVoicePitch() {
		return 0.6f + random.nextFloat() * 0.15f;
	}
}
