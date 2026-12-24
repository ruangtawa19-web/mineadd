package com.mineadd.net;

import com.mineadd.Mineadd;
import com.mineadd.entity.CompanionEntity;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/** Nyawa yang benar-benar hilang dari satu pukulan, untuk angka di atas yang kena. */
public record DamagePayload(int victim, float amount, int kind) implements CustomPacketPayload {
	/** Dari pemain yang menerima pesan ini, dari yang lain, atau mengenai pemain dan pendamping. */
	public static final int MINE = 0, OTHER = 1, TAKEN = 2;
	private static final double RANGE = 48;
	public static final Type<DamagePayload> TYPE = new Type<>(Mineadd.id("damage"));
	public static final StreamCodec<RegistryFriendlyByteBuf, DamagePayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, DamagePayload::victim, ByteBufCodecs.FLOAT, DamagePayload::amount, ByteBufCodecs.VAR_INT, DamagePayload::kind, DamagePayload::new);

	public static void send(LivingEntity victim, Entity attacker, float amount) {
		boolean friend = victim instanceof Player || victim instanceof CompanionEntity;
		for (ServerPlayer player : PlayerLookup.tracking(victim)) {
			send(player, victim, friend ? TAKEN : attacker == player ? MINE : OTHER, amount);
		}
		if (victim instanceof ServerPlayer self) { // tidak termasuk yang melacak dirinya sendiri
			send(self, victim, TAKEN, amount);
		}
	}

	private static void send(ServerPlayer player, LivingEntity victim, int kind, float amount) {
		if (player.distanceToSqr(victim) < RANGE * RANGE && ServerPlayNetworking.canSend(player, TYPE)) {
			ServerPlayNetworking.send(player, new DamagePayload(victim.getId(), amount, kind));
		}
	}

	@Override
	public Type<DamagePayload> type() {
		return TYPE;
	}
}
