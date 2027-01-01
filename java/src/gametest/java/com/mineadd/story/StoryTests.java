package com.mineadd.story;

import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;

/** Bentuk dungeon kedua di prolog, dihitung tanpa menyentuh world. */
public class StoryTests implements FabricGameTest {
	/** Dari tempat tiba sampai ruang gelap: jalan tengahnya rata, padat, dan setinggi lima blok kosong. */
	@GameTest(template = EMPTY_STRUCTURE)
	public void theWayThroughIsClear(GameTestHelper helper) {
		List<String> bad = new ArrayList<>();
		for (int x = 10; x < DeepPlace.LENGTH - 20; x++) {
			int half = x >= DeepPlace.DOOR && x < DeepPlace.DOOR + 2 ? 1 : x == DeepPlace.DARK ? 2 : 3;
			for (int z = -half; z <= half; z++) {
				DeepPlace.Column column = new DeepPlace.Column(x, z);
				boolean clear = column.at(-1) != null;
				for (int y = 0; y < 5; y++) {
					clear &= column.at(y) == null;
				}
				if (!clear) {
					bad.add(x + "," + z);
				}
			}
		}
		helper.assertTrue(bad.isEmpty(), "terhalang atau berlubang di " + bad);
		helper.succeed();
	}

	/** Tidak ada ruang terbuka yang bersentuhan dengan kehampaan di luar batas yang dipasang. */
	@GameTest(template = EMPTY_STRUCTURE)
	public void nothingOpensToTheVoid(GameTestHelper helper) {
		List<String> bad = new ArrayList<>();
		int side = DeepPlace.SIDE;
		DeepPlace.Column[][] all = new DeepPlace.Column[DeepPlace.LENGTH][side * 2 + 1];
		for (int i = 0; i < DeepPlace.LENGTH * (side * 2 + 1); i++) {
			int x = i / (side * 2 + 1), z = i % (side * 2 + 1);
			all[x][z] = new DeepPlace.Column(x, z - side);
		}
		for (int x = 0; x < DeepPlace.LENGTH; x++) {
			for (int z = 0; z <= side * 2; z++) {
				DeepPlace.Column c = all[x][z];
				for (int y = c.bottom; y < c.ceiling; y++) {
					if (c.at(y) != null) {
						continue;
					}
					boolean edge = y == c.bottom || y == c.ceiling - 1 || x == 0 || x == DeepPlace.LENGTH - 1 || z == 0 || z == side * 2;
					for (int[] d : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
						if (!edge) {
							DeepPlace.Column n = all[x + d[0]][z + d[1]];
							edge = y < n.bottom || y >= n.ceiling;
						}
					}
					if (edge) {
						bad.add(x + "," + y + "," + (z - side));
						break;
					}
				}
			}
		}
		helper.assertTrue(bad.isEmpty(), bad.size() + " kolom bocor: " + bad.subList(0, Math.min(12, bad.size())));
		helper.succeed();
	}
}
