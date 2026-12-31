package com.mineadd.entity;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.storage.ValueInput;
import com.mineadd.registry.ModEntities;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Bentuk balok berwarna untuk skill dari Studio. Warnanya bebas, sedangkan {@link ArcaneFxEntity} memakai
 * tekstur khusus tiap ultimate. Animasinya dihitung di client dari tickCount.
 */
public class SkillFxEntity extends Entity {
	public enum Kind {
		/** Kubus berputar, dipindahkan server tiap tick. */
		ORB,
		/** Lingkaran sihir di tanah: tanda bahaya sebelum serangan. */
		CIRCLE,
		BLAST,
		/** Balok lurus dari posisi ini ke arah hadapnya, sepanjang length. */
		BEAM,
		/** Tiang yang tumbuh dari tanah setinggi length. */
		PILLAR,
		/** Batu yang jatuh dari ketinggian length dan mendarat tepat di akhir umurnya. */
		METEOR,
		/** Duri dari blok sungguhan yang menyembul dari tanah setinggi length; color = nomor bloknya. */
		THORN,
		/** Bongkahan blok yang berputar, dipindahkan server tiap tick; color = nomor bloknya. */
		BOULDER,
		/** Roh panggilan yang melayang, dipindahkan dan dihadapkan server tiap tick. */
		SPIRIT
	}

	private static final EntityDataAccessor<Integer> KIND = SynchedEntityData.defineId(SkillFxEntity.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Integer> COLOR = SynchedEntityData.defineId(SkillFxEntity.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Integer> LIFE = SynchedEntityData.defineId(SkillFxEntity.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Float> SIZE = SynchedEntityData.defineId(SkillFxEntity.class, EntityDataSerializers.FLOAT);
	private static final EntityDataAccessor<Float> LENGTH = SynchedEntityData.defineId(SkillFxEntity.class, EntityDataSerializers.FLOAT);

	public SkillFxEntity(EntityType<? extends SkillFxEntity> type, Level level) {
		super(type, level);
		noPhysics = true;
		setNoGravity(true);
	}

	public static SkillFxEntity spawn(ServerLevel level, Kind kind, Vec3 pos, int color, float size, float length, int life) {
		return spawn(level, kind, pos, Vec3.ZERO, color, size, length, life);
	}

	public static SkillFxEntity spawn(ServerLevel level, Kind kind, Vec3 pos, Vec3 facing, int color, float size,
			float length, int life) {
		return new SkillFxEntity(ModEntities.SKILL_FX, level).appear(kind, pos, facing, color, size, length, life);
	}

	/** Duri dari blok zona, dipakai jurus bos. */
	public static void thorn(ServerLevel level, BlockState block, Vec3 at, float width, float height, int life) {
		spawn(level, Kind.THORN, at, Block.getId(block), width, height, life);
	}

	/** Mengisi bentuknya lalu memunculkannya; dipakai juga oleh turunan yang menambah tingkah di server. */
	protected SkillFxEntity appear(Kind kind, Vec3 pos, Vec3 facing, int color, float size, float length, int life) {
		entityData.set(KIND, kind.ordinal());
		entityData.set(COLOR, color);
		entityData.set(LIFE, life);
		entityData.set(SIZE, size);
		entityData.set(LENGTH, length);
		setPos(pos);
		if (facing.lengthSqr() > 0) {
			setYRot((float) Math.toDegrees(Math.atan2(-facing.x, facing.z)));
			setXRot((float) -Math.toDegrees(Math.atan2(facing.y, facing.horizontalDistance())));
		}
		level().addFreshEntity(this);
		return this;
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		builder.define(KIND, 0);
		builder.define(COLOR, 0xffffff);
		builder.define(LIFE, 20);
		builder.define(SIZE, 1f);
		builder.define(LENGTH, 1f);
	}

	public Kind kind() {
		return Kind.values()[Math.floorMod(entityData.get(KIND), Kind.values().length)];
	}

	public int color() {
		return entityData.get(COLOR);
	}

	public int life() {
		return entityData.get(LIFE);
	}

	public float size() {
		return entityData.get(SIZE);
	}

	public float length() {
		return entityData.get(LENGTH);
	}

	@Override
	public void tick() {
		super.tick();
		if (!level().isClientSide() && tickCount > life()) {
			discard();
		}
	}

	@Override
	public boolean shouldRenderAtSqrDistance(double distance) {
		return distance < 128 * 128;
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
		return false;
	}

	@Override
	protected void readAdditionalSaveData(ValueInput tag) {}

	@Override
	protected void addAdditionalSaveData(ValueOutput tag) {}
}
