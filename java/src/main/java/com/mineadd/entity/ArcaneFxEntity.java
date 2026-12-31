package com.mineadd.entity;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.storage.ValueInput;
import com.mineadd.registry.ModEntities;
import com.mineadd.registry.ModParticles.Element;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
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
		CRACK, SHADOW_POOL, SHADOW_SLASH, SHADOW_BLAST, SPIRIT_CIRCLE, SPIRIT_BLAST, GATE,
		/** Lingkaran sihir saat merapal: tegak di depan tangan mengikuti perapalnya, di lantai dengan cahaya yang naik dari tepinya, dan mendatar di langit. */
		SIGIL_HAND, SIGIL_FLOOR, SIGIL_SKY }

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

	private static final EntityDataAccessor<Integer> ELEMENT =
			SynchedEntityData.defineId(ArcaneFxEntity.class, EntityDataSerializers.INT);
	/** Id perapal untuk SIGIL_HAND, -1 = tidak mengikuti siapa pun. */
	private static final EntityDataAccessor<Integer> OWNER =
			SynchedEntityData.defineId(ArcaneFxEntity.class, EntityDataSerializers.INT);
	/** Hilang begitu perapalnya berhenti mengisi. */
	private boolean charging;

	public ArcaneFxEntity(EntityType<? extends ArcaneFxEntity> type, Level level) {
		super(type, level);
		noPhysics = true;
		setNoGravity(true);
	}

	public static ArcaneFxEntity spawn(ServerLevel level, Kind kind, Vec3 pos, float size, int life) {
		return spawn(level, kind, pos, size, life, 0, 0);
	}

	public static ArcaneFxEntity sigil(ServerLevel level, Kind kind, Element element, Vec3 pos, float size, int life) {
		ArcaneFxEntity fx = create(level, kind, size, life);
		fx.entityData.set(ELEMENT, element.ordinal());
		return fx.place(level, pos, 0, 0);
	}

	/** Lingkaran di depan tangan. charging: bertahan selama perapalnya masih menahan tombol, paling lama life tick. */
	public static void sigilHand(ServerLevel level, LivingEntity owner, Element element, Vec3 hand, float size, int life, boolean charging) {
		ArcaneFxEntity fx = create(level, Kind.SIGIL_HAND, size, life);
		fx.entityData.set(ELEMENT, element.ordinal());
		fx.entityData.set(OWNER, owner.getId());
		fx.charging = charging;
		fx.place(level, hand, owner.getYRot(), owner.getXRot());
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
		return create(level, kind, size, life).place(level, pos, yaw, pitch);
	}

	private static ArcaneFxEntity create(ServerLevel level, Kind kind, float size, int life) {
		ArcaneFxEntity fx = new ArcaneFxEntity(ModEntities.ARCANE_FX, level);
		fx.entityData.set(KIND, kind.ordinal());
		fx.entityData.set(LIFE, life);
		fx.entityData.set(SIZE, size);
		return fx;
	}

	private ArcaneFxEntity place(ServerLevel level, Vec3 pos, float yaw, float pitch) {
		snapTo(pos.x, pos.y, pos.z, yaw, pitch);
		level.addFreshEntity(this);
		return this;
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		builder.define(KIND, 0);
		builder.define(LIFE, 20);
		builder.define(SIZE, 1f);
		builder.define(ELEMENT, 0);
		builder.define(OWNER, -1);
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

	/** Elemen gambar lingkarannya. */
	public Element element() {
		return switch (kind()) {
			case FIRE_CIRCLE -> Element.FIRE;
			case SOUL_CIRCLE -> Element.SOUL;
			case HOLY_CIRCLE -> Element.HOLY;
			case STORM_CIRCLE -> Element.STORM;
			case ICE_CIRCLE -> Element.FROST;
			case SPIRIT_CIRCLE -> Element.SPIRIT;
			default -> Element.values()[Math.floorMod(entityData.get(ELEMENT), Element.values().length)];
		};
	}

	/** Perapal yang diikuti, atau null. */
	public LivingEntity owner() {
		return entityData.get(OWNER) >= 0 && level().getEntity(entityData.get(OWNER)) instanceof LivingEntity owner ? owner : null;
	}

	@Override
	public void tick() {
		super.tick();
		if (!level().isClientSide() && charging && (owner() == null || !owner().isUsingItem())) {
			charging = false;
			entityData.set(LIFE, Math.min(life(), tickCount + 6));
		}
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
