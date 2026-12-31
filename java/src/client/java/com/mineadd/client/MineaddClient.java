package com.mineadd.client;

import net.minecraft.client.gui.screens.inventory.MenuAccess;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.Registry;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import com.mineadd.item.gear.WandItem;
import com.mineadd.Mineadd;
import com.mineadd.client.anim.PlayerMoves;
import com.mineadd.client.cutscene.BlockCamera;
import com.mineadd.client.cutscene.WorldCamera;
import com.mineadd.client.cutscene.CutsceneCamera;
import com.mineadd.client.cutscene.ScreenShake;
import com.mineadd.client.cutscene.ShoulderCamera;
import com.mineadd.client.menu.Entrance;
import com.mineadd.client.menu.Figure;
import com.mineadd.client.menu.Menus;
import com.mineadd.client.render.ArcaneFxRenderer;
import com.mineadd.client.render.PixelParticle;
import com.mineadd.client.render.CaveMobRenderer;
import com.mineadd.client.render.CompanionRenderer;
import com.mineadd.client.render.DamageNumbers;
import com.mineadd.client.render.GradeTag;
import com.mineadd.client.render.CookingPotRenderer;
import com.mineadd.client.render.StationRenderer;
import com.mineadd.client.render.GearRender;
import com.mineadd.client.render.GravewardenRenderer;
import com.mineadd.client.render.HydraRenderer;
import com.mineadd.client.render.LioShadowRenderer;
import com.mineadd.client.render.MatrixRenderer;
import com.mineadd.client.render.SkillFxRenderer;
import com.mineadd.client.render.SkillParticle;
import com.mineadd.client.sound.Backsound;
import com.mineadd.client.studio.StudioFallbackRenderer;
import com.mineadd.client.studio.StudioMobRenderer;
import com.mineadd.client.anim.Glide;
import com.mineadd.client.ui.Arts;
import com.mineadd.client.ui.Casts;
import com.mineadd.client.ui.Finds;
import com.mineadd.client.ui.AlloyScreen;
import com.mineadd.client.ui.CraftHud;
import com.mineadd.client.ui.DungeonHud;
import com.mineadd.client.ui.DungeonMap;
import com.mineadd.client.ui.LabScreen;
import com.mineadd.client.ui.MatrixScreen;
import com.mineadd.client.ui.CookingStationScreen;
import com.mineadd.client.render.AlloyTint;
import com.mineadd.client.render.DishLook;
import com.mineadd.client.render.RuneTint;
import com.mineadd.client.ui.FurnaceScreen;
import com.mineadd.client.ui.RuneScreen;
import com.mineadd.client.ui.SmelterScreen;
import com.mineadd.client.ui.LevelHud;
import com.mineadd.client.ui.VitalsHud;
import com.mineadd.client.ui.WandHud;
import com.mineadd.lab.Lab;
import com.mineadd.lab.LabBook;
import com.mineadd.cooking.Kitchen;
import com.mineadd.client.vista.Horizon;
import com.mineadd.furnace.Furnaces;
import com.mineadd.cooking.CookRules;
import com.mineadd.rune.RuneRules;
import com.mineadd.rune.Runes;
import com.mineadd.metal.Metals;
import com.mineadd.net.BannerPayload;
import com.mineadd.net.CutscenePayload;
import com.mineadd.net.DamagePayload;
import com.mineadd.net.GradePayload;
import com.mineadd.net.HitPayload;
import com.mineadd.net.HudPayload;
import com.mineadd.net.MapPayload;
import com.mineadd.net.LevelPayload;
import com.mineadd.net.MovePayload;
import com.mineadd.net.ShakePayload;
import com.mineadd.net.StreakPayload;
import com.mineadd.net.TalkPayload;
import com.mineadd.net.VitalsPayload;
import com.mineadd.registry.ModBlocks;
import com.mineadd.registry.ModEntities;
import com.mineadd.registry.ModMonsters;
import com.mineadd.registry.ModParticles;
import com.mineadd.studio.StudioContent;
import com.mineadd.studio.StudioMob;
import com.mineadd.studio.StudioMobDef;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.particle.v1.ParticleProviderRegistry;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.world.entity.EntityType;

