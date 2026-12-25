package com.mineadd.net;

import com.mineadd.Mineadd;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Guncangan layar. strength 0..1, melemah sampai habis dalam ticks. */
public record ShakePayload(float strength, int ticks) implements CustomPacketPayload {
	public static final Type<ShakePayload> TYPE = new Type<>(Mineadd.id("shake"));
	public static final StreamCodec<RegistryFriendlyByteBuf, ShakePayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.FLOAT, ShakePayload::strength,
			ByteBufCodecs.VAR_INT, ShakePayload::ticks,
			ShakePayload::new);

	@Override
	public Type<ShakePayload> type() {
		return TYPE;
	}
}
