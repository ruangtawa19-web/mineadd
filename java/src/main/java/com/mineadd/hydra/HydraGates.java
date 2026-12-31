package com.mineadd.hydra;

import com.mineadd.registry.ModBlocks;
import com.mineadd.showcase.Fx;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Gerbang ruang bos: bentuknya, dan pintunya yang terangkat saat didekati lalu turun lagi sesudah semua orang pergi. */
final class HydraGates {
	/** Selebar ini ke tiap sisi, sisa lorong di samping gerbang ditutup batu. */
	static final int WALL = 20;
	/** Setengah lebar dan tinggi pintunya. */
	static final int HALF = 3, TALL = 9;
	private static final double OPEN = 11, CLOSE = 40;
	/** Tick untuk satu baris pintu. */
	private static final int ROW = 3;
	/** Tengkorak di atas pintu, simetris: # = batu, o = rongga gelap, E = mata menyala, G = gigi. */
	private static final String[] SKULL = {
			"..#####..",
			".#######.",
			"#########",
			"#oo###oo#",
			"#oEo#oEo#",
			"##oo#oo##",
			".###o###.",
			"..G#G#G..",
			"..G.G.G.."};

	/** Kepala gurita di gerbang laut, simetris: # = karang, o = rongga gelap, E = mata mutiara. */
	private static final String[] KRAKEN = {
			"..#####..",
			".#######.",
			"#########",
			"#########",
			"#oE###Eo#",
			"##o###o##",
			".#######.",
			"#.##.##.#",
			"#..#.#..#"};

	private static final int QUIET = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

	/** Baris pintu yang sudah terangkat, tiap gerbang yang pernah didekati sejak server menyala. */
	private final Map<BlockPos, Integer> lifted = new HashMap<>();

	/** @return blok gerbang di sini, null = bukan bagian gerbang */
	static BlockState part(int side, int up, int away, Block glow) {
		int wide = Math.abs(side), depth = Math.abs(away);
		if (isDoor(side, up)) {
			return away == 0 ? door(side, up) : null;
		}
		if (up < 0 || up > 22) {
			return null;
		}
		// Bingkai pintu dan lengkungnya
		if (depth <= 1 && wide <= 6 && up <= 11) {
			return (up == 11 ? ModBlocks.WARDEN_TILES : (wide + up) % 7 == 3 ? ModBlocks.CRACKED_WARDEN_BRICKS : ModBlocks.WARDEN_BRICKS).defaultBlockState();
		}
		// Dua tiang di tiap muka, melebar di kaki dan kepalanya
		if (depth == 2 && wide >= 4 && wide <= 6 && up <= 13) {
			boolean broad = up <= 1 || up >= 11;
			if (wide == 5) {
				return up == 13 ? ModBlocks.CRYPT_LANTERN.defaultBlockState() : (up % 4 == 3 ? glow : up == 6 ? ModBlocks.CHISELED_WARDEN : ModBlocks.WARDEN_PILLAR).defaultBlockState();
			}
			return broad && up <= 12 ? ModBlocks.WARDEN_TILES.defaultBlockState() : null;
		}
		if (depth == 3 && wide == 5 && up == 0) {
			return ModBlocks.WARDEN_TILES.defaultBlockState();
		}
		if (depth == 4 && wide == 5 && up == 0) {
			return ModBlocks.SOUL_BRAZIER.defaultBlockState();
		}
		// Tengkorak di muka luar, lebih tebal dari temboknya
		if (away >= 1 && away <= 3 && wide <= 4 && up >= 11 && up < 11 + SKULL.length) {
			char c = SKULL[SKULL.length - 1 - (up - 11)].charAt(side + 4);
			return switch (c) {
				case '#' -> away == 3 && (wide == 4 || up >= 19) ? null : ModBlocks.WARDEN_BRICKS.defaultBlockState();
				case 'G' -> away == 1 ? null : ModBlocks.ROYAL_TILES.defaultBlockState();
				case 'E' -> away == 1 ? ModBlocks.BOSS_DOOR_EYE.defaultBlockState() : null;
				case 'o' -> away == 1 ? ModBlocks.BOSS_DOOR.defaultBlockState() : null;
				default -> null;
			};
		}
		return null;
	}

