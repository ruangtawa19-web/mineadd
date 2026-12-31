package com.mineadd.magic.fuse;

import com.mineadd.Mineadd;
import com.mineadd.magic.art.Rank;
import com.mineadd.registry.ModMonsters;
import com.mineadd.test.Cases;
import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.cubemob.Slime;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

/** Mob yang memakai sihir: daftarnya, ancang-ancangnya, siapa yang kena, dan anomali. */
public class MobMagicTests {
	private static final float LIFE = 100_000;

	private static GameTestSequence ready(GameTestHelper helper, BlockPos feet) {
		return helper.startSequence().thenWaitUntil(() -> Cases.active(helper, ChunkPos.rangeClosed(ChunkPos.containing(feet.offset(-7, 0, -7)), ChunkPos.containing(feet.offset(14, 0, 7)))));
	}

	private static void turn(ServerLevel level, boolean on) {
		level.getGameRules().set(MobMagic.ON, on, level.getServer());
	}

	/** Pemain survival yang bisa diincar dan dilukai: pemain tiruan bawaannya selalu mengaku kreatif dan tidak pernah selesai memuat dunia. */
	private static ServerPlayer mortal(GameTestHelper helper, int high) {
		CommonListenerCookie cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "test-mortal"), false);
		ServerPlayer player = new ServerPlayer(helper.getLevel().getServer(), helper.getLevel(), cookie.gameProfile(), cookie.clientInformation());
		Connection connection = new Connection(PacketFlow.SERVERBOUND);
		new EmbeddedChannel(connection);
		helper.getLevel().getServer().getPlayerList().placeNewPlayer(connection, player, cookie);
		Vec3 at = helper.absoluteVec(new Vec3(0.5, high, 0.5));
		player.snapTo(at.x, at.y, at.z, -90, 8);
		player.setGameMode(GameType.SURVIVAL);
		player.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
		player.getAttribute(Attributes.MAX_HEALTH).setBaseValue(LIFE);
		return player;
	}

	private static void restore(ServerPlayer player, Vec3 at) {
		player.removeAllEffects();
		player.clearFire();
		player.setHealth(LIFE);
		player.damageCooldownTime = 0;
		player.setDeltaMovement(Vec3.ZERO);
		player.snapTo(at.x, at.y, at.z, -90, 8);
	}

	@GameTest
	public void everyCaveMobHasAKit(GameTestHelper helper) {
		var mobs = MobMagic.rules().mobs();
		for (String name : ModMonsters.ALL.keySet()) { // creeper meledak sendiri, kelinci tanduk hanya menyeruduk
			helper.assertTrue(mobs.containsKey(Mineadd.id(name)) || name.endsWith("creeper") || name.equals("horn_rabbit"), name + " tidak punya jurus");
		}
		helper.assertTrue(mobs.containsKey(Identifier.withDefaultNamespace("slime")) && MobMagic.rules().anomaly().chance() == 0.002f, "daftarnya " + mobs.keySet());
		helper.assertTrue(Thing.all(true).stream().noneMatch(t -> t.id().startsWith(MobMagic.Own.PREFIX)) && Cast.byId("m_grasp") == null, "jurus khusus mob bisa dipakai pemain");
		helper.succeed();
	}

	/** Semua jurus di daftar: mengenai pemain, tidak melukai mob lain, dan ultimate anomali tidak langsung membunuh. */
	@GameTest(environment = Cases.BATCH + "fuse_mob_casts", maxTicks = 12000)
	public void everyMoveHurtsOnlyPlayers(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		ServerPlayer player = mortal(helper, 400);
		BlockPos feet = player.blockPosition();
		CastTests.arena(level, feet, true);
		Vec3 at = player.position(), from = at.add(4, 0, 0);
		Mob caster = CastTests.mob(level, EntityTypes.HUSK, from, true), other = CastTests.mob(level, EntityTypes.HUSK, at.add(1, 0, 1), true);
		StringBuilder wrong = new StringBuilder();
		GameTestSequence steps = ready(helper, feet);
		List<MobMagic.Move> moves = MobMagic.rules().mobs().values().stream().flatMap(kit -> Stream.concat(kit.moves().stream(), Stream.of(kit.ultimate()))).filter(m -> m.cast() != null).distinct().toList();
		for (MobMagic.Move move : moves) {
			Cast cast = move.cast();
			boolean harms = move.damage() > 0;
			float attack = 3;
			steps.thenExecute(() -> {
				restore(player, at);
				caster.setHealth(LIFE / 2);
				other.setHealth(LIFE);
				double near = cast.thing().isSkill() ? Math.min(3, move.max()) : 4;
				caster.snapTo(at.x + near, at.y, at.z, 90, 8);
				caster.yHeadRot = 90;
				FuseCast.of(caster, cast, attack * move.damage(), cast.isUltimate() ? Rank.A : Rank.D, at).run();
			}).thenExecuteAfter(cast.isUltimate() ? 150 : cast.kind() == Kind.AREA ? 115 : 50, () -> {
				float dealt = LIFE - player.getHealth(), healed = caster.getHealth() - LIFE / 2;
				Mineadd.LOG.info("[mob] {} damage {} dari pukulan biasa {}, pulih {}", move.id(), dealt, attack, healed);
				if (harms ? dealt < attack * 0.4 || dealt > attack * (cast.isUltimate() ? 9 : 5) : dealt > 0 || cast.kind() == Kind.HEAL && healed < 5) {
					wrong.append(move.id()).append(" damage ").append(dealt).append(", pulih ").append(healed).append("; ");
				}
				if (other.getHealth() < LIFE) {
					wrong.append(move.id()).append(" melukai sesama mob; ");
				}
			});
		}
		steps.thenExecute(() -> {
			List.of(player, caster, other).forEach(LivingEntity::discard);
			CastTests.arena(level, feet, false);
			helper.assertTrue(wrong.isEmpty(), wrong.toString());
		}).thenSucceed();
	}

	/** Dengan otaknya sendiri: ada ancang-ancang sebelum kena, menghindar membuatnya meleset, dan saat aturannya mati ia diam saja. */
	@GameTest(environment = Cases.BATCH + "fuse_mob_goal", maxTicks = 2000)
	public void castersWarnBeforeTheyStrike(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		ServerPlayer player = mortal(helper, 420);
		BlockPos feet = player.blockPosition();
		CastTests.arena(level, feet, true);
		Vec3 at = player.position();
		Mob[] caster = {null};
		long[] began = {-1}, warned = {-1}, hurt = {-1};
		float[] dodged = {0}, off = {0};
		Runnable fresh = () -> {
			if (caster[0] != null) {
				caster[0].discard();
			}
			restore(player, at);
			caster[0] = CastTests.mob(level, EntityTypes.HUSK, at.add(5, 0, 0), false);
			caster[0].getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0);
			MobMagic.role(caster[0], MobMagic.Role.CASTER);
			MobMagic.equip(caster[0]);
			caster[0].setTarget(player);
		};
		GameTestSequence steps = ready(helper, feet).thenExecute(() -> {
			turn(level, true);
			fresh.run();
		});
		steps.thenExecuteFor(140, () -> {
			boolean casting = MobCastGoal.casting(caster[0]);
			if (casting && began[0] < 0) {
				began[0] = warned[0] = level.getGameTime();
			}
			if (player.getHealth() < LIFE && hurt[0] < 0) {
				hurt[0] = level.getGameTime();
			}
		}).thenExecute(fresh).thenExecuteFor(90, () -> { // loncat ke samping begitu ia mulai
			if (MobCastGoal.casting(caster[0]) && began[0] > 0) {
				began[0] = -level.getGameTime();
			}
			if (began[0] < 0 && level.getGameTime() + began[0] == 13) {
				player.snapTo(at.x - 2, at.y, at.z + 5, -90, 8);
			}
			if (began[0] < 0 && level.getGameTime() + began[0] == 40) {
				dodged[0] = LIFE - player.getHealth();
				caster[0].discard();
			}
		}).thenExecute(() -> {
			turn(level, false);
			fresh.run();
		}).thenExecuteFor(100, () -> off[0] = Math.max(off[0], MobCastGoal.casting(caster[0]) ? 1 : 0)).thenExecute(() -> {
			caster[0].discard();
			player.discard();
			CastTests.arena(level, feet, false);
			helper.assertTrue(hurt[0] > 0, "sihirnya tidak pernah kena");
			helper.assertTrue(hurt[0] - warned[0] >= 11, "ancang-ancangnya cuma " + (hurt[0] - warned[0]) + " tick");
			helper.assertTrue(began[0] < 0, "yang kedua tidak pernah memakai sihir");
			helper.assertTrue(dodged[0] == 0, "sudah menghindar tapi kena " + dodged[0]);
			helper.assertTrue(off[0] == 0, "memakai sihir padahal aturannya mati");
		}).thenSucceed();
	}

	/** Anomali lebih kuat dan bernama, anak slimenya biasa saja, dan tidak ada dua anomali berdekatan. */
	@GameTest(environment = Cases.BATCH + "fuse_anomaly", maxTicks = 400)
	public void anomaliesStayRare(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		ServerPlayer player = CastTests.player(helper, 440);
		BlockPos feet = player.blockPosition();
		CastTests.arena(level, feet, true);
		Vec3 at = player.position();
		Slime[] slime = {null};
		Mob[] second = {null};
		float[] life = {0, 0};
		StringBuilder wrong = new StringBuilder();
		ready(helper, feet).thenExecute(() -> {
			turn(level, true);
			slime[0] = EntityTypes.SLIME.create(level, EntitySpawnReason.EVENT);
			slime[0].setSize(4, true);
			life[0] = slime[0].getMaxHealth();
			slime[0].setNoAi(true);
			slime[0].snapTo(at.x + 3, at.y, at.z, 0, 0);
			MobMagic.role(slime[0], MobMagic.Role.RARE);
			level.addFreshEntity(slime[0]);
			life[1] = slime[0].getHealth();
			second[0] = EntityTypes.HUSK.create(level, EntitySpawnReason.EVENT);
			second[0].setNoAi(true);
			second[0].snapTo(at.x - 3, at.y, at.z, 0, 0);
			MobMagic.role(second[0], MobMagic.Role.RARE);
			level.addFreshEntity(second[0]);
			Mob copy = EntityTypes.SLIME.create(level, EntitySpawnReason.LOAD);
			Cases.load(copy, Cases.save(slime[0]));
			if (!MobMagic.isAnomaly(copy) || copy.getMaxHealth() != slime[0].getMaxHealth()) {
				wrong.append("anomalinya hilang saat disimpan; ");
			}
		}).thenExecuteAfter(2, () -> slime[0].kill(level)).thenExecuteAfter(40, () -> {
			List<Slime> children = level.getEntitiesOfClass(Slime.class, player.getBoundingBox().inflate(12), LivingEntity::isAlive);
			if (children.size() < 2 || children.stream().anyMatch(c -> MobMagic.role(c) != null || c.hasCustomName() || c.isCustomNameVisible() || c.getMaxHealth() != 4)) {
				wrong.append("anaknya ").append(children.stream().map(c -> MobMagic.role(c) + " " + c.getName().getString() + " " + c.getMaxHealth()).toList()).append("; ");
			}
			children.forEach(LivingEntity::discard);
			boolean lone = MobMagic.role(second[0]) == MobMagic.Role.CASTER && !second[0].hasCustomName();
			second[0].discard();
			player.discard();
			turn(level, false);
			CastTests.arena(level, feet, false);
			helper.assertTrue(life[1] == life[0] * MobMagic.rules().anomaly().health(), "nyawa " + life[0] + " jadi " + life[1]);
			helper.assertTrue(lone, "dua anomali berdekatan");
			helper.assertTrue(wrong.isEmpty(), wrong.toString());
		}).thenSucceed();
	}

	@GameTest
	public void bestiaryRemembersWhatHit(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		Mob husk = helper.spawn(net.minecraft.world.entity.EntityTypes.HUSK, new net.minecraft.core.BlockPos(1, 1, 1));
		try {
			Bestiary.met(player, husk, "m_grasp");
			Bestiary.met(player, husk, "m_grasp");
			Bestiary.met(player, husk, "fire+earth/damage");
			Bestiary.met(husk, husk, "fire/basic");
			var met = com.mineadd.registry.Discovered.of(player, Bestiary.KIND).keySet();
			helper.assertTrue(met.equals(java.util.Set.of("minecraft:husk/m_grasp", "minecraft:husk/fire+earth/damage")), "bestiari " + met);
			helper.assertTrue(Bestiary.byId("minecraft:husk/m_grasp").own() && !Bestiary.byId("minecraft:husk/fire+earth/damage").own() && Bestiary.byId("minecraft:husk/m_hilang") == null
					&& Bestiary.byId("lain:mob/m_grasp") == null && Grimoire.found(player).isEmpty(), "isi bestiari");
		} finally {
			player.discard();
			husk.discard();
		}
		helper.succeed();
	}
}
