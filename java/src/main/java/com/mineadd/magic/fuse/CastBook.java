package com.mineadd.magic.fuse;

import com.mineadd.Balance;
import com.mineadd.Mineadd;
import com.mineadd.item.BeginnerWandItem;
import com.mineadd.magic.Streak;
import com.mineadd.magic.Vitals;
import com.mineadd.magic.Wands;
import com.mineadd.net.HitPayload;
import com.mineadd.net.MovePayload;
import com.mineadd.showcase.Fx;
import com.mineadd.showcase.Showcase;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/** Memakai sihir temuan: dibayar mana, lalu sihir itu sendiri beristirahat sebentar. Sihir lain tidak ikut menunggu. */
public final class CastBook {
	/** Dari client: pakai sihir ini. */
	public record Use(String cast) implements CustomPacketPayload {
		public static final Type<Use> TYPE = new Type<>(Mineadd.id("fuse_use"));
		static final StreamCodec<RegistryFriendlyByteBuf, Use> CODEC = StreamCodec.composite(ByteBufCodecs.stringUtf8(64), Use::cast, Use::new);

		@Override
		public Type<Use> type() {
			return TYPE;
		}
	}

	/** Ke client: sihir ini baru siap lagi sesudah sekian tick. */
	public record Rest(String cast, int ticks) implements CustomPacketPayload {
		public static final Type<Rest> TYPE = new Type<>(Mineadd.id("fuse_rest"));
		static final StreamCodec<RegistryFriendlyByteBuf, Rest> CODEC = StreamCodec.composite(ByteBufCodecs.STRING_UTF8, Rest::cast, ByteBufCodecs.VAR_INT, Rest::ticks, Rest::new);

		@Override
		public Type<Rest> type() {
			return TYPE;
		}
	}

	/** Pemain -> id sihir -> tick dunia saat siap lagi. Menurut UUID, supaya mati lalu hidup lagi tidak mengosongkannya. */
	private static final Map<UUID, Map<String, Long>> RESTING = new HashMap<>();

	private CastBook() {}

	static void register() {
		PayloadTypeRegistry.serverboundPlay().register(Use.TYPE, Use.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(Rest.TYPE, Rest.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Use.TYPE, (payload, context) -> {
			Cast cast = Cast.byId(payload.cast());
			if (cast != null) {
				use(context.player(), cast);
			}
		});
	}

	public static void clearAll() {
		RESTING.clear();
		FuseCast.clearAll();
	}

	/** Yang dibayar dengan tongkat di tangan sekarang. */
	public static int price(Player player, Cast cast) {
		return Wands.mana(player, cast.price(), cast.first(), cast.second());
	}

	private static long now(ServerPlayer player) {
		return player.level().getServer().overworld().getGameTime();
	}

	/** Sisa istirahatnya dalam tick, 0 = siap. */
	static int resting(ServerPlayer player, Cast cast) {
		return (int) Math.max(0, RESTING.getOrDefault(player.getUUID(), Map.of()).getOrDefault(cast.id(), 0L) - now(player));
	}

	/** @return false kalau tidak jadi, tanpa biaya */
	public static boolean use(ServerPlayer player, Cast cast) {
		if (!player.isAlive() || player.isSpectator() || Vitals.of(player).busy() || Showcase.isRunning(player.level()) || resting(player, cast) > 0) {
			return false;
		}
		if (!Grimoire.knows(player, cast.thing())) {
			player.sendOverlayMessage(Component.translatable("mineadd.fuse.not_owned", cast.thing().name()));
			return false;
		}
		if (!Wands.holds(player)) {
			player.sendOverlayMessage(Component.translatable("mineadd.craft.need_wand"));
			return false;
		}
		if (!Vitals.of(player).pay(player, price(player, cast), 0, Balance.TEMPO)) {
			return false;
		}
		if (cast.rest() > 0) {
			RESTING.computeIfAbsent(player.getUUID(), id -> new HashMap<>()).put(cast.id(), now(player) + cast.rest());
			if (ServerPlayNetworking.canSend(player, Rest.TYPE)) {
				ServerPlayNetworking.send(player, new Rest(cast.id(), cast.rest()));
			}
		}
		Fx.cast(player.level(), player, BeginnerWandItem.tip(player), cast.first());
		FuseCast.start(player, cast, Wands.power(player, cast.first(), cast.second()));
		MovePayload.send(player, cast.kind().move);
		Streak.of(player).link(player, cast.id());
		HitPayload.send(player, HitPayload.SKILL);
		return true;
	}
}
