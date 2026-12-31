package com.mineadd.lab;

import net.minecraft.world.item.ItemStackTemplate;
import com.mineadd.registry.Recipes;
import com.mineadd.registry.ModParticles.Element;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

/** Resep berpola sampai 7x7. size: sisi meja terkecil yang bisa membuatnya; meja yang lebih besar bisa membuat semua milik yang kecil. */
public record MatrixRecipe(int size, Element element, int stability, int energy, boolean known, List<String> pattern, Map<String, Ingredient> key, ItemStackTemplate made) implements LabRecipe<Grid> {
	public static final int MAX = 7;
	private static final MapCodec<MatrixRecipe> CODEC = RecordCodecBuilder.<MatrixRecipe>mapCodec(i -> i.group(
			Codec.intRange(1, MAX).fieldOf("size").forGetter(MatrixRecipe::size), ELEMENT.fieldOf("element").forGetter(MatrixRecipe::element),
			Codec.intRange(0, 100).fieldOf("stability").forGetter(MatrixRecipe::stability), Codec.intRange(0, MatrixBlockEntity.SMALL_ENERGY).fieldOf("energy").forGetter(MatrixRecipe::energy),
			Codec.BOOL.optionalFieldOf("known", false).forGetter(MatrixRecipe::known), Codec.STRING.listOf(1, MAX).fieldOf("pattern").forGetter(MatrixRecipe::pattern),
			Codec.unboundedMap(Codec.STRING, Ingredient.CODEC).fieldOf("key").forGetter(MatrixRecipe::key),
			ItemStackTemplate.CODEC.fieldOf("result").forGetter(MatrixRecipe::made)).apply(i, MatrixRecipe::new)).validate(MatrixRecipe::check);
	private static final StreamCodec<RegistryFriendlyByteBuf, Map<String, Ingredient>> KEY = ByteBufCodecs.map(java.util.HashMap::new, ByteBufCodecs.STRING_UTF8, Ingredient.CONTENTS_STREAM_CODEC);
	private static final StreamCodec<io.netty.buffer.ByteBuf, List<String>> ROWS = ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list());
	private static final StreamCodec<RegistryFriendlyByteBuf, MatrixRecipe> STREAM = StreamCodec.of((buf, r) -> {
		buf.writeVarInt(r.size).writeVarInt(r.stability).writeVarInt(r.energy).writeBoolean(r.known);
		ELEMENT_STREAM.encode(buf, r.element);
		ROWS.encode(buf, r.pattern);
		KEY.encode(buf, r.key);
		ItemStackTemplate.STREAM_CODEC.encode(buf, r.made);
	}, buf -> {
		int size = buf.readVarInt(), stability = buf.readVarInt(), energy = buf.readVarInt();
		boolean known = buf.readBoolean();
		return new MatrixRecipe(size, ELEMENT_STREAM.decode(buf), stability, energy, known, ROWS.decode(buf), KEY.decode(buf), ItemStackTemplate.STREAM_CODEC.decode(buf));
	});
	public static final RecipeType<MatrixRecipe> TYPE = Recipes.type("matrix");
	public static final RecipeSerializer<MatrixRecipe> SERIALIZER = Recipes.serializer("matrix", CODEC, STREAM);

	private static DataResult<MatrixRecipe> check(MatrixRecipe r) {
		boolean even = r.pattern.stream().allMatch(row -> row.length() == r.width() && row.chars().allMatch(c -> c == ' ' || r.key.containsKey(String.valueOf((char) c))));
		return even && r.width() > 0 && r.width() <= r.size && r.height() <= r.size ? DataResult.success(r) : DataResult.error(() -> "pola tidak cocok dengan ukuran atau kuncinya");
	}

	public int width() {
		return pattern.getFirst().length();
	}

	public int height() {
		return pattern.size();
	}

	/** Bahan di kolom x baris y, null = harus kosong. */
	public Ingredient at(int x, int y) {
		return x < 0 || y < 0 || x >= width() || y >= height() ? null : key.get(String.valueOf(pattern.get(y).charAt(x)));
	}

	/** Bahan untuk kotak nomor cell kalau polanya ditaruh di tengah grid bersisi side. */
	public Ingredient centered(int side, int cell) {
		return at(cell % side - (side - width()) / 2, cell / side - (side - height()) / 2);
	}

	/** Satu per kotak, jadi urutannya sama dengan pola. */
	@Override
	public List<Part> parts() {
		List<Part> parts = new ArrayList<>();
		for (String row : pattern) {
			for (char c : row.toCharArray()) {
				if (c != ' ') {
					parts.add(new Part(key.get(String.valueOf(c)), 1));
				}
			}
		}
		return parts;
	}

	@Override
	public boolean matches(Grid in, Level level) {
		return size <= in.side() && in.compare(this).exact();
	}

	@Override
	public ItemStack result() {
		return made.create();
	}

	@Override
	public RecipeSerializer<MatrixRecipe> getSerializer() {
		return SERIALIZER;
	}

	@Override
	public RecipeType<MatrixRecipe> getType() {
		return TYPE;
	}
}
