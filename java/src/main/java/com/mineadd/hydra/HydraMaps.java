package com.mineadd.hydra;

import com.mineadd.net.MapPayload;
import java.util.BitSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.util.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/** Peta tiap lantai untuk pemain, dan bagian mana yang sudah ia jelajahi. Petanya dihitung di thread lain, sekali tiap lantai. */
final class HydraMaps {
	private final Map<Integer, CompletableFuture<MapGrid>> grids = new HashMap<>();
	private final Map<UUID, Map<Integer, BitSet>> explored = new HashMap<>();
	/** Lantai yang petanya sudah dikirim ke tiap pemain. */
	private final Map<UUID, Integer> sent = new HashMap<>();
	private final Runnable changed;

	HydraMaps(Runnable changed) {
		this.changed = changed;
	}

	void tick(ServerLevel level) {
		if (level.getGameTime() % 10 != 0) {
			return;
		}
		sent.keySet().removeIf(id -> level.getPlayerByUUID(id) == null);
		for (ServerPlayer p : level.players()) {
			int floor = HydraFloors.floorAt(p.getBlockX());
			if (floor < 0) {
				continue;
			}
			HydraShape shape = HydraFloors.shape(level, floor);
			CompletableFuture<MapGrid> work = grids.computeIfAbsent(floor, f -> CompletableFuture.supplyAsync(() -> MapGrid.of(shape), Util.backgroundExecutor()));
			MapGrid grid = work.getNow(null);
			if (grid == null) {
				continue;
			}
			BitSet seen = explored.computeIfAbsent(p.getUUID(), id -> new HashMap<>()).computeIfAbsent(floor, f -> new BitSet());
			if (grid.explore(seen, p.getX() - HydraFloors.centerX(floor), p.getZ())) {
				changed.run();
			}
			if (sent.getOrDefault(p.getUUID(), -1) != floor) {
				sent.put(p.getUUID(), floor);
				ServerPlayNetworking.send(p, payload(shape, floor, grid, seen));
			}
		}
	}

	private static MapPayload payload(HydraShape shape, int floor, MapGrid grid, BitSet seen) {
		boolean lair = floor == HydraFloors.LAIR;
		HydraZone zone = HydraFloors.zone(floor);
		List<BlockPos> gates = shape.gates().stream().map(g -> HydraFloors.world(floor, g.at())).toList();
		return new MapPayload(false, "mineadd.map.exit", floor, shape.size, HydraFloors.centerX(floor), zone.color, lair ? "mineadd.hydra.lair" : zone.key(), lair || HydraFloors.isGuarded(floor),
				HydraFloors.world(floor, shape.start), HydraFloors.world(floor, lair ? BlockPos.ZERO : shape.exit), gates, grid.cells, seen.toLongArray());
	}

	CompoundTag save() {
		CompoundTag tag = new CompoundTag();
		explored.forEach((id, floors) -> {
			CompoundTag t = new CompoundTag();
			floors.forEach((floor, seen) -> t.putLongArray(String.valueOf(floor), seen.toLongArray()));
			tag.put(id.toString(), t);
		});
		return tag;
	}

	void load(CompoundTag tag) {
		for (String id : tag.keySet()) {
			CompoundTag t = tag.getCompoundOrEmpty(id);
			Map<Integer, BitSet> floors = new HashMap<>();
			t.keySet().forEach(floor -> floors.put(Integer.parseInt(floor), BitSet.valueOf(t.getLongArray(floor).orElse(new long[0]))));
			explored.put(UUID.fromString(id), floors);
		}
	}
}
