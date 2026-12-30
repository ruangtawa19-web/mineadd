package com.mineadd.item.gear;

import net.minecraft.world.item.component.TooltipDisplay;
import java.util.function.Consumer;
import com.mineadd.Balance;
import com.mineadd.entity.ArcaneFxEntity;
import com.mineadd.item.BeginnerWandItem;
import com.mineadd.magic.Streak;
import com.mineadd.magic.Vitals;
import com.mineadd.net.HitPayload;
import com.mineadd.registry.ModParticles;
import com.mineadd.registry.ModParticles.Element;
import com.mineadd.registry.ModSounds;
import com.mineadd.showcase.Fx;
import com.mineadd.showcase.Showcase;
import java.util.List;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Tongkat elemen: satu sihir lewat klik kanan, dibayar dengan mana yang sama dengan Tongkat Pemula. */
public class StaffItem extends Item {
	/** @return false kalau tidak jadi dirapal; mana tidak terpakai */
	interface Spell {
		boolean cast(ServerLevel level, ServerPlayer player);
	}

	private final int mana;
	private final Spell spell;

	StaffItem(int mana, Spell spell, Properties properties) {
		super(properties);
		this.mana = mana;
		this.spell = spell;
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (player instanceof ServerPlayer sp && cast(sp)) {
			player.swing(hand, player.getItemInHand(hand).getAttackAnimation(), true); // dari server: client tidak tahu sihirnya jadi keluar atau tidak
		}
		return InteractionResult.CONSUME;
	}

	public boolean cast(ServerPlayer player) {
		ServerLevel level = player.level();
		Vitals vitals = Vitals.of(player);
		boolean free = player.getAbilities().instabuild;
		if (Showcase.isRunning(level) || vitals.busy()) {
			return false;
		}
		if (!free && vitals.mana() < mana) {
			player.sendOverlayMessage(Component.translatable("mineadd.staff.no_mana", (int) vitals.mana(), mana));
			return false;
		}
		if (!spell.cast(level, player)) {
			player.sendOverlayMessage(Component.translatable("mineadd.skill.no_target"));
			return false;
		}
		vitals.pay(player, mana, 0, Balance.TEMPO);
		Streak.of(player).link(player, getDescriptionId());
		HitPayload.send(player, HitPayload.SKILL);
		return true;
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay shown, Consumer<Component> lines, TooltipFlag flag) {
		Gear.tip(this, lines, mana);
		WandItem.describe(this, lines);
	}

	/** Damage bawaan tongkat ini sudah termasuk tingkatnya, jadi tidak dikuatkan lagi oleh Wands. */
	private static void hurt(ServerLevel level, ServerPlayer player, LivingEntity target, float damage) {
		target.hurtOrSimulate(level.damageSources().indirectMagic(player, player), damage);
	}

