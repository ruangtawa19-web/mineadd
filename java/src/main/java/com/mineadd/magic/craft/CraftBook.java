package com.mineadd.magic.craft;

import com.mineadd.Mineadd;
import com.mineadd.item.BeginnerWandItem;
import com.mineadd.magic.Vitals;
import com.mineadd.magic.Weapon;
import com.mineadd.net.HitPayload;
import com.mineadd.net.MovePayload;
import com.mineadd.registry.ModSounds;
import com.mineadd.showcase.Fx;
import com.mojang.serialization.Codec;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;
import java.util.stream.IntStream;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Empat slot racikan milik tiap pemain: tersimpan di dunia dan tetap ada sesudah mati. */
public final class CraftBook {
	public static final int SLOTS = 4;
	private static final double REACH = 8;
	private static final TagKey<Item> WANDS = TagKey.create(Registries.ITEM, Mineadd.id("wands"));
	private static final AttachmentType<Map<String, Formula>> SAVED = AttachmentRegistry.<Map<String, Formula>>builder()
			.persistent(Codec.unboundedMap(Codec.STRING, Formula.CODEC)).copyOnDeath().buildAndRegister(Mineadd.id("racikan"));
	/** Tick dunia saat tiap bentuk siap lagi. Per bentuk, bukan per slot, supaya empat racikan kembar tidak melewati jedanya. */
	private static final Map<ServerPlayer, long[]> READY = new WeakHashMap<>();

	private CraftBook() {}

	static void register() {
		ServerPlayNetworking.registerGlobalReceiver(CraftPayloads.Use.TYPE, (payload, context) -> use(context.player(), payload.slot()));
		ServerPlayNetworking.registerGlobalReceiver(CraftPayloads.Brew.TYPE, (payload, context) -> {
			if (atBench(context.player(), payload.pos())) {
				payload.formula().ifPresentOrElse(f -> brew(context.player(), payload.slot(), f), () -> unload(context.player(), payload.slot()));
			}
		});
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> sync(handler.player));
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> READY.clear());
	}

	/** @return null kalau slotnya kosong atau nomornya salah */
	public static Formula get(ServerPlayer player, int slot) {
		Map<String, Formula> saved = player.getAttached(SAVED);
		return saved == null ? null : saved.get(String.valueOf(slot));
	}

	/** formula null = kosongkan. */
	static void set(ServerPlayer player, int slot, Formula formula) {
		Map<String, Formula> next = new HashMap<>(player.getAttachedOrElse(SAVED, Map.of()));
		if (formula == null) {
			next.remove(String.valueOf(slot));
		} else {
			next.put(String.valueOf(slot), formula);
		}
		player.setAttached(SAVED, Map.copyOf(next));
		sync(player);
	}

	/** Benda di tangan cocok untuk racikan ini: tongkat untuk spell, senjata jarak dekat untuk skill. */
	public static boolean holds(Player player, Formula formula) {
		if (formula.shape().spell) {
			return player.isHolding(stack -> stack.is(WANDS));
		}
		Weapon weapon = Weapon.of(player.getMainHandItem());
		return weapon != null && weapon != Weapon.STAFF && weapon != Weapon.BOW && weapon != Weapon.CROSSBOW;
	}

	private static long[] ready(ServerPlayer player) {
		return READY.computeIfAbsent(player, p -> new long[Shape.values().length]);
	}

	static int cooldown(ServerPlayer player, Shape shape) {
		return (int) Math.max(0, ready(player)[shape.ordinal()] - player.server.overworld().getGameTime());
	}

	static void refill(ServerPlayer player) {
		READY.remove(player);
	}

	/** @return false kalau tidak jadi, tanpa biaya */
	public static boolean use(ServerPlayer player, int slot) {
		Formula formula = get(player, slot);
		if (formula == null || !player.isAlive() || player.isSpectator() || cooldown(player, formula.shape()) > 0) {
			return false;
		}
		Shape shape = formula.shape();
		if (!holds(player, formula)) {
			player.displayClientMessage(Component.translatable(shape.spell ? "mineadd.craft.need_wand" : "mineadd.craft.need_weapon"), true);
			return false;
		}
		if (!CraftCast.hasTarget(player, formula)) {
			player.displayClientMessage(Component.translatable("mineadd.skill.no_target"), true);
			return false;
		}
		if (!Vitals.of(player).pay(player, shape.spell ? formula.price() : 0, shape.spell ? 0 : formula.price())) {
			return false;
		}
		ready(player)[shape.ordinal()] = player.server.overworld().getGameTime() + formula.cooldown();
		if (shape.spell) {
			Fx.cast(player.serverLevel(), BeginnerWandItem.tip(player), formula.element());
		}
		CraftCast.start(player, formula);
		MovePayload.send(player, shape.move);
		HitPayload.send(player, HitPayload.SKILL);
		sync(player);
		return true;
	}

	static boolean atBench(ServerPlayer player, BlockPos pos) {
		return player.isAlive() && !player.isSpectator() && player.position().distanceTo(pos.getCenter()) <= REACH && player.level().getBlockState(pos).is(CraftContent.BENCH);
	}

	/** Bayar bahannya dan isi slot. Racikan lama di slot itu keluar sebagai gulungan. @return false kalau tidak boleh atau bahannya kurang */
	static boolean brew(ServerPlayer player, int slot, Formula formula) {
		if (slot < 0 || slot >= SLOTS || formula.problem() != null || formula.equals(get(player, slot))) {
			return false;
		}
		if (!player.getAbilities().instabuild) {
			List<Cost> costs = Cost.of(formula);
			if (costs.stream().anyMatch(cost -> cost.owned(player) < cost.count())) {
				return false;
			}
			costs.forEach(cost -> cost.take(player));
		}
		unload(player, slot);
		set(player, slot, formula);
		Fx.sound(player.serverLevel(), player.position(), ModSounds.READY, 1, 0.8f);
		Fx.sound(player.serverLevel(), player.position(), ModSounds.hit(formula.element()), 0.8f, 1.2f);
		return true;
	}

	static void unload(ServerPlayer player, int slot) {
		Formula old = get(player, slot);
		if (old != null) {
			set(player, slot, null);
			player.getInventory().placeItemBackInInventory(CraftContent.scroll(old));
		}
	}

	/** Pelajari gulungan ke slot kosong pertama. */
	static boolean learn(ServerPlayer player, ItemStack scroll) {
		Formula formula = scroll.get(CraftContent.FORMULA);
		if (formula == null) {
			return false;
		}
		int free = IntStream.range(0, SLOTS).filter(i -> get(player, i) == null).findFirst().orElse(-1);
		if (free < 0) {
			player.displayClientMessage(Component.translatable("mineadd.craft.full"), true);
			return false;
		}
		set(player, free, formula);
		scroll.shrink(1);
		player.displayClientMessage(Component.translatable("mineadd.craft.learned", formula.name(), free + 1), true);
		Fx.sound(player.serverLevel(), player.position(), ModSounds.READY, 1, 1);
		return true;
	}

	static void sync(ServerPlayer player) {
		if (!ServerPlayNetworking.canSend(player, CraftPayloads.Slots.TYPE)) {
			return;
		}
		List<Optional<Formula>> slots = new ArrayList<>();
		List<Integer> cooldowns = new ArrayList<>();
		for (int i = 0; i < SLOTS; i++) {
			Formula formula = get(player, i);
			slots.add(Optional.ofNullable(formula));
			cooldowns.add(formula == null ? 0 : cooldown(player, formula.shape()));
		}
		ServerPlayNetworking.send(player, new CraftPayloads.Slots(slots, cooldowns));
	}
}
