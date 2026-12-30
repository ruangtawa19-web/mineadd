package com.mineadd.hydra;

import com.mineadd.Balance;
import com.mineadd.Mineadd;
import com.mineadd.entity.boss.Hydra;
import com.mineadd.entity.boss.HydraBoss;
import com.mineadd.entity.boss.HydraPart;
import com.mineadd.registry.ModMonsters;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestGenerator;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.gametest.framework.TestFunction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.Vec3;

/** Pertarungan Hydra di lantai seratus: tiap jurusnya, kepala yang putus dan tumbuh lagi, dan kapan rajanya bisa dilukai. */
public class HydraLairTests implements FabricGameTest {
	private static final int REACH = 80;
	private static final String[] SKILLS = {"bite_c", "bite_r1", "bite_l1", "bite_r2", "bite_l2", "bite_r3", "bite_l3", "spit_r1", "spit_l1", "spit_r2", "spit_l2", "spit_r3", "spit_l3", "sweep", "tail", "chorus", "doom"};

	private static GameTestSequence arena(GameTestHelper helper, Vec3 at) {
		ServerLevel level = helper.getLevel();
		BlockPos c = BlockPos.containing(at);
		ChunkPos from = new ChunkPos(c.offset(-REACH, 0, -REACH)), to = new ChunkPos(c.offset(REACH, 0, REACH));
		ChunkPos.rangeClosed(from, to).forEach(p -> level.setChunkForced(p.x, p.z, true));
		return helper.startSequence().thenWaitUntil(() -> helper.assertTrue(ChunkPos.rangeClosed(from, to).allMatch(p -> level.isPositionEntityTicking(p.getWorldPosition())), "chunk belum aktif"));
	}

	private static void leave(GameTestHelper helper, Vec3 at) {
		BlockPos c = BlockPos.containing(at);
		ChunkPos.rangeClosed(new ChunkPos(c.offset(-REACH, 0, -REACH)), new ChunkPos(c.offset(REACH, 0, REACH))).forEach(p -> helper.getLevel().setChunkForced(p.x, p.z, false));
	}

