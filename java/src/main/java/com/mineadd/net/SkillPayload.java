package com.mineadd.net;

import com.mineadd.Mineadd;
import com.mineadd.magic.Skill;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Dari client: pemain menekan tombol skill. x dan z = arah menghindar di dunia, 0 0 = mundur. */
public record SkillPayload(Skill skill, float x, float z) implements CustomPacketPayload {
	public static final Type<SkillPayload> TYPE = new Type<>(Mineadd.id("skill"));
	/** Nomor di luar daftar dianggap skill pertama, yang memang tidak bisa dipicu lewat paket. */
	private static final StreamCodec<ByteBuf, Skill> SKILL =
			ByteBufCodecs.VAR_INT.map(i -> Skill.values()[i < 0 || i >= Skill.values().length ? 0 : i], Skill::ordinal);
	public static final StreamCodec<RegistryFriendlyByteBuf, SkillPayload> CODEC = StreamCodec.composite(
			SKILL, SkillPayload::skill,
			ByteBufCodecs.FLOAT, SkillPayload::x,
			ByteBufCodecs.FLOAT, SkillPayload::z,
			SkillPayload::new);

	@Override
	public Type<SkillPayload> type() {
		return TYPE;
	}
}
