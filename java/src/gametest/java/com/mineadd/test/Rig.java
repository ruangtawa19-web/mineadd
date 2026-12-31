package com.mineadd.test;

import com.mineadd.client.ui.Skin;
import java.util.List;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.gamerules.GameRule;

/** Alat bantu tur bergambar. */
public final class Rig {
	private Rig() {
	}

	public static void hide(boolean hidden) {
		var hud = Minecraft.getInstance().gui.hud;
		if (hud.isHidden() != hidden) {
			hud.toggle();
		}
	}

	/** World baru mulai dari orang ketiga; tur yang memotret dari mata pemain mengembalikannya begitu masuk. */
	public static void eyes() {
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			if (client.player != null && client.player.tickCount == 5 && !Skin.inDungeon()) {
				client.options.setCameraType(CameraType.FIRST_PERSON);
			}
		});
	}

	/** Aturan world tidak lagi ikut saat world dibuat, jadi dimatikan begitu servernya menyala. */
	@SafeVarargs
	public static void off(GameRule<Boolean>... rules) {
		eyes();
		ServerLifecycleEvents.SERVER_STARTED.register(server -> List.of(rules).forEach(rule -> server.getGameRules().set(rule, false, server)));
	}
}
