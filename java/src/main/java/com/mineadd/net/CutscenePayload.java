package com.mineadd.net;

import com.mineadd.Mineadd;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.phys.Vec3;

/**
 * Satu adegan kamera lengkap. Server yang menyusun, client yang memutar, jadi ultimate NPC lain
 * cukup membuat daftar shot baru tanpa kode client tambahan.
 */
public record CutscenePayload(int length, Component title, Component subtitle, Caption caption, List<Shot> shots, List<Fade> fades)
		implements CustomPacketPayload {
	public static final Type<CutscenePayload> TYPE = new Type<>(Mineadd.id("cutscene"));

	/** Kapan namanya muncul. grand = besar di tengah untuk bos, bukan di pojok kiri bawah. */
	public record Caption(int tick, boolean grand) {
		static final StreamCodec<RegistryFriendlyByteBuf, Caption> CODEC = StreamCodec.composite(
				ByteBufCodecs.VAR_INT, Caption::tick, ByteBufCodecs.BOOL, Caption::grand, Caption::new);
	}

	/** Mulai di tick ini, kamera pindah ke pos sambil melihat lookAt. ease = 0 berarti langsung pindah; negatif = selama -ease tick dengan laju tetap, untuk gerak panjang yang disusun dari banyak titik. */
	public record Shot(int tick, int ease, Vec3 pos, Vec3 lookAt) {
		static final StreamCodec<RegistryFriendlyByteBuf, Shot> CODEC = StreamCodec.of(
				(buf, s) -> {
					buf.writeVarInt(s.tick);
					buf.writeVarInt(s.ease);
					Vec3.STREAM_CODEC.encode(buf, s.pos);
					Vec3.STREAM_CODEC.encode(buf, s.lookAt);
				},
				buf -> new Shot(buf.readVarInt(), buf.readVarInt(), Vec3.STREAM_CODEC.decode(buf), Vec3.STREAM_CODEC.decode(buf)));
	}

	/** Layar memudar ke warna rgb (in), bertahan (hold), lalu kembali (out). Satuan tick. */
	public record Fade(int tick, int rgb, int in, int hold, int out) {
		static final StreamCodec<RegistryFriendlyByteBuf, Fade> CODEC = StreamCodec.composite(
				ByteBufCodecs.VAR_INT, Fade::tick,
				ByteBufCodecs.INT, Fade::rgb,
				ByteBufCodecs.VAR_INT, Fade::in,
				ByteBufCodecs.VAR_INT, Fade::hold,
				ByteBufCodecs.VAR_INT, Fade::out,
				Fade::new);
	}

	public static final StreamCodec<RegistryFriendlyByteBuf, CutscenePayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, CutscenePayload::length,
			ComponentSerialization.STREAM_CODEC, CutscenePayload::title,
			ComponentSerialization.STREAM_CODEC, CutscenePayload::subtitle,
			Caption.CODEC, CutscenePayload::caption,
			Shot.CODEC.apply(ByteBufCodecs.list()), CutscenePayload::shots,
			Fade.CODEC.apply(ByteBufCodecs.list()), CutscenePayload::fades,
			CutscenePayload::new);

	@Override
	public Type<CutscenePayload> type() {
		return TYPE;
	}
}
