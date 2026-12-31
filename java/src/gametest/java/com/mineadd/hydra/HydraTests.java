package com.mineadd.hydra;

import net.minecraft.world.entity.EntityTypes;
import com.mineadd.test.Cases;
import com.mineadd.Balance;
import com.mineadd.Mineadd;
import com.mineadd.entity.boss.EmberKing;
import com.mineadd.entity.boss.FacelessShade;
import com.mineadd.entity.boss.HydraBoss;
import com.mineadd.entity.boss.HydraHead;
import com.mineadd.entity.boss.SpiderQueen;
import com.mineadd.entity.boss.SporeQueen;
import com.mineadd.entity.monster.CaveMob;
import com.mineadd.metal.Metals;
import com.mineadd.metal.MythrilOreBlock;
import com.mineadd.registry.ModBlocks;
import com.mineadd.registry.ModMonsters;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Rumus bentuk lantai dungeon Hydra. Server tes tidak punya dimensinya, jadi pembentukan di dunia asli diuji HydraTour. */
public class HydraTests {
	private static final int[][] SIDES = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

	/** Tiap lantai harus bisa dijalani dari titik masuk sampai lubang turun dengan langkah biasa. */
	@GameTest(environment = Cases.BATCH + "hydra_route", maxTicks = 6000)
	public void everyFloorCanBeWalked(GameTestHelper helper) {
		List<String> bad = IntStream.range(0, HydraFloors.COUNT * 3).parallel().mapToObj(i -> walk(i / HydraFloors.COUNT * 7717L + 5, i % HydraFloors.COUNT)).filter(s -> s != null).toList();
		helper.assertTrue(bad.isEmpty(), bad.size() + " lantai buntu: " + bad);
		helper.succeed();
	}

	/** Dinding retak, monsternya keluar tanpa terjepit, lalu dindingnya kembali persis seperti semula. */
	@GameTest(environment = Cases.BATCH + "hydra_birth", maxTicks = 600)
	public void monstersComeOutOfTheWall(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos center = helper.absolutePos(new BlockPos(0, 60, 0));
		Map<BlockPos, BlockState> before = new HashMap<>();
		for (BlockPos p : BlockPos.betweenClosed(center.offset(-14, -4, -14), center.offset(14, 7, 14))) {
			boolean hollow = Math.max(Math.abs(p.getX() - center.getX()), Math.abs(p.getZ() - center.getZ())) <= 9 && p.getY() >= center.getY() && p.getY() < center.getY() + 5;
			level.setBlockAndUpdate(p, hollow ? Blocks.AIR.defaultBlockState() : ModBlocks.TIDE_ROCK.defaultBlockState());
			before.put(p.immutable(), level.getBlockState(p));
		}
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.snapTo(center.getX() + 0.5, center.getY(), center.getZ() + 0.5);
		HydraBirths births = new HydraBirths();
		int count = births.crack(level, player, 98, 4);
		helper.assertTrue(count == 4, "hanya " + count + " dinding yang retak");
		int[] seen = {0};
		helper.startSequence()
				.thenWaitUntil(() -> {
					births.tick(level);
					for (Mob mob : births.alive()) {
						if (!mob.isRemoved()) {
							helper.assertFalse(mob.isInWall(), mob.getType() + " lahir terjepit batu");
							helper.assertTrue(mob.getMaxHealth() > 200, mob.getType() + " di lantai 99 terlalu lemah: " + mob.getMaxHealth());
							seen[0]++;
							mob.discard();
						}
					}
					helper.assertTrue(births.open() == 0, "lubang belum menutup");
				})
				.thenExecute(() -> {
					player.discard();
					helper.assertTrue(seen[0] == 4, "yang lahir " + seen[0]);
					before.forEach((p, state) -> helper.assertTrue(level.getBlockState(p) == state, "dinding tidak pulih di " + p));
					before.keySet().forEach(p -> level.setBlock(p, Blocks.AIR.defaultBlockState(), 2));
				})
				.thenSucceed();
	}

	/** Tiap serangan zona mengenai yang diam di tandanya, tidak yang sudah pindah, dan lantai yang runtuh pulih tanpa mengubur. */
	@GameTest(environment = Cases.BATCH + "hydra_hazard", maxTicks = 600)
	public void hazardsCanBeDodged(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos center = helper.absolutePos(new BlockPos(0, 90, 0));
		Iterable<BlockPos> slab = List.copyOf(BlockPos.betweenClosedStream(center.offset(-12, -5, -12), center.offset(12, -1, 12)).map(BlockPos::immutable).toList());
		slab.forEach(p -> level.setBlock(p, ModBlocks.TERRA_ROCK.defaultBlockState(), 2));
		Vec3 at = Vec3.atBottomCenterOf(center);
		for (HydraHazards.Strike strike : HydraHazards.Strike.values()) {
			ServerPlayer still = helper.makeMockServerPlayerInLevel(), moved = helper.makeMockServerPlayerInLevel();
			for (ServerPlayer p : List.of(still, moved)) {
				p.setGameMode(GameType.SURVIVAL);
				p.setPermanentlyInvulnerable(false);
			}
			still.snapTo(at);
			moved.snapTo(at.add(4, 0, 0));
			HydraHazards hazards = new HydraHazards();
			hazards.warn(at, strike, 50);
			for (int i = 0; i < Balance.HYDRA_WARNING; i++) {
				hazards.tick(level);
			}
			helper.assertTrue(still.getActiveEffects().isEmpty() && level.getBlockState(center.below()).is(ModBlocks.TERRA_ROCK), strike + " menyambar sebelum tandanya habis");
			hazards.tick(level);
			boolean felt = switch (strike) {
				case SNARE -> still.hasEffect(MobEffects.SLOWNESS);
				case COLLAPSE -> level.getBlockState(center.below(3)).isAir() && !level.getBlockState(center.below(4)).isAir();
				case GEYSER -> still.getDeltaMovement().y > 0.8;
				case LIGHTNING -> true;
				case ERUPTION -> still.isOnFire();
			};
			helper.assertTrue(felt, strike + " tidak terasa");
			helper.assertTrue(moved.getActiveEffects().isEmpty() && !moved.isOnFire() && moved.getDeltaMovement().y < 0.5, strike + " mengenai yang sudah pindah");
			if (strike == HydraHazards.Strike.COLLAPSE) {
				still.snapTo(at.add(0, -3, 0));
			}
			hazards.healAll(level);
			helper.assertTrue(still.getY() >= center.getY(), strike + " mengubur pemain");
			slab.forEach(p -> helper.assertTrue(level.getBlockState(p).is(ModBlocks.TERRA_ROCK), strike + " meninggalkan lubang di " + p));
			still.discard();
			moved.discard();
		}
		slab.forEach(p -> level.setBlock(p, Blocks.AIR.defaultBlockState(), 2));
		helper.succeed();
	}

