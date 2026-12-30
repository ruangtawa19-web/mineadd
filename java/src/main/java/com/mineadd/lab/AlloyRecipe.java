package com.mineadd.lab;

import net.minecraft.world.item.ItemStackTemplate;
import com.mineadd.registry.Recipes;
import com.mineadd.registry.ModParticles.Element;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

/** Paduan: beberapa bahan sekaligus, di kotak mana pun. heat dalam derajat, time dalam tick, pressure dan pollution = kenaikan selama satu leburan. */
public record AlloyRecipe(Element element, int heat, int time, int pressure, int pollution, boolean known, List<Part> parts, ItemStackTemplate made) implements LabRecipe<AlloyRecipe.Input> {
	public record Input(List<ItemStack> items) implements RecipeInput {
		@Override
		public ItemStack getItem(int slot) {
			return items.get(slot);
		}

		@Override
		public int size() {
			return items.size();
		}
	}

	private static final MapCodec<AlloyRecipe> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
			ELEMENT.fieldOf("element").forGetter(AlloyRecipe::element), Codec.intRange(20, 5000).fieldOf("heat").forGetter(AlloyRecipe::heat),
			Codec.intRange(1, 30000).fieldOf("time").forGetter(AlloyRecipe::time), Codec.intRange(0, 200).fieldOf("pressure").forGetter(AlloyRecipe::pressure),
			Codec.intRange(0, 200).fieldOf("pollution").forGetter(AlloyRecipe::pollution), Codec.BOOL.optionalFieldOf("known", false).forGetter(AlloyRecipe::known),
			Part.CODEC.listOf(1, AlloyBlockEntity.INPUTS).fieldOf("ingredients").forGetter(AlloyRecipe::parts), ItemStackTemplate.CODEC.fieldOf("result").forGetter(AlloyRecipe::made)).apply(i, AlloyRecipe::new));
	private static final StreamCodec<RegistryFriendlyByteBuf, AlloyRecipe> STREAM = StreamCodec.of((buf, r) -> {
		ELEMENT_STREAM.encode(buf, r.element);
		buf.writeVarInt(r.heat).writeVarInt(r.time).writeVarInt(r.pressure).writeVarInt(r.pollution).writeBoolean(r.known);
		Part.STREAM.apply(ByteBufCodecs.list()).encode(buf, r.parts);
		ItemStackTemplate.STREAM_CODEC.encode(buf, r.made);
	}, buf -> new AlloyRecipe(ELEMENT_STREAM.decode(buf), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readBoolean(),
			Part.STREAM.apply(ByteBufCodecs.list()).decode(buf), ItemStackTemplate.STREAM_CODEC.decode(buf)));
	public static final RecipeType<AlloyRecipe> TYPE = Recipes.type("alloy");
	public static final RecipeSerializer<AlloyRecipe> SERIALIZER = Recipes.serializer("alloy", CODEC, STREAM);

	/** Semua bahan cukup, dan tidak ada benda lain yang ikut tercampur. */
	@Override
	public boolean matches(Input in, Level level) {
		return closeness(in.items()) == 100;
	}

	/** Seberapa dekat campuran ini, 0 sampai 100. Jumlah yang berlebih tidak apa-apa; benda asing mengurangi. */
	public int closeness(List<ItemStack> items) {
		int foreign = (int) items.stream().filter(s -> !s.isEmpty() && parts.stream().noneMatch(p -> p.ingredient().test(s))).map(ItemStack::getItem).distinct().count();
		float share = 0;
		for (Part part : parts) {
			share += Math.min(1, (float) have(items, part) / part.count());
		}
		// Dibulatkan ke bawah, jadi 100 hanya kalau benar-benar lengkap
		return (int) (share * 100 / (parts.size() + foreign) + 0.001f);
	}

	static int have(List<ItemStack> items, Part part) {
		return items.stream().filter(part.ingredient()).mapToInt(ItemStack::getCount).sum();
	}

	@Override
	public ItemStack result() {
		return made.create();
	}

	@Override
	public RecipeSerializer<AlloyRecipe> getSerializer() {
		return SERIALIZER;
	}

	@Override
	public RecipeType<AlloyRecipe> getType() {
		return TYPE;
	}
}
