package com.mineadd.vista;

import com.mineadd.registry.ModBlocks;
import com.mineadd.vista.Sketch.Pen;
import java.util.Random;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

/** Bagian-bagian bangunan. Di koordinat pena: y 0 = lapisan pertama di atas tanah, muka bangunan di z 0 menghadap -z. */
final class Builds {
	private static final Direction LEFT = Direction.WEST, RIGHT = Direction.EAST, FRONT = Direction.NORTH, BACK = Direction.SOUTH;
	private static final Block STONE = ModBlocks.PALE_BRICKS;

	private Builds() {}

	/** Bahan satu bangunan. */
	record Style(Block base, Block post, Block roof, Block roofStairs, Block roofSlab, Block edgeStairs, Block edgeSlab, Block planks) {
		static final Style THATCHED = new Style(ModBlocks.FIELD_STONE, Blocks.SPRUCE_LOG, ModBlocks.THATCH, ModBlocks.THATCH_STAIRS, ModBlocks.THATCH_SLAB, Blocks.SPRUCE_STAIRS, Blocks.SPRUCE_SLAB, Blocks.OAK_PLANKS);
		static final Style TILED = new Style(ModBlocks.FIELD_STONE, Blocks.DARK_OAK_LOG, ModBlocks.CLAY_TILES, ModBlocks.CLAY_TILES_STAIRS, ModBlocks.CLAY_TILES_SLAB, Blocks.DARK_OAK_STAIRS, Blocks.DARK_OAK_SLAB, Blocks.SPRUCE_PLANKS);
		static final Style NOBLE = new Style(STONE, Blocks.DARK_OAK_LOG, ModBlocks.SLATE_TILES, ModBlocks.SLATE_TILES_STAIRS, ModBlocks.SLATE_TILES_SLAB, Blocks.DARK_OAK_STAIRS, Blocks.DARK_OAK_SLAB, Blocks.SPRUCE_PLANKS);
	}

	/** Rumah rangka kayu: batu di bawah, plester di atas yang menjorok ke jalan, atap curam. w ganjil. */
	static void house(Pen p, int w, int d, int floors, Style s, Random random) {
		int c = w / 2;
		p.box(0, -4, 0, w - 1, -1, d - 1, s.base);
		p.clear(1, 0, 1, w - 2, floors * 4 + 1, d - 2);
		p.box(1, -1, 1, w - 2, -1, d - 2, s.planks);
		// Lantai bawah
		for (int y = 0; y < 4; y++) {
			outline(p, 0, y, 0, w - 1, d - 1, s.base.defaultBlockState());
		}
		for (int x : new int[] {0, w - 1}) {
			for (int z : new int[] {0, d - 1}) {
				p.box(x, 0, z, x, 3, z, s.post);
			}
		}
		int door = floors > 1 && w > 7 ? c - 2 : c;
		openings(p, w, d, s, door);
		// Lantai atas menjorok satu blok di muka dan belakang
		int out = floors > 1 ? 1 : 0, top = 4;
		if (floors > 1) {
			for (int x = 0; x < w; x += w - 1) {
				p.stair(x, 3, -1, s.edgeStairs, BACK, true);
				p.stair(x, 3, d, s.edgeStairs, FRONT, true);
			}
		}
		for (int f = 1; f < floors; f++) {
			beams(p, 0, top, -out, w - 1, d - 1 + out, s);
			p.box(1, top, 1 - out, w - 2, top, d - 2 + out, s.planks);
			facade(p, w, -out, top + 1, s, false);
			facade(p, w, d - 1 + out, top + 1, s, false);
			side(p, 0, -out, d - 1 + out, top + 1, s);
			side(p, w - 1, -out, d - 1 + out, top + 1, s);
			p.clear(1, top + 1, 1 - out, w - 2, top + 3, d - 2 + out);
			top += 4;
		}
		beams(p, 0, top, -out, w - 1, d - 1 + out, s);
		roof(p, w, -out, d - 1 + out, top + 1, s);
		// Cerobong berasap
		int cz = d / 2 + random.nextInt(3) - 1, cx = random.nextBoolean() ? 1 : w - 2, ridge = top + 1 + c;
		p.box(cx, 0, cz, cx, ridge + 1, cz, Blocks.BRICKS);
		p.set(cx, ridge + 2, cz, random.nextInt(3) == 0 ? Blocks.CAMPFIRE.defaultBlockState() : Blocks.BRICK_WALL.defaultBlockState());
		furnish(p, w, d, random);
		if (random.nextInt(3) > 0) {
			garden(p, w, d, door, random);
		}
	}

