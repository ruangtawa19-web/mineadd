package com.mineadd.magic.craft;

import com.mineadd.Mineadd;
import java.util.List;
import java.util.Optional;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Semua paket racikan. Dari client hanya permintaan; bahan, jarak, biaya, dan jeda diperiksa server. */
public final class CraftPayloads {
	private CraftPayloads() {}

	/** Dari client: di meja di pos, isi slot dengan racikan baru, atau kosongkan menjadi gulungan kalau formula kosong. */
	public record Brew(BlockPos pos, int slot, Optional<Formula> formula) implements CustomPacketPayload {
		public static final Type<Brew> TYPE = new Type<>(Mineadd.id("craft_brew"));
		static final StreamCodec<RegistryFriendlyByteBuf, Brew> CODEC = StreamCodec.composite(BlockPos.STREAM_CODEC, Brew::pos,
				ByteBufCodecs.VAR_INT, Brew::slot, ByteBufCodecs.optional(Formula.STREAM_CODEC), Brew::formula, Brew::new);

		@Override
		public Type<Brew> type() {
			return TYPE;
		}
	}

	/** Dari client: pakai isi slot ini. */
	public record Use(int slot) implements CustomPacketPayload {
		public static final Type<Use> TYPE = new Type<>(Mineadd.id("craft_use"));
		static final StreamCodec<RegistryFriendlyByteBuf, Use> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Use::slot, Use::new);

		@Override
		public Type<Use> type() {
			return TYPE;
		}
	}

	/** Ke client: isi semua slot, dan sisa jeda tiap slot dalam tick. */
	public record Slots(List<Optional<Formula>> slots, List<Integer> cooldowns) implements CustomPacketPayload {
		public static final Type<Slots> TYPE = new Type<>(Mineadd.id("craft_slots"));
		static final StreamCodec<RegistryFriendlyByteBuf, Slots> CODEC = StreamCodec.composite(ByteBufCodecs.optional(Formula.STREAM_CODEC).apply(ByteBufCodecs.list(CraftBook.SLOTS)), Slots::slots,
				ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list(CraftBook.SLOTS)), Slots::cooldowns, Slots::new);

		@Override
		public Type<Slots> type() {
			return TYPE;
		}
	}

	/** Ke client: buka layar racik untuk meja di pos. */
	public record Open(BlockPos pos) implements CustomPacketPayload {
		public static final Type<Open> TYPE = new Type<>(Mineadd.id("craft_open"));
		static final StreamCodec<RegistryFriendlyByteBuf, Open> CODEC = StreamCodec.composite(BlockPos.STREAM_CODEC, Open::pos, Open::new);

		@Override
		public Type<Open> type() {
			return TYPE;
		}
	}

	static void register() {
		PayloadTypeRegistry.playC2S().register(Brew.TYPE, Brew.CODEC);
		PayloadTypeRegistry.playC2S().register(Use.TYPE, Use.CODEC);
		PayloadTypeRegistry.playS2C().register(Slots.TYPE, Slots.CODEC);
		PayloadTypeRegistry.playS2C().register(Open.TYPE, Open.CODEC);
	}
}
