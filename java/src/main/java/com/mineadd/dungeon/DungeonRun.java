package com.mineadd.dungeon;

import net.minecraft.world.entity.EntityTypes;
import com.mineadd.Balance;
import com.mineadd.Mineadd;
import com.mineadd.entity.ArcaneFxEntity;
import com.mineadd.entity.AriaEntity;
import com.mineadd.entity.CompanionEntity;
import com.mineadd.entity.GravewardenEntity;
import com.mineadd.magic.Vitals;
import com.mineadd.net.BannerPayload;
import com.mineadd.net.HudPayload;
import com.mineadd.net.TalkPayload;
import com.mineadd.registry.ModEntities;
import com.mineadd.registry.ModParticles;
import com.mineadd.registry.ModParticles.Element;
import com.mineadd.registry.ModSounds;
import com.mineadd.showcase.Fx;
import com.mineadd.showcase.GravewardenArrival;
import com.mineadd.showcase.Showcase;
import com.mineadd.story.Finale;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Satu kali permainan dungeon: gelombang monster, minibos, ultimate, pintu harta. */
public final class DungeonRun {
	public enum Phase { IDLE, STARTING, EXPLORE, BOSS, TREASURE, PASSAGE }

	/** Semua mob milik dungeon. Dipakai untuk menghitung dan membersihkan. */
	public static final String TAG = "mineadd_dungeon";
	private static final String TAG_WAVE = "mineadd_wave";
	private static final List<EntityType<? extends Mob>> MOBS =
			List.of(EntityTypes.ZOMBIE, EntityTypes.SKELETON, EntityTypes.SPIDER, EntityTypes.HUSK);

	/**
	 * Satu pendamping di prolog: di mana dia mulai, dan HP bos saat ultimate-nya keluar.
	 * guest: ikut bertarung terus, tapi hanya satu tamu per permainan yang menampilkan ultimate, supaya bos tidak jadi film panjang.
	 */
	private record Member(EntityType<? extends CompanionEntity> type, Vec3 start, float ultimateAt, boolean guest) {
		Member(EntityType<? extends CompanionEntity> type, Vec3 start, float ultimateAt) {
			this(type, start, ultimateAt, false);
		}

		static Member guest(EntityType<? extends CompanionEntity> type, Vec3 start) {
			return new Member(type, start, Balance.GUEST_ULTIMATE_AT, true);
		}

		String id() {
			return EntityType.getKey(type).getPath();
		}
	}

	/** Urutan ultimate mengikuti docs/desain-prolog.md: satu tamu, Garran, Kael, Toren, lalu Aria sebagai penutup. */
	private static final List<Member> PARTY = List.of(
			new Member(ModEntities.GARRAN, new Vec3(5.5, 0, 0.5), Balance.GARRAN_ULTIMATE_AT),
			new Member(ModEntities.KAEL, new Vec3(4.5, 0, -2.5), Balance.KAEL_ULTIMATE_AT),
			new Member(ModEntities.TOREN, new Vec3(2.5, 0, -1.5), Balance.TOREN_ULTIMATE_AT),
			new Member(ModEntities.ARIA, new Vec3(3.5, 0, 2.5), Balance.ARIA_ULTIMATE_AT),
			Member.guest(ModEntities.SELIN, new Vec3(1.5, 0, 1.5)),
			Member.guest(ModEntities.MIRA, new Vec3(7.5, 0, 2.5)),
			Member.guest(ModEntities.NESHA, new Vec3(7.5, 0, -1.5)),
			Member.guest(ModEntities.RHODAN, new Vec3(8.5, 0, 0.5)),
			Member.guest(ModEntities.LIO, new Vec3(5.5, 0, 3.5)),
			Member.guest(ModEntities.ELDWYN, new Vec3(1.5, 0, -0.5)));
	private static final List<String> GUESTS = PARTY.stream().filter(Member::guest).map(Member::id).toList();

	private static final int EAST = DungeonLayout.PASSAGE.maxX() + 2;

