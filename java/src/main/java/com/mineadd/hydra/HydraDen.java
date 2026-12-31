package com.mineadd.hydra;

import com.mineadd.registry.ModBlocks;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.List;
import java.util.Random;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;

/**
 * Rumah alami bos penjaga di arenanya: akar, jaring, liang, karang, atau rangka yang tumbuh dari dinding dan langit-langit.
 * Isinya dihitung sekali per lantai sebagai kumpulan gumpalan, lalu tiap potongan menggambar bagiannya sendiri. Tengah arena
 * tetap kosong setinggi HEADROOM, supaya jurus bos tidak terhalang; yang berdiri di lantai hanya di tepi.
 */
final class HydraDen {
	/** Di atas jalan dan tengah arena hanya boleh ada isi setinggi ini dari lantai. */
	private static final int HEADROOM = 9;
	/** Mulut lorong dibiarkan terbuka selebar ini ke kiri dan kanan, dalam radian. */
	private static final double MOUTH = 0.42;
	/** Sejauh ini dasar laut turun di bawah gerbangnya, dan dari mana lerengnya mulai dan berakhir. */
	private static final int SINK = 17;
	private static final double SHELF = 0.95, SEABED = 0.42;

	/** null = biarkan kosong. */
	private interface Paint {
		Block at(int x, int y, int z);
	}

	/** Gumpalan lonjong. Bagian di bawah cut dibuang, untuk payung jamur. */
	private record Blob(double x, double y, double z, double r, double tall, double cut, Paint paint) {}

	/** Liang cacing: menembus dinding lalu buntu. */
	private record Burrow(Vec3 from, Vec3 bend, Vec3 to, double r) {}

	interface Setter {
		void set(int x, int y, int z, Block block);
	}

	private final HydraShape shape;
	private final HydraZone zone;
	private final double cx, cz, radius;
	/** Isinya ikut membesar bersama arenanya. */
	private final double big;
	private final int base;
	/** Arah tiap lorong yang bermuara di sini. */
	private final double[] mouths;
	private final List<Burrow> burrows = new ArrayList<>();
	private List<Blob> blobs;
	/** Ruang yang terendam: semua yang tersambung ke tengah arena tanpa melewati gerbang. Petaknya selebar span dari sudut wetX, wetZ. */
	private BitSet wet;
	private int wetX, wetZ, span;
	private Random random;
	private HydraShape.Area area;

	HydraDen(HydraShape shape, HydraZone zone, double[] mouths) {
		this.shape = shape;
		this.zone = zone;
		this.mouths = mouths;
		cx = shape.exit.getX() + 0.5;
		cz = shape.exit.getZ() + 0.5;
		base = shape.exit.getY();
		radius = shape.arena;
		big = Math.clamp(radius / 28, 1, 1.9);
		if (zone == HydraZone.TERRA) {
			Random r = new Random(shape.seed ^ 77);
			for (double a : spots(9, r)) {
				double rise = 9 + r.nextDouble() * 12, turn = a + (r.nextDouble() - 0.5) * 0.5;
				burrows.add(new Burrow(at(a, radius * 0.7, rise), at(a, radius * 1.02, rise + 1), at(turn, radius * 1.02 + 11, rise + 4), 4.4 + r.nextDouble() * 1.8));
			}
		}
	}

	/** Tinggi ruangan dibanding arena biasa: pusaran badai perlu cerobong, bayangan suka langit-langit rendah. */
	static double height(HydraZone zone) {
		return switch (zone) {
			case STORM -> 1.45;
			case SCALES, VENOM -> 1.2;
			case TIDE -> 1.1;
			case UMBRA -> 0.85;
			default -> 1;
		};
	}

	/** Parit berisi cairan yang melingkari arena. */
	static boolean hasMoat(HydraZone zone) {
		return zone == HydraZone.EMBER;
	}

	/** Seluruh arenanya laut, dari dasar sampai langit-langit. */
	static boolean isFlooded(HydraZone zone) {
		return zone == HydraZone.TIDE;
	}

	/** Sedalam ini pusat arenanya di bawah lorong yang menuju ke sana. */
	static int sink(HydraZone zone) {
		return isFlooded(zone) ? SINK : 0;
	}

	private double far(double x, double z) {
		return Math.hypot(x + 0.5 - cx, z + 0.5 - cz) / radius;
	}

	private Vec3 at(double angle, double far, double up) {
		return new Vec3(cx + Math.cos(angle) * far, base + up, cz + Math.sin(angle) * far);
	}

	/** Arah yang tersebar rata, kecuali yang menghadap mulut lorong. */
	private List<Double> spots(int count, Random r) {
		List<Double> out = new ArrayList<>();
		double turn = r.nextDouble() * Math.PI * 2;
		for (int i = 0; i < count; i++) {
			double a = turn + Math.PI * 2 * (i + (r.nextDouble() - 0.5) * 0.5) / count;
			if (isAwayFromMouths(a)) {
				out.add(a);
			}
		}
		return out;
	}

	private boolean isAwayFromMouths(double a) {
		for (double m : mouths) {
			if (Math.abs(Math.IEEEremainder(a - m, Math.PI * 2)) < MOUTH) {
				return false;
			}
		}
		return true;
	}

	// ---------- bentuk ----------

	void carve(HydraShape.Column c, int x, int z) {
		if (isFlooded(zone) && c.floor > 0) {
			// Lereng landas benua: rata di depan gerbang, lalu jatuh ke dasar laut
			// Garis tingginya berliku dan ada bukit pasir, supaya tidak seperti tangga melingkar
			double d = far(x, z) + (shape.noise(x, 41, z, 11) - 0.5) * 0.2, t = Mth.smoothstep((float) Math.clamp((SHELF - d) / (SHELF - SEABED), 0, 1));
			int deep = (int) Math.round(t * (SINK - 3 * shape.noise(x, 42, z, 13)));
			for (int i = 1; i <= deep; i++) {
				c.open(c.floor - i);
			}
			c.floor -= deep;
		}
		if (burrows.isEmpty() || far(x, z) > 1.8) {
			return;
		}
		for (int y = base + 3; y < base + 40; y++) {
			if (burrow(x, y, z) < 0) {
				c.open(y);
			}
		}
	}

