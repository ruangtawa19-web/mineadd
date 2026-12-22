package com.mineadd.dungeon;

import com.mineadd.showcase.Showcase;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;

public final class DungeonEvents {
	private DungeonEvents() {}

	public static void register() {
		ServerTickEvents.END_WORLD_TICK.register(Showcase::tick);
		ServerTickEvents.END_SERVER_TICK.register(server -> Prologue.get(server).tick(server));
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> Showcase.clearAll());
		// Dinding dungeon tidak bisa dibongkar, supaya pintu harta tidak bisa dilewati.
		PlayerBlockBreakEvents.BEFORE.register((level, player, pos, state, blockEntity) ->
				level.dimension() != Prologue.DIMENSION || player.isCreative());
	}
}
