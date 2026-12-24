package com.mineadd.dungeon;

import com.mineadd.Mineadd;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;

/**
 * Pintu masuk dan keluar dungeon, disimpan bersama world. Dungeon ada di dimensi sendiri,
 * jadi world pemain tidak pernah tertimpa bangunan.
 */
public final class Prologue extends SavedData {
	public static final ResourceKey<Level> DIMENSION = ResourceKey.create(Registries.DIMENSION, Mineadd.id("dungeon"));
	static final BlockPos ORIGIN = new BlockPos(0, 64, 0);
	private static final int CONFIRM_TICKS = 100;
	private static final int EMPTY_LIMIT = 200;

	private record Return(ResourceKey<Level> level, Vec3 pos, float yaw) {}

	private final DungeonRun run = new DungeonRun(ORIGIN);
	private final Map<UUID, Return> returns = new HashMap<>();
	private final Map<UUID, Long> exitAsked = new HashMap<>();
	private int emptyTicks;

	public static Prologue get(MinecraftServer server) {
		return server.overworld().getDataStorage()
				.computeIfAbsent(new Factory<>(Prologue::new, Prologue::load, null), "mineadd_prologue");
	}

	public DungeonRun run() {
		return run;
	}

	/** Di luar: masuk. Di dalam: keluar, dengan konfirmasi supaya tidak kepencet. */
	public void toggle(ServerPlayer player) {
		if (player.level().dimension() != DIMENSION) {
			enter(player);
			return;
		}
		long now = player.server.getTickCount();
		Long asked = exitAsked.put(player.getUUID(), now);
		if (asked != null && now - asked < CONFIRM_TICKS) {
			exitAsked.remove(player.getUUID());
			leave(player);
		} else {
			player.displayClientMessage(Component.translatable("mineadd.exit.confirm").withStyle(ChatFormatting.YELLOW), true);
		}
	}

	public void enter(ServerPlayer player) {
		enter(player, true);
	}

	/** @param fromTop false = lewati lantai gua dan langsung ke aula, untuk mencoba bosnya */
	public void enter(ServerPlayer player, boolean fromTop) {
		ServerLevel dungeon = player.server.getLevel(DIMENSION);
		if (dungeon == null) {
			player.sendSystemMessage(Component.translatable("mineadd.error.no_dimension").withStyle(ChatFormatting.RED));
			return;
		}
		// Kalau teman masih di dalam, ikut bergabung. Kalau kosong, mulai dari awal.
		if (run.phase() == DungeonRun.Phase.IDLE || inside(dungeon).isEmpty()) {
			if (fromTop) {
				run.beginFromTop(dungeon);
			} else {
				run.begin(dungeon);
			}
		}
		returns.put(player.getUUID(), new Return(player.level().dimension(), player.position(), player.getYRot()));
		setDirty();
		Vec3 start = run.playerStart();
		player.stopRiding();
		player.teleportTo(dungeon, start.x, start.y, start.z, -90, 0); // -90 = menghadap +X
		run.welcome(player);
	}

	public void leave(ServerPlayer player) {
		Return back = returns.remove(player.getUUID());
		setDirty();
		ServerLevel target = back == null ? null : player.server.getLevel(back.level);
		if (target != null) {
			player.teleportTo(target, back.pos.x, back.pos.y, back.pos.z, back.yaw, 0);
		} else {
			ServerLevel overworld = player.server.overworld();
			Vec3 spawn = Vec3.atBottomCenterOf(overworld.getSharedSpawnPos());
			player.teleportTo(overworld, spawn.x, spawn.y, spawn.z, 0, 0);
		}
		ServerLevel dungeon = player.server.getLevel(DIMENSION);
		if (dungeon != null && inside(dungeon).isEmpty()) {
			run.stop(dungeon);
		}
	}

	public void tick(MinecraftServer server) {
		ServerLevel dungeon = server.getLevel(DIMENSION);
		if (dungeon == null || run.phase() == DungeonRun.Phase.IDLE) {
			return;
		}
		List<ServerPlayer> players = inside(dungeon);
		if (!players.isEmpty()) {
			emptyTicks = 0;
			run.tick(dungeon, players);
			setDirty();
		} else if (++emptyTicks > EMPTY_LIMIT) {
			// Semua mati atau keluar: bersihkan, supaya masuk berikutnya mulai dari awal.
			emptyTicks = 0;
			run.stop(dungeon);
			setDirty();
		}
	}

	private static List<ServerPlayer> inside(ServerLevel dungeon) {
		return dungeon.players().stream().filter(Player::isAlive).toList();
	}

	@Override
	public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
		CompoundTag runTag = new CompoundTag();
		run.save(runTag);
		tag.put("run", runTag);
		CompoundTag all = new CompoundTag();
		returns.forEach((id, r) -> {
			CompoundTag t = new CompoundTag();
			t.putString("level", r.level.location().toString());
			t.putDouble("x", r.pos.x);
			t.putDouble("y", r.pos.y);
			t.putDouble("z", r.pos.z);
			t.putFloat("yaw", r.yaw);
			all.put(id.toString(), t);
		});
		tag.put("returns", all);
		return tag;
	}

	private static Prologue load(CompoundTag tag, HolderLookup.Provider registries) {
		Prologue p = new Prologue();
		p.run.load(tag.getCompound("run"));
		CompoundTag all = tag.getCompound("returns");
		for (String id : all.getAllKeys()) {
			CompoundTag t = all.getCompound(id);
			p.returns.put(UUID.fromString(id), new Return(
					ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(t.getString("level"))),
					new Vec3(t.getDouble("x"), t.getDouble("y"), t.getDouble("z")), t.getFloat("yaw")));
		}
		return p;
	}
}
