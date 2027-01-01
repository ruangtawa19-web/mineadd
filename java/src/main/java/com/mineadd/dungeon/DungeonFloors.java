package com.mineadd.dungeon;

import com.mineadd.Balance;
import com.mineadd.Mineadd;
import com.mineadd.showcase.Fx;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.stream.IntStream;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Delapan lantai gua yang bertumpuk di sebelah barat aula, dari yang paling atas (0) sampai yang menembus dinding aula (7).
 * Bentuknya dihitung di thread lain, lalu bloknya dipasang sedikit demi sedikit tiap tick. Monsternya lahir dari dinding.
 */
final class DungeonFloors {
	static final FloorTheme[] THEMES = {FloorTheme.AZURE, FloorTheme.AZURE, FloorTheme.VERDANT, FloorTheme.VERDANT,
			FloorTheme.CRYSTAL, FloorTheme.EMBER, FloorTheme.EMBER, FloorTheme.UMBRA};
	static final int COUNT = THEMES.length, SAFE = 4;
	static final int WIDTH = FloorPlan.SIZE;
	private static final int THICK = 56, SAFE_THICK = 112;
	/** Tinggi seluruh tumpukan di atas origin. */
	static final int TOTAL = (COUNT - 1) * THICK + SAFE_THICK;
	private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
	private static final ResourceKey<LootTable> LOOT_UPPER = ResourceKey.create(Registries.LOOT_TABLE, Mineadd.id("chests/cave_upper")),
			LOOT_DEEP = ResourceKey.create(Registries.LOOT_TABLE, Mineadd.id("chests/cave_deep"));

	/** Cara melahirkan monster, disediakan DungeonRun supaya tanda dan batas jumlahnya satu tempat. */
	interface Spawner {
		Mob spawn(EntityType<? extends Mob> type, Vec3 at);
	}

	/** Dinding yang sedang retak, atau sudah berlubang dan menunggu menutup lagi. */
	private static final class Birth {
		final int floor, id;
		final List<BlockPos> hole;
		final Vec3 at;
		final Direction out;
		final EntityType<? extends Mob> type;
		int age;

		Birth(int floor, int id, List<BlockPos> hole, Vec3 at, Direction out, EntityType<? extends Mob> type) {
			this.floor = floor;
			this.id = id;
			this.hole = hole;
			this.at = at;
			this.out = out;
			this.type = type;
		}
	}

	/** Titik lahir: tempat berpijak di depan dinding, dan arah keluarnya dari dinding. */
	private record Spot(BlockPos foot, Direction out) {}

	private final BlockPos corner;
	private final long seed;
	private final CompletableFuture<List<FloorPlan>> plans = new CompletableFuture<>();
	private final FloorPlan first;
	/** Potongan 16x16 yang belum dipasang: {lantai, x, z}. null = belum disusun karena bentuknya masih dihitung. */
	private Deque<int[]> work;
	private int built;
	private final List<Birth> births = new ArrayList<>();
	private final Set<Integer> openedNests = new HashSet<>();
	private int birthTimer = Balance.FIRST_WAVE_DELAY;

	/** Menunggu sampai seluruh lantainya terpasang; kalau tidak, airnya tumpah lewat dinding yang belum ada. */
	private final Map<BlockPos, BlockState> water = new HashMap<>();

	/** Sambungan antar lantai sudah benar. false hanya untuk permainan yang disimpan versi lama, yang lerengnya tersumbat dan berlubang. */
	private boolean joined;

	DungeonFloors(BlockPos origin, long seed, int built) {
		this(origin, seed, built, true);
	}

	/** @param built banyaknya lantai yang sudah selesai dipasang sebelum world ditutup */
	DungeonFloors(BlockPos origin, long seed, int built, boolean joined) {
		this.seed = seed;
		this.joined = joined;
		this.built = built;
		corner = origin.offset(-WIDTH, 0, -FloorPlan.DOOR_Z);
		first = plan(0, null);
		CompletableFuture.runAsync(() -> {
			try {
				List<FloorPlan> all = new ArrayList<>(List.of(first));
				while (all.size() < COUNT) {
					all.add(plan(all.size(), all.getLast()));
				}
				Mineadd.LOG.info("Gua {} siap, panjang jalan utama tiap lantai: {}", seed, all.stream().map(FloorPlan::routeLength).toList());
				plans.complete(List.copyOf(all));
			} catch (RuntimeException e) {
				Mineadd.LOG.error("Gagal membentuk gua {}", seed, e);
				plans.completeExceptionally(e);
			}
		}, Util.backgroundExecutor());
	}

