package com.mineadd.registry;

import net.minecraft.resources.ResourceKey;
import net.minecraft.core.registries.Registries;
import com.mineadd.Mineadd;
import com.mineadd.entity.boss.AbyssKraken;
import com.mineadd.entity.boss.AncientEel;
import com.mineadd.entity.boss.CrackedGolem;
import com.mineadd.entity.boss.EmberKing;
import com.mineadd.entity.boss.FacelessShade;
import com.mineadd.entity.boss.FrostKnight;
import com.mineadd.entity.boss.GraveDragon;
import com.mineadd.entity.boss.Hydra;
import com.mineadd.entity.boss.HydraBoss;
import com.mineadd.entity.boss.HydraHead;
import com.mineadd.entity.boss.MawWorm;
import com.mineadd.entity.boss.PyreCentipede;
import com.mineadd.entity.boss.RimeRavener;
import com.mineadd.entity.boss.RootWarden;
import com.mineadd.entity.boss.SpiderQueen;
import com.mineadd.entity.boss.SporeQueen;
import com.mineadd.entity.boss.StormEye;
import com.mineadd.entity.boss.StormRider;
import com.mineadd.entity.monster.AzureMobs;
import com.mineadd.entity.monster.CaveMob;
import com.mineadd.entity.monster.EmberMobs;
import com.mineadd.entity.monster.HydraMobs;
import com.mineadd.entity.monster.UmbraMobs;
import com.mineadd.entity.monster.VerdantMobs;
import java.util.LinkedHashMap;
import java.util.Map;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SpawnEggItem;

/**
 * Monster gua dan semua angkanya: HP, damage, kecepatan, armor. Di dungeon, HP dan damage masih dikali Balance.FLOOR_POWER tiap lantai.
 * Tingkahnya di entity/monster, modelnya di java/models dengan nama yang sama.
 */
public final class ModMonsters {
	/** Semua monster menurut namanya, juga untuk didaftarkan di client. */
	public static final Map<String, EntityType<? extends CaveMob>> ALL = new LinkedHashMap<>();

	public static final EntityType<AzureMobs.LostMiner> LOST_MINER = add("lost_miner", AzureMobs.LostMiner::new, 0.7f, 1.95f, false, 24, 3, 0.23, 2, 0x3F6E86, 0xF2C14E);
	public static final EntityType<AzureMobs.ShardArcher> SHARD_ARCHER = add("shard_archer", AzureMobs.ShardArcher::new, 0.6f, 2, false, 18, 3, 0.25, 0, 0xC8D4DA, 0x5FC8FF);
	public static final EntityType<AzureMobs.HornRabbit> HORN_RABBIT = add("horn_rabbit", AzureMobs.HornRabbit::new, 0.8f, 1, false, 16, 3, 0.3, 0, 0xE6E2DA, 0x4A8FC0);
	public static final EntityType<AzureMobs.CaveGoblin> CAVE_GOBLIN = add("cave_goblin", AzureMobs.CaveGoblin::new, 0.6f, 1.35f, false, 16, 3, 0.31, 0, 0x6E8F4A, 0x6B4A2E);

	public static final EntityType<VerdantMobs.MossSpider> MOSS_SPIDER = add("moss_spider", VerdantMobs.MossSpider::new, 1.3f, 1, false, 24, 3, 0.3, 0, 0x3E5A2C, 0xB6F04A);
	public static final EntityType<VerdantMobs.SporeCreeper> SPORE_CREEPER = add("spore_creeper", VerdantMobs.SporeCreeper::new, 0.7f, 2.1f, false, 22, 3, 0.25, 0, 0x4C8C46, 0x9C2F74);
	public static final EntityType<VerdantMobs.RootZombie> ROOT_ZOMBIE = add("root_zombie", VerdantMobs.RootZombie::new, 0.7f, 2, false, 32, 3.5, 0.22, 3, 0x5B4630, 0x8FBF4D);
	public static final EntityType<VerdantMobs.KillerAnt> KILLER_ANT = add("killer_ant", VerdantMobs.KillerAnt::new, 1.2f, 1.3f, false, 26, 3.5, 0.29, 5, 0xA8242A, 0xE0A860);
	public static final EntityType<VerdantMobs.Orc> ORC = add("orc", VerdantMobs.Orc::new, 1.1f, 2.1f, false, 44, 4, 0.22, 4, 0xA86A58, 0x4C302A);

