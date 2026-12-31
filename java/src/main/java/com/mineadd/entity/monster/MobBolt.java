package com.mineadd.entity.monster;

import com.mineadd.entity.SkillFxEntity;
import com.mineadd.registry.ModEntities;
import com.mineadd.registry.ModParticles.Element;
import com.mineadd.showcase.Fx;
import java.util.function.BiConsumer;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Peluru monster gua. Client menggambarnya sebagai kubus berputar biasa; terbang dan kenanya dihitung server. */
public final class MobBolt extends SkillFxEntity {
	private static final int LIFE = 90;

	private final CaveMob owner;
	private final Element element;
	private final ParticleOptions trail;
	private final double factor;
	private Vec3 velocity;
	private double gravity, turn;
	private LivingEntity prey;
	private BiConsumer<ServerLevel, LivingEntity> effect = (server, e) -> {};

	private MobBolt(CaveMob owner, Vec3 velocity, Element element, ParticleOptions trail, double factor) {
		super(ModEntities.SKILL_FX, owner.level());
		this.owner = owner;
		this.velocity = velocity;
		this.element = element;
		this.trail = trail;
		this.factor = factor;
	}

	/** factor 0 = tidak melukai, hanya efeknya. */
	static MobBolt shoot(CaveMob owner, Vec3 velocity, int color, float size, Element element, ParticleOptions trail, double factor) {
		MobBolt bolt = new MobBolt(owner, velocity, element, trail, factor);
		bolt.appear(Kind.ORB, owner.muzzle(), Vec3.ZERO, color, size, 1, LIFE);
		return bolt;
	}

	/** Bongkahan blok yang dilempar dari satu titik. */
	public static MobBolt hurl(CaveMob owner, Vec3 from, Vec3 velocity, BlockState block, float size, Element element, ParticleOptions trail) {
		MobBolt bolt = new MobBolt(owner, velocity, element, trail, 0);
		bolt.appear(Kind.BOULDER, from, Vec3.ZERO, Block.getId(block), size, 1, LIFE);
		return bolt;
	}

	/** Gumpalan berwarna yang disembur dari satu titik. */
	public static MobBolt spit(CaveMob owner, Vec3 from, Vec3 velocity, int color, float size, Element element, ParticleOptions trail) {
		MobBolt bolt = new MobBolt(owner, velocity, element, trail, 0);
		bolt.appear(Kind.ORB, from, Vec3.ZERO, color, size, 1, LIFE);
		return bolt;
	}

	/** Melengkung jatuh. */
	public MobBolt falling(double gravity) {
		this.gravity = gravity;
		return this;
	}

	/** Berbelok ke sasaran; turn 0 sampai 1 per tick. */
	MobBolt chasing(LivingEntity prey, double turn) {
		this.prey = prey;
		this.turn = turn;
		return this;
	}

	/** Dijalankan saat kena; korbannya null kalau yang kena dinding. */
	public MobBolt then(BiConsumer<ServerLevel, LivingEntity> effect) {
		this.effect = effect;
		return this;
	}

	@Override
	public void tick() {
		super.tick();
		if (isRemoved() || !(level() instanceof ServerLevel server)) {
			return;
		}
		if (prey != null && prey.isAlive()) {
			Vec3 want = prey.getBoundingBox().getCenter().subtract(position()).normalize().scale(velocity.length());
			velocity = velocity.lerp(want, turn);
		}
		Vec3 from = position(), to = from.add(velocity);
		BlockHitResult wall = server.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
		boolean blocked = wall.getType() != HitResult.Type.MISS;
		Vec3 end = blocked ? wall.getLocation() : to;
		EntityHitResult hit = ProjectileUtil.getEntityHitResult(server, this, from, end, getBoundingBox().expandTowards(velocity).inflate(1),
				e -> e instanceof LivingEntity living && owner.isVictim(living), 0.25f);
		if (hit != null || blocked) {
			LivingEntity victim = hit == null ? null : (LivingEntity) hit.getEntity();
			setPos(hit == null ? end : hit.getLocation());
			if (victim != null && factor > 0) {
				victim.hurtOrSimulate(damageSources().mobProjectile(this, owner), (float) (owner.getAttributeValue(Attributes.ATTACK_DAMAGE) * factor));
			}
			Fx.hit(server, position(), element, 0.6);
			effect.accept(server, victim);
			discard();
			return;
		}
		setPos(to);
		velocity = velocity.add(0, -gravity, 0);
		Fx.burst(server, to, trail, 1, 0.06, 0.01);
	}
}
