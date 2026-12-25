package com.mineadd.item.gear;

import com.mineadd.item.BeginnerWandItem;
import com.mineadd.registry.ModParticles;
import com.mineadd.registry.ModParticles.Element;
import com.mineadd.registry.ModSounds;
import com.mineadd.showcase.Fx;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TieredItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Senjata jarak dekat dengan satu efek khas saat kena. Bukan SwordItem, supaya sapuan pedang bawaan tidak ikut keluar. */
public class WeaponItem extends TieredItem {
	/** Dipanggil di server tiap pukulan yang masuk. */
	interface Hit {
		void land(ServerLevel level, LivingEntity target, Player player, ItemStack stack);
	}

	private final Hit hit;
	private final float backstab;

	WeaponItem(int uses, Supplier<Item> repair, float damage, float speed, float reach, float backstab, Hit hit, Properties properties) {
		super(new GearTier(uses, repair), properties.attributes(GearTier.attributes(damage, speed, reach)));
		this.hit = hit;
		this.backstab = backstab;
	}

	@Override
	public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
		if (attacker instanceof Player player && player.level() instanceof ServerLevel level) {
			Fx.sound(level, target.getBoundingBox().getCenter(), ModSounds.CUT, 0.7f, 0.92f + level.getRandom().nextFloat() * 0.16f);
			hit.land(level, target, player, stack);
		}
		return true;
	}

	@Override
	public void postHurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
		stack.hurtAndBreak(1, attacker, EquipmentSlot.MAINHAND);
	}

	@Override
	public float getAttackDamageBonus(Entity target, float damage, DamageSource source) {
		return backstab > 0 && source.getDirectEntity() instanceof Player player && behind(player, target) ? damage * backstab : 0;
	}

	@Override
	public boolean canAttackBlock(BlockState state, Level level, BlockPos pos, Player player) {
		return !player.isCreative();
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, List<net.minecraft.network.chat.Component> lines, TooltipFlag flag) {
		Gear.tip(this, lines);
	}

	/** Penyerang berada di belakang punggung sasaran, dalam 60 derajat ke kiri dan kanan. */
	static boolean behind(Entity attacker, Entity target) {
		Vec3 back = Vec3.directionFromRotation(0, target.getVisualRotationYInDegrees()).scale(-1);
		return attacker.position().subtract(target.position()).multiply(1, 0, 1).normalize().dot(back) > 0.5;
	}

	/** Musuh lain di sekitar titik ini. Hewan, warga desa, teman, dan pemain tidak pernah ikut kena. */
	static List<LivingEntity> foes(ServerLevel level, Vec3 at, double radius, Entity except) {
		return level.getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(at, at).inflate(radius),
				e -> e != except && e instanceof Enemy && BeginnerWandItem.canHurt(e) && e.getBoundingBox().getCenter().distanceTo(at) <= radius + e.getBbWidth() / 2);
	}

	// ---- Efek khas ----

	static void dagger(ServerLevel level, LivingEntity target, Player player, ItemStack stack) {
		Vec3 at = target.getBoundingBox().getCenter();
		if (behind(player, target)) {
			Fx.cut(level, at, Element.WIND, 1.3, 45);
			Fx.cut(level, at, Element.WIND, 1.3, -45);
			Fx.burst(level, at, ModParticles.SHARD, 8, 0.3, 0.15);
			Fx.sound(level, at, ModSounds.hit(Element.STEEL), 0.9f, 1.25f);
		} else {
			Fx.cut(level, at, Element.WIND, 0.8, level.getRandom().nextInt(180));
		}
	}

	static void spear(ServerLevel level, LivingEntity target, Player player, ItemStack stack) {
		target.addEffect(new MobEffectInstance(MobEffects.POISON, GearBalance.SPEAR_POISON, 1), player);
		if (target.isInvertedHealAndHarm()) {
			// Racun tidak mempan ke mayat hidup, jadi mereka dilambatkan sulur
			target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, GearBalance.SPEAR_POISON, 1), player);
		}
		Fx.burst(level, target.getBoundingBox().getCenter(), ModParticles.LEAF, 10, 0.3, 0.08);
	}

	static void greatsword(ServerLevel level, LivingEntity target, Player player, ItemStack stack) {
		Vec3 at = target.getBoundingBox().getCenter();
		Fx.cut(level, at, Element.RAGE, 1.6, 20);
		if (target.isOnFire() && !player.getCooldowns().isOnCooldown(stack.getItem())) {
			player.getCooldowns().addCooldown(stack.getItem(), GearBalance.BURST_COOLDOWN);
			for (LivingEntity foe : foes(level, at, GearBalance.BURST_RADIUS, target)) {
				foe.hurt(level.damageSources().indirectMagic(player, player), GearBalance.BURST_DAMAGE);
				foe.igniteForTicks(GearBalance.GREATSWORD_BURN);
			}
			target.clearFire();
			Fx.hit(level, at, Element.FIRE, 2);
			Fx.burst(level, at, ModParticles.EMBER, 24, 0.5, 0.2);
			Fx.sound(level, at, ModSounds.blast(Element.FIRE), 0.9f, 1.1f);
			Fx.shake(level, at, 8, 0.25f, 6);
			return;
		}
		target.igniteForTicks(GearBalance.GREATSWORD_BURN);
		Fx.burst(level, at, ModParticles.CINDER, 8, 0.4, 0.08);
	}

	static void scythe(ServerLevel level, LivingEntity target, Player player, ItemStack stack) {
		Vec3 at = target.getBoundingBox().getCenter(), look = Vec3.directionFromRotation(0, player.getYRot());
		int count = 1;
		Fx.cut(level, player.getEyePosition().add(look.scale(1.8)).add(0, -0.4, 0), Element.SHADOW, 2.4, 90);
		for (LivingEntity foe : foes(level, player.position().add(0, 1, 0), GearBalance.SCYTHE_RADIUS + 1, target)) {
			if (count < GearBalance.SCYTHE_TARGETS && foe.position().subtract(player.position()).multiply(1, 0, 1).normalize().dot(look) > 0.2) {
				foe.hurt(level.damageSources().playerAttack(player), GearBalance.SCYTHE_DAMAGE * GearBalance.SCYTHE_SPLASH);
				count++;
			}
		}
		player.heal(count * GearBalance.SCYTHE_HEAL);
		drain(level, at, player, 6 + count * 2);
	}

	static void cinder(ServerLevel level, LivingEntity target, Player player, ItemStack stack) {
		target.igniteForTicks(GearBalance.CINDER_BURN);
		Fx.burst(level, target.getBoundingBox().getCenter(), ModParticles.CINDER, 8, 0.3, 0.08);
	}

	static void cleaver(ServerLevel level, LivingEntity target, Player player, ItemStack stack) {
		Fx.cut(level, target.getBoundingBox().getCenter(), Element.RAGE, 1.4, 70);
	}

	static void grave(ServerLevel level, LivingEntity target, Player player, ItemStack stack) {
		target.addEffect(new MobEffectInstance(MobEffects.WITHER, GearBalance.GRAVE_WITHER, 1), player);
		Fx.cut(level, target.getBoundingBox().getCenter(), Element.SHADOW, 1.4, 30);
	}

	/** Butiran jiwa mengalir dari sasaran ke pemain. */
	static void drain(ServerLevel level, Vec3 from, Player player, int count) {
		Vec3 path = player.position().add(0, 1, 0).subtract(from);
		for (int i = 0; i < count; i++) {
			Vec3 p = from.add(path.scale(i * 0.6 / count));
			level.sendParticles(ModParticles.WISP, p.x, p.y, p.z, 0, path.x, path.y, path.z, 0.08);
		}
	}
}
