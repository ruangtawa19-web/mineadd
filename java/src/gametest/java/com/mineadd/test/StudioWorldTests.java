package com.mineadd.test;

import net.minecraft.world.phys.Vec3;
import net.minecraft.world.entity.EntityTypes;
import com.mineadd.registry.ModEntities;
import com.mineadd.studio.StudioContent;
import com.mineadd.studio.StudioMob;
import com.mineadd.studio.skill.SkillCast;
import com.mineadd.studio.skill.SkillWandItem;
import com.mineadd.studio.skill.StudioSkill;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.FeatureSorter;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;
import net.minecraft.world.level.biome.MultiNoiseBiomeSourceParameterLists;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;

/** Skill dan world generation dari paket src/gametest/studio/dunia-uji, yang sengaja berisi beberapa entri salah. */
public class StudioWorldTests {
	private static final String NS = "ujidunia";
	private static final ResourceKey<Biome> PURPLE = ResourceKey.create(Registries.BIOME, id("hutan_ungu"));

	private static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(NS, path);
	}

	private static Block block(String path) {
		return BuiltInRegistries.BLOCK.getOptional(id(path)).orElseThrow();
	}

	private static void floor(GameTestHelper helper) {
		for (int x = 0; x < 8; x++) {
			for (int z = 0; z < 8; z++) {
				helper.setBlock(x, 1, z, Blocks.STONE);
			}
		}
	}

	private static StudioMob caster(GameTestHelper helper) {
		floor(helper);
		StudioMob mob = (StudioMob) BuiltInRegistries.ENTITY_TYPE.getValue(id("penjaga")).create(helper.getLevel(), net.minecraft.world.entity.EntitySpawnReason.EVENT);
		mob.snapTo(helper.absoluteVec(Vec3.atBottomCenterOf(new BlockPos(1, 2, 3))));
		mob.setNoAi(true);
		helper.getLevel().addFreshEntity(mob);
		return mob;
	}

	/** Satu skill dari mob ke golem diam di depannya. */
	private static void hits(GameTestHelper helper, String skillId) {
		StudioMob mob = caster(helper);
		LivingEntity victim = helper.spawnWithNoFreeWill(EntityTypes.IRON_GOLEM, new BlockPos(4, 2, 3));
		StudioSkill skill = StudioContent.skill(id(skillId));
		helper.assertTrue(skill != null, skillId + " tidak terbaca");
		// Terjangan butuh mob yang bisa bergerak.
		mob.setNoAi(skill.kind() != StudioSkill.Kind.DASH);
		SkillCast.start(helper.getLevel(), mob, skill, victim);
		helper.runAfterDelay(skill.castTicks() - 2, () ->
				helper.assertTrue(victim.getHealth() == victim.getMaxHealth(), skillId + " kena sebelum selesai merapal"));
		helper.succeedWhen(() -> {
			helper.assertTrue(victim.getHealth() < victim.getMaxHealth(), skillId + " tidak kena");
			helper.assertTrue(mob.getHealth() == mob.getMaxHealth(), skillId + " melukai pemakainya");
		});
	}

	@GameTest(maxTicks = 160)
	public void skillProjectile(GameTestHelper helper) {
		hits(helper, "peluru");
	}

	@GameTest(maxTicks = 160)
	public void skillBeam(GameTestHelper helper) {
		hits(helper, "sinar");
	}

	@GameTest(maxTicks = 160)
	public void skillCone(GameTestHelper helper) {
		hits(helper, "sembur");
	}

	@GameTest(maxTicks = 160)
	public void skillNova(GameTestHelper helper) {
		hits(helper, "ledakan");
	}

	@GameTest(maxTicks = 160)
	public void skillArea(GameTestHelper helper) {
		hits(helper, "kubangan");
	}

	@GameTest(maxTicks = 160)
	public void skillRain(GameTestHelper helper) {
		hits(helper, "hujan");
	}

	@GameTest(maxTicks = 160)
	public void skillWall(GameTestHelper helper) {
		hits(helper, "dinding");
	}

	@GameTest(maxTicks = 160)
	public void skillChain(GameTestHelper helper) {
		hits(helper, "petir");
	}

	@GameTest(maxTicks = 160)
	public void skillTrap(GameTestHelper helper) {
		hits(helper, "jebakan");
	}

	@GameTest(maxTicks = 160)
	public void skillDash(GameTestHelper helper) {
		hits(helper, "terjang");
	}

	// Batch sendiri: jumlah panggilan dibatasi per wilayah, mob dari tes lain ikut terhitung.
	@GameTest(maxTicks = 160, environment = Cases.BATCH + "studio_summon")
	public void skillHealsAndSummons(GameTestHelper helper) {
		StudioMob mob = caster(helper);
		mob.setHealth(10);
		SkillCast.start(helper.getLevel(), mob, StudioContent.skill(id("sembuh")), null);
		SkillCast.start(helper.getLevel(), mob, StudioContent.skill(id("panggil")), null);
		helper.runAfterDelay(40, () -> {
			helper.assertTrue(mob.getHealth() == 20, "nyawa " + mob.getHealth());
			List<StudioMob> all = helper.getLevel().getEntitiesOfClass(StudioMob.class, mob.getBoundingBox().inflate(6));
			helper.assertTrue(all.size() == 3, "seharusnya 1 pemanggil + 2 panggilan, ada " + all.size());
			all.forEach(StudioMob::discard);
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 300)
	public void mobUsesItsSkills(GameTestHelper helper) {
		StudioMob mob = caster(helper);
		mob.setNoAi(false);
		LivingEntity victim = helper.spawnWithNoFreeWill(EntityTypes.IRON_GOLEM, new BlockPos(6, 2, 3));
		boolean[] seen = new boolean[1];
		helper.onEachTick(() -> {
			mob.setTarget(victim);
			seen[0] |= !helper.getLevel().getEntities(ModEntities.SKILL_FX, mob.getBoundingBox().inflate(8), e -> true).isEmpty();
		});
		helper.succeedWhen(() -> helper.assertTrue(seen[0], "mob tidak pernah merapal"));
	}

	@GameTest(maxTicks = 100)
	public void mistakesAreReportedNotFatal(GameTestHelper helper) {
		helper.assertTrue(BuiltInRegistries.ITEM.getValue(id("tongkat_peluru")) instanceof SkillWandItem, "tongkat bukan tongkat skill");
		helper.assertFalse(BuiltInRegistries.ITEM.getValue(id("tongkat_rusak")) instanceof SkillWandItem, "tongkat rusak harus jadi item biasa");
		List<String> own = StudioContent.problems().stream().filter(p -> p.startsWith("dunia-uji")).toList();
		String all = String.join("\n", own);
		List<String> expected = List.of("jenis skill \"ngawur\"", "skill \"tidak_ada\" tidak ada", "skill pemanggil hanya untuk mob",
				"skill \"hantu\" tidak ada", "blok \"ujidunia:tidak_ada\"", "blok \"minecraft:blok_hantu\"", "tidak_ada\" tidak dikenal",
				"tanpa_tempat dilewati", "blok \"mod_lain:blok\"", "bioma_ngawur", "kosong dilewati");
		for (String text : expected) {
			helper.assertTrue(all.contains(text), "tidak dilaporkan: " + text + "\n" + all);
		}
		helper.assertTrue(own.size() == expected.size(), "laporan berlebih:\n" + all);
		helper.succeed();
	}

	@GameTest(maxTicks = 100)
	public void oreIsInWorldAndMineable(GameTestHelper helper) {
		var registries = helper.getLevel().registryAccess();
		var plains = registries.lookupOrThrow(Registries.BIOME).getOrThrow(Biomes.PLAINS);
		var ores = plains.value().getGenerationSettings().features().get(GenerationStep.Decoration.UNDERGROUND_ORES.ordinal());
		helper.assertTrue(ores.stream().anyMatch(f -> f.is(id("ore/safir"))), "ore tidak ada di plains");
		helper.assertTrue(block("safir_ore").defaultBlockState().is(BlockTags.MINEABLE_WITH_PICKAXE)
				&& block("safir_ore").defaultBlockState().is(BlockTags.NEEDS_IRON_TOOL), "tag alat salah");
		helper.assertTrue(Blocks.DIRT.defaultBlockState().is(BlockTags.DIRT) && Blocks.STONE.defaultBlockState().is(BlockTags.MINEABLE_WITH_PICKAXE),
				"tag asli Minecraft hilang");
		for (BlockPos p : BlockPos.betweenClosed(0, 0, 0, 7, 7, 7)) {
			helper.setBlock(p, p.getY() < 4 ? Blocks.DEEPSLATE : Blocks.STONE);
		}
		var feature = registries.lookupOrThrow(Registries.FEATURE).getValue(id("ore/safir"));
		int found = 0;
		for (int i = 0; i < 20; i++) {
			feature.place(helper.getLevel(), helper.getLevel().getChunkSource().getGenerator(), helper.getLevel().getRandom(),
					helper.absolutePos(new BlockPos(4, 4, 4)));
		}
		for (BlockPos p : BlockPos.betweenClosed(0, 0, 0, 7, 7, 7)) {
			Block at = helper.getBlockState(p).getBlock();
			helper.assertFalse(at == block("safir_ore") && p.getY() < 4 || at == block("deepslate_safir_ore") && p.getY() >= 4, "ore salah batu");
			found += at == block("safir_ore") || at == block("deepslate_safir_ore") ? 1 : 0;
		}
		helper.assertTrue(found > 5, "ore yang jadi cuma " + found);
		helper.succeed();
	}

	@GameTest(maxTicks = 100)
	public void biomeTakesItsShare(GameTestHelper helper) {
		var registries = helper.getLevel().registryAccess();
		var source = MultiNoiseBiomeSource.createFromPreset(registries.lookupOrThrow(Registries.MULTI_NOISE_BIOME_SOURCE_PARAMETER_LIST)
				.getOrThrow(MultiNoiseBiomeSourceParameterLists.OVERWORLD));
		// Melempar kesalahan kalau urutan fitur antar bioma bentrok, sama seperti saat dunia dibuat.
		FeatureSorter.buildFeaturesPerStep(List.copyOf(source.possibleBiomes()), b -> b.value().getGenerationSettings().features(), true);
		int own = 0;
		int hosts = 0;
		int all = 0;
		for (long seed = 1; seed <= 6; seed++) {
			RandomState random = RandomState.createForTesting(registries.lookupOrThrow(Registries.NOISE), seed,
					registries.lookupOrThrow(Registries.NOISE_SETTINGS).getOrThrow(NoiseGeneratorSettings.OVERWORLD).value());
			var resolver = source.createCachingResolver(random);
			for (int x = -40; x < 40; x++) {
				for (int z = -40; z < 40; z++) {
					Holder<Biome> at = resolver.getNoiseBiome(x * 40, 20, z * 40);
					all++;
					own += at.is(PURPLE) ? 1 : 0;
					hosts += at.is(Biomes.PLAINS) || at.is(Biomes.FOREST) ? 1 : 0;
				}
			}
		}
		double share = (double) own / (own + hosts);
		System.out.println("BIOMA bagian " + share + " dari plains+forest, " + (double) own / all + " dari semua");
		helper.assertTrue(share > 0.3 && share < 0.5, "diminta 40%, jadinya " + share);
		helper.succeed();
	}

	@GameTest(maxTicks = 100)
	public void biomeContentIsComplete(GameTestHelper helper) {
		var registries = helper.getLevel().registryAccess();
		Biome biome = registries.lookupOrThrow(Registries.BIOME).getOrThrow(PURPLE).value();
		helper.assertTrue((biome.getWaterColor() & 0xffffff) == 0x7a3cff && (biome.getSpecialEffects().grassColorOverride().orElse(0) & 0xffffff) == 0xa45ad6, "warna salah");
		var plants = biome.getGenerationSettings().features().get(GenerationStep.Decoration.VEGETAL_DECORATION.ordinal());
		helper.assertTrue(plants.size() == 10, "7 pohon + bunga + batu + lumut = 10, ada " + plants.size());
		helper.assertTrue(Cases.spawns(biome, net.minecraft.world.entity.MobCategory.MONSTER).unwrap().stream()
				.anyMatch(s -> s.value().type() == BuiltInRegistries.ENTITY_TYPE.getValue(id("penjaga"))), "mob tidak hidup di bioma");
		// Tiap bentuk pohon harus benar-benar bisa tumbuh.
		var features = registries.lookupOrThrow(Registries.FEATURE);
		for (int i = 1; i <= 7; i++) {
			boolean grown = false;
			for (int attempt = 0; attempt < 10 && !grown; attempt++) {
				for (BlockPos p : BlockPos.betweenClosed(0, 0, 0, 7, 20, 7)) {
					helper.setBlock(p, p.getY() == 0 ? block("tanah_ungu") : Blocks.AIR);
				}
				grown = features.getValue(id("biome/hutan_ungu/" + i)).place(helper.getLevel(), helper.getLevel().getChunkSource().getGenerator(),
						helper.getLevel().getRandom(), helper.absolutePos(new BlockPos(3, 1, 3)));
			}
			helper.assertTrue(grown, "pohon ke-" + i + " tidak tumbuh");
		}
		for (BlockPos p : BlockPos.betweenClosed(-4, 0, -4, 11, 30, 11)) {
			helper.setBlock(p, Blocks.AIR);
		}
		helper.succeed();
	}

	@GameTest(maxTicks = 100)
	public void structureHasLootSpawnerAndGuard(GameTestHelper helper) {
		var registries = helper.getLevel().registryAccess();
		helper.assertTrue(Stream.of("gubuk", "makam").allMatch(s -> registries.lookupOrThrow(Registries.STRUCTURE).containsKey(id(s))), "struktur hilang");
		helper.assertTrue(registries.lookupOrThrow(Registries.STRUCTURE).getValue(id("gubuk")).biomes().stream().anyMatch(b -> b.is(PURPLE)),
				"struktur tidak ada di bioma sendiri");
		var template = helper.getLevel().getServer().getStructureTemplateManager().get(id("gubuk_2")).orElseThrow();
		BlockPos at = helper.absolutePos(new BlockPos(1, 1, 1));
		template.placeInWorld(helper.getLevel(), at, at, new StructurePlaceSettings(), helper.getLevel().getRandom(), 2);
		helper.assertBlockPresent(Blocks.STONE_BRICKS, new BlockPos(1, 1, 1));
		ChestBlockEntity chest = helper.getBlockEntity(new BlockPos(3, 2, 4), ChestBlockEntity.class);
		chest.unpackLootTable(null);
		helper.assertTrue(chest.countItem(net.minecraft.world.item.Items.GOLD_INGOT) == 3, "isi peti salah");
		SpawnerBlockEntity spawner = helper.getBlockEntity(new BlockPos(2, 2, 4), SpawnerBlockEntity.class);
		helper.assertTrue(spawner.getSpawner().getOrCreateDisplayEntity(helper.getLevel(), spawner.getBlockPos()) instanceof StudioMob, "spawner kosong");
		List<StudioMob> guards = helper.getLevel().getEntitiesOfClass(StudioMob.class, new net.minecraft.world.phys.AABB(at).inflate(6));
		helper.assertTrue(guards.size() == 1 && guards.get(0).isPersistenceRequired(), "penjaga " + guards.size());
		guards.get(0).discard();
		helper.succeed();
	}
}
