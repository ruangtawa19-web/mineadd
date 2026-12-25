package com.mineadd.hydra;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;

/** Satu gua raksasa tanpa sekat: lantai aman tiap zona, dan sarang Hydra selebar 3000 blok di lantai seratus. */
final class HydraCavern extends HydraShape {
	/** Jari-jari sarang di tengah, dan punggung bukit yang melingkarinya. */
	static final int NEST = 110, RIDGE = 165;
	private static final int BASE = 60;
	private final boolean lair;
	/** Ujung jalan: lubang turun, atau pusat sarang. */
	private final int side, end;

	HydraCavern(long worldSeed, int floor) {
		super(worldSeed, floor);
		lair = floor == HydraFloors.LAIR;
		side = lair ? size / 2 - 170 : size / 2 - 40;
		// Padangnya luas untuk dijelajahi, tapi jalan turunnya tidak pernah jauh
		end = lair ? 0 : Math.min(side, 400 - side);
		start = new BlockPos(-side, ground(-side, 0), 0);
		exit = lair ? null : new BlockPos(end, ground(end, 0), 0);
	}

	private double inside(int x, int z) {
		double half = size / 2.0 - 8;
		// Tepinya boleh berkelok, tapi tidak pernah keluar dari batu yang membungkus lantai ini
		double shell = Math.max(0, Math.hypot(x, z) - (size / 2.0 - 20)) / 26;
		return shell + (x * (double) x + z * (double) z) / (half * half) + (noise(x, 0, z, lair ? 120 : 24) - 0.5) * (lair ? 0.12 : 0.3);
	}

	private double calm(int x, int z) {
		double near = start == null ? 99 : Math.hypot(x - start.getX(), z - start.getZ());
		return Math.min(1, exit == null ? near / 22 : Math.min(near, Math.hypot(x - exit.getX(), z - exit.getZ())) / 22);
	}

	/** Garis tengah jalan, lurus lagi menjelang kedua ujungnya. */
	private int bend(int x) {
		double ends = Math.min(Math.abs(x + side), Math.abs(x - end));
		return (int) ((noise(x, 40, 0, 90) - 0.5) * 60 * Math.min(1, ends / 90));
	}

	/** Jalan lebar yang selalu kering dari titik masuk ke tengah atau ke lubang turun. */
	private double road(int x, int z) {
		return Math.abs(z - bend(x)) + (x > end + 20 ? 99 : 0);
	}

	private int ground(int x, int z) {
		double hills = lair ? noise(x, 0, z, 130) * 34 + noise(x, 5, z, 40) * 10 - 12 : noise(x, 0, z, 38) * 18 - 4;
		hills += noise(x, 6, z, 11) * 2.4;
		double d = Math.hypot(x, z);
		if (lair && d < RIDGE + 90) {
			// Mangkuk sarang dengan bibir tinggi yang terpotong di empat arah
			double gap = Math.min(1, Math.min(Math.abs(x), Math.abs(z)) / 26.0), bowl = d < NEST ? -18 : -18 + (d - NEST) / (RIDGE - NEST) * (18 + 30 * gap);
			double out = Math.max(0, Math.min(1, (d - RIDGE) / 90)), rim = d < RIDGE ? bowl : 30 * gap * (1 - out) * (1 - out);
			hills = hills * out + rim + noise(x, 6, z, 11) * 2;
		}
		double road = Math.min(1, Math.max(0, road(x, z) - 5) / 16);
		if (hills < 1.5) {
			hills = lair && d < RIDGE ? hills : hills * road + 1.5 * (1 - road);
		}
		// Kedua ujung jalan sedikit terangkat, supaya pemain langsung melihat pemandangannya dan bukan tebing
		return BASE + (int) Math.floor(Mth.lerp(calm(x, z), lair ? 16 : 7, hills));
	}

	@Override
	Area area(int x0, int z0, int x1, int z1) {
		return this::column;
	}

	private Column column(int x, int z) {
		Column c = new Column();
		double in = inside(x, z);
		if (in >= 1) {
			return c;
		}
		int ground = ground(x, z) + (int) (Math.max(0, in - (lair ? 0.94 : 0.75)) * (lair ? 90 : 14));
		double dome = Math.sqrt(1 - Math.max(0, in));
		int top = (int) (BASE + 14 + (lair ? Math.min(1, dome * 1.7) * 150 : dome * Math.min(92, size * 0.27)) - noise(x, 9, z, 9) * 9 - (lair ? noise(x, 10, z, 60) * 34 : 0));
		for (int y = ground; y < Math.min(top, HEIGHT - 6); y++) {
			c.open(y);
		}
		c.floor = c.isOpen(ground) ? ground : -1;
		c.clear = road(x, z) > 9 && calm(x, z) == 1 && (!lair || Math.hypot(x, z) > RIDGE + 20);
		if (c.floor >= 0 && c.floor < BASE && (!lair || Math.hypot(x, z) > RIDGE + 90)) {
			c.pool = BASE - 1;
		}
		dig(c, x, z);
		return c;
	}

	/** Di sarang gerbangnya berdiri sendiri di jalan, tepat sebelum bibir mangkuknya. */
	@Override
	List<Gate> gates() {
		int x = -RIDGE - 34;
		return lair ? List.of(new Gate(new BlockPos(x, ground(x, bend(x)), bend(x)), true, -1, true)) : List.of();
	}

	@Override
	List<BlockPos> route() {
		List<BlockPos> out = new ArrayList<>();
		for (int x = start.getX(); x <= end; x++) {
			int z = bend(x);
			out.add(new BlockPos(x, ground(x, z), z));
		}
		return out;
	}

	@Override
	List<BlockPos> markers(int x0, int z0, int x1, int z1) {
		List<BlockPos> route = route(), out = new ArrayList<>();
		for (int i = 6; i < route.size(); i += 14) {
			BlockPos p = route.get(i).south(i % 28 == 6 ? 5 : -5);
			if (p.getX() >= x0 && p.getX() <= x1 && p.getZ() >= z0 && p.getZ() <= z1) {
				out.add(p);
			}
		}
		return out;
	}
}
