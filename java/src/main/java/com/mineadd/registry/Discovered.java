package com.mineadd.registry;

import com.mineadd.Mineadd;
import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import java.util.HashMap;
import java.util.Map;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/** Buatan yang pernah ditemukan tiap pemain, per jenis ("alloy", "rune", "dish"), dengan waktu pertamanya. Id yang tidak dikenal versi ini tetap disimpan. */
public final class Discovered {
	private static final Codec<Map<String, Map<String, Long>>> CODEC = Codec.unboundedMap(Codec.STRING, Codec.unboundedMap(Codec.STRING, Codec.LONG));
	private static final StreamCodec<ByteBuf, Map<String, Map<String, Long>>> STREAM_CODEC = ByteBufCodecs.map(HashMap::new, ByteBufCodecs.STRING_UTF8,
			ByteBufCodecs.map(HashMap::new, ByteBufCodecs.STRING_UTF8, ByteBufCodecs.VAR_LONG));
	private static final AttachmentType<Map<String, Map<String, Long>>> ALL = AttachmentRegistry.<Map<String, Map<String, Long>>>builder()
			.persistent(CODEC).copyOnDeath().syncWith(STREAM_CODEC, AttachmentSyncPredicate.targetOnly()).buildAndRegister(Mineadd.id("temuan"));

	private Discovered() {}

	public static void register() {}

	/** Di client hanya punya pemainnya sendiri. */
	public static Map<String, Long> of(Player player, String kind) {
		return player.getAttachedOrElse(ALL, Map.of()).getOrDefault(kind, Map.of());
	}

	/** @return true kalau ini yang pertama */
	public static boolean add(ServerPlayer player, String kind, String id) {
		if (of(player, kind).containsKey(id)) {
			return false;
		}
		Map<String, Long> ids = new HashMap<>(of(player, kind));
		ids.put(id, System.currentTimeMillis());
		Map<String, Map<String, Long>> all = new HashMap<>(player.getAttachedOrElse(ALL, Map.of()));
		all.put(kind, Map.copyOf(ids));
		player.setAttached(ALL, Map.copyOf(all));
		return true;
	}
}
