package com.mineadd.item;

import net.minecraft.world.item.component.TooltipDisplay;
import java.util.function.Consumer;
import com.mineadd.Balance;
import com.mineadd.entity.ArcaneFxEntity;
import com.mineadd.dungeon.Prologue;
import com.mineadd.entity.CompanionEntity;
import com.mineadd.combat.Crits;
import com.mineadd.magic.BasicMagic;
import com.mineadd.magic.Finisher;
import com.mineadd.magic.Skill;
import com.mineadd.magic.Streak;
import com.mineadd.magic.Vitals;
import com.mineadd.magic.Wands;
import com.mineadd.magic.craft.ElementFx;
import com.mineadd.net.HitPayload;
import com.mineadd.net.MovePayload;
import com.mineadd.registry.ModParticles;
import com.mineadd.registry.ModParticles.Element;
import com.mineadd.registry.ModSounds;
import com.mineadd.showcase.Fx;
import com.mineadd.showcase.Showcase;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

/** Tongkat Pemula: ketuk untuk enam sihir dasar beruntun, tahan lalu lepas untuk tombak elemen. Elemennya dari {@link BasicMagic}. */
public class BeginnerWandItem extends Item {
	public BeginnerWandItem(Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (level instanceof ServerLevel server && player instanceof ServerPlayer sp && Streak.of(sp).canStep(sp)) {
			if (isGate() && player.isShiftKeyDown()) {
				if (Showcase.isRunning(server)) {
					return InteractionResult.FAIL;
				}
				Streak.of(sp).hold(sp, 30); // klik kanan yang ditahan berulang sendiri
				Prologue.get(server.getServer()).toggle(sp);
			} else {
				strike(server, sp);
			}
			player.swing(hand, player.getItemInHand(hand).getAttackAnimation(), true); // dari server, supaya klik yang terlalu cepat tidak mengayun kosong
		}
		if (!isGate() || !player.isShiftKeyDown()) {
			player.startUsingItem(hand); // terus ditahan = mengisi tombak elemen
		}
		return InteractionResult.CONSUME;
	}

	/** Jongkok + klik kanan membuka dungeon, dan elemennya dipilih pemain. */
	public boolean isGate() {
		return true;
	}

	/** Tongkat jenis ini yang sedang dipegang; tangan utama menang. */
	public static ItemStack held(Player player) {
		return player.getMainHandItem().getItem() instanceof BeginnerWandItem ? player.getMainHandItem() : player.getOffhandItem();
	}

	public static boolean holds(Player player) {
		return held(player).getItem() instanceof BeginnerWandItem;
	}

	@Override
	public int getUseDuration(ItemStack stack, LivingEntity user) {
		return 72000;
	}

	@Override
	public ItemUseAnimation getUseAnimation(ItemStack stack) {
		return ItemUseAnimation.SPEAR; // tongkat diangkat di atas bahu
	}