	/** Gerbang laut: karang dan cangkang, kepala gurita di atas pintunya, dan lengannya yang melilit kedua tiang. */
	static BlockState seaPart(int side, int up, int away) {
		int wide = Math.abs(side), depth = Math.abs(away);
		if (isDoor(side, up)) {
			return away == 0 ? door(side, up) : null;
		}
		if (up >= 0 && up <= 15 && away >= 2 && away <= 4) {
			// Berpilin: maju mundur dan ke samping bergantian, menipis ke atas
			double turn = up * 0.55, x = 6.2 + Math.cos(turn) * 1.5, z = 3 + Math.sin(turn);
			double d = Math.hypot(wide - x, away - z);
			if (d < 1.25 - up * 0.03) {
				return (up % 3 == 1 && away == 4 ? ModBlocks.TIDE_GLOW : ModBlocks.KRAKEN_CORAL).defaultBlockState();
			}
		}
		if (away >= 1 && away <= 3 && wide <= 4 && up >= 11 && up < 11 + KRAKEN.length) {
			return switch (KRAKEN[KRAKEN.length - 1 - (up - 11)].charAt(side + 4)) {
				case '#' -> away == 3 && (wide == 4 || up >= 18) ? null : ModBlocks.KRAKEN_CORAL.defaultBlockState();
				case 'E' -> away == 3 ? null : ModBlocks.PEARL.defaultBlockState();
				case 'o' -> away == 1 ? ModBlocks.BOSS_DOOR.defaultBlockState() : null;
				default -> null;
			};
		}
		BlockState stone = part(side, up, away, ModBlocks.TIDE_GLOW);
		if (stone == null || stone.is(ModBlocks.BOSS_DOOR) || stone.is(ModBlocks.BOSS_DOOR_EYE)) {
			return null;
		}
		if (depth > 2) {
			return ModBlocks.PEARL.defaultBlockState();
		}
		return (stone.is(ModBlocks.CRYPT_LANTERN) || stone.is(ModBlocks.CHISELED_WARDEN) ? ModBlocks.PEARL : stone.is(ModBlocks.TIDE_GLOW) ? ModBlocks.TIDE_GLOW
				: stone.is(ModBlocks.WARDEN_PILLAR) || (wide * 5 + up * 3) % 7 < 2 ? ModBlocks.TIDE_ROCK : ModBlocks.SHELL_GRIT).defaultBlockState();
	}

	/** Kolom ini ada di tembok gerbang atau di sisi lorongnya. */
	static boolean isBehind(HydraShape.Gate g, int x, int z) {
		int dx = x - g.at().getX(), dz = z - g.at().getZ(), away = (g.alongX() ? dx : dz) * g.out();
		return Math.abs(g.alongX() ? dz : dx) <= WALL && away >= -1 && away <= 9;
	}

	/** Lubang pintunya melengkung di atas. */
	static boolean isDoor(int side, int up) {
		int wide = Math.abs(side);
		return up >= 0 && wide <= HALF && up < TALL - (wide == HALF ? 2 : wide == HALF - 1 ? 1 : 0);
	}

	private static BlockState door(int side, int up) {
		return (up == 4 && Math.abs(side) == 1 ? ModBlocks.BOSS_DOOR_EYE : ModBlocks.BOSS_DOOR).defaultBlockState();
	}

	void tick(ServerLevel level) {
		if (level.getGameTime() % ROW != 0) {
			return;
		}
		level.players().stream().map(p -> HydraFloors.floorAt(p.getBlockX())).filter(f -> f >= 0).distinct().toList().forEach(floor ->
				HydraFloors.shape(level, floor).gates().forEach(g -> tick(level, floor, g)));
	}

	private void tick(ServerLevel level, int floor, HydraShape.Gate g) {
		BlockPos at = HydraFloors.world(floor, g.at());
		if (!level.isLoaded(at)) {
			lifted.remove(at);
			return;
		}
		Vec3 center = Vec3.atBottomCenterOf(at);
		List<ServerPlayer> near = level.players().stream().filter(p -> !p.isSpectator() && p.position().distanceToSqr(center) < CLOSE * CLOSE).toList();
		boolean called = near.stream().anyMatch(p -> p.position().distanceToSqr(center) < OPEN * OPEN);
		// Sesudah world dibuka lagi, keadaannya dibaca dari bloknya sendiri
		int rows = lifted.computeIfAbsent(at, k -> level.getBlockState(at).is(ModBlocks.BOSS_DOOR) ? 0 : TALL);
		if (called && rows < TALL) {
			if (rows == 0) {
				Fx.sound(level, center, SoundEvents.IRON_DOOR_OPEN, 3, 0.4f);
				Fx.shake(level, center, 24, 0.35f, TALL * ROW);
				near.forEach(p -> p.sendOverlayMessage(Component.translatable("mineadd.hydra.gate")));
			}
			row(level, floor, g, rows, false);
			Fx.debris(level, center, 8, 1.8);
			Fx.sound(level, center, SoundEvents.DEEPSLATE.placeSound().orElseThrow().value(), 1.6f, 0.45f);
			lifted.put(at, rows + 1);
		} else if (near.isEmpty() && rows > 0 && level.getEntitiesOfClass(Entity.class, new AABB(at).inflate(HALF, TALL, HALF), Entity::isAlive).isEmpty()) {
			row(level, floor, g, rows - 1, true);
			lifted.put(at, rows - 1);
		}
	}

	private static void row(ServerLevel level, int floor, HydraShape.Gate g, int up, boolean closed) {
		for (int side = -HALF; side <= HALF; side++) {
			if (isDoor(side, up)) {
				level.setBlock(HydraFloors.world(floor, g.place(side, up, 0)), closed ? door(side, up) : Blocks.AIR.defaultBlockState(), QUIET);
			}
		}
	}
}
