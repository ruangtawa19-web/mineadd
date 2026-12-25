package com.mineadd.realm;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.gamerule.v1.GameRuleFactory;
import net.fabricmc.fabric.api.gamerule.v1.GameRuleRegistry;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.portal.DimensionTransition;

/**
 * Nether dan End ditutup: tidak ada yang bisa masuk, dan pemain yang masih di sana dipulangkan. Dimensinya sendiri tetap terdaftar
 * dan berkas world-nya tidak disentuh, jadi /gamerule mineaddNetherEnd true membukanya lagi dengan isi yang sama.
 */
public final class SealedRealms {
	public static final GameRules.Key<GameRules.BooleanValue> OPEN =
			GameRuleRegistry.register("mineaddNetherEnd", GameRules.Category.PLAYER, GameRuleFactory.createBooleanRule(false));

	private SealedRealms() {}

	public static void register() {
		// Tiap tick, bukan saat login saja: jangkar respawn dan perintah gamerule juga bisa membuat pemain berada di sana
		ServerTickEvents.END_WORLD_TICK.register(level -> {
			if (isSealed(level)) {
				for (ServerPlayer player : level.getPlayers(ServerPlayer::isAlive)) {
					sendHome(player);
				}
			}
		});
		Substitutes.register();
	}

	private static boolean isNetherOrEnd(ResourceKey<Level> dimension) {
		return dimension == Level.NETHER || dimension == Level.END;
	}

	public static boolean isSealed(ServerLevel level) {
		return isNetherOrEnd(level.dimension()) && !isOpen(level);
	}

	public static boolean isOpen(Level level) {
		return level.getGameRules().getBoolean(OPEN);
	}

	/** Pemain yang menyentuh portal atau bingkai lama perlu tahu itu disengaja, bukan rusak. */
	public static void explain(Entity entity) {
		if (entity instanceof ServerPlayer player) {
			player.displayClientMessage(Component.translatable("mineadd.sealed.portal"), true);
		}
	}

	private static void sendHome(ServerPlayer player) {
		if (isNetherOrEnd(player.getRespawnDimension())) {
			player.setRespawnPosition(Level.OVERWORLD, null, 0, false, false);
		}
		player.clearFire();
		player.resetFallDistance();
		// Kasur kalau masih ada, kalau tidak titik awal world; tunggangannya ikut
		DimensionTransition home = player.findRespawnPositionAndUseSpawnBlock(true, DimensionTransition.DO_NOTHING);
		player.getRootVehicle().changeDimension(home);
		player.displayClientMessage(Component.translatable("mineadd.sealed.home"), false);
	}
}
