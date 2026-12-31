package com.mineadd.client.mixin;

import net.minecraft.client.gui.Hud;
import com.mineadd.client.cutscene.BlockCamera;
import com.mineadd.client.cutscene.CutsceneCamera;
import com.mineadd.client.cutscene.ShoulderCamera;
import com.mineadd.client.ui.DungeonHud;
import com.mineadd.client.ui.DungeonMap;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Selama adegan, seluruh HUD diganti bar hitam, judul, dan fade. */
@Mixin(Hud.class)
abstract class HudMixin {
	@Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true)
	private void mineadd$cutsceneHud(GuiGraphicsExtractor graphics, CallbackInfo ci) {
		if (CutsceneCamera.isActive()) {
			CutsceneCamera.render(graphics, Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(true));
			ci.cancel();
		}
	}

	/** Ikon efek turun ke bawah papan tujuan dungeon. */
	@Inject(method = "extractEffects", at = @At("HEAD"))
	private void mineadd$lowerEffects(GuiGraphicsExtractor graphics, CallbackInfo ci) {
		graphics.pose().pushMatrix();
		graphics.pose().translate(-DungeonMap.rightSide(), DungeonHud.objectiveBottom());
	}

	@Inject(method = "extractEffects", at = @At("RETURN"))
	private void mineadd$restoreEffects(GuiGraphicsExtractor graphics, CallbackInfo ci) {
		graphics.pose().popMatrix();
	}

	/** Nyawa dan zirah ada di StatusPanel. Hati tunggangan tetap memakai milik Minecraft. */
	@Inject(method = "extractHearts", at = @At("HEAD"), cancellable = true)
	private void mineadd$noHearts(CallbackInfo ci) {
		ci.cancel();
	}

	@Inject(method = "extractArmor", at = @At("HEAD"), cancellable = true)
	private static void mineadd$noArmor(CallbackInfo ci) {
		ci.cancel();
	}

	/** Minecraft hanya menggambar bidikan di sudut pandang mata; kamera bahu juga membutuhkannya. */
	@Redirect(method = "extractCrosshair", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/CameraType;isFirstPerson()Z"))
	private boolean mineadd$shoulderCrosshair(CameraType type) {
		return !BlockCamera.isActive() && (type.isFirstPerson() || ShoulderCamera.isActive());
	}
}