	/** Terisi air laut. */
	boolean isWet(int x, int y, int z) {
		if (!isFlooded(zone) || y < 0 || y >= HydraShape.HEIGHT) {
			return false;
		}
		BitSet sea = sea();
		int gx = x - wetX, gz = z - wetZ;
		return gx >= 0 && gz >= 0 && gx < span && gz < span && sea.get((gz * span + gx) * HydraShape.HEIGHT + y);
	}

	private synchronized BitSet sea() {
		if (wet != null) {
			return wet;
		}
		int reach = (int) (radius * 1.35) + 24, high = HydraShape.HEIGHT;
		span = reach * 2 + 1;
		wetX = shape.exit.getX() - reach;
		wetZ = shape.exit.getZ() - reach;
		BitSet open = new BitSet(span * span * high), sea = new BitSet(span * span * high);
		HydraShape.Area area = shape.area(wetX, wetZ, wetX + span, wetZ + span);
		for (int gz = 0; gz < span; gz++) {
			for (int gx = 0; gx < span; gx++) {
				int x = wetX + gx, z = wetZ + gz;
				if (Math.hypot(gx - reach, gz - reach) >= reach || shape.gates().stream().anyMatch(g -> HydraGates.isBehind(g, x, z))) {
					continue;
				}
				HydraShape.Column c = area.column(x, z);
				for (int y = c.hole ? c.floor : 0; y < high; y++) {
					if (c.isOpen(y)) {
						open.set((gz * span + gx) * high + y);
					}
				}
			}
		}
		ArrayDeque<Integer> queue = new ArrayDeque<>();
		int first = (reach * span + reach) * high + area.column(shape.exit.getX(), shape.exit.getZ()).floor + 2;
		int[] steps = {1, -1, high, -high, span * high, -span * high};
		sea.set(first);
		queue.add(first);
		while (!queue.isEmpty()) {
			int at = queue.poll();
			for (int step : steps) {
				// Kolom di tepi petak selalu tertutup, jadi langkahnya tidak pernah melompati tepi
				int to = at + step;
				if (to >= 0 && open.get(to) && !sea.get(to)) {
					sea.set(to);
					queue.add(to);
				}
			}
		}
		wet = sea;
		return wet;
	}

	/** Jarak ke dinding liang terdekat, negatif di dalamnya. */
	private double burrow(int x, int y, int z) {
		double best = 99;
		for (Burrow b : burrows) {
			if (Math.abs(x - b.bend.x) + Math.abs(z - b.bend.z) > radius * 0.35 + 34) {
				continue;
			}
			for (double t = 0; t <= 1; t += 0.08) {
				Vec3 p = curve(b.from, b.bend, b.to, t);
				best = Math.min(best, Math.sqrt(p.distanceToSqr(x + 0.5, y + 0.5, z + 0.5)) - b.r * (1 - t * 0.25));
			}
		}
		return best;
	}

	private static Vec3 curve(Vec3 a, Vec3 b, Vec3 c, double t) {
		return a.scale((1 - t) * (1 - t)).add(b.scale(2 * t * (1 - t))).add(c.scale(t * t));
	}

	// ---------- lantai dan dinding ----------

	/** Blok pengganti untuk batu yang terlihat, null = batu zonanya. ground = permukaan yang diinjak. */
	Block surface(int x, int y, int z, boolean ground) {
		double d = far(x, z);
		if (d > 1.7) {
			return null;
		}
		double patch = shape.noise(x + 90, 3, z, 9), a = Math.atan2(z + 0.5 - cz, x + 0.5 - cx), grain = shape.hash(x, y + 5, z);
		// Tepinya memudar, bukan garis potong
		boolean near = d < 1.12 + (patch - 0.5) * 0.5;
		if (!ground) {
			return switch (zone) {
				case TERRA -> burrow(x, y, z) < 1.8 ? ModBlocks.BURROW_WALL : null;
				case MOSS -> near && shape.noise(x, y + 20, z, 7) > 0.66 ? ModBlocks.SILK_BLOCK : null;
				case FROST -> near && shape.noise(x, y + 20, z, 9) > 0.52 ? ModBlocks.RIME_ICE : null;
				case UMBRA -> near && shape.noise(x, y / 3, z, 7) > 0.4 ? ModBlocks.HOLLOW_STONE : null;
				default -> null;
			};
		}
		if (!near) {
			return null;
		}
		double wobble = (shape.noise(x, 8, z, 7) - 0.5) * 2, blocks = d * radius;
		return switch (zone) {
			// Akar menjalar di tanah dari pusat ke dinding
			case ROOTS -> line(a + wobble * 0.22, 11) * blocks < 0.9 + d && blocks > 4 ? ModBlocks.ANCIENT_ROOT : null;
			// Jaring raksasa di lantai: jari-jari dan lingkaran yang putus-putus
			case MOSS -> patch > 0.72 || patch > 0.3 && (line(a, 14) * blocks < 0.6 || Math.abs(Math.IEEEremainder(blocks + 0.8 * Math.cos(14 * a), 7)) < 0.55) ? ModBlocks.SILK_BLOCK : null;
			// Bekas badan cacing yang melingkar-lingkar
			case TERRA -> Math.abs(Math.IEEEremainder(blocks + a / (Math.PI * 2) * 9 + wobble * 1.4, 9)) < 1.6 ? ModBlocks.BURROW_WALL : patch > 0.74 ? ModBlocks.BONE_DUST : null;
			case TIDE -> grain < 0.005 ? ModBlocks.PEARL : patch > 0.42 || d > 0.62 ? ModBlocks.SHELL_GRIT : null;
			case VENOM -> Math.abs(shape.noise(x, 31, z, 12) - 0.5) < 0.014 ? ModBlocks.SHROOM_GILL : patch > 0.62 ? ModBlocks.SHROOM_CAP : null;
			case FROST -> patch > 0.6 ? ModBlocks.RIME_ICE : patch < 0.5 ? ModBlocks.RIME_SNOW : null;
			// Bekas sambaran yang bercabang dari pusat
			case STORM -> line(a + wobble * 0.45 + (shape.noise(x, 9, z, 3) - 0.5) * 0.25, 7) * blocks < 0.55 && blocks > 6 ? ModBlocks.STORM_GLASS : null;
			case EMBER -> Math.abs(shape.noise(x, 32, z, 14) - 0.5) < 0.016 ? ModBlocks.EMBER_GLOW : patch > 0.32 ? ModBlocks.ASH_FLOOR : null;
			// Gerhana: cincin tipis yang menyala di tengah tanah hitam
			case UMBRA -> Math.abs(blocks + wobble - radius * 0.52) < 0.7 ? ModBlocks.UMBRA_GLOW : blocks + wobble < radius * 0.52 || patch > 0.6 ? ModBlocks.HOLLOW_STONE : null;
			case SCALES -> patch > 0.45 ? ModBlocks.BONE_DUST : grain < 0.03 ? ModBlocks.OLD_BONE : null;
		};
	}

