package com.mineadd.cooking;

import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.ItemStackTemplate;
import com.mineadd.registry.Recipes;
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

/** Resep stasiun masak: bahan tanpa urutan, alat yang harus terpasang (yang pertama kena api menentukan cara masaknya), dan lamanya. Berkasnya dibuat models/dapur.py. */
public final class StationRecipe implements Recipes.Station<CraftingInput> {
	private static final MapCodec<StationRecipe> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
			Ingredient.CODEC.listOf(1, CookingStationBlockEntity.GRID).fieldOf("ingredients").forGetter(r -> r.parts), Tool.CODEC.listOf().fieldOf("tools").forGetter(r -> r.tools),
			ItemStackTemplate.CODEC.fieldOf("result").forGetter(r -> r.result),
			Codec.intRange(20, 12000).fieldOf("time").forGetter(r -> r.time)).apply(i, StationRecipe::new));
	private static final StreamCodec<RegistryFriendlyByteBuf, StationRecipe> STREAM_CODEC = StreamCodec.composite(
			Ingredient.CONTENTS_STREAM_CODEC.apply(ByteBufCodecs.list()), r -> r.parts, ByteBufCodecs.VAR_INT.map(i -> Tool.values()[i], Tool::ordinal).apply(ByteBufCodecs.list()), r -> r.tools,
			ItemStackTemplate.STREAM_CODEC, r -> r.result, ByteBufCodecs.VAR_INT, r -> r.time, StationRecipe::new);
	public static final RecipeType<StationRecipe> TYPE = Recipes.type("cooking_station");
	public static final RecipeSerializer<StationRecipe> SERIALIZER = Recipes.serializer("cooking_station", CODEC, STREAM_CODEC);

	private final List<Ingredient> parts;
	private final List<Tool> tools;
	private final ItemStackTemplate result;
	private final int time;
	/** Pencocokan bahan tanpa urutan dipinjam dari resep meja kerja bawaan. */
	private final ShapelessRecipe matcher;

	private StationRecipe(List<Ingredient> parts, List<Tool> tools, ItemStackTemplate result, int time) {
		this.parts = parts;
		this.tools = tools;
		this.result = result;
		this.time = time;
		matcher = new ShapelessRecipe(new Recipe.CommonInfo(false), new CraftingRecipe.CraftingBookInfo(CraftingBookCategory.MISC, ""), result, parts);
	}

	/** Urutan tetap yang sama di client dan server: nomornya dipakai tombol di layar. */
	public static List<StationRecipe> all(Level level) {
		return Recipes.all(level, TYPE).stream().sorted(Comparator.<RecipeHolder<StationRecipe>>comparingInt(r -> r.value().parts.size()).thenComparing(r -> r.id().identifier()))
				.map(RecipeHolder::value).toList();
	}

	public List<Ingredient> parts() {
		return parts;
	}

	public List<Tool> tools() {
		return tools;
	}

	@Override
	public ItemStack result() {
		return result.create();
	}

	/** Cara masaknya: dari alat yang dipakai di atas api, atau pisau kalau tidak ada. */
	public Method method() {
		return tools.stream().map(Method::of).filter(m -> m != null && m.hot()).findFirst().orElse(Method.CUT);
	}

	public int time() {
		return time;
	}

	@Override
	public boolean matches(CraftingInput in, Level level) {
		return matcher.matches(in, level);
	}

	@Override
	public RecipeSerializer<StationRecipe> getSerializer() {
		return SERIALIZER;
	}

	@Override
	public RecipeType<StationRecipe> getType() {
		return TYPE;
	}
}
