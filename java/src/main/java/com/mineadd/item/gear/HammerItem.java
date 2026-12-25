package com.mineadd.item.gear;

import com.mineadd.Balance;
import com.mineadd.magic.Streak;
import com.mineadd.magic.Vitals;
import com.mineadd.net.HitPayload;
import com.mineadd.registry.ModParticles;
import com.mineadd.registry.ModParticles.Element;
import com.mineadd.showcase.Fx;
import com.mineadd.showcase.Showcase;
import java.util.function.Supplier;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Palu Penjaga Makam: klik kanan sambil berpijak menghantam tanah dan melempar musuh di sekitar. */
public class HammerItem extends WeaponItem {
	HammerItem(int uses, Supplier<Item> repair, Properties properties) {
		super(uses, repair, GearBalance.HAMMER_DAMAGE, GearBalance.HAMMER_SPEED, 0, 0, Element.STONE, HammerItem::crush, properties);
	}

	private static void crush(ServerLevel level, LivingEntity target, Player player, ItemStack stack) {
		Vec3 away = target.position().subtract(player.position());
		target.knockback(0.7, -away.x, -away.z);
		Fx.hit(level, target.getBoundingBox().getCenter(), Element.STONE, 1.3);
		Fx.sound(level, target.position(), SoundEvents.MACE_SMASH_GROUND, 0.7f, 0.8f);
	}

	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (hand != InteractionHand.MAIN_HAND || !player.onGround() || level instanceof ServerLevel server && Showcase.isRunning(server)) {
			return InteractionResultHolder.pass(stack);
		}
		if (player instanceof ServerPlayer sp && !Vitals.of(sp).busy()) {
			if (Vitals.of(sp).pay(sp, 0, GearBalance.SLAM_ENERGY, Balance.TEMPO)) {
				slam(sp);
				Streak.of(sp).link(sp, "slam");
				player.swing(hand, true);
				stack.hurtAndBreak(3, player, LivingEntity.getSlotForHand(hand));
			} else {
				player.displayClientMessage(Component.translatable("mineadd.weapon.no_energy", (int) Vitals.of(sp).energy(), GearBalance.SLAM_ENERGY), true);
			}
		}
		return InteractionResultHolder.consume(stack);
	}

	/** @return banyaknya musuh yang kena */
	public static int slam(ServerPlayer player) {
		ServerLevel level = player.serverLevel();
		Vec3 at = player.position().add(Vec3.directionFromRotation(0, player.getYRot()).scale(1.2));
		int count = 0;
		for (LivingEntity foe : foes(level, at.add(0, 0.8, 0), GearBalance.SLAM_RADIUS, player)) {
			foe.hurt(level.damageSources().playerAttack(player), GearBalance.SLAM_DAMAGE);
			Vec3 away = foe.position().subtract(at);
			foe.knockback(0.8, -away.x, -away.z);
			foe.push(0, 0.45, 0);
			count++;
		}
		Fx.shock(level, at, Element.SOUL, GearBalance.SLAM_RADIUS);
		Fx.debris(level, at, 30, 1.2);
		Fx.ring(level, at.add(0, 0.2, 0), GearBalance.SLAM_RADIUS * 0.7, 16, ModParticles.BONE);
		Fx.sound(level, at, SoundEvents.MACE_SMASH_GROUND_HEAVY, 1.3f, 0.7f);
		Fx.shake(level, at, 12, 0.4f, 10);
		HitPayload.send(player, HitPayload.SKILL);
		return count;
	}
}