	private final BlockPos origin;
	private Phase phase = Phase.IDLE;
	private int waveTimer;
	private int warnTimer = -1;
	/** Tick sejak pemain masuk lorong terakhir, dan sejak jebakannya terinjak; -1 = belum. */
	private int passageAge, trapAge = -1;
	/** Dungeon kedua sudah siap didatangi. */
	private boolean deepReady;
	/** Pendamping yang tumbang, dan tick sampai dia kembali. */
	private final Map<String, Integer> returning = new HashMap<>();
	/** Tamu yang menampilkan ultimate di permainan ini. Bergiliran, jadi tiap mengulang yang muncul berbeda. */
	private String guest = GUESTS.getFirst();
	private final Set<String> ultimatesDone = new HashSet<>();
	/** Lantai gua sebelum aula. null = permainan langsung dimulai di aula. */
	private DungeonFloors floors;
	private CaveMaps maps = new CaveMaps();
	private Lessons lessons = new Lessons();
	/** Meja kerja sudah terpasang di ruang harta. */
	private boolean workshop;
	private int deepest;
	/** Lantai aman pernah dicapai, jadi batu pulang di pintu masuk menyala. Tetap ada di permainan berikutnya. */
	private boolean checkpoint;

	public DungeonRun(BlockPos origin) {
		this.origin = origin;
	}

	public Phase phase() {
		return phase;
	}

	public BlockPos origin() {
		return origin;
	}

	/** Mulai langsung di aula sebelum arena, tanpa lantai gua. */
	public void begin(ServerLevel level) {
		begin(level, false);
	}

	/** Permainan penuh: delapan lantai gua dengan bentuk baru, lalu aula dan arena. */
	public void beginFromTop(ServerLevel level) {
		begin(level, true);
	}

	private void begin(ServerLevel level, boolean fromTop) {
		Showcase.cancel(level);
		floors = fromTop ? new DungeonFloors(origin, level.getRandom().nextLong(), 0) : null;
		maps = new CaveMaps();
		lessons = new Lessons();
		workshop = false;
		deepest = 0;
		forceChunks(level, true);
		DungeonLayout.build(level, origin);
		if (floors != null) {
			floors.buildEntrance(level);
		}
		phase = Phase.STARTING;
		waveTimer = Balance.FIRST_WAVE_DELAY;
		returning.clear();
		warnTimer = trapAge = -1;
		passageAge = 0;
		ultimatesDone.clear();
		guest = GUESTS.get((GUESTS.indexOf(guest) + 1) % GUESTS.size());
	}

	public void stop(ServerLevel level) {
		Showcase.cancel(level);
		if (floors != null) {
			floors.healAll(level);
		}
		clearMobs(level);
		forceChunks(level, false);
		phase = Phase.IDLE;
	}

	/** Dipanggil tiap tick, hanya selama ada pemain di dalam. */
	public void tick(ServerLevel level, List<ServerPlayer> players) {
		if (phase == Phase.IDLE) {
			return;
		}
		if (floors != null) {
			floors.build(level, Balance.BUILD_MILLIS);
		}
		if (Showcase.isRunning(level) || !entitiesLoaded(level)) {
			return;
		}
		if (phase == Phase.STARTING) {
			clearMobs(level); // sisa permainan sebelumnya
			PARTY.forEach(m -> spawn(level, m.type, startOf(m)));
			phase = Phase.EXPLORE;
		}
		tickParty(level, players);
		if (level.getGameTime() % 10 == 0) {
			sendHud(level, players);
			if (floors != null) {
				maps.tick(floors, players);
			}
		}
		if (phase == Phase.TREASURE || phase == Phase.PASSAGE) {
			tickPassage(level, players);
			return;
		}

		if (floors != null && phase == Phase.EXPLORE) {
			tickFloors(level, players);
		}
		boolean inHall = floors == null || players.stream().anyMatch(p -> floors.floorAt(p.position()) < 0);
		if (inHall && --waveTimer <= 0) {
			waveTimer = Balance.WAVE_INTERVAL;
			spawnWave(level);
		}
		if (phase == Phase.EXPLORE
				&& players.stream().anyMatch(p -> p.getX() > origin.getX() + DungeonLayout.BOSS_TRIGGER_X)) {
			spawnBoss(level, players);
		} else if (phase == Phase.BOSS) {
			tickBoss(level, players);
		}
	}

