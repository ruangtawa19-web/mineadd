package com.mineadd.cooking;

import com.mineadd.Mineadd;
import com.mineadd.magic.Vitals;
import com.mineadd.rune.Stat;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

/** Yang terjadi sesudah hidangan dimakan: pulih sedikit demi sedikit dan paling banyak satu buff makanan. Hidangan baru menggantikan yang lama. */
public final class Supper {
	/** buff = hidangan yang memberi buff sekarang, heal = hidangan yang sedang memulihkan, left = sisa tick pemulihannya. */
	private record State(Optional<Dish> buff, Optional<Dish> heal, int left) {
		static final Codec<State> CODEC = RecordCodecBuilder.create(i -> i.group(Dish.CODEC.optionalFieldOf("buff").forGetter(State::buff), Dish.CODEC.optionalFieldOf("heal").forGetter(State::heal),
				Codec.INT.fieldOf("left").forGetter(State::left)).apply(i, State::new));
	}

	/** Penanda buff makanan di layar, lengkap dengan sisa waktunya. Isinya dibaca dari hidangannya. */
	public static final Holder<MobEffect> EFFECT = Registry.registerForHolder(BuiltInRegistries.MOB_EFFECT, Mineadd.id("hidangan"), new MobEffect(MobEffectCategory.BENEFICIAL, 0xF0B050) {});
	private static final AttachmentType<State> STATE = AttachmentRegistry.<State>builder().persistent(State.CODEC).buildAndRegister(Mineadd.id("hidangan"));
	private static final int RAW_TICKS = 200, STEP = 10;

	private Supper() {}

	static void register() {
		ServerTickEvents.END_SERVER_TICK.register(server -> server.getPlayerList().getPlayers().forEach(Supper::tick));
	}

	static void eat(ServerPlayer player, Dish dish) {
		CookRules.Served served = CookRules.served(dish);
		if (served.cleanse() > 0) {
			cleanse(player, served.cleanse());
		}
		State old = player.getAttached(STATE);
		Optional<Dish> buff = old == null ? Optional.empty() : old.buff;
		if (served.buffTicks() > 0) {
			buff = Optional.of(dish);
			player.removeEffect(EFFECT); // yang lebih pendek juga harus menggantikan yang lama
			player.addEffect(new MobEffectInstance(EFFECT, served.buffTicks(), 0, false, false, true));
		}
		if (served.over() == 0) {
			restore(player, served, 1);
			player.setAttached(STATE, new State(buff, old == null ? Optional.empty() : old.heal, old == null ? 0 : old.left));
		} else {
			player.setAttached(STATE, new State(buff, Optional.of(dish), served.over()));
		}
		if (served.poison()) {
			player.addEffect(new MobEffectInstance(MobEffects.POISON, CookRules.rules().mobs().poison(), 0));
		}
		if (player.getRandom().nextFloat() < served.risk()) {
			player.addEffect(new MobEffectInstance(MobEffects.HUNGER, RAW_TICKS, 0));
		}
	}

	/** Efek buruk yang sedang berjalan dipendekkan. */
	private static void cleanse(ServerPlayer player, float share) {
		for (MobEffectInstance bad : List.copyOf(player.getActiveEffects())) {
			if (bad.getEffect().value().getCategory() == MobEffectCategory.HARMFUL && !bad.isInfiniteDuration()) {
				int left = Math.round(bad.getDuration() * (1 - share));
				player.removeEffect(bad.getEffect());
				if (left > 0) {
					player.addEffect(new MobEffectInstance(bad.getEffect(), left, bad.getAmplifier(), bad.isAmbient(), bad.isVisible(), bad.showIcon()));
				}
			}
		}
	}

	private static void restore(ServerPlayer player, CookRules.Served served, float share) {
		if (served.health() > 0) {
			player.heal(player.getMaxHealth() * served.health() / 100 * share);
		}
		Vitals vitals = Vitals.of(player);
		vitals.gainMana(Vitals.MAX * served.mana() / 100 * share);
		vitals.gainEnergy(Vitals.MAX * served.energy() / 100 * share);
	}

	private static void tick(ServerPlayer player) {
		State state = player.getAttached(STATE);
		if (state == null || !player.isAlive()) {
			return;
		}
		if (state.buff.isPresent()) {
			if (!player.hasEffect(EFFECT)) { // habis waktunya, atau dihapus susu
				state = new State(Optional.empty(), state.heal, state.left);
				player.setAttached(STATE, state);
			} else if (state.buff.get().count(Food.GINGER) > 0) {
				player.setTicksFrozen(0);
			}
		}
		if (state.left > 0) {
			int left = state.left - 1;
			if (left % STEP == 0) {
				CookRules.Served served = CookRules.served(state.heal.orElseThrow());
				restore(player, served, (float) STEP / Math.max(STEP, served.over()));
			}
			player.setAttached(STATE, new State(state.buff, left == 0 ? Optional.empty() : state.heal, left));
		} else if (state.buff.isEmpty()) {
			player.removeAttached(STATE);
		}
	}

	/** Buff makanan yang sedang berjalan. */
	public static Map<Stat, Float> buff(ServerPlayer player) {
		State state = player.getAttached(STATE);
		return state == null || state.buff.isEmpty() || !player.hasEffect(EFFECT) ? Map.of() : CookRules.served(state.buff.get()).buff();
	}
}
