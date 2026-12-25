package com.mineadd.lab;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeInput;

/** Isi grid persegi, dan seberapa dekat isinya dengan sebuah resep. Kedekatan itulah petunjuk bagi pemain yang sedang bereksperimen. */
public record Grid(int side, List<ItemStack> items) implements RecipeInput {
	/** 0 sampai 100. exact: tempat dan bahan semuanya benar. shape: kotak yang terisi atau kosong pada tempatnya. materials: bahannya benar, di mana pun letaknya. */
	public record Closeness(boolean exact, int place, int shape, int materials) {
		static final Closeness NONE = new Closeness(false, 0, 0, 0);

		boolean better(Closeness other) {
			return exact != other.exact ? exact : place * 2 + materials > other.place * 2 + other.materials;
		}
	}

	@Override
	public ItemStack getItem(int slot) {
		return items.get(slot);
	}

	@Override
	public int size() {
		return items.size();
	}

	/** Pola boleh diletakkan di mana saja di grid, dan boleh dicerminkan kiri kanan. */
	public Closeness compare(MatrixRecipe recipe) {
		int filled = (int) items.stream().filter(s -> !s.isEmpty()).count(), needed = recipe.parts().size(), most = Math.max(filled, needed);
		if (filled == 0) {
			return Closeness.NONE;
		}
		int right = 0, covered = 0;
		for (int dy = 0; dy <= side - recipe.height(); dy++) {
			for (int dx = 0; dx <= side - recipe.width(); dx++) {
				for (int flip = 0; flip < 2; flip++) {
					int good = 0, over = 0;
					for (int i = 0; i < items.size(); i++) {
						int x = i % side - dx;
						Ingredient want = items.get(i).isEmpty() ? null : recipe.at(flip == 0 ? x : recipe.width() - 1 - x, i / side - dy);
						if (want != null) {
							over++;
							good += want.test(items.get(i)) ? 1 : 0;
						}
					}
					right = Math.max(right, good);
					covered = Math.max(covered, over);
				}
			}
		}
		List<LabRecipe.Part> left = new ArrayList<>(recipe.parts());
		for (ItemStack stack : items) {
			for (int i = 0; i < left.size() && !stack.isEmpty(); i++) {
				if (left.get(i).ingredient().test(stack)) {
					left.remove(i);
					break;
				}
			}
		}
		return new Closeness(right == needed && filled == needed, right * 100 / most, covered * 100 / most, (needed - left.size()) * 100 / most);
	}
}
