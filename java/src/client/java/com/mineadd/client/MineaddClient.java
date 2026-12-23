package com.mineadd.client;

import com.mineadd.client.cutscene.CutsceneCamera;
import com.mineadd.client.cutscene.ScreenShake;
import com.mineadd.client.render.ArcaneFxRenderer;
import com.mineadd.client.render.ArcaneParticle;
import com.mineadd.client.render.AriaRenderer;
import com.mineadd.client.render.GravewardenRenderer;
import com.mineadd.client.studio.StudioFallbackRenderer;
import com.mineadd.client.studio.StudioMobRenderer;
import com.mineadd.client.studio.StudioScreen;
import com.mineadd.net.CutscenePayload;
import com.mineadd.net.ShakePayload;
import com.mineadd.registry.ModEntities;
import com.mineadd.registry.ModParticles;
import com.mineadd.studio.StudioContent;
import com.mineadd.studio.StudioMob;
import com.mineadd.studio.StudioMobDef;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.particle.v1.ParticleFactoryRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.world.entity.EntityType;

public final class MineaddClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		EntityRendererRegistry.register(ModEntities.ARIA, AriaRenderer::new);
		EntityRendererRegistry.register(ModEntities.GRAVEWARDEN, GravewardenRenderer::new);
		EntityRendererRegistry.register(ModEntities.ARCANE_FX, ArcaneFxRenderer::new);
		StudioScreen.addTitleButton();
		StudioContent.mobs().forEach(MineaddClient::registerStudioMob);
		ParticleFactoryRegistry.getInstance().register(ModParticles.ARCANE, ArcaneParticle.Provider::new);

		ClientPlayNetworking.registerGlobalReceiver(CutscenePayload.TYPE, (payload, context) -> CutsceneCamera.play(payload));
		ClientPlayNetworking.registerGlobalReceiver(ShakePayload.TYPE, (payload, context) -> ScreenShake.add(payload));
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> client.execute(() -> {
			CutsceneCamera.stop();
			ScreenShake.clear();
		}));
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			if (client.isPaused()) {
				return;
			}
			if (client.level == null) {
				CutsceneCamera.stop();
			}
			CutsceneCamera.tick();
			ScreenShake.tick();
		});
	}

	@SuppressWarnings("unchecked") // StudioContent hanya mendaftarkan StudioMob
	private static void registerStudioMob(EntityType<?> type, StudioMobDef def) {
		EntityRendererRegistry.register((EntityType<StudioMob>) type, context ->
				def.model() == null ? new StudioFallbackRenderer(context, def) : new StudioMobRenderer(context, def));
	}
}