	private static void outline(Pen p, int x0, int y, int z0, int x1, int z1, BlockState state) {
		for (int x = x0; x <= x1; x++) {
			p.set(x, y, z0, state);
			p.set(x, y, z1, state);
		}
		for (int z = z0; z <= z1; z++) {
			p.set(x0, y, z, state);
			p.set(x1, y, z, state);
		}
	}

	private static void beams(Pen p, int x0, int y, int z0, int x1, int z1, Style s) {
		for (int z = z0; z <= z1; z++) {
			p.set(x0, y, z, Sketch.log(s.post, Axis.Z));
			p.set(x1, y, z, Sketch.log(s.post, Axis.Z));
		}
		for (int x = x0; x <= x1; x++) {
			p.set(x, y, z0, Sketch.log(s.post, Axis.X));
			p.set(x, y, z1, Sketch.log(s.post, Axis.X));
		}
	}

	private static void openings(Pen p, int w, int d, Style s, int door) {
		for (int i = 0; i < 2; i++) {
			p.set(door, i, 0, Blocks.SPRUCE_DOOR.defaultBlockState().setValue(DoorBlock.FACING, BACK).setValue(DoorBlock.HALF, i == 0 ? DoubleBlockHalf.LOWER : DoubleBlockHalf.UPPER));
		}
		p.stair(door, 2, -1, s.edgeStairs, BACK, false);
		p.slab(door - 1, 2, -1, s.edgeSlab, false);
		p.slab(door + 1, 2, -1, s.edgeSlab, false);
		for (int x : bays(w)) {
			if (Math.abs(x - door) > 1) {
				window(p, x, 1, 0, -1);
			}
			window(p, x, 1, d - 1, 1);
		}
		for (int z : bays(d)) {
			p.set(0, 1, z, ModBlocks.LATTICE_WINDOW);
			p.set(w - 1, 1, z, ModBlocks.LATTICE_WINDOW);
		}
	}

	/** Jendela dengan kotak bunga di luarnya. */
	private static void window(Pen p, int x, int y, int z, int out) {
		p.set(x, y, z, ModBlocks.LATTICE_WINDOW);
		p.fill(x, y - 1, z + out, Sketch.leaves(Blocks.FLOWERING_AZALEA_LEAVES));
	}

	/** Tengah tiap petak di antara tiang. */
	private static int[] bays(int length) {
		return length < 9 ? new int[] {2, length - 3} : length < 13 ? new int[] {2, length / 2, length - 3} : new int[] {2, 5, length - 6, length - 3};
	}

	private static BlockState frame(int i, int row, int length, Style s) {
		boolean post = i == 0 || i == length - 1;
		if (post) {
			return s.post.defaultBlockState();
		}
		for (int bay : bays(length)) {
			if (i == bay) {
				return (row == 1 ? ModBlocks.LATTICE_WINDOW : row == 0 ? ModBlocks.PLASTER_CROSS : ModBlocks.PLASTER).defaultBlockState();
			}
			if (Math.abs(i - bay) == 1 && row == 1 && length > 8) {
				return ModBlocks.PLASTER.defaultBlockState();
			}
		}
		return row == 1 ? ModBlocks.PLASTER.defaultBlockState() : (row == 0 ? ModBlocks.PLASTER_CROSS : ModBlocks.PLASTER).defaultBlockState();
	}

	private static void facade(Pen p, int w, int z, int y, Style s, boolean plain) {
		for (int x = 0; x < w; x++) {
			for (int row = 0; row < 3; row++) {
				p.set(x, y + row, z, plain ? s.base.defaultBlockState() : frame(x, row, w, s));
			}
		}
	}

	private static void side(Pen p, int x, int z0, int z1, int y, Style s) {
		for (int z = z0; z <= z1; z++) {
			for (int row = 0; row < 3; row++) {
				p.set(x, y + row, z, frame(z - z0, row, z1 - z0 + 1, s));
			}
		}
	}

	/** Atap pelana dengan bubungan sepanjang z. base = lapisan pertama di atas dinding. */
	static void roof(Pen p, int w, int z0, int z1, int base, Style s) {
		int c = w / 2;
		for (int z = z0 - 1; z <= z1 + 1; z++) {
			boolean edge = z < z0 || z > z1, gable = z == z0 || z == z1;
			for (int i = 0; i <= c; i++) {
				int y = base - 1 + i;
				Block stair = edge ? s.edgeStairs : s.roofStairs;
				p.stair(i - 1, y, z, stair, RIGHT, false);
				p.stair(w - i, y, z, stair, LEFT, false);
				if (edge) {
					p.stair(i, y, z, s.edgeStairs, LEFT, true);
					p.stair(w - 1 - i, y, z, s.edgeStairs, RIGHT, true);
				} else if (i > 0) {
					for (int x = i; x <= w - 1 - i; x++) {
						if (gable) {
							p.set(x, y, z, x == c && i == 2 ? ModBlocks.LATTICE_WINDOW : x == c || i == 1 && c > 3 && x % 2 == 0 ? s.post : ModBlocks.PLASTER);
						} else if (x == i || x == w - 1 - i) {
							p.set(x, y, z, s.roof);
						} else {
							p.set(x, y, z, Blocks.AIR);
						}
					}
				}
			}
			p.set(c, base - 1 + c, z, edge ? s.planks : s.roof);
			p.slab(c, base + c, z, edge ? s.edgeSlab : s.roofSlab, false);
		}
	}