	private FloorPlan plan(int i, FloorPlan above) {
		int next = i + 1 < COUNT ? thickness(i + 1) : 0;
		return FloorPlan.create(seed * 31 + i, THEMES[i], above == null ? null : above.exit.shifted(thickness(i)), thickness(i), next, i + 1 == SAFE, i + 2 == COUNT);
	}

	private static int thickness(int floor) {
		return floor == SAFE ? SAFE_THICK : THICK;
	}

	/** Ketinggian lantai di atas origin. */
	static int level(int floor) {
		return IntStream.range(floor + 1, COUNT).map(DungeonFloors::thickness).sum();
	}

	long seed() {
		return seed;
	}

	int built() {
		return built;
	}

	boolean joined() {
		return joined;
	}

	List<FloorPlan> await() {
		return plans.join();
	}

	/** null kalau bentuknya masih dihitung. */
	FloorPlan plan(int floor) {
		return floor == 0 ? first : plans.isDone() && !plans.isCompletedExceptionally() ? plans.join().get(floor) : null;
	}

	BlockPos world(int floor, BlockPos local) {
		return corner.offset(local.getX(), level(floor) + local.getY(), local.getZ());
	}

	BlockPos local(int floor, BlockPos world) {
		return world.subtract(corner).below(level(floor));
	}

	/** Lantai tempat titik ini berada, -1 = di aula, arena, atau di luar. Di lereng masih dihitung lantai atas sampai hampir sampai. */
	int floorAt(Vec3 pos) {
		return floorAt(corner.offset(WIDTH, 0, FloorPlan.DOOR_Z), pos);
	}

	static int floorAt(BlockPos origin, Vec3 pos) {
		if (pos.x >= origin.getX() || pos.x < origin.getX() - WIDTH) {
			return -1;
		}
		for (int i = COUNT - 1; i >= 0; i--) {
			if (pos.y < origin.getY() + level(i) + thickness(i) - (i == SAFE ? 18 : 34)) {
				return i;
			}
		}
		return 0;
	}

	Vec3 start(int floor) {
		return Vec3.atBottomCenterOf(world(floor, plan(floor).arrival));
	}

	/** Tempat berpijak kosong paling dekat dengan titik ini, di lantai yang sama; null = tidak ada. */
	Vec3 standNear(int floor, Vec3 near, int radius) {
		FloorPlan plan = plan(floor);
		if (plan == null) {
			return null;
		}
		BlockPos c = local(floor, BlockPos.containing(near));
		return BlockPos.findClosestMatch(c, radius, 6, p -> plan.isReachable(p.getX(), p.getY(), p.getZ()) && plan.isFree(p.getX(), p.getY(), p.getZ()))
				.map(p -> Vec3.atBottomCenterOf(world(floor, p))).orElse(null);
	}

	// ---- Memasang blok ----

	/** Sekitar titik masuk dipasang langsung, supaya pemain tidak jatuh ke ruang kosong. */
	void buildEntrance(ServerLevel level) {
		if (built > 0) {
			return;
		}
		int cx = first.start.getX() >> 4, cz = first.start.getZ() >> 4;
		for (int x = cx - 2; x <= cx + 2; x++) {
			for (int z = cz - 2; z <= cz + 2; z++) {
				if (x >= 0 && z >= 0 && x < WIDTH / 16 && z < WIDTH / 16) {
					place(level, 0, first, x, z);
				}
			}
		}
	}

	/** Pasang ulang hanya beberapa baris di batas dua lantai (sampai ujung lumut yang tadinya menggantung di sumbatannya), supaya barang pemain di tempat lain aman. */
	private void join(ServerLevel level) {
		for (int floor = 1; floor < built; floor++) {
			FloorPlan plan = plan(floor);
			FloorPlan.Path slope = plan(floor - 1).exit;
			int seam = FloorPlan.BOTTOM + plan.height - 1;
			for (int i = 0; i <= slope.last() && slope.y()[i] > -12; i++) {
				BlockPos on = new BlockPos((int) slope.x()[i], seam, (int) slope.z()[i]);
				for (BlockPos p : BlockPos.betweenClosed(on.offset(-9, -6, -9), on.offset(9, 0, 9))) {
					if (p.getX() >= 0 && p.getZ() >= 0 && p.getX() < WIDTH && p.getZ() < WIDTH) {
						set(level, world(floor, p), plan.blockAt(p.getX(), p.getY(), p.getZ()));
					}
				}
			}
		}
		joined = true;
	}

