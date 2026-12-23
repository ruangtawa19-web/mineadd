package com.mineadd.item;

import com.mineadd.Balance;
import com.mineadd.dungeon.Prologue;
import com.mineadd.entity.CompanionEntity;
import com.mineadd.net.HitPayload;
import com.mineadd.registry.ModParticles.Element;
import com.mineadd.showcase.Fx;
import com.mineadd.showcase.Showcase;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

public class BeginnerWandItem extends Item {
	public BeginnerWandItem(Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (level instanceof ServerLevel server && player instanceof ServerPlayer sp) {
			if (Showcase.isRunning(server)) {
				return InteractionResultHolder.fail(stack);
			}
			if (player.isShiftKeyDown()) {
				Prologue.get(server.getServer()).toggle(sp);
			} else {
				castBolt(server, sp);
			}
		}
		player.getCooldowns().addCooldown(this, Balance.WAND_COOLDOWN);
		return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
	}

	private static void castBolt(ServerLevel level, ServerPlayer player) {
		Vec3 eye = player.getEyePosition();
		Vec3 dir = player.getLookAngle();
		// Dinding menghentikan sihir.
		Vec3 end = level.clip(new ClipContext(eye, eye.add(dir.scale(Balance.WAND_RANGE)),
				ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getLocation();
		AABB area = new AABB(eye, end).inflate(1 + Balance.WAND_AIM_ASSIST);
		EntityHitResult hit = ProjectileUtil.getEntityHitResult(level, player, eye, end, area,
				e -> e instanceof LivingEntity && e.isAlive() && !(e instanceof Player) && !(e instanceof CompanionEntity),
				(float) Balance.WAND_AIM_ASSIST);

		Vec3 to = hit != null ? hit.getEntity().getBoundingBox().getCenter() : end;
		Vec3 side = dir.cross(new Vec3(0, 1, 0)).normalize().scale(0.35);
		Fx.line(level, eye.add(dir.scale(0.8)).add(side).add(0, -0.3, 0), to);
		Fx.sound(level, player.position(), SoundEvents.EVOKER_CAST_SPELL, 0.8f, 1.6f);
		if (hit != null) {
			hit.getEntity().hurt(level.damageSources().indirectMagic(player, player), Balance.WAND_DAMAGE);
			Fx.hit(level, to, Element.ARCANE, 0.9);
			Fx.arcane(level, to, 8, 0.25, 0.12);
			Fx.sound(level, to, SoundEvents.AMETHYST_BLOCK_BREAK, 1, 1.2f);
		}
		// Dikirim sesudah damage supaya sentakan mundur menggantikan sentakan kena
		HitPayload.send(player, true);
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
		lines.add(Component.translatable("item.mineadd.wand_beginner.tip1").withStyle(ChatFormatting.LIGHT_PURPLE));
		lines.add(Component.translatable("item.mineadd.wand_beginner.tip2").withStyle(ChatFormatting.GRAY));
	}
}
