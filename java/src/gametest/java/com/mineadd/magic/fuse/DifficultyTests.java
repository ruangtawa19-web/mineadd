package com.mineadd.magic.fuse;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mineadd.level.Levels;
import com.mineadd.magic.Streak;
import com.mineadd.magic.Vitals;
import com.mineadd.test.Cases;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.Vec3;

/** Kesulitan jurus: waktu tepat, lesatan beruntun, pantulan yang diarahkan, sambungan skill dan sihir, dan hitungan kombonya. */
public class DifficultyTests {
	private static final float LIFE = 100_000;

	private static GameTestSequence ready(GameTestHelper helper, BlockPos feet) {
		return helper.startSequence().thenWaitUntil(() -> Cases.active(helper, ChunkPos.rangeClosed(ChunkPos.containing(feet.offset(-7, 0, -7)), ChunkPos.containing(feet.offset(14, 0, 7)))));
	}

	/** Pemain dan sasarannya kembali ke tempat semula, tanpa kombo yang masih berjalan. */
	private static void reset(ServerPlayer player, Vec3 at, Mob foe, double far) {
		player.snapTo(at.x, at.y, at.z, -90, 8);
		player.setDeltaMovement(Vec3.ZERO);
		player.setOnGround(true);
		Vitals.of(player).refill();
		Streak.of(player).lose();
		foe.setHealth(LIFE);
		foe.removeAllEffects();
		foe.clearFire();
		foe.setDeltaMovement(Vec3.ZERO);
		foe.snapTo(at.x + far, at.y, at.z, 90, 0);
	}

	private static void learn(ServerPlayer player, String... pairs) {
		for (String pair : pairs) {
			String[] parts = pair.split(" ");
			Grimoire.fuse(player, Thing.byId(parts[0]), Thing.byId(parts[1]));
		}
	}

	@GameTest
	public void harderMeansMoreIngredients(GameTestHelper helper) throws IOException {
		String[] wanted = {"fire/damage EASY NONE", "fire+water/damage EASY NONE", "slash+spin+thrust/strike MEDIUM TIMING", "fire+water+earth/damage MEDIUM TIMING", "fire+water+earth/heal EASY NONE",
				"dash/strike MEDIUM CHAIN", "dash/escape EASY NONE", "leap+dash/strike HARD STEER", "fire+earth+light+dark/damage HARD TIMING", "fire+water+earth+wind+dark/ultimate EXPERT TIMING", "dash+slash+fire+wind/calamity HARD TIMING"};
		for (String line : wanted) {
			String[] w = line.split(" ");
			Cast cast = CastTests.cast(w[0]);
			helper.assertTrue(Difficulty.of(cast).name().equals(w[1]) && Difficulty.test(cast).name().equals(w[2]), w[0] + ": " + Difficulty.of(cast) + " " + Difficulty.test(cast));
		}
		for (Difficulty d : List.of(Difficulty.MEDIUM, Difficulty.HARD, Difficulty.EXPERT)) {
			Difficulty.Rule rule = d.rule(), before = Difficulty.values()[d.ordinal() - 1].rule();
			helper.assertTrue(rule.best() > before.best() && rule.worst() < before.worst() && rule.points() > before.points() && rule.at() + rule.window() <= rule.ticks(), "angka " + d + ": " + rule);
		}
		for (String code : List.of("id_id", "en_us")) {
			try (var in = new InputStreamReader(DifficultyTests.class.getResourceAsStream("/assets/mineadd/lang/" + code + ".json"), StandardCharsets.UTF_8)) {
				JsonObject lang = JsonParser.parseReader(in).getAsJsonObject();
				for (Enum<?>[] all : new Enum<?>[][] {Difficulty.values(), Difficulty.Ease.values(), CastBook.Verdict.values()}) {
					for (Enum<?> e : all) {
						String key = "mineadd.fuse." + (e instanceof Difficulty ? "hard." : e instanceof Difficulty.Ease ? "ease." : "verdict.") + e.name().toLowerCase(Locale.ROOT);
						helper.assertTrue(lang.has(key), code + " tidak punya " + key);
					}
				}
			}
		}
		helper.succeed();
	}

