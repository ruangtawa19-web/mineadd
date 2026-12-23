package com.mineadd.entity;

import com.mineadd.registry.ModEntities;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Entity efek tanpa fisika dan tanpa hitbox yang berarti. Server hanya memunculkan dan menghapusnya,
 * semua animasi dihitung di client dari tickCount.
 */
public class ArcaneFxEntity extends Entity {
	public enum Kind { CIRCLE, FIRE_CIRCLE, SOUL_CIRCLE, STAR, BLAST, FIRE_BLAST, SPIKE, DOME, SLASH, SUN,
		HOLY_CIRCLE, LOTUS, LIGHT_PILLAR,
		STORM_CIRCLE, STORM_CLOUD, STORM_BLAST, ARROW_RAIN, LIGHTNING, BOLT_ARROW,
		ICE_CIRCLE, ICE_SHARD, FROST_FLOOR, ICE_SPIKE, ICE_BLOCK, ICE_BURST, ICE_BLAST,
		CRACK, SHADOW_POOL, SHADOW_SLASH, SHADOW_BLAST, SPIRIT_CIRCLE, SPIRIT_BLAST, GATE }

	/** Lama bintang jatuh dari langit sampai menyentuh tanah. */
	public static final int STAR_FALL_TICKS = 8;
	/** Matahari melayang setinggi ini, lalu jatuh di akhir umurnya. */
	public static final float SUN_HEIGHT = 7;
	public static final int SUN_FALL_TICKS = 9;

	/** Awan badai melayang setinggi ini di atas sasaran. */
	public static final float STORM_HEIGHT = 7.5f;
	/** Gerbang naik dari lantai, lalu daunnya terbuka mulai tick ini. */
	public static final int GATE_RISE_TICKS = 14, GATE_OPEN_TICK = 18;

	private static final EntityDataAccessor<Integer> KIND =
			SynchedEntityData.defineId(ArcaneFxEntity.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Integer> LIFE =
			SynchedEntityData.defineId(ArcaneFxEntity.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Float> SIZE =
			SynchedEntityData.defineId(ArcaneFxEntity.class, EntityDataSerializers.FLOAT);

	public ArcaneFxEntity(EntityType<? extends ArcaneFxEntity> type, Level level) {
		super(type, level);
		noPhysics = true;
		noCulling = true;
		setNoGravity(true);
	}

	public static ArcaneFxEntity spawn(ServerLevel level, Kind kind, Vec3 pos, float size, int life) {
		return spawn(level, kind, pos, size, life, 0, 0);
	}

	/** Efek yang membentang dari satu titik ke titik lain; size = panjangnya. */
	public static ArcaneFxEntity beam(ServerLevel level, Kind kind, Vec3 from, Vec3 to, int life) {
		Vec3 path = to.subtract(from);
		return spawn(level, kind, from, (float) path.length(), life, (float) Math.toDegrees(Math.atan2(-path.x, path.z)),
				(float) -Math.toDegrees(Math.atan2(path.y, path.horizontalDistance())));
	}

	public static ArcaneFxEntity spawn(ServerLevel level, Kind kind, Vec3 pos, float size, int life, float yaw) {
		return spawn(level, kind, pos, size, life, yaw, 0);
	}

	private static ArcaneFxEntity spawn(ServerLevel level, Kind kind, Vec3 pos, float size, int life, float yaw, float pitch) {
		ArcaneFxEntity fx = new ArcaneFxEntity(ModEntities.ARCANE_FX, level);
		fx.entityData.set(KIND, kind.ordinal());
		fx.entityData.set(LIFE, life);
		fx.entityData.set(SIZE, size);
		fx.moveTo(pos.x, pos.y, pos.z, yaw, pitch);
		level.addFreshEntity(fx);
		return fx;
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		builder.define(KIND, 0);
		builder.define(LIFE, 20);
		builder.define(SIZE, 1f);
	}

	public Kind kind() {
		return Kind.values()[Math.floorMod(entityData.get(KIND), Kind.values().length)];
	}

	public int life() {
		return entityData.get(LIFE);
	}

	public float size() {
		return entityData.get(SIZE);
	}

	@Override
	public void tick() {
		super.tick();
		if (!level().isClientSide && tickCount > life()) {
			discard();
		}
	}

	@Override
	public boolean shouldRenderAtSqrDistance(double distance) {
		return distance < 128 * 128;
	}

	@Override
	protected void readAdditionalSaveData(CompoundTag tag) {}

	@Override
	protected void addAdditionalSaveData(CompoundTag tag) {}
}
