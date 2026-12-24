package com.mineadd.item.gear;

import com.mineadd.registry.ModParticles;
import com.mineadd.registry.ModParticles.Element;
import com.mineadd.showcase.Fx;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Busur Kristal: panah yang ditarik penuh pecah menjadi serpihan saat kena. */
public class CrystalBowItem extends BowItem {
	CrystalBowItem(Properties properties) {
		super(properties);
	}

	@Override
	protected Projectile createProjectile(Level level, LivingEntity shooter, ItemStack weapon, ItemStack ammo, boolean crit) {
		Projectile made = super.createProjectile(level, shooter, weapon, ammo, crit);
		if (made instanceof AbstractArrow arrow) {
			arrow.setBaseDamage(arrow.getBaseDamage() + GearBalance.BOW_BONUS);
		}
		return made;
	}

	@Override
	public boolean isValidRepairItem(ItemStack stack, ItemStack repair) {
		return repair.is(Gear.CRYSTAL_HEART) || super.isValidRepairItem(stack, repair);
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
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
			foe.hurt(level.damageSources().indirectMagic(player, player), GearBalance.BOW_SPLASH_DAMAGE);
		}
		Fx.hit(level, at, Element.FROST, 1.4);
		Fx.burst(level, at, ModParticles.SHARD, 18, 0.3, 0.25);
		Fx.sound(level, at, SoundEvents.AMETHYST_CLUSTER_BREAK, 1.4f, 1.3f);
	}
}
