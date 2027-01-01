package com.mineadd.net;

import com.mineadd.Mineadd;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Mana dan energi pemain (0 sampai 100), dan sisa tick gerakan serangan, gerakan menghindar, dan jeda makan cepat. */
public record VitalsPayload(int mana, int energy, int attacking, int evading, int meal) implements CustomPacketPayload {
	public static final Type<VitalsPayload> TYPE = new Type<>(Mineadd.id("vitals"));
	public static final StreamCodec<RegistryFriendlyByteBuf, VitalsPayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, VitalsPayload::mana,
			ByteBufCodecs.VAR_INT, VitalsPayload::energy,
			ByteBufCodecs.VAR_INT, VitalsPayload::attacking,
			ByteBufCodecs.VAR_INT, VitalsPayload::evading,
			ByteBufCodecs.VAR_INT, VitalsPayload::meal,
			VitalsPayload::new);

	@Override
	public Type<VitalsPayload> type() {
		return TYPE;
	}
}
