package com.mineadd.net;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;

public final class ModPayloads {
	private ModPayloads() {}

	public static void register() {
		PayloadTypeRegistry.playS2C().register(CutscenePayload.TYPE, CutscenePayload.CODEC);
		PayloadTypeRegistry.playS2C().register(DamagePayload.TYPE, DamagePayload.CODEC);
		GradePayload.register();
		PayloadTypeRegistry.playS2C().register(HitPayload.TYPE, HitPayload.CODEC);
		PayloadTypeRegistry.playS2C().register(HudPayload.TYPE, HudPayload.CODEC);
		PayloadTypeRegistry.playS2C().register(LevelPayload.TYPE, LevelPayload.CODEC);
		PayloadTypeRegistry.playS2C().register(VitalsPayload.TYPE, VitalsPayload.CODEC);
		PayloadTypeRegistry.playS2C().register(MapPayload.TYPE, MapPayload.CODEC);
		PayloadTypeRegistry.playS2C().register(MovePayload.TYPE, MovePayload.CODEC);
		PayloadTypeRegistry.playC2S().register(SkillPayload.TYPE, SkillPayload.CODEC);
		PayloadTypeRegistry.playC2S().register(VistaReadyPayload.TYPE, VistaReadyPayload.CODEC);
		PayloadTypeRegistry.playS2C().register(StreakPayload.TYPE, StreakPayload.CODEC);
		PayloadTypeRegistry.playS2C().register(TalkPayload.TYPE, TalkPayload.CODEC);
		PayloadTypeRegistry.playS2C().register(BannerPayload.TYPE, BannerPayload.CODEC);
		PayloadTypeRegistry.playS2C().register(ShakePayload.TYPE, ShakePayload.CODEC);
	}
}
