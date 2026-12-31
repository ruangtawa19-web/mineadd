package com.mineadd.magic.fuse;

import com.mineadd.Mineadd;
import com.mineadd.level.Levels;
import com.mineadd.magic.Wands;
import com.mineadd.magic.art.Mastery;
import com.mineadd.magic.art.Rank;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.serialization.Codec;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.stream.DoubleStream;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.gamerule.v1.GameRuleBuilder;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.commands.CommandPermissionLevels;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.IntegerArgument;
import net.minecraft.commands.arguments.StringArgument;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.gamerules.GameRule;
import net.minecraft.world.level.gamerules.GameRuleCategory;

/** Level 1 sampai 100 tiap jurus temuan, naik dari mengenai monster sungguhan. Rank D sampai SSS dihitung dari levelnya. */
public final class Practice {
	/** Ke client: poin jurus yang berubah; saat masuk dunia semuanya, dimulai dengan fresh = buang yang lama. */
	public record Points(boolean fresh, Map<String, Integer> points) implements CustomPacketPayload {
		public static final Type<Points> TYPE = new Type<>(Mineadd.id("fuse_points"));
		static final StreamCodec<RegistryFriendlyByteBuf, Points> CODEC = StreamCodec.composite(ByteBufCodecs.BOOL, Points::fresh,
				ByteBufCodecs.map(HashMap::new, ByteBufCodecs.STRING_UTF8, ByteBufCodecs.VAR_INT), Points::points, Points::new);

		@Override
		public Type<Points> type() {
			return TYPE;
		}
	}

	public static final int MOST = 100;
	/** Level pertama tiap rank. */
	private static final int[] RANKS = {1, 10, 25, 40, 60, 80, 95};
	/** Poin disimpan dalam persepuluhan. Satu musuh yang kena = 10; ultimate seperlimanya. */
	private static final int HIT = 10, HIT_ULTIMATE = 2;
	/** Yang dihitung dari satu pemakaian, dan dari satu monster sebelum poinnya tinggal seperlima. */
	private static final int FOES = 5, FRESH_HITS = 10;
	/** Lesatan terakhir di rantai penuh bernilai lebih. */
	static final float FULL_CHAIN = 1.5f;
	/** Tiap level: damage bertambah, biaya dan jedanya berkurang. */
	private static final float DAMAGE = 0.01f, CHEAPER = 0.002f, QUICKER = 0.003f;
	/** Poin yang dibutuhkan untuk sampai di level itu. */
	private static final int[] NEED = new int[MOST + 1];

	static {
		double sum = 0;
		for (int level = 1; level < MOST; level++) {
			sum += 10 * HIT * Math.pow(1.05, level);
			NEED[level + 1] = (int) Math.round(sum);
		}
	}

	/** id jurus -> poin. Hanya yang pernah dipakai, dan id yang tidak dikenal versi ini tetap disimpan. */
	private static final AttachmentType<Map<String, Integer>> SAVED = AttachmentRegistry.<Map<String, Integer>>builder()
			.persistent(Codec.unboundedMap(Codec.STRING, Codec.INT)).copyOnDeath().buildAndRegister(Mineadd.id("latihan"));
	/** Di monsternya: pemain dan jurus -> berapa kali sudah dihitung. Tidak disimpan. */
	private static final AttachmentType<Map<String, Integer>> TAUGHT = AttachmentRegistry.create(Mineadd.id("fuse_taught"));
	private static final int BATCH = 2000;
	/** Nyala: level jurus berhenti di level pemainnya. */
	static final GameRule<Boolean> CAP = GameRuleBuilder.forBoolean(false).category(GameRuleCategory.PLAYER).buildAndRegister(Mineadd.id("cap_skill_level"));

	private Practice() {}

