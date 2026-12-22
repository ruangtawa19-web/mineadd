package com.mineadd.dungeon;

import com.mineadd.Balance;
import com.mineadd.entity.AriaEntity;
import com.mineadd.entity.GravewardenEntity;
import com.mineadd.registry.ModEntities;
import com.mineadd.showcase.AriaStarfall;
import com.mineadd.showcase.Fx;
import com.mineadd.showcase.Showcase;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Satu kali permainan dungeon: gelombang monster, minibos, ultimate, pintu harta. */
public final class DungeonRun {
	public enum Phase { IDLE, STARTING, EXPLORE, BOSS, TREASURE }

	/** Semua mob milik dungeon. Dipakai untuk menghitung dan membersihkan. */
	public static final String TAG = "mineadd_dungeon";
	private static final String TAG_WAVE = "mineadd_wave";
	private static final List<EntityType<? extends Mob>> MOBS =
			List.of(EntityType.ZOMBIE, EntityType.SKELETON, EntityType.SPIDER, EntityType.HUSK);

	private final BlockPos origin;
	private Phase phase = Phase.IDLE;
	private int waveTimer;
	private int ariaTimer;
	private int warnTimer = -1;
	private boolean ultimateDone;

	public DungeonRun(BlockPos origin) {
		this.origin = origin;
	}

	public Phase phase() {
		return phase;
	}

	public BlockPos origin() {
		return origin;
	}

	public void begin(ServerLevel level) {
		Showcase.cancel(level);
		forceChunks(level, true);
		DungeonLayout.build(level, origin);
		phase = Phase.STARTING;
		waveTimer = Balance.FIRST_WAVE_DELAY;
		ariaTimer = 0;
		warnTimer = -1;
		ultimateDone = false;
	}

	public void stop(ServerLevel level) {
		Showcase.cancel(level);
		clearMobs(level);
		forceChunks(level, false);
		phase = Phase.IDLE;
	}

	/** Dipanggil tiap tick, hanya selama ada pemain di dalam. */
	public void tick(ServerLevel level, List<ServerPlayer> players) {
		if (phase == Phase.IDLE || Showcase.isRunning(level) || !entitiesLoaded(level)) {
			return;
		}
		if (phase == Phase.STARTING) {
			clearMobs(level); // sisa permainan sebelumnya
			spawnAria(level);
			phase = Phase.EXPLORE;
		}
		tickAria(level, players);
		if (phase == Phase.TREASURE) {
			return;
		}

		if (--waveTimer <= 0) {
			waveTimer = Balance.WAVE_INTERVAL;
			spawnWave(level);
		}
		if (phase == Phase.EXPLORE
				&& players.stream().anyMatch(p -> p.getX() > origin.getX() + DungeonLayout.BOSS_TRIGGER_X)) {
			spawnBoss(level, players);
		} else if (phase == Phase.BOSS) {
			tickBoss(level, players);
		}
		if (level.getGameTime() % 20 == 0) {
			int seconds = Math.max(0, waveTimer) / 20;
			Component hud = Component.translatable("mineadd.hud",
					String.format("%d:%02d", seconds / 60, seconds % 60), countWaveMobs(level), Balance.MAX_ALIVE);
			players.forEach(p -> p.displayClientMessage(hud, true));
		}
	}

	private void tickAria(ServerLevel level, List<ServerPlayer> players) {
		if (aria(level) != null) {
			ariaTimer = 0;
			return;
		}
		if (ariaTimer == 0) {
			ariaTimer = Balance.ARIA_RESPAWN;
			players.forEach(p -> p.sendSystemMessage(
					Component.translatable("mineadd.aria.down", Balance.ARIA_RESPAWN / 20).withStyle(ChatFormatting.GRAY)));
		} else if (--ariaTimer == 0) {
			AriaEntity aria = spawnAria(level);
			if (aria != null && !players.isEmpty()) {
				aria.moveTo(players.getFirst().position());
			}
		}
	}

	private void tickBoss(ServerLevel level, List<ServerPlayer> players) {
		GravewardenEntity boss = boss(level);
		if (boss == null) {
			phase = Phase.TREASURE;
			DungeonLayout.openTreasureDoor(level, origin);
			Vec3 door = DungeonLayout.at(origin, new Vec3(48.5, 1.5, 0.5));
			Fx.arcane(level, door, 60, 0.8, 0.1);
			Fx.sound(level, door, SoundEvents.IRON_DOOR_OPEN, 2, 0.7f);
			Fx.sound(level, door, SoundEvents.PLAYER_LEVELUP, 1, 1);
			title(players, Component.translatable("mineadd.title.boss_dead").withStyle(ChatFormatting.GOLD),
					Component.translatable("mineadd.title.boss_dead.sub").withStyle(ChatFormatting.YELLOW));
			talk(players, "mineadd.talk.treasure");
			return;
		}
		if (ultimateDone || boss.getHealth() > boss.getMaxHealth() * Balance.ULTIMATE_AT) {
			return;
		}
		AriaEntity aria = aria(level);
		if (aria == null) {
			return; // Aria tumbang, tunggu dia kembali
		}
		if (warnTimer < 0) {
			warnTimer = 20;
			talk(players, "mineadd.talk.boss_half");
		} else if (warnTimer-- == 0) {
			ultimateDone = AriaStarfall.cast(level, aria, boss);
		}
	}

	private AriaEntity spawnAria(ServerLevel level) {
		return spawn(level, ModEntities.ARIA, DungeonLayout.at(origin, DungeonLayout.ARIA_START));
	}

