package com.mineadd.net;

import com.mineadd.Mineadd;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Isi panel dungeon. nextWave dalam detik, -1 = tidak ada gelombang lagi. objective = akhiran kunci mineadd.objective.* */
public record HudPayload(String objective, int nextWave, int monsters, int maxMonsters, List<Member> party) implements CustomPacketPayload {
	public static final Type<HudPayload> TYPE = new Type<>(Mineadd.id("hud"));

	/** id = nama gambar wajah di gui/sprites/portrait. Nyawa, mana, energi 0 sampai 1. back = detik sampai dia kembali, 0 = masih berdiri, -1 = tidak akan kembali. */
	public record Member(String id, Component name, float health, float mana, float energy, int back) {
		static final StreamCodec<RegistryFriendlyByteBuf, Member> CODEC = StreamCodec.composite(
				ByteBufCodecs.STRING_UTF8, Member::id,
				ComponentSerialization.STREAM_CODEC, Member::name,
				ByteBufCodecs.FLOAT, Member::health,
				ByteBufCodecs.FLOAT, Member::mana,
				ByteBufCodecs.FLOAT, Member::energy,
				ByteBufCodecs.VAR_INT, Member::back,
				Member::new);
	}

	public static final StreamCodec<RegistryFriendlyByteBuf, HudPayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.STRING_UTF8, HudPayload::objective,
			ByteBufCodecs.INT, HudPayload::nextWave,
			ByteBufCodecs.VAR_INT, HudPayload::monsters,
			ByteBufCodecs.VAR_INT, HudPayload::maxMonsters,
			Member.CODEC.apply(ByteBufCodecs.list()), HudPayload::party,
			HudPayload::new);

	@Override
	public Type<HudPayload> type() {
		return TYPE;
	}
}
