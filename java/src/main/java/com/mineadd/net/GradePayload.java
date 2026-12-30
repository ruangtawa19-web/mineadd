package com.mineadd.net;

import com.mineadd.Mineadd;
import com.mineadd.entity.boss.HydraPart;
import com.mineadd.level.Levels;
import com.mineadd.magic.Grade;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;

/** Client bertanya rank monster yang dibidik (rank diabaikan), server menjawab. Damage monster tidak dikirim Minecraft ke client, jadi tidak bisa dihitung di sana. Bos tidak dijawab: jangan sampai labelnya membocorkan siapa dia. */
public record GradePayload(int mob, int rank) implements CustomPacketPayload {
	private static final double FAR = 40;
	public static final Type<GradePayload> TYPE = new Type<>(Mineadd.id("grade"));
	private static final StreamCodec<RegistryFriendlyByteBuf, GradePayload> CODEC =
			StreamCodec.composite(ByteBufCodecs.VAR_INT, GradePayload::mob, ByteBufCodecs.VAR_INT, GradePayload::rank, GradePayload::new);

	public static void register() {
		PayloadTypeRegistry.serverboundPlay().register(TYPE, CODEC);
		PayloadTypeRegistry.clientboundPlay().register(TYPE, CODEC);
		ServerPlayNetworking.registerGlobalReceiver(TYPE, (payload, context) -> {
			Entity entity = context.player().level().getEntity(payload.mob);
			if (entity != null && entity.closerThan(context.player(), FAR) && shows(entity)) {
				ServerPlayNetworking.send(context.player(), new GradePayload(payload.mob, Grade.of((LivingEntity) entity).ordinal()));
			}
		});
	}

	public static boolean shows(Entity entity) {
		return entity instanceof LivingEntity mob && entity instanceof Enemy && !(entity instanceof HydraPart) && !Levels.isBoss(mob);
	}

	@Override
	public Type<GradePayload> type() {
		return TYPE;
	}
}
