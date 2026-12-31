package com.mineadd.magic.fuse;

import com.mineadd.Mineadd;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.HashMap;
import java.util.Map;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.StringArgument;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/** Temuan tiap pemain: tersimpan di dunia dan tetap ada sesudah mati. Hasil gabungan selalu diputuskan di sini, di sisi server. */
public final class Grimoire {
	/** Bahan yang pertama kali menghasilkannya dan kapan (milidetik jam komputer). */
	public record Found(String a, String b, long at) {
		static final Codec<Found> CODEC = RecordCodecBuilder.create(i -> i.group(
				Codec.STRING.fieldOf("a").forGetter(Found::a),
				Codec.STRING.fieldOf("b").forGetter(Found::b),
				Codec.LONG.fieldOf("at").forGetter(Found::at)).apply(i, Found::new));
		static final StreamCodec<ByteBuf, Found> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.STRING_UTF8, Found::a, ByteBufCodecs.STRING_UTF8, Found::b,
				ByteBufCodecs.VAR_LONG, Found::at, Found::new);
	}

	/** first = yang pertama di dunia ini, bukan hanya bagi pemainnya. problem null kalau berhasil, thing null kalau gagal. */
	public record Outcome(Thing thing, boolean isNew, boolean first, Thing.Problem problem) {}

	/** Dari client: gabungkan dua benda ini. Dijawab dengan satu {@link Answer}, urutannya sama. */
	public record Ask(String a, String b) implements CustomPacketPayload {
		public static final Type<Ask> TYPE = new Type<>(Mineadd.id("fuse_ask"));
		static final StreamCodec<RegistryFriendlyByteBuf, Ask> CODEC = StreamCodec.composite(ByteBufCodecs.stringUtf8(64), Ask::a, ByteBufCodecs.stringUtf8(64), Ask::b, Ask::new);

		@Override
		public Type<Ask> type() {
			return TYPE;
		}
	}

	/** Ke client. thing kosong = gagal, dengan problem nama masalahnya atau kosong kalau bahannya tidak dipunyai. */
	public record Answer(String thing, boolean isNew, boolean first, String problem) implements CustomPacketPayload {
		public static final Type<Answer> TYPE = new Type<>(Mineadd.id("fuse_answer"));
		static final StreamCodec<RegistryFriendlyByteBuf, Answer> CODEC = StreamCodec.composite(ByteBufCodecs.STRING_UTF8, Answer::thing, ByteBufCodecs.BOOL, Answer::isNew, ByteBufCodecs.BOOL, Answer::first,
				ByteBufCodecs.STRING_UTF8, Answer::problem, Answer::new);

		@Override
		public Type<Answer> type() {
			return TYPE;
		}
	}

	/** Ke client: temuan yang bertambah; saat masuk dunia semuanya, dimulai dengan fresh = buang yang lama. */
	public record Finds(boolean fresh, Map<String, Found> finds) implements CustomPacketPayload {
		public static final Type<Finds> TYPE = new Type<>(Mineadd.id("fuse_finds"));
		static final StreamCodec<RegistryFriendlyByteBuf, Finds> CODEC = StreamCodec.composite(ByteBufCodecs.BOOL, Finds::fresh,
				ByteBufCodecs.map(HashMap::new, ByteBufCodecs.STRING_UTF8, Found.STREAM_CODEC), Finds::finds, Finds::new);

		@Override
		public Type<Finds> type() {
			return TYPE;
		}
	}

	/** Temuan per paket, supaya ribuan temuan tidak melewati batas ukuran paket. */
	private static final int BATCH = 2000;
	/** Versi bentuk simpanan. Naikkan dan tambahkan pemindahannya kalau isi {@link Saved} berubah. */
	private static final int VERSION = 1;

	/** Id yang tidak dikenal versi ini tetap disimpan apa adanya. */
	private record Saved(int version, Map<String, Found> found) {
		static final Saved EMPTY = new Saved(VERSION, Map.of());
		static final Codec<Saved> CODEC = RecordCodecBuilder.create(i -> i.group(
				Codec.INT.fieldOf("version").forGetter(Saved::version),
				Codec.unboundedMap(Codec.STRING, Found.CODEC).fieldOf("found").forGetter(Saved::found)).apply(i, Saved::new));
	}

	private static final AttachmentType<Saved> SAVED = AttachmentRegistry.<Saved>builder().persistent(Saved.CODEC).copyOnDeath().buildAndRegister(Mineadd.id("grimoire"));

	private static final AttachmentType<Map<String, Long>> FIRST = AttachmentRegistry.<Map<String, Long>>builder().persistent(Codec.unboundedMap(Codec.STRING, Codec.LONG)).buildAndRegister(Mineadd.id("penemuan_pertama"));

	private Grimoire() {}

	public static void register() {
		Trait.register();
		Residue.register();
		Difficulty.register();
		MobMagic.register();
		Hints.register();
		CastBook.register();
		Practice.register();
		PayloadTypeRegistry.serverboundPlay().register(Ask.TYPE, Ask.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(Answer.TYPE, Answer.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(Finds.TYPE, Finds.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Ask.TYPE, (payload, context) -> {
			Thing a = Thing.byId(payload.a), b = Thing.byId(payload.b);
			Outcome outcome = a == null || b == null ? null : fuse(context.player(), a, b);
			context.responseSender().sendPacket(outcome == null ? new Answer("", false, false, "") : outcome.problem != null ? new Answer("", false, false, outcome.problem.name())
					: new Answer(outcome.thing.id(), outcome.isNew, outcome.first, ""));
		});
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
			send(handler.player, new Finds(true, Map.of()));
			Map<String, Found> batch = new HashMap<>();
			found(handler.player).forEach((id, found) -> {
				batch.put(id, found);
				if (batch.size() == BATCH) {
					send(handler.player, new Finds(false, Map.copyOf(batch)));
					batch.clear();
				}
			});
			send(handler.player, new Finds(false, batch));
		});
		CommandRegistrationCallback.EVENT.register((dispatcher, access, environment) -> dispatcher.register(Commands.literal("mineadd")
				.then(Commands.literal("gabung").then(Commands.argument("a", StringArgument.word()).then(Commands.argument("b", StringArgument.word()).executes(Grimoire::command))))));
	}

	/** Contoh: /mineadd gabung api+tanah api+air */
	private static int command(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
		Thing a = Thing.byId(StringArgument.getString(c, "a")), b = Thing.byId(StringArgument.getString(c, "b"));
		ServerPlayer player = c.getSource().getPlayerOrException();
		if (a == null || b == null) {
			c.getSource().sendFailure(Component.translatable("mineadd.fuse.unknown"));
			return 0;
		}
		Outcome outcome = fuse(player, a, b);
		if (outcome == null) {
			c.getSource().sendFailure(Component.translatable("mineadd.fuse.not_owned", (knows(player, a) ? b : a).name()));
			return 0;
		}
		if (outcome.problem != null) {
			c.getSource().sendFailure(outcome.problem.text());
			return 0;
		}
		String key = !outcome.isNew ? "mineadd.fuse.again" : outcome.thing.isUltimate() ? "mineadd.fuse.ultimate" : "mineadd.fuse.new";
		c.getSource().sendSuccess(() -> Component.translatable(key, outcome.thing.name()), false);
		return 1;
	}

	private static void send(ServerPlayer player, Finds finds) {
		if (ServerPlayNetworking.canSend(player, Finds.TYPE)) {
			ServerPlayNetworking.send(player, finds);
		}
	}

	public static Map<String, Found> found(ServerPlayer player) {
		return player.getAttachedOrElse(SAVED, Saved.EMPTY).found;
	}

	public static boolean knows(ServerPlayer player, Thing thing) {
		return thing.atoms().size() == 1 || found(player).containsKey(thing.id());
	}

	/** Bahannya tidak habis. @return null kalau pemain tidak punya salah satu bahannya */
	public static Outcome fuse(ServerPlayer player, Thing a, Thing b) {
		if (!knows(player, a) || !knows(player, b)) {
			return null;
		}
		Thing.Problem problem = a.problem(b);
		if (problem != null) {
			return new Outcome(null, false, false, problem);
		}
		Thing thing = a.join(b);
		boolean isNew = !knows(player, thing), first = false;
		if (isNew) {
			Found found = new Found(a.id(), b.id(), System.currentTimeMillis());
			Map<String, Found> next = new HashMap<>(found(player));
			next.put(thing.id(), found);
			player.setAttached(SAVED, new Saved(VERSION, Map.copyOf(next)));
			send(player, new Finds(false, Map.of(thing.id(), found)));
			first = first(player, thing.id(), found.at);
		}
		return new Outcome(thing, isNew, first, null);
	}

	/** Dicatat di dunianya: kapan benda ini pertama kali ditemukan siapa pun. */
	private static boolean first(ServerPlayer player, String id, long at) {
		ServerLevel level = player.level().getServer().overworld();
		Map<String, Long> all = new HashMap<>(level.getAttachedOrElse(FIRST, Map.of()));
		boolean first = all.putIfAbsent(id, at) == null;
		if (first) {
			level.setAttached(FIRST, Map.copyOf(all));
		}
		return first;
	}
}
