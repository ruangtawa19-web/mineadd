package com.mineadd.magic;

import com.mineadd.Balance;
import com.mineadd.level.Levels;
import com.mineadd.magic.craft.Blow;
import com.mineadd.magic.art.Rank;
import com.mineadd.net.HitPayload;
import com.mineadd.registry.ModParticles.Element;
import com.mineadd.registry.ModSounds;
import com.mineadd.showcase.Fx;
import java.util.Map;
import java.util.WeakHashMap;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.arrow.ThrownTrident;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * Tangkis: jendela waktu pendek; serangan dari depan yang datang di dalamnya batal, panah dan proyektil berbalik ke penembaknya, dan penyerang jarak dekat goyah.
 * Rank senjata harus sama atau di atas rank musuh ({@link Grade}); kalau di bawahnya, tangkisan tetap jadi tapi senjatanya cepat habis.
 * Mendarat di dalam jendela itu menghapus damage jatuh. Meleset = harus menunggu sebentar, jadi menekan tombolnya terus-menerus tidak melindungi.
 */
public final class Parry {
	private static final double FRONT = -0.1, NEAR = 5;
	/** Akhir jendela tiap pemain, dalam waktu dunia. */
	private static final Map<ServerPlayer, Long> OPEN = new WeakHashMap<>();
	private static final Map<ServerPlayer, Long> FLASHED = new WeakHashMap<>();

	private Parry() {}

	public static void register() {
		ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> !(entity instanceof ServerPlayer player) || !stops(player, source));
	}

	/** Semua jenis senjata di tangan utama bisa menangkis. */
	public static boolean holds(Player player) {
		return Weapon.of(player.getMainHandItem()) != null;
	}

	static boolean raise(ServerLevel level, ServerPlayer player) {
		if (!holds(player) || !Vitals.of(player).spend(player, Skill.PARRY)) {
			return false;
		}
		player.stopUsingItem();
		OPEN.put(player, level.getGameTime() + Balance.PARRY_WINDOW);
		Fx.sound(level, player.position(), ModSounds.CUT, 0.4f, 1.6f);
		return true;
	}

	/** @return true kalau serangan ini tertangkis dan tidak melukai */
	private static boolean stops(ServerPlayer player, DamageSource source) {
		ServerLevel level = player.level();
		if (level.getGameTime() > OPEN.getOrDefault(player, Long.MIN_VALUE) || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
			return false;
		}
		Vec3 from = source.getSourcePosition(), front = Vec3.directionFromRotation(0, player.getYRot());
		if (from == null ? !source.is(DamageTypeTags.IS_FALL) : from.subtract(player.position()).multiply(1, 0, 1).normalize().dot(front) < FRONT) {
			return false;
		}
		Long before = FLASHED.put(player, level.getGameTime());
		if (before == null || before != level.getGameTime()) { // beberapa serangan di tick yang sama cukup satu hadiah
			success(level, player, from == null ? player.position().add(0, 0.2, 0) : player.getEyePosition().add(front.scale(0.9)).add(0, -0.25, 0));
		}
		if (from != null) {
			wear(level, player, source.getEntity() instanceof LivingEntity foe ? foe : null);
		}
		if (source.getDirectEntity() instanceof Projectile shot) {
			// Menunggu satu tick: panah yang gagal melukai lebih dulu dipantulkan pelan oleh game
			Later.run(level, 1, () -> reflect(player, shot, source.getEntity()));
		} else if (source.getEntity() instanceof LivingEntity foe && foe != player && foe.distanceTo(player) <= NEAR + foe.getBbWidth() / 2) {
			Later.run(level, 1, () -> stagger(player, foe));
		}
		return true;
	}

	private static void success(ServerLevel level, ServerPlayer player, Vec3 at) {
		Fx.hit(level, at, Element.STEEL, 0.6); // dekat sekali dengan mata pemain, jangan menutupi layar
		Fx.burst(level, at, Element.STEEL.bit, 12, 0.15, 0.35);
		Fx.burst(level, at, Element.STEEL.streak, 10, 0.1, 0.45);
		Fx.sound(level, at, ModSounds.READY, 0.7f, 1.5f);
		HitPayload.send(player, HitPayload.FINISHER);
		Vitals vitals = Vitals.of(player);
		vitals.protect(Balance.PARRY_SAFE);
		vitals.reward(player, Balance.PARRY_REWARD);
		Streak.of(player).landed(player);
		Streak.of(player).link(player, Skill.PARRY.id());
		player.resetFallDistance();
	}

	/** Adu rank: di bawah rank musuh, senjata terkikis banyak sekali tangkis. */
	private static void wear(ServerLevel level, ServerPlayer player, LivingEntity foe) {
		ItemStack stack = player.getMainHandItem();
		Rank own = Grade.of(stack), other = Grade.of(foe);
		int over = other.ordinal() - own.ordinal();
		if (over <= 0) {
			stack.hurtAndBreak(1, player, EquipmentSlot.MAINHAND);
			return;
		}
		player.sendOverlayMessage(Component.translatable(stack.isDamageableItem() ? "mineadd.parry.worn" : "mineadd.parry.strained", other.name(), own.name()).withColor(0xF4715C));
		Fx.sound(level, player.position(), SoundEvents.ITEM_BREAK.value(), 0.6f, 0.7f);
		if (stack.isDamageableItem()) {
			stack.hurtAndBreak(Mth.ceil(stack.getMaxDamage() * Balance.PARRY_WEAR[over - 1]), player, EquipmentSlot.MAINHAND);
		} else {
			Vitals.of(player).strain(player, Balance.PARRY_REWARD + Balance.PARRY_STRAIN * over); // hadiah tangkisannya juga batal
		}
	}

	private static void reflect(ServerPlayer player, Projectile shot, net.minecraft.world.entity.Entity shooter) {
		if (!shot.isAlive() || !player.isAlive() || shot instanceof ThrownTrident) { // trisula tetap milik pelemparnya
			return;
		}
		Vec3 from = player.getEyePosition().add(player.getLookAngle().scale(1.2));
		Vec3 to = shooter instanceof LivingEntity foe && foe.isAlive() && foe != player ? foe.getBoundingBox().getCenter().subtract(from) : player.getLookAngle().scale(8);
		shot.setOwner(player);
		shot.setPos(from);
		// Sedikit ke atas menurut jaraknya, supaya panah yang jatuh tetap sampai
		shot.shoot(to.x, to.y + to.horizontalDistance() * 0.06, to.z, 2.4f, 0);
		shot.syncVelocity = true;
	}

	private static void stagger(ServerPlayer player, LivingEntity foe) {
		if (!foe.isAlive() || !player.isAlive()) {
			return;
		}
		if (!Levels.isBoss(foe)) {
			Vec3 away = foe.position().subtract(player.position());
			foe.knockback(0.9, -away.x, -away.z, foe.damageSources().generic(), 0);
			foe.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, Balance.PARRY_STAGGER, 3), player);
			foe.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, Balance.PARRY_STAGGER, 1), player);
		}
		if (!(foe instanceof Player)) {
			foe.setInvulnerableTime(0);
			foe.hurtOrSimulate(player.damageSources().indirectMagic(player, player), Balance.PARRY_COUNTER * Blow.weapon(player));
		}
	}
}
