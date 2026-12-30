package com.mineadd.cooking;

import com.mineadd.registry.Recipes;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.level.Level;

/** Resep panci masak: bahan tanpa urutan. Jumlah hasil = jumlah porsi. */
public final class PotRecipe implements Recipes.Station<CraftingInput> {
	private static final MapCodec<PotRecipe> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(Ingredient.CODEC.listOf(1, 9).fieldOf("ingredients").forGetter(r -> r.parts),
			ItemStackTemplate.CODEC.fieldOf("result").forGetter(r -> r.made)).apply(i, PotRecipe::new));
	private static final StreamCodec<RegistryFriendlyByteBuf, PotRecipe> STREAM_CODEC = StreamCodec.composite(Ingredient.CONTENTS_STREAM_CODEC.apply(ByteBufCodecs.list()), r -> r.parts,
			ItemStackTemplate.STREAM_CODEC, r -> r.made, PotRecipe::new);
	public static final RecipeType<PotRecipe> TYPE = Recipes.type("cooking_pot");
	public static final RecipeSerializer<PotRecipe> SERIALIZER = Recipes.serializer("cooking_pot", CODEC, STREAM_CODEC);

	private final List<Ingredient> parts;
	private final ItemStackTemplate made;
	/** Pencocokan bahan tanpa urutan dipinjam dari resep meja kerja bawaan. */
	private final ShapelessRecipe matcher;

	private PotRecipe(List<Ingredient> parts, ItemStackTemplate made) {
		this.parts = parts;
		this.made = made;
		matcher = new ShapelessRecipe(new Recipe.CommonInfo(false), new CraftingRecipe.CraftingBookInfo(CraftingBookCategory.MISC, ""), made, parts);
	}

	public List<Ingredient> parts() {
		return parts;
	}

	@Override
	public ItemStack result() {
		return made.create();
	}

	public ItemStack dish() {
		return result();
	}

	@Override
	public boolean matches(CraftingInput in, Level level) {
		return matcher.matches(in, level);
	}

	@Override
	public RecipeSerializer<PotRecipe> getSerializer() {
		return SERIALIZER;
	}

	@Override
	public RecipeType<PotRecipe> getType() {
		return TYPE;
	}
}
