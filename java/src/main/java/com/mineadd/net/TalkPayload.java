package com.mineadd.net;

import com.mineadd.Mineadd;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Satu kalimat tokoh untuk kotak dialog. speaker = nama gambar wajah di gui/sprites/portrait. */
public record TalkPayload(String speaker, Component name, Component text) implements CustomPacketPayload {
	public static final Type<TalkPayload> TYPE = new Type<>(Mineadd.id("talk"));
	public static final StreamCodec<RegistryFriendlyByteBuf, TalkPayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.STRING_UTF8, TalkPayload::speaker,
			ComponentSerialization.STREAM_CODEC, TalkPayload::name,
			ComponentSerialization.STREAM_CODEC, TalkPayload::text,
			TalkPayload::new);

	@Override
	public Type<TalkPayload> type() {
		return TYPE;
	}
}