	private void spawnBoss(ServerLevel level, List<ServerPlayer> players) {
		if (spawn(level, ModEntities.GRAVEWARDEN, DungeonLayout.at(origin, DungeonLayout.BOSS_SPAWN)) == null) {
			return;
		}
		phase = Phase.BOSS;
		Fx.sound(level, DungeonLayout.at(origin, DungeonLayout.BOSS_SPAWN), SoundEvents.WITHER_SPAWN, 2, 0.8f);
		title(players, ModEntities.GRAVEWARDEN.getDescription().copy().withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD),
				Component.translatable("mineadd.title.boss.sub").withStyle(ChatFormatting.RED));
	}

	/** Untuk tes: langsung ke fase bos tanpa menunggu pemain masuk arena. */
	public void debugSpawnBoss(ServerLevel level) {
		spawnBoss(level, List.of());
	}

	/** Munculkan satu gelombang tanpa pernah melewati batas monster hidup. */
	public int spawnWave(ServerLevel level) {
		int count = Math.min(Balance.WAVE_SIZE, Balance.MAX_ALIVE - countWaveMobs(level));
		int spawned = 0;
		for (int i = 0; i < count; i++) {
			EntityType<? extends Mob> type = MOBS.get(level.getRandom().nextInt(MOBS.size()));
			Vec3 at = DungeonLayout.at(origin,
					DungeonLayout.MOB_SPAWNS.get(level.getRandom().nextInt(DungeonLayout.MOB_SPAWNS.size())));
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
		T mob = type.create(level);
		if (mob == null) {
			return null;
		}
		mob.moveTo(at.x, at.y, at.z, level.getRandom().nextFloat() * 360, 0);
		// finalizeSpawn memberi perlengkapan bawaan, misalnya busur untuk skeleton.
		mob.finalizeSpawn(level, level.getCurrentDifficultyAt(mob.blockPosition()), MobSpawnType.EVENT, null);
		mob.setPersistenceRequired();
		mob.addTag(TAG);
		return level.addFreshEntity(mob) ? mob : null;
	}

	public int countWaveMobs(ServerLevel level) {
		return level.getEntitiesOfClass(Mob.class, bounds(), m -> m.isAlive() && m.getTags().contains(TAG_WAVE)).size();
	}

	public AriaEntity aria(ServerLevel level) {
		return level.getEntitiesOfClass(AriaEntity.class, bounds(), Entity::isAlive).stream().findFirst().orElse(null);
	}

	public GravewardenEntity boss(ServerLevel level) {
		return level.getEntitiesOfClass(GravewardenEntity.class, bounds(), Entity::isAlive).stream().findFirst().orElse(null);
	}

	private void clearMobs(ServerLevel level) {
		level.getEntitiesOfClass(Mob.class, bounds(), m -> m.getTags().contains(TAG)).forEach(Entity::discard);
	}

	/**
	 * Chunk dungeon ditahan tetap aktif selama permainan. Tanpa ini, bos di chunk yang belum dimuat
	 * terlihat seperti sudah mati, terutama di HP dengan jarak pandang kecil.
	 */
	private void forceChunks(ServerLevel level, boolean on) {
		chunks().forEach(c -> level.setChunkForced(c.x, c.z, on));
	}

	private boolean entitiesLoaded(ServerLevel level) {
		return chunks().allMatch(c -> level.areEntitiesLoaded(c.toLong()));
	}

	private Stream<ChunkPos> chunks() {
		return ChunkPos.rangeClosed(new ChunkPos(origin.offset(-4, 0, -20)), new ChunkPos(origin.offset(64, 0, 20)));
	}

	private AABB bounds() {
		return new AABB(Vec3.atLowerCornerOf(origin.offset(-4, -8, -20)), Vec3.atLowerCornerOf(origin.offset(64, 24, 20)));
	}

	private static void talk(List<ServerPlayer> players, String key) {
		Component line = Component.translatable("mineadd.talk",
				ModEntities.ARIA.getDescription().copy().withStyle(ChatFormatting.LIGHT_PURPLE), Component.translatable(key));
		players.forEach(p -> p.sendSystemMessage(line));
	}

	static void title(List<ServerPlayer> players, Component title, Component subtitle) {
		for (ServerPlayer p : players) {
			p.connection.send(new ClientboundSetTitlesAnimationPacket(10, 50, 20));
			p.connection.send(new ClientboundSetSubtitleTextPacket(subtitle));
			p.connection.send(new ClientboundSetTitleTextPacket(title));
		}
	}

	void welcome(ServerPlayer player) {
		title(List.of(player), Component.translatable("mineadd.title.prologue").withStyle(ChatFormatting.BOLD),
				Component.translatable("mineadd.title.prologue.sub").withStyle(ChatFormatting.GRAY));
		talk(List.of(player), "mineadd.talk.start");
	}

	void save(CompoundTag tag) {
		tag.putString("phase", phase.name());
		tag.putInt("wave", waveTimer);
		tag.putInt("aria", ariaTimer);
		tag.putBoolean("ultimate", ultimateDone);
	}

	void load(CompoundTag tag) {
		try {
			phase = Phase.valueOf(tag.getString("phase"));
		} catch (IllegalArgumentException e) {
			phase = Phase.IDLE;
		}
		waveTimer = tag.getInt("wave");
		ariaTimer = tag.getInt("aria");
		ultimateDone = tag.getBoolean("ultimate");
	}
}