	/** Titik yang ditunjuk: badan musuh yang dibidik, atau dinding. */
	private static Vec3 aim(ServerLevel level, ServerPlayer player) {
		LivingEntity target = BeginnerWandItem.aimed(level, player);
		Vec3 eye = player.getEyePosition();
		return target != null ? target.getBoundingBox().getCenter() : level.clip(new ClipContext(eye, eye.add(player.getLookAngle().scale(GearBalance.STAFF_RANGE)),
				ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getLocation();
	}

	private static boolean sees(ServerLevel level, ServerPlayer player, Vec3 from, LivingEntity to) {
		return level.clip(new ClipContext(from, to.getBoundingBox().getCenter(), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getType() == HitResult.Type.MISS;
	}

	private static void trail(ServerLevel level, Vec3 from, Vec3 to, ParticleOptions type, double gap) {
		Vec3 path = to.subtract(from);
		int steps = Math.max(1, (int) (path.length() / gap));
		for (int i = 0; i <= steps; i++) {
			Fx.burst(level, from.add(path.scale((double) i / steps)), type, 1, 0.05, 0.01);
		}
	}

	/** Semburan salju di depan: banyak sasaran, jarak dekat, melambatkan. */
	static boolean frost(ServerLevel level, ServerPlayer player) {
		Vec3 tip = BeginnerWandItem.tip(player), look = player.getLookAngle(), eye = player.getEyePosition();
		for (int i = 0; i < 40; i++) {
			Vec3 out = look.add(level.getRandom().nextGaussian() * 0.22, level.getRandom().nextGaussian() * 0.14, level.getRandom().nextGaussian() * 0.22);
			level.sendParticles(i % 4 == 0 ? ModParticles.SHARD : ModParticles.FLAKE, tip.x, tip.y, tip.z, 0, out.x, out.y, out.z, 0.35 + level.getRandom().nextDouble() * 0.35);
		}
		for (LivingEntity foe : WeaponItem.foes(level, eye, GearBalance.FROST_RANGE, player)) {
			Vec3 at = foe.getBoundingBox().getCenter();
			if (at.subtract(eye).normalize().dot(look) > GearBalance.FROST_CONE && sees(level, player, eye, foe)) {
				hurt(level, player, foe, GearBalance.FROST_DAMAGE);
				foe.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, GearBalance.FROST_SLOW, 2), player);
				Fx.hit(level, at, Element.FROST, 1);
			}
		}
		Fx.cast(level, player, tip, Element.FROST);
		Fx.sound(level, tip, ModSounds.SPIKE, 0.9f, 1.1f);
		return true;
	}

	/** Bola bara: meledak di titik yang ditunjuk dan membakar. */
	static boolean ember(ServerLevel level, ServerPlayer player) {
		Vec3 at = aim(level, player);
		trail(level, BeginnerWandItem.tip(player), at, ModParticles.EMBER, 0.3);
		for (LivingEntity foe : WeaponItem.foes(level, at, GearBalance.EMBER_RADIUS, player)) {
			hurt(level, player, foe, GearBalance.EMBER_DAMAGE);
			foe.igniteForTicks(GearBalance.EMBER_BURN);
		}
		Fx.hit(level, at, Element.FIRE, 2.4);
		Fx.burst(level, at, ModParticles.CINDER, 26, 0.6, 0.22);
		Fx.cast(level, player, BeginnerWandItem.tip(player), Element.FIRE);
		Fx.shake(level, at, 9, 0.25f, 7);
		return true;
	}

	/** Petir dari atas ke musuh yang dibidik; yang berdiri di dekatnya ikut tersambar. */
	static boolean storm(ServerLevel level, ServerPlayer player) {
		LivingEntity target = BeginnerWandItem.aimed(level, player);
		if (target == null) {
			return false;
		}
		Vec3 at = target.getBoundingBox().getCenter(), from = at.add(0, 7, 0);
		for (int i = 0; i < 7; i++) {
			// Garis patah-patah, dua cabang
			Vec3 to = i == 6 ? at : at.add(level.getRandom().nextGaussian() * 0.5, 6 - i, level.getRandom().nextGaussian() * 0.5);
			trail(level, from, to, ModParticles.SPARK, 0.18);
			from = to;
		}
		hurt(level, player, target, GearBalance.STORM_DAMAGE);
		for (LivingEntity foe : WeaponItem.foes(level, at, GearBalance.STORM_RADIUS, target)) {
			hurt(level, player, foe, GearBalance.STORM_DAMAGE / 2);
			trail(level, at, foe.getBoundingBox().getCenter(), ModParticles.SPARK, 0.25);
		}
		Fx.cast(level, player, BeginnerWandItem.tip(player), Element.STORM);
		ArcaneFxEntity.sigil(level, ArcaneFxEntity.Kind.SIGIL_SKY, Element.STORM, at.add(0, 7, 0), 1.8f, 18);
		Fx.hit(level, at, Element.STORM, 2);
		Fx.shock(level, target.position(), Element.STORM, GearBalance.STORM_RADIUS);
		Fx.sound(level, at, ModSounds.blast(Element.STORM), 0.9f, 1.1f);
		Fx.shake(level, at, 9, 0.25f, 6);
		return true;
	}

	/** Hisap jiwa: satu musuh, nyawanya pindah ke pemain. */
	static boolean umbra(ServerLevel level, ServerPlayer player) {
		LivingEntity target = BeginnerWandItem.aimed(level, player);
		if (target == null) {
			return false;
		}
		Vec3 at = target.getBoundingBox().getCenter();
		hurt(level, player, target, GearBalance.UMBRA_DAMAGE);
		player.heal(GearBalance.UMBRA_HEAL);
		trail(level, BeginnerWandItem.tip(player), at, ModParticles.SMOKE, 0.5);
		WeaponItem.drain(level, at, player, 16);
		Fx.cast(level, player, BeginnerWandItem.tip(player), Element.SHADOW);
		Fx.hit(level, at, Element.SHADOW, 1.4);
		Fx.sound(level, at, ModSounds.DRAIN, 1, 1);
		return true;
	}
}
