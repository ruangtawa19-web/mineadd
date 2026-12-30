package com.mineadd.dungeon;

import com.mineadd.Mineadd;
import com.mineadd.entity.GravewardenEntity;
import java.util.Locale;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;

/** Drop tambahan semua monster dungeon menurut kelompok lantainya, jadi monster baru otomatis ikut. Isinya di loot_table/dungeon/. */
public final class DungeonDrops {
	private DungeonDrops() {}

	public static void register() {
		ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
			// Monster Mineadd sendiri menjatuhkan bagian tubuh dan bawaannya lewat loot_table/entities; bahan zona hanya untuk monster lain
			if (entity instanceof Enemy && (entity instanceof GravewardenEntity || !BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).getNamespace().equals(Mineadd.ID)) && entity.level() instanceof ServerLevel level && level.dimension() == Prologue.DIMENSION) {
				drop(level, entity, source, table(entity, Prologue.get(level.getServer()).run()));
			}
		});
	}

	static String table(LivingEntity entity, DungeonRun run) {
		if (entity instanceof GravewardenEntity) {
			return "warden";
		}
		int floor = run == null ? -1 : DungeonFloors.floorAt(run.origin(), entity.position());
		return (floor < 0 ? FloorTheme.UMBRA : DungeonFloors.THEMES[floor]).name().toLowerCase(Locale.ROOT); // aula dan arena = gua terdalam
	}

	public static void drop(ServerLevel level, LivingEntity entity, DamageSource source, String name) {
		LootTable table = level.getServer().reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE, Mineadd.id("dungeon/" + name)));
		table.getRandomItems(new LootParams.Builder(level).withParameter(LootContextParams.THIS_ENTITY, entity).withParameter(LootContextParams.ORIGIN, entity.position())
				.withParameter(LootContextParams.DAMAGE_SOURCE, source).create(LootContextParamSets.ENTITY), stack -> entity.spawnAtLocation(level, stack));
	}
}