	@GameTest(environment = Cases.BATCH + "hydra_chest", maxTicks = 600)
	public void everyFloorHidesTreasure(GameTestHelper helper) {
		for (int floor = 0; floor < HydraFloors.COUNT; floor++) {
			HydraShape shape = HydraShape.of(5, floor);
			boolean calm = HydraFloors.isSafe(floor) || floor == HydraFloors.LAIR;
			int placed = 0;
			for (BlockPos p : shape.chests()) {
				BlockState[] blocks = new HydraGenerator.Painter(shape, Math.floorDiv(p.getX(), 16) * 16, Math.floorDiv(p.getZ(), 16) * 16).paint();
				placed += blocks[p.getY() << 8 | (p.getZ() & 15) << 4 | p.getX() & 15].is(ModBlocks.TREASURE_CHEST) ? 1 : 0;
			}
			helper.assertTrue(calm ? placed == 0 : placed >= 1, "lantai " + (floor + 1) + " punya " + placed + " peti dari " + shape.chests().size());
			if (floor % 20 == 0 || floor == 98) {
				Mineadd.LOG.info("[hydra] lantai {}: {} peti", floor + 1, placed);
			}
		}
		helper.succeed();
	}

	/** Tiap jurus bos harus kena yang diam dan meleset dari yang pergi begitu tandanya muncul. */
	public static Collection<Cases.Case> everyBossSkill() {
		List<Cases.Case> tests = new ArrayList<>();
		ModMonsters.BOSSES.forEach((name, type) -> {
			for (int i = 0; i < SKILLS; i++) {
				int index = i;
				tests.add(new Cases.Case("hydra_boss_" + name + "_" + i, "hydra_boss_" + name + "_" + i, 6000, helper -> bossSkill(helper, type, index, false)));
			}
		});
		// Gurita bertarung di laut: jurusnya juga harus kena, dan bisa dihindari, di tengah air
		for (int i = 0; i < SKILLS; i++) {
			int index = i;
			tests.add(new Cases.Case("hydra_sea_" + i, "hydra_sea_" + i, 6000, helper -> bossSkill(helper, ModMonsters.ABYSS_KRAKEN, index, true)));
		}
		return tests;
	}

	private static final int SKILLS = 8;