	public static final EntityType<EmberMobs.SlagZombie> SLAG_ZOMBIE = add("slag_zombie", EmberMobs.SlagZombie::new, 0.9f, 2.1f, true, 38, 4, 0.2, 12, 0x2C2628, 0xFF8A2A);
	public static final EntityType<EmberMobs.CinderSkeleton> CINDER_SKELETON = add("cinder_skeleton", EmberMobs.CinderSkeleton::new, 0.6f, 2, true, 28, 4, 0.25, 0, 0x4A3A36, 0xFFB03A);
	public static final EntityType<EmberMobs.MagmaCreeper> MAGMA_CREEPER = add("magma_creeper", EmberMobs.MagmaCreeper::new, 0.7f, 1.85f, true, 28, 3.5, 0.26, 2, 0x3A2A28, 0xFF5A1E);
	public static final EntityType<EmberMobs.EmberHound> EMBER_HOUND = add("ember_hound", EmberMobs.EmberHound::new, 1, 1.3f, true, 30, 4, 0.33, 0, 0x2A2024, 0xFF9A3C);

	public static final EntityType<UmbraMobs.GraveKnight> GRAVE_KNIGHT = add("grave_knight", UmbraMobs.GraveKnight::new, 0.8f, 2.2f, false, 46, 5, 0.21, 8, 0x4B4870, 0xA08748);
	public static final EntityType<UmbraMobs.ShadeStalker> SHADE_STALKER = add("shade_stalker", UmbraMobs.ShadeStalker::new, 0.7f, 2.4f, false, 34, 4.5, 0.29, 0, 0x211B33, 0xC890FF);
	public static final EntityType<UmbraMobs.SoulLantern> SOUL_LANTERN = add("soul_lantern", UmbraMobs.SoulLantern::new, 0.9f, 2.2f, false, 28, 4.5, 0.2, 4, 0x4A4A5C, 0xB98AFF);
	public static final EntityType<UmbraMobs.Gargoyle> GARGOYLE = add("gargoyle", UmbraMobs.Gargoyle::new, 1.3f, 1.9f, false, 52, 5, 0.23, 10, 0x575069, 0xC890FF);

	/** Penghuni khusus dungeon Hydra. */
	public static final EntityType<HydraMobs.StonePangolin> STONE_PANGOLIN = add("stone_pangolin", HydraMobs.StonePangolin::new, 1, 1.1f, false, 34, 4, 0.26, 10, 0x8A6640, 0xFFC23D);
	public static final EntityType<HydraMobs.CoralCrab> CORAL_CRAB = add("coral_crab", HydraMobs.CoralCrab::new, 1.5f, 1.2f, false, 40, 4.5, 0.24, 12, 0x27687C, 0xFF6A6E);
	public static final EntityType<HydraMobs.PlagueToad> PLAGUE_TOAD = add("plague_toad", HydraMobs.PlagueToad::new, 1.1f, 0.95f, false, 36, 4, 0.27, 0, 0x6E6B38, 0xB4FF48);
	public static final EntityType<HydraMobs.SnowApe> SNOW_APE = add("snow_ape", HydraMobs.SnowApe::new, 1.2f, 1.9f, false, 48, 5, 0.25, 4, 0xD5E0EA, 0xCC5A58);
	public static final EntityType<HydraMobs.StormIbex> STORM_IBEX = add("storm_ibex", HydraMobs.StormIbex::new, 1.1f, 1.6f, false, 42, 5, 0.3, 4, 0x56608A, 0xFFF06E);
	public static final EntityType<HydraMobs.HydraSpawn> HYDRA_SPAWN = add("hydra_spawn", HydraMobs.HydraSpawn::new, 1.1f, 1.9f, false, 54, 5, 0.27, 6, 0x1B1826, 0x7C3CFF);

