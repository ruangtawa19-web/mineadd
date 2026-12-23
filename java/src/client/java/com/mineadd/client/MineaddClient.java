package com.mineadd.client;

import com.mineadd.client.cutscene.CutsceneCamera;
import com.mineadd.client.cutscene.ScreenShake;
import com.mineadd.client.render.ArcaneFxRenderer;
import com.mineadd.client.render.ArcaneParticle;
import com.mineadd.client.render.CompanionRenderer;
import com.mineadd.client.render.GravewardenRenderer;
import com.mineadd.client.render.LioShadowRenderer;
import com.mineadd.client.studio.StudioFallbackRenderer;
import com.mineadd.client.studio.StudioMobRenderer;
import com.mineadd.client.studio.StudioScreen;
import com.mineadd.net.CutscenePayload;
import com.mineadd.net.ShakePayload;
import com.mineadd.registry.ModBlocks;
import com.mineadd.registry.ModEntities;
import com.mineadd.registry.ModParticles;
import com.mineadd.studio.StudioContent;
import com.mineadd.studio.StudioMob;
import com.mineadd.studio.StudioMobDef;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.particle.v1.ParticleFactoryRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.entity.EntityType;

public final class MineaddClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		EntityRendererRegistry.register(ModEntities.ARIA, context -> new CompanionRenderer<>(context, "aria"));
		EntityRendererRegistry.register(ModEntities.GARRAN, context -> new CompanionRenderer<>(context, "garran"));
		EntityRendererRegistry.register(ModEntities.KAEL, context -> new CompanionRenderer<>(context, "kael"));
		EntityRendererRegistry.register(ModEntities.TOREN, context -> new CompanionRenderer<>(context, "toren"));
		EntityRendererRegistry.register(ModEntities.RHODAN, context -> new CompanionRenderer<>(context, "rhodan"));
		EntityRendererRegistry.register(ModEntities.LIO, context -> new CompanionRenderer<>(context, "lio"));
		EntityRendererRegistry.register(ModEntities.ELDWYN, context -> new CompanionRenderer<>(context, "eldwyn"));
		EntityRendererRegistry.register(ModEntities.LIO_SHADOW, LioShadowRenderer::new);
		EntityRendererRegistry.register(ModEntities.GUARDIAN, context -> new CompanionRenderer<>(context, "guardian"));
		EntityRendererRegistry.register(ModEntities.GRAVEWARDEN, GravewardenRenderer::new);
		EntityRendererRegistry.register(ModEntities.ARCANE_FX, ArcaneFxRenderer::new);
		BlockRenderLayerMap.INSTANCE.putBlock(ModBlocks.SOUL_BRAZIER, RenderType.cutout());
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