	/** Jarak sudut ke jari-jari terdekat dari sekian yang tersebar rata. */
	private static double line(double a, int count) {
		double step = Math.PI * 2 / count;
		return Math.abs(Math.IEEEremainder(a, step));
	}

	/** Yang menjuntai dari langit-langit sarang, null = seperti lantai biasa. */
	Block hanging(int x, int z) {
		return zone == HydraZone.MOSS && far(x, z) < 1.1 ? ModBlocks.SILK_STRAND : null;
	}

	/** Batu besar acak tidak tumbuh di lantai sarang, karena isinya sudah diatur di sini. */
	boolean isInside(int x, int z) {
		return far(x, z) < 1.15;
	}

	// ---------- isi ----------

	/** Gambar bagian sarang yang ada di potongan 16x16 ini. */
	void paint(int x0, int z0, HydraShape.Area columns, Setter out) {
		double reach = radius * 1.6 + 12;
		if (x0 > cx + reach || x0 + 15 < cx - reach || z0 > cz + reach || z0 + 15 < cz - reach) {
			return;
		}
		for (Blob b : blobs()) {
			int fromX = Math.max(x0, Mth.floor(b.x - b.r - 1)), toX = Math.min(x0 + 15, Mth.floor(b.x + b.r + 1));
			int fromZ = Math.max(z0, Mth.floor(b.z - b.r - 1)), toZ = Math.min(z0 + 15, Mth.floor(b.z + b.r + 1));
			for (int x = fromX; x <= toX; x++) {
				for (int z = fromZ; z <= toZ; z++) {
					HydraShape.Column c = columns.column(x, z);
					for (int y = Mth.floor(Math.max(b.cut, b.y - b.tall - 1)); y <= b.y + b.tall + 1; y++) {
						if (!c.isOpen(y) || c.hole || c.floor < 0 || !c.clear && y < c.floor + HEADROOM) {
							continue;
						}
						double dx = (x + 0.5 - b.x) / b.r, dy = (y + 0.5 - b.y) / b.tall, dz = (z + 0.5 - b.z) / b.r;
						// Yang kecil dibiarkan mulus supaya garis tipis tidak putus
						double rough = b.r > 1.5 ? (shape.noise(x, y, z, 3) - 0.5) * 0.7 : 0;
						if (dx * dx + dy * dy + dz * dz + rough < 1) {
							Block block = b.paint.at(x, y, z);
							if (block != null && (block != ModBlocks.ABYSS_KELP || isWet(x, y, z))) {
								out.set(x, y, z, block);
							}
						}
					}
				}
			}
		}
	}

	int size() {
		return blobs().size();
	}

	private synchronized List<Blob> blobs() {
		if (blobs == null) {
			blobs = new ArrayList<>();
			random = new Random(shape.seed ^ 4242);
			int reach = (int) (radius * 1.6) + 4, x = (int) cx, z = (int) cz;
			area = shape.area(x - reach, z - reach, x + reach, z + reach);
			switch (zone) {
				case ROOTS -> roots();
				case MOSS -> webs();
				case TERRA -> burrowLips();
				case TIDE -> reef();
				case VENOM -> mushrooms();
				case FROST -> ice();
				case STORM -> vortex();
				case EMBER -> molts();
				case UMBRA -> figures();
				case SCALES -> grave();
			}
			area = null;
		}
		return blobs;
	}

	private double roll(double from, double to) {
		return from + random.nextDouble() * (to - from);
	}

	/** Jarak dari pusat ke dinding di arah ini, diukur setinggi kepala. */
	private double wall(double angle) {
		double far = radius * 0.6;
		while (far < radius * 1.4) {
			HydraShape.Column c = area.column(Mth.floor(cx + Math.cos(angle) * far), Mth.floor(cz + Math.sin(angle) * far));
			if (c.floor < 0 || !c.isOpen(c.floor + 3)) {
				break;
			}
			far++;
		}
		return far;
	}

	/** Titik di lantai, sejauh ini dari pusat, atau lebih ke luar kalau di sana masih harus kosong. */
	private Vec3 ground(double angle, double far) {
		double wall = wall(angle);
		HydraShape.Column c = null;
		Vec3 p = null;
		for (double d = Math.min(far, wall - 1); d < wall; d++) {
			p = at(angle, d, 0);
			c = area.column(Mth.floor(p.x), Mth.floor(p.z));
			if (c.clear) {
				break;
			}
		}
		return new Vec3(p.x, c.floor < 0 ? base : c.floor, p.z);
	}

