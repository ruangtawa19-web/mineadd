package com.mineadd.magic.fuse;

import com.mineadd.magic.Vitals;
import com.mineadd.test.Cases;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.Vec3;

/** Skill gabungan dan combo: jalurnya, siapa yang kena, dan biayanya. */
public class MoveTests {
	private static final float LIFE = 100_000;

	private static GameTestSequence ready(GameTestHelper helper, BlockPos feet) {
		return helper.startSequence().thenWaitUntil(() -> Cases.active(helper, ChunkPos.rangeClosed(ChunkPos.containing(feet.offset(-7, 0, -7)), ChunkPos.containing(feet.offset(14, 0, 7)))));
	}

	/** Semua skill, di arena bertembok: jalurnya tidak menembus blok, tidak melompat jauh, dan tidak terlalu panjang. */
	@GameTest(environment = Cases.BATCH + "fuse_course", maxTicks = 400)
	public void coursesNeverEnterBlocks(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		ServerPlayer player = CastTests.player(helper, 250);
		BlockPos feet = player.blockPosition();
		CastTests.arena(level, feet, true);
		ready(helper, feet).thenExecute(() -> {
			player.setOnGround(true);
			StringBuilder wrong = new StringBuilder();
			int longest = 0;
			for (Thing thing : Thing.all(false)) {
				for (Kind kind : thing.atoms().size() < 4 ? Cast.kinds(thing) : List.of(Kind.MASTER)) {
					Cast cast = new Cast(thing, kind);
					player.setXRot(kind == Kind.STRIKE ? -30 : 8);
					Course course = Course.plan(player, cast);
					longest = Math.max(longest, course.points.size());
					Vec3 before = player.position();
					for (Vec3 at : course.points) {
						if (!level.noCollision(player, player.getBoundingBox().move(at.subtract(player.position())).deflate(0.01)) || at.distanceTo(before) > 2.6) {
							wrong.append(cast.id()).append(" di ").append(at.subtract(player.position())).append("; ");
							break;
						}
						before = at;
					}
					if (cast.energy() < 1 || cast.energy() > Vitals.MAX || cast.price() != 0) {
						wrong.append(cast.id()).append(" energi ").append(cast.energy()).append("; ");
					}
				}
			}
			Course bounced = Course.plan(player, CastTests.cast("leap+dash/strike"));
			player.discard();
			CastTests.arena(level, feet, false);
			com.mineadd.Mineadd.LOG.info("[skill] jalur terpanjang {}, pantulan {}", longest, bounced.bounces.size());
			helper.assertTrue(wrong.isEmpty(), wrong.substring(0, Math.min(400, wrong.length())));
			helper.assertTrue(longest <= Course.LONGEST && bounced.bounces.size() >= 2, "terpanjang " + longest + ", pantulan " + bounced.bounces.size());
		}).thenSucceed();
	}

