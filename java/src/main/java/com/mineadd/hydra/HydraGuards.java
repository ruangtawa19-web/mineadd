package com.mineadd.hydra;

import com.mineadd.Balance;
import com.mineadd.entity.boss.HydraBoss;
import com.mineadd.net.BannerPayload;
import com.mineadd.registry.ModBlocks;
import com.mineadd.showcase.Fx;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.stream.Collectors;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Bos penjaga di lantai terakhir tiap zona. Lubang turunnya tertutup batu sampai bosnya kalah, lalu terbuka selama satu
 * jam bermain. Bosnya sendiri tidak disimpan: kalau arenanya ditinggalkan, ia tidur dan bangkit lagi dengan nyawa penuh.
 */
final class HydraGuards {
	/** Sejauh ini lubangnya sudah harus tertutup, dan sedekat ini tidak boleh ditutup karena ada yang bisa terkubur. */
	private static final double SEAL = 70, CLEAR = 10;
	private static final int THICK = 2;

	private static final class Guard {
		HydraBoss boss;
		/** Tick dunia saat ia boleh bangkit lagi. Hanya ini yang disimpan. */
		long returns;
		int lonely;
	}

	private final Map<Integer, Guard> guards = new HashMap<>();
	private final Runnable changed;

	HydraGuards(Runnable changed) {
		this.changed = changed;
	}

	void tick(ServerLevel level) {
		Map<Integer, List<ServerPlayer>> floors = level.players().stream().filter(p -> !p.isSpectator() && p.isAlive()).collect(Collectors.groupingBy(p -> HydraFloors.floorAt(p.getBlockX())));
		floors.keySet().stream().filter(floor -> floor >= 0 && HydraFloors.isGuarded(floor) && HydraFloors.zone(floor).guard != null).forEach(floor -> guards.computeIfAbsent(floor, f -> new Guard()));
		guards.forEach((floor, g) -> tick(level, floor, g, floors.getOrDefault(floor, List.of())));
	}

	private void tick(ServerLevel level, int floor, Guard g, List<ServerPlayer> players) {
		HydraShape shape = HydraFloors.shape(level, floor);
		double nearest = players.stream().mapToDouble(p -> far(shape, floor, p)).min().orElse(9999);
		if (g.boss != null) {
			watch(level, floor, g, shape, players, nearest);
			return;
		}
		if (level.getGameTime() < g.returns || nearest > SEAL || nearest < CLEAR && !isSealed(level, shape, floor)) {
			return;
		}
		if (!isSealed(level, shape, floor)) {
			seal(level, shape, floor);
		}
		if (nearest < shape.arena * 0.85) {
			wake(level, floor, g, shape, players);
		}
	}

	private void watch(ServerLevel level, int floor, Guard g, HydraShape shape, List<ServerPlayer> players, double nearest) {
		if (g.boss.isDeadOrDying()) {
			if (g.returns < level.getGameTime()) {
				g.returns = level.getGameTime() + Balance.HYDRA_BOSS_RETURN;
				changed.run();
			}
			if (g.boss.isRemoved()) {
				Component name = g.boss.getDisplayName();
				g.boss = null;
				open(level, shape, floor);
				banner(players, Component.translatable("mineadd.hydra.guard.fallen", name), Component.translatable("mineadd.hydra.guard.open"), floor);
			}
			return;
		}
		g.lonely = nearest < shape.arena + 16 ? 0 : g.lonely + 1;
		if (g.lonely > Balance.HYDRA_BOSS_SLEEP) {
			g.boss.discard();
		}
		if (g.boss.isRemoved()) {
			g.boss = null;
		}
	}

	private void wake(ServerLevel level, int floor, Guard g, HydraShape shape, List<ServerPlayer> players) {
		EntityType<? extends HydraBoss> type = HydraFloors.zone(floor).guard;
		HydraBoss boss = type.create(level);
		if (boss == null) {
			return;
		}
		Vec3 at = Vec3.atBottomCenterOf(HydraFloors.world(floor, HydraGenerator.stand(shape, shape.exit.getX(), shape.exit.getZ())));
		ServerPlayer first = players.stream().min((a, b) -> Double.compare(far(shape, floor, a), far(shape, floor, b))).orElseThrow();
		Vec3 to = first.position().subtract(at);
		boss.moveTo(at.x, at.y, at.z, (float) Math.toDegrees(Math.atan2(-to.x, to.z)), 0);
		boss.setYBodyRot(boss.getYRot());
		boss.setYHeadRot(boss.getYRot());
		// Angka tiap bos sudah ditulis untuk lantainya sendiri, jadi tidak dikali kedalaman lagi seperti monster biasa
		long crowd = players.stream().filter(p -> far(shape, floor, p) < SEAL).count();
		boss.getAttribute(Attributes.MAX_HEALTH).setBaseValue(boss.getMaxHealth() * (1 + Balance.HYDRA_BOSS_CROWD * (crowd - 1)));
		boss.setHealth(boss.getMaxHealth());
		boss.setTarget(first);
		level.addFreshEntity(boss);
		boss.awaken(at, shape.arena, HydraFloors.depth(floor));
		g.boss = boss;
		g.lonely = 0;
		banner(players, boss.getDisplayName(), Component.translatable("mineadd.hydra.guard." + type.toShortString()), floor);
	}