	/** Arah yang kaki dindingnya boleh ditempati. */
	private List<Double> feet(int count) {
		return spots(count, random).stream().filter(a -> {
			Vec3 p = at(a, wall(a) - 1.5, 0);
			HydraShape.Column c = area.column(Mth.floor(p.x), Mth.floor(p.z));
			return c.clear && c.floor > 0;
		}).toList();
	}

	/** Titik di langit-langit, sejauh ini dari pusat. */
	private Vec3 roof(double angle, double far) {
		Vec3 p = at(angle, far, 0);
		HydraShape.Column c = area.column(Mth.floor(p.x), Mth.floor(p.z));
		return new Vec3(p.x, c.floor < 0 ? base + 12 : c.ceiling() + 1, p.z);
	}

	private void ball(Vec3 p, double r, double tall, Paint paint) {
		blobs.add(new Blob(p.x, p.y, p.z, r, tall, -99, paint));
	}

	private void cord(Vec3 a, Vec3 bend, Vec3 b, double r0, double r1, Paint paint) {
		int n = (int) Math.ceil((a.distanceTo(bend) + bend.distanceTo(b)) / Math.max(0.5, Math.min(r0, r1) * 0.6));
		for (int i = 0; i <= n; i++) {
			double t = (double) i / n, r = Math.max(0.55, Mth.lerp(t, r0, r1));
			ball(curve(a, bend, b, t), r, r, paint);
		}
	}

	private static Paint plain(Block block) {
		return (x, y, z) -> block;
	}

	/** Sebagian kecil bloknya diganti blok lain, berkelompok. */
	private Paint mixed(Block block, Block spot, double share) {
		return (x, y, z) -> shape.noise(x, y + 400, z, 4) < share ? spot : block;
	}

	/** 10, Penjaga Akar: di bawah pohon purba. Akar tunggangnya menembus langit-langit dan cabangnya turun sampai ke dinding. */
	private void roots() {
		Paint bark = mixed(ModBlocks.ANCIENT_ROOT, zone.glow, 0.2);
		Vec3 crown = roof(0, 0);
		double drop = Math.max(HEADROOM + 6, (crown.y - base) * 0.62);
		cord(crown.add(0, 3, 0), new Vec3(cx + 3, base + drop + 5, cz - 2), new Vec3(cx, base + drop, cz), radius * 0.2, 1.2, bark);
		for (double a : spots(13, random)) {
			double wall = wall(a), thick = roll(1.7, 3) * big;
			Vec3 foot = ground(a, wall - roll(1, 4)), top = roof(a + roll(-0.3, 0.3), radius * roll(0.1, 0.25));
			Vec3 bend = at(a + roll(-0.25, 0.25), wall * 0.95, crown.y - base);
			if (!area.column(Mth.floor(foot.x), Mth.floor(foot.z)).clear) {
				foot = at(a, wall + 2, HEADROOM + 4); // dindingnya terlalu dekat, jadi akarnya masuk ke dinding di atas kepala
			}
			cord(top, bend, foot.add(0, -2, 0), thick, thick * 0.75, bark);
			// Cabang yang menjalar di tanah
			for (int i = 0; i < (foot.y < base + HEADROOM ? 2 : 0); i++) {
				double turn = a + roll(0.15, 0.4) * (i * 2 - 1);
				Vec3 end = ground(turn, wall(turn) - roll(2, 5));
				cord(foot.add(0, 3, 0), foot.lerp(end, 0.5).add(0, roll(2, 6), 0), end.add(0, -2, 0), thick * 0.6, 0.8, bark);
			}
			// Akar rambut
			Vec3 hair = curve(top, bend, foot, roll(0.2, 0.45));
			cord(hair, hair.add(roll(-2, 2), -4, roll(-2, 2)), hair.add(roll(-2, 2), -roll(6, 10), roll(-2, 2)), 0.9, 0.5, bark);
		}
	}

	/** 20, Ratu Laba-laba: jaring raksasa di langit-langit, mangsa terbungkus, dan sarang telur di kaki dinding. */
	private void webs() {
		Paint silk = plain(ModBlocks.SILK_BLOCK);
		double high = Math.max(HEADROOM + 5, (roof(0, 0).y - base) * 0.6), wide = radius * 0.78;
		int spokes = 14;
		for (int i = 0; i < spokes; i++) {
			double a = Math.PI * 2 * i / spokes + 0.1, next = a + Math.PI * 2 / spokes, wall = wall(a);
			cord(at(a, 1, high - 2), at(a, wide * 0.5, high - 1), at(a, wall + 2, high + 5), 0.6, 0.8, silk);
			for (double ring = 0.2; ring < 1.05; ring += 0.2) {
				double level = high - 2 + ring * ring * 5;
				cord(at(a, wide * ring, level), at((a + next) / 2, wide * ring * 0.9, level - 0.8), at(next, wide * ring, level), 0.6, 0.6, silk);
			}
			// Mangsa tergantung di antara benangnya
			if (i % 2 == 0) {
				Vec3 hook = at(a, wide * roll(0.35, 0.95), high);
				double size = roll(1.4, 2.2), low = Math.max(base + HEADROOM + size * 2, hook.y - roll(3, 8));
				cord(hook, hook, new Vec3(hook.x, low, hook.z), 0.55, 0.55, silk);
				ball(new Vec3(hook.x, low - size, hook.z), size, size * 1.9, mixed(ModBlocks.SILK_BLOCK, ModBlocks.OLD_BONE, 0.22));
			}
		}
		for (double a : feet(9)) {
			double wall = wall(a);
			// Tali jangkar dari dinding ke lantai, lalu gundukan telur di kakinya
			cord(at(a, wall, roll(10, 16)), at(a, wall - 4, 6), ground(a + 0.1, wall - roll(4, 7)), 0.8, 0.6, silk);
			Vec3 nest = ground(a + 0.05, wall - 2.5);
			ball(nest, roll(2.6, 4), 1.6, silk);
			for (int i = 0; i < 6; i++) {
				double size = roll(0.9, 1.7);
				ball(nest.add(roll(-2.4, 2.4), size + roll(0, 1.6), roll(-2.4, 2.4)), size, size * 1.25, plain(random.nextInt(4) == 0 ? ModBlocks.SILK_BLOCK : ModBlocks.SPIDER_EGG));
			}
		}
	}

