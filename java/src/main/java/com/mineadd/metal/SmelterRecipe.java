package com.mineadd.metal;

import com.mineadd.Mineadd;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

/** Resep Tungku Lebur: logam + campuran, masing-masing dengan jumlah. Berkasnya dibuat models/logam.py. */
public record SmelterRecipe(Ingredient metal, int metalCount, Ingredient mix, int mixCount, ItemStack result, int time) implements Recipe<SmelterRecipe.Input> {
	public record Input(ItemStack metal, ItemStack mix) implements RecipeInput {
		@Override
		public ItemStack getItem(int slot) {
			return slot == 0 ? metal : mix;
		}

		@Override
		public int size() {
			return 2;
		}
	}

	private static final Codec<Integer> COUNT = Codec.intRange(1, 64);
	private static final MapCodec<SmelterRecipe> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
			Ingredient.CODEC_NONEMPTY.fieldOf("metal").forGetter(SmelterRecipe::metal), COUNT.optionalFieldOf("metal_count", 1).forGetter(SmelterRecipe::metalCount),
			Ingredient.CODEC_NONEMPTY.fieldOf("mix").forGetter(SmelterRecipe::mix), COUNT.optionalFieldOf("mix_count", 1).forGetter(SmelterRecipe::mixCount),
			ItemStack.STRICT_CODEC.fieldOf("result").forGetter(SmelterRecipe::result), Codec.intRange(1, 72000).fieldOf("time").forGetter(SmelterRecipe::time)).apply(i, SmelterRecipe::new));
	private static final StreamCodec<RegistryFriendlyByteBuf, SmelterRecipe> STREAM_CODEC = StreamCodec.composite(
			Ingredient.CONTENTS_STREAM_CODEC, SmelterRecipe::metal, ByteBufCodecs.VAR_INT, SmelterRecipe::metalCount,
			Ingredient.CONTENTS_STREAM_CODEC, SmelterRecipe::mix, ByteBufCodecs.VAR_INT, SmelterRecipe::mixCount,
			ItemStack.STREAM_CODEC, SmelterRecipe::result, ByteBufCodecs.VAR_INT, SmelterRecipe::time, SmelterRecipe::new);
	public static final RecipeType<SmelterRecipe> TYPE = Registry.register(BuiltInRegistries.RECIPE_TYPE, Mineadd.id("smelter"), new RecipeType<>() {
		@Override
		public String toString() {
			return "mineadd:smelter";
		}
	});
	public static final RecipeSerializer<SmelterRecipe> SERIALIZER = Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, Mineadd.id("smelter"), new RecipeSerializer<>() {
		@Override
		public MapCodec<SmelterRecipe> codec() {
			return CODEC;
		}

		@Override
		public StreamCodec<RegistryFriendlyByteBuf, SmelterRecipe> streamCodec() {
			return STREAM_CODEC;
		}
	});

	@Override
	public boolean matches(Input in, Level level) {
		return metal.test(in.metal()) && in.metal().getCount() >= metalCount && mix.test(in.mix()) && in.mix().getCount() >= mixCount;
	}

	@Override
	public ItemStack assemble(Input in, HolderLookup.Provider registries) {
		return result.copy();
	}

	@Override
	public boolean canCraftInDimensions(int width, int height) {
		return true;
	}

	@Override
	public ItemStack getResultItem(HolderLookup.Provider registries) {
		return result;
	}

	@Override
	public NonNullList<Ingredient> getIngredients() {
		return NonNullList.of(Ingredient.EMPTY, metal, mix);
	}

	@Override
	public RecipeSerializer<?> getSerializer() {
		return SERIALIZER;
	}

	@Override
	public RecipeType<?> getType() {
		return TYPE;
	}

	/** Buku resep bawaan tidak punya halaman untuk tungku ini; daftarnya ada di layarnya sendiri. */
	@Override
	public boolean isSpecial() {
		return true;
	}
}
