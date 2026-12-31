package com.mineadd.registry;

import net.minecraft.resources.ResourceKey;
import net.minecraft.core.registries.Registries;
import com.mineadd.Mineadd;
import com.mineadd.entity.ArcaneFxEntity;
import com.mineadd.entity.AriaEntity;
import com.mineadd.entity.EldwynEntity;
import com.mineadd.entity.GarranEntity;
import com.mineadd.entity.GravewardenEntity;
import com.mineadd.entity.GuardianEntity;
import com.mineadd.entity.KaelEntity;
import com.mineadd.entity.MiraEntity;
import com.mineadd.entity.NeshaEntity;
import com.mineadd.entity.SelinEntity;
import com.mineadd.entity.LioEntity;
import com.mineadd.entity.LioShadowEntity;
import com.mineadd.entity.RhodanEntity;
import com.mineadd.entity.SkillFxEntity;
import com.mineadd.entity.TorenEntity;
import com.mineadd.entity.boss.HydraPart;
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
	public static final EntityType<RhodanEntity> RHODAN = register("rhodan",
			EntityType.Builder.of(RhodanEntity::new, MobCategory.MISC).sized(0.9f, 2.1f).clientTrackingRange(10));
	public static final EntityType<LioEntity> LIO = register("lio",
			EntityType.Builder.of(LioEntity::new, MobCategory.MISC).sized(0.6f, 1.8f).clientTrackingRange(10));
	public static final EntityType<EldwynEntity> ELDWYN = register("eldwyn",
			EntityType.Builder.of(EldwynEntity::new, MobCategory.MISC).sized(0.6f, 1.9f).clientTrackingRange(10));
	/** Dua ini hanya muncul lewat ultimate Lio dan Eldwyn, dan tidak pernah tersimpan ke world. */
	public static final EntityType<LioShadowEntity> LIO_SHADOW = register("lio_shadow",
			EntityType.Builder.of(LioShadowEntity::new, MobCategory.MISC).sized(0.6f, 1.8f).noSave().noSummon().clientTrackingRange(10));
	public static final EntityType<GuardianEntity> GUARDIAN = register("guardian",
			EntityType.Builder.of(GuardianEntity::new, MobCategory.MISC).sized(1.5f, 3.2f).noSave().fireImmune().clientTrackingRange(10));
	public static final EntityType<GravewardenEntity> GRAVEWARDEN = register("gravewarden",
			EntityType.Builder.of(GravewardenEntity::new, MobCategory.MONSTER).notInPeaceful().sized(1.1f, 3.3f).eyeHeight(2.9f)
					.clientTrackingRange(10));
	public static final EntityType<ArcaneFxEntity> ARCANE_FX = register("arcane_fx",
			EntityType.Builder.of(ArcaneFxEntity::new, MobCategory.MISC).sized(0.1f, 0.1f).noSave().noSummon()
					.fireImmune().clientTrackingRange(10).updateInterval(20));

	public static final EntityType<SkillFxEntity> SKILL_FX = register("skill_fx",
			EntityType.Builder.of(SkillFxEntity::new, MobCategory.MISC).sized(0.1f, 0.1f).noSave().noSummon()
					.fireImmune().clientTrackingRange(10).updateInterval(1));

	/** Bagian tubuh Hydra yang bisa dipukul. Tidak digambar. */
	public static final EntityType<HydraPart> HYDRA_PART = register("hydra_part",
			EntityType.Builder.of(HydraPart::new, MobCategory.MISC).sized(1, 1).noSave().noSummon().clientTrackingRange(10).updateInterval(2));

	private ModEntities() {}

	private static <T extends Entity> EntityType<T> register(String name, EntityType.Builder<T> builder) {
		return Registry.register(BuiltInRegistries.ENTITY_TYPE, Mineadd.id(name), builder.build(ResourceKey.create(Registries.ENTITY_TYPE, Mineadd.id(name))));
	}

	public static void register() {
		FabricDefaultAttributeRegistry.register(ARIA, AriaEntity.attributes());
		FabricDefaultAttributeRegistry.register(GARRAN, GarranEntity.attributes());
		FabricDefaultAttributeRegistry.register(KAEL, KaelEntity.attributes());
		FabricDefaultAttributeRegistry.register(TOREN, TorenEntity.attributes());
		FabricDefaultAttributeRegistry.register(SELIN, SelinEntity.attributes());
		FabricDefaultAttributeRegistry.register(MIRA, MiraEntity.attributes());
		FabricDefaultAttributeRegistry.register(NESHA, NeshaEntity.attributes());
		FabricDefaultAttributeRegistry.register(RHODAN, RhodanEntity.attributes());
		FabricDefaultAttributeRegistry.register(LIO, LioEntity.attributes());
		FabricDefaultAttributeRegistry.register(ELDWYN, EldwynEntity.attributes());
		FabricDefaultAttributeRegistry.register(LIO_SHADOW, LioShadowEntity.attributes());
		FabricDefaultAttributeRegistry.register(HYDRA_PART, HydraPart.attributes());
		FabricDefaultAttributeRegistry.register(GUARDIAN, GuardianEntity.attributes());
		FabricDefaultAttributeRegistry.register(GRAVEWARDEN, GravewardenEntity.attributes());
		ModMonsters.register();
	}
}