	/** Pasang sampai jatah waktunya habis. @return semua lantai sudah jadi */
	boolean build(ServerLevel level, long millis) {
		if (!joined && plan(1) != null) {
			join(level);
		}
		if (built == COUNT) {
			return true;
		}
		if (work == null) {
			if (plan(1) == null) {
				return false;
			}
			work = new ArrayDeque<>();
			for (int floor = built; floor < COUNT; floor++) {
				int f = floor;
				BlockPos from = plan(floor).start;
				IntStream.range(0, WIDTH / 16 * (WIDTH / 16)).mapToObj(i -> new int[] {f, i % (WIDTH / 16), i / (WIDTH / 16)})
						.sorted(Comparator.comparingDouble(c -> Math.hypot(c[1] * 16 + 8 - from.getX(), c[2] * 16 + 8 - from.getZ()))).forEach(work::add);
			}
		}
		long until = Util.getMillis() + millis;
		while (!work.isEmpty() && Util.getMillis() < until) {
			int[] c = work.poll();
			place(level, c[0], plan(c[0]), c[1], c[2]);
			built = work.isEmpty() ? COUNT : work.peek()[0];
			if (built > c[0]) {
				finish(level, c[0]);
			}
		}
		return built == COUNT;
	}

	private void place(ServerLevel level, int floor, FloorPlan plan, int cx, int cz) {
		BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
		BlockPos base = world(floor, BlockPos.ZERO);
		LevelChunk chunk = level.getChunkAt(base.offset(cx * 16, 0, cz * 16)); // origin selalu di sudut chunk
		for (int y = FloorPlan.BOTTOM; y < FloorPlan.BOTTOM + plan.height; y++) {
			for (int z = cz * 16; z < cz * 16 + 16; z++) {
				for (int x = cx * 16; x < cx * 16 + 16; x++) {
					BlockState state = plan.blockAt(x, y, z);
					if (chunk.getBlockState(at.setWithOffset(base, x, y, z)) == state) {
						continue;
					}
					if (state.getFluidState().isEmpty()) {
						set(level, at, state);
					} else {
						water.put(at.immutable(), state);
					}
				}
			}
		}
	}

	private static void set(ServerLevel level, BlockPos at, BlockState state) {
		BlockState old = level.getBlockState(at);
		if (old == state) {
			return;
		}
		if (old.hasBlockEntity()) {
			level.removeBlockEntity(at); // peti lama tidak menumpahkan isinya
		}
		level.setBlock(at, state, FLAGS);
	}

	/** Isi peti dan bukaan ke aula, setelah satu lantai terpasang penuh. */
	private void finish(ServerLevel level, int floor) {
		water.forEach((at, state) -> set(level, at, state));
		water.clear();
		for (BlockPos chest : plan(floor).chests) {
			if (level.getBlockEntity(world(floor, chest)) instanceof RandomizableContainerBlockEntity box) {
				box.applyComponents(DataComponentMap.builder().set(DataComponents.CUSTOM_NAME, Component.translatable("block.mineadd.treasure_chest")).build(), DataComponentPatch.EMPTY);
				box.setLootTable(floor < SAFE ? LOOT_UPPER : LOOT_DEEP, level.getRandom().nextLong());
			}
		}
		if (floor == COUNT - 1) {
			for (BlockPos p : BlockPos.betweenClosed(world(floor, new BlockPos(WIDTH, 0, FloorPlan.DOOR_Z - 3)), world(floor, new BlockPos(WIDTH, 4, FloorPlan.DOOR_Z + 2)))) {
				set(level, p, Blocks.AIR.defaultBlockState());
			}
		}
	}

	// ---- Monster ----

	/** Detik sampai dinding berikutnya retak, untuk HUD. */
	int nextBirth() {
		return Math.max(0, birthTimer) / 20;
	}