	private static void bossSkill(GameTestHelper helper, EntityType<? extends HydraBoss> type, int index, boolean sea) {
		ServerLevel level = helper.getLevel();
		BlockPos center = helper.absolutePos(new BlockPos(0, 40, 0));
		HydraBoss boss = type.create(level, net.minecraft.world.entity.EntitySpawnReason.EVENT);
		List<HydraBoss.Skill> skills = boss.skills().stream().filter(s -> s.phase() > 0 && s.hurts()).toList();
		if (index >= skills.size()) {
			helper.succeed();
			return;
		}
		HydraBoss.Skill skill = skills.get(index);
		ChunkPos from = ChunkPos.containing(center.offset(-22, 0, -22)), to = ChunkPos.containing(center.offset(22, 0, 22));
		ChunkPos.rangeClosed(from, to).forEach(c -> level.setChunkForced(c.x(), c.z(), true));
		List<BlockPos> slab = BlockPos.betweenClosedStream(center.offset(-22, -1, -22), center.offset(22, -1, 22)).map(BlockPos::immutable).toList();
		slab.forEach(p -> level.setBlock(p, Blocks.STONE.defaultBlockState(), 2));
		boss.setPersistenceRequired();
		// Bak kaca setinggi dua belas blok; bosnya melayang lima blok di atas dasarnya
		List<BlockPos> tank = !sea ? List.of() : BlockPos.betweenClosedStream(center.offset(-22, 0, -22), center.offset(22, 11, 22)).map(BlockPos::immutable).toList();
		tank.forEach(p -> level.setBlock(p, (Math.max(Math.abs(p.getX() - center.getX()), Math.abs(p.getZ() - center.getZ())) == 22 ? Blocks.GLASS : Blocks.WATER).defaultBlockState(), 2 | 16));
		Vec3 at = Vec3.atBottomCenterOf(center).add(0, sea ? 5 : 0, 0);
		double height = at.y + (sea ? 1.6 : 0);
		boss.snapTo(at.x, at.y, at.z, 0, 0);
		double far = Math.clamp(9, skill.move().min() + 1, skill.move().max() - 1) + boss.getBbWidth() / 2;
		Mob pig = EntityTypes.PIG.create(level, net.minecraft.world.entity.EntitySpawnReason.EVENT);
		pig.setNoAi(true);
		pig.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);
		pig.setHealth(1000);
		pig.snapTo(at.x, height, at.z + far, 180, 0);
		int length = skill.move().length() + 30;
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(ChunkPos.rangeClosed(from, to).allMatch(c -> level.isPositionEntityTicking(c.getWorldPosition())), "chunk belum aktif"))
				.thenExecute(() -> {
					level.addFreshEntity(boss);
					level.addFreshEntity(pig);
					boss.setTarget(pig);
					boss.start(skill);
				})
				.thenExecuteFor(length, () -> {
					// Hanya jurus ini yang diuji, bukan pukulan sesudahnya
					if (boss.skill() == null) {
						boss.setNoAi(true);
					}
				})
				.thenExecute(() -> {
					helper.assertTrue(pig.getHealth() < 1000, type.toShortString() + "." + skill.name() + " tidak mengenai yang diam sejauh " + far);
					float lost = 1000 - pig.getHealth();
					helper.assertTrue(lost < 60, type.toShortString() + "." + skill.name() + " terlalu sakit: " + lost);
					Mineadd.LOG.info("[hydra] {}.{} melukai {}", type.toShortString(), skill.name(), lost);
					slab.forEach(p -> helper.assertTrue(level.getBlockState(p).is(Blocks.STONE), "lantai arena rusak di " + p));
					pig.setHealth(1000);
					pig.snapTo(at.x, height, at.z + far, 180, 0);
					pig.setDeltaMovement(Vec3.ZERO);
					boss.snapTo(at.x, at.y, at.z, 0, 0);
					boss.setNoAi(false);
					boss.setTarget(pig);
					boss.start(skill);
				})
				.thenExecuteFor(length, () -> {
					if (boss.skill() == null) {
						boss.setNoAi(true);
					} else {
						// Berlari serong secepat pemain, mulai seperempat detik sesudah tandanya terlihat
						if (boss.actTick() > skill.move().hit() + 1) {
							pig.setPos(pig.getX() + 0.2, height, pig.getZ() + 0.2);
						}
					}
				})
				.thenExecute(() -> {
					helper.assertTrue(pig.getHealth() > 1000 - 60 && (skill.wide() || pig.getHealth() == 1000), type.toShortString() + "." + skill.name() + " tetap mengenai yang berlari: " + (1000 - pig.getHealth()));
					boss.discard();
					pig.discard();
					tank.forEach(p -> level.setBlock(p, Blocks.AIR.defaultBlockState(), 2 | 16));
					slab.forEach(p -> level.setBlock(p, Blocks.AIR.defaultBlockState(), 2));
					ChunkPos.rangeClosed(from, to).forEach(c -> level.setChunkForced(c.x(), c.z(), false));
				})
				.thenSucceed();
	}

	/** Ratu bertelur, terhuyung kalau perutnya dipukul, dan anaknya ikut mati bersamanya. */
	@GameTest(environment = Cases.BATCH + "hydra_queen_brood", maxTicks = 6000)
	public void queenLaysAndFalls(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		SpiderQueen queen = ModMonsters.SPIDER_QUEEN.create(level, net.minecraft.world.entity.EntitySpawnReason.EVENT);
		BlockPos at = helper.absolutePos(new BlockPos(0, 40, 0));
		HydraBoss.Skill brood = queen.skills().stream().filter(s -> s.name().equals("brood")).findFirst().orElseThrow();
		List<BlockPos> slab = BlockPos.betweenClosedStream(at.offset(-9, -1, -9), at.offset(9, -1, 9)).map(BlockPos::immutable).toList();
		List<CaveMob> children = new ArrayList<>();
		ChunkPos from = ChunkPos.containing(at.offset(-9, 0, -9)), to = ChunkPos.containing(at.offset(9, 0, 9));
		ChunkPos.rangeClosed(from, to).forEach(c -> level.setChunkForced(c.x(), c.z(), true));
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(ChunkPos.rangeClosed(from, to).allMatch(c -> level.isPositionEntityTicking(c.getWorldPosition())), "chunk belum aktif"))
				.thenExecute(() -> {
					slab.forEach(p -> level.setBlock(p, Blocks.STONE.defaultBlockState(), 2));
					queen.snapTo(at.getX(), at.getY(), at.getZ());
					level.addFreshEntity(queen);
					queen.start(brood);
				})
				.thenExecuteAfter(75, () -> {
					helper.assertTrue(queen.children().size() == 3, "baru menetas " + queen.children().size());
					children.addAll(queen.children());
					float before = queen.getHealth();
					queen.hurtOrSimulate(queen.damageSources().generic(), queen.getMaxHealth() * 0.06f);
					helper.assertTrue(before - queen.getHealth() > queen.getMaxHealth() * 0.08, "perutnya bukan titik lemah: " + (before - queen.getHealth()));
				})
				.thenExecuteAfter(3, () -> {
					helper.assertTrue(queen.skill() != null && queen.skill().name().equals("stagger"), "tidak terhuyung");
					queen.kill(helper.getLevel());
				})
				.thenExecuteAfter(90, () -> {
					helper.assertTrue(queen.isRemoved() && children.stream().noneMatch(CaveMob::isAlive), "anaknya masih hidup");
					slab.forEach(p -> level.setBlock(p, Blocks.AIR.defaultBlockState(), 2));
					ChunkPos.rangeClosed(from, to).forEach(c -> level.setChunkForced(c.x(), c.z(), false));
				})
				.thenSucceed();
	}

	/** Taman jamur memulihkan Ratu Spora; kalau semuanya dicabut ia terhuyung. */
	@GameTest(environment = Cases.BATCH + "hydra_garden", maxTicks = 6000)
	public void gardenFeedsTheQueen(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		SporeQueen queen = ModMonsters.SPORE_QUEEN.create(level, net.minecraft.world.entity.EntitySpawnReason.EVENT);
		BlockPos at = helper.absolutePos(new BlockPos(0, 40, 0));
		ChunkPos from = ChunkPos.containing(at.offset(-9, 0, -9)), to = ChunkPos.containing(at.offset(9, 0, 9));
		ChunkPos.rangeClosed(from, to).forEach(c -> level.setChunkForced(c.x(), c.z(), true));
		float[] before = new float[1];
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(ChunkPos.rangeClosed(from, to).allMatch(c -> level.isPositionEntityTicking(c.getWorldPosition())), "chunk belum aktif"))
				.thenExecute(() -> {
					queen.setNoGravity(true);
					queen.snapTo(at.getX(), at.getY(), at.getZ());
					queen.setHealth(queen.getMaxHealth() * 0.7f);
					level.addFreshEntity(queen);
					queen.start(queen.skills().stream().filter(s -> s.name().equals("garden")).findFirst().orElseThrow());
					before[0] = queen.getHealth();
				})
				.thenExecuteAfter(70, () -> {
					helper.assertTrue(queen.pods().size() == 4, "jamurnya " + queen.pods().size());
					helper.assertTrue(queen.getHealth() > before[0], "nyawanya tidak pulih");
					List.copyOf(queen.pods()).forEach(pod -> pod.kill(helper.getLevel()));
				})
				.thenExecuteAfter(3, () -> {
					helper.assertTrue(queen.skill() != null && queen.skill().name().equals("stagger"), "tidak terhuyung");
					queen.discard();
					ChunkPos.rangeClosed(from, to).forEach(c -> level.setChunkForced(c.x(), c.z(), false));
				})
				.thenSucceed();
	}

	/** Kepala kedua tumbuh di fase dua, berbagi nyawa dengan yang pertama, dan rebah bersamanya. */
	@GameTest(environment = Cases.BATCH + "hydra_twin", maxTicks = 400)
	public void secondHeadSharesOneLife(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos at = helper.absolutePos(new BlockPos(0, 40, 0));
		List<ChunkPos> chunks = ChunkPos.rangeClosed(ChunkPos.containing(at), 2).toList();
		chunks.forEach(c -> level.setChunkForced(c.x(), c.z(), true));
		HydraHead head = ModMonsters.HYDRA_HEAD.create(level, net.minecraft.world.entity.EntitySpawnReason.EVENT);
		head.setNoGravity(true);
		head.snapTo(at.getX(), at.getY(), at.getZ(), 0, 0);
		level.addFreshEntity(head);
		float[] before = new float[1];
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(chunks.stream().allMatch(c -> level.isPositionEntityTicking(c.getWorldPosition())), "chunk belum aktif"))
				.thenExecute(() -> head.hurtOrSimulate(head.damageSources().generic(), head.getMaxHealth() * 0.55f))
				.thenExecuteAfter(100, () -> {
					helper.assertTrue(head.twin() != null && head.twin().isAlive(), "kepala kedua tidak tumbuh");
					before[0] = head.getHealth();
					head.twin().hurtOrSimulate(head.damageSources().generic(), 50);
					helper.assertTrue(head.getHealth() < before[0] && head.twin().getHealth() == head.twin().getMaxHealth(), "nyawanya tidak berbagi");
					head.kill(helper.getLevel());
				})
				.thenExecuteAfter(70, () -> {
					helper.assertTrue(head.isRemoved() && head.twin().isRemoved(), "kepala kedua tidak ikut rebah");
					chunks.forEach(c -> level.setChunkForced(c.x(), c.z(), false));
				})
				.thenSucceed();
	}

	/** Tatapan Bayangan Tanpa Wajah hanya melukai yang menatapnya, dan sesudahnya ia terbuka. */
	@GameTest(environment = Cases.BATCH + "hydra_gaze", maxTicks = 200)
	public void gazeSparesWhoLooksAway(GameTestHelper helper) {
		BlockPos at = helper.absolutePos(new BlockPos(0, 40, 0));
		FacelessShade shade = shade(helper, at);
		List<Player> players = new ArrayList<>();
		for (float yaw : new float[] {180, 0}) {
			Player p = helper.makeMockPlayer(GameType.SURVIVAL);
			p.setNoGravity(true);
			p.snapTo(at.getX(), at.getY(), at.getZ() + 8, yaw, 0);
			helper.getLevel().addFreshEntity(p);
			players.add(p);
		}
		act(shade, "gaze");
		helper.startSequence()
				.thenExecuteAfter(60, () -> {
					helper.assertTrue(players.get(0).getHealth() < 20, "yang menatap tidak terluka");
					helper.assertTrue(players.get(1).getHealth() == 20, "yang berpaling ikut terluka");
				})
				.thenExecuteAfter(15, () -> {
					shade.hurtOrSimulate(shade.damageSources().generic(), 50);
					helper.assertTrue(shade.getMaxHealth() - shade.getHealth() > 60, "tidak padam: " + (shade.getMaxHealth() - shade.getHealth()));
					shade.discard();
					players.forEach(Entity::discard);
				})
				.thenSucceed();
	}

	/** Gema pecah sekali pukul, dan memukul yang asli membubarkan semuanya. */
	@GameTest(environment = Cases.BATCH + "hydra_mirror", maxTicks = 200)
	public void strikingTheTrueShadeScattersItsEchoes(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos at = helper.absolutePos(new BlockPos(0, 40, 0));
		// Ia berpindah ke lingkaran di sekitar sasarannya, jadi chunk sekelilingnya harus aktif juga
		List<ChunkPos> chunks = ChunkPos.rangeClosed(ChunkPos.containing(at), 1).toList();
		chunks.forEach(c -> level.setChunkForced(c.x(), c.z(), true));
		FacelessShade shade = shade(helper, at);
		List<FacelessShade> echoes = new ArrayList<>();
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(chunks.stream().allMatch(c -> level.isPositionEntityTicking(c.getWorldPosition())), "chunk belum aktif"))
				.thenExecute(() -> act(shade, "mirror"))
				.thenExecuteAfter(16, () -> {
					echoes.addAll(shade.echoes());
					helper.assertTrue(echoes.size() == 4, "gema: " + echoes.size());
					echoes.get(0).hurtOrSimulate(shade.damageSources().generic(), 1);
					helper.assertTrue(echoes.get(0).isRemoved() && !echoes.get(1).isRemoved(), "gema tidak pecah satu per satu");
					shade.hurtOrSimulate(shade.damageSources().generic(), 200);
				})
				.thenExecuteAfter(4, () -> {
					helper.assertTrue(echoes.stream().allMatch(Entity::isRemoved), "gemanya masih ada");
					helper.assertTrue(shade.skill() != null && shade.skill().name().equals("stagger"), "tidak terhuyung");
					shade.discard();
					chunks.forEach(c -> level.setChunkForced(c.x(), c.z(), false));
				})
				.thenSucceed();
	}

	private static FacelessShade shade(GameTestHelper helper, BlockPos at) {
		FacelessShade shade = ModMonsters.FACELESS_SHADE.create(helper.getLevel(), net.minecraft.world.entity.EntitySpawnReason.EVENT);
		shade.setNoGravity(true);
		shade.snapTo(at.getX(), at.getY(), at.getZ(), 0, 0);
		helper.getLevel().addFreshEntity(shade);
		return shade;
	}

	private static void act(HydraBoss boss, String name) {
		boss.start(boss.skills().stream().filter(s -> s.name().equals(name)).findFirst().orElseThrow());
	}

	/** Pengawal Raja Bara ikut padam bersamanya, dan ia terbuka saat mendingin sesudah tanurnya meledak. */
	@GameTest(environment = Cases.BATCH + "hydra_ember", maxTicks = 300)
	public void kingCoolsAndHisCourtFalls(GameTestHelper helper) {
		BlockPos at = helper.absolutePos(new BlockPos(0, 40, 0));
		EmberKing king = ModMonsters.EMBER_KING.create(helper.getLevel(), net.minecraft.world.entity.EntitySpawnReason.EVENT);
		king.setNoGravity(true);
		king.snapTo(at.getX(), at.getY(), at.getZ());
		helper.getLevel().addFreshEntity(king);
		act(king, "court");
		helper.startSequence()
				.thenExecuteAfter(24, () -> {
					helper.assertTrue(king.hounds().size() == 3, "pengawal: " + king.hounds().size());
					act(king, "kiln");
				})
				.thenExecuteAfter(80, () -> {
					king.hurtOrSimulate(king.damageSources().generic(), 50);
					helper.assertTrue(king.getMaxHealth() - king.getHealth() > 60, "tidak mendingin: " + (king.getMaxHealth() - king.getHealth()));
					king.kill(helper.getLevel());
				})
				.thenExecuteAfter(70, () -> helper.assertTrue(king.isRemoved() && king.hounds().stream().noneMatch(Entity::isAlive), "pengawalnya masih hidup"))
				.thenSucceed();
	}

	/** Penunggang Badai tidak bisa dipukul selama terbang melintas, dan terbuka lebar setelah badainya habis. */
	@GameTest(environment = Cases.BATCH + "hydra_storm", maxTicks = 200)
	public void riderTiresAfterTheStorm(GameTestHelper helper) {
		BlockPos at = helper.absolutePos(new BlockPos(0, 40, 0));
		List<HydraBoss> riders = new ArrayList<>();
		for (String name : List.of("strafe", "tempest")) {
			HydraBoss rider = ModMonsters.STORM_RIDER.create(helper.getLevel(), net.minecraft.world.entity.EntitySpawnReason.EVENT);
			rider.setNoGravity(true);
			rider.snapTo(at.getX(), at.getY(), at.getZ());
			helper.getLevel().addFreshEntity(rider);
			rider.start(rider.skills().stream().filter(s -> s.name().equals(name)).findFirst().orElseThrow());
			riders.add(rider);
		}
		HydraBoss flying = riders.get(0), calling = riders.get(1);
		helper.startSequence()
				.thenExecuteAfter(40, () -> {
					flying.hurtOrSimulate(flying.damageSources().generic(), 50);
					helper.assertTrue(flying.getHealth() == flying.getMaxHealth(), "terpukul saat terbang");
				})
				.thenExecuteAfter(85, () -> {
					calling.hurtOrSimulate(calling.damageSources().generic(), 50);
					helper.assertTrue(calling.getMaxHealth() - calling.getHealth() > 60, "tidak kelelahan: " + (calling.getMaxHealth() - calling.getHealth()));
					riders.forEach(Entity::discard);
				})
				.thenSucceed();
	}

	/** Memukul Ksatria Beku saat kuda-kudanya terpasang tidak melukainya dan memicu balasan; sesudah kuda-kuda ia terbuka. */
	@GameTest(environment = Cases.BATCH + "hydra_counter", maxTicks = 400)
	public void knightCounters(GameTestHelper helper) {
		BlockPos at = helper.absolutePos(new BlockPos(0, 40, 0));
		List<HydraBoss> knights = new ArrayList<>();
		for (int i = 0; i < 2; i++) {
			HydraBoss knight = ModMonsters.FROST_KNIGHT.create(helper.getLevel(), net.minecraft.world.entity.EntitySpawnReason.EVENT);
			knight.setNoGravity(true);
			knight.snapTo(at.getX(), at.getY(), at.getZ());
			helper.getLevel().addFreshEntity(knight);
			knights.add(knight);
		}
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.snapTo(at.getX() + 3, at.getY(), at.getZ());
		HydraBoss hasty = knights.get(0), patient = knights.get(1);
		knights.forEach(k -> k.start(k.skills().stream().filter(s -> s.name().equals("counter")).findFirst().orElseThrow()));
		helper.startSequence()
				.thenExecuteAfter(20, () -> {
					hasty.hurtOrSimulate(hasty.damageSources().playerAttack(player), 50);
					helper.assertTrue(hasty.getHealth() == hasty.getMaxHealth(), "tidak menangkis");
					helper.assertTrue(hasty.skill() != null && hasty.skill().name().equals("riposte"), "tidak membalas");
				})
				.thenExecuteAfter(35, () -> {
					patient.hurtOrSimulate(patient.damageSources().generic(), 50);
					helper.assertTrue(patient.getMaxHealth() - patient.getHealth() > 60, "tidak terbuka: " + (patient.getMaxHealth() - patient.getHealth()));
					knights.forEach(Entity::discard);
				})
				.thenSucceed();
	}

	/** Setengah nyawa: meraung, kebal selama itu, lalu jurus fase dua ikut dipakai. */
	@GameTest(environment = Cases.BATCH + "hydra_boss_phase", maxTicks = 200)
	public void bossesRageAtHalf(GameTestHelper helper) {
		List<HydraBoss> all = new ArrayList<>();
		BlockPos at = helper.absolutePos(new BlockPos(0, 40, 0));
		ModMonsters.BOSSES.values().forEach(type -> {
			HydraBoss boss = type.create(helper.getLevel(), net.minecraft.world.entity.EntitySpawnReason.EVENT);
			boss.setNoGravity(true);
			boss.snapTo(at.getX(), at.getY(), at.getZ()); // bertumpuk, karena hanya chunk ini yang pasti aktif
			helper.getLevel().addFreshEntity(boss);
			boss.setHealth(boss.getMaxHealth() * 0.45f);
			all.add(boss);
		});
		helper.runAfterDelay(5, () -> all.forEach(b -> {
			helper.assertTrue(b.phase() == 2 && b.skill() != null && b.skill().name().equals("roar"), b.getType() + " tidak meraung di setengah nyawa");
			float before = b.getHealth();
			b.hurtOrSimulate(b.damageSources().generic(), 50);
			helper.assertTrue(b.getHealth() == before, b.getType() + " terluka saat meraung");
		}));
		helper.runAfterDelay(60, () -> {
			all.forEach(b -> {
				float before = b.getHealth();
				b.hurtOrSimulate(b.damageSources().generic(), 50);
				helper.assertTrue(b.getHealth() < before, b.getType() + " masih kebal sesudah meraung");
				b.discard();
			});
			helper.succeed();
		});
	}

	/** Arena bos lega dan rata, lubangnya tertutup rapat, dan yang tumbang bangkit di luar arena. */
	@GameTest(environment = Cases.BATCH + "hydra_arena", maxTicks = 1200)
	public void arenasAreReady(GameTestHelper helper) {
		for (int i = 0; i < 30; i++) {
			int floor = Math.min(i % 10 * 10 + 9, HydraFloors.LAIR - 1);
			HydraShape shape = HydraShape.of(i / 10 * 977 + 3, floor);
			String where = "lantai " + (floor + 1) + " denah " + i / 10;
			int cx = shape.exit.getX(), cz = shape.exit.getZ(), r = (int) (shape.arena * 0.65), closed = 0, all = 0;
			helper.assertTrue(shape.arena > 24, where + " arenanya hanya " + shape.arena);
			BlockState[] blocks = null;
			Map<Long, BlockState[]> chunks = new HashMap<>();
			for (int x = cx - r; x <= cx + r; x++) {
				for (int z = cz - r; z <= cz + r; z++) {
					int bx = Math.floorDiv(x, 16) * 16, bz = Math.floorDiv(z, 16) * 16;
					blocks = chunks.computeIfAbsent(key(bx, bz), k -> new HydraGenerator.Painter(shape, bx, bz).paint());
					HydraShape.Column c = shape.area(x, z, x, z).column(x, z);
					if (Math.hypot(x - cx, z - cz) < r && !c.hole) {
						all++;
						for (int y = c.floor; c.floor > 0 && y < c.floor + 6; y++) {
							if (blocks[y << 8 | (z & 15) << 4 | x & 15].isSolid()) {
								closed++;
								break;
							}
						}
						closed += c.floor <= 0 ? 1 : 0;
					}
				}
			}
			helper.assertTrue(closed < all * 0.06, where + " arenanya terhalang " + closed + " dari " + all);
			Set<Long> covered = new HashSet<>();
			HydraGuards.lid(shape, floor, (p, state) -> covered.add(key(p.getX() - HydraFloors.centerX(floor), p.getZ())));
			for (int x = cx - 12; x <= cx + 12; x++) {
				for (int z = cz - 12; z <= cz + 12; z++) {
					helper.assertTrue(!shape.area(x, z, x, z).column(x, z).hole || covered.contains(key(x, z)), where + " lubangnya bocor di " + x + " " + z);
				}
			}
			BlockPos mouth = HydraGuards.mouth(shape);
			helper.assertTrue(mouth.getY() > 0 && Math.hypot(mouth.getX() - cx, mouth.getZ() - cz) > shape.arena, where + " titik bangkitnya di dalam arena");
		}
		helper.succeed();
	}

	/** Arena gurita terendam dari dasar sampai langit-langit, dan lautnya berhenti tepat di selaput gerbangnya. */
	@GameTest(environment = Cases.BATCH + "hydra_sea", maxTicks = 1200)
	public void krakenLivesInTheSea(GameTestHelper helper) {
		for (int seed = 0; seed < 6; seed++) {
			HydraShape shape = HydraShape.of(seed * 977 + 3, 39);
			int x = shape.exit.getX() + 9, z = shape.exit.getZ(), deep = shape.area(x, z, x, z).column(x, z).floor, tall = 0;
			while (shape.isSea(x, deep + tall, z)) {
				tall++;
			}
			helper.assertTrue(tall > 35, "laut denah " + seed + " hanya setinggi " + tall);
			for (HydraShape.Gate g : shape.gates()) {
				String where = "denah " + seed + " " + g;
				helper.assertTrue(g.at().getY() - deep >= 10, where + " hanya " + (g.at().getY() - deep) + " blok di atas dasar laut");
				Map<Long, BlockState[]> chunks = new HashMap<>();
				for (int up = 0; up < 7; up++) {
					helper.assertTrue(block(shape, chunks, g.place(0, up, -1)).is(ModBlocks.TIDE_VEIL), where + " tanpa selaput");
					helper.assertTrue(block(shape, chunks, g.place(0, up, -2)).is(Blocks.WATER), where + " kering di balik selaputnya");
					helper.assertTrue(block(shape, chunks, g.place(0, up, 1)).isAir(), where + " basah di luar selaputnya");
				}
			}
		}
		helper.succeed();
	}

	/** Penunjuk arah di peta selalu menemukan jalan dari titik masuk ke tujuan, di setiap lantai. */
	@GameTest(environment = Cases.BATCH + "hydra_map", maxTicks = 6000)
	public void mapsShowTheWay(GameTestHelper helper) {
		List<String> bad = IntStream.range(0, HydraFloors.COUNT * 2).parallel().mapToObj(i -> {
			HydraShape shape = HydraShape.of(i / HydraFloors.COUNT * 7717L + 5, i % HydraFloors.COUNT);
			MapGrid grid = MapGrid.of(shape);
			BlockPos goal = shape.exit == null ? BlockPos.ZERO : shape.exit;
			int[] far = grid.distances(goal.getX(), goal.getZ());
			int at = grid.nearest(shape.start.getX(), shape.start.getZ());
			if (at < 0 || far[at] < 0) {
				return "lantai " + (shape.floor + 1) + " buntu di peta";
			}
			int length = far[at];
			for (int step = 0; far[at] > 0; step++) {
				at = grid.next(far, at);
				if (step > 5000) {
					return "lantai " + (shape.floor + 1) + " berputar-putar";
				}
			}
			return length * grid.cell / 10 > shape.route().size() * 6 ? "lantai " + (shape.floor + 1) + " jalannya " + length * grid.cell / 10 + " blok" : null;
		}).filter(Objects::nonNull).toList();
		helper.assertTrue(bad.isEmpty(), bad.size() + " peta salah: " + bad);
		helper.succeed();
	}

	/** Tanpa gambar bagian menyala, GeckoLib menggambar seluruh badannya hitam pekat. */
	@GameTest(maxTicks = 100)
	public void everyMonsterHasItsGlow(GameTestHelper helper) {
		List<String> missing = Stream.concat(Stream.of("hydra"), Stream.concat(ModMonsters.ALL.keySet().stream(), ModMonsters.BOSSES.keySet().stream()))
				.filter(name -> getClass().getResource("/assets/mineadd/textures/entity/" + name + "_glowmask.png") == null).toList();
		helper.assertTrue(missing.isEmpty(), "tanpa gambar menyala: " + missing);
		helper.succeed();
	}

	/** Gerbang bos: tertutup rapat selama pintunya turun, dan bisa dilewati dari lorong sampai ke arena begitu terbuka. */
	@GameTest(environment = Cases.BATCH + "hydra_gates", maxTicks = 6000)
	public void gatesLeadToTheBoss(GameTestHelper helper) {
		List<String> bad = IntStream.range(0, 33).parallel().mapToObj(i -> gate(i / 11 * 977 + 3, i % 11 == 10 ? HydraFloors.LAIR : Math.min(i % 11 * 10 + 9, HydraFloors.LAIR - 1))).filter(s -> s != null).toList();
		helper.assertTrue(bad.isEmpty(), bad.size() + " gerbang rusak: " + bad);
		helper.succeed();
	}

	private static String gate(long seed, int floor) {
		HydraShape shape = HydraShape.of(seed, floor);
		boolean lair = floor == HydraFloors.LAIR;
		if (shape.gates().stream().filter(g -> g != null && g.main()).count() != 1 || shape.gates().stream().anyMatch(Objects::isNull)) {
			return "lantai " + (floor + 1) + " gerbangnya " + shape.gates();
		}
		Map<Long, BlockState[]> chunks = new HashMap<>();
		for (HydraShape.Gate g : shape.gates()) {
			String where = "lantai " + (floor + 1) + " denah " + seed + " " + g;
			BlockPos from = g.place(0, 0, 7);
			Set<BlockPos> open = flood(shape, chunks, from, g, true), closed = flood(shape, chunks, from, g, false);
			if (open.stream().noneMatch(p -> Math.hypot(p.getX() - (lair ? 0 : shape.exit.getX()), p.getZ() - (lair ? 0 : shape.exit.getZ())) < (lair ? HydraCavern.RIDGE + 8 : shape.arena * 0.8))) {
				return where + " tidak sampai ke arena, " + open.size() + " langkah";
			}
			if (open.stream().noneMatch(p -> away(g, p) > 0 && p.distSqr(g.at()) > 14 * 14)) {
				return where + " terputus dari lorongnya, " + open.size() + " langkah";
			}
			if (!lair && closed.stream().anyMatch(p -> away(g, p) < 0)) {
				return where + " bocor walau pintunya tertutup";
			}
		}
		return null;
	}

	private static int away(HydraShape.Gate g, BlockPos p) {
		return (g.alongX() ? p.getX() - g.at().getX() : p.getZ() - g.at().getZ()) * g.out();
	}

	/** Semua tempat berpijak yang bisa didatangi di sekitar gerbang: naik satu blok, turun sampai tiga. */
	private static Set<BlockPos> flood(HydraShape shape, Map<Long, BlockState[]> chunks, BlockPos from, HydraShape.Gate g, boolean doors) {
		Set<BlockPos> seen = new HashSet<>(List.of(from));
		ArrayDeque<BlockPos> queue = new ArrayDeque<>(seen);
		while (!queue.isEmpty()) {
			BlockPos at = queue.poll();
			for (int[] side : SIDES) {
				for (int up = 1; up >= -3; up--) {
					BlockPos to = at.offset(side[0], up, side[1]);
					if (free(shape, chunks, to, doors) && free(shape, chunks, to.above(), doors)) {
						if (free(shape, chunks, to.below(), doors)) {
							continue;
						}
						if ((up < 1 || free(shape, chunks, at.above(2), doors)) && to.distSqr(g.at()) < 48 * 48 && seen.add(to)) {
							queue.add(to);
						}
						break;
					}
				}
			}
		}
		return seen;
	}

	private static BlockState block(HydraShape shape, Map<Long, BlockState[]> chunks, BlockPos p) {
		int bx = Math.floorDiv(p.getX(), 16) * 16, bz = Math.floorDiv(p.getZ(), 16) * 16;
		return chunks.computeIfAbsent(key(bx, bz), k -> new HydraGenerator.Painter(shape, bx, bz).paint())[p.getY() << 8 | (p.getZ() & 15) << 4 | p.getX() & 15];
	}

	private static boolean free(HydraShape shape, Map<Long, BlockState[]> chunks, BlockPos p, boolean doors) {
		BlockState state = block(shape, chunks, p);
		return !state.isSolid() || doors && (state.is(ModBlocks.BOSS_DOOR) || state.is(ModBlocks.BOSS_DOOR_EYE));
	}

	/** Tidak ada celah ke kehampaan: di keliling tiap lantai, juga di dasar dan atapnya, semuanya batu utuh. */
	@GameTest(environment = Cases.BATCH + "hydra_shell", maxTicks = 6000)
	public void noFloorLeaksIntoTheVoid(GameTestHelper helper) {
		List<String> bad = IntStream.range(0, HydraFloors.COUNT * 2).parallel().mapToObj(i -> {
			HydraShape shape = HydraShape.of(i / HydraFloors.COUNT * 7717L + 5, i % HydraFloors.COUNT);
			int edge = shape.size / 2 + 16;
			for (int a = -edge; a <= edge; a += 64) {
				int b = Math.min(edge, a + 63);
				for (int s = -1; s <= 1; s += 2) {
					HydraShape.Area sideX = shape.area(s * edge, a, s * edge, b), sideZ = shape.area(a, s * edge, b, s * edge);
					for (int k = a; k <= b; k++) {
						if (isOpen(sideX.column(s * edge, k)) || isOpen(sideZ.column(k, s * edge))) {
							return "lantai " + (shape.floor + 1) + " bocor di tepi " + k;
						}
					}
				}
			}
			for (BlockPos p : shape.route()) {
				HydraShape.Column c = shape.area(p.getX(), p.getZ(), p.getX(), p.getZ()).column(p.getX(), p.getZ());
				if (IntStream.range(0, 6).anyMatch(c::isOpen) || IntStream.range(HydraShape.HEIGHT - 4, HydraShape.HEIGHT).anyMatch(c::isOpen)) {
					return "lantai " + (shape.floor + 1) + " bocor di dasar atau atap, " + p;
				}
			}
			return null;
		}).filter(s -> s != null).toList();
		helper.assertTrue(bad.isEmpty(), bad.size() + " lantai bocor: " + bad);
		helper.succeed();
	}

	private static boolean isOpen(HydraShape.Column c) {
		return IntStream.range(0, HydraShape.HEIGHT).anyMatch(c::isOpen);
	}

	private static String walk(long seed, int floor) {
		HydraShape shape = HydraShape.of(seed, floor);
		List<BlockPos> route = shape.route();
		Set<Long> corridor = new HashSet<>();
		for (BlockPos p : route) {
			for (int x = -9; x <= 9; x++) {
				for (int z = -9; z <= 9; z++) {
					corridor.add(key(p.getX() + x, p.getZ() + z));
				}
			}
		}
		Map<Long, HydraShape.Column> seen = new HashMap<>();
		ArrayDeque<int[]> queue = new ArrayDeque<>();
		BlockPos start = HydraGenerator.arrival(shape), end = shape.exit == null ? BlockPos.ZERO : shape.exit;
		if (start.getY() < 0) {
			return seed + "/" + (floor + 1) + " titik masuk di dalam batu";
		}
		queue.add(new int[] {start.getX(), start.getZ()});
		seen.put(key(start.getX(), start.getZ()), column(shape, start.getX(), start.getZ()));
		int near = 9999;
		while (!queue.isEmpty()) {
			int[] at = queue.poll();
			near = Math.min(near, (int) Math.hypot(at[0] - end.getX(), at[1] - end.getZ()));
			if (near <= 8) {
				return null;
			}
			HydraShape.Column from = seen.get(key(at[0], at[1]));
			for (int[] d : SIDES) {
				int x = at[0] + d[0], z = at[1] + d[1];
				if (!corridor.contains(key(x, z)) || seen.containsKey(key(x, z))) {
					continue;
				}
				HydraShape.Column to = column(shape, x, z);
				if (to.floor > 0 && !to.hole && to.floor <= from.floor + 1 && to.floor >= from.floor - 3 && to.isOpen(Math.max(to.floor, from.floor) + 1)
						&& (to.floor <= from.floor || from.isOpen(from.floor + 2))) {
					seen.put(key(x, z), to);
					queue.add(new int[] {x, z});
				}
			}
		}
		return seed + "/" + (floor + 1) + " berhenti " + near + " blok dari lubang";
	}

	/** Potongan yang bersebelahan harus bersambung, cairan tidak boleh bocor, dan jalan masuknya tidak tertutup hiasan. */
	@GameTest(environment = Cases.BATCH + "hydra_paint", maxTicks = 6000)
	public void chunksFitTogether(GameTestHelper helper) {
		long started = System.nanoTime();
		// Lantai berkolam diperiksa di lebih banyak tempat, karena hanya di sana bisa bocor
		int[] pools = {11, 14, 17, 19, 30, 32, 34, 35, 37, 39, 70, 72, 74, 75, 77, 79};
		List<String> bad = IntStream.range(0, 40 + pools.length * 8).parallel().mapToObj(i -> {
			if (i >= 40) {
				HydraShape shape = HydraShape.of(99 + i, pools[i % pools.length]);
				BlockPos at = shape.route().get(shape.route().size() * (i / pools.length) / 12);
				return check(shape, Math.floorDiv(at.getX(), 16) - 2, Math.floorDiv(at.getZ(), 16) - 2);
			}
			int floor = i == 39 ? HydraFloors.LAIR : i * 5 / 2;
			HydraShape shape = HydraShape.of(99, floor);
			List<BlockPos> route = shape.route();
			BlockPos mid = i % 2 == 0 ? shape.start : route.get(route.size() / 2);
			return check(shape, Math.floorDiv(mid.getX(), 16) - 2, Math.floorDiv(mid.getZ(), 16) - 2);
		}).filter(s -> s != null).toList();
		helper.assertTrue(bad.isEmpty(), String.join("; ", bad));
		// Parit di arena bos tidak boleh bocor, dan tiap sarang benar-benar ada isinya
		bad = IntStream.range(0, 40).parallel().mapToObj(i -> {
			HydraShape shape = HydraShape.of(i / 10 * 31 + 7, Math.min(i % 10 * 10 + 9, HydraFloors.LAIR - 1));
			int[] ends = {-3, 0, 3};
			for (int ox : ends) {
				for (int oz : ends) {
					String leak = check(shape, Math.floorDiv(shape.exit.getX(), 16) + ox - 2, Math.floorDiv(shape.exit.getZ(), 16) + oz - 2);
					if (leak != null) {
						return leak;
					}
				}
			}
			return shape.den.size() < 60 ? "sarang lantai " + (shape.floor + 1) + " kosong" : null;
		}).filter(s -> s != null).toList();
		helper.assertTrue(bad.isEmpty(), String.join("; ", bad));
		Mineadd.LOG.info("[hydra] {} potongan dalam {} ms", (40 + pools.length * 8) * 25, (System.nanoTime() - started) / 1_000_000);
		helper.succeed();
	}

	private static String check(HydraShape shape, int cx, int cz) {
		int n = 5;
		BlockState[][] parts = new BlockState[n * n][];
		for (int i = 0; i < n * n; i++) {
			parts[i] = new HydraGenerator.Painter(shape, (cx + i % n) * 16, (cz + i / n) * 16).paint();
		}
		for (int y = 0; y < HydraShape.HEIGHT; y++) {
			for (int z = 0; z < n * 16; z++) {
				for (int x = 0; x < n * 16; x++) {
					BlockState s = at(parts, n, x, y, z);
					if (y > 0 && !s.getFluidState().isEmpty()) {
						for (int[] d : new int[][] {{1, 0, 0}, {-1, 0, 0}, {0, 0, 1}, {0, 0, -1}, {0, -1, 0}}) {
							int ax = x + d[0], az = z + d[2];
							if (ax >= 0 && az >= 0 && ax < n * 16 && az < n * 16 && at(parts, n, ax, y + d[1], az).isAir()) {
								return "lantai " + (shape.floor + 1) + " bocor di " + (cx * 16 + x) + " " + y + " " + (cz * 16 + z);
							}
						}
					}
				}
			}
		}
		BlockPos start = HydraGenerator.arrival(shape);
		int x = start.getX() - cx * 16, z = start.getZ() - cz * 16;
		if (x >= 0 && z >= 0 && x < n * 16 && z < n * 16) {
			for (int y = 0; y < 2; y++) {
				if (!at(parts, n, x, start.getY() + y, z).isAir()) {
					return "lantai " + (shape.floor + 1) + " titik masuk tertutup";
				}
			}
			if (at(parts, n, x, start.getY() - 1, z).is(Blocks.AIR)) {
				return "lantai " + (shape.floor + 1) + " titik masuk melayang";
			}
		}
		return null;
	}

	/** Mitril hanya di dinding lantai dalam yang bermonster, terjangkau, sangat jarang, dan batunya sama dengan dinding zonanya. */
	@GameTest(environment = Cases.BATCH + "hydra_mythril", maxTicks = 6000)
	public void mythrilIsRareAndDeep(GameTestHelper helper) {
		int[] floors = {5, 25, 29, 30, 34, 45, 55, 65, 75, 85, 95, HydraFloors.LAIR};
		int span = 24; // 24x24 potongan di tengah lantai
		AtomicLong all = new AtomicLong();
		List<String> report = IntStream.of(floors).mapToObj(floor -> {
			HydraShape shape = HydraShape.of(4242, floor);
			int half = Math.min(span / 2, shape.size / 32);
			long ore = IntStream.range(0, 4 * half * half).parallel().mapToLong(i -> {
				int x0 = (i % (2 * half) - half) * 16, z0 = (i / (2 * half) - half) * 16;
				BlockState[] out = new HydraGenerator.Painter(shape, x0, z0).paint();
				long count = 0;
				for (BlockState s : out) {
					if (s.is(Metals.MYTHRIL_ORE)) {
						helper.assertTrue(s == MythrilOreBlock.in(HydraFloors.zone(floor).rock), "batu mitril di lantai " + (floor + 1));
						count++;
					}
				}
				return count;
			}).sum();
			boolean allowed = floor >= HydraGenerator.MYTHRIL_FROM && !HydraFloors.isSafe(floor) && floor != HydraFloors.LAIR;
			all.addAndGet(ore);
			double each = ore / (4.0 * half * half);
			Mineadd.LOG.info("[hydra] mitril lantai {}: {} blok di {} potongan = {} per potongan", floor + 1, ore, 4 * half * half, Math.round(each * 1000) / 1000.0);
			return allowed ? each > 0.08 ? "lantai " + (floor + 1) + ": " + each : null : ore > 0 ? "ada mitril di lantai " + (floor + 1) : null;
		}).filter(s2 -> s2 != null).toList();
		helper.assertTrue(report.isEmpty() && all.get() > 20, all + " blok, " + report);
		helper.succeed();
	}

	private static BlockState at(BlockState[][] parts, int n, int x, int y, int z) {
		return parts[z / 16 * n + x / 16][y << 8 | (z & 15) << 4 | x & 15];
	}

	/** Lantai atas kecil lalu membesar, dan kemajuan pemain tidak hilang saat world ditutup. */
	@GameTest(maxTicks = 100)
	public void floorsGrowAndProgressIsKept(GameTestHelper helper) {
		helper.assertTrue(HydraFloors.size(0) == 240 && HydraFloors.size(98) == 1500 && HydraFloors.size(99) == 3000, "ukuran lantai pertama, 99, dan 100");
		int last = 0;
		for (int i = 0; i < HydraFloors.COUNT; i++) {
			helper.assertTrue(HydraFloors.floorAt(HydraFloors.centerX(i) - HydraFloors.size(i) / 2) == i && HydraFloors.floorAt(HydraFloors.centerX(i) + HydraFloors.size(i) / 2) == i, "letak lantai " + (i + 1));
			if (!HydraFloors.isSafe(i)) {
				helper.assertTrue(HydraFloors.size(i) > last, "lantai " + (i + 1) + " tidak lebih luas dari sebelumnya");
				last = HydraFloors.size(i);
			}
		}
		CompoundTag visit = new CompoundTag(), all = new CompoundTag();
		visit.putString("level", "minecraft:overworld");
		visit.putInt("checkpoint", 34);
		all.put("00000000-0000-0000-0000-000000000001", visit);
		CompoundTag again = HydraRun.load(all).save(new CompoundTag());
		helper.assertTrue(again.getCompoundOrEmpty("00000000-0000-0000-0000-000000000001").getIntOr("checkpoint", 0) == 34, "lantai mulai hilang: " + again);
		helper.succeed();
	}

	private static HydraShape.Column column(HydraShape shape, int x, int z) {
		return shape.area(x, z, x, z).column(x, z);
	}

	private static long key(int x, int z) {
		return (long) x << 32 | z & 0xFFFFFFFFL;
	}
}
