package com.mineadd.client.render;

import com.mineadd.Mineadd;
import com.mineadd.cooking.CookRules;
import com.mineadd.cooking.Dish;
import com.mineadd.cooking.Food;
import com.mineadd.cooking.Kitchen;
import com.mineadd.cooking.Part;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import net.minecraft.client.color.item.ItemTintSource;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.properties.select.SelectItemModelProperty;
import net.minecraft.core.Registry;
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** Gambar hidangan dan bagian mob dirakit dari isinya: potongan mana yang tampak, dan warnanya. */
public final class DishLook {
	private DishLook() {}

	public static void register() {
		Registry.register(BuiltInClientRegistries.ITEM_TINT_SOURCE_TYPE, Mineadd.id("hidangan"), Tint.CODEC);
		Registry.register(BuiltInClientRegistries.SELECT_ITEM_MODEL_PROPERTY_TYPE, Mineadd.id("hidangan"), Pick.TYPE);
	}

	private static @Nullable Part mob(ItemStack stack) {
		Dish dish = stack.get(Kitchen.DISH);
		return dish == null ? stack.get(Kitchen.PART) : dish.part();
	}

	/** part: "main", "second", "spice", atau "mob". */
	record Pick(String part) implements SelectItemModelProperty<String> {
		static final SelectItemModelProperty.Type<Pick, String> TYPE = SelectItemModelProperty.Type.create(Codec.STRING.fieldOf("part").xmap(Pick::new, Pick::part), Codec.STRING);

		@Override
		public @Nullable String get(ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity owner, int seed, ItemDisplayContext context) {
			if (part.equals("mob")) {
				Part mob = mob(stack);
				return mob == null ? null : mob.kind().id();
			}
			Dish dish = stack.get(Kitchen.DISH);
			Food food = dish == null ? null : part.equals("main") ? dish.main() : part.equals("second") ? dish.second() : dish.foods().stream().filter(f -> f.spice).findFirst().orElse(null);
			return food == null ? null : food.id();
		}

		@Override
		public SelectItemModelProperty.Type<Pick, String> type() {
			return TYPE;
		}

		@Override
		public Codec<String> valueCodec() {
			return Codec.STRING;
		}
	}

	/** part: "fill" = kuah atau isinya, "mob" = warna mobnya. */
	record Tint(String part) implements ItemTintSource {
		static final MapCodec<Tint> CODEC = Codec.STRING.fieldOf("part").xmap(Tint::new, Tint::part);

		@Override
		public int calculate(ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity owner) {
			Dish dish = stack.get(Kitchen.DISH);
			Part mob = mob(stack);
			return part.equals("fill") && dish != null ? ARGB.opaque(dish.color()) : mob != null ? ARGB.opaque(CookRules.color(mob.mob())) : -1;
		}

		@Override
		public MapCodec<Tint> type() {
			return CODEC;
		}
	}
}
