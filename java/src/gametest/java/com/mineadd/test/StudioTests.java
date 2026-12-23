package com.mineadd.test;

import com.mineadd.studio.StudioContent;
import com.mineadd.studio.StudioInstaller;
import com.mineadd.studio.StudioMob;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.biome.Biomes;

/** Memakai paket di src/gametest/studio: satu ekspor asli dari Mineadd Studio, satu paket yang sengaja dirusak. */
public class StudioTests implements FabricGameTest {
	private static Item item(String id) {
		return BuiltInRegistries.ITEM.get(ResourceLocation.parse(id));
	}

	private static EntityType<?> type(String id) {
		return BuiltInRegistries.ENTITY_TYPE.getOptional(ResourceLocation.parse(id)).orElseThrow();
	}

	private static StudioMob spawn(GameTestHelper helper, String id) {
		StudioMob mob = (StudioMob) type(id).create(helper.getLevel());
		mob.moveTo(helper.absoluteVec(new BlockPos(3, 2, 3).getCenter()));
		helper.getLevel().addFreshEntity(mob);
		return mob;
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void itemsAndRecipesLoad(GameTestHelper helper) {
		var food = item("tesstudio:sup_naga").components().get(DataComponents.FOOD);
		helper.assertTrue(food != null && food.nutrition() == 8 && food.canAlwaysEat() && food.eatSeconds() == 1, "makanan salah: " + food);
		helper.assertTrue(item("tesstudio:kristal_es").getDefaultInstance().hasFoil(), "kristal harus berkilau");
		helper.assertTrue(item("tesstudio:tongkat_es").getDefaultMaxStackSize() == 1, "tongkat harus tidak bertumpuk");
		helper.assertTrue(item("tesstudio:naga_es_spawn_egg") instanceof SpawnEggItem, "telur spawn tidak ada");
		var recipe = helper.getLevel().getRecipeManager().byKey(ResourceLocation.parse("tesstudio:kristal_es"));
		helper.assertTrue(recipe.isPresent(), "resep dari paket tidak terbaca");
		helper.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void mobUsesStudioStats(GameTestHelper helper) {
		StudioMob dragon = spawn(helper, "tesstudio:naga_es");
		StudioMob golem = spawn(helper, "tesstudio:golem_batu");
		helper.assertTrue(dragon.getHealth() == 1500, "nyawa naga " + dragon.getHealth());
		helper.assertTrue(dragon.getAttributeValue(Attributes.ATTACK_DAMAGE) == 12, "damage naga salah");
		helper.assertTrue(dragon.getBbWidth() > 1.5f && dragon.getBbWidth() <= 4, "lebar naga " + dragon.getBbWidth());
		helper.assertTrue(golem.fireImmune() && !dragon.fireImmune(), "kebal api salah");
		dragon.discard();
		golem.discard();
		helper.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void mobDropsStudioLoot(GameTestHelper helper) {
		StudioMob dragon = spawn(helper, "tesstudio:naga_es");
		DamageSource source = helper.getLevel().damageSources().genericKill();
		dragon.hurt(source, Float.MAX_VALUE);
		helper.succeedWhen(() -> helper.assertTrue(helper.getLevel().getEntitiesOfClass(
				net.minecraft.world.entity.item.ItemEntity.class, dragon.getBoundingBox().inflate(4),
				e -> e.getItem().is(item("tesstudio:kristal_es"))).size() > 0, "drop tidak keluar"));
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200)
	public void attackHitsAfterWindup(GameTestHelper helper) {
		for (int x = 0; x < 8; x++) {
			for (int z = 0; z < 8; z++) {
				helper.setBlock(x, 1, z, net.minecraft.world.level.block.Blocks.STONE);
			}
		}
		StudioMob wolf = spawn(helper, "tesstudio:serigala_gua");
		LivingEntity victim = helper.spawn(EntityType.IRON_GOLEM, new BlockPos(4, 2, 4));
		((IronGolem) victim).setNoAi(true);
		wolf.setTarget(victim);
		helper.succeedWhen(() -> {
			wolf.setTarget(victim);
			helper.assertTrue(victim.getHealth() < victim.getMaxHealth(), "mob belum memukul");
		});
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void naturalSpawnIsAddedToBiomes(GameTestHelper helper) {
		var biomes = helper.getLevel().registryAccess().registryOrThrow(Registries.BIOME);
		EntityType<?> wolf = type("tesstudio:serigala_gua");
		helper.assertTrue(biomes.getOrThrow(Biomes.PLAINS).getMobSettings().getMobs(MobCategory.MONSTER).unwrap().stream()
				.anyMatch(s -> s.type == wolf), "tidak muncul di plains");
		helper.assertFalse(biomes.getOrThrow(Biomes.NETHER_WASTES).getMobSettings().getMobs(MobCategory.MONSTER).unwrap().stream()
				.anyMatch(s -> s.type == wolf), "tidak boleh muncul di nether");
		helper.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void droppedPackReplacesOldOne(GameTestHelper helper) throws IOException {
		Path source = StudioContent.folder().resolve("tes-studio.zip");
		Path folder = Files.createTempDirectory("mineadd-studio");
		Files.copy(source, folder.resolve("versi-lama.zip"));
		StudioInstaller.Info info = StudioInstaller.inspect(source);
		helper.assertTrue(info.items() == 3 && info.mobs() == 3 && info.namespace().equals("tesstudio"), "info salah: " + info);
		StudioInstaller.stage(folder, info);
		helper.assertTrue(Files.exists(folder.resolve("versi-lama.zip")), "paket lama baru boleh pindah saat game dibuka lagi");
		StudioInstaller.applyStaged(folder);
		helper.assertTrue(Files.exists(folder.resolve("studio-tesstudio.zip")), "paket baru tidak terpasang");
		helper.assertTrue(Files.notExists(folder.resolve("versi-lama.zip"))
				&& Files.exists(folder.resolve(".lama/versi-lama.zip")), "paket lama harus pindah ke .lama");
		helper.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void brokenPackIsReportedNotFatal(GameTestHelper helper) {
		helper.assertTrue(item("rusak:batu_baik").getDefaultMaxStackSize() == 16, "entri yang baik harus tetap masuk");
		helper.assertTrue(StudioContent.mob(type("rusak:tanpa_model")).model() == null, "harus pakai model sementara");
		// Paket dunia-uji punya kesalahannya sendiri, diperiksa di StudioWorldTests.
		List<String> problems = StudioContent.problems().stream().filter(p -> !p.startsWith("dunia-uji")).toList();
		String all = String.join("\n", problems);
		for (String expected : new String[] {"bukan-paket.zip", "sudah dipakai", "Huruf Besar", "entri tanpa id",
				"model tanpa_model", "bioma_ngawur"}) {
			helper.assertTrue(all.contains(expected), "tidak dilaporkan: " + expected + "\n" + all);
		}
		helper.assertTrue(problems.size() == 6, "laporan berlebih:\n" + all);
		helper.succeed();
	}
}
