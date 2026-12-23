package com.mineadd.net;

import com.mineadd.Mineadd;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

/** Gerak kamera penyerang: tersentak maju saat pukulannya kena, mundur saat merapal. kind: {@link #HIT}, 1 sampai 3 = pukulan beruntun ke berapa, {@link #LANCE}, atau {@link #SKILL} = skill lewat tombol. */
public record HitPayload(int kind) implements CustomPacketPayload {
	public static final int HIT = 0, FINISHER = 3, LANCE = 4, SKILL = 5;
	public static final Type<HitPayload> TYPE = new Type<>(Mineadd.id("hit"));
	public static final StreamCodec<RegistryFriendlyByteBuf, HitPayload> CODEC =
			StreamCodec.composite(ByteBufCodecs.VAR_INT, HitPayload::kind, HitPayload::new);

	public static void send(ServerPlayer player, int kind) {
		if (ServerPlayNetworking.canSend(player, TYPE)) {
			ServerPlayNetworking.send(player, new HitPayload(kind));
		}
	}

	@Override
	public Type<HitPayload> type() {
		return TYPE;
	}
}
