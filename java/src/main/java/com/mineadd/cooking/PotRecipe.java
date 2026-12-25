package com.mineadd.cooking;

import com.mineadd.Mineadd;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapelessRecipe;

/** Resep panci masak: bahan tanpa urutan, isi berkasnya sama dengan resep tanpa bentuk bawaan. Jumlah hasil = jumlah porsi. */
public class PotRecipe extends ShapelessRecipe {
	public static final RecipeType<PotRecipe> TYPE = Registry.register(BuiltInRegistries.RECIPE_TYPE, Mineadd.id("cooking_pot"), new RecipeType<>() {
		@Override
		public String toString() {
			return "mineadd:cooking_pot";
		}
	});
	public static final RecipeSerializer<PotRecipe> SERIALIZER = Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, Mineadd.id("cooking_pot"), new RecipeSerializer<>() {
		@Override
		public MapCodec<PotRecipe> codec() {
			return RecipeSerializer.SHAPELESS_RECIPE.codec().xmap(PotRecipe::new, recipe -> recipe);
		}

		@Override
		public StreamCodec<RegistryFriendlyByteBuf, PotRecipe> streamCodec() {
			return RecipeSerializer.SHAPELESS_RECIPE.streamCodec().map(PotRecipe::new, recipe -> recipe);
		}
	});

	private PotRecipe(ShapelessRecipe from) {
		super(from.getGroup(), from.category(), from.getResultItem(null), from.getIngredients());
	}

	public ItemStack dish() {
		return getResultItem(null).copy();
	}

	@Override
	public RecipeSerializer<?> getSerializer() {
		return SERIALIZER;
	}

	@Override
	public RecipeType<?> getType() {
		return TYPE;
	}

	/** Buku resep bawaan tidak punya halaman untuk panci. */
	@Override
	public boolean isSpecial() {
		return true;
	}
}
