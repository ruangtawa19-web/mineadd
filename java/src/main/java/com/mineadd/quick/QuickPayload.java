package com.mineadd.quick;

import com.mineadd.Mineadd;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.util.ByIdMap;

/** Dari client: pakai benda cepat ini. Benda mana yang keluar dan boleh tidaknya diputuskan server. */
public record QuickPayload(QuickItem item) implements CustomPacketPayload {
	public static final Type<QuickPayload> TYPE = new Type<>(Mineadd.id("quick"));
	static final StreamCodec<RegistryFriendlyByteBuf, QuickPayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.idMapper(ByIdMap.continuous(QuickItem::ordinal, QuickItem.values(), ByIdMap.OutOfBoundsStrategy.ZERO), QuickItem::ordinal), QuickPayload::item,
			QuickPayload::new);

	@Override
	public Type<QuickPayload> type() {
		return TYPE;
	}
}
