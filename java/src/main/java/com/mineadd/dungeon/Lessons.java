package com.mineadd.dungeon;

import com.mineadd.Mineadd;
import com.mineadd.cooking.CookingStationBlockEntity;
import com.mineadd.entity.CompanionEntity;
import com.mineadd.lab.LabBook;
import com.mineadd.registry.ModEntities;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Istirahat di ruang harta: empat meja kerja, masing-masing ditunggui satu pendamping yang menjelaskan cara memakainya saat
 * pemain mendekat. Tidak ada yang wajib, pemain boleh langsung lanjut ke lorong.
 */
final class Lessons {
	private record Station(String block, BlockPos at, Direction facing, EntityType<? extends CompanionEntity> teacher) {}

	private static final List<Station> STATIONS = List.of(
			new Station("mega_matrix", new BlockPos(75, 0, -4), Direction.SOUTH, ModEntities.GARRAN),
			new Station("master_matrix", new BlockPos(79, 0, -4), Direction.SOUTH, ModEntities.ELDWYN),
			new Station("alloy_smelter", new BlockPos(75, 0, 4), Direction.NORTH, ModEntities.TOREN),
			new Station("cooking_station", new BlockPos(79, 0, 4), Direction.NORTH, ModEntities.SELIN));
	/** Tong bahan latihan: untuk satu Pedang Rune, dan untuk memasak. */
	private static final BlockPos WORKSHOP = new BlockPos(81, 0, -4), PANTRY = new BlockPos(81, 0, 4);
	private static final ResourceLocation BLADE = Mineadd.id("matrix/runeblade");
	private static final double NEAR = 3.4;
	/** Jeda antar kalimat, cukup untuk membacanya. */
	private static final int PAUSE = 120;

	private final Set<String> told = new HashSet<>();
	private Station open;
	private int next, wait;

	/** Pasang meja yang belum ada. Aman dipanggil berulang. @return paling sedikit satu meja terpasang */
	static boolean furnish(ServerLevel level, BlockPos origin) {
		boolean any = false;
		for (Station s : STATIONS) {
			Block block = BuiltInRegistries.BLOCK.get(Mineadd.id(s.block));
			if (block == Blocks.AIR) {
				continue;
			}
			any = true;
			BlockPos at = origin.offset(s.at);
			if (!level.getBlockState(at).is(block)) {
				BlockState state = block.defaultBlockState();
				if (state.hasProperty(HorizontalDirectionalBlock.FACING)) {
					state = state.setValue(HorizontalDirectionalBlock.FACING, s.facing);
				}
				level.setBlock(at, state, Block.UPDATE_ALL);
				if (level.getBlockEntity(at) instanceof CookingStationBlockEntity kitchen) {
					kitchen.furnish();
					barrel(level, origin.offset(PANTRY), "chests/pantry");
				} else if (s == STATIONS.getFirst()) {
					barrel(level, origin.offset(WORKSHOP), "chests/workshop");
				}
			}
		}
		return any;
	}

	private static void barrel(ServerLevel level, BlockPos at, String loot) {
		level.setBlock(at, Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.WEST), Block.UPDATE_ALL);
		if (level.getBlockEntity(at) instanceof RandomizableContainerBlockEntity box) {
			box.setLootTable(ResourceKey.create(Registries.LOOT_TABLE, Mineadd.id(loot)), level.getRandom().nextLong());
		}
	}

	void tick(ServerLevel level, BlockPos origin, List<ServerPlayer> players, Function<EntityType<? extends CompanionEntity>, CompanionEntity> party, BiConsumer<EntityType<? extends CompanionEntity>, String> talk) {
		if (level.getGameTime() % 40 == 0) {
			players.forEach(p -> p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 60, 1, true, false)));
		}
		if (level.getGameTime() % 20 == 0) {
			for (Station s : STATIONS) {
				CompanionEntity teacher = party.apply(s.teacher);
				if (teacher != null && level.getBlockState(origin.offset(s.at)).is(BuiltInRegistries.BLOCK.get(Mineadd.id(s.block))) && !level.getBlockState(origin.offset(s.at)).isAir()) {
					Vec3 post = Vec3.atBottomCenterOf(origin.offset(s.at).relative(s.facing).relative(Direction.WEST));
					if (teacher.position().distanceToSqr(post) > 2) {
						teacher.flee(post, 1);
					}
				}
			}
		}
		if (wait > 0) {
			wait--;
			return;
		}
		if (open == null && level.getGameTime() % 20 == 0 && !told.contains("done") && players.stream().anyMatch(p -> LabBook.made(p, BLADE))) {
			told.add("done");
			talk.accept(ModEntities.GARRAN, "mineadd.lesson.done");
			wait = PAUSE;
			return;
		}
		if (open == null) {
			open = STATIONS.stream().filter(s -> !told.contains(s.block) && !level.getBlockState(origin.offset(s.at)).isAir()
					&& players.stream().anyMatch(p -> p.position().distanceToSqr(Vec3.atBottomCenterOf(origin.offset(s.at))) < NEAR * NEAR)).findFirst().orElse(null);
			next = 1;
			if (open == null) {
				return;
			}
			told.add(open.block);
		}
		talk.accept(open.teacher, "mineadd.lesson." + open.block + "." + next);
		wait = PAUSE;
		if (++next > 2) {
			open = null;
		}
	}

	void end(Function<EntityType<? extends CompanionEntity>, CompanionEntity> party) {
		for (Station s : STATIONS) {
			CompanionEntity teacher = party.apply(s.teacher);
			if (teacher != null) {
				teacher.stopFleeing();
			}
		}
	}
}
