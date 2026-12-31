package com.mineadd.registry;

import com.mineadd.Mineadd;
import com.mojang.serialization.MapCodec;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import net.fabricmc.fabric.api.recipe.v1.sync.RecipeSynchronization;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeBookCategories;
import net.minecraft.world.item.crafting.RecipeBookCategory;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

/** Resep stasiun kita sendiri. Minecraft tidak lagi mengirim resep ke pemain, jadi yang didaftarkan di sini dikirim lewat Fabric supaya layarnya bisa menampilkannya. */
public final class Recipes {
	private Recipes() {}

	/** Resep yang tidak masuk buku resep bawaan; daftarnya ada di layar stasiunnya sendiri. */
	public interface Station<T extends RecipeInput> extends Recipe<T> {
		/** Salinan baru hasilnya. */
		ItemStack result();

		@Override
		default ItemStack assemble(T in) {
			return result();
		}

		@Override
		default boolean isSpecial() {
			return true;
		}

		@Override
		default boolean showNotification() {
			return false;
		}

		@Override
		default String group() {
			return "";
		}

		@Override
		default PlacementInfo placementInfo() {
			return PlacementInfo.NOT_PLACEABLE;
		}

		@Override
		default RecipeBookCategory recipeBookCategory() {
			return RecipeBookCategories.CRAFTING_MISC;
		}
	}

	public static <R extends Recipe<?>> RecipeType<R> type(String name) {
		return Registry.register(BuiltInRegistries.RECIPE_TYPE, Mineadd.id(name), new RecipeType<>() {
			@Override
			public String toString() {
				return Mineadd.ID + ":" + name;
			}
		});
	}

	public static <R extends Recipe<?>> RecipeSerializer<R> serializer(String name, MapCodec<R> codec, StreamCodec<RegistryFriendlyByteBuf, R> stream) {
		RecipeSerializer<R> made = Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, Mineadd.id(name), new RecipeSerializer<>(codec, stream));
		RecipeSynchronization.synchronizeRecipeSerializer(made);
		return made;
	}

	/** Sama di server dan client, asal jenisnya didaftarkan lewat {@link #serializer}. */
	public static <I extends RecipeInput, R extends Recipe<I>> Collection<RecipeHolder<R>> all(Level level, RecipeType<R> type) {
		return level.recipeAccess() instanceof RecipeManager server ? server.getAllOfType(type) : level.recipeAccess().getSynchronizedRecipes().getAllOfType(type);
	}

	public static <I extends RecipeInput, R extends Recipe<I>> Optional<R> find(Level level, RecipeType<R> type, I in) {
		return all(level, type).stream().map(RecipeHolder::value).filter(r -> r.matches(in, level)).findFirst();
	}
}