	private void tickPassage(ServerLevel level, List<ServerPlayer> players) {
		if (phase == Phase.TREASURE) {
			if (level.getGameTime() % 20 == 0) {
				DungeonLayout.openPassage(level, origin); // juga untuk world yang disimpan sebelum lorong ini ada
				workshop = Lessons.furnish(level, origin);
			}
			lessons.tick(level, origin, players, type -> companion(level, type), (who, key) -> talk(players, who, key));
			if (players.stream().anyMatch(p -> p.getX() > origin.getX() + DungeonLayout.PASSAGE_FROM)) {
				lessons.end(type -> companion(level, type));
				phase = Phase.PASSAGE;
				passageAge = 0;
				trapAge = -1;
				spawnWave(level, DungeonLayout.PASSAGE_SPAWNS);
				talk(players, ModEntities.MIRA, "mineadd.talk.passage");
			}
			return;
		}
		passageAge++;
		if (trapAge >= 0) {
			tickTrap(level, players);
		} else if (deepReady && passageAge > Balance.TRAP_AFTER && players.stream().anyMatch(p -> p.getX() > origin.getX() + DungeonLayout.TRAP_X)) {
			trapAge = 0;
			tickTrap(level, players);
		} else if (passageAge % Balance.TRAP_AFTER == 0) {
			spawnWave(level, DungeonLayout.PASSAGE_SPAWNS);
		}
	}

	/** Rhodan yang paling tidak sabar, jadi dia yang menginjaknya. */
	private void tickTrap(ServerLevel level, List<ServerPlayer> players) {
		int t = trapAge++;
		ServerPlayer center = players.getFirst();
		CompanionEntity foot = companion(level, ModEntities.RHODAN);
		Vec3 at = (foot == null || foot.distanceToSqr(center) > 144 ? center : foot).position();
		if (t == 0) {
			Fx.sound(level, at, SoundEvents.STONE_PRESSURE_PLATE_CLICK_ON, 3, 0.5f);
			Fx.sound(level, at, SoundEvents.TRIPWIRE_CLICK_ON, 3, 0.4f);
			talk(players, ModEntities.RHODAN, "mineadd.talk.trap.click");
		} else if (t == 30) {
			ArcaneFxEntity.sigil(level, ArcaneFxEntity.Kind.SIGIL_FLOOR, Element.SHADOW, at.add(0, 0.07, 0), 6.5f, 70);
			Fx.sound(level, at, ModSounds.PULL, 2, 0.8f);
			talk(players, ModEntities.ELDWYN, "mineadd.talk.trap.stop");
		} else if (t > 30 && t % 5 == 0) {
			Fx.ring(level, at.add(0, 0.3, 0), 6 - (t - 30) * 0.08, 18, ModParticles.RUNE);
			Fx.shake(level, at, 40, 0.1f + (t - 30) * 0.008f, 6);
		}
		if (t == 72) {
			Fx.sound(level, at, ModSounds.BLINK, 3, 0.6f);
			players.forEach(p -> ServerPlayNetworking.send(p, Finale.flash()));
		}
	}

	/** Jebakannya sudah menyala penuh: waktunya semua orang pindah ke dungeon kedua. */
	boolean trapSprung() {
		return phase == Phase.PASSAGE && trapAge > 84;
	}

	/** Dungeon kedua mulai dipasang begitu minibosnya kalah. */
	boolean needsDeep() {
		return phase == Phase.TREASURE || phase == Phase.PASSAGE;
	}

	void deepReady(boolean ready) {
		deepReady = ready;
	}

	/** Sepuluh pendamping, urut seperti di HUD. */
	public static List<EntityType<? extends CompanionEntity>> party() {
		return PARTY.stream().<EntityType<? extends CompanionEntity>>map(Member::type).toList();
	}

