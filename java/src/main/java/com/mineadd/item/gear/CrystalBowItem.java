package com.mineadd.item.gear;

import net.minecraft.world.item.component.TooltipDisplay;
import java.util.function.Consumer;
import com.mineadd.registry.ModParticles;
import com.mineadd.registry.ModParticles.Element;
import com.mineadd.showcase.Fx;
import net.minecraft.network.chat.Component;
import com.mineadd.rune.RuneEffects;
import com.mineadd.rune.Stat;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Busur Kristal: panah yang ditarik penuh pecah menjadi serpihan saat kena. */
public class CrystalBowItem extends BowItem {
	/** Damage panah biasa. Yang baru dibuat selalu mulai dari sini, belum ada pesona yang mengubahnya. */
	private static final double ARROW_DAMAGE = 2;

	CrystalBowItem(Properties properties) {
		super(properties);
	}

	@Override
	protected Projectile createProjectile(Level level, LivingEntity shooter, ItemStack weapon, ItemStack ammo, boolean crit) {
		Projectile made = super.createProjectile(level, shooter, weapon, ammo, crit);
		if (made instanceof AbstractArrow arrow) {
			arrow.setBaseDamage(ARROW_DAMAGE + GearBalance.BOW_BONUS);
		}
		return made;
	}

	/** Rune angin: tarikan yang sama dihitung lebih lama. */
	@Override
	public boolean releaseUsing(ItemStack stack, Level level, LivingEntity user, int left) {
		int held = getUseDuration(stack, user) - left;
		return super.releaseUsing(stack, level, user, user instanceof ServerPlayer player ? left - Math.round(held * RuneEffects.of(player, Stat.DRAW)) : left);
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay shown, Consumer<Component> lines, TooltipFlag flag) {
		Gear.tip(this, lines);
	}

	/** Dipanggil tiap makhluk terluka atau mati; hanya panah kritis dari busur ini yang berefek. */
	static void shatter(LivingEntity target, DamageSource source) {
		if (!(source.getDirectEntity() instanceof AbstractArrow arrow) || !arrow.isCritArrow() || arrow.getWeaponItem() == null
				|| !arrow.getWeaponItem().is(Gear.CRYSTAL_BOW) || !(source.getEntity() instanceof Player player) || !(target.level() instanceof ServerLevel level)) {
			return;
		}
		Vec3 at = target.getBoundingBox().getCenter();
		for (LivingEntity foe : WeaponItem.foes(level, at, GearBalance.BOW_SPLASH_RADIUS, target)) {
			foe.hurtOrSimulate(level.damageSources().indirectMagic(player, player), GearBalance.BOW_SPLASH_DAMAGE);
		}
		Fx.hit(level, at, Element.FROST, 1.4);
		Fx.burst(level, at, ModParticles.SHARD, 18, 0.3, 0.25);
	}
}
