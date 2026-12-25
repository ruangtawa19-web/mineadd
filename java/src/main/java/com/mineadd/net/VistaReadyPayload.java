package com.mineadd.net;

import com.mineadd.Mineadd;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Client sudah selesai menggambar dunia di balik layar hitam, jadi adegan penutup boleh dibuka. */
public record VistaReadyPayload() implements CustomPacketPayload {
	public static final Type<VistaReadyPayload> TYPE = new Type<>(Mineadd.id("vista_ready"));
	public static final StreamCodec<RegistryFriendlyByteBuf, VistaReadyPayload> CODEC = StreamCodec.unit(new VistaReadyPayload());

	@Override
	public Type<VistaReadyPayload> type() {
		return TYPE;
	}
}
