package com.mineadd.net;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;

public final class ModPayloads {
	private ModPayloads() {}

	public static void register() {
		PayloadTypeRegistry.clientboundPlay().register(CutscenePayload.TYPE, CutscenePayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(DamagePayload.TYPE, DamagePayload.CODEC);
		GradePayload.register();
		PayloadTypeRegistry.clientboundPlay().register(HitPayload.TYPE, HitPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(HudPayload.TYPE, HudPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(LevelPayload.TYPE, LevelPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(VitalsPayload.TYPE, VitalsPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(MapPayload.TYPE, MapPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(MovePayload.TYPE, MovePayload.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(SkillPayload.TYPE, SkillPayload.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(VistaReadyPayload.TYPE, VistaReadyPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(StreakPayload.TYPE, StreakPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(TalkPayload.TYPE, TalkPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(BannerPayload.TYPE, BannerPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(ShakePayload.TYPE, ShakePayload.CODEC);
	}
}
