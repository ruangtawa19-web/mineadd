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
import com.mojang.serialization.Codec;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** Memakai temuan: sihir dibayar mana lalu beristirahat sebentar, skill dibayar energi tanpa jeda, combo keduanya. */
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

	/** Ke client: jeda ({@link Cast#waits}) ini baru siap lagi sesudah sekian tick. */
	public record Rest(String cast, int ticks) implements CustomPacketPayload {
		public static final Type<Rest> TYPE = new Type<>(Mineadd.id("fuse_rest"));
		static final StreamCodec<RegistryFriendlyByteBuf, Rest> CODEC = StreamCodec.composite(ByteBufCodecs.STRING_UTF8, Rest::cast, ByteBufCodecs.VAR_INT, Rest::ticks, Rest::new);

		@Override
		public Type<Rest> type() {
			return TYPE;
		}
	}

	/** Ke client pemakainya: gerakkan badanmu lewat titik-titik ini, satu tiap tick. Dihitung server sekali di awal, supaya tidak ditarik balik di tengah jalan. */
	public record Glide(List<Vec3> path) implements CustomPacketPayload {
		public static final Type<Glide> TYPE = new Type<>(Mineadd.id("fuse_glide"));
		static final StreamCodec<RegistryFriendlyByteBuf, Glide> CODEC = StreamCodec.composite(Vec3.STREAM_CODEC.apply(ByteBufCodecs.list(Course.LONGEST)), Glide::path, Glide::new);

		@Override
		public Type<Glide> type() {
			return TYPE;
		}
	}

	/** Pemain -> nama jeda -> tick dunia saat siap lagi. Menurut UUID, supaya mati lalu hidup lagi tidak mengosongkannya. */
	private static final Map<UUID, Map<String, Long>> RESTING = new HashMap<>();

	/** Tick dunia saat ultimate siap lagi. Tersimpan bersama pemainnya, jadi keluar dari dunia tidak mengosongkannya. */
	private static final AttachmentType<Long> ULTIMATE = AttachmentRegistry.<Long>builder().persistent(Codec.LONG).copyOnDeath().buildAndRegister(Mineadd.id("ultimate_ready"));
	/** Bagian mana yang kembali saat memakai elemen yang sama di dalam wilayah sendiri. */
	static final float DOMAIN_REFUND = 0.4f;

	private CastBook() {}

	static void register() {
		PayloadTypeRegistry.serverboundPlay().register(Use.TYPE, Use.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(Rest.TYPE, Rest.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(Glide.TYPE, Glide.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Use.TYPE, (payload, context) -> {
			Cast cast = Cast.byId(payload.cast());
			if (cast != null) {
				use(context.player(), cast);
			}
		});
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
			int left = left(handler.player, handler.player.getAttachedOrElse(ULTIMATE, 0L));
			if (left > 0) {
				tell(handler.player, Cast.ULTIMATE, left);
			}
		});
	}

	public static void clearAll() {
		RESTING.clear();
		FuseCast.clearAll();
	}

	/** Yang dibayar dengan tongkat di tangan sekarang. */
	public static int price(Player player, Cast cast) {
		return cast.price() == 0 ? 0 : Wands.mana(player, cast.price(), cast.first(), cast.second());
	}

	private static long now(ServerPlayer player) {
		return player.level().getServer().overworld().getGameTime();
	}

	/** Sisa istirahatnya dalam tick, 0 = siap. */
	static int resting(ServerPlayer player, Cast cast) {
		Map<String, Long> resting = RESTING.getOrDefault(player.getUUID(), Map.of());
		return left(player, cast.isUltimate() ? player.getAttachedOrElse(ULTIMATE, 0L) : cast.waits().stream().mapToLong(id -> resting.getOrDefault(id, 0L)).max().orElse(0));
	}

	private static int left(ServerPlayer player, long ready) {
		return (int) Math.max(0, ready - now(player));
	}

	private static void tell(ServerPlayer player, String lock, int ticks) {
		if (ServerPlayNetworking.canSend(player, Rest.TYPE)) {
			ServerPlayNetworking.send(player, new Rest(lock, ticks));
		}
	}

	private static void rest(ServerPlayer player, Cast cast) {
		long ready = now(player) + cast.rest();
		if (cast.isUltimate()) {
			player.setAttached(ULTIMATE, ready);
		} else {
			Map<String, Long> resting = RESTING.computeIfAbsent(player.getUUID(), id -> new HashMap<>());
			cast.locks().forEach(lock -> resting.put(lock, ready));
		}
		cast.locks().forEach(lock -> tell(player, lock, cast.rest()));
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
		if (!cast.holds(player)) {
			player.sendOverlayMessage(Component.translatable(cast.thing().isSpell() ? "mineadd.craft.need_wand" : "mineadd.fuse.need_weapon"));
			return false;
		}
		boolean spell = cast.thing().isSpell();
		if (!spell && player.isPassenger()) {
			return false;
		}
		FuseCast ready = FuseCast.of(player, cast, cast.thing().isSkill() ? 1 : Wands.power(player, cast.first(), cast.second()));
		int price = price(player, cast);
		if (!Vitals.of(player).pay(player, price, cast.energy(), Math.max(Balance.TEMPO, ready.length()))) {
			return false;
		}
		if (price > 0 && FuseCast.inDomain(player, cast.thing())) {
			Vitals.of(player).gainMana(price * DOMAIN_REFUND);
		}
		if (cast.rest() > 0) {
			rest(player, cast);
		}
		if (spell) {
			Fx.cast(player.level(), player, BeginnerWandItem.tip(player), cast.first());
			MovePayload.send(player, cast.kind().move);
		}
		ready.run();
		Streak.of(player).link(player, cast.id());
		HitPayload.send(player, HitPayload.SKILL);
		return true;
	}
}
