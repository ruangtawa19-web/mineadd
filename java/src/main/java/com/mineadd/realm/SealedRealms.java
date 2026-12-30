package com.mineadd.realm;

import net.minecraft.world.level.gamerules.GameRuleCategory;
import net.minecraft.world.level.gamerules.GameRule;
import net.fabricmc.fabric.api.gamerule.v1.GameRuleBuilder;
import com.mineadd.Mineadd;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.portal.TeleportTransition;

/**
 * Nether dan End ditutup: tidak ada yang bisa masuk, dan pemain yang masih di sana dipulangkan. Dimensinya sendiri tetap terdaftar
 * dan berkas world-nya tidak disentuh, jadi /gamerule mineadd:nether_end true membukanya lagi dengan isi yang sama.
 */
public final class SealedRealms {
	public static final GameRule<Boolean> OPEN =
			GameRuleBuilder.forBoolean(false).category(GameRuleCategory.PLAYER).buildAndRegister(Mineadd.id("nether_end"));

	private SealedRealms() {}

	public static void register() {
		// Tiap tick, bukan saat login saja: jangkar respawn dan perintah gamerule juga bisa membuat pemain berada di sana
		ServerTickEvents.END_LEVEL_TICK.register(level -> {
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

	public static boolean isOpen(ServerLevel level) {
		return level.getGameRules().get(OPEN);
	}

	/** Pemain yang menyentuh portal atau bingkai lama perlu tahu itu disengaja, bukan rusak. */
	public static void explain(Entity entity) {
		if (entity instanceof ServerPlayer player) {
			player.sendOverlayMessage(Component.translatable("mineadd.sealed.portal"));
		}
	}

	private static void sendHome(ServerPlayer player) {
		if (player.getRespawnConfig() != null && isNetherOrEnd(player.getRespawnConfig().respawnData().dimension())) {
			player.setRespawnPosition(null, false);
		}
		player.clearFire();
		player.resetFallDistance();
		// Kasur kalau masih ada, kalau tidak titik awal world; tunggangannya ikut
		TeleportTransition home = player.findRespawnPositionAndUseSpawnBlock(true, TeleportTransition.DO_NOTHING);
		player.getRootVehicle().teleport(home);
		player.sendSystemMessage(Component.translatable("mineadd.sealed.home"));
	}
}
