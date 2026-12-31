package com.mineadd.test;

import java.util.List;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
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

	/** Aturan world tidak lagi ikut saat world dibuat, jadi dimatikan begitu servernya menyala. */
	@SafeVarargs
	public static void off(GameRule<Boolean>... rules) {
		ServerLifecycleEvents.SERVER_STARTED.register(server -> List.of(rules).forEach(rule -> server.getGameRules().set(rule, false, server)));
	}
}
