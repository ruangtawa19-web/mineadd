package com.mineadd.lab;

import com.mineadd.Mineadd;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.RecipeHolder;

/**
 * Buku eksperimen tiap pemain: resep yang sudah ditemukan, yang sudah pernah berhasil dibuat, dan catatan percobaan. Tersimpan di dunia dan tetap ada sesudah mati.
 * Untuk thread cerita: {@link #made} memberi tahu apakah pemain sudah berhasil membuat sesuatu, {@link #teach} mengajarkan resep.
 */
public final class LabBook {
	static final int PAGES = 40;

	/** Nama tersimpan di dunia: tambah di akhir, jangan hapus atau ganti. */
	public enum Outcome {
		/** Berhasil penuh. */
		SUCCESS,
		/** Jadi, tapi cacat: senjata sudah aus, atau hasilnya separuh. */
		UNSTABLE,
		/** Meja racik: reaksinya padam, bahannya selamat. */
		FIZZLE,
		/** Susunannya tidak dikenal; bahannya selamat. value = kecocokan dengan resep terdekat. */
		UNKNOWN,
		/** Tungku paduan: terlalu tidak stabil, separuh campuran jadi terak. */
		MELTDOWN;

		static final Codec<Outcome> CODEC = Codec.STRING.xmap(s -> valueOf(s.toUpperCase(Locale.ROOT)), Outcome::id);

		public String id() {
			return name().toLowerCase(Locale.ROOT);
		}
	}

	/** result kosong = tidak ada yang dihasilkan. parts: beberapa bahan pertama yang berbeda. */
	public record Entry(int number, Outcome outcome, Optional<Item> result, List<Item> parts, int value) {
		private static final Codec<Item> ITEM = BuiltInRegistries.ITEM.byNameCodec();
		static final Codec<Entry> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.INT.fieldOf("number").forGetter(Entry::number), Outcome.CODEC.fieldOf("outcome").forGetter(Entry::outcome),
				ITEM.optionalFieldOf("result").forGetter(Entry::result), ITEM.listOf().fieldOf("parts").forGetter(Entry::parts), Codec.INT.fieldOf("value").forGetter(Entry::value)).apply(i, Entry::new));
		private static final StreamCodec<RegistryFriendlyByteBuf, Item> ITEM_STREAM = ByteBufCodecs.registry(net.minecraft.core.registries.Registries.ITEM);
		static final StreamCodec<RegistryFriendlyByteBuf, Entry> STREAM = StreamCodec.composite(ByteBufCodecs.VAR_INT, Entry::number, ByteBufCodecs.VAR_INT.map(n -> Outcome.values()[n], Outcome::ordinal), Entry::outcome,
				ByteBufCodecs.optional(ITEM_STREAM), Entry::result, ITEM_STREAM.apply(ByteBufCodecs.list()), Entry::parts, ByteBufCodecs.VAR_INT, Entry::value, Entry::new);
	}

	/** Isi buku. log: yang terbaru di depan. */
	public record Data(Set<ResourceLocation> known, Set<ResourceLocation> made, List<Entry> log) implements CustomPacketPayload {
		static final Data EMPTY = new Data(Set.of(), Set.of(), List.of());
		private static final Codec<Set<ResourceLocation>> IDS = ResourceLocation.CODEC.listOf().xmap(LinkedHashSet::new, List::copyOf);
		static final Codec<Data> CODEC = RecordCodecBuilder.create(i -> i.group(IDS.optionalFieldOf("known", Set.of()).forGetter(Data::known), IDS.optionalFieldOf("made", Set.of()).forGetter(Data::made),
				Entry.CODEC.listOf().optionalFieldOf("log", List.of()).forGetter(Data::log)).apply(i, Data::new));
		private static final StreamCodec<io.netty.buffer.ByteBuf, Set<ResourceLocation>> IDS_STREAM = ByteBufCodecs.collection(LinkedHashSet::new, ResourceLocation.STREAM_CODEC).map(s -> s, LinkedHashSet::new);
		static final StreamCodec<RegistryFriendlyByteBuf, Data> STREAM = StreamCodec.composite(IDS_STREAM, Data::known, IDS_STREAM, Data::made, Entry.STREAM.apply(ByteBufCodecs.list()), Data::log, Data::new);
		public static final Type<Data> TYPE = new Type<>(Mineadd.id("lab_book"));

		@Override
		public Type<Data> type() {
			return TYPE;
		}
	}

	private static final AttachmentType<Data> SAVED = AttachmentRegistry.<Data>builder().persistent(Data.CODEC).copyOnDeath().buildAndRegister(Mineadd.id("lab_book"));

	private LabBook() {}

	static void register() {
		PayloadTypeRegistry.playS2C().register(Data.TYPE, Data.STREAM);
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> sync(handler.player));
	}

	public static Data of(ServerPlayer player) {
		return player.getAttachedOrElse(SAVED, Data.EMPTY);
	}

	public static boolean knows(ServerPlayer player, RecipeHolder<? extends LabRecipe<?>> recipe) {
		return recipe.value().known() || of(player).known.contains(recipe.id());
	}

	/** Pemain ini sudah pernah berhasil membuatnya, termasuk yang cacat. Contoh id: mineadd:matrix/runeblade, mineadd:alloy/rune_steel. */
	public static boolean made(ServerPlayer player, ResourceLocation recipe) {
		return of(player).made.contains(recipe);
	}

	/** @return false kalau sudah tahu */
	public static boolean teach(ServerPlayer player, ResourceLocation recipe) {
		Data data = of(player);
		Set<ResourceLocation> known = new LinkedHashSet<>(data.known);
		if (!known.add(recipe)) {
			return false;
		}
		save(player, new Data(known, data.made, data.log));
		return true;
	}

	static void write(ServerPlayer player, RecipeHolder<? extends LabRecipe<?>> recipe, Outcome outcome, Optional<Item> result, List<Item> parts, int value) {
		Data data = of(player);
		Set<ResourceLocation> known = new LinkedHashSet<>(data.known), made = new LinkedHashSet<>(data.made);
		if (recipe != null) {
			known.add(recipe.id());
			if (outcome == Outcome.SUCCESS || outcome == Outcome.UNSTABLE) {
				made.add(recipe.id());
			}
		}
		List<Entry> log = new ArrayList<>(data.log);
		log.addFirst(new Entry(data.log.isEmpty() ? 1 : data.log.getFirst().number + 1, outcome, result, List.copyOf(parts), value));
		save(player, new Data(known, made, List.copyOf(log.subList(0, Math.min(PAGES, log.size())))));
	}

	private static void save(ServerPlayer player, Data data) {
		player.setAttached(SAVED, data);
		sync(player);
	}

	private static void sync(ServerPlayer player) {
		if (ServerPlayNetworking.canSend(player, Data.TYPE)) {
			ServerPlayNetworking.send(player, of(player));
		}
	}
}