	private static Vec3 center(GameTestHelper helper) {
		return Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(0, 60, 0)));
	}

	private static Hydra hydra(GameTestHelper helper, Vec3 at) {
		Hydra hydra = ModMonsters.HYDRA.create(helper.getLevel());
		hydra.moveTo(at.x, at.y, at.z, 0, 0);
		return hydra;
	}

	private static Mob pig(GameTestHelper helper) {
		Mob pig = EntityType.PIG.create(helper.getLevel());
		pig.setNoAi(true);
		pig.setNoGravity(true);
		pig.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);
		pig.setHealth(1000);
		return pig;
	}

	/** Tiap jurus kena yang diam. Terkamannya juga harus meleset dari yang lari begitu tandanya muncul, dan kepalanya ada di lantai sesudahnya. */
	@GameTestGenerator
	public Collection<TestFunction> everySkill() {
		List<TestFunction> tests = new ArrayList<>();
		for (String name : SKILLS) {
			tests.add(new TestFunction("hydra_lair_" + name, "hydra_lair_" + name, EMPTY_STRUCTURE, 6000, 0, true, helper -> skill(helper, name)));
		}
		return tests;
	}

	private static void skill(GameTestHelper helper, String name) {
		ServerLevel level = helper.getLevel();
		Vec3 at = center(helper), spot = at.add(0, 0, name.equals("tail") ? -36 : name.equals("bite_c") ? 54 : name.startsWith("bite") ? 50 : 38);
		Hydra hydra = hydra(helper, at);
		Mob pig = pig(helper);
		pig.moveTo(spot.x, spot.y, spot.z, 180, 0);
		HydraBoss.Skill skill = hydra.skills().stream().filter(s -> s.name().equals(name)).findFirst().orElseThrow();
		int neck = name.startsWith("bite") ? List.of(Hydra.NECKS).indexOf(name.substring(5)) : -1;
		Consumer<Vec3> begin = v -> {
			hydra.setNoAi(false);
			hydra.moveTo(at.x, at.y, at.z, 0, 0);
			if (neck > 0) {
				// Ia memilih kepala yang sudah hampir menghadap sasarannya
				hydra.setYRot(new float[] {0, -18, 18, -41, 41, -70, 70}[neck] + 12);
			}
			hydra.setTarget(pig);
			hydra.start(skill);
		};
		arena(helper, at).thenExecute(() -> {
			level.addFreshEntity(hydra);
			level.addFreshEntity(pig);
			begin.accept(at);
		}).thenExecuteFor(skill.move().length() + 30, () -> {
			if (neck >= 0 && hydra.actTick() == 40 && hydra.skill() == skill) {
				HydraPart head = hydra.head(neck);
				helper.assertTrue(Math.abs(head.getY() - at.y) < 3.5, name + " kepalanya di ketinggian " + (head.getY() - at.y));
				helper.assertTrue(head.position().subtract(spot).horizontalDistance() < 6, name + " kepalanya jatuh sejauh " + head.position().subtract(spot).horizontalDistance());
			}
			if (hydra.skill() == null) {
				hydra.setNoAi(true);
			}
			pig.setPos(spot);
		}).thenExecute(() -> {
			float lost = 1000 - pig.getHealth();
			Mineadd.LOG.info("[hydra] hydra.{} melukai {}", name, lost);
			helper.assertTrue(lost > 0, name + " tidak mengenai yang diam");
			helper.assertTrue(lost < 110, name + " terlalu sakit: " + lost);
			pig.setHealth(1000);
			begin.accept(at);
		}).thenExecuteFor(skill.move().length() + 30, () -> {
			if (hydra.skill() == null) {
				hydra.setNoAi(true);
			} else if (hydra.actTick() > skill.move().hit() + 1) {
				pig.setPos(pig.getX() + 0.2, at.y, pig.getZ() + 0.2);
			}
		}).thenExecute(() -> {
			float lost = 1000 - pig.getHealth();
			Mineadd.LOG.info("[hydra] hydra.{} melukai yang lari {}", name, lost);
			helper.assertTrue(skill.wide() || lost == 0, name + " tetap mengenai yang berlari: " + lost);
			hydra.discard();
			pig.discard();
			leave(helper, at);
		}).thenSucceed();
	}

	private static void strike(HydraPart part, float amount) {
		part.setInvulnerableTime(0);
		part.hurtOrSimulate(part.damageSources().generic(), amount);
	}

	private static float bar(Hydra hydra) {
		return hydra.getHealth() / hydra.getMaxHealth();
	}

	/** Dari kemunculan sampai mati: raja kebal, kepala putus, tumbuh lagi, dibakar, lalu raja tumbang. */
	@GameTest(template = EMPTY_STRUCTURE, batch = "hydra_lair_fight", timeoutTicks = 6000)
	public void wholeFight(GameTestHelper helper) {
		Vec3 at = center(helper);
		Hydra hydra = hydra(helper, at);
		HydraPart[] kept = new HydraPart[1];
		arena(helper, at).thenExecute(() -> {
			helper.getLevel().addFreshEntity(hydra);
			hydra.awaken(at, 110, 1);
		}).thenExecuteAfter(30, () -> {
			strike(hydra.head(1), 100);
			helper.assertTrue(bar(hydra) == 1 && hydra.getMaxHealth() == 1_000_000, "terluka saat muncul, atau nyawanya " + hydra.getMaxHealth());
		}).thenExecuteAfter(Hydra.ARRIVAL - 10, () -> {
			strike(hydra.head(0), 100);
			helper.assertTrue(bar(hydra) == 1 && !hydra.exposed(), "raja bisa dilukai sejak awal");
			strike(hydra.head(1), 200);
			helper.assertTrue(bar(hydra) < 1 && bar(hydra) > 0.95, "satu pukulan mengubah bar jadi " + bar(hydra));
			strike(hydra.head(1), 1e6f);
			helper.assertTrue(hydra.isCut(1) && Math.abs(bar(hydra) - 0.88) < 0.001, "kepala putus menyisakan " + bar(hydra));
			helper.assertTrue(hydra.head(1).kind() == HydraPart.Kind.HEART && hydra.head(1).getY() < at.y + 1, "jantungnya tidak ada di lantai");
		}).thenExecuteAfter(Balance.HYDRA_HEART_LIFE + 5, () -> {
			helper.assertTrue(!hydra.isCut(1) && Math.abs(bar(hydra) - 0.94) < 0.001, "tidak tumbuh lagi setengah: " + bar(hydra));
			for (int i = 1; i < Hydra.NECKS.length; i++) {
				strike(hydra.head(i), 1e6f);
				if (i < 6) {
					kept[0] = hydra.head(i);
					kept[0].setInvulnerableTime(0);
					kept[0].hurtOrSimulate(kept[0].damageSources().inFire(), (float) Balance.HYDRA_HEART / 2);
					helper.assertTrue(kept[0].isRemoved(), "api tidak membakar jantungnya");
				}
			}
			helper.assertTrue(hydra.exposed() && Math.abs(bar(hydra) - 0.28) < 0.001, "raja belum terbuka, bar " + bar(hydra));
			strike(hydra.head(6), 1e6f);
		}).thenExecuteAfter(100, () -> {
			strike(hydra.leg(0), 1e6f);
			helper.assertTrue(hydra.skill() != null && hydra.skill().name().equals("topple"), "kakinya tidak patah: " + (hydra.skill() == null ? "diam" : hydra.skill().name()) + " " + hydra.leg(0).getHealth() + " bar " + bar(hydra));
			strike(hydra.leg(0), 1e6f);
		}).thenExecuteAfter(40, () -> {
			helper.assertTrue(hydra.head(0).getY() < at.y + 3.5, "raja tidak terkulai");
			strike(hydra.head(0), 1e6f);
			helper.assertTrue(hydra.isDeadOrDying(), "raja tidak mati, bar " + bar(hydra));
		}).thenExecuteAfter(170, () -> {
			helper.assertTrue(hydra.isRemoved() && hydra.head(0).isRemoved() && hydra.leg(1).isRemoved(), "sisa tubuhnya tertinggal");
			leave(helper, at);
		}).thenSucceed();
	}

	/** Titik bangkit di luar mangkuk, dan lantai sarangnya cukup rata untuk Hydra. */
	@GameTest(template = EMPTY_STRUCTURE, batch = "hydra_lair_shape", timeoutTicks = 1200)
	public void nestIsReady(GameTestHelper helper) {
		for (long seed = 1; seed <= 5; seed++) {
			HydraShape shape = HydraShape.of(seed, HydraFloors.LAIR);
			BlockPos mouth = HydraLair.mouth(shape);
			int nest = HydraLair.ground(shape);
			double far = Math.hypot(mouth.getX(), mouth.getZ());
			helper.assertTrue(mouth.getY() > 0 && far > HydraCavern.NEST && far < HydraCavern.RIDGE, "titik bangkit sejauh " + far);
			int low = 999, high = 0;
			for (int x = -80; x <= 80; x += 4) {
				for (int z = -80; z <= 80; z += 4) {
					if (Math.hypot(x, z) > 80) {
						continue;
					}
					int y = shape.area(x, z, x, z).column(x, z).floor;
					low = Math.min(low, y);
					high = Math.max(high, y);
				}
			}
			helper.assertTrue(nest - low <= 2 && high - nest <= 2, "lantai sarang " + low + " sampai " + high + ", Hydra di " + nest);
		}
		helper.succeed();
	}
}
