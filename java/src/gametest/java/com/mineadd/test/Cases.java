package com.mineadd.test;

import com.mineadd.cooking.PotRecipe;
import com.mineadd.cooking.StationRecipe;
import com.mineadd.hydra.HydraLairTests;
import com.mineadd.hydra.HydraTests;
import com.mineadd.lab.AlloyRecipe;
import com.mineadd.lab.LabRecipe;
import com.mineadd.lab.MatrixRecipe;
import com.mineadd.magic.fuse.MobMagic;
import com.mineadd.metal.SmelterRecipe;
import com.mineadd.registry.Recipes;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.locks.LockSupport;
import java.util.function.Consumer;
import java.util.stream.Stream;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.registry.DynamicRegistrySetupCallback;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.FunctionGameTestInstance;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestInstance;
import net.minecraft.gametest.framework.GameTestServer;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.gametest.framework.TestEnvironmentDefinition;
import net.minecraft.resources.Identifier;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.util.random.WeightedList;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.display.SlotDisplayContext;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;

/**
 * Dua hal yang tidak ada lagi di gametest bawaan: tes yang dibuat dari daftar (satu per mob, satu per jurus),
 * dan kelompok yang berjalan bergantian. Kelompok sekarang dibedakan dari lingkungannya, jadi tiap nama kelompok
 * didaftarkan sebagai lingkungan kosong.
 */
public class Cases implements ModInitializer {
	public static final String BATCH = "mineadd-gametest:";

	public record Case(String batch, String name, int maxTicks, Consumer<GameTestHelper> body) {
	}

	private static Identifier id(String path) {
		return Identifier.parse(BATCH + path);
	}

	@Override
	public void onInitialize() {
		// Tes lain mengukur mob apa adanya; MobMagicTests menyalakannya sendiri. Tur gambar tetap seperti permainan biasa
		ServerLifecycleEvents.SERVER_STARTED.register(server -> {
			if (server instanceof GameTestServer) {
				server.getGameRules().set(MobMagic.ON, false, server);
			}
		});
		List<Case> cases = new ArrayList<>();
		cases.addAll(MonsterTests.everyMob());
		cases.addAll(HydraTests.everyBossSkill());
		cases.addAll(HydraLairTests.everySkill());
		for (Case test : cases) {
			Registry.register(BuiltInRegistries.TEST_FUNCTION, id(test.name()), test.body());
		}
		DynamicRegistrySetupCallback.EVENT.register(view -> view.<TestEnvironmentDefinition<?>>getOptional(Registries.TEST_ENVIRONMENT).ifPresent(environments -> {
			for (var tests : FabricLoader.getInstance().getEntrypointContainers("fabric-gametest", Object.class)) {
				for (Method method : tests.getEntrypoint().getClass().getMethods()) {
					GameTest test = method.getAnnotation(GameTest.class);
					if (test != null && test.environment().startsWith(BATCH)) {
						batch(environments, test.environment());
					}
				}
			}
			view.<GameTestInstance>getOptional(Registries.TEST_INSTANCE).ifPresent(instances -> cases.forEach(test -> Registry.register(instances, id(test.name()),
					new FunctionGameTestInstance(ResourceKey.create(Registries.TEST_FUNCTION, id(test.name())),
							new TestData<>(batch(environments, BATCH + test.batch()), Identifier.parse("fabric-gametest-api-v1:empty"), test.maxTicks(), 0, true)))));
		}));
	}

	private static Holder<TestEnvironmentDefinition<?>> batch(Registry<TestEnvironmentDefinition<?>> environments, String name) {
		ResourceKey<TestEnvironmentDefinition<?>> key = ResourceKey.create(Registries.TEST_ENVIRONMENT, Identifier.parse(name));
		return environments.get(key).<Holder<TestEnvironmentDefinition<?>>>map(h -> h)
				.orElseGet(() -> Registry.registerForHolder(environments, key, new TestEnvironmentDefinition.AllOf()));
	}

	public static CompoundTag save(Entity entity) {
		TagValueOutput out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, entity.registryAccess());
		entity.saveWithoutId(out);
		return out.buildResult();
	}

	public static void load(Entity entity, CompoundTag saved) {
		entity.load(TagValueInput.create(ProblemReporter.DISCARDING, entity.registryAccess(), saved));
	}

	/**
	 * Gagal selama masih ada chunk yang mobnya belum bergerak. Batas waktu tes dihitung dalam tick, dan server tes menjalankan tick secepat
	 * mungkin, sedangkan membuat medan butuh waktu sungguhan. Jadi selama menunggu, tiap tick diperlambat.
	 */
	public static void active(GameTestHelper helper, Stream<ChunkPos> chunks) {
		ServerLevel level = helper.getLevel();
		List<ChunkPos> idle = chunks.filter(c -> !level.isPositionEntityTicking(c.getWorldPosition())).toList();
		await(helper, idle.isEmpty(), idle.size() + " chunk belum aktif: " + idle.stream().limit(3).toList());
	}

	/** Untuk yang dikerjakan thread lain (chunk, cahaya): tick tes berlari jauh lebih cepat dari itu, jadi beri waktu sungguhan sebelum mencoba lagi. */
	public static void await(GameTestHelper helper, boolean ready, String why) {
		if (!ready) {
			LockSupport.parkNanos(5_000_000);
		}
		helper.assertTrue(ready, why);
	}

	public static void time(ServerLevel level, long ticks) {
		level.dimensionType().defaultClock().ifPresent(clock -> level.getServer().clockManager().setTotalTicks(clock, ticks));
	}

	/** Hasil resep apa pun. Minecraft sekarang hanya memberi tampilannya, resep stasiun kita punya hasil sendiri. */
	public static ItemStack result(Recipe<?> recipe, ServerLevel level) {
		if (recipe instanceof Recipes.Station<?> station) {
			return station.result();
		}
		return recipe.display().isEmpty() ? ItemStack.EMPTY : recipe.display().getFirst().result().resolveForFirstStack(SlotDisplayContext.fromLevel(level));
	}

	public static ItemStack first(Ingredient ingredient) {
		return new ItemStack(ingredient.items().findFirst().orElseThrow());
	}

	public static WeightedList<MobSpawnSettings.SpawnerData> spawns(Biome biome, MobCategory category) {
		return biome.getAttributes().applyModifier(EnvironmentAttributes.NATURAL_MOB_SPAWNS, MobSpawnSettings.EMPTY).getMobsToSpawn(category);
	}

	public static void load(ServerLevel level, BlockEntity block, CompoundTag saved) {
		block.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), saved));
	}

	public static List<Ingredient> parts(Recipe<?> recipe) {
		return switch (recipe) {
			case PotRecipe pot -> pot.parts();
			case StationRecipe station -> station.parts();
			case MatrixRecipe matrix -> matrix.parts().stream().map(LabRecipe.Part::ingredient).toList();
			case AlloyRecipe alloy -> alloy.parts().stream().map(LabRecipe.Part::ingredient).toList();
			case SmelterRecipe smelter -> List.of(smelter.metal(), smelter.mix());
			default -> recipe.placementInfo().ingredients();
		};
	}
}