	/** Dilepas tepat, terlalu cepat, dibiarkan habis, dan tanpa penanda: damagenya mengikuti; jurus lain membatalkannya tanpa biaya. */
	@GameTest(environment = Cases.BATCH + "fuse_timing", maxTicks = 1200)
	public void timingDecidesDamage(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		ServerPlayer player = CastTests.player(helper, 320);
		BlockPos feet = player.blockPosition();
		CastTests.arena(level, feet, true);
		Vec3 at = player.position();
		learn(player, "slash spin", "slash+spin thrust");
		Cast cast = CastTests.cast("slash+spin+thrust/strike"), other = CastTests.cast("spin/strike");
		Difficulty.Rule rule = Difficulty.of(cast).rule();
		Mob foe = CastTests.mob(level, EntityTypes.HUSK, at.add(2.5, 0, 0), true);
		// off, tepat, pinggir jendela yang lebar, terlalu cepat, habis
		int[] wait = {0, rule.at() + 1, rule.at() + 1 - rule.window() * 2, 3, -1};
		float[] dealt = new float[wait.length];
		float[] early = {0, 0, 0};
		GameTestSequence steps = ready(helper, feet);
		for (int i = 0; i < wait.length; i++) {
			int turn = i;
			steps.thenExecute(() -> {
				reset(player, at, foe, 2.5);
				CastBook.press(player, cast, turn == 0 ? Difficulty.Ease.OFF : turn == 2 ? Difficulty.Ease.WIDE : Difficulty.Ease.NORMAL);
			});
			if (wait[i] > 0) {
				steps.thenExecuteAfter(wait[i], () -> {
					early[0] = Math.max(early[0], LIFE - foe.getHealth());
					CastBook.press(player, cast, Difficulty.Ease.NORMAL);
				});
			}
			steps.thenExecuteAfter(70, () -> dealt[turn] = LIFE - foe.getHealth());
		}
		steps.thenExecute(() -> {
			reset(player, at, foe, 2.5);
			CastBook.press(player, cast, Difficulty.Ease.NORMAL);
		}).thenExecuteAfter(4, () -> {
			CastBook.press(player, other, Difficulty.Ease.NORMAL);
			early[1] = Vitals.MAX - Vitals.of(player).energy();
			early[2] = CastBook.bill(player, other, 1, false).energy();
		}).thenExecuteAfter(60, () -> {
			player.discard();
			foe.discard();
			CastBook.clearAll();
			CastTests.arena(level, feet, false);
			com.mineadd.Mineadd.LOG.info("[sulit] damage {}", java.util.Arrays.toString(dealt));
			helper.assertTrue(early[0] == 0, "sudah keluar sebelum dilepas: " + early[0]);
			float[] times = {1, rule.best(), rule.best(), rule.worst(), rule.worst()};
			for (int i = 0; i < times.length; i++) {
				helper.assertTrue(dealt[0] > 0 && Math.abs(dealt[i] / dealt[0] - times[i]) < 0.04, "cara ke-" + i + " kali " + dealt[i] / dealt[0] + ", seharusnya " + times[i]);
			}
			helper.assertTrue(early[1] == early[2], "jurus yang membatalkan membayar " + early[1] + ", seharusnya " + early[2]);
		}).thenSucceed();
	}

