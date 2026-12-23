package com.mineadd.dungeon;

import com.mineadd.item.BeginnerWandItem;
import com.mineadd.net.HitPayload;
import com.mineadd.showcase.Showcase;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.server.level.ServerPlayer;

public final class DungeonEvents {
	private DungeonEvents() {}

	public static void register() {
		ServerTickEvents.END_WORLD_TICK.register(Showcase::tick);
		ServerTickEvents.END_SERVER_TICK.register(server -> Prologue.get(server).tick(server));
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			Showcase.clearAll();
			BeginnerWandItem.clearAll();
		});
		ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, base, taken, blocked) -> {
			if (source.getEntity() instanceof ServerPlayer player && player != entity && player.level().dimension() == Prologue.DIMENSION) {
				HitPayload.send(player, HitPayload.HIT);
			}
		});
		// Dinding dungeon tidak bisa dibongkar, supaya pintu harta tidak bisa dilewati.
		PlayerBlockBreakEvents.BEFORE.register((level, player, pos, state, blockEntity) ->
				level.dimension() != Prologue.DIMENSION || player.isCreative());
	}
}
