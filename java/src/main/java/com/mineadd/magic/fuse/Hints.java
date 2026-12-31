package com.mineadd.magic.fuse;

import com.mineadd.Mineadd;
import com.mineadd.magic.Vitals;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.io.Reader;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.util.StrictJsonParser;

/** Petunjuk berbayar: satu bahan dari satu hasil yang belum ditemukan tapi sudah bisa dibuat. Biayanya di data/mineadd/fuse/petunjuk.json. */
public final class Hints {
	/** Yang dicari, urutannya sama dengan tab Grimoire. */
	public enum Of {
		SPELL(Thing.all(true).stream().filter(t -> !t.isUltimate()).toList()), ULTIMATE(Thing.all(true).stream().filter(Thing::isUltimate).toList()), SKILL(Thing.all(false)), COMBO(Thing.combos());

		public final List<Thing> all;

		Of(List<Thing> all) {
			this.all = all;
		}
	}

	public enum Reply { TOLD, NOTHING, RESTING, NO_MANA }

	/** Dari client: beri satu petunjuk dari kelompok ini. */
	public record Ask(Of of) implements CustomPacketPayload {
		public static final Type<Ask> TYPE = new Type<>(Mineadd.id("fuse_hint_ask"));
		static final StreamCodec<RegistryFriendlyByteBuf, Ask> CODEC = ByteBufCodecs.idMapper(i -> Of.values()[Math.floorMod(i, Of.values().length)], Of::ordinal).<RegistryFriendlyByteBuf>cast().map(Ask::new, Ask::of);

		@Override
		public Type<Ask> type() {
			return TYPE;
		}
	}

	/** Ke client. number = sisa jeda dalam detik, atau mana yang dibutuhkan. */
	public record Hint(Reply reply, String part, String result, int number) implements CustomPacketPayload {
		public static final Type<Hint> TYPE = new Type<>(Mineadd.id("fuse_hint"));
		static final StreamCodec<RegistryFriendlyByteBuf, Hint> CODEC = StreamCodec.composite(ByteBufCodecs.idMapper(i -> Reply.values()[Math.floorMod(i, Reply.values().length)], Reply::ordinal), Hint::reply,
				ByteBufCodecs.STRING_UTF8, Hint::part, ByteBufCodecs.STRING_UTF8, Hint::result, ByteBufCodecs.VAR_INT, Hint::number, Hint::new);

		@Override
		public Type<Hint> type() {
			return TYPE;
		}
	}

	private record Price(int mana, int rest) {
		static final Codec<Price> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.intRange(0, 100).fieldOf("mana").forGetter(Price::mana),
				Codec.intRange(0, 72000).fieldOf("rest").forGetter(Price::rest)).apply(i, Price::new));
	}

	/** ready = waktu dunia saat boleh bertanya lagi. */
	record Used(int count, long ready) {
		static final Codec<Used> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.INT.fieldOf("count").forGetter(Used::count), Codec.LONG.fieldOf("ready").forGetter(Used::ready)).apply(i, Used::new));
	}

	private static final AttachmentType<Used> USED = AttachmentRegistry.<Used>builder().persistent(Used.CODEC).copyOnDeath().buildAndRegister(Mineadd.id("petunjuk"));
	private static final Identifier FILE = Mineadd.id("fuse/petunjuk.json");
	private static Price price = new Price(40, 2400);

	private Hints() {}

	static void register() {
		ResourceLoader.get(PackType.SERVER_DATA).registerReloadListener(Mineadd.id("fuse_hints"), (ResourceManagerReloadListener) Hints::load);
		PayloadTypeRegistry.serverboundPlay().register(Ask.TYPE, Ask.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(Hint.TYPE, Hint.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Ask.TYPE, (payload, context) -> context.responseSender().sendPacket(ask(context.player(), payload.of)));
	}

	private static void load(ResourceManager manager) {
		try (Reader reader = manager.openAsReader(FILE)) {
			price = Price.CODEC.parse(JsonOps.INSTANCE, StrictJsonParser.parse(reader)).getOrThrow();
		} catch (Exception e) {
			Mineadd.LOG.error("{} tidak bisa dibaca", FILE, e);
		}
	}

	static Used used(ServerPlayer player) {
		return player.getAttachedOrElse(USED, new Used(0, 0));
	}

	/** Tidak membayar apa pun kalau tidak ada yang bisa ditunjukkan. */
	static Hint ask(ServerPlayer player, Of of) {
		Used used = used(player);
		long now = player.level().getGameTime();
		if (used.ready > now) {
			return new Hint(Reply.RESTING, "", "", (int) Math.min(price.rest, used.ready - now + 19) / 20);
		}
		Predicate<Thing> have = t -> Grimoire.knows(player, t);
		List<Thing> hidden = new ArrayList<>(of.all.stream().filter(t -> !have.test(t) && t.reachable(have)).toList());
		if (hidden.isEmpty()) {
			return new Hint(Reply.NOTHING, "", "", 0);
		}
		if (!Vitals.of(player).pay(player, price.mana, 0, 0)) {
			return new Hint(Reply.NO_MANA, "", "", price.mana);
		}
		player.setAttached(USED, new Used(used.count + 1, now + price.rest));
		Thing result = hidden.get(player.getRandom().nextInt(hidden.size()));
		return new Hint(Reply.TOLD, result.pair(have).getFirst().id(), result.id(), 0);
	}
}
