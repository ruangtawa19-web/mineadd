package com.mineadd.magic.fuse;

import com.mineadd.magic.Vitals;
import com.mineadd.magic.art.Rank;
import com.mineadd.test.Cases;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.Vec3;

/** Level dan rank jurus temuan: angkanya, siapa yang bernilai, dan Lesat beruntun. */
public class PracticeTests {
	@GameTest
	public void everyLevelIsStronger(GameTestHelper helper) {
		helper.assertTrue(Practice.need(1) == 0 && Math.abs(Practice.need(100) - 260_000) < 2_000, "poin sampai level 100: " + Practice.need(100));
		int[] first = {1, 10, 25, 40, 60, 80, 95};
		for (Rank rank : Rank.values()) {
			int level = first[rank.ordinal()];
			helper.assertTrue(Practice.rank(level) == rank && (level == 1 || Practice.rank(level - 1) != rank), "rank di level " + level);
		}
		for (int level = 1; level <= 100; level++) {
			helper.assertTrue(Practice.level(Practice.need(level)) == level && (level == 1 || Practice.level(Practice.need(level) - 1) == level - 1), "level " + level);
		}
		for (String id : new String[] {"dash/strike", "fire/damage", "fire+dash/trail", "fire/domain"}) {
			Cast cast = CastTests.cast(id);
			for (int level = 2; level <= 100; level++) {
				helper.assertTrue(Practice.damage(cast, level) > Practice.damage(cast, level - 1), id + " tidak lebih kuat di level " + level);
				helper.assertTrue(Practice.cost(20, level) <= Practice.cost(20, level - 1) && Practice.cost(4, level) >= 1 && Practice.rest(100, level) <= Practice.rest(100, level - 1), "biaya di level " + level);
			}
		}
		helper.succeed();
	}

	/** Hanya monster yang bisa melawan yang memberi poin, tiap musuh sekali sepemakaian, dan yang sama terus-menerus makin tidak bernilai. */
	@GameTest(environment = Cases.BATCH + "fuse_practice", maxTicks = 4000)
	public void onlyRealFightsCount(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		ServerPlayer player = CastTests.player(helper, 280);
		BlockPos feet = player.blockPosition();
		CastTests.arena(level, feet, true);
		Vec3 at = player.position();
		Cast spin = CastTests.cast("spin/strike");
		Mob[] foe = {null};
		int[] points = {0};
		GameTestSequence steps = helper.startSequence().thenWaitUntil(() -> Cases.active(helper, ChunkPos.rangeClosed(ChunkPos.containing(feet.offset(-7, 0, -7)), ChunkPos.containing(feet.offset(14, 0, 7)))))
				.thenExecute(() -> {
					foe[0] = CastTests.mob(level, EntityTypes.HUSK, at.add(2, 0, 0), true);
					foe[0].finalizeSpawn(level, level.getCurrentDifficultyAt(feet), net.minecraft.world.entity.EntitySpawnReason.NATURAL, null); // yang ditaruh perintah tidak bernilai
					// Husk alami kadang datang menunggang makhluk lain, yang ikut terpukul dan memberi poin
					foe[0].stopRiding();
					level.getEntitiesOfClass(Mob.class, foe[0].getBoundingBox().inflate(12), e -> e != foe[0]).forEach(Mob::discard);
					FuseCast.start(player, spin, 1);
				}).thenExecuteAfter(12, () -> {
					points[0] = Practice.points(player, spin);
					foe[0].setNoAi(false);
				});
		int[] first = {0};
		for (int i = 0; i < 12; i++) {
			int turn = i;
			steps.thenExecute(() -> {
				foe[0].snapTo(at.x + 2, at.y, at.z, 90, 0);
				player.snapTo(at.x, at.y, at.z, -90, 8);
				player.setHealth(20);
				FuseCast.start(player, spin, 1);
			}).thenExecuteAfter(12, () -> first[0] = turn == 0 ? Practice.points(player, spin) : first[0]);
		}
		steps.thenExecute(() -> {
			int all = Practice.points(player, spin);
			foe[0].discard();
			player.discard();
			CastTests.arena(level, feet, false);
			helper.assertTrue(points[0] == 0, "monster tanpa AI memberi " + points[0]);
			helper.assertTrue(first[0] == 10, "sekali pakai memberi " + first[0]);
			helper.assertTrue(all > 80 && all <= 104, "dua belas kali memberi " + all);
		}).thenSucceed();
	}

	/** Rank C: dua lesatan beruntun, sambungannya murah; terlambat berarti mulai lagi dengan harga penuh. */
	@GameTest(environment = Cases.BATCH + "fuse_chain", maxTicks = 200)
	public void dashesChainByRank(GameTestHelper helper) {
		ServerPlayer player = CastTests.player(helper, 290);
		player.setNoGravity(true);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
		Vitals vitals = Vitals.of(player);
		Cast dash = CastTests.cast("dash/strike");
		int full = CastBook.bill(player, dash, 10, false).energy(), link = CastBook.bill(player, dash, 10, true).energy();
		Practice.set(player, dash, Practice.need(10));
		float[] paid = new float[4];
		GameTestSequence steps = helper.startSequence();
		int[] wait = {1, 9, 12, 40};
		for (int i = 0; i < 4; i++) {
			int turn = i;
			steps.thenExecuteAfter(wait[i], () -> {
				vitals.refill();
				paid[turn] = CastBook.use(player, dash) ? Vitals.MAX - vitals.energy() : -1;
			});
		}
		steps.thenExecute(() -> {
			player.discard();
			CastBook.clearAll();
			helper.assertTrue(paid[0] == full && paid[1] == link && paid[2] == full && paid[3] == full && link < full, "dibayar " + java.util.Arrays.toString(paid) + ", penuh " + full + ", sambungan " + link);
		}).thenSucceed();
	}
}