	/** 30, Cacing Pelahap: liang di dinding dengan bibir tanah yang menggembung, dan sisa makanannya di bawahnya. */
	private void burrowLips() {
		for (Burrow b : burrows) {
			double a = Math.atan2(b.bend.z - cz, b.bend.x - cx), wall = wall(a);
			Vec3 mouth = new Vec3(cx + Math.cos(a) * (wall - 0.5), b.bend.y, cz + Math.sin(a) * (wall - 0.5));
			for (double k = 0; k < Math.PI * 2; k += 0.3) {
				double side = Math.cos(k) * (b.r + 1.2);
				ball(mouth.add(-Math.sin(a) * side, Math.sin(k) * (b.r + 1.2), Math.cos(a) * side), 2.1, 2.1, plain(ModBlocks.BURROW_WALL));
			}
			Vec3 heap = ground(a, wall - 3);
			ball(heap, 3.4, 1.8, mixed(ModBlocks.TERRA_FLOOR, ModBlocks.BONE_DUST, 0.45));
			ribs(ground(a + 0.22, wall - 4), a + Math.PI / 2, 4, roll(4, 6));
		}
	}

	/** Rusuk setengah terkubur: count pasang, berjajar searah way. */
	private void ribs(Vec3 at, double way, int count, double size) {
		Paint bone = plain(ModBlocks.OLD_BONE);
		for (int i = 0; i < count; i++) {
			double s = size * (1 - Math.abs(i - (count - 1) / 2.0) / count * 0.7);
			Vec3 mid = at.add(Math.cos(way) * i * 2.5, 0, Math.sin(way) * i * 2.5);
			for (int side = -1; side <= 1; side += 2) {
				Vec3 out = new Vec3(-Math.sin(way) * side, 0, Math.cos(way) * side);
				cord(mid.add(out.scale(s)).add(0, -1, 0), mid.add(out.scale(s * 1.3)).add(0, s * 1.5, 0), mid.add(out.scale(0.5)).add(0, s * 1.5, 0), 0.75, 0.55, bone);
			}
		}
	}

	/** 40, Gurita Palung: terumbu dalam parit air, kerang raksasa sisa makanannya, dan lengkung karang. */
	private void reef() {
		Paint coral = mixed(ModBlocks.KRAKEN_CORAL, zone.glow, 0.15);
		int n = 0;
		for (double a : feet(17)) {
			double wall = wall(a);
			Vec3 foot = ground(a, wall - roll(2, 6)).add(0, -1, 0);
			if (n++ % 3 == 2) {
				// Kerang terbuka dengan mutiara
				double s = roll(2.8, 4) * big, way = a + Math.PI;
				blobs.add(new Blob(foot.x, foot.y + 1, foot.z, s, 1.6, -99, plain(ModBlocks.SHELL_GRIT)));
				Vec3 lid = foot.add(-Math.cos(way) * s * 0.75, s + 0.6, -Math.sin(way) * s * 0.75);
				cord(foot.add(-Math.cos(way) * s * 0.8, 1, -Math.sin(way) * s * 0.8), lid, lid.add(Math.cos(way) * s * 0.7, 1.6, Math.sin(way) * s * 0.7), s * 0.55, s * 0.4, plain(ModBlocks.SHELL_GRIT));
				ball(foot.add(Math.cos(way) * s * 0.5, 3.2, Math.sin(way) * s * 0.5), 1.35, 1.35, plain(ModBlocks.PEARL));
				continue;
			}
			// Karang bercabang seperti tanduk
			double tall = roll(7, 13) * big;
			Vec3 crown = foot.add(roll(-1, 1), tall * 0.5, roll(-1, 1));
			cord(foot, foot.add(0, tall * 0.25, 0), crown, 1.7 * big, 1.2 * big, coral);
			for (int i = 0; i < 5; i++) {
				double turn = Math.PI * 2 * i / 5 + a, out = roll(2, 4) * big;
				Vec3 side = new Vec3(Math.cos(turn) * out, 0, Math.sin(turn) * out);
				cord(crown, crown.add(side), crown.add(side.scale(1.2)).add(0, tall * roll(0.3, 0.6), 0), big, 0.7, coral);
			}
			// Karang meja di dinding
			Vec3 shelf = at(a + 0.18, wall, roll(9, 18));
			ball(shelf, roll(2.5, 4.5) * big, 1.2, coral);
		}
		// Hutan rumput laut yang menyala, bergerombol di lereng
		for (double a : spots(13, random)) {
			double wall = wall(a);
			for (int i = 0; i < 9; i++) {
				Vec3 foot = ground(a + roll(-0.14, 0.14), wall * roll(0.7, 0.97));
				double x = Mth.floor(foot.x) + 0.5, z = Mth.floor(foot.z) + 0.5;
				cord(new Vec3(x, foot.y + 0.5, z), new Vec3(x, foot.y + 4, z), new Vec3(x, foot.y + roll(6, 22), z), 0.55, 0.55, plain(ModBlocks.ABYSS_KELP));
			}
		}
		// Rangka mangsa terbesarnya, setengah terkubur di dasar
		List<Double> free = feet(9);
		if (!free.isEmpty()) {
			double a = free.get(random.nextInt(free.size())), along = a + Math.PI / 2;
			Vec3 way = new Vec3(Math.cos(along), 0, Math.sin(along)), in = new Vec3(-Math.cos(a), 0, -Math.sin(a)), mid = ground(a, radius * 0.72);
			Paint bone = plain(ModBlocks.OLD_BONE);
			cord(mid.add(way.scale(-15 * big)), mid.add(0, 2, 0), mid.add(way.scale(15 * big)), 1.3, 1, bone);
			for (int i = -4; i <= 4; i++) {
				double tall = (9 - Math.abs(i) * 1.1) * big;
				Vec3 root = mid.add(way.scale(i * 3 * big));
				for (int side = -1; side <= 1; side += 2) {
					cord(root, root.add(in.scale(side * tall * 0.75)).add(0, tall * 0.4, 0), root.add(in.scale(side * tall * 0.3)).add(0, tall, 0), 0.9, 0.6, bone);
				}
			}
			ball(mid.add(way.scale(18 * big)).add(0, 1.5, 0), 3.4 * big, 2.6 * big, bone);
		}
		// Lengkung karang yang menyambung dua sisi dinding di atas kepala
		for (double a : spots(5, random)) {
			double b = a + roll(0.5, 0.8), wall = wall(a);
			cord(at(a, wall, 4), at((a + b) / 2, wall * 0.62, roll(20, 26)), at(b, wall(b), 6), 2 * big, 1.6 * big, mixed(ModBlocks.KRAKEN_CORAL, zone.rock, 0.4));
		}
	}

