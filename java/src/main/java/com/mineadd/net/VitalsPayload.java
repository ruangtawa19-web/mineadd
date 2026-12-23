package com.mineadd.net;

import com.mineadd.Mineadd;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Mana dan energi pemain (0 sampai 100), dan sisa jeda tiap skill dalam tick, seurut magic.Skill. */
public record VitalsPayload(int mana, int energy, List<Integer> cooldowns) implements CustomPacketPayload {
	public static final Type<VitalsPayload> TYPE = new Type<>(Mineadd.id("vitals"));
	public static final StreamCodec<RegistryFriendlyByteBuf, VitalsPayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, VitalsPayload::mana,
			ByteBufCodecs.VAR_INT, VitalsPayload::energy,
			ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list()), VitalsPayload::cooldowns,
			VitalsPayload::new);

	@Override
	public Type<VitalsPayload> type() {
		return TYPE;
	}
}
