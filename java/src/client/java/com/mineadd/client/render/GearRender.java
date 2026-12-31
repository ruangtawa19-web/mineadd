package com.mineadd.client.render;

import com.geckolib.animatable.client.GeoRenderProvider;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.GeoArmorRenderer;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.layer.builtin.AutoGlowingGeoLayer;
import com.mineadd.Mineadd;
import com.mineadd.item.gear.GearArmorItem;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

/** Zirah 3D. Tarikan busur, tameng, dan bagian senjata yang menyala diatur di assets/mineadd/items dan models/item. */
public final class GearRender {
	private GearRender() {}

	public static void register() {
		GearArmorItem.client = item -> new GeoRenderProvider() {
			private GeoArmorRenderer<?, ?> renderer;

			@Override
			public GeoArmorRenderer<?, ?> getGeoArmorRenderer(ItemStack stack, EquipmentSlot slot) {
				if (renderer == null) {
					renderer = new Armor<HumanoidRenderState>(item.set);
				}
				return renderer;
			}
		};
	}

	private static final class Armor<R extends HumanoidRenderState> extends GeoArmorRenderer<GearArmorItem, R> {
		Armor(String set) {
			super(new GeoModel<>() {
				@Override
				public Identifier getModelResource(GeoRenderState state) {
					return Mineadd.id("armor_" + set);
				}

				@Override
				public Identifier getTextureResource(GeoRenderState state) {
					return Mineadd.id("textures/entity/armor_" + set + ".png");
				}

				@Override
				public Identifier getAnimationResource(GearArmorItem item) {
					return Mineadd.id("armor_" + set);
				}
			});
			withRenderLayer(new AutoGlowingGeoLayer<>(this));
		}
	}
}