	/** 50, Ratu Spora: hutan jamur raksasa yang memayungi tepi arena, dan rak jamur di dinding. */
	private void mushrooms() {
		Paint stem = plain(ModBlocks.SHROOM_STEM);
		for (double a : feet(12)) {
			double wall = wall(a), tall = roll(8, 20) * Math.sqrt(big), wide = 3 + tall * roll(0.22, 0.34);
			Vec3 foot = ground(a, wall - roll(2, 5)), top = foot.add(-Math.cos(a) * tall * 0.15, tall, -Math.sin(a) * tall * 0.15);
			cord(foot.add(0, -1, 0), foot.add(Math.cos(a), tall * 0.5, Math.sin(a)), top, 1 + tall * 0.06, 0.9 + tall * 0.03, stem);
			cap(top, wide, wide * 0.55);
			for (int i = 0; i < 3; i++) {
				double turn = a + roll(-0.25, 0.25), small = roll(2, 5);
				Vec3 low = ground(turn, wall(turn) - roll(1.5, 5));
				cord(low, low, low.add(0, small, 0), 0.6, 0.6, stem);
				cap(low.add(0, small, 0), small * 0.55 + 0.6, small * 0.4 + 0.5);
			}
		}
		for (double a : spots(16, random)) {
			cap(at(a, wall(a) + 0.5, roll(8, 26)), roll(2.5, 5), 2);
		}
	}

	/** Payung: setengah lonjong, dengan insang menyala di bawahnya. */
	private void cap(Vec3 at, double wide, double tall) {
		blobs.add(new Blob(at.x, at.y, at.z, wide * 0.8, 1.01, at.y - 1, plain(ModBlocks.SHROOM_GILL)));
		blobs.add(new Blob(at.x, at.y, at.z, wide, tall, Math.floor(at.y), plain(ModBlocks.SHROOM_CAP)));
	}

	/** 60, Pemangsa Beku: gudang makanannya. Bongkah es berisi mangsa, air terjun beku, dan pecahan es yang miring ke tengah. */
	private void ice() {
		Paint ice = mixed(ModBlocks.RIME_ICE, ModBlocks.RIME_SNOW, 0.3);
		int n = 0;
		for (double a : feet(18)) {
			double wall = wall(a);
			Vec3 foot = ground(a, wall - roll(2, 5)).add(0, -1, 0);
			switch (n++ % 3) {
				case 0 -> {
					Vec3 top = roof(a, wall - 5);
					cord(top, at(a, wall - 1, 14), foot, 2.6, 2, ice);
					ball(foot, 4, 2, plain(ModBlocks.RIME_SNOW));
				}
				case 1 -> {
					for (int i = 0; i < 4; i++) {
						double tall = roll(5, 14), turn = a + roll(-0.7, 0.7);
						Vec3 tip = foot.add(-Math.cos(turn) * tall * 0.45, tall, -Math.sin(turn) * tall * 0.45);
						cord(foot, foot.lerp(tip, 0.5), tip, 1.7, 0.5, plain(ModBlocks.RIME_ICE));
					}
				}
				default -> {
					// Tulangnya terlihat dari celah esnya
					double s = roll(2.4, 3.4);
					ball(foot.add(0, s, 0), s, s * 1.35, (x, y, z) -> shape.noise(x, y, z, 3) < 0.34 ? ModBlocks.OLD_BONE : ModBlocks.RIME_ICE);
					ribs(ground(a + 0.2, wall - 5), a + Math.PI / 2, 3, 2.6);
				}
			}
		}
		for (int i = 0; i < 26; i++) {
			double a = roll(0, Math.PI * 2);
			Vec3 top = roof(a, radius * Math.sqrt(random.nextDouble()) * 0.95);
			double room = top.y - base - HEADROOM - 2;
			if (room > 4) {
				Vec3 tip = top.add(0, -Math.min(room, roll(5, 18)), 0);
				cord(top, top, tip, roll(1.2, 2.4), 0.5, plain(ModBlocks.RIME_ICE));
			}
		}
	}

