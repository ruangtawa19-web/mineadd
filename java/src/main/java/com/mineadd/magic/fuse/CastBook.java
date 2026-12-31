package com.mineadd.magic.fuse;

import com.mineadd.Balance;
import com.mineadd.Mineadd;
import com.mineadd.item.BeginnerWandItem;
import com.mineadd.magic.Later;
import com.mineadd.magic.Streak;
import com.mineadd.magic.Vitals;
import com.mineadd.magic.Wands;
import com.mineadd.net.HitPayload;
import com.mineadd.net.MovePayload;
import com.mineadd.rune.RuneEffects;
import com.mineadd.rune.Stat;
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
	/** Dari client: pakai sihir ini, atau lepas yang sedang disiapkan. */
	public record Use(String cast, Difficulty.Ease ease) implements CustomPacketPayload {
		public static final Type<Use> TYPE = new Type<>(Mineadd.id("fuse_use"));
		static final StreamCodec<RegistryFriendlyByteBuf, Use> CODEC = StreamCodec.composite(ByteBufCodecs.stringUtf8(64), Use::cast,
				ByteBufCodecs.idMapper(i -> Difficulty.Ease.values()[Math.floorMod(i, Difficulty.Ease.values().length)], Difficulty.Ease::ordinal), Use::ease, Use::new);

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

	/** Ke client: penanda waktunya mulai berjalan selama ticks, tepat di at. ticks 0 = selesai atau batal. */
	public record Aim(String cast, int ticks, int at, int window) implements CustomPacketPayload {
		public static final Type<Aim> TYPE = new Type<>(Mineadd.id("fuse_aim"));
		static final StreamCodec<RegistryFriendlyByteBuf, Aim> CODEC = StreamCodec.composite(ByteBufCodecs.STRING_UTF8, Aim::cast, ByteBufCodecs.VAR_INT, Aim::ticks,
				ByteBufCodecs.VAR_INT, Aim::at, ByteBufCodecs.VAR_INT, Aim::window, Aim::new);
		private static final Aim NONE = new Aim("", 0, 0, 0);

		@Override
		public Type<Aim> type() {
			return TYPE;
		}
	}

	/** Seberapa bagus jurusnya dimainkan; ditulis sebentar di bawah bidikan. */
	public enum Verdict {
		EXACT, CLOSE, OFF, TURNED, DRIFTED, CHAINED, BROKEN, LINKED;

		public boolean good() {
			return this == EXACT || this == TURNED || this == CHAINED || this == LINKED;
		}
	}

	public record Judged(Verdict verdict) implements CustomPacketPayload {
		public static final Type<Judged> TYPE = new Type<>(Mineadd.id("fuse_judged"));
		static final StreamCodec<RegistryFriendlyByteBuf, Judged> CODEC = ByteBufCodecs.idMapper(i -> new Judged(Verdict.values()[Math.floorMod(i, Verdict.values().length)]), (Judged j) -> j.verdict.ordinal()).cast();

		@Override
		public Type<Judged> type() {
			return TYPE;
		}
	}

	/** Biaya sekali pakai dan jedanya sesudah level dan tongkatnya dihitung. */
	public record Bill(int mana, int energy, int rest) {}

	/** used = sudah berapa lesatan di rantai ini, until = tick dunia terakhir untuk menyambungnya, last = lesatan sebelumnya. */
	private record Link(String cast, int used, long until, FuseCast last) {}

	/** Sihir yang menunggu dilepas. */
	private record Ready(Cast cast, long since, Difficulty.Rule rule, int window) {}

	/** Yang terakhir dipakai: sihir atau skill, dan sampai kapan pasangannya masih menyambung. */
	private record Recent(boolean spell, long until) {}

	/** Paket client tiba satu tick sesudah penandanya terlihat. */
	private static final int LAG = 1;
	private static final int LONG_STREAK = 10;
	private static final float WIDER = 2, LONG_WORTH = 1.25f, BEST_WORTH = 1.5f;
	private static final Map<UUID, Ready> READY = new HashMap<>();
	private static final Map<UUID, Recent> RECENT = new HashMap<>();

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
		PayloadTypeRegistry.clientboundPlay().register(Aim.TYPE, Aim.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(Judged.TYPE, Judged.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Use.TYPE, (payload, context) -> {
			Cast cast = Cast.byId(payload.cast());
			if (cast != null) {
				press(context.player(), cast, payload.ease());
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
		READY.clear();
		RECENT.clear();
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
		send(player, new Rest(lock, ticks));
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

	private static void send(ServerPlayer player, CustomPacketPayload payload) {
		if (ServerPlayNetworking.canSend(player, payload.type())) {
			ServerPlayNetworking.send(player, payload);
		}
	}

	static void judge(ServerPlayer player, Verdict verdict) {
		send(player, new Judged(verdict));
	}

	/** Tombolnya ditekan. Yang diuji waktunya baru keluar saat ditekan lagi, atau sendiri kalau penandanya habis; menekan jurus lain membatalkannya tanpa biaya. */
	static void press(ServerPlayer player, Cast cast, Difficulty.Ease ease) {
		Ready ready = READY.remove(player.getUUID());
		if (ready != null) {
			send(player, Aim.NONE);
			if (ready.cast.equals(cast)) {
				release(player, ready, (int) (now(player) - ready.since) - LAG);
				return;
			}
		}
		if (ease == Difficulty.Ease.OFF || Difficulty.test(cast) != Difficulty.Test.TIMING) {
			use(player, cast, 1, 1, ease);
		} else if (able(player, cast)) {
			Difficulty.Rule rule = Difficulty.of(cast).rule();
			Ready next = new Ready(cast, now(player), rule, ease == Difficulty.Ease.WIDE ? Math.round(rule.window() * WIDER) : rule.window());
			READY.put(player.getUUID(), next);
			send(player, new Aim(cast.id(), rule.ticks(), rule.at(), next.window));
			Later.run(player.level(), rule.ticks() + LAG + 1, () -> {
				if (READY.remove(player.getUUID(), next)) {
					send(player, Aim.NONE);
					release(player, next, rule.ticks());
				}
			});
		}
	}

	/** Verdict dari selisihnya dengan titik tepat. */
	static Verdict timing(int off, int window) {
		return off <= window ? Verdict.EXACT : off <= window * 2 + 1 ? Verdict.CLOSE : Verdict.OFF;
	}

	private static void release(ServerPlayer player, Ready ready, int tick) {
		Verdict verdict = timing(Math.abs(tick - ready.rule.at()), ready.window);
		float quality = verdict == Verdict.EXACT ? ready.rule.best() : verdict == Verdict.CLOSE ? 1 : ready.rule.worst();
		if (use(player, ready.cast, quality, verdict == Verdict.EXACT ? BEST_WORTH : 1, Difficulty.Ease.NORMAL)) {
			judge(player, verdict);
		}
	}

	/** Bisa dipakai sekarang, selain biayanya. Yang kurang dijelaskan ke pemainnya. */
	private static boolean able(ServerPlayer player, Cast cast) {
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
		return cast.thing().isSpell() || !player.isPassenger();
	}

	/** Langsung keluar, tanpa uji waktu. @return false kalau tidak jadi, tanpa biaya */
	public static boolean use(ServerPlayer player, Cast cast) {
		return use(player, cast, 1, 1, Difficulty.Ease.NORMAL);
	}

	private static boolean use(ServerPlayer player, Cast cast, float quality, float worth, Difficulty.Ease ease) {
		if (!able(player, cast)) {
			return false;
		}
		boolean spell = cast.thing().isSpell();
		Difficulty.Rule rule = Difficulty.of(cast).rule();
		Difficulty.Follow follow = Difficulty.follow();
		int level = Practice.level(player, cast), longest = (int) Growth.CHAIN.at(cast, Practice.rank(level)), window = Math.round(Growth.WINDOW.at(cast, Practice.rank(level)) * 20 * (ease == Difficulty.Ease.WIDE ? WIDER : 1));
		Link link = CHAINS.get(player.getUUID());
		boolean linked = link != null && link.cast.equals(cast.id()) && link.used < longest && now(player) <= link.until;
		int used = linked ? link.used + 1 : 1;
		Bill bill = bill(player, cast, level, linked);
		if (linked) {
			quality = link.last.struck ? rule.best() : rule.worst();
		}
		Recent recent = RECENT.get(player.getUUID());
		boolean follows = !cast.thing().isCombo() && recent != null && recent.spell != spell && now(player) <= recent.until;
		worth *= rule.points() * (used == longest && longest > 1 ? Practice.FULL_CHAIN : 1) * (Streak.of(player).hits() >= LONG_STREAK ? LONG_WORTH : 1);
		FuseCast ready = FuseCast.of(player, cast, new FuseCast.Charge((cast.thing().isSkill() ? 1 : Wands.power(player, cast.first(), cast.second())) * quality * (follows ? follow.damage() : 1), follows ? follow.size() : 1, worth));
		if (!Vitals.of(player).pay(player, bill.mana, bill.energy, used < longest ? ready.length() : Math.max(Balance.TEMPO, ready.length()))) {
			return false;
		}
		CHAINS.remove(player.getUUID());
		if (used < longest) {
			CHAINS.put(player.getUUID(), new Link(cast.id(), used, now(player) + ready.length() + window, ready));
			send(player, new Chain(cast.id(), longest - used, ready.length() + window));
		}
		if (cast.thing().isCombo()) {
			RECENT.remove(player.getUUID());
		} else {
			RECENT.put(player.getUUID(), new Recent(spell, now(player) + ready.length() + follow.ticks()));
		}
		if (linked) {
			judge(player, link.last.struck ? Verdict.CHAINED : Verdict.BROKEN);
		} else if (follows) {
			judge(player, Verdict.LINKED);
		}
		if (bill.mana > 0 && FuseCast.inDomain(player, cast.thing())) {
			Vitals.of(player).gainMana(bill.mana * DOMAIN_REFUND);
		}
		if (bill.rest > 0) {
			rest(player, cast, Math.round(bill.rest * (1 - RuneEffects.of(player, Stat.FOCUS))));
		}
		if (spell) {
			Fx.cast(player.level(), player, BeginnerWandItem.tip(player), cast.first());
			MovePayload.send(player, cast.kind().move);
		}
		ready.run();
		ready.watch();
		Streak.of(player).link(player, cast.id());
		HitPayload.send(player, HitPayload.SKILL);
		return true;
	}
}