	private static void furnish(Pen p, int w, int d, Random random) {
		p.set(1, 0, d - 2, Blocks.BARREL);
		p.set(2, 0, d - 2, Blocks.BARREL);
		p.set(1, 1, d - 2, Blocks.BARREL);
		p.set(w - 2, 0, d - 2, Blocks.BOOKSHELF);
		p.set(w - 2, 1, d - 2, Blocks.BOOKSHELF);
		p.set(w / 2, 0, d / 2, Blocks.SPRUCE_FENCE);
		p.set(w / 2, 1, d / 2, random.nextBoolean() ? Blocks.CARPET.pick(net.minecraft.world.item.DyeColor.BROWN) : Blocks.CARPET.pick(net.minecraft.world.item.DyeColor.GREEN));
		p.stair(w / 2, 0, d / 2 + 1, Blocks.SPRUCE_STAIRS, BACK, false);
		p.set(w / 2 + 1, 3, d / 2, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
		p.box(w / 2 + 1, 4, d / 2, w / 2 + 1, 4, d / 2, Blocks.SPRUCE_PLANKS);
	}

	private static void garden(Pen p, int w, int d, int door, Random random) {
		Block[] flowers = {Blocks.POPPY, Blocks.CORNFLOWER, Blocks.OXEYE_DAISY, Blocks.DANDELION, Blocks.ALLIUM};
		for (int z = 1; z < d - 1; z++) {
			if (random.nextInt(3) > 0) {
				p.fill(-1, 0, z, flowers[random.nextInt(flowers.length)].defaultBlockState());
			}
		}
		p.fill(w, 0, d - 2, Blocks.BARREL.defaultBlockState());
		p.fill(w, 0, d - 3, Blocks.HAY_BLOCK.defaultBlockState());
		p.fill(door + (random.nextBoolean() ? 2 : -2), 0, -1, Blocks.POTTED_FERN.defaultBlockState());
	}

	/** Menara bulat berdinding batu dengan atap kerucut. Isinya pejal: tidak ada pintunya, dan sisi dalam yang gelap tidak ikut digambar. cone 0 = puncaknya berpagar tembok. */
	static void tower(Pen p, int cx, int cz, double r, int h, int cone, Block roof, Block wall) {
		for (int y = -6; y < h; y++) {
			// Kaki melebar, seperti menara yang menahan berat
			double wide = r + (y < 1 ? 1 : 0) + (y >= h - 2 ? 1 : 0);
			p.disc(cx, y, cz, wide + 0.35, y < 0 ? -1 : r - 1.8, wall);
			if (y >= 0 && r > 1.8) {
				p.disc(cx, y, cz, r - 1.8, -1, Blocks.STONE);
			}
		}
		p.disc(cx, h - 3, cz, r + 1.35, r - 1.8, ModBlocks.PALE_TRIM);
		for (int y = 5; y < h - 5; y += 7) {
			int reach = (int) Math.round(r);
			for (int i = 0; i < 3; i++) {
				for (int side : new int[] {-1, 1}) {
					slit(p, cx + side * reach, y + i, cz);
					slit(p, cx, y + i, cz + side * reach);
				}
			}
		}
		p.disc(cx, h, cz, r + 1.35, -1, wall);
		if (cone == 0) {
			for (int x = (int) (cx - r - 2); x <= cx + r + 2; x++) {
				for (int z = (int) (cz - r - 2); z <= cz + r + 2; z++) {
					double far = Math.hypot(x - cx, z - cz);
					if (far <= r + 1.35 && far > r + 0.3 && Math.floorMod((int) Math.round(Math.atan2(z - cz, x - cx) * r / 1.5), 2) == 0) {
						p.set(x, h + 1, z, wall);
						p.slab(x, h + 2, z, ModBlocks.PALE_BRICKS_SLAB, false);
					}
				}
			}
			return;
		}
		cone(p, cx, h + 1, cz, r + 2.3, cone, roof);
	}

	private static void slit(Pen p, int x, int y, int z) {
		if (p.get(x, y, z) != null) {
			p.set(x, y, z, ModBlocks.LATTICE_WINDOW);
		}
	}

	/** Kerucut yang melandai di bibirnya lalu meruncing, berujung emas. */
	static void cone(Pen p, int cx, int y, int cz, double r, int h, Block roof) {
		for (int i = 0; i < h; i++) {
			double u = i / (double) h, wide = r * (0.86 * (1 - u) + 0.14 * Math.pow(1 - u, 5));
			p.disc(cx, y + i, cz, wide, -1, roof);
		}
		p.set(cx, y + h, cz, Blocks.GOLD_BLOCK);
		p.set(cx, y + h + 1, cz, Blocks.LIGHTNING_ROD.weathering().unaffected());
	}

	/** Bendera panjang di tiang, berkibar ke kanan. */
	static void flag(Pen p, int x, int y, int z, Block color) {
		p.box(x, y, z, x, y + 5, z, Blocks.SPRUCE_FENCE);
		for (int i = 1; i < 5; i++) {
			for (int j = 0; j < 3 - (i > 3 ? 1 : 0); j++) {
				p.set(x + i, y + 5 - j - (i > 2 ? 1 : 0), z, color);
			}
		}
	}

	/** Panji menempel di dinding yang menghadap -z, di depan z. */
	static void banner(Pen p, int x, int y, int z) {
		p.set(x, y, z, ModBlocks.ROYAL_BANNER);
		p.set(x, y - 1, z, ModBlocks.ROYAL_BANNER_TAIL);
	}

	/** Tembok melingkar dengan jalan di atasnya. Bagian y0 ke bawah tertanam di tanah. */
	static void ringWall(Pen p, double r, int thick, int y0, int h, Block wall) {
		int reach = (int) r + thick + 2;
		for (int x = -reach; x <= reach; x++) {
			for (int z = -reach; z <= reach; z++) {
				double d = Math.hypot(x, z);
				if (d < r || d > r + thick + 1) {
					continue;
				}
				boolean lip = d > r + thick, outer = d > r + thick - 1;
				int arc = Math.floorMod((int) Math.round(Math.atan2(z, x) * r), 4);
				if (lip) {
					// Bibir yang menonjol di atas, tempat gerigi berdiri
					p.set(x, y0 + h - 2, z, Relief.hash(x, z, 40) < 0.1 ? wall : ModBlocks.PALE_TRIM);
					p.set(x, y0 + h - 1, z, wall);
					p.set(x, y0 + h, z, wall);
					if (arc < 2) {
						p.set(x, y0 + h + 1, z, wall);
						p.slab(x, y0 + h + 2, z, ModBlocks.PALE_BRICKS_SLAB, false);
					}
					continue;
				}
				for (int y = y0 - 8; y < y0 + h; y++) {
					if (outer || d < r + 1 || y == y0 + h - 1 || y < y0) {
						p.set(x, y, z, y < y0 + 3 && Relief.hash(x, z, y) < 0.35 ? ModBlocks.MOSSY_PALE_BRICKS : wall);
					} else {
						p.set(x, y, z, Blocks.STONE);
					}
				}
			}
		}
	}

	/** Gerbang tembok: dua menara, lengkungan setinggi rise, jeruji terangkat, dan panji. Tengah pintu di x 0, muka di z 0. */
	static void gatehouse(Pen p, int half, int rise, int depth, int towerR, int towerH, Block roof) {
		int wide = half + towerR + 1;
		p.box(-half - 2, 0, 0, half + 2, rise + 8, depth, STONE);
		for (int x = -half; x <= half; x++) {
			int arch = rise - (Math.abs(x) == half ? 2 : Math.abs(x) == half - 1 ? 1 : 0);
			p.clear(x, 0, -2, x, arch - 1, depth + 2);
			for (int y = arch - 2; y < arch; y++) {
				p.set(x, y, 1, Blocks.IRON_BARS);
			}
			p.box(x, -1, -2, x, -1, depth + 2, ModBlocks.PAVING);
		}
		p.box(-half - 2, rise + 2, -1, half + 2, rise + 2, -1, ModBlocks.PALE_TRIM);
		for (int x = -half - 2; x <= half + 2; x++) {
			if (Math.floorMod(x, 3) < 2) {
				p.set(x, rise + 9, 0, STONE);
				p.set(x, rise + 9, depth, STONE);
			}
		}
		tower(p, -wide, 1, towerR, towerH, 0, roof, STONE);
		tower(p, wide, 1, towerR, towerH, 0, roof, STONE);
		cone(p, -wide, towerH + 1, 1, towerR + 0.4, towerR * 3, roof);
		cone(p, wide, towerH + 1, 1, towerR + 0.4, towerR * 3, roof);
		for (int x : new int[] {-1, 1}) {
			banner(p, x * (half - 1), rise + 6, -1);
		}
		p.box(0, rise + 4, 0, 0, rise + 6, 0, ModBlocks.LATTICE_WINDOW);
	}

	/** Balai besar, pejal seperti menara: dinding berpilar, jendela tinggi, atap dua kali lebih curam dari rumah. x dari -half sampai half. */
	static void hall(Pen p, int half, int length, int h, Block roof, Block roofStairs, boolean rose) {
		p.box(-half, -6, 0, half, -1, length - 1, STONE);
		for (int y = 0; y < h; y++) {
			p.box(-half + 1, y, 1, half - 1, y, length - 2, Blocks.STONE);
			outline(p, -half, y, 0, half, length - 1, (y == h - 1 || y == 5 ? ModBlocks.PALE_TRIM : STONE).defaultBlockState());
		}
		for (int z = 0; z < length; z++) {
			int bay = Math.floorMod(z, 6);
			for (int side : new int[] {-1, 1}) {
				if (bay == 0 || z == length - 1) {
					p.box(side * (half + 1), -6, z, side * (half + 1), h - 3, z, STONE);
					p.stair(side * (half + 1), h - 2, z, ModBlocks.PALE_BRICKS_STAIRS, side > 0 ? LEFT : RIGHT, false);
					p.box(side * (half + 2), -6, z, side * (half + 2), h / 2, z, STONE);
					p.stair(side * (half + 2), h / 2 + 1, z, ModBlocks.PALE_BRICKS_STAIRS, side > 0 ? LEFT : RIGHT, false);
				} else if (bay == 3 && z < length - 3) {
					p.box(side * half, 7, z, side * half, h - 4, z, ModBlocks.LATTICE_WINDOW);
				}
			}
		}
		steepRoof(p, half, 0, length - 1, h, roof, roofStairs);
		if (rose) {
			for (int x = -4; x <= 4; x++) {
				for (int y = -4; y <= 4; y++) {
					double d = Math.hypot(x, y);
					if (d < 4.6) {
						p.set(x, h - 5 + y, 0, d > 3.6 ? ModBlocks.PALE_TRIM : ModBlocks.LATTICE_WINDOW);
					}
				}
			}
			portal(p, 3, 9);
		}
	}

	/** Atap naik dua blok tiap satu blok ke dalam. */
	static void steepRoof(Pen p, int half, int z0, int z1, int base, Block roof, Block roofStairs) {
		for (int z = z0 - 1; z <= z1 + 1; z++) {
			boolean gable = z == z0 || z == z1, edge = z < z0 || z > z1;
			for (int i = 0; i <= half + 1; i++) {
				int x = half + 1 - i, y = base - 2 + i * 2;
				for (int side : new int[] {-1, 1}) {
					if (x > 0) {
						p.set(side * x, y, z, edge ? STONE : roof);
						p.stair(side * x, y + 1, z, edge ? ModBlocks.PALE_BRICKS_STAIRS : roofStairs, side > 0 ? LEFT : RIGHT, false);
					}
				}
				if (x == 0) {
					p.box(0, y, z, 0, y + 1, z, edge ? STONE : roof);
				} else if (!edge) {
					for (int inside = -x + 1; inside < x; inside++) {
						p.set(inside, y, z, gable ? STONE : Blocks.STONE);
						p.set(inside, y + 1, z, gable ? STONE : Blocks.STONE);
					}
				}
			}
			if (Math.floorMod(z - z0, 4) == 0 && !edge) {
				p.set(0, base + half * 2 + 2, z, Blocks.GOLD_BLOCK);
			}
		}
	}

	/** Pintu besar berbingkai lengkung di z 0. */
	private static void portal(Pen p, int half, int rise) {
		for (int x = -half - 1; x <= half + 1; x++) {
			int top = rise - Math.max(0, Math.abs(x) - 1);
			for (int y = 0; y <= top; y++) {
				boolean rim = Math.abs(x) > half || y > top - 1;
				p.set(x, y, 0, rim ? ModBlocks.PALE_TRIM.defaultBlockState() : Sketch.log(Blocks.STRIPPED_DARK_OAK_LOG, Axis.Y));
				if (rim) {
					p.set(x, y, -1, STONE);
				}
			}
		}
		p.set(-1, 3, 0, Blocks.GOLD_BLOCK);
		p.set(1, 3, 0, Blocks.GOLD_BLOCK);
	}

	/** Gereja dengan menara lonceng di mukanya. */
	static void church(Pen p, int half, int length, int h, int tower, Style s) {
		hall(p.at(0, 0, 5), half, length, h, s.roof, s.roofStairs, false);
		int r = Math.max(3, half - 2);
		p.box(-r, -6, 0, r, tower, r * 2, STONE);
		p.box(-r + 1, 0, 1, r - 1, tower - 8, r * 2 - 1, Blocks.STONE);
		p.clear(-r + 1, tower - 6, 1, r - 1, tower - 1, r * 2 - 1);
		portal(p, 1, 5);
		for (int x : new int[] {-r - 1, r + 1}) {
			for (int z : new int[] {0, r * 2}) {
				p.box(x, -6, z, x, tower - 6, z, STONE);
				p.slab(x, tower - 5, z, ModBlocks.PALE_BRICKS_SLAB, false);
			}
		}
		p.box(-r, h - 1, 0, r, h - 1, 0, ModBlocks.PALE_TRIM);
		// Ruang lonceng terbuka di empat sisi
		for (int y = tower - 6; y < tower - 1; y++) {
			for (int i = -1; i <= 1; i++) {
				p.set(i, y, 0, Blocks.AIR);
				p.set(i, y, r * 2, Blocks.AIR);
				p.set(-r, y, r + i, Blocks.AIR);
				p.set(r, y, r + i, Blocks.AIR);
			}
		}
		p.box(-r + 1, tower - 7, 1, r - 1, tower - 7, r * 2 - 1, Blocks.SPRUCE_PLANKS);
		p.set(0, tower - 3, r, Blocks.GOLD_BLOCK);
		p.set(0, tower - 2, r, Blocks.IRON_CHAIN);
		p.box(0, h - 6, 0, 0, h - 3, 0, ModBlocks.LATTICE_WINDOW);
		// Bibir atap persegi, lalu puncak lancip dengan menara kecil di tiap sudut
		p.box(-r - 1, tower + 1, -1, r + 1, tower + 1, r * 2 + 1, ModBlocks.PALE_TRIM);
		for (int x : new int[] {-r, r}) {
			for (int z : new int[] {0, r * 2}) {
				p.box(x, tower + 2, z, x, tower + 3, z, STONE);
				p.box(x, tower + 4, z, x, tower + 5, z, s.roof);
				p.slab(x, tower + 6, z, s.roofSlab, false);
			}
		}
		cone(p, 0, tower + 2, r, r + 0.7, r * 5 + 2, s.roof);
	}

	/** Kincir angin: menara batu mengecil ke atas, topi atap, dan empat baling-baling di muka. */
	static void windmill(Pen p) {
		for (int y = -5; y < 17; y++) {
			double r = 5.6 - Math.max(0, y) * 0.12;
			p.disc(0, y, 0, r, y < 0 ? -1 : r - 1.6, y < 6 ? ModBlocks.FIELD_STONE : y == 6 || y == 16 ? Blocks.SPRUCE_PLANKS : ModBlocks.PLASTER);
		}
		for (int y : new int[] {2, 9, 13}) {
			for (int side : new int[] {-1, 1}) {
				p.set(side * (y < 6 ? 5 : 4), y, 0, ModBlocks.LATTICE_WINDOW);
			}
		}
		for (int i = 0; i < 2; i++) {
			p.set(0, i, -5, Blocks.SPRUCE_DOOR.defaultBlockState().setValue(DoorBlock.FACING, BACK).setValue(DoorBlock.HALF, i == 0 ? DoubleBlockHalf.LOWER : DoubleBlockHalf.UPPER));
			p.set(0, i, -6, Blocks.AIR);
		}
		cone(p, 0, 17, 0, 5.4, 8, ModBlocks.THATCH);
		p.box(0, 14, -7, 0, 14, -3, Blocks.STRIPPED_SPRUCE_LOG);
		p.set(0, 14, -8, Blocks.DARK_OAK_PLANKS);
		for (int arm = 0; arm < 4; arm++) {
			// Sedikit miring supaya tidak terlihat seperti salib
			double a = Math.PI / 2 * arm + 0.42, ax = Math.cos(a), ay = Math.sin(a);
			for (double t = 1; t < 12; t += 0.5) {
				p.set((int) Math.round(ax * t), 14 + (int) Math.round(ay * t), -7, Blocks.DARK_OAK_PLANKS);
				if (t > 3) {
					for (int k = 1; k < 4; k++) {
						p.fill((int) Math.round(ax * t - ay * k), 14 + (int) Math.round(ay * t + ax * k), -7, Blocks.WOOL.pick(net.minecraft.world.item.DyeColor.WHITE).defaultBlockState());
					}
				}
			}
		}
	}

	static void well(Pen p) {
		p.box(-1, -3, -1, 1, 0, 1, ModBlocks.FIELD_STONE);
		p.set(0, 0, 0, Blocks.WATER);
		for (int x : new int[] {-1, 1}) {
			for (int z : new int[] {-1, 1}) {
				p.box(x, 1, z, x, 2, z, Blocks.SPRUCE_FENCE);
			}
		}
		for (int z = -2; z <= 2; z++) {
			p.stair(-2, 3, z, ModBlocks.CLAY_TILES_STAIRS, RIGHT, false);
			p.stair(2, 3, z, ModBlocks.CLAY_TILES_STAIRS, LEFT, false);
			p.stair(-1, 4, z, ModBlocks.CLAY_TILES_STAIRS, RIGHT, false);
			p.stair(1, 4, z, ModBlocks.CLAY_TILES_STAIRS, LEFT, false);
			p.box(-1, 3, z, 1, 3, z, Blocks.SPRUCE_PLANKS);
			p.set(0, 4, z, ModBlocks.CLAY_TILES);
			p.slab(0, 5, z, ModBlocks.CLAY_TILES_SLAB, false);
		}
	}

	/** Kios pasar dengan tenda bergaris. */
	static void stall(Pen p, Block color, Random random) {
		for (int x : new int[] {0, 4}) {
			p.box(x, 0, 0, x, 2, 0, Blocks.SPRUCE_FENCE);
			p.box(x, 0, 2, x, 3, 2, Blocks.SPRUCE_FENCE);
		}
		Block[] goods = {Blocks.PUMPKIN, Blocks.MELON, Blocks.HAY_BLOCK, Blocks.BARREL, Blocks.COMPOSTER};
		for (int x = 1; x < 4; x++) {
			p.slab(x, 0, 0, Blocks.SPRUCE_SLAB, true);
			p.set(x, 0, 2, goods[random.nextInt(goods.length)]);
		}
		p.set(1, 1, 0, Blocks.POTTED_POPPY);
		p.set(3, 1, 0, Blocks.POTTED_CORNFLOWER);
		for (int x = 0; x < 5; x++) {
			Block cloth = x % 2 == 0 ? color : Blocks.WOOL.pick(net.minecraft.world.item.DyeColor.WHITE);
			p.set(x, 3, 0, cloth);
			p.set(x, 3, 1, cloth);
			p.set(x, 4, 1, cloth);
			p.set(x, 4, 2, cloth);
		}
	}

	/** Gapura kayu di ujung desa. Jalannya lewat di x -3..3. */
	static void arch(Pen p) {
		for (int side : new int[] {-1, 1}) {
			p.box(side * 5, -3, 0, side * 5, 0, 1, ModBlocks.FIELD_STONE);
			p.box(side * 5, 1, 0, side * 5, 6, 0, Blocks.SPRUCE_LOG);
			p.stair(side * 4, 6, 0, Blocks.SPRUCE_STAIRS, side > 0 ? RIGHT : LEFT, true);
			p.set(side * 3, 5, 0, Blocks.AIR);
			p.set(side * 2, 6, 0, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
			for (int i = 6; i < 12; i++) {
				p.set(side * i, 0, 0, Blocks.SPRUCE_FENCE);
			}
		}
		for (int x = -7; x <= 7; x++) {
			p.set(x, 7, 0, Sketch.log(Blocks.SPRUCE_LOG, Axis.X));
			p.stair(x, 8, -1, ModBlocks.THATCH_STAIRS, BACK, false);
			p.stair(x, 8, 1, ModBlocks.THATCH_STAIRS, FRONT, false);
			p.set(x, 8, 0, ModBlocks.THATCH);
			p.slab(x, 9, 0, ModBlocks.THATCH_SLAB, false);
		}
	}

	/** Lumbung kayu terbuka berisi jerami. */
	static void barn(Pen p) {
		Style s = Style.THATCHED;
		p.box(0, -4, 0, 10, -1, 13, s.base);
		for (int y = 0; y < 5; y++) {
			outline(p, 0, y, 0, 10, 13, (y == 0 ? ModBlocks.FIELD_STONE : Blocks.SPRUCE_PLANKS).defaultBlockState());
		}
		for (int x : new int[] {0, 10}) {
			for (int z : new int[] {0, 4, 9, 13}) {
				p.box(x, 0, z, x, 4, z, s.post);
			}
		}
		p.clear(3, 0, 0, 7, 3, 0);
		beams(p, 0, 5, 0, 10, 13, s);
		roof(p, 11, 0, 13, 6, s);
		p.box(1, 0, 8, 9, 1, 12, Blocks.HAY_BLOCK);
		p.box(2, 2, 10, 8, 2, 12, Blocks.HAY_BLOCK);
	}

	/** Pohon ek besar di tengah lapangan. */
	static void greatOak(Pen p) {
		for (int y = -2; y < 9; y++) {
			p.disc(0, y, 0, y < 1 ? 2.3 : 1.3, -1, Blocks.OAK_WOOD);
		}
		double[][] crowns = {{0, 13, 0, 5.4}, {-4, 10, 1, 4}, {4, 11, -2, 4.2}, {1, 10, 5, 3.8}, {-1, 11, -5, 3.9}};
		for (double[] crown : crowns) {
			for (double t = 0; t < 1; t += 0.08) {
				p.set((int) Math.round(crown[0] * t), 7 + (int) Math.round((crown[1] - 7) * t), (int) Math.round(crown[2] * t), Blocks.OAK_WOOD);
			}
			int r = (int) crown[3] + 1;
			for (int x = -r; x <= r; x++) {
				for (int y = -r; y <= r; y++) {
					for (int z = -r; z <= r; z++) {
						if (Math.sqrt(x * x + y * y * 1.7 + z * z) + Relief.hash(x, z, y) * 0.9 < crown[3]) {
							p.fill((int) crown[0] + x, (int) crown[1] + y, (int) crown[2] + z, Sketch.leaves(Blocks.OAK_LEAVES));
						}
					}
				}
			}
		}
	}

	/** Pohon kecil untuk taman kota. */
	static void sapling(Pen p, Random random) {
		int trunk = 4 + random.nextInt(2);
		p.box(0, 0, 0, 0, trunk, 0, Blocks.OAK_LOG);
		for (int x = -2; x <= 2; x++) {
			for (int y = -1; y <= 2; y++) {
				for (int z = -2; z <= 2; z++) {
					if (Math.sqrt(x * x + y * y + z * z) + random.nextDouble() * 0.7 < 2.7) {
						p.fill(x, trunk + y, z, Sketch.leaves(Blocks.OAK_LEAVES));
					}
				}
			}
		}
	}

	/** Kapal layar bertiang dua; haluannya ke -z, garis airnya di y 0. */
	static void ship(Pen p, Block sail) {
		for (int z = -13; z <= 13; z++) {
			double u = (z + 13) / 26.0, wide = 4.2 * Math.sqrt(Math.sin(Math.PI * Math.min(1, u * 0.72 + 0.12)));
			int deck = 2 + (int) Math.round(4 * Math.pow(Math.abs(z) / 13.0, 3));
			for (int y = -2; y <= deck + 1; y++) {
				double w = wide * (y < 0 ? 0.55 + 0.2 * (y + 2) : 1);
				for (int x = (int) -Math.ceil(w); x <= Math.ceil(w); x++) {
					if (Math.abs(x) <= w && (y <= deck - 1 || Math.abs(x) > w - 1)) {
						p.set(x, y, z, y == deck - 1 && Math.abs(x) <= w - 1 ? Blocks.OAK_PLANKS : y == deck + 1 || y == 1 ? Blocks.DARK_OAK_PLANKS : Blocks.SPRUCE_PLANKS);
					}
				}
			}
		}
		for (int mast : new int[] {-5, 5}) {
			int tall = mast < 0 ? 21 : 18;
			p.box(0, 2, mast, 0, tall, mast, Blocks.STRIPPED_SPRUCE_LOG);
			for (int part = 0; part < 2; part++) {
				int top = tall - 2 - part * 7, wide = 4 + part;
				p.box(-wide - 1, top, mast, wide + 1, top, mast, Sketch.log(Blocks.SPRUCE_LOG, Axis.X));
				for (int y = 1; y < 6; y++) {
					// Layar menggembung ke depan
					int belly = y == 1 || y == 5 ? 1 : 2;
					p.box(-wide, top - y, mast - belly, wide, top - y, mast - belly, sail);
				}
			}
			flag(p, 0, tall - 3, mast, Blocks.WOOL.pick(net.minecraft.world.item.DyeColor.BLUE));
		}
	}

	static void lighthouse(Pen p) {
		tower(p, 0, 0, 4, 30, 0, ModBlocks.CLAY_TILES, STONE);
		p.disc(0, 31, 0, 2.3, -1, Blocks.SEA_LANTERN);
		p.disc(0, 32, 0, 2.3, -1, Blocks.SEA_LANTERN);
		p.disc(0, 33, 0, 2.3, -1, Blocks.SEA_LANTERN);
		cone(p, 0, 34, 0, 4, 7, ModBlocks.CLAY_TILES);
	}

	/** Dermaga kayu ke arah -z. */
	static void pier(Pen p, int length) {
		for (int z = 0; z > -length; z--) {
			for (int x = -2; x <= 2; x++) {
				p.slab(x, 1, z, Blocks.SPRUCE_SLAB, true);
			}
			if (z % 5 == 0) {
				p.box(-3, -6, z, -3, 2, z, Blocks.SPRUCE_LOG);
				p.box(3, -6, z, 3, 2, z, Blocks.SPRUCE_LOG);
				p.set(z % 10 == 0 ? 3 : -3, 3, z, Blocks.LANTERN);
			}
		}
		p.set(1, 2, -length + 2, Blocks.BARREL);
		p.set(-1, 2, -length + 4, Blocks.BARREL);
	}
}