	/** Satu rapalan dari rantai enam pukulan. @return pukulan ke berapa */
	public static int strike(ServerLevel level, ServerPlayer player) {
		Streak streak = Streak.of(player);
		int step = streak.advance(player, Balance.WAND_TEMPO);
		boolean finisher = Finisher.at(step);
		Element element = BasicMagic.of(player, held(player));
		float power = Wands.power(player, element, null);

		Vec3 eye = player.getEyePosition(), dir = player.getLookAngle();
		Vec3 end = wall(level, player, eye, dir);
		LivingEntity hit = aimed(level, player);
		Vec3 to = hit != null ? hit.getBoundingBox().getCenter() : end;
		Vec3 tip = tip(player), side = right(player), up = side.cross(dir);
		double bend = Math.min(1.4, to.distanceTo(tip) * 0.2);
		// Tiap langkah punya jalur cahaya sendiri: lurus, dua lengkung, tiga lurus, dari atas, silang, lalu semuanya
		List<Vec3> bends = switch (step) {
			case 1 -> List.of(Vec3.ZERO);
			case 2 -> List.of(side.scale(bend), side.scale(-bend));
			case 3 -> List.of(Vec3.ZERO, new Vec3(0, 0.5, 0), new Vec3(0, -0.5, 0));
			case 4 -> List.of(up.scale(bend * 1.3), up.scale(bend * 0.5));
			case 5 -> List.of(side.add(up).scale(bend * 0.8), side.subtract(up).scale(-bend * 0.8), side.subtract(up).scale(bend * 0.8), side.add(up).scale(-bend * 0.8));
			default -> List.of(Vec3.ZERO, side.scale(bend), side.scale(-bend), up.scale(bend), up.scale(-bend));
		};
		bends.forEach(way -> Fx.arc(level, tip, to, way, element));
		ArcaneFxEntity.sigilHand(level, player, element, tip, finisher ? 0.5f : 0.34f, finisher ? 12 : 9, false);
		Fx.sound(level, player.position(), ModSounds.SWING, 0.7f, 0.9f + step * 0.09f);
		if (hit != null) {
			Vitals.of(player).gainMana(Balance.MANA_PER_HIT);
			Crits.withElement(element, false, () -> hit.hurtOrSimulate(level.damageSources().indirectMagic(player, player), Balance.COMBO_DAMAGE[step - 1] * power));
			Fx.hit(level, to, element, 0.8 + step * 0.08);
			if (finisher) {
				BasicMagic.touch(player, hit, element);
			}
		}
		if (finisher) {
			Finisher.choose(player).land(level, player, hit, to, Balance.WAND_RANGE, Balance.WAND_FINISH * power, element, step);
			if (step == Streak.LENGTH) {
				streak.hold(player, Balance.WAND_END_TEMPO);
			}
		} else {
			MovePayload.send(player, "staff" + (step == 1 || step == 5 ? 1 : 2));
		}
		// Dikirim sesudah damage supaya sentakan mundur menggantikan sentakan kena
		HitPayload.send(player, HitPayload.step(step));
		return step;
	}

	@Override
	public void onUseTick(Level level, LivingEntity user, ItemStack stack, int left) {
		int held = getUseDuration(stack, user) - left;
		if (!(level instanceof ServerLevel server) || !(user instanceof ServerPlayer player) || held < 5) {
			return; // ketukan biasa belum terhitung mengisi
		}
		if (!Vitals.of(player).ready(player, Skill.LANCE)) {
			player.stopUsingItem();
			return;
		}
		Vec3 tip = tip(player);
		Element element = BasicMagic.of(player, stack);
		if (held == 5) {
			ArcaneFxEntity.sigilHand(server, player, element, tip, 0.8f, 20 * 60, true);
		}
		if (held == Balance.LANCE_CHARGE) {
			Fx.hit(server, tip, element, 0.45);
			Fx.sound(server, tip, ModSounds.FULL, 1, 1);
		} else if (held < Balance.LANCE_CHARGE && held % 2 == 0) {
			// Butiran terhisap ke ujung tongkat, makin rapat menjelang penuh
			double radius = 1.1 - 0.7 * held / Balance.LANCE_CHARGE;
			for (int i = 0; i < 3; i++) {
				Vec3 out = Vec3.directionFromRotation(held * 23 + i * 50, held * 31 + i * 120).scale(radius);
				server.sendParticles(ElementFx.of(element).main, tip.x + out.x, tip.y + out.y, tip.z + out.z, 0, -out.x, -out.y, -out.z, 0.12);
			}
			if (held % 6 == 0) {
				Fx.sound(server, tip, ModSounds.CHARGE, 0.6f, 0.7f + 0.04f * held);
			}
		} else if (held % 5 == 0) {
			Fx.burst(server, tip, ElementFx.of(element).second, 1, 0.15, 0.01);
		}
	}

	@Override
	public boolean releaseUsing(ItemStack stack, Level level, LivingEntity user, int left) {
		if (level instanceof ServerLevel server && user instanceof ServerPlayer player
				&& getUseDuration(stack, user) - left >= Balance.LANCE_CHARGE) {
			lance(server, player);
			return true;
		}
		return false;
	}

