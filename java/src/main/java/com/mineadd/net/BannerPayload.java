package com.mineadd.net;

import com.mineadd.Mineadd;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Judul besar di tengah layar: masuk dungeon, bos muncul, bos kalah. rgb = warna judulnya. */
public record BannerPayload(Component title, Component subtitle, int rgb) implements CustomPacketPayload {
	public static final Type<BannerPayload> TYPE = new Type<>(Mineadd.id("banner"));
	public static final StreamCodec<RegistryFriendlyByteBuf, BannerPayload> CODEC = StreamCodec.composite(
			ComponentSerialization.STREAM_CODEC, BannerPayload::title,
			ComponentSerialization.STREAM_CODEC, BannerPayload::subtitle,
			ByteBufCodecs.INT, BannerPayload::rgb,
			BannerPayload::new);

	@Override
	public Type<BannerPayload> type() {
		return TYPE;
	}
}