	/** 70, Mata Badai: cerobong tinggi dengan batu melayang yang berputar mengelilingi mata, dan kaca petir di tempat kilat jatuh. */
	private void vortex() {
		double high = roof(0, 0).y - base;
		for (int i = 0; i < 40; i++) {
			double t = i / 40.0, a = t * Math.PI * 6, far = radius * (0.86 - 0.3 * t), size = roll(1.5, 3.4) * big * (1.1 - t * 0.4);
			Vec3 p = at(a, far, HEADROOM + 4 + size + t * (high - HEADROOM - 14));
			double under = p.y - size * 0.1;
			ball(p, size, size * 0.75, (x, y, z) -> y < under ? shape.noise(x, y, z, 3) > 0.62 ? ModBlocks.STORM_GLASS : zone.glow : zone.floor);
		}
		// Corong yang berpilin turun dari langit-langit
		double low = HEADROOM + 7;
		for (int arm = 0; arm < 4; arm++) {
			for (double t = 0; t < 1; t += 0.008) {
				double wide = 1.5 + radius * 0.42 * Math.pow(t, 1.8), size = 0.9 + 1.5 * big * t;
				ball(at(arm * Math.PI / 2 + (1 - t) * 9, wide, low + (high - low) * t), size, size, arm % 2 == 0 ? mixed(ModBlocks.STORM_GLASS, zone.glow, 0.4) : plain(zone.variant));
			}
		}
		for (double a : feet(11)) {
			// Kaca petir: patah-patah seperti kilat, dan bercabang
			Vec3 p = ground(a, wall(a) - roll(2, 6)).add(0, -1, 0);
			double thick = roll(0.8, 1.1) * big;
			for (int i = 0; i < 6; i++) {
				Vec3 q = p.add(new Vec3(roll(-2.6, 2.6), roll(2.4, 4), roll(-2.6, 2.6)).scale(big));
				cord(p, p.lerp(q, 0.5), q, thick, thick * 0.85, plain(ModBlocks.STORM_GLASS));
				if (i % 2 == 1) {
					Vec3 side = q.add(roll(-3.5, 3.5), roll(1, 3), roll(-3.5, 3.5));
					cord(q, q.lerp(side, 0.5), side, 0.6, 0.55, plain(ModBlocks.STORM_GLASS));
				}
				thick *= 0.82;
				p = q;
			}
		}
	}

	/** 80, Lipan Bara: kulit-kulit lamanya, utuh beruas-ruas, melingkari parit lava dan menempel di langit-langit. */
	private void molts() {
		double turn = roll(0, Math.PI * 2);
		for (int k = 0; k < 3; k++) {
			double from = turn + k * 2.1, size = roll(3.2, 4.2) * big;
			for (int i = 0; i < 12; i++) {
				double a = from + i * 4.4 * big / radius;
				if (isAwayFromMouths(a)) {
					segment(ground(a, wall(a) - 5.5 + Math.sin(i * 0.6) * 1.5), a + Math.PI / 2, size * (1 - i * 0.035), i == 0);
				}
			}
		}
		// Yang satu lagi merayap di dinding atas
		double high = Math.max(HEADROOM + 8, (roof(0, 0).y - base) * 0.62);
		for (int i = 0; i < 40; i++) {
			double a = turn + i * 0.14, level = high + Math.sin(i * 0.25) * 4;
			Vec3 p = at(a, radius * 0.66, level);
			ball(p, (2.1 - i * 0.03) * big, 1.8 * big, i % 2 == 0 ? plain(ModBlocks.MOLT_SHELL) : mixed(ModBlocks.EMBER_ROCK, ModBlocks.MOLT_SHELL, 0.4));
			for (int side = -1; side <= 1; side += 2) {
				Vec3 foot = at(a + 0.03, radius * (0.66 + side * 0.17), level + side * 2 - 1);
				cord(p, p.lerp(foot, 0.6).add(0, 1.5, 0), foot, 0.6 * big, 0.6, plain(ModBlocks.MOLT_SHELL));
			}
		}
	}

	/** Satu ruas kulit kosong: lengkungan di atas lantai dengan sepasang kaki runcing. */
	private void segment(Vec3 at, double way, double s, boolean head) {
		Paint shell = plain(ModBlocks.MOLT_SHELL);
		for (int side = -1; side <= 1; side += 2) {
			Vec3 out = new Vec3(-Math.sin(way) * side, 0, Math.cos(way) * side);
			cord(at.add(0, s * 1.25, 0), at.add(out.scale(s * 1.15)).add(0, s * 1.2, 0), at.add(out.scale(s * 0.9)).add(0, 0.5, 0), 0.95 * big, 0.65 * big, shell);
			cord(at.add(out.scale(s * 0.9)).add(0, s * 0.6, 0), at.add(out.scale(s * 1.7)).add(0, s * 0.9, 0), at.add(out.scale(s * 1.8)).add(0, -1, 0), 0.7, 0.55, shell);
			if (head) {
				Vec3 front = at.add(-Math.cos(way) * s * 1.4, 0, -Math.sin(way) * s * 1.4);
				cord(at.add(out.scale(s * 0.7)).add(0, s * 0.7, 0), front.add(out.scale(s * 1.3)).add(0, s * 0.6, 0), front.add(out.scale(0.6)).add(0, 0.5, 0), 0.9, 0.55, plain(ModBlocks.EMBER_GLOW));
			}
		}
	}