	/** Bos kecil dungeon Hydra. HydraZone.guard menentukan yang menjaga tiap zona; Belut Purba, Kepala Hydra, Golem Retak, Ksatria Beku, Penunggang Badai, dan Raja Bara disimpan: hanya keluar lewat /summon atau telurnya. */
	public static final Map<String, EntityType<? extends HydraBoss>> BOSSES = new LinkedHashMap<>();

	public static final EntityType<RootWarden> ROOT_WARDEN = boss("root_warden", RootWarden::new, 3, 5.4f, 1.35, false, 620, 7, 0.24, 6, 0x59442F, 0x7CCFFF);
	public static final EntityType<SpiderQueen> SPIDER_QUEEN = boss("spider_queen", SpiderQueen::new, 3.4f, 2.8f, 1.3, false, 780, 8, 0.3, 8, 0x33283A, 0x9BE83C);
	public static final EntityType<CrackedGolem> CRACKED_GOLEM = boss("cracked_golem", CrackedGolem::new, 3.2f, 4.6f, 1.4, false, 980, 9, 0.21, 12, 0x8D877D, 0xFFC83D);
	public static final EntityType<AncientEel> ANCIENT_EEL = boss("ancient_eel", AncientEel::new, 2.4f, 2.8f, 1.6, false, 1180, 10, 0.29, 9, 0x41303D, 0x52E4EF);
	public static final EntityType<AbyssKraken> ABYSS_KRAKEN = boss("abyss_kraken", AbyssKraken::new, 3, 4.2f, 1.7, false, 1180, 10, 0.16, 9, 0x571F2E, 0x46DCF4);
	public static final EntityType<SporeQueen> SPORE_QUEEN = boss("spore_queen", SporeQueen::new, 2.4f, 5, 1.3, false, 1400, 11, 0.27, 8, 0xDDD2B4, 0xB8203A);
	public static final EntityType<FrostKnight> FROST_KNIGHT = boss("frost_knight", FrostKnight::new, 1.6f, 3.5f, 1.35, false, 1650, 12, 0.32, 14, 0x8EA4B8, 0xA6E4FA);
	public static final EntityType<StormRider> STORM_RIDER = boss("storm_rider", StormRider::new, 2.2f, 5.2f, 1.25, false, 1950, 13, 0.34, 10, 0x7388BD, 0xFFE964);
	public static final EntityType<EmberKing> EMBER_KING = boss("ember_king", EmberKing::new, 2.6f, 5.4f, 1.45, true, 2300, 14, 0.28, 16, 0x4D474B, 0xFFA02C);
	public static final EntityType<FacelessShade> FACELESS_SHADE = boss("faceless_shade", FacelessShade::new, 1.8f, 4.8f, 1.5, true, 2700, 15, 0.36, 10, 0x2C2350, 0x6EF0DC);
	public static final EntityType<HydraHead> HYDRA_HEAD = boss("hydra_head", HydraHead::new, 2, 5, 2.2, true, 3200, 16, 0, 14, 0x1B1826, 0x7C3CFF);

	public static final EntityType<MawWorm> MAW_WORM = boss("maw_worm", MawWorm::new, 1.9f, 4.2f, 1.7, false, 1000, 9, 0.2, 12, 0x6B4A30, 0xFFAB1E);
	public static final EntityType<RimeRavener> RIME_RAVENER = boss("rime_ravener", RimeRavener::new, 1.4f, 3.6f, 1.95, false, 1650, 12, 0.34, 10, 0x3C4858, 0x28C4FF);
	public static final EntityType<StormEye> STORM_EYE = boss("storm_eye", StormEye::new, 1.8f, 4, 2, false, 1950, 13, 0.3, 10, 0x453257, 0xFFE440);
	public static final EntityType<PyreCentipede> PYRE_CENTIPEDE = boss("pyre_centipede", PyreCentipede::new, 2, 2.4f, 1.9, true, 2300, 14, 0.32, 16, 0x40322E, 0xFF8418);
	public static final EntityType<GraveDragon> GRAVE_DRAGON = boss("grave_dragon", GraveDragon::new, 2.6f, 3.6f, 2.2, true, 3200, 16, 0.26, 14, 0xA3947A, 0xFF3420);

