package com.mineadd.registry;

import com.mineadd.Mineadd;
import com.mineadd.entity.ArcaneFxEntity;
import com.mineadd.entity.AriaEntity;
import com.mineadd.entity.GarranEntity;
import com.mineadd.entity.GravewardenEntity;
import com.mineadd.entity.KaelEntity;
import com.mineadd.entity.MiraEntity;
import com.mineadd.entity.NeshaEntity;
import com.mineadd.entity.SelinEntity;
import com.mineadd.entity.TorenEntity;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

public final class ModEntities {
	public static final EntityType<AriaEntity> ARIA = register("aria",
			EntityType.Builder.of(AriaEntity::new, MobCategory.MISC).sized(0.6f, 1.8f).clientTrackingRange(10));
	public static final EntityType<GarranEntity> GARRAN = register("garran",
			EntityType.Builder.of(GarranEntity::new, MobCategory.MISC).sized(0.8f, 1.9f).clientTrackingRange(10));
	public static final EntityType<KaelEntity> KAEL = register("kael",
			EntityType.Builder.of(KaelEntity::new, MobCategory.MISC).sized(0.6f, 1.8f).clientTrackingRange(10));
	public static final EntityType<TorenEntity> TOREN = register("toren",
			EntityType.Builder.of(TorenEntity::new, MobCategory.MISC).sized(0.7f, 1.9f).clientTrackingRange(10));
	public static final EntityType<SelinEntity> SELIN = register("selin",
			EntityType.Builder.of(SelinEntity::new, MobCategory.MISC).sized(0.6f, 1.9f).clientTrackingRange(10));
	public static final EntityType<MiraEntity> MIRA = register("mira",
			EntityType.Builder.of(MiraEntity::new, MobCategory.MISC).sized(0.6f, 1.9f).clientTrackingRange(10));
	public static final EntityType<NeshaEntity> NESHA = register("nesha",
			EntityType.Builder.of(NeshaEntity::new, MobCategory.MISC).sized(0.6f, 1.9f).clientTrackingRange(10));
	public static final EntityType<GravewardenEntity> GRAVEWARDEN = register("gravewarden",
			EntityType.Builder.of(GravewardenEntity::new, MobCategory.MONSTER).sized(1.1f, 3.3f).eyeHeight(2.9f)
					.clientTrackingRange(10));
	public static final EntityType<ArcaneFxEntity> ARCANE_FX = register("arcane_fx",
			EntityType.Builder.of(ArcaneFxEntity::new, MobCategory.MISC).sized(0.1f, 0.1f).noSave().noSummon()
					.fireImmune().clientTrackingRange(10).updateInterval(20));

	private ModEntities() {}

	private static <T extends Entity> EntityType<T> register(String name, EntityType.Builder<T> builder) {
		return Registry.register(BuiltInRegistries.ENTITY_TYPE, Mineadd.id(name), builder.build(name));
	}

	public static void register() {
		FabricDefaultAttributeRegistry.register(ARIA, AriaEntity.attributes());
		FabricDefaultAttributeRegistry.register(GARRAN, GarranEntity.attributes());
		FabricDefaultAttributeRegistry.register(KAEL, KaelEntity.attributes());
		FabricDefaultAttributeRegistry.register(TOREN, TorenEntity.attributes());
		FabricDefaultAttributeRegistry.register(SELIN, SelinEntity.attributes());
		FabricDefaultAttributeRegistry.register(MIRA, MiraEntity.attributes());
		FabricDefaultAttributeRegistry.register(NESHA, NeshaEntity.attributes());
		FabricDefaultAttributeRegistry.register(GRAVEWARDEN, GravewardenEntity.attributes());
	}
}