	/** @param room berapa monster lagi yang masih boleh hidup
	 *  @return pemain yang baru saja memancing sarang, null = tidak ada */
	ServerPlayer tick(ServerLevel level, List<ServerPlayer> players, int room, Spawner spawner) {
		births.removeIf(b -> advance(level, b, spawner));
		room -= (int) births.stream().filter(b -> b.age < Balance.BIRTH_CRACK).count();
		ServerPlayer disturbed = null;
		for (ServerPlayer p : players) {
			int floor = floorAt(p.position());
			FloorPlan plan = floor < 0 || floor == SAFE ? null : plan(floor);
			if (plan == null || floor >= built) {
				continue;
			}
			BlockPos at = local(floor, p.blockPosition());
			for (int i = 0; i < plan.nests.size(); i++) {
				FloorPlan.Node nest = plan.nests.get(i);
				if (nest.distance(at.getX(), at.getZ()) < nest.r() * 0.6 && openedNests.add(floor * 100 + i)) {
					room -= crack(level, p, floor, Math.min(room, Balance.NEST_GROUP));
					disturbed = p;
				}
			}
		}
		if (--birthTimer <= 0) {
			birthTimer = Balance.BIRTH_INTERVAL;
			List<ServerPlayer> hunted = players.stream().filter(p -> !p.isSpectator() && floorAt(p.position()) >= 0 && floorAt(p.position()) < built).toList();
			if (!hunted.isEmpty()) {
				ServerPlayer p = hunted.get(level.getRandom().nextInt(hunted.size()));
				int floor = floorAt(p.position());
				crack(level, p, floor, Math.min(room, Balance.BIRTH_GROUP + floor / 3));
			}
		}
		return disturbed;
	}

	/** Mulai retakkan sebanyak ini di dinding sekitar pemain. @return yang benar-benar dimulai */
	int crack(ServerLevel level, ServerPlayer player, int floor, int count) {
		List<EntityType<? extends Mob>> types = THEMES[floor].monsters;
		int done = 0;
		for (int i = 0; i < count && !types.isEmpty(); i++) {
			Spot spot = findSpot(level, player.getEyePosition(), player, floor);
			if (spot == null) {
				break;
			}
			Direction in = spot.out.getOpposite(), side = in.getClockWise();
			BlockPos base = spot.foot.relative(in);
			FloorPlan plan = plan(floor);
			List<BlockPos> hole = new ArrayList<>();
			// Dua blok dalamnya, supaya yang lebar seperti laba-laba muat tanpa terjepit
			for (BlockPos p : BlockPos.betweenClosed(base.relative(side, -1), base.relative(side).relative(in).above(2))) {
				if (!plan.isOpen(p.getX(), p.getY(), p.getZ()) && p.getX() > 1 && p.getX() < WIDTH - 2 && p.getZ() > 1 && p.getZ() < WIDTH - 2) {
					hole.add(p.immutable());
				}
			}
			births.add(new Birth(floor, 0x4D410000 + level.getRandom().nextInt(0xFFFF) * 32, hole, Vec3.atBottomCenterOf(world(floor, base)).relative(in, 0.5), spot.out,
					types.get(level.getRandom().nextInt(types.size()))));
			done++;
		}
		return done;
	}

