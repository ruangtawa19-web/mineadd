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

	/** Ke client: jurus ini masih bisa disambung sekian kali lagi, dalam sekian tick. */
	public record Chain(String cast, int left, int ticks) implements CustomPacketPayload {
		public static final Type<Chain> TYPE = new Type<>(Mineadd.id("fuse_chain"));
		static final StreamCodec<RegistryFriendlyByteBuf, Chain> CODEC = StreamCodec.composite(ByteBufCodecs.STRING_UTF8, Chain::cast, ByteBufCodecs.VAR_INT, Chain::left, ByteBufCodecs.VAR_INT, Chain::ticks, Chain::new);

		@Override
		public Type<Chain> type() {
			return TYPE;
		}
	}

	/** Biaya sekali pakai dan jedanya sesudah level dan tongkatnya dihitung. */
	public record Bill(int mana, int energy, int rest) {}

	/** used = sudah berapa lesatan di rantai ini, until = tick dunia terakhir untuk menyambungnya. */
	private record Link(String cast, int used, long until) {}

	/** Energi satu lesatan sambungan; yang pertama membayar penuh. */
	private static final int LINK = 4;
	private static final Map<UUID, Link> CHAINS = new HashMap<>();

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
		PayloadTypeRegistry.clientboundPlay().register(Chain.TYPE, Chain.CODEC);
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
		CHAINS.clear();
		FuseCast.clearAll();
	}

	/** linked = menyambung rantai yang sedang berjalan. */
	public static Bill bill(Player player, Cast cast, int level, boolean linked) {
		return new Bill(Practice.cost(price(player, cast), level), Practice.cost(linked ? LINK : cast.energy(), level), Practice.rest(cast.rest(), level));
	}

	/** Mana di level 1 dengan tongkat di tangan sekarang. */
	static int price(Player player, Cast cast) {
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

	private static void rest(ServerPlayer player, Cast cast, int ticks) {
		long ready = now(player) + ticks;
		if (cast.isUltimate()) {
			player.setAttached(ULTIMATE, ready);
		} else {
			Map<String, Long> resting = RESTING.computeIfAbsent(player.getUUID(), id -> new HashMap<>());
			cast.locks().forEach(lock -> resting.put(lock, ready));
		}
		cast.locks().forEach(lock -> tell(player, lock, ticks));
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
		int level = Practice.level(player, cast), longest = (int) Growth.CHAIN.at(cast, Practice.rank(level)), window = Math.round(Growth.WINDOW.at(cast, Practice.rank(level)) * 20);
		Link link = CHAINS.get(player.getUUID());
		boolean linked = link != null && link.cast.equals(cast.id()) && link.used < longest && now(player) <= link.until;
		int used = linked ? link.used + 1 : 1;
		Bill bill = bill(player, cast, level, linked);
		FuseCast ready = FuseCast.of(player, cast, cast.thing().isSkill() ? 1 : Wands.power(player, cast.first(), cast.second()), used == longest && longest > 1 ? Practice.FULL_CHAIN : 1);
		if (!Vitals.of(player).pay(player, bill.mana, bill.energy, used < longest ? ready.length() : Math.max(Balance.TEMPO, ready.length()))) {
			return false;
		}
		CHAINS.remove(player.getUUID());
		if (used < longest) {
			CHAINS.put(player.getUUID(), new Link(cast.id(), used, now(player) + ready.length() + window));
			if (ServerPlayNetworking.canSend(player, Chain.TYPE)) {
				ServerPlayNetworking.send(player, new Chain(cast.id(), longest - used, ready.length() + window));
			}
		}
		if (bill.mana > 0 && FuseCast.inDomain(player, cast.thing())) {
			Vitals.of(player).gainMana(bill.mana * DOMAIN_REFUND);
		}
		if (bill.rest > 0) {
			rest(player, cast, bill.rest);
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
