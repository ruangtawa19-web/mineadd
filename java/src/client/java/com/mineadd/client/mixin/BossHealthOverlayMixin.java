package com.mineadd.client.mixin;

import com.mineadd.client.ui.BossBarView;
import com.mineadd.entity.BossBars;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.BossHealthOverlay;
import net.minecraft.client.gui.components.LerpingBossEvent;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Selama ada bos Mineadd, semua bar bos digambar dengan bingkai Mineadd supaya tidak bertumpuk. */
@Mixin(BossHealthOverlay.class)
abstract class BossHealthOverlayMixin {
	@Shadow @Final
	Map<UUID, LerpingBossEvent> events;

	@Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true)
	private void mineadd$bossBars(GuiGraphicsExtractor graphics, CallbackInfo ci) {
		if (events.values().stream().anyMatch(event -> BossBars.isOurs(event.getName()))) {
			BossBarView.render(graphics, events);
			ci.cancel();
		}
	}
}
