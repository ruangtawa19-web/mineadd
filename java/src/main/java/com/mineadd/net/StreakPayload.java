package com.mineadd.net;

import com.mineadd.Mineadd;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Kombo yang sedang berjalan, untuk penandanya di layar: langkah rantai pukulan, jumlah kena, tambahan damage dalam persen, dan banyaknya skill berbeda yang disambung. */
public record StreakPayload(int step, int hits, int percent, int links) implements CustomPacketPayload {
	public static final StreakPayload NONE = new StreakPayload(0, 0, 0, 0);
	public static final Type<StreakPayload> TYPE = new Type<>(Mineadd.id("streak"));
	public static final StreamCodec<RegistryFriendlyByteBuf, StreakPayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, StreakPayload::step, ByteBufCodecs.VAR_INT, StreakPayload::hits,
			ByteBufCodecs.VAR_INT, StreakPayload::percent, ByteBufCodecs.VAR_INT, StreakPayload::links, StreakPayload::new);

	@Override
	public Type<StreakPayload> type() {
		return TYPE;
	}
}
