package com.mineadd.realm;

import net.minecraft.core.Holder;
import static java.util.Map.entry;

import com.mineadd.Mineadd;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.functions.SetItemCountFunction;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;
import net.minecraft.world.level.storage.loot.providers.number.ints.ConstantValue;
import net.minecraft.world.level.storage.loot.providers.number.ints.UniformGenerator;

/**
 * Bahan yang dulu hanya ada di Nether dan End, sekarang dari monster dan peti dungeon yang cocok. Balok bangunannya lewat resep
 * di models/pengganti.py. Ditambahkan ke tabel yang ada, jadi drop asli tiap monster tetap di models/item.py.
 */
public final class Substitutes {
	private record Extra(Item item, float chance, int most) {
	}

	/** Loot table Mineadd dan isi tambahannya. Angkanya tebakan awal; netherite dan elytra sengaja langka. */
	private static final Map<String, List<Extra>> EXTRAS = Map.ofEntries(
			entry("entities/lost_miner", List.of(new Extra(Items.QUARTZ, 0.35f, 3))),
			entry("entities/shard_archer", List.of(new Extra(Items.QUARTZ, 0.4f, 3))),
			entry("entities/spore_creeper", List.of(new Extra(Items.NETHER_WART, 0.35f, 2))),
			entry("entities/cinder_skeleton", List.of(new Extra(Items.BLAZE_ROD, 0.4f, 1), new Extra(Items.WITHER_SKELETON_SKULL, 0.025f, 1))),
			entry("entities/ember_hound", List.of(new Extra(Items.BLAZE_POWDER, 0.4f, 2))),
			entry("entities/magma_creeper", List.of(new Extra(Items.MAGMA_CREAM, 0.4f, 1))),
			entry("entities/soul_lantern", List.of(new Extra(Items.GHAST_TEAR, 0.2f, 1), new Extra(Items.SOUL_SAND, 0.4f, 2))),
			entry("entities/coral_crab", List.of(new Extra(Items.SHULKER_SHELL, 0.12f, 1))),
			entry("chests/cave_deep", List.of(new Extra(Items.NETHER_WART, 0.3f, 4), new Extra(Items.SHULKER_SHELL, 0.12f, 2),
					new Extra(Items.DRAGON_BREATH, 0.15f, 2), new Extra(Items.NETHERITE_SCRAP, 0.06f, 1), new Extra(Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE, 0.04f, 1))),
			// Kepingan netherite sudah ada di isi asli peti ini
			entry("chests/hydra_abyss", List.of(new Extra(Items.SHULKER_SHELL, 0.2f, 2), new Extra(Items.DRAGON_BREATH, 0.25f, 3),
					new Extra(Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE, 0.08f, 1), new Extra(Items.ELYTRA, 0.03f, 1),
					new Extra(Items.RIB_ARMOR_TRIM_SMITHING_TEMPLATE, 0.03f, 1), new Extra(Items.SNOUT_ARMOR_TRIM_SMITHING_TEMPLATE, 0.03f, 1),
					new Extra(Items.SPIRE_ARMOR_TRIM_SMITHING_TEMPLATE, 0.03f, 1), new Extra(Items.PIGLIN_BANNER_PATTERN, 0.03f, 1), new Extra(Items.MUSIC_DISC_PIGSTEP, 0.03f, 1))));

	private Substitutes() {}

	static void register() {
		LootTableEvents.MODIFY.register((key, table, source, registries) -> {
			if (!source.isBuiltin() || !key.identifier().getNamespace().equals(Mineadd.ID)) {
				return;
			}
			for (Extra extra : EXTRAS.getOrDefault(key.identifier().getPath(), List.of())) {
				table.withPool(LootPool.lootPool().setRolls(Holder.direct(new ConstantValue(1))).when(LootItemRandomChanceCondition.randomChance(extra.chance))
						.add(LootItem.lootTableItem(extra.item).apply(SetItemCountFunction.setCount(Holder.direct(new UniformGenerator(Holder.direct(new ConstantValue(1)), Holder.direct(new ConstantValue(extra.most))))))));
			}
		});
	}
}
