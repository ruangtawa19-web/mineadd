package com.mineadd.magic.fuse;

import com.mineadd.Mineadd;
import net.minecraft.commands.arguments.StringArgument;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.HashMap;
import java.util.Map;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** Temuan tiap pemain: tersimpan di dunia dan tetap ada sesudah mati. Hasil gabungan selalu diputuskan di sini, di sisi server. */
public final class Grimoire {
	/** Bahan yang pertama kali menghasilkannya dan kapan (milidetik jam komputer). */
	public record Found(String a, String b, long at) {
		static final Codec<Found> CODEC = RecordCodecBuilder.create(i -> i.group(
				Codec.STRING.fieldOf("a").forGetter(Found::a),
				Codec.STRING.fieldOf("b").forGetter(Found::b),
				Codec.LONG.fieldOf("at").forGetter(Found::at)).apply(i, Found::new));
	}

	/** @param problem null kalau berhasil; thing null kalau gagal */
	public record Outcome(Thing thing, boolean isNew, Thing.Problem problem) {}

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

	private Grimoire() {}

	public static void register() {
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
			return new Outcome(null, false, problem);
		}
		Thing thing = a.join(b);
		boolean isNew = !knows(player, thing);
		if (isNew) {
			Map<String, Found> next = new HashMap<>(found(player));
			next.put(thing.id(), new Found(a.id(), b.id(), System.currentTimeMillis()));
			player.setAttached(SAVED, new Saved(VERSION, Map.copyOf(next)));
		}
		return new Outcome(thing, isNew, null);
	}
}