	private void tickFloors(ServerLevel level, List<ServerPlayer> players) {
		ServerPlayer disturbed = floors.tick(level, players, Balance.MAX_ALIVE - countWaveMobs(level), (type, at) -> spawnCaveMob(level, type, at));
		if (disturbed != null) {
			talk(players, ModEntities.KAEL, "mineadd.talk.nest");
		}
		if (level.getGameTime() % 20 != 0) {
			return;
		}
		for (ServerPlayer p : players) {
			int floor = floors.floorAt(p.position());
			if (floor > deepest) {
				deepest = floor;
				title(players, Component.translatable("mineadd.floor.title", floor + 1), Component.translatable(DungeonFloors.THEMES[floor].key()),
						DungeonFloors.THEMES[floor].color);
				if (floor == DungeonFloors.SAFE) {
					checkpoint = true;
					talk(players, ModEntities.SELIN, "mineadd.talk.safe_floor");
				} else if (floor == DungeonFloors.COUNT - 1) {
					talk(players, ModEntities.GARRAN, "mineadd.talk.last_floor");
				}
			}
			if (floor == DungeonFloors.SAFE) {
				p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 60, 0, true, false));
			}
		}
		gather(level, players);
		// Yang tertinggal jauh kembali menjadi batu, supaya jatah monster hidup ada di dekat pemain
		level.getEntitiesOfClass(Mob.class, bounds(), m -> m.entityTags().contains(TAG_WAVE)
				&& players.stream().noneMatch(p -> Math.abs(p.getY() - m.getY()) < 24 && p.distanceToSqr(m) < 56 * 56)).forEach(Entity::discard);
	}

	/** Pendamping yang tertinggal di belokan gua atau di lantai lain muncul lagi di dekat pemain. */
	private void gather(ServerLevel level, List<ServerPlayer> players) {
		for (Member m : PARTY) {
			CompanionEntity c = companion(level, m.type);
			ServerPlayer near = c == null ? null : players.stream().min(Comparator.comparingDouble(c::distanceToSqr)).orElse(null);
			if (near == null || Math.abs(near.getY() - c.getY()) < 9 && near.distanceToSqr(c) < 24 * 24) {
				continue;
			}
			int floor = floors.floorAt(near.position());
			Vec3 behind = near.position().subtract(Vec3.directionFromRotation(0, near.getYRot()).scale(3))
					.add(level.getRandom().nextInt(5) - 2, 0, level.getRandom().nextInt(5) - 2);
			Vec3 at = floor < 0 ? near.position() : floors.standNear(floor, behind, 5);
			if (at != null) {
				c.getNavigation().stop();
				c.teleportTo(at.x, at.y, at.z);
			}
		}
	}

	private Mob spawnCaveMob(ServerLevel level, EntityType<? extends Mob> type, Vec3 at) {
		Mob mob = spawn(level, type, at);
		if (mob != null) {
			mob.addTag(TAG_WAVE);
			double power = 1 + Math.max(0, floors.floorAt(at)) * Balance.FLOOR_POWER;
			for (Holder<Attribute> attribute : List.of(Attributes.MAX_HEALTH, Attributes.ATTACK_DAMAGE)) {
				AttributeInstance value = mob.getAttribute(attribute);
				if (value != null) {
					value.setBaseValue(value.getBaseValue() * power);
				}
			}
			mob.setHealth(mob.getMaxHealth());
		}
		return mob;
	}

	/** Tempat pemain muncul saat masuk. */
	Vec3 playerStart() {
		return floors == null ? DungeonLayout.at(origin, DungeonLayout.PLAYER_START) : floors.start(0);
	}

	private Vec3 startOf(Member m) {
		if (floors == null) {
			return DungeonLayout.at(origin, m.start);
		}
		Vec3 at = floors.standNear(0, floors.start(0).add(m.start.subtract(DungeonLayout.PLAYER_START)), 6);
		return at == null ? floors.start(0) : at;
	}

	/** Dari pintu masuk ke lantai aman yang sudah pernah dicapai, atau sebaliknya. */
	public void useWaystone(ServerPlayer player) {
		int floor = floors == null ? -1 : floors.floorAt(player.position());
		if (floor != 0 && floor != DungeonFloors.SAFE) {
			return;
		}
		String refused = floor != 0 ? null : !checkpoint ? "mineadd.waystone.locked" : floors.built() <= DungeonFloors.SAFE ? "mineadd.waystone.forming" : null;
		if (refused != null) {
			player.sendOverlayMessage(Component.translatable(refused));
			return;
		}
		Vec3 to = floors.start(floor == 0 ? DungeonFloors.SAFE : 0);
		ServerLevel level = player.level();
		Fx.arcane(level, player.position().add(0, 1, 0), 30, 0.5, 0.1);
		player.teleportTo(level, to.x, to.y, to.z, java.util.Set.of(), player.getYRot(), 0, true);
		Fx.arcane(level, to.add(0, 1, 0), 30, 0.5, 0.1);
		Fx.sound(level, to, SoundEvents.AMETHYST_BLOCK_CHIME, 2, 0.8f);
	}

	DungeonFloors floors() {
		return floors;
	}

	private void sendHud(ServerLevel level, List<ServerPlayer> players) {
		List<HudPayload.Member> party = PARTY.stream().map(m -> {
			CompanionEntity c = companion(level, m.type);
			return new HudPayload.Member(m.id(), m.type.getDescription(), c == null ? 0 : c.getHealth() / c.getMaxHealth(),
					c == null ? 0 : c.mana(), c == null ? 0 : c.energy(),
					c == null ? Mth.positiveCeilDiv(returning.getOrDefault(m.id(), 20), 20) : 0);
		}).toList();
		int monsters = countWaveMobs(level);
		for (ServerPlayer p : players) {
			int floor = floors == null || phase != Phase.EXPLORE ? -1 : floors.floorAt(p.position());
			String goal = phase == Phase.TREASURE && workshop ? "workshop" : floor < 0 ? phase.name().toLowerCase(Locale.ROOT) : "floor_" + (floor + 1);
			int next = needsDeep() || floor == DungeonFloors.SAFE ? -1 : floor < 0 ? Math.max(0, waveTimer) / 20 : floors.nextBirth();
			ServerPlayNetworking.send(p, new HudPayload(goal, next, monsters, Balance.MAX_ALIVE, party));
		}
	}

	private void tickParty(ServerLevel level, List<ServerPlayer> players) {
		for (Member m : PARTY) {
			if (companion(level, m.type) != null) {
				returning.remove(m.id());
				continue;
			}
			Integer left = returning.putIfAbsent(m.id(), Balance.COMPANION_RESPAWN);
			if (left == null) {
				Mineadd.LOG.info("{} tumbang, kembali dalam {} detik", m.id(), Balance.COMPANION_RESPAWN / 20);
				continue;
			}
			if (left > 1) {
				returning.put(m.id(), left - 1);
			} else {
				spawn(level, m.type, players.isEmpty() ? startOf(m) : players.getFirst().position());
			}
		}
	}

	private void tickBoss(ServerLevel level, List<ServerPlayer> players) {
		GravewardenEntity boss = boss(level);
		if (boss == null) {
			phase = Phase.TREASURE;
			DungeonLayout.openTreasureDoor(level, origin);
			DungeonLayout.openPassage(level, origin);
			Vec3 door = DungeonLayout.at(origin, DungeonLayout.DOOR);
			Fx.arcane(level, door, 60, 0.8, 0.1);
			Fx.sound(level, door, SoundEvents.IRON_DOOR_OPEN, 2, 0.7f);
			Fx.sound(level, door, SoundEvents.PLAYER_LEVELUP, 1, 1);
			title(players, Component.translatable("mineadd.title.boss_dead"), Component.translatable("mineadd.title.boss_dead.sub"), 0xF7DC84);
			talk(players, ModEntities.ARIA, "mineadd.talk.treasure");
			return;
		}
		if (boss.isNoAi()) {
			GravewardenArrival.wake(level, boss.position());
		}
		if (boss.takeSummons()) {
			spawnWave(level, DungeonLayout.GRAVES);
		}
		if (boss.isRoaring()) {
			return; // kebal selama meraung, ultimate-nya akan sia-sia
		}
		float health = boss.getHealth() / boss.getMaxHealth();
		// Yang sedang tumbang dilewati dulu; gilirannya datang lagi setelah dia kembali.
		Member next = PARTY.stream().filter(m -> !ultimatesDone.contains(m.id()) && (!m.guest || m.id().equals(guest)) && health <= m.ultimateAt && companion(level, m.type) != null)
				.max(Comparator.comparingDouble(Member::ultimateAt)).orElse(null);
		if (next == null) {
			warnTimer = -1;
		} else if (warnTimer < 0) {
			warnTimer = 25;
			talk(players, next.type, "mineadd.talk.ultimate." + next.id());
		} else if (warnTimer-- == 0 && companion(level, next.type).castUltimate(level, boss)) {
			ultimatesDone.add(next.id());
		}
	}

	/** Pemain tumbang: bangkit di pangkal lantainya tanpa kehilangan barang, tapi bosnya ikut memulihkan diri. */
	void fall(ServerLevel level, ServerPlayer player) {
		Fx.burst(level, player.position().add(0, 1, 0), ModParticles.WISP, 24, 0.4, 0.08);
		player.setHealth(player.getMaxHealth());
		player.clearFire();
		player.removeAllEffects();
		player.setDeltaMovement(Vec3.ZERO);
		player.resetFallDistance();
		Vitals vitals = Vitals.of(player);
		vitals.capMana(Vitals.MAX / 2f);
		vitals.protect(Balance.FALL_SAFE);
		Vec3 at = respawnPoint(player);
		player.teleportTo(level, at.x, at.y, at.z, java.util.Set.of(), -90, 0, true);
		GravewardenEntity boss = phase == Phase.BOSS ? boss(level) : null;
		if (boss != null) {
			boss.heal(boss.getMaxHealth() * Balance.BOSS_HEAL_ON_FALL);
		}
		title(List.of(player), Component.translatable("mineadd.title.fallen"),
				Component.translatable(boss != null ? "mineadd.title.fallen.boss" : floors != null && floors.floorAt(at) >= 0 ? "mineadd.title.fallen.floor" : "mineadd.title.fallen.sub"), 0xF4715C);
	}

	/** Tempat pemain yang tumbang bangkit lagi: pangkal lantai gua tempat ia tumbang, atau pintu masuk aula. */
	private Vec3 respawnPoint(ServerPlayer player) {
		int floor = floors == null ? -1 : floors.floorAt(player.position());
		return floor < 0 ? DungeonLayout.at(origin, DungeonLayout.PLAYER_START) : floors.start(floor);
	}

	private void spawnBoss(ServerLevel level, List<ServerPlayer> players) {
		Vec3 at = DungeonLayout.at(origin, DungeonLayout.BOSS_SPAWN);
		if (players.isEmpty()) {
			raiseBoss(level, at);
			return;
		}
		GravewardenArrival.start(level, at, new Vec3(-1, 0, 0), () -> raiseBoss(level, at));
	}

	private GravewardenEntity raiseBoss(ServerLevel level, Vec3 at) {
		GravewardenEntity boss = spawn(level, ModEntities.GRAVEWARDEN, at);
		if (boss != null) {
			phase = Phase.BOSS;
		}
		return boss;
	}

	/** Untuk tes: langsung ke fase bos tanpa menunggu pemain masuk arena. */
	public void debugSpawnBoss(ServerLevel level) {
		spawnBoss(level, List.of());
	}

	/** Munculkan satu gelombang tanpa pernah melewati batas monster hidup. */
	public int spawnWave(ServerLevel level) {
		return spawnWave(level, DungeonLayout.MOB_SPAWNS);
	}

	private int spawnWave(ServerLevel level, List<Vec3> spots) {
		int count = Math.min(Balance.WAVE_SIZE, Balance.MAX_ALIVE - countWaveMobs(level));
		int spawned = 0;
		for (int i = 0; i < count; i++) {
			EntityType<? extends Mob> type = MOBS.get(level.getRandom().nextInt(MOBS.size()));
			Vec3 at = DungeonLayout.at(origin, spots.get(level.getRandom().nextInt(spots.size())));
			Mob mob = spawn(level, type, at);
			if (mob != null) {
				mob.addTag(TAG_WAVE);
				Fx.arcane(level, at.add(0, 1, 0), 16, 0.4, 0.05);
				spawned++;
			}
		}
		return spawned;
	}

	private <T extends Mob> T spawn(ServerLevel level, EntityType<T> type, Vec3 at) {
		T mob = type.create(level, net.minecraft.world.entity.EntitySpawnReason.EVENT);
		if (mob == null) {
			return null;
		}
		mob.snapTo(at.x, at.y, at.z, level.getRandom().nextFloat() * 360, 0);
		// finalizeSpawn memberi perlengkapan bawaan, misalnya busur untuk skeleton.
		mob.finalizeSpawn(level, level.getCurrentDifficultyAt(mob.blockPosition()), EntitySpawnReason.EVENT, null);
		mob.setPersistenceRequired();
		mob.addTag(TAG);
		return level.addFreshEntity(mob) ? mob : null;
	}

	public int countWaveMobs(ServerLevel level) {
		return level.getEntitiesOfClass(Mob.class, bounds(), m -> m.isAlive() && m.entityTags().contains(TAG_WAVE)).size();
	}

	public AriaEntity aria(ServerLevel level) {
		return companion(level, ModEntities.ARIA);
	}

	/** null kalau sedang tumbang. */
	public <T extends CompanionEntity> T companion(ServerLevel level, EntityType<T> type) {
		return level.getEntities(type, bounds(), Entity::isAlive).stream().findFirst().orElse(null);
	}

	public int ultimatesDone() {
		return ultimatesDone.size();
	}

	public GravewardenEntity boss(ServerLevel level) {
		return level.getEntitiesOfClass(GravewardenEntity.class, bounds(), Entity::isAlive).stream().findFirst().orElse(null);
	}

	private void clearMobs(ServerLevel level) {
		level.getEntitiesOfClass(Mob.class, bounds(), m -> m.entityTags().contains(TAG)).forEach(Entity::discard);
	}

	/**
	 * Chunk dungeon ditahan tetap aktif selama permainan. Tanpa ini, bos di chunk yang belum dimuat
	 * terlihat seperti sudah mati, terutama di HP dengan jarak pandang kecil.
	 */
	private void forceChunks(ServerLevel level, boolean on) {
		chunks().forEach(c -> level.setChunkForced(c.x(), c.z(), on));
	}

	private boolean entitiesLoaded(ServerLevel level) {
		return chunks().allMatch(c -> level.areEntitiesLoaded(c.pack()));
	}

	private Stream<ChunkPos> chunks() {
		return ChunkPos.rangeClosed(ChunkPos.containing(origin.offset(west(), 0, -side())), ChunkPos.containing(origin.offset(EAST, 0, side())));
	}

	private AABB bounds() {
		return new AABB(Vec3.atLowerCornerOf(origin.offset(west(), -8, -side())), Vec3.atLowerCornerOf(origin.offset(EAST, floors == null ? 28 : DungeonFloors.TOTAL, side())));
	}

	private int west() {
		return floors == null ? -4 : -DungeonFloors.WIDTH;
	}

	private int side() {
		return floors == null ? 25 : DungeonFloors.WIDTH / 2;
	}

	private static void talk(List<ServerPlayer> players, EntityType<? extends CompanionEntity> speaker, String key) {
		talk(players, speaker, Component.translatable(key));
	}

	private static void talk(List<ServerPlayer> players, EntityType<? extends CompanionEntity> speaker, Component text) {
		TalkPayload line = new TalkPayload(EntityType.getKey(speaker).getPath(), speaker.getDescription(), text);
		players.forEach(p -> ServerPlayNetworking.send(p, line));
	}

	private static void title(List<ServerPlayer> players, Component title, Component subtitle, int rgb) {
		players.forEach(p -> ServerPlayNetworking.send(p, new BannerPayload(title, subtitle, rgb)));
	}

	void welcome(ServerPlayer player) {
		title(List.of(player), Component.translatable("mineadd.title.prologue"), Component.translatable("mineadd.title.prologue.sub"), 0xD9FFF8);
		talk(List.of(player), ModEntities.ARIA, Component.translatable("mineadd.talk.start",
				Component.keybind("key.mineadd.dodge"), Component.keybind("key.mineadd.dodge")));
	}

	void save(CompoundTag tag) {
		tag.putString("phase", phase.name());
		tag.putInt("wave", waveTimer);
		CompoundTag down = new CompoundTag();
		returning.forEach(down::putInt);
		tag.put("returning", down);
		tag.putString("guest", guest);
		tag.putString("ultimates", String.join(",", ultimatesDone));
		tag.putBoolean("checkpoint", checkpoint);
		if (floors != null) {
			tag.putLong("seed", floors.seed());
			tag.putInt("built", floors.built());
			tag.putInt("deepest", deepest);
			tag.put("maps", maps.save());
		}
	}

	void load(CompoundTag tag) {
		try {
			phase = Phase.valueOf(tag.getStringOr("phase", ""));
		} catch (IllegalArgumentException e) {
			phase = Phase.IDLE;
		}
		waveTimer = tag.getIntOr("wave", 0);
		checkpoint = tag.getBooleanOr("checkpoint", false);
		if (phase != Phase.IDLE && tag.contains("seed")) {
			floors = new DungeonFloors(origin, tag.getLongOr("seed", 0), tag.getIntOr("built", 0));
			deepest = tag.getIntOr("deepest", 0);
			maps.load(tag.getCompoundOrEmpty("maps"));
		}
		if (GUESTS.contains(tag.getStringOr("guest", ""))) {
			guest = tag.getStringOr("guest", "");
		}
		CompoundTag down = tag.getCompoundOrEmpty("returning");
		down.keySet().forEach(id -> returning.put(id, down.getIntOr(id, 0)));
		Stream.of(tag.getStringOr("ultimates", "").split(",")).filter(id -> !id.isEmpty()).forEach(ultimatesDone::add);
	}
}
