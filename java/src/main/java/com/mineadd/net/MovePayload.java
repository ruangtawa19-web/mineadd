package com.mineadd.net;

import com.mineadd.Mineadd;
import com.mineadd.magic.Skill;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Gerakan badan pemain, untuk semua yang melihatnya. Namanya ada di client/anim/Moves. */
public record MovePayload(int player, String move) implements CustomPacketPayload {
	public static final Type<MovePayload> TYPE = new Type<>(Mineadd.id("move"));
	public static final StreamCodec<RegistryFriendlyByteBuf, MovePayload> CODEC =
			StreamCodec.composite(ByteBufCodecs.VAR_INT, MovePayload::player, ByteBufCodecs.STRING_UTF8, MovePayload::move, MovePayload::new);

	public static void send(ServerPlayer player, String move) {
		MovePayload payload = new MovePayload(player.getId(), move);
		PlayerLookup.tracking(player).forEach(p -> send(p, payload));
		send(player, payload);
	}

	/** way: arah menghindar di dunia. */
	public static void send(ServerPlayer player, Skill skill, Vec3 way) {
		if (!skill.evades() || skill == Skill.PARRY) {
			send(player, skill.id());
			return;
		}
		double turn = way.horizontalDistanceSqr() < 1e-4 ? skill == Skill.BLINK ? 0 : 180 : Mth.wrapDegrees(Math.toDegrees(Math.atan2(-way.x, way.z)) - player.getYRot());
		send(player, "dodge_" + (Math.abs(turn) <= 45 ? "f" : Math.abs(turn) >= 135 ? "b" : turn > 0 ? "r" : "l"));
	}

	private static void send(ServerPlayer to, MovePayload payload) {
		if (ServerPlayNetworking.canSend(to, TYPE)) {
			ServerPlayNetworking.send(to, payload);
		}
	}

	@Override
	public Type<MovePayload> type() {
		return TYPE;
	}
}
