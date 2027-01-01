package com.mineadd.net;

import com.mineadd.Mineadd;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Level pemain. need 0 = sudah level tertinggi. gained = XP yang baru didapat, note = kabar yang ditampilkan sebentar. */
public record LevelPayload(int level, int xp, int need, int gained, int note) implements CustomPacketPayload {
	public static final int NONE = 0, UP = 1, WEAK = 2, DRAINED = 3;
	public static final Type<LevelPayload> TYPE = new Type<>(Mineadd.id("level"));
	public static final StreamCodec<RegistryFriendlyByteBuf, LevelPayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, LevelPayload::level, ByteBufCodecs.VAR_INT, LevelPayload::xp, ByteBufCodecs.VAR_INT, LevelPayload::need,
			ByteBufCodecs.VAR_INT, LevelPayload::gained, ByteBufCodecs.VAR_INT, LevelPayload::note, LevelPayload::new);

	@Override
	public Type<LevelPayload> type() {
		return TYPE;
	}
}