	/** Dinding tegak di dekat pemain. Yang terlihat olehnya didahulukan, karena melihat monsternya lahir adalah bagian serunya. */
	private Spot findSpot(ServerLevel level, Vec3 eye, ServerPlayer player, int floor) {
		FloorPlan plan = plan(floor);
		RandomSource random = level.getRandom();
		BlockPos c = local(floor, BlockPos.containing(eye).below());
		Spot hidden = null;
		for (int i = 0; i < 160; i++) {
			double a = random.nextDouble() * Math.PI * 2, far = 5 + random.nextDouble() * 13;
			int x = c.getX() + (int) (Math.cos(a) * far), z = c.getZ() + (int) (Math.sin(a) * far), y = c.getY() + 5;
			while (y > c.getY() - 7 && !plan.isReachable(x, y, z)) {
				y--;
			}
			if (!plan.isReachable(x, y, z)) {
				continue;
			}
			Direction in = Direction.from2DDataValue(random.nextInt(4));
			for (int step = 0; step < 26 && plan.isReachable(x, y, z); step++) {
				int nx = x + in.getStepX(), nz = z + in.getStepZ();
				if (!plan.isOpen(nx, y, nz) && !plan.isOpen(nx, y + 1, nz)) {
					// Lapisan terluar tidak dilubangi, monsternya akan lahir di dalam batu
					if (Math.min(nx, nz) < 3 || Math.max(nx, nz) > WIDTH - 4) {
						break;
					}
					BlockPos foot = new BlockPos(x, y, z);
					// Lubang yang berdekatan akan saling menambal dan mengubur monsternya
					if (births.stream().anyMatch(b -> b.floor == floor && b.at.distanceToSqr(Vec3.atBottomCenterOf(world(floor, foot))) < 36)) {
						break;
					}
					Spot spot = new Spot(foot, in.getOpposite());
					Vec3 face = Vec3.atCenterOf(world(floor, foot.above()));
					if (level.clip(new ClipContext(eye, face, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getType() == HitResult.Type.MISS) {
						return spot;
					}
					hidden = spot;
					break;
				}
				x = nx;
				z = nz;
				// Ikuti lantai yang naik atau turun satu blok
				y = plan.isReachable(x, y, z) ? y : plan.isReachable(x, y + 1, z) ? y + 1 : y - 1;
			}
		}
		return hidden;
	}

	/** @return lubangnya sudah menutup lagi */
	private boolean advance(ServerLevel level, Birth b, Spawner spawner) {
		int age = b.age++;
		if (age < Balance.BIRTH_CRACK) {
			if (age % 3 == 0) {
				for (int i = 0; i < b.hole.size(); i++) {
					level.destroyBlockProgress(b.id + i, world(b.floor, b.hole.get(i)), age * 10 / Balance.BIRTH_CRACK);
				}
			}
			if (age % 8 == 0) {
				Fx.debris(level, b.at.add(b.out.getStepX(), 0.8, b.out.getStepZ()), 6, 0.4);
				Fx.sound(level, b.at, SoundEvents.DEEPSLATE_BREAK, 1.2f, 0.5f + age * 0.01f);
			}
			return false;
		}
		if (age == Balance.BIRTH_CRACK) {
			burst(level, b, spawner);
			return false;
		}
		if (age < Balance.BIRTH_CRACK + Balance.BIRTH_HEAL) {
			return false;
		}
		AABB pocket = AABB.ofSize(b.at.add(0, 1.5, 0), 3, 3, 3);
		if (!level.getEntitiesOfClass(LivingEntity.class, pocket).isEmpty()) {
			b.age = Balance.BIRTH_CRACK + Balance.BIRTH_HEAL - 20; // jangan mengubur siapa pun, coba lagi sebentar lagi
			return false;
		}
		heal(level, b);
		Fx.sound(level, b.at, SoundEvents.DEEPSLATE_PLACE, 1, 0.6f);
		return true;
	}

	private void burst(ServerLevel level, Birth b, Spawner spawner) {
		FloorPlan plan = plan(b.floor);
		for (int i = 0; i < b.hole.size(); i++) {
			BlockPos p = b.hole.get(i);
			level.destroyBlockProgress(b.id + i, world(b.floor, p), -1);
			// Batu di balik lubang tidak pernah dipasang, jadi ditambal dulu. Lubang tetangga dilewati: monsternya mungkin sudah berdiri di sana
			for (Direction d : Direction.values()) {
				BlockPos behind = p.relative(d);
				if (births.stream().noneMatch(n -> n.floor == b.floor && n.hole.contains(behind)) && !plan.isOpen(behind.getX(), behind.getY(), behind.getZ()) && level.getBlockState(world(b.floor, behind)).isAir()) {
					set(level, world(b.floor, behind), plan.theme.rock.defaultBlockState());
				}
			}
		}
		b.hole.forEach(p -> set(level, world(b.floor, p), Blocks.AIR.defaultBlockState()));
		Fx.debris(level, b.at.add(b.out.getStepX() * 0.8, 0.8, b.out.getStepZ() * 0.8), 28, 0.5);
		Fx.sound(level, b.at, SoundEvents.DEEPSLATE_BREAK, 2, 0.5f);
		Mob mob = spawner.spawn(b.type, b.at);
		if (mob != null) {
			mob.setYRot(b.out.toYRot());
			mob.setDeltaMovement(b.out.getStepX() * 0.45, 0.2, b.out.getStepZ() * 0.45);
			mob.setTarget(level.getNearestPlayer(b.at.x, b.at.y, b.at.z, 40, true));
		}
	}

	private void heal(ServerLevel level, Birth b) {
		FloorPlan plan = plan(b.floor);
		for (int i = 0; i < b.hole.size(); i++) {
			BlockPos p = b.hole.get(i);
			level.destroyBlockProgress(b.id + i, world(b.floor, p), -1);
			BlockState state = plan.blockAt(p.getX(), p.getY(), p.getZ());
			set(level, world(b.floor, p), state.isAir() ? plan.theme.rock.defaultBlockState() : state);
		}
	}

	/** Tutup semua lubang sekarang juga. */
	void healAll(ServerLevel level) {
		births.forEach(b -> heal(level, b));
		births.clear();
	}

	int cracking() {
		return births.size();
	}
}