	/** Tombak elemen: menembus semua musuh segaris sampai dinding. @return jumlah yang kena, -1 kalau skill belum siap */
	public static int lance(ServerLevel level, ServerPlayer player) {
		if (!Vitals.of(player).spend(player, Skill.LANCE)) {
			return -1;
		}
		MovePayload.send(player, Skill.LANCE.id());
		Streak.of(player).link(player, Skill.LANCE.id());
		Streak.of(player).hold(player, Balance.WAND_END_TEMPO);
		Vec3 eye = player.getEyePosition(), dir = player.getLookAngle(), end = wall(level, player, eye, dir), tip = tip(player);
		Element element = BasicMagic.of(player, held(player));
		float damage = Balance.LANCE_DAMAGE * Wands.power(player, element, null);
		int count = 0;
		for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, new AABB(eye, end).inflate(Balance.LANCE_WIDTH), BeginnerWandItem::canHurt)) {
			if (target.getBoundingBox().inflate(Balance.LANCE_WIDTH / 2).clip(eye, end).isPresent()) {
				Crits.withElement(element, false, () -> target.hurtOrSimulate(level.damageSources().indirectMagic(player, player), damage));
				Fx.hit(level, target.getBoundingBox().getCenter(), element, 1.2);
				BasicMagic.touch(player, target, element);
				count++;
			}
		}
		// Dua untai melilit batang tombak
		Vec3 path = end.subtract(tip), side = right(player), up = side.cross(dir);
		ElementFx fx = ElementFx.of(element);
		Fx.arc(level, tip, end, Vec3.ZERO, element);
		int steps = Math.max(1, (int) (path.length() / 0.45));
		for (int i = 0; i <= steps; i++) {
			double turn = i * 0.55, wide = 0.45 * Math.min(1, i / 6.0);
			Vec3 around = side.scale(Math.cos(turn) * wide).add(up.scale(Math.sin(turn) * wide)), on = tip.add(path.scale((double) i / steps));
			Fx.burst(level, on.add(around), fx.main, 1, 0, 0);
			Fx.burst(level, on.subtract(around), i % 3 == 0 ? fx.second : fx.main, 1, 0, 0);
		}
		Fx.hit(level, end, element, 2);
		Finisher.ground(level, player, player.position().add(0, 0.5, 0), element, 2.2);
		Fx.sound(level, player.position(), ModSounds.LANCE, 1, 1);
		Fx.shake(level, player.position(), 12, 0.35f, 10);
		HitPayload.send(player, HitPayload.LANCE);
		return count;
	}

	/** Musuh yang sedang dibidik, null kalau tidak ada. */
	public static LivingEntity aimed(ServerLevel level, Player player) {
		Vec3 eye = player.getEyePosition(), end = wall(level, player, eye, player.getLookAngle());
		EntityHitResult hit = ProjectileUtil.getEntityHitResult(level, player, eye, end,
				new AABB(eye, end).inflate(1 + Balance.WAND_AIM_ASSIST), BeginnerWandItem::canHurt, (float) Balance.WAND_AIM_ASSIST);
		return hit == null ? null : (LivingEntity) hit.getEntity();
	}

	public static boolean canHurt(Entity e) {
		return e instanceof LivingEntity && e.isAlive() && !(e instanceof Player) && !(e instanceof CompanionEntity);
	}

	/** Titik terjauh yang dicapai sihir; dinding menghentikannya. */
	private static Vec3 wall(ServerLevel level, Player player, Vec3 eye, Vec3 dir) {
		return level.clip(new ClipContext(eye, eye.add(dir.scale(Balance.WAND_RANGE)),
				ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getLocation();
	}

	private static Vec3 right(Player player) {
		return Vec3.directionFromRotation(0, player.getYRot() + 90);
	}

	/** Ujung tongkat di tangan kanan. */
	public static Vec3 tip(Player player) {
		return player.getEyePosition().add(player.getLookAngle().scale(0.8)).add(right(player).scale(0.35)).add(0, -0.3, 0);
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay shown, Consumer<Component> lines, TooltipFlag flag) {
		attacks(lines);
		lines.accept(Component.translatable("mineadd.basic.change").withStyle(ChatFormatting.LIGHT_PURPLE));
		lines.accept(Component.translatable("item.mineadd.wand_beginner.tip4", Component.keybind("key.mineadd.quick1"), Component.keybind("key.mineadd.quick2"),
				Component.keybind("key.mineadd.combos")).withStyle(ChatFormatting.LIGHT_PURPLE));
		lines.accept(Component.translatable("item.mineadd.wand_beginner.tip2").withStyle(ChatFormatting.GRAY));
	}

	/** Penjelasan serangan biasa, sama untuk semua tongkat jenis ini. */
	protected static void attacks(Consumer<Component> lines) {
		for (String key : List.of("item.mineadd.wand_beginner.tip1", "mineadd.combo.tip", "item.mineadd.wand_beginner.tip3")) {
			lines.accept(Component.translatable(key).withStyle(ChatFormatting.LIGHT_PURPLE));
		}
	}
}
