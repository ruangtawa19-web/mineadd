package com.mineadd.combat;

import com.mineadd.test.Cases;
import com.mineadd.Balance;
import com.mineadd.entity.boss.HydraBoss;
import com.mineadd.item.gear.Gear;
import com.mineadd.level.LevelRules;
import com.mineadd.magic.Wands;
import com.mineadd.registry.ModMonsters;
import com.mineadd.registry.ModParticles.Element;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** Nyawa bos mengikuti pemainnya: yang baru tidak dirugikan, yang kuat tidak kegampangan, dan naik kekuatan tetap terasa. */
public class MightTests {
	private static final double CLOSE = 0.001;

	private static ServerPlayer player(GameTestHelper helper, int level) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		Vec3 at = helper.absoluteVec(new Vec3(0.5, 220, 0.5));
		player.snapTo(at.x, at.y, at.z, 0, 0);
		player.getInventory().clearContent();
		command(player, "level atur " + level);
		return player;
	}

	private static void command(ServerPlayer player, String text) {
		player.level().getServer().getCommands().performPrefixedCommand(player.createCommandSourceStack().withPermission(net.minecraft.server.permissions.LevelBasedPermissionSet.GAMEMASTER), text);
	}

	private static ItemStack legend(Element element) {
		return new ItemStack(Gear.WANDS.stream().filter(w -> Wands.of(new ItemStack(w)).equals(new Wands.Wand(Wands.Tier.LEGEND, element))).findFirst().orElseThrow());
	}

	/** Pemain tiruan yang tertinggal membuat mob tes lain hilang sendiri. */
	private static void leave(ServerPlayer player) {
		player.level().getServer().getPlayerList().remove(player);
	}

	@GameTest(environment = Cases.BATCH + "might", maxTicks = 100)
	public void mightCountsWhatIsCarried(GameTestHelper helper) {
		ServerPlayer player = player(helper, 100);
		double level = Might.of(player);
		for (String art : List.of("fire/damage", "fire/aoe", "fire/area")) {
			command(player, "mineadd level 100 " + art);
		}
		double untaught = Might.of(player);
		// Di dalam tas, bukan di tangan: menyembunyikan tongkat sampai bosnya bangkit tidak boleh berguna
		player.getInventory().setItem(20, legend(Element.FIRE));
		double full = Might.of(player);
		player.getInventory().setItem(20, legend(Element.WATER));
		double wrong = Might.of(player);
		leave(player);
		float grown = LevelRules.damage(100);
		helper.assertTrue(Math.abs(level - grown) < CLOSE && Math.abs(untaught - grown) < CLOSE, "tanpa tongkat " + level + " lalu " + untaught);
		helper.assertTrue(full > grown * Balance.WAND_OWN[2] && Math.abs(full / wrong - Balance.WAND_OWN[2] / Balance.WAND_ANY[2]) < CLOSE, "tongkat legenda seelemen " + full);
		helper.assertTrue(wrong > grown * Balance.WAND_ANY[2], "tongkat elemen lain " + wrong);
		helper.succeed();
	}

	@GameTest(environment = Cases.BATCH + "might_boss", maxTicks = 100)
	public void bossesKeepUpButNeverCatchUp(GameTestHelper helper) {
		double before = 1, time = 1;
		for (double might = 1.05; might < 7; might += 0.05) {
			double health = Might.health(might);
			helper.assertTrue(health > before && health / might < time, "kekuatan " + might + ": nyawa " + health + ", lama " + health / might);
			before = health;
			time = health / might;
		}
		ServerPlayer fresh = player(helper, 1), veteran = player(helper, 100);
		HydraBoss alone = ModMonsters.ROOT_WARDEN.create(helper.getLevel(), net.minecraft.world.entity.EntitySpawnReason.EVENT), hard = ModMonsters.ROOT_WARDEN.create(helper.getLevel(), net.minecraft.world.entity.EntitySpawnReason.EVENT), both = ModMonsters.ROOT_WARDEN.create(helper.getLevel(), net.minecraft.world.entity.EntitySpawnReason.EVENT);
		float usual = alone.getMaxHealth();
		Might.toughen(alone, List.of(fresh));
		Might.toughen(hard, List.of(veteran));
		Might.toughen(both, List.of(fresh, veteran));
		double tough = Might.toughness(List.of(veteran)), none = Might.toughness(List.of());
		leave(fresh);
		leave(veteran);
		helper.assertTrue(alone.getMaxHealth() == usual && none == 1, "pemain baru melawan " + alone.getMaxHealth() + " dari " + usual + ", tanpa pemain " + none);
		helper.assertTrue(Math.abs(hard.getMaxHealth() - usual * tough) < 1 && hard.getHealth() == hard.getMaxHealth() && tough > 1.5, "level 100 melawan " + hard.getHealth() + "/" + hard.getMaxHealth());
		helper.assertTrue(Math.abs(both.getMaxHealth() - usual * (1 + tough) / 2 * (1 + Balance.HYDRA_BOSS_CROWD)) < 1, "berdua melawan " + both.getMaxHealth());
		helper.succeed();
	}
}
