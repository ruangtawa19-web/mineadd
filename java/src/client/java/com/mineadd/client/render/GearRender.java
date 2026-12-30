package com.mineadd.client.render;

import com.mineadd.Mineadd;
import com.mineadd.item.gear.Gear;
import com.mineadd.item.gear.GearArmorItem;
import com.mineadd.lab.Lab;
import com.mineadd.metal.Metals;
import java.util.function.Supplier;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.renderer.v1.Renderer;
import net.fabricmc.fabric.api.renderer.v1.RendererAccess;
import net.fabricmc.fabric.api.renderer.v1.material.RenderMaterial;
import net.fabricmc.fabric.api.renderer.v1.mesh.QuadEmitter;
import net.fabricmc.fabric.api.renderer.v1.model.ForwardingBakedModel;
import net.fabricmc.fabric.api.renderer.v1.render.RenderContext;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import software.bernie.geckolib.animatable.client.GeoRenderProvider;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoArmorRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

/** Tampilan perlengkapan: zirah 3D, tarikan busur, dan bagian senjata yang menyala dalam gelap. */
public final class GearRender {
	private GearRender() {}

	public static void register() {
		GearArmorItem.client = item -> new GeoRenderProvider() {
			private GeoArmorRenderer<?> renderer;

			@Override
			public <T extends LivingEntity> HumanoidModel<?> getGeoArmorRenderer(T entity, ItemStack stack, EquipmentSlot slot, HumanoidModel<T> original) {
				if (renderer == null) {
					renderer = new Armor(item.set);
				}
				return renderer;
			}
		};
		ItemProperties.register(Gear.CRYSTAL_BOW, ResourceLocation.withDefaultNamespace("pull"), (stack, level, user, seed) ->
				user == null || user.getUseItem() != stack ? 0 : (stack.getUseDuration(user) - user.getUseItemRemainingTicks()) / 20f);
		ItemProperties.register(Gear.CRYSTAL_BOW, ResourceLocation.withDefaultNamespace("pulling"), (stack, level, user, seed) ->
				user != null && user.isUsingItem() && user.getUseItem() == stack ? 1 : 0);
		ItemProperties.register(Gear.GRAVE_SHIELD, ResourceLocation.withDefaultNamespace("blocking"), (stack, level, user, seed) ->
				user != null && user.isUsingItem() && user.getUseItem() == stack ? 1 : 0);
		ModelLoadingPlugin.register(plugin -> plugin.modifyModelAfterBake().register((model, context) -> {
			// Model utama item hanya punya topLevelId; model tarikan busur hanya punya resourceId
			ResourceLocation id = context.topLevelId() == null ? context.resourceId() : context.topLevelId().id();
			boolean gear = id != null && Stream.of(Gear.all(), Metals.items(), Lab.items()).flatMap(java.util.Collection::stream).anyMatch(item -> BuiltInRegistries.ITEM.getKey(item).getNamespace().equals(id.getNamespace())
					&& id.getPath().replace("item/", "").startsWith(BuiltInRegistries.ITEM.getKey(item).getPath()));
			return model != null && gear && glows(model) ? new Glow(model) : model;
		}));
	}

	private static boolean glows(BakedModel model) {
		for (int i = 0; i <= 6; i++) {
			Direction side = i == 6 ? null : Direction.from3DDataValue(i);
			if (model.getQuads(null, side, RandomSource.create(0)).stream().anyMatch(q -> q.getTintIndex() == 1)) {
				return true;
			}
		}
		return false;
	}

	/** Sisi bertanda tintindex 1 digambar dengan cahaya penuh. Tanda itu dipasang java/models/item.py. */
	private static final class Glow extends ForwardingBakedModel {
		Glow(BakedModel model) {
			wrapped = model;
		}

		@Override
		public boolean isVanillaAdapter() {
			return false;
		}

		@Override
		public void emitItemQuads(ItemStack stack, Supplier<RandomSource> random, RenderContext context) {
			Renderer renderer = RendererAccess.INSTANCE.getRenderer();
			RenderMaterial plain = renderer.materialFinder().find(), bright = renderer.materialFinder().emissive(true).disableDiffuse(true).find();
			QuadEmitter out = context.getEmitter();
			for (int i = 0; i <= 6; i++) {
				Direction side = i == 6 ? null : Direction.from3DDataValue(i);
				for (BakedQuad quad : wrapped.getQuads(null, side, random.get())) {
					out.fromVanilla(quad, quad.getTintIndex() == 1 ? bright : plain, side);
					out.colorIndex(-1).emit();
				}
			}
		}
	}

	private static final class Armor extends GeoArmorRenderer<GearArmorItem> {
		Armor(String set) {
			super(new GeoModel<>() {
				@Override
				public ResourceLocation getModelResource(GearArmorItem item) {
					return Mineadd.id("geo/armor_" + set + ".geo.json");
				}

				@Override
				public ResourceLocation getTextureResource(GearArmorItem item) {
					return Mineadd.id("textures/entity/armor_" + set + ".png");
				}

				@Override
				public ResourceLocation getAnimationResource(GearArmorItem item) {
					return Mineadd.id("animations/armor_" + set + ".animation.json");
				}
			});
			addRenderLayer(new AutoGlowingGeoLayer<>(this));
		}
	}
}
