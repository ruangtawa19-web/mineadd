package com.mineadd.vista;

import com.mineadd.registry.ModBlocks;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Permukaan dunia dilihat dari jauh: satu contoh mewakili petak selebar step blok, termasuk ladang dan pucuk pohon. */
public final class Skyline {
	/** Sampai petak selebar ini, tiap pohon dihitung satu-satu. Di atasnya hutan menjadi hamparan daun yang naik turun. */
	private static final int SINGLE_TREES = 4;
	private static final int CANOPY = 7;

	private final int step;
	private final Map<Long, Relief.Tree> trees = new HashMap<>();

	/** height = blok teratas. under = blok di sisi petaknya. */
	public record Cell(int height, BlockState top, BlockState under) {}

	public Skyline(int step) {
		this.step = step;
	}

	/** x dan z = sudut petak. */
	public Cell at(int x, int z) {
		int px = x + step / 2, pz = z + step / 2, h = Relief.height(px, pz);
		if (h < Relief.SEA) {
			return new Cell(Relief.SEA, Blocks.WATER.defaultBlockState(), Blocks.WATER.defaultBlockState());
		}
		Relief.Ground ground = Relief.ground(px, pz, h);
		BlockState leaves = null;
		int top = h;
		if (ground == Relief.Ground.GRASS || ground == Relief.Ground.FOREST_FLOOR) {
			if (step <= SINGLE_TREES) {
				for (int cx = Math.floorDiv(px - 5, Relief.GROVE); cx <= Math.floorDiv(px + 5, Relief.GROVE); cx++) {
					for (int cz = Math.floorDiv(pz - 5, Relief.GROVE); cz <= Math.floorDiv(pz + 5, Relief.GROVE); cz++) {
						Relief.Tree t = tree(cx, cz);
						double d = t == null ? 99 : Math.hypot(px - t.x(), pz - t.z());
						for (int y = t == null || d > t.wide() ? 0 : t.top(); y > 1; y--) {
							if (d <= t.radius(y)) {
								if (t.base() + y > top) {
									top = t.base() + y;
									leaves = VistaGenerator.leaf(t.kind());
								}
								break;
							}
						}
					}
				}
			} else if (Relief.hash(x, z, 60) < Relief.forest(px, pz, h) * 1.1) {
				int kind = h > 104 ? 1 : 0;
				top = h + CANOPY + (int) (Relief.hash(x, z, 61) * (kind == 1 ? 8 : 4));
				leaves = VistaGenerator.leaf(kind);
			}
		}
		if (leaves != null) {
			return new Cell(top, leaves, leaves);
		}
		BlockState crop = VistaGenerator.crop(ground);
		BlockState under = switch (ground) {
			case STONE, SNOW -> Blocks.STONE.defaultBlockState();
			case SAND -> Blocks.SANDSTONE.defaultBlockState();
			// Di kota, sisi undakan tertutup dinding penahan
			default -> (Relief.far(Relief.KINGDOM, px, pz) < Relief.TIER[2] + 12 ? ModBlocks.PALE_BRICKS : Blocks.DIRT).defaultBlockState();
		};
		return new Cell(h, crop != null ? crop : VistaGenerator.top(ground, px, pz), under);
	}

	private Relief.Tree tree(int cx, int cz) {
		return trees.computeIfAbsent((long) cx << 32 | cz & 0xFFFFFFFFL, k -> Relief.tree(cx, cz));
	}
}
