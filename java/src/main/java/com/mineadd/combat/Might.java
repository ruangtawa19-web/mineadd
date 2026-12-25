package com.mineadd.combat;

import com.mineadd.Balance;
import com.mineadd.level.LevelRules;
import com.mineadd.level.Levels;
import com.mineadd.magic.art.Mastery;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;

/**
 * Nyawa bos mengikuti kekuatan pemain yang membangunkannya: level, rank jurus, dan tongkat. Pemain baru melawan nyawa bawaan. Nyawanya naik lebih
 * lambat daripada damage pemain, jadi naik level dan rank tetap mempercepat kemenangan selama jurus terkuatnya memang dipakai.
 */
public final class Might {
	private Might() {}

	/** Pengali damage pemain dari level, rank jurus, dan tongkatnya; 1 = pemain baru. */
	public static double of(ServerPlayer player) {
		return LevelRules.damage(Levels.of(player).level()) * Mastery.strength(player);
	}

	/** Pengali nyawa bos untuk satu kekuatan. */
	public static double health(double might) {
		return Math.pow(Math.max(1, might), Balance.FOE_KEEPS_UP);
	}

	/** Pengali nyawa bos untuk semua yang melawannya: rata-rata kekuatannya, supaya teman yang lemah tidak menanggung bos milik yang kuat. */
	public static double toughness(List<ServerPlayer> fighters) {
		return fighters.stream().mapToDouble(p -> health(of(p))).average().orElse(1) * (1 + Balance.HYDRA_BOSS_CROWD * Math.max(0, fighters.size() - 1));
	}

	/** Untuk bos yang baru dibuat dan masih bernyawa bawaan. */
	public static void toughen(LivingEntity boss, List<ServerPlayer> fighters) {
		boss.getAttribute(Attributes.MAX_HEALTH).setBaseValue(boss.getMaxHealth() * toughness(fighters));
		boss.setHealth(boss.getMaxHealth());
	}
}