	/** Penghuni lantai 100. Nyawanya hanya angka di bar; yang dipukul adalah HydraPart, dengan angka di Balance. */
	public static final EntityType<Hydra> HYDRA = create("hydra", Hydra::new, 2.6f, 2.2f, true, attributes(1_000_000, 18, 0, 0)
			.add(Attributes.FOLLOW_RANGE, 100).add(Attributes.KNOCKBACK_RESISTANCE, 1).add(Attributes.SCALE, 8), 0x1B1826, 0x7C3CFF);

	private ModMonsters() {}

	/** scale membesarkan model dan badannya sekaligus. */
	private static <T extends HydraBoss> EntityType<T> boss(String name, EntityType.EntityFactory<T> factory, float width, float height, double scale, boolean fireproof,
			double health, double damage, double speed, double armor, int eggBase, int eggSpots) {
		EntityType<T> type = create(name, factory, width, height, fireproof, attributes(health, damage, speed, armor)
				.add(Attributes.FOLLOW_RANGE, 48).add(Attributes.STEP_HEIGHT, 1.6).add(Attributes.KNOCKBACK_RESISTANCE, 1).add(Attributes.SCALE, scale), eggBase, eggSpots);
		BOSSES.put(name, type);
		return type;
	}

	private static <T extends CaveMob> EntityType<T> add(String name, EntityType.EntityFactory<T> factory, float width, float height, boolean fireproof,
			double health, double damage, double speed, double armor, int eggBase, int eggSpots) {
		EntityType<T> type = create(name, factory, width, height, fireproof, attributes(health, damage, speed, armor).add(Attributes.FOLLOW_RANGE, 28).add(Attributes.STEP_HEIGHT, 1), eggBase, eggSpots, true);
		ALL.put(name, type);
		return type;
	}

	private static AttributeSupplier.Builder attributes(double health, double damage, double speed, double armor) {
		return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, health).add(Attributes.ATTACK_DAMAGE, damage)
				.add(Attributes.MOVEMENT_SPEED, speed).add(Attributes.FLYING_SPEED, speed).add(Attributes.ARMOR, armor);
	}

	/** Warna telur dibaca port/data.py dari baris pendaftaran di atas, lalu ditulis ke assets/mineadd/items. */
	private static <T extends CaveMob> EntityType<T> create(String name, EntityType.EntityFactory<T> factory, float width, float height, boolean fireproof,
			AttributeSupplier.Builder attributes, int eggBase, int eggSpots) {
		return create(name, factory, width, height, fireproof, attributes, eggBase, eggSpots, false);
	}

	/** gone: menghilang di tingkat Peaceful, seperti monster biasa. Bos tidak. */
	private static <T extends CaveMob> EntityType<T> create(String name, EntityType.EntityFactory<T> factory, float width, float height, boolean fireproof,
			AttributeSupplier.Builder attributes, int eggBase, int eggSpots, boolean gone) {
		EntityType.Builder<T> builder = EntityType.Builder.of(factory, MobCategory.MONSTER).sized(width, height).eyeHeight(height * 0.85f).clientTrackingRange(8);
		if (gone) {
			builder.notInPeaceful();
		}
		EntityType<T> type = Registry.register(BuiltInRegistries.ENTITY_TYPE, Mineadd.id(name), (fireproof ? builder.fireImmune() : builder).build(ResourceKey.create(Registries.ENTITY_TYPE, Mineadd.id(name))));
		FabricDefaultAttributeRegistry.register(type, attributes);
		Item egg = Registry.register(BuiltInRegistries.ITEM, Mineadd.id(name + "_spawn_egg"), new SpawnEggItem(Ids.item(name + "_spawn_egg").spawns(type)));
		// Hydra adalah kejutan di lantai 100, jadi tidak dipajang di menu kreatif
		if (!name.startsWith("hydra")) {
			CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.SPAWN_EGGS).register(tab -> tab.accept(egg));
		}
		return type;
	}

	/** Memanggilnya cukup untuk mendaftarkan semuanya. */
	public static void register() {}
}