	private static void banner(List<ServerPlayer> players, Component title, Component subtitle, int floor) {
		players.forEach(p -> ServerPlayNetworking.send(p, new BannerPayload(title, subtitle, HydraFloors.zone(floor).color)));
	}

	private static double far(HydraShape shape, int floor, ServerPlayer p) {
		return Math.hypot(p.getX() - HydraFloors.centerX(floor) - shape.exit.getX(), p.getZ() - shape.exit.getZ());
	}

	/** Pemain ini ada di arena yang bosnya sedang bangun. */
	boolean isFighting(ServerLevel level, ServerPlayer player, int floor) {
		Guard g = guards.get(floor);
		return g != null && g.boss != null && far(HydraFloors.shape(level, floor), floor, player) < HydraFloors.shape(level, floor).arena + 16;
	}

	HydraBoss boss(int floor) {
		return guards.containsKey(floor) ? guards.get(floor).boss : null;
	}

	/** Mulut lorong terakhir sebelum arena: yang tumbang mulai lagi dari sini, tidak dari awal lantai. */
	static BlockPos mouth(HydraShape shape) {
		HydraShape.Gate gate = shape.gates().stream().filter(HydraShape.Gate::main).findFirst().orElse(null);
		if (gate != null) {
			return gate.place(0, 0, 7); // di pelataran, menghadap pintunya
		}
		List<BlockPos> route = new ArrayList<>(shape.route());
		for (int i = route.size() - 1; i >= 0; i--) {
			BlockPos p = route.get(i);
			if (Math.hypot(p.getX() - shape.exit.getX(), p.getZ() - shape.exit.getZ()) > shape.arena + 4) {
				return HydraGenerator.stand(shape, p.getX(), p.getZ());
			}
		}
		return HydraGenerator.arrival(shape);
	}

	/** Setiap blok penutup lubang, dalam koordinat dunia. */
	static void lid(HydraShape shape, int floor, BiConsumer<BlockPos, BlockState> each) {
		HydraZone zone = HydraFloors.zone(floor);
		int reach = (int) HydraShape.HOLE + 3, cx = shape.exit.getX(), cz = shape.exit.getZ();
		HydraShape.Area area = shape.area(cx - reach, cz - reach, cx + reach, cz + reach);
		for (int x = cx - reach; x <= cx + reach; x++) {
			for (int z = cz - reach; z <= cz + reach; z++) {
				HydraShape.Column c = area.column(x, z);
				if (c.hole && c.floor > 0) {
					// Lingkaran urat menyala di tengah batu yang retak
					double d = Math.hypot(x - cx, z - cz);
					Block top = d > 2.5 && d < 3.5 ? zone.glow : zone.variant;
					for (int i = 1; i <= THICK; i++) {
						each.accept(HydraFloors.world(floor, new BlockPos(x, c.floor - i, z)), (i == 1 ? top : zone.rock).defaultBlockState());
					}
				}
			}
		}
	}

	static boolean isSealed(ServerLevel level, HydraShape shape, int floor) {
		BlockState lid = level.getBlockState(HydraFloors.world(floor, HydraGenerator.stand(shape, shape.exit.getX(), shape.exit.getZ())).below());
		return !lid.isAir() && !lid.is(ModBlocks.TIDE_VEIL);
	}

	private static void seal(ServerLevel level, HydraShape shape, int floor) {
		lid(shape, floor, (p, state) -> level.setBlock(p, state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE));
	}

	static void open(ServerLevel level, HydraShape shape, int floor) {
		// Laut tetap di atas lubangnya, ditahan selaput
		lid(shape, floor, (p, state) -> level.setBlock(p, (level.getFluidState(p.above()).isEmpty() ? Blocks.AIR : ModBlocks.TIDE_VEIL).defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE));
		Vec3 at = Vec3.atBottomCenterOf(HydraFloors.world(floor, shape.exit));
		Fx.debris(level, at, 120, 3);
		Fx.boom(level, at, 2);
		Fx.sound(level, at, SoundEvents.DEEPSLATE_BREAK, 3, 0.4f);
	}

	CompoundTag save() {
		CompoundTag tag = new CompoundTag();
		guards.forEach((floor, g) -> tag.putLong(String.valueOf(floor), g.returns));
		return tag;
	}

	void load(CompoundTag tag) {
		for (String floor : tag.getAllKeys()) {
			Guard g = new Guard();
			g.returns = tag.getLong(floor);
			guards.put(Integer.parseInt(floor), g);
		}
	}
}