	/** Lesatan kedua lebih sakit kalau yang pertama kena, lebih lemah kalau kosong. Lesatan kosong tidak memutus kombo, putaran kosong memutusnya. */
	@GameTest(environment = Cases.BATCH + "fuse_dash_quality", maxTicks = 1200)
	public void chainsRewardHits(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		ServerPlayer player = CastTests.player(helper, 340);
		BlockPos feet = player.blockPosition();
		CastTests.arena(level, feet, true);
		Vec3 at = player.position();
		Cast dash = CastTests.cast("dash/strike"), spin = CastTests.cast("spin/strike");
		Practice.set(player, dash, Practice.need(10));
		Difficulty.Rule rule = Difficulty.of(dash).rule();
		Mob foe = CastTests.mob(level, EntityTypes.HUSK, at.add(3, 0, 0), true);
		float[] dealt = new float[3];
		int[] hits = new int[2];
		GameTestSequence steps = ready(helper, feet);
		for (int i = 0; i < 3; i++) { // sendirian, sesudah kena, sesudah kosong
			int turn = i;
			steps.thenExecuteAfter(60, () -> {
				reset(player, at, foe, turn == 2 ? -5 : 3);
				if (turn > 0) {
					CastBook.use(player, dash);
				}
			}).thenExecuteAfter(12, () -> {
				reset(player, at, foe, 3);
				CastBook.use(player, dash);
			}).thenExecuteAfter(12, () -> dealt[turn] = LIFE - foe.getHealth());
		}
		for (int i = 0; i < 2; i++) {
			int turn = i;
			steps.thenExecuteAfter(60, () -> {
				reset(player, at, foe, -5);
				Streak.of(player).landed(player);
				CastBook.use(player, turn == 0 ? dash : spin);
			}).thenExecuteAfter(34, () -> hits[turn] = Streak.of(player).hits());
		}
		steps.thenExecute(() -> {
			player.discard();
			foe.discard();
			CastBook.clearAll();
			CastTests.arena(level, feet, false);
			com.mineadd.Mineadd.LOG.info("[sulit] lesatan {}, hitungan {}", java.util.Arrays.toString(dealt), java.util.Arrays.toString(hits));
			helper.assertTrue(dealt[0] > 0 && Math.abs(dealt[1] / dealt[0] - rule.best()) < 0.04 && Math.abs(dealt[2] / dealt[0] - rule.worst()) < 0.04, "lesatan " + java.util.Arrays.toString(dealt));
			helper.assertTrue(hits[0] > 0 && hits[1] == 0, "hitungan sesudah lesatan kosong " + hits[0] + ", sesudah putaran kosong " + hits[1]);
		}).thenSucceed();
	}

	/** Sihir yang langsung menyusul skill lebih sakit; sihir sesudah sihir, atau yang terlambat, biasa saja. */
	@GameTest(environment = Cases.BATCH + "fuse_link", maxTicks = 1200)
	public void switchingKindsLinks(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		ServerPlayer player = CastTests.player(helper, 360);
		BlockPos feet = player.blockPosition();
		CastTests.arena(level, feet, true);
		Vec3 at = player.position();
		Cast spin = CastTests.cast("spin/strike"), heal = CastTests.cast("light/heal");
		Mob foe = CastTests.mob(level, EntityTypes.HUSK, at.add(2, 0, 0), true);
		int[] wait = {12, 12, 70};
		float[] dealt = new float[3];
		GameTestSequence steps = ready(helper, feet);
		for (int i = 0; i < 3; i++) { // skill sesudah skill, skill sesudah sihir, skill terlambat sesudah sihir
			int turn = i;
			steps.thenExecuteAfter(60, () -> {
				CastBook.clearAll();
				reset(player, at, foe, -5);
				helper.assertTrue(CastBook.use(player, turn == 0 ? spin : heal), "tidak keluar");
			}).thenExecuteAfter(wait[i], () -> {
				reset(player, at, foe, 2);
				player.removeAllEffects();
				helper.assertTrue(CastBook.use(player, spin), "skillnya tidak keluar");
			}).thenExecuteAfter(12, () -> dealt[turn] = LIFE - foe.getHealth());
		}
		steps.thenExecute(() -> {
			player.discard();
			foe.discard();
			CastBook.clearAll();
			CastTests.arena(level, feet, false);
			com.mineadd.Mineadd.LOG.info("[sulit] sambungan {}", java.util.Arrays.toString(dealt));
			helper.assertTrue(dealt[0] > 0 && Math.abs(dealt[1] / dealt[0] - Difficulty.follow().damage()) < 0.04 && Math.abs(dealt[2] / dealt[0] - 1) < 0.04, "sambungan " + java.util.Arrays.toString(dealt));
		}).thenSucceed();
	}

