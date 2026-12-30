package com.mineadd.lab;

import com.mineadd.Mineadd;
import com.mineadd.registry.ModParticles.Element;
import com.mojang.serialization.Codec;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

/** Yang sama pada resep meja racik dan tungku paduan: unsurnya, dan apakah sudah dikenal sejak awal atau harus ditemukan. Berkasnya dibuat models/matriks.py. */
public interface LabRecipe<T extends RecipeInput> extends Recipe<T> {
	Codec<Element> ELEMENT = Codec.STRING.xmap(s -> Element.valueOf(s.toUpperCase(Locale.ROOT)), e -> e.name().toLowerCase(Locale.ROOT));
	StreamCodec<io.netty.buffer.ByteBuf, Element> ELEMENT_STREAM = ByteBufCodecs.VAR_INT.map(i -> Element.values()[i], Element::ordinal);

	Element element();

	/** Muncul di daftar sejak awal, tanpa harus ditemukan. */
	boolean known();

	ItemStack result();

	/** Bahan dan jumlahnya, untuk petunjuk dan untuk mengisi otomatis. */
	List<Part> parts();

	record Part(Ingredient ingredient, int count) {
		static final Codec<Part> CODEC = com.mojang.serialization.codecs.RecordCodecBuilder.create(i -> i.group(
				Ingredient.CODEC_NONEMPTY.fieldOf("ingredient").forGetter(Part::ingredient), Codec.intRange(1, 64).optionalFieldOf("count", 1).forGetter(Part::count)).apply(i, Part::new));
		static final StreamCodec<RegistryFriendlyByteBuf, Part> STREAM = StreamCodec.composite(Ingredient.CONTENTS_STREAM_CODEC, Part::ingredient, ByteBufCodecs.VAR_INT, Part::count, Part::new);
	}

	/** Urutan yang sama di server dan client, karena menu memakai nomor urutnya: yang dikenal sejak awal dulu. */
	static <R extends LabRecipe<?>> List<RecipeHolder<R>> sorted(Level level, RecipeType<R> type) {
		return level.getRecipeManager().getRecipes().stream().filter(r -> r.value().getType() == type).map(r -> {
			@SuppressWarnings("unchecked")
			RecipeHolder<R> holder = (RecipeHolder<R>) r;
			return holder;
		}).sorted(Comparator.<RecipeHolder<R>, Boolean>comparing(r -> !r.value().known()).thenComparing(RecipeHolder::id)).toList();
	}

	static <R extends LabRecipe<?>> RecipeType<R> type(String name) {
		return Registry.register(BuiltInRegistries.RECIPE_TYPE, Mineadd.id(name), new RecipeType<>() {
			@Override
			public String toString() {
				return Mineadd.ID + ":" + name;
			}
		});
	}

	static <R extends LabRecipe<?>> RecipeSerializer<R> serializer(String name, com.mojang.serialization.MapCodec<R> codec, StreamCodec<RegistryFriendlyByteBuf, R> stream) {
		return Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, Mineadd.id(name), new RecipeSerializer<>() {
			@Override
			public com.mojang.serialization.MapCodec<R> codec() {
				return codec;
			}

			@Override
			public StreamCodec<RegistryFriendlyByteBuf, R> streamCodec() {
				return stream;
			}
		});
	}

	@Override
	default ItemStack assemble(T in, net.minecraft.core.HolderLookup.Provider registries) {
		return result().copy();
	}

	@Override
	default ItemStack getResultItem(net.minecraft.core.HolderLookup.Provider registries) {
		return result();
	}

	@Override
	default boolean canCraftInDimensions(int width, int height) {
		return true;
	}

	@Override
	default net.minecraft.core.NonNullList<Ingredient> getIngredients() {
		return net.minecraft.core.NonNullList.of(Ingredient.EMPTY, parts().stream().map(Part::ingredient).toArray(Ingredient[]::new));
	}

	/** Buku resep bawaan tidak punya halaman untuk stasiun ini. */
	@Override
	default boolean isSpecial() {
		return true;
	}
}
