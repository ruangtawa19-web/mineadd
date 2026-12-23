package com.mineadd.item;

import com.mineadd.Balance;
import com.mineadd.dungeon.Prologue;
import com.mineadd.entity.CompanionEntity;
import com.mineadd.magic.Skill;
import com.mineadd.magic.Vitals;
import com.mineadd.net.HitPayload;
import com.mineadd.registry.ModItems;
import com.mineadd.registry.ModParticles;
import com.mineadd.registry.ModParticles.Element;
import com.mineadd.showcase.Fx;
import com.mineadd.showcase.Showcase;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Tongkat Pemula: ketuk untuk tiga pukulan beruntun, tahan lalu lepas untuk Tombak Bintang. */
public class BeginnerWandItem extends Item {
	public BeginnerWandItem(Properties properties) {
		super(properties);
	}

	/** Rantai pukulan tiap pemain. Hanya dipakai di thread server. */
	private static final class Chain {
		int step;
		long last = Long.MIN_VALUE / 2;
	}

	private static final Map<Player, Chain> CHAINS = new WeakHashMap<>();

	/** Dipanggil saat server berhenti: jam dunia berikutnya mulai dari angka lain. */
	public static void clearAll() {
		CHAINS.clear();
	}

	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		player.getCooldowns().addCooldown(this, Balance.WAND_COOLDOWN);
		if (level instanceof ServerLevel server && player instanceof ServerPlayer sp) {
			if (Showcase.isRunning(server)) {
				return InteractionResultHolder.fail(stack);
			}
			if (player.isShiftKeyDown()) {
				Prologue.get(server.getServer()).toggle(sp);
			} else {
				strike(server, sp);
			}
		}
		if (!player.isShiftKeyDown()) {
			player.startUsingItem(hand); // terus ditahan = mengisi Tombak Bintang
		}
		return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
	}

	@Override
	public int getUseDuration(ItemStack stack, LivingEntity user) {
		return 72000;
	}

	@Override
	public UseAnim getUseAnimation(ItemStack stack) {
		return UseAnim.SPEAR; // tongkat diangkat di atas bahu
	}

	/** Satu rapalan dari rantai tiga pukulan. @return pukulan ke berapa */
	public static int strike(ServerLevel level, ServerPlayer player) {
		Chain chain = CHAINS.computeIfAbsent(player, p -> new Chain());
		long now = level.getGameTime();
		chain.step = now - chain.last <= Balance.COMBO_WINDOW && chain.step < HitPayload.FINISHER ? chain.step + 1 : 1;
		chain.last = now;
		boolean finisher = chain.step == HitPayload.FINISHER;
		if (finisher) {
			player.getCooldowns().addCooldown(ModItems.WAND_BEGINNER, Balance.COMBO_END_COOLDOWN);
		}

		Vec3 eye = player.getEyePosition(), dir = player.getLookAngle();
		Vec3 end = wall(level, player, eye, dir);
		LivingEntity hit = aimed(level, player);
		Vec3 to = hit != null ? hit.getBoundingBox().getCenter() : end;
		Vec3 tip = tip(player), side = right(player);
		switch (chain.step) {
			case 1 -> Fx.line(level, tip, to);
			case 2 -> {
				double bend = Math.min(1.4, to.distanceTo(tip) * 0.2);
				Fx.arc(level, tip, to, side.scale(bend));
				Fx.arc(level, tip, to, side.scale(-bend));
			}
			default -> {
				Fx.line(level, tip, to);
				Fx.arc(level, tip, to, new Vec3(0, 0.5, 0));
				Fx.arc(level, tip, to, new Vec3(0, -0.5, 0));
			}
		}
		Fx.sound(level, player.position(), SoundEvents.EVOKER_CAST_SPELL, 0.8f, 1.3f + chain.step * 0.2f);
		if (hit != null) {
			Vitals.of(player).gainMana(Balance.MANA_PER_HIT);
			hit.hurt(level.damageSources().indirectMagic(player, player), Balance.COMBO_DAMAGE[chain.step - 1]);
			Fx.arcane(level, to, 8, 0.25, 0.12);
			Fx.sound(level, to, SoundEvents.AMETHYST_BLOCK_BREAK, 1, 1 + chain.step * 0.15f);
		}
		if (finisher) {
			for (LivingEntity near : level.getEntitiesOfClass(LivingEntity.class, AABB.ofSize(to, 1, 1, 1).inflate(Balance.COMBO_SPLASH_RADIUS), BeginnerWandItem::canHurt)) {
				if ((hit == null || near != hit) && near.getBoundingBox().getCenter().distanceTo(to) <= Balance.COMBO_SPLASH_RADIUS) {
					near.hurt(level.damageSources().indirectMagic(player, player), Balance.COMBO_SPLASH_DAMAGE);
				}
			}
			Fx.hit(level, to, Element.ARCANE, 1.7);
			ground(level, player, to, Balance.COMBO_SPLASH_RADIUS);
			Fx.sound(level, to, SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, 0.7f, 1.4f);
		} else if (hit != null) {
			Fx.hit(level, to, Element.ARCANE, 0.8 + chain.step * 0.1);
		}
		// Dikirim sesudah damage supaya sentakan mundur menggantikan sentakan kena
		HitPayload.send(player, chain.step);
		return chain.step;
	}

	@Override
	public void onUseTick(Level level, LivingEntity user, ItemStack stack, int left) {
		int held = getUseDuration(stack, user) - left;
		if (!(level instanceof ServerLevel server) || !(user instanceof ServerPlayer player) || held < 5) {
			return; // ketukan biasa belum terhitung mengisi
		}
		if (Showcase.isRunning(server) || !Vitals.of(player).ready(player, Skill.LANCE)) {
			player.stopUsingItem();
			return;
		}
		Vec3 tip = tip(player);
		if (held == Balance.LANCE_CHARGE) {
			Fx.hit(server, tip, Element.ARCANE, 0.45);
			Fx.sound(server, tip, SoundEvents.AMETHYST_BLOCK_CHIME, 1.5f, 1.6f);
		} else if (held < Balance.LANCE_CHARGE && held % 2 == 0) {
			// Butiran terhisap ke ujung tongkat, makin rapat menjelang penuh
			double radius = 1.1 - 0.7 * held / Balance.LANCE_CHARGE;
			for (int i = 0; i < 3; i++) {
				Vec3 out = Vec3.directionFromRotation(held * 23 + i * 50, held * 31 + i * 120).scale(radius);
				server.sendParticles(ModParticles.ARCANE, tip.x + out.x, tip.y + out.y, tip.z + out.z, 0, -out.x, -out.y, -out.z, 0.12);
			}
			if (held % 6 == 0) {
				Fx.sound(server, tip, SoundEvents.AMETHYST_BLOCK_HIT, 0.7f, 0.7f + 0.04f * held);
			}
		} else if (held % 5 == 0) {
			Fx.burst(server, tip, ModParticles.RUNE, 1, 0.15, 0.01);
		}
	}

	@Override
	public void releaseUsing(ItemStack stack, Level level, LivingEntity user, int left) {
		if (level instanceof ServerLevel server && user instanceof ServerPlayer player && !Showcase.isRunning(server)
				&& getUseDuration(stack, user) - left >= Balance.LANCE_CHARGE) {
			lance(server, player);
		}
	}

	/** Tombak Bintang: menembus semua musuh segaris sampai dinding. @return jumlah yang kena, -1 kalau skill belum siap */
	public static int lance(ServerLevel level, ServerPlayer player) {
		if (!Vitals.of(player).spend(player, Skill.LANCE)) {
			return -1;
		}
		CHAINS.computeIfAbsent(player, p -> new Chain()).step = 0;
		player.getCooldowns().addCooldown(ModItems.WAND_BEGINNER, Balance.COMBO_END_COOLDOWN);
		Vec3 eye = player.getEyePosition(), dir = player.getLookAngle(), end = wall(level, player, eye, dir), tip = tip(player);
		int count = 0;
		for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, new AABB(eye, end).inflate(Balance.LANCE_WIDTH), BeginnerWandItem::canHurt)) {
			if (target.getBoundingBox().inflate(Balance.LANCE_WIDTH / 2).clip(eye, end).isPresent()) {
				target.hurt(level.damageSources().indirectMagic(player, player), Balance.LANCE_DAMAGE);
				Fx.hit(level, target.getBoundingBox().getCenter(), Element.ARCANE, 1.2);
				count++;
			}
		}
		// Dua untai melilit batang tombak
		Vec3 path = end.subtract(tip), side = right(player), up = side.cross(dir);
		Fx.line(level, tip, end);
		int steps = Math.max(1, (int) (path.length() / 0.45));
		for (int i = 0; i <= steps; i++) {
			double turn = i * 0.55, wide = 0.45 * Math.min(1, i / 6.0);
			Vec3 around = side.scale(Math.cos(turn) * wide).add(up.scale(Math.sin(turn) * wide)), on = tip.add(path.scale((double) i / steps));
			Fx.burst(level, on.add(around), ModParticles.ARCANE, 1, 0, 0);
			Fx.burst(level, on.subtract(around), i % 3 == 0 ? ModParticles.RUNE : ModParticles.ARCANE, 1, 0, 0);
		}
		Fx.hit(level, end, Element.ARCANE, 2);
		ground(level, player, player.position().add(0, 0.5, 0), 2.2);
		Fx.sound(level, player.position(), SoundEvents.WARDEN_SONIC_BOOM, 0.6f, 1.7f);
		Fx.sound(level, end, SoundEvents.AMETHYST_CLUSTER_BREAK, 1.5f, 0.8f);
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

	/** Gelombang di lantai di bawah titik itu, kalau lantainya dekat. */
	private static void ground(ServerLevel level, Player player, Vec3 at, double radius) {
		HitResult floor = level.clip(new ClipContext(at, at.add(0, -3, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
		if (floor.getType() == HitResult.Type.BLOCK) {
			Fx.shock(level, floor.getLocation(), Element.ARCANE, radius);
		}
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
		lines.add(Component.translatable("item.mineadd.wand_beginner.tip1").withStyle(ChatFormatting.LIGHT_PURPLE));
		lines.add(Component.translatable("item.mineadd.wand_beginner.tip3").withStyle(ChatFormatting.LIGHT_PURPLE));
		lines.add(Component.translatable("item.mineadd.wand_beginner.tip4", Component.keybind("key.mineadd.star_chain"), Component.keybind("key.mineadd.nova"),
				Component.keybind("key.mineadd.dodge")).withStyle(ChatFormatting.LIGHT_PURPLE));
		lines.add(Component.translatable("item.mineadd.wand_beginner.tip2").withStyle(ChatFormatting.GRAY));
	}
}