	/** Melihat ke samping saat menempel di tembok membelokkan jalurnya; melihat ke tembok tidak mengubah apa pun. Titiknya tidak pernah di dalam blok. */
	@GameTest(environment = Cases.BATCH + "fuse_steer", maxTicks = 600)
	public void lookingSteersTheBounce(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		ServerPlayer player = CastTests.player(helper, 380);
		BlockPos feet = player.blockPosition();
		CastTests.arena(level, feet, true);
		Vec3 at = player.position();
		learn(player, "dash leap");
		Cast cast = CastTests.cast("leap+dash/strike");
		Vec3[] end = new Vec3[2];
		StringBuilder wrong = new StringBuilder();
		GameTestSequence steps = ready(helper, feet).thenExecute(() -> {
			player.setOnGround(true);
			Course plain = Course.plan(player, cast), side = Course.plan(player, cast), wall = Course.plan(player, cast);
			if (plain.turns.isEmpty()) {
				wrong.append("tidak ada pantulan yang bisa diarahkan; ");
				return;
			}
			if (wall.steer(0, new Vec3(1, 0, 0)) || !wall.points.equals(plain.points)) {
				wrong.append("arah ke tembok diterima; ");
			}
			if (!side.steer(0, new Vec3(-0.5, 0, 1)) || side.end().z < plain.end().z + 2) {
				wrong.append("tidak berbelok, berakhir ").append(side.end().subtract(at)).append("; ");
			}
			Vec3 before = at;
			for (Vec3 p : side.points) {
				if (!level.noCollision(player, player.getBoundingBox().move(p.subtract(at)).deflate(0.01)) || p.distanceTo(before) > 2.6) {
					wrong.append("jalur rusak di ").append(p.subtract(at)).append("; ");
				}
				before = p;
			}
			end[0] = plain.end();
			FuseCast.start(player, cast, 1);
			player.setYRot(0); // menghadap +z sesudah jurusnya mulai
			player.setYHeadRot(0);
		}).thenExecuteAfter(80, () -> end[1] = player.position());
		steps.thenExecute(() -> {
			player.discard();
			CastBook.clearAll();
			CastTests.arena(level, feet, false);
			helper.assertTrue(wrong.isEmpty(), wrong.toString());
			helper.assertTrue(end[1].z > end[0].z + 2, "pemainnya berakhir di " + end[1].subtract(at) + ", tanpa arahan " + end[0].subtract(at));
		}).thenSucceed();
	}

	/** Aturan dunia: level jurus berhenti di level pemainnya. */
	@GameTest(environment = Cases.BATCH + "fuse_cap", maxTicks = 100)
	public void capRuleHoldsSkillLevel(GameTestHelper helper) {
		ServerPlayer player = CastTests.player(helper, 60);
		Cast cast = CastTests.cast("spin/strike");
		var rules = helper.getLevel().getGameRules();
		int own = Levels.of(player).level();
		Practice.set(player, cast, 0);
		int[] got = new int[2];
		try {
			for (int i = 0; i < 2; i++) {
				rules.set(Practice.CAP, i == 0, helper.getLevel().getServer());
				Practice.add(player, cast, Practice.need(own + 5));
				got[i] = Practice.level(player, cast);
			}
		} finally {
			rules.set(Practice.CAP, false, helper.getLevel().getServer());
			player.discard();
		}
		helper.assertTrue(got[0] == own && got[1] >= own + 5, "level pemain " + own + ", jurus " + got[0] + " lalu " + got[1]);
		helper.succeed();
	}
}