	/** 90, Bayangan Tanpa Wajah: batu tetes yang tumbuh menyerupai orang berkerudung, semuanya menghadap ke tengah. */
	private void figures() {
		Paint stone = plain(ModBlocks.HOLLOW_STONE), robe = mixed(zone.rock, zone.variant, 0.45);
		for (double a : feet(15)) {
			double tall = roll(9, 15) * big, wide = tall * 0.2;
			Vec3 foot = ground(a, wall(a) - roll(2, 5)).add(0, -1, 0), in = new Vec3(-Math.cos(a), 0, -Math.sin(a));
			// Jubah melebar di bawah, bahu, lalu kepala yang menunduk
			for (double u = 0; u <= 1; u += 0.05) {
				double r = wide * (u < 0.75 ? 1.25 - u * 0.75 : 0.85 - (u - 0.75) * 1.6);
				ball(foot.add(0, u * tall * 0.8, 0), Math.max(0.8, r), 1, robe);
			}
			double head = tall * 0.13 + 0.5;
			Vec3 face = foot.add(in.scale(head * 0.5)).add(0, tall * 0.87, 0);
			ball(face, head * 1.3, head * 1.6, stone);
			ball(face.add(in.scale(head * 0.85)).add(0, -head * 0.2, 0), head * 0.7, head, plain(ModBlocks.PALE_MASK));
			// Lengan panjang yang menjulur
			for (int side = -1; side <= 1; side += 2) {
				Vec3 out = new Vec3(-Math.sin(a) * side, 0, Math.cos(a) * side), shoulder = foot.add(out.scale(wide * 0.7)).add(0, tall * 0.68, 0);
				cord(shoulder, shoulder.add(out.scale(wide * 0.6)).add(0, -tall * 0.2, 0), shoulder.add(in.scale(wide * 1.2)).add(0, -tall * 0.42, 0), 0.9 * big, 0.55, robe);
			}
		}
		for (int i = 0; i < 40; i++) {
			// Tirai batu tetes di langit-langit
			Vec3 top = roof(roll(0, Math.PI * 2), radius * Math.sqrt(random.nextDouble()) * 0.95);
			double room = top.y - base - HEADROOM - 2;
			if (room > 3) {
				cord(top, top, top.add(0, -Math.min(room, roll(4, 16)), 0), roll(0.9, 1.8), 0.5, stone);
			}
		}
	}

	/** 99, Naga Kubur: di dalam rangka leluhurnya. Tulang punggung di langit-langit, rusuk turun ke dinding, tengkorak di ujungnya. */
	private void grave() {
		Paint bone = mixed(ModBlocks.OLD_BONE, zone.glow, 0.13);
		double way = mouths.length == 0 ? 0 : mouths[0] + Math.PI; // tengkoraknya berseberangan dengan jalan masuk
		while (!isAwayFromMouths(way)) {
			way += 0.2;
		}
		double high = Math.max(HEADROOM + 12, (roof(0, 0).y - base) * 0.74), length = radius * 0.8;
		Vec3 ahead = new Vec3(Math.cos(way), 0, Math.sin(way)), side = new Vec3(-ahead.z, 0, ahead.x), top = new Vec3(cx, base + high, cz);
		int pairs = 9;
		for (int i = 0; i <= 40; i++) {
			double t = i / 40.0 * 2 - 1;
			Vec3 p = top.add(ahead.scale(length * t)).add(0, -10 * t * t, 0);
			ball(p, i % 3 == 0 ? 2.8 : 1.9, i % 3 == 0 ? 3.2 : 1.8, bone);
		}
		for (int i = 0; i < pairs; i++) {
			double t = (i + 0.5) / pairs * 1.7 - 0.95;
			Vec3 joint = top.add(ahead.scale(length * t)).add(0, -10 * t * t, 0);
			for (int s = -1; s <= 1; s += 2) {
				Vec3 lean = ahead.scale(length * t).add(side.scale(s * radius));
				double a = Math.atan2(lean.z, lean.x);
				if (isAwayFromMouths(a)) {
					Vec3 foot = ground(a, wall(a) - 3);
					cord(joint, joint.add(side.scale(s * radius * 0.75)).add(0, 4, 0), foot.add(0, -2, 0), 2, 1.1, bone);
				}
			}
		}
		skull(ground(way, wall(way) - 9), way, 5.5);
		int n = 0;
		for (double a : feet(12)) {
			// Tumpukan tulang di kaki dinding
			Vec3 heap = ground(a, wall(a) - 3.5);
			ball(heap, roll(3, 5.5), roll(1.4, 2.6), mixed(ModBlocks.BONE_DUST, ModBlocks.OLD_BONE, 0.45));
			if (n++ % 2 == 0) {
				ribs(ground(a + 0.12, wall(a) - 7), a + Math.PI / 2, 4, roll(2.5, 4));
			}
		}
	}

	/** Tengkorak naga yang tergeletak menghadap ke tengah. way = arah dari pusat ke tengkoraknya. */
	private void skull(Vec3 at, double way, double s) {
		Paint bone = plain(ModBlocks.OLD_BONE);
		Vec3 in = new Vec3(-Math.cos(way), 0, -Math.sin(way)), side = new Vec3(-in.z, 0, in.x), head = at.add(in.scale(-s * 0.6)).add(0, s * 0.9, 0);
		ball(head, s, s * 0.8, bone);
		cord(head.add(in.scale(s * 0.5)), head.add(in.scale(s)).add(0, -0.5, 0), head.add(in.scale(s * 1.7)).add(0, -s * 0.35, 0), s * 0.55, s * 0.3, bone);
		for (int k = -1; k <= 1; k += 2) {
			Vec3 out = side.scale(k);
			ball(head.add(in.scale(s * 0.72)).add(out.scale(s * 0.55)).add(0, s * 0.3, 0), 1.5, 1.4, plain(zone.glow)); // rongga matanya masih menyala
			cord(head.add(out.scale(s * 0.6)).add(0, s * 0.5, 0), head.add(out.scale(s * 1.2)).add(in.scale(-s)).add(0, s * 0.9, 0), head.add(out.scale(s * 1.1)).add(in.scale(-s * 1.7)).add(0, s * 1.8, 0), 1.3, 0.55, bone); // tanduk
			cord(at.add(out.scale(s * 0.7)).add(in.scale(-s * 0.4)), at.add(out.scale(s * 0.65)).add(in.scale(s * 0.5)).add(0, -0.5, 0), at.add(out.scale(s * 0.25)).add(in.scale(s * 1.2)), 1, 0.7, bone); // rahang
			for (int i = 0; i < 4; i++) {
				Vec3 tooth = head.add(in.scale(s * (0.8 + i * 0.25))).add(out.scale(s * (0.45 - i * 0.07))).add(0, -s * 0.35, 0);
				cord(tooth, tooth, tooth.add(0, -1.6, 0), 0.6, 0.55, plain(ModBlocks.PALE_MASK));
			}
		}
	}
}
