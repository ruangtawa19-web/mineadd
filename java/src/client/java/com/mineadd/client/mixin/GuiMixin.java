package com.mineadd.client.mixin;

import com.mineadd.client.cutscene.CutsceneCamera;
import com.mineadd.client.cutscene.ShoulderCamera;
import com.mineadd.client.ui.DungeonHud;
import com.mineadd.client.ui.DungeonMap;
import net.minecraft.client.CameraType;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Selama adegan, seluruh HUD diganti bar hitam, judul, dan fade. */
@Mixin(Gui.class)
abstract class GuiMixin {
	@Inject(method = "render", at = @At("HEAD"), cancellable = true)
	private void mineadd$cutsceneHud(GuiGraphics graphics, DeltaTracker delta, CallbackInfo ci) {
		if (CutsceneCamera.isActive()) {
			CutsceneCamera.render(graphics, delta.getGameTimeDeltaPartialTick(true));
			ci.cancel();
		}
	}

	/** Ikon efek turun ke bawah papan tujuan dungeon. */
	@Inject(method = "renderEffects", at = @At("HEAD"))
	private void mineadd$lowerEffects(GuiGraphics graphics, DeltaTracker delta, CallbackInfo ci) {
		graphics.pose().pushPose();
		graphics.pose().translate(-DungeonMap.rightSide(), DungeonHud.objectiveBottom(), 0);
	}

	@Inject(method = "renderEffects", at = @At("RETURN"))
	private void mineadd$restoreEffects(GuiGraphics graphics, DeltaTracker delta, CallbackInfo ci) {
		graphics.pose().popPose();
	}

	/** Nyawa dan zirah ada di StatusPanel. Hati tunggangan tetap memakai milik Minecraft. */
	@Inject(method = "renderHearts", at = @At("HEAD"), cancellable = true)
	private void mineadd$noHearts(CallbackInfo ci) {
		ci.cancel();
	}

	@Inject(method = "renderArmor", at = @At("HEAD"), cancellable = true)
	private static void mineadd$noArmor(CallbackInfo ci) {
		ci.cancel();
	}

	/** Minecraft hanya menggambar bidikan di sudut pandang mata; kamera bahu juga membutuhkannya. */
	@Redirect(method = "renderCrosshair", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/CameraType;isFirstPerson()Z"))
	private boolean mineadd$shoulderCrosshair(CameraType type) {
		return type.isFirstPerson() || ShoulderCamera.isActive();
	}
}