public final class MineaddClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		render(ModEntities.ARIA, context -> new CompanionRenderer<>(context, "aria"));
		render(ModEntities.GARRAN, context -> new CompanionRenderer<>(context, "garran"));
		render(ModEntities.KAEL, context -> new CompanionRenderer<>(context, "kael"));
		render(ModEntities.TOREN, context -> new CompanionRenderer<>(context, "toren"));
		render(ModEntities.SELIN, context -> new CompanionRenderer<>(context, "selin"));
		render(ModEntities.MIRA, context -> new CompanionRenderer<>(context, "mira"));
		render(ModEntities.NESHA, context -> new CompanionRenderer<>(context, "nesha"));
		render(ModEntities.RHODAN, context -> new CompanionRenderer<>(context, "rhodan"));
		render(ModEntities.LIO, context -> new CompanionRenderer<>(context, "lio"));
		render(ModEntities.ELDWYN, context -> new CompanionRenderer<>(context, "eldwyn"));
		render(ModEntities.LIO_SHADOW, LioShadowRenderer::new);
		render(ModEntities.GUARDIAN, context -> new CompanionRenderer<>(context, "guardian"));
		render(ModEntities.GRAVEWARDEN, GravewardenRenderer::new);
		ModMonsters.ALL.forEach((name, type) -> render(type, context -> new CaveMobRenderer<>(context, name, type.getWidth() * 0.6f)));
		ModMonsters.BOSSES.forEach((name, type) -> render(type, context -> new CaveMobRenderer<>(context, name, type.getWidth() * 0.6f)));
		render(ModMonsters.HYDRA, HydraRenderer::new);
		render(ModEntities.HYDRA_PART, NoopRenderer::new);
		render(ModEntities.ARCANE_FX, ArcaneFxRenderer::new);
		render(ModEntities.SKILL_FX, SkillFxRenderer::new);
		menu(Metals.SMELTER_MENU, SmelterScreen::new);
		menu(Furnaces.MENU, FurnaceScreen::new);
		AlloyTint.register();
		menu(Runes.MENU, RuneScreen::new);
		RuneTint.register();
		DishLook.register();
		ItemTooltipCallback.EVENT.register((stack, context, flag, lines) -> Runes.describe(stack, lines));
		ClientPlayNetworking.registerGlobalReceiver(RuneRules.type(), (payload, context) -> RuneRules.accept(payload));
		ClientPlayNetworking.registerGlobalReceiver(CookRules.type(), (payload, context) -> CookRules.accept(payload));
		menu(Lab.MEGA_MENU, MatrixScreen::new);
		menu(Lab.MASTER_MENU, MatrixScreen::new);
		menu(Lab.ALLOY_MENU, AlloyScreen::new);
		menu(Kitchen.STATION_MENU, CookingStationScreen::new);
		Menus.register();
		Figure.register();
		StudioMobRenderer.registerQueries();
		StudioContent.mobs().forEach(MineaddClient::registerStudioMob);
		GearRender.register();
		CookingPotRenderer.register();
		StationRenderer.register();
		MatrixRenderer.register();
		PixelParticle.registerAll();
		ParticleProviderRegistry.getInstance().register(ModParticles.SKILL, SkillParticle.Provider::new);

		ClientPlayNetworking.registerGlobalReceiver(CutscenePayload.TYPE, (payload, context) -> CutsceneCamera.play(payload));
		ClientPlayNetworking.registerGlobalReceiver(ShakePayload.TYPE, (payload, context) -> ScreenShake.add(payload));
		ClientPlayNetworking.registerGlobalReceiver(HudPayload.TYPE, (payload, context) -> DungeonHud.update(payload));
		ClientPlayNetworking.registerGlobalReceiver(TalkPayload.TYPE, (payload, context) -> DungeonHud.talk(payload));
		ClientPlayNetworking.registerGlobalReceiver(BannerPayload.TYPE, (payload, context) -> DungeonHud.show(payload));
		ClientPlayNetworking.registerGlobalReceiver(VitalsPayload.TYPE, (payload, context) -> VitalsHud.update(payload));
		ClientPlayNetworking.registerGlobalReceiver(LevelPayload.TYPE, (payload, context) -> LevelHud.update(payload));
		ClientPlayNetworking.registerGlobalReceiver(HitPayload.TYPE, (payload, context) -> ShoulderCamera.punch(payload.kind()));
		ClientPlayNetworking.registerGlobalReceiver(StreakPayload.TYPE, (payload, context) -> WandHud.update(payload));
		ClientPlayNetworking.registerGlobalReceiver(DamagePayload.TYPE, (payload, context) -> DamageNumbers.add(payload));
		ClientPlayNetworking.registerGlobalReceiver(GradePayload.TYPE, (payload, context) -> GradeTag.update(payload));
		ClientPlayNetworking.registerGlobalReceiver(MovePayload.TYPE, (payload, context) -> {
			if (context.player().level().getEntity(payload.player()) instanceof AbstractClientPlayer player) {
				PlayerMoves.play(player, payload.move());
			}
		});
		ClientPlayNetworking.registerGlobalReceiver(MapPayload.TYPE, (payload, context) -> DungeonMap.update(payload));
		ClientPlayNetworking.registerGlobalReceiver(LabBook.Data.TYPE, (payload, context) -> LabScreen.receive(payload));
		CraftHud.register();
		Horizon.register();
		Arts.register();
		Finds.register();
		Glide.register();
		Casts.register();
		WandHud.register();
		VitalsHud.registerParry();
		LevelRenderEvents.COLLECT_SUBMITS.register(DamageNumbers::renderWorld);
		LevelRenderEvents.COLLECT_SUBMITS.register(GradeTag::render);
		KeyMappingHelper.registerKeyMapping(ShoulderCamera.SWITCH);
		KeyMappingHelper.registerKeyMapping(DungeonMap.OPEN);
		VitalsHud.keys().forEach(KeyMappingHelper::registerKeyMapping);
		// Bukan addLast: subtitle dan semua yang menempel padanya ditunda sampai sesudah layar, jadi HUD akan menutupi inventori
		HudElementRegistry.attachElementAfter(VanillaHudElements.PLAYER_LIST, Mineadd.id("hud"), graphics -> {
			float partial = Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(true);
			DungeonMap.render(graphics, partial);
			WandHud.render(graphics);
			Casts.render(graphics, partial);
			VitalsHud.render(graphics);
			LevelHud.render(graphics);
			DamageNumbers.renderSelf(graphics, partial);
			DungeonHud.render(graphics, partial);
			Entrance.overlay(graphics);
		});
		ClientTickEvents.END_CLIENT_TICK.register(client -> Entrance.tick());
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> client.execute(() -> {
			Entrance.reset();
			CutsceneCamera.stop();
			ShoulderCamera.clear();
			BlockCamera.clear();
			ScreenShake.clear();
			DungeonHud.clear();
			DungeonMap.clear();
			WandHud.clear();
			VitalsHud.clear();
			LevelHud.clear();
			CraftHud.clear();
			Arts.clear();
			Finds.clear();
			Glide.clear();
			Casts.clear();
			LabScreen.clear();
			DamageNumbers.clear();
			GradeTag.clear();
		}));
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			if (client.isPaused()) {
				return;
			}
			Backsound.tick(client);
			if (client.level == null) {
				CutsceneCamera.stop();
			}
			CutsceneCamera.tick();
			ScreenShake.tick();
			DungeonHud.tick();
			DungeonMap.tick(client);
			WandHud.tick();
			DamageNumbers.tick();
			GradeTag.tick(client);
			VitalsHud.tick(client);
			LevelHud.tick();
			WorldCamera.tick(client);
			ShoulderCamera.tick(client);
			BlockCamera.tick(client);
			Horizon.tick(client);
			if (client.player != null && client.player.getMainHandItem().getItem() instanceof WandItem wand) {
				wand.glow(client.level, client.player);
			}
		});
	}

	private static <T extends Entity> void render(EntityType<? extends T> type, EntityRendererProvider<T> renderer) {
		Registry.register(BuiltInClientRegistries.ENTITY_RENDERER, BuiltInRegistries.ENTITY_TYPE.getKey(type), renderer);
	}

	private static <M extends AbstractContainerMenu, U extends Screen & MenuAccess<M>> void menu(MenuType<M> type, MenuScreens.ScreenConstructor<M, U> screen) {
		Registry.register(BuiltInClientRegistries.MENU_SCREEN, BuiltInRegistries.MENU.getKey(type), screen);
	}

	@SuppressWarnings("unchecked") // StudioContent hanya mendaftarkan StudioMob
	private static void registerStudioMob(EntityType<?> type, StudioMobDef def) {
		render((EntityType<StudioMob>) type, context ->
				def.model() == null ? new StudioFallbackRenderer(context, def) : new StudioMobRenderer(context, def));
	}
}
