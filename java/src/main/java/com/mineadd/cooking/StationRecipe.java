package com.mineadd.cooking;

import com.mineadd.Mineadd;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.level.Level;

/** Resep stasiun masak: bahan tanpa urutan, alat yang harus terpasang, tingkat panas yang pas (1 sampai 8), dan lamanya. Berkasnya dibuat models/dapur.py. */
public final class StationRecipe implements Recipe<CraftingInput> {
	private static final MapCodec<StationRecipe> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
			Ingredient.CODEC_NONEMPTY.listOf(1, CookingStationBlockEntity.GRID).fieldOf("ingredients").forGetter(r -> r.parts), Tool.CODEC.listOf().fieldOf("tools").forGetter(r -> r.tools),
			ItemStack.STRICT_CODEC.fieldOf("result").forGetter(r -> r.result), Codec.intRange(1, CookingStationBlockEntity.LEVELS).fieldOf("heat").forGetter(r -> r.heat),
			Codec.intRange(20, 12000).fieldOf("time").forGetter(r -> r.time)).apply(i, StationRecipe::new));
	private static final StreamCodec<RegistryFriendlyByteBuf, StationRecipe> STREAM_CODEC = StreamCodec.composite(
			Ingredient.CONTENTS_STREAM_CODEC.apply(ByteBufCodecs.list()), r -> r.parts, ByteBufCodecs.VAR_INT.map(i -> Tool.values()[i], Tool::ordinal).apply(ByteBufCodecs.list()), r -> r.tools,
			ItemStack.STREAM_CODEC, r -> r.result, ByteBufCodecs.VAR_INT, r -> r.heat, ByteBufCodecs.VAR_INT, r -> r.time, StationRecipe::new);
	public static final RecipeType<StationRecipe> TYPE = Registry.register(BuiltInRegistries.RECIPE_TYPE, Mineadd.id("cooking_station"), new RecipeType<>() {
		@Override
		public String toString() {
			return "mineadd:cooking_station";
		}
	});
	public static final RecipeSerializer<StationRecipe> SERIALIZER = Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, Mineadd.id("cooking_station"), new RecipeSerializer<>() {
		@Override
		public MapCodec<StationRecipe> codec() {
			return CODEC;
		}

		@Override
		public StreamCodec<RegistryFriendlyByteBuf, StationRecipe> streamCodec() {
			return STREAM_CODEC;
		}
	});

	private final List<Ingredient> parts;
	private final List<Tool> tools;
	private final ItemStack result;
	private final int heat, time;
	/** Pencocokan bahan tanpa urutan dipinjam dari resep meja kerja bawaan. */
	private final ShapelessRecipe matcher;

	private StationRecipe(List<Ingredient> parts, List<Tool> tools, ItemStack result, int heat, int time) {
		this.parts = parts;
		this.tools = tools;
		this.result = result;
		this.heat = heat;
		this.time = time;
		matcher = new ShapelessRecipe("", CraftingBookCategory.MISC, result, NonNullList.of(Ingredient.EMPTY, parts.toArray(Ingredient[]::new)));
	}

	/** Urutan tetap yang sama di client dan server: nomornya dipakai tombol di layar. */
	public static List<StationRecipe> all(Level level) {
		return level.getRecipeManager().getAllRecipesFor(TYPE).stream().sorted(Comparator.<RecipeHolder<StationRecipe>>comparingInt(r -> r.value().parts.size()).thenComparing(RecipeHolder::id))
				.map(RecipeHolder::value).toList();
	}

	public List<Ingredient> parts() {
		return parts;
	}

	public List<Tool> tools() {
		return tools;
	}

	public ItemStack result() {
		return result;
	}

	public int heat() {
		return heat;
	}

	public int time() {
		return time;
	}

	@Override
	public boolean matches(CraftingInput in, Level level) {
		return matcher.matches(in, level);
	}

	@Override
	public ItemStack assemble(CraftingInput in, HolderLookup.Provider registries) {
		return result.copy();
	}

	@Override
	public boolean canCraftInDimensions(int width, int height) {
		return width * height >= parts.size();
	}

	@Override
	public ItemStack getResultItem(HolderLookup.Provider registries) {
		return result;
	}

	@Override
	public NonNullList<Ingredient> getIngredients() {
		return matcher.getIngredients();
	}

	@Override
	public RecipeSerializer<?> getSerializer() {
		return SERIALIZER;
	}

	@Override
	public RecipeType<?> getType() {
		return TYPE;
	}

	/** Buku resep bawaan tidak punya halaman untuk stasiun ini; daftarnya ada di layarnya sendiri. */
	@Override
	public boolean isSpecial() {
		return true;
	}
}
