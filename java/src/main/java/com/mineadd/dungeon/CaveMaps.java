package com.mineadd.dungeon;

import com.mineadd.hydra.MapGrid;
import com.mineadd.net.MapPayload;
import java.util.BitSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;

/** Peta delapan lantai gua untuk pemain, dan bagian mana yang sudah ia jelajahi. Umurnya sama dengan guanya. */
final class CaveMaps {
	private static final int HALF = FloorPlan.SIZE / 2;

	private final MapGrid[] grids = new MapGrid[DungeonFloors.COUNT];
	private final Map<UUID, BitSet[]> explored = new HashMap<>();
	/** Lantai yang petanya sudah dikirim ke tiap pemain. */
	private final Map<UUID, Integer> sent = new HashMap<>();

	void tick(DungeonFloors floors, List<ServerPlayer> players) {
		sent.keySet().removeIf(id -> players.stream().noneMatch(p -> p.getUUID().equals(id)));
		for (ServerPlayer p : players) {
			int floor = floors.floorAt(p.position());
			FloorPlan plan = floor < 0 ? null : floors.plan(floor);
			if (plan == null) {
				continue;
			}
			if (grids[floor] == null) {
				grids[floor] = grid(plan);
			}
			BitSet seen = seen(p.getUUID())[floor];
			BlockPos center = floors.world(floor, new BlockPos(HALF, 0, HALF));
			grids[floor].explore(seen, p.getX() - center.getX(), p.getZ() - center.getZ());
			if (sent.getOrDefault(p.getUUID(), -1) != floor) {
				sent.put(p.getUUID(), floor);
				boolean last = floor == DungeonFloors.COUNT - 1;
				ServerPlayNetworking.send(p, new MapPayload(true, last ? "mineadd.map.hall" : "mineadd.map.stairs", floor, FloorPlan.SIZE, center.getX(), plan.theme.color, plan.theme.key(), false,
						floors.world(floor, plan.arrival), floors.world(floor, goal(plan)), List.of(), grids[floor].cells, seen.toLongArray()));
			}
		}
	}

	private BitSet[] seen(UUID id) {
		return explored.computeIfAbsent(id, i -> {
			BitSet[] all = new BitSet[DungeonFloors.COUNT];
			for (int f = 0; f < all.length; f++) {
				all[f] = new BitSet();
			}
			return all;
		});
	}

	/** Petak terbuka kalau paling sedikit separuhnya bisa diinjak pemain. */
	static MapGrid grid(FloorPlan plan) {
		MapGrid grid = new MapGrid(FloorPlan.SIZE, null);
		for (int gz = 0; gz < grid.width; gz++) {
			for (int gx = 0; gx < grid.width; gx++) {
				int x0 = grid.local(gx) - grid.cell / 2 + HALF, z0 = grid.local(gz) - grid.cell / 2 + HALF, dry = 0, wet = 0;
				for (int i = 0; i < grid.cell * grid.cell; i++) {
					switch (plan.ground(x0 + i % grid.cell, z0 + i / grid.cell)) {
						case MapGrid.FLOOR -> dry++;
						case MapGrid.POOL -> wet++;
						default -> { }
					}
				}
				if ((dry + wet) * 2 >= grid.cell * grid.cell) {
					grid.cells[gz * grid.width + gx] = wet > dry ? MapGrid.POOL : MapGrid.FLOOR;
				}
			}
		}
		return grid;
	}

	/** Koordinat lokal: tempat lereng mulai meninggalkan lantai ini, atau pintu aula di lantai terakhir. */
	static BlockPos goal(FloorPlan plan) {
		if (plan.exit == null) {
			return new BlockPos(FloorPlan.SIZE - 3, 0, FloorPlan.DOOR_Z);
		}
		int at = 0;
		while (at < plan.exit.last() && plan.exit.y()[at] > FloorPlan.BOTTOM) {
			at++;
		}
		return BlockPos.containing(plan.exit.x()[at], 0, plan.exit.z()[at]);
	}

	CompoundTag save() {
		CompoundTag tag = new CompoundTag();
		explored.forEach((id, all) -> {
			CompoundTag t = new CompoundTag();
			for (int f = 0; f < all.length; f++) {
				t.putLongArray(String.valueOf(f), all[f].toLongArray());
			}
			tag.put(id.toString(), t);
		});
		return tag;
	}

	void load(CompoundTag tag) {
		for (String id : tag.keySet()) {
			BitSet[] all = seen(UUID.fromString(id));
			for (int f = 0; f < all.length; f++) {
				all[f] = BitSet.valueOf(tag.getCompoundOrEmpty(id).getLongArray(String.valueOf(f)).orElse(new long[0]));
			}
		}
	}
}
