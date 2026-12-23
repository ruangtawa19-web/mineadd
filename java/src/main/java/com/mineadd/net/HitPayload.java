package com.mineadd.net;

import com.mineadd.Mineadd;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

/** Gerak kamera penyerang: tersentak mundur saat merapal sihir, tersentak maju saat pukulannya kena. */
public record HitPayload(boolean cast) implements CustomPacketPayload {
	public static final Type<HitPayload> TYPE = new Type<>(Mineadd.id("hit"));
	public static final StreamCodec<RegistryFriendlyByteBuf, HitPayload> CODEC =
			StreamCodec.composite(ByteBufCodecs.BOOL, HitPayload::cast, HitPayload::new);

	public static void send(ServerPlayer player, boolean cast) {
		if (ServerPlayNetworking.canSend(player, TYPE)) {
			ServerPlayNetworking.send(player, new HitPayload(cast));
		}
	}

	@Override
	public Type<HitPayload> type() {
		return TYPE;
	}
}