	@GameTest(environment = Cases.BATCH + "fuse_moves", maxTicks = 4000)
	public void movesHitOnlyFoesInReach(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		ServerPlayer player = CastTests.player(helper, 260);
		BlockPos feet = player.blockPosition();
		CastTests.arena(level, feet, true);
		Vec3 at = player.position();
		Mob foe = CastTests.mob(level, EntityTypes.HUSK, at.add(2.5, 0, 0), true), hidden = CastTests.mob(level, EntityTypes.HUSK, at.add(8, 0, 0), true), villager = CastTests.mob(level, EntityTypes.VILLAGER, at.add(2.4, 0, 1.2), true);
		StringBuilder wrong = new StringBuilder();
		GameTestSequence steps = ready(helper, feet);
		for (String id : List.of("pull/strike", "leap/strike", "dash/strike", "spin/strike", "slash/strike", "thrust/strike", "slam/strike", "leap+dash/strike", "slash/jab", "slash+spin/control", "slash/support", "slash+spin/master",
				"dash+fire/trail", "dash+fire/tip", "slash+fire/touch", "spin+fire/cloak", "dash+slash+fire+wind/calamity")) {
			Cast cast = CastTests.cast(id);
			steps.thenExecute(() -> {
				foe.setHealth(LIFE);
				foe.removeAllEffects();
				foe.clearFire();
				foe.setDeltaMovement(Vec3.ZERO);
				foe.snapTo(at.x + 2.5, at.y, at.z, 90, 0);
				player.removeAllEffects();
				player.snapTo(at.x, at.y, at.z, -90, 8);
				player.setOnGround(true);
				FuseCast.start(player, cast, 1);
			}).thenExecuteAfter(12, () -> {
				if (cast.thing().isCombo() && cast.kind() == Kind.TOUCH && foe.getRemainingFireTicks() <= 0) {
					wrong.append(id).append(" tidak membakar; ");
				}
				if (cast.kind() == Kind.CONTROL && !foe.hasEffect(MobEffects.SLOWNESS)) {
					wrong.append(id).append(" tidak menahan; ");
				}
				if (cast.kind() == Kind.SUPPORT && !(foe.hasEffect(MobEffects.WEAKNESS) && player.hasEffect(MobEffects.STRENGTH))) {
					wrong.append(id).append(" tidak mendukung; ");
				}
			}).thenExecuteAfter(cast.kind() == Kind.CALAMITY || cast.kind() == Kind.TRAIL ? 150 : cast.isUltimate() ? 70 : 40, () -> {
				float dealt = LIFE - foe.getHealth();
				com.mineadd.Mineadd.LOG.info("[skill] {} damage {} ({} sekali), berakhir {}", id, dealt, cast.damage(), player.position().subtract(at));
				if (dealt < cast.damage() * 0.1f || dealt > cast.damage() * 14 + 15) {
					wrong.append(id).append(" damage ").append(dealt).append("; ");
				}
				if (player.getX() > at.x + 6) {
					wrong.append(id).append(" menembus dinding; ");
				}
				if (hidden.getHealth() < LIFE || villager.getHealth() < LIFE) {
					wrong.append(id).append(" melukai ").append(hidden.getHealth() < LIFE ? "yang di balik dinding; " : "warga; ");
					hidden.setHealth(LIFE);
					villager.setHealth(LIFE);
				}
			});
		}
		steps.thenExecute(() -> {
			List.of(foe, hidden, villager, player).forEach(LivingEntity::discard);
			CastTests.arena(level, feet, false);
			helper.assertTrue(wrong.isEmpty(), wrong.toString());
		}).thenSucceed();
	}

	/** Skill dibayar energi tanpa jeda dan cukup dengan senjata; combo mengunci kedua penyusunnya, bukan yang lain. */
	@GameTest(environment = Cases.BATCH + "fuse_locks", maxTicks = 100)
	public void skillsAreFreeAndCombosLockTheirParts(GameTestHelper helper) {
		ServerPlayer player = CastTests.player(helper, 270);
		player.setNoGravity(true);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
		Vitals vitals = Vitals.of(player);
		StringBuilder wrong = new StringBuilder();
		Cast slash = CastTests.cast("slash/strike"), combo = CastTests.cast("slash+fire/touch");
		Grimoire.fuse(player, Thing.byId("slash"), Thing.byId("fire"));
		for (int i = 0; i < 2; i++) {
			vitals.refill();
			if (!CastBook.use(player, slash) || vitals.mana() != Vitals.MAX || vitals.energy() != Vitals.MAX - slash.energy()) {
				wrong.append("skill ke-").append(i).append(" energi ").append(vitals.energy()).append(" mana ").append(vitals.mana()).append("; ");
			}
		}
		vitals.refill();
		if (CastBook.use(player, CastTests.cast("fire/damage"))) {
			wrong.append("sihir dipakai dengan pedang; ");
		}
		if (!CastBook.use(player, combo) || vitals.energy() != Vitals.MAX - combo.energy() || vitals.mana() != Vitals.MAX - CastBook.price(player, combo)) {
			wrong.append("combo energi ").append(vitals.energy()).append(" mana ").append(vitals.mana()).append("; ");
		}
		for (String id : List.of("slash/strike", "fire/damage", "slash+fire/tip")) {
			if (CastBook.resting(player, CastTests.cast(id)) != combo.rest()) {
				wrong.append(id).append(" tidak ikut terkunci; ");
			}
		}
		for (String id : List.of("spin/strike", "water/damage", "slash/master")) {
			if (CastBook.resting(player, CastTests.cast(id)) != 0) {
				wrong.append(id).append(" ikut terkunci; ");
			}
		}
		player.discard();
		CastBook.clearAll();
		helper.assertTrue(wrong.isEmpty(), wrong.toString());
		helper.succeed();
	}
}