	static void register() {
		Growth.register();
		PayloadTypeRegistry.clientboundPlay().register(Points.TYPE, Points.CODEC);
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
			send(handler.player, new Points(true, Map.of()));
			Map<String, Integer> batch = new HashMap<>();
			all(handler.player).forEach((id, points) -> {
				batch.put(id, points);
				if (batch.size() == BATCH) {
					send(handler.player, new Points(false, Map.copyOf(batch)));
					batch.clear();
				}
			});
			send(handler.player, new Points(false, batch));
		});
		// Untuk mencoba tanpa menunggu: /mineadd level 95 dash/strike
		CommandRegistrationCallback.EVENT.register((dispatcher, access, environment) -> dispatcher.register(Commands.literal("mineadd")
				.then(Commands.literal("level").requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS)).then(Commands.argument("level", IntegerArgument.integer(1, MOST))
						.then(Commands.argument("jurus", StringArgument.greedyString()).executes(Practice::command))))));
	}

	private static int command(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
		Cast cast = Cast.byId(StringArgument.getString(c, "jurus"));
		if (cast == null) {
			c.getSource().sendFailure(Component.translatable("mineadd.fuse.unknown"));
			return 0;
		}
		int level = IntegerArgument.getInteger(c, "level");
		set(c.getSource().getPlayerOrException(), cast, NEED[level]);
		c.getSource().sendSuccess(() -> Component.translatable("mineadd.fuse.level", cast.name(), level, rank(level).name()), false);
		return level;
	}

	private static void send(ServerPlayer player, Points payload) {
		if (ServerPlayNetworking.canSend(player, Points.TYPE)) {
			ServerPlayNetworking.send(player, payload);
		}
	}

	private static Map<String, Integer> all(ServerPlayer player) {
		return player.getAttachedOrElse(SAVED, Map.of());
	}

	static int points(ServerPlayer player, Cast cast) {
		return all(player).getOrDefault(cast.id(), 0);
	}

	static int level(ServerPlayer player, Cast cast) {
		return level(points(player, cast));
	}

	public static int level(int points) {
		int at = Arrays.binarySearch(NEED, 1, MOST + 1, points);
		return at >= 0 ? at : -at - 2;
	}

	/** Seberapa jauh ke level berikutnya, 0 sampai 1. */
	public static float progress(int points) {
		int level = level(points);
		return level == MOST ? 1 : (points - NEED[level]) / (float) (NEED[level + 1] - NEED[level]);
	}

	public static Rank rank(int level) {
		int rank = 0;
		while (rank + 1 < RANKS.length && level >= RANKS[rank + 1]) {
			rank++;
		}
		return Rank.values()[rank];
	}

	/** Loncat di tiap rank, dan sedikit di tiap level di antaranya. */
	static float damage(Cast cast, int level) {
		Rank rank = rank(level);
		return Growth.DAMAGE.at(cast, rank) + (level - RANKS[rank.ordinal()]) * DAMAGE;
	}

	static int cost(int whole, int level) {
		return whole == 0 ? 0 : Math.max(1, Math.round(whole * (1 - (level - 1) * CHEAPER)));
	}

	static int rest(int whole, int level) {
		return Math.round(whole * (1 - (level - 1) * QUICKER));
	}

	/** Damage tiap jurus temuan yang bisa dipakai dengan bawaannya, untuk menyesuaikan nyawa bos ({@link Mastery#strength}). */
	public static DoubleStream strengths(ServerPlayer player) {
		return all(player).entrySet().stream().mapToDouble(entry -> {
			Cast cast = Cast.byId(entry.getKey());
			return cast == null ? 1 : damage(cast, level(entry.getValue())) * (cast.thing().isSkill() ? 1 : Wands.best(player, cast.first(), cast.second()));
		});
	}

	/** Untuk satu pemakaian: tiap musuh dihitung sekali. */
	static Consumer<LivingEntity> counter(ServerPlayer player, Cast cast, float worth) {
		Set<LivingEntity> counted = new HashSet<>();
		return e -> {
			if (counted.size() < FOES && counted.add(e)) {
				float points = (cast.isUltimate() ? HIT_ULTIMATE : HIT) * worth * weight(player, cast, e);
				if (points >= 1) {
					add(player, cast, Math.round(points));
				}
			}
		};
	}

	/** 0 sampai 1: monster yang tidak bisa melawan tidak bernilai, dan monster atau tempat yang itu-itu saja makin tidak bernilai. */
	private static float weight(ServerPlayer player, Cast cast, LivingEntity e) {
		if (player.getAbilities().instabuild || player.isSpectator() || Levels.prey(e) < 1 || e instanceof Mob mob && mob.isNoAi()) {
			return 0;
		}
		int taught = e.getAttachedOrCreate(TAUGHT, HashMap::new).merge(player.getUUID() + cast.id(), 1, Integer::sum);
		return (float) Levels.freshness(player, e) * (Levels.isBoss(e) || taught <= FRESH_HITS ? 1 : 0.2f);
	}

	static void add(ServerPlayer player, Cast cast, int points) {
		int before = points(player, cast), most = NEED[MOST];
		if (player.level().getGameRules().get(CAP) && Levels.of(player).level() < MOST) {
			most = Math.max(before, NEED[Levels.of(player).level() + 1] - 1);
		}
		int after = Math.min(most, before + points), level = level(after);
		set(player, cast, after);
		if (level == level(before)) {
			return;
		}
		Rank rank = rank(level);
		if (rank != rank(level(before))) {
			Mastery.announce(player, cast.name(), rank);
		} else {
			player.sendOverlayMessage(Component.translatable("mineadd.fuse.level", cast.name(), level, rank.name()).withColor(rank.color));
		}
	}

	static void set(ServerPlayer player, Cast cast, int points) {
		Map<String, Integer> next = new HashMap<>(all(player));
		next.put(cast.id(), points);
		player.setAttached(SAVED, Map.copyOf(next));
		send(player, new Points(false, Map.of(cast.id(), points)));
	}

	/** Poin awal level itu. */
	static int need(int level) {
		return NEED[level];
	}
}
