package com.mineadd.client.mixin;

import com.mineadd.client.cutscene.CutsceneCamera;
import com.mineadd.client.cutscene.ShoulderCamera;
import com.mineadd.client.ui.DungeonHud;
import com.mineadd.client.ui.DungeonMap;
import com.mineadd.client.ui.LevelHud;
import com.mineadd.client.ui.VitalsHud;
import net.minecraft.client.CameraType;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Selama adegan, seluruh HUD diganti bar hitam, judul, dan fade. */
@Mixin(Gui.class)
abstract class GuiMixin {
	@Inject(method = "render", at = @At("HEAD"), cancellable = true)
	private void mineadd$cutsceneHud(GuiGraphicsExtractor graphics, DeltaTracker delta, CallbackInfo ci) {
		if (CutsceneCamera.isActive()) {
			CutsceneCamera.render(graphics, delta.getGameTimeDeltaPartialTick(true));
			ci.cancel();
		}
	}

	/** Chat naik sebaris supaya tidak menimpa bar mana. Saat kotak chat dibuka tetap di tempatnya, supaya kliknya tidak meleset. */
	@Inject(method = "renderChat", at = @At("HEAD"))
	private void mineadd$raiseChat(GuiGraphicsExtractor graphics, DeltaTracker delta, CallbackInfo ci) {
		Minecraft mc = Minecraft.getInstance();
		graphics.pose().pushMatrix();
		graphics.pose().translate(0, mc.gui.hud.getChat().isChatFocused() ? 0 : -Math.max(VitalsHud.chatLift(mc), LevelHud.chatLift(mc)));
	}

	@Inject(method = "renderChat", at = @At("RETURN"))
	private void mineadd$restoreChat(GuiGraphicsExtractor graphics, DeltaTracker delta, CallbackInfo ci) {
		graphics.pose().popMatrix();
	}

	/** Ikon efek turun ke bawah papan tujuan dungeon. */
	@Inject(method = "renderEffects", at = @At("HEAD"))
	private void mineadd$lowerEffects(GuiGraphicsExtractor graphics, DeltaTracker delta, CallbackInfo ci) {
		graphics.pose().pushMatrix();
		graphics.pose().translate(-DungeonMap.rightSide(), DungeonHud.objectiveBottom());
	}

	@Inject(method = "renderEffects", at = @At("RETURN"))
	private void mineadd$restoreEffects(GuiGraphicsExtractor graphics, DeltaTracker delta, CallbackInfo ci) {
		graphics.pose().popMatrix();
	}

	/** Nama benda di tangan dan pesan di atas hotbar naik ke atas bar mana dan energi. */
	@Inject(method = {"renderSelectedItemName", "renderOverlayMessage"}, at = @At("HEAD"))
	private void mineadd$raiseText(GuiGraphicsExtractor graphics, CallbackInfo ci) {
		graphics.pose().pushMatrix();
		graphics.pose().translate(0, -VitalsHud.textLift(Minecraft.getInstance()));
	}

	@Inject(method = {"renderSelectedItemName", "renderOverlayMessage"}, at = @At("RETURN"))
	private void mineadd$restoreText(GuiGraphicsExtractor graphics, CallbackInfo ci) {
		graphics.pose().popMatrix();
	}

	/** Minecraft hanya menggambar bidikan di sudut pandang mata; kamera bahu juga membutuhkannya. */
	@Redirect(method = "renderCrosshair", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/CameraType;isFirstPerson()Z"))
	private boolean mineadd$shoulderCrosshair(CameraType type) {
		return type.isFirstPerson() || ShoulderCamera.isActive();
	}
}
