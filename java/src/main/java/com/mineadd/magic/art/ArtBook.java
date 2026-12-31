package com.mineadd.magic.art;

import net.minecraft.commands.suggestions.SuggestionContext;
import net.minecraft.commands.suggestions.SuggestionProviders;
import com.mineadd.Balance;
import com.mineadd.Mineadd;
import com.mineadd.item.BeginnerWandItem;
import com.mineadd.magic.Streak;
import com.mineadd.magic.Vitals;
import com.mineadd.magic.Wands;
import com.mineadd.magic.Weapon;
import com.mineadd.magic.craft.CraftCast;
import com.mineadd.magic.craft.Formula;
import com.mineadd.magic.craft.Power;
import com.mineadd.net.HitPayload;
import com.mineadd.net.MovePayload;
import com.mineadd.showcase.Fx;
import com.mineadd.showcase.Showcase;
import net.minecraft.commands.arguments.StringArgument;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.commands.Commands;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.commands.CommandPermissionLevels;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/** Memakai jurus. Semua jurus terbuka sejak awal; pemain memilih sendiri mana yang dipasang ke kombonya (client/ui/ArtScreen). */
public final class ArtBook {
	/** Dari client: pakai jurus ini. */
	public record Use(String art) implements CustomPacketPayload {
		public static final Type<Use> TYPE = new Type<>(Mineadd.id("art_use"));
		static final StreamCodec<RegistryFriendlyByteBuf, Use> CODEC = StreamCodec.composite(ByteBufCodecs.stringUtf8(64), Use::art, Use::new);

		@Override
		public Type<Use> type() {
			return TYPE;
		}
	}

	/** Ke client: jumlah pemakaian jurus yang berubah; saat masuk dunia semuanya, dengan fresh = buang yang lama. */
	public record Uses(boolean fresh, Map<String, Integer> uses) implements CustomPacketPayload {
		public static final Type<Uses> TYPE = new Type<>(Mineadd.id("art_uses"));
		static final StreamCodec<RegistryFriendlyByteBuf, Uses> CODEC = StreamCodec.composite(ByteBufCodecs.BOOL, Uses::fresh,
				ByteBufCodecs.map(HashMap::new, ByteBufCodecs.STRING_UTF8, ByteBufCodecs.VAR_INT), Uses::uses, Uses::new);

		@Override
		public Type<Uses> type() {
			return TYPE;
		}
	}

	private ArtBook() {}

	public static void register() {
		Mastery.init();
		PayloadTypeRegistry.serverboundPlay().register(Use.TYPE, Use.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(Uses.TYPE, Uses.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Use.TYPE, (payload, context) -> {
			Art art = Art.byId(payload.art());
			if (art != null) {
				use(context.player(), art);
			}
		});
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> send(handler.player, new Uses(true, new HashMap<>(Mastery.all(handler.player)))));
		// Untuk mencoba rank tinggi tanpa menunggu: /jurus rank meteor/fire SSS
		CommandRegistrationCallback.EVENT.register((dispatcher, access, environment) -> dispatcher.register(Commands.literal("jurus").requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
				.then(Commands.literal("rank").then(Commands.argument("rank", StringArgument.word())
						.suggests(SuggestionProviders.serverOnly((server, c, b) -> SuggestionContext.suggest(List.of(Rank.values()).stream().map(Rank::name), b)))
						.then(Commands.argument("jurus", StringArgument.greedyString())
								.suggests(SuggestionProviders.serverOnly((server, c, b) -> SuggestionContext.suggest(Art.all().stream().map(Art::id), b)))
								.executes(c -> {
									Art art = Art.byId(StringArgument.getString(c, "jurus"));
									Rank rank = List.of(Rank.values()).stream().filter(r -> r.name().equalsIgnoreCase(StringArgument.getString(c, "rank"))).findFirst().orElse(null);
									if (art == null || rank == null) {
										c.getSource().sendFailure(Component.translatable("mineadd.art.unknown"));
										return 0;
									}
									Mastery.set(c.getSource().getPlayerOrException(), art, rank.need);
									c.getSource().sendSuccess(() -> Component.translatable("mineadd.art.up", art.name(), rank.name()), false);
									return 1;
								}))))));
	}

	static void sync(ServerPlayer player, Map<String, Integer> changed) {
		send(player, new Uses(false, new HashMap<>(changed)));
	}

	private static void send(ServerPlayer player, Uses payload) {
		if (ServerPlayNetworking.canSend(player, Uses.TYPE)) {
			ServerPlayNetworking.send(player, payload);
		}
	}

	/** Benda di tangan cocok: tongkat untuk spell, jenis senjatanya sendiri untuk skill. */
	public static boolean holds(Player player, Art art) {
		return art.form().spell() ? Wands.holds(player) : Weapon.of(player.getMainHandItem()) == art.form().weapon;
	}

	/** Yang dibayar dengan benda di tangan sekarang. */
	public static int price(Player player, Art art) {
		return art.form().spell() ? Wands.mana(player, art.price(), art.first(), art.second()) : art.price();
	}

	/** @return false kalau tidak jadi, tanpa biaya */
	public static boolean use(ServerPlayer player, Art art) {
		Form form = art.form();
		if (!art.valid() || !player.isAlive() || player.isSpectator() || Vitals.of(player).busy() || Showcase.isRunning(player.level())) {
			return false;
		}
		if (!holds(player, art)) {
			player.sendOverlayMessage(form.spell() ? Component.translatable("mineadd.craft.need_wand")
					: Component.translatable("mineadd.art.need", Component.translatable("mineadd.weapon." + form.weapon.id())));
			return false;
		}
		Formula formula = form.shape == null ? null : new Formula(form.shape, art.first(), art.effects(), List.of());
		if (!(formula == null ? ArtCast.hasTarget(player, art) : CraftCast.hasTarget(player, formula))) {
			player.sendOverlayMessage(Component.translatable("mineadd.skill.no_target"));
			return false;
		}
		int price = price(player, art);
		if (!Vitals.of(player).pay(player, form.spell() ? price : 0, form.spell() ? 0 : price, Balance.TEMPO)) {
			return false;
		}
		if (form.spell()) {
			Fx.cast(player.level(), player, BeginnerWandItem.tip(player), art.first());
			if (art.second() != null) {
				Fx.burst(player.level(), BeginnerWandItem.tip(player), art.second().bit, 6, 0.1, 0.1);
			}
		}
		Power power = Mastery.power(player, art);
		if (formula == null) {
			ArtCast.start(player, art, Mastery.rank(player, art), power);
		} else {
			CraftCast.start(player, formula, power);
		}
		MovePayload.send(player, form.move);
		Streak.of(player).link(player, art.id());
		HitPayload.send(player, HitPayload.SKILL);
		return true;
	}
}
