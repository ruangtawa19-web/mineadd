package com.mineadd.lab;

import net.minecraft.world.entity.EntityTypes;
import com.mineadd.test.Cases;
import com.mineadd.Mineadd;
import com.mineadd.item.gear.Gear;
import com.mineadd.lab.LabBook.Outcome;
import com.mineadd.rune.Carved;
import com.mineadd.rune.Rune;
import com.mineadd.rune.Runes;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;

/** Meja racik 5x5 dan 7x7, Tungku Paduan Arkana, catatan eksperimen, dan senjata paduannya. */
public class LabTests {
	private static final BlockPos AT = new BlockPos(2, 2, 2);

	private static ServerPlayer user(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.setGameMode(GameType.SURVIVAL);
		player.snapTo(helper.absoluteVec(new net.minecraft.world.phys.Vec3(4.5, 2, 0.5)));
		player.getInventory().clearContent();
		return player;
	}

	private static MatrixBlockEntity matrix(GameTestHelper helper, int side) {
		helper.setBlock(AT, side == 5 ? Lab.MEGA_MATRIX : Lab.MASTER_MATRIX);
		return helper.getBlockEntity(AT, MatrixBlockEntity.class);
	}

	private static AlloyBlockEntity smelter(GameTestHelper helper) {
		helper.setBlock(AT, Lab.ALLOY_SMELTER);
		return helper.getBlockEntity(AT, AlloyBlockEntity.class);
	}

	private static <I extends net.minecraft.world.item.crafting.RecipeInput, R extends LabRecipe<I>> RecipeHolder<R> recipe(GameTestHelper helper, net.minecraft.world.item.crafting.RecipeType<R> type, String id) {
		return LabRecipe.sorted(helper.getLevel(), type).stream().filter(r -> r.id().identifier().equals(Mineadd.id(id))).findFirst().orElseThrow();
	}

	private static void lay(MatrixBlockEntity matrix, MatrixRecipe recipe, int dx, int dy, boolean flip) {
		for (int i = 0; i < matrix.cells; i++) {
			int x = i % matrix.side - dx, y = i / matrix.side - dy;
			Ingredient want = recipe.at(flip ? recipe.width() - 1 - x : x, y);
			matrix.setItem(i, want == null ? ItemStack.EMPTY : Cases.first(want).copyWithCount(1));
		}
	}

	private static int grid(MatrixBlockEntity matrix) {
		int n = 0;
		for (int i = 0; i < matrix.cells; i++) {
			n += matrix.getItem(i).getCount();
		}
		return n;
	}

	@GameTest(maxTicks = 100)
	public void everyRecipeWorksOnItsGrid(GameTestHelper helper) {
		var level = helper.getLevel();
		var grids = LabRecipe.sorted(level, MatrixRecipe.TYPE);
		var alloys = LabRecipe.sorted(level, AlloyRecipe.TYPE);
		helper.assertTrue(grids.size() == 15 && alloys.size() == 7, "resep " + grids.size() + " + " + alloys.size());
		for (var holder : grids) {
			MatrixRecipe r = holder.value();
			for (int side : new int[] {5, 7}) {
				if (r.size() > side) {
					continue;
				}
				for (int spot = 0; spot < 3; spot++) {
					int max = side - r.width(), dx = spot == 0 ? 0 : max, dy = spot == 0 ? 0 : side - r.height();
					MatrixBlockEntity matrix = matrix(helper, side);
					lay(matrix, r, dx, dy, spot == 2);
					Grid grid = new Grid(side, java.util.stream.IntStream.range(0, matrix.cells).mapToObj(matrix::getItem).toList());
					long hits = grids.stream().filter(o -> o.value().size() <= side && grid.compare(o.value()).exact()).count();
					helper.assertTrue(grid.compare(r).exact() && hits == 1, holder.id() + " di meja " + side + ": cocok dengan " + hits + " resep");
					matrix.clearContent();
				}
			}
		}
		// Setiap barang punya cara dibuat, dan tidak ada resep yang memakai bahan yang tidak bisa didapat
		for (Item item : Lab.items()) {
			boolean made = level.recipeAccess().getRecipes().stream().anyMatch(r -> Cases.result(r.value(), helper.getLevel()).is(item));
			helper.assertTrue(made || item == Lab.SLAG || item == Lab.NOTE, item + " tidak bisa dibuat");
		}
		helper.succeed();
	}

	@GameTest(maxTicks = 100)
	public void experimentMakesTheWeapon(GameTestHelper helper) {
		ServerPlayer player = user(helper);
		try {
			MatrixBlockEntity matrix = matrix(helper, 5);
			var blade = recipe(helper, MatrixRecipe.TYPE, "matrix/runeblade");
			lay(matrix, blade.value(), 0, 0, false);
			int parts = grid(matrix);
			helper.assertTrue(matrix.experiment(player) == null && grid(matrix) == parts && LabBook.of(player).log().isEmpty(), "tanpa energi tidak boleh jalan");
			matrix.setItem(matrix.cells + MatrixBlockEntity.ENERGY, new ItemStack(Items.AMETHYST_SHARD, 20));
			matrix.setItem(matrix.cells + MatrixBlockEntity.MODIFIER, new ItemStack(Gear.CRYSTAL_HEART, 2));
			matrix.setItem(matrix.cells + MatrixBlockEntity.TOOL, new ItemStack(Lab.HAMMER));
			for (int i = 0; i < 40; i++) {
				matrix.absorb();
			}
			helper.assertTrue(matrix.energy() == 96 && matrix.getItem(matrix.cells + MatrixBlockEntity.ENERGY).getCount() == 8, "energi " + matrix.energy());
			helper.assertTrue(matrix.experiment(player) == Outcome.SUCCESS, "pedang rune harus selalu berhasil");
			ItemStack out = matrix.getItem(matrix.cells + MatrixBlockEntity.OUT);
			helper.assertTrue(out.is(Lab.RUNEBLADE) && Runes.of(out).equals(List.of(new Carved(Rune.byId("water/mineadd:crystal_heart"), 2))) && !out.isEnchanted() && grid(matrix) == 0 && matrix.energy() == 86, "hasil " + out + ", sisa " + grid(matrix) + ", energi " + matrix.energy());
			helper.assertTrue(matrix.getItem(matrix.cells + MatrixBlockEntity.MODIFIER).getCount() == 1 && matrix.getItem(matrix.cells + MatrixBlockEntity.TOOL).getDamageValue() == 1, "pengubah dan palu");
			helper.assertTrue(LabBook.made(player, blade.id().identifier()) && LabBook.of(player).log().getFirst().number() == 1, "tidak tercatat");
			// Hasil belum diambil: bahan berikutnya aman
			lay(matrix, blade.value(), 0, 0, false);
			helper.assertTrue(matrix.experiment(player) == null && grid(matrix) == parts, "menimpa hasil lama");
		} finally {
			player.discard();
		}
		helper.succeed();
	}

	@GameTest(maxTicks = 100)
	public void failureFollowsStability(GameTestHelper helper) {
		ServerPlayer player = user(helper);
		try {
			MatrixBlockEntity matrix = matrix(helper, 7);
			var star = recipe(helper, MatrixRecipe.TYPE, "matrix/starfall");
			var rune = recipe(helper, MatrixRecipe.TYPE, "matrix/rune_flame");
			int good = 0, flawed = 0, dud = 0, tries = 400;
			for (int i = 0; i < tries; i++) {
				matrix.data.set(MatrixBlockEntity.D_ENERGY, 120);
				matrix.setItem(matrix.cells + MatrixBlockEntity.OUT, ItemStack.EMPTY);
				lay(matrix, star.value(), 0, 0, false);
				Outcome outcome = matrix.experiment(player);
				ItemStack out = matrix.getItem(matrix.cells + MatrixBlockEntity.OUT);
				helper.assertTrue(out.is(Lab.STARFALL) && grid(matrix) == 0 && (outcome == Outcome.SUCCESS) == (out.getDamageValue() == 0), outcome + " " + out);
				good += outcome == Outcome.SUCCESS ? 1 : 0;
				flawed += outcome == Outcome.UNSTABLE ? 1 : 0;
			}
			// 35% +- 5 simpangan baku
			helper.assertTrue(good > tries * 0.23 && good < tries * 0.47 && good + flawed == tries, "berhasil " + good + " dari " + tries);
			for (int i = 0; i < 200; i++) {
				matrix.data.set(MatrixBlockEntity.D_ENERGY, 120);
				matrix.setItem(matrix.cells + MatrixBlockEntity.OUT, ItemStack.EMPTY);
				lay(matrix, rune.value(), 1, 1, false);
				int parts = grid(matrix);
				if (matrix.experiment(player) == Outcome.FIZZLE) {
					dud++;
					helper.assertTrue(grid(matrix) == parts && matrix.getItem(matrix.cells + MatrixBlockEntity.OUT).isEmpty(), "bahan hilang saat padam");
				}
			}
			helper.assertTrue(dud > 0 && dud < 60, "padam " + dud + " dari 200");
			// Pendukung yang tepat membuatnya pasti
			lay(matrix, star.value(), 0, 0, false);
			matrix.setItem(matrix.cells + MatrixBlockEntity.TOOL, new ItemStack(Lab.HAMMER));
			matrix.setItem(matrix.cells + MatrixBlockEntity.RUNE, new ItemStack(Lab.RUNE_SUN));
			matrix.tick();
			int with = matrix.data.get(MatrixBlockEntity.D_STABLE);
			helper.assertTrue(with == 35 + Support.TOOL + Support.RUNE_OTHER, "kestabilan " + with);
			helper.assertTrue(LabBook.of(player).log().size() == LabBook.PAGES, "catatan " + LabBook.of(player).log().size());
		} finally {
			player.discard();
		}
		helper.succeed();
	}

	@GameTest(maxTicks = 100)
	public void wrongMixTeachesWithoutCost(GameTestHelper helper) {
		ServerPlayer player = user(helper);
		try {
			MatrixBlockEntity matrix = matrix(helper, 5);
			var blade = recipe(helper, MatrixRecipe.TYPE, "matrix/runeblade");
			lay(matrix, blade.value(), 0, 0, false);
			matrix.setItem(4, new ItemStack(Items.DIRT));
			int parts = grid(matrix);
			matrix.data.set(MatrixBlockEntity.D_ENERGY, 50);
			helper.assertTrue(matrix.experiment(player) == Outcome.UNKNOWN && grid(matrix) == parts && matrix.energy() == 50 - MatrixBlockEntity.PROBE, "percobaan salah memakan bahan");
			int close = LabBook.of(player).log().getFirst().value();
			helper.assertTrue(close >= 85 && close < 100, "kecocokan " + close);
			helper.assertFalse(LabBook.made(player, blade.id().identifier()), "tercatat pernah dibuat");
		} finally {
			player.discard();
		}
		helper.succeed();
	}

	@GameTest(maxTicks = 100)
	public void recipeListFillsTheGrid(GameTestHelper helper) {
		ServerPlayer player = user(helper);
		try {
			MatrixBlockEntity matrix = matrix(helper, 7);
			var bag = player.getInventory();
			bag.add(new ItemStack(Lab.RUNE_STEEL, 30));
			bag.add(new ItemStack(Items.LAPIS_LAZULI, 30));
			bag.add(new ItemStack(Lab.SUN_BRONZE, 30));
			bag.add(new ItemStack(Items.STICK, 30));
			matrix.setItem(0, new ItemStack(Items.DIRT, 5));
			MatrixMenu menu = (MatrixMenu) matrix.createMenu(1, bag);
			var all = LabRecipe.sorted(helper.getLevel(), MatrixRecipe.TYPE);
			var blade = recipe(helper, MatrixRecipe.TYPE, "matrix/runeblade");
			menu.clickMenuButton(player, LabMenu.FILL + all.indexOf(blade));
			matrix.tick();
			helper.assertTrue(matrix.data.get(MatrixBlockEntity.D_RECIPE) == all.indexOf(blade) + 1 && bag.countItem(Items.DIRT) == 5, "isi otomatis");
			int left = bag.countItem(Lab.RUNE_STEEL) + grid(matrix);
			menu.clickMenuButton(player, LabMenu.FILL + all.indexOf(blade));
			helper.assertTrue(matrix.getItem(matrix.cells / 2).getCount() == 2 && left > 0, "klik kedua menambah satu putaran");
			// Resep yang belum dikenal ditolak server, sesudah diajari diterima
			var secret = recipe(helper, MatrixRecipe.TYPE, "matrix/starfall");
			helper.assertFalse(menu.clickMenuButton(player, LabMenu.FILL + all.indexOf(secret)), "resep rahasia terisi");
			helper.assertFalse(menu.clickMenuButton(player, 9999) || menu.clickMenuButton(player, -5), "nomor ngawur diterima");
			helper.assertTrue(LabBook.teach(player, secret.id().identifier()) && !LabBook.teach(player, secret.id().identifier()) && menu.clickMenuButton(player, LabMenu.FILL + all.indexOf(secret)), "belajar resep");
			int total = bag.countItem(Lab.RUNE_STEEL) + bag.countItem(Items.LAPIS_LAZULI) + bag.countItem(Lab.SUN_BRONZE) + bag.countItem(Items.STICK) + grid(matrix);
			helper.assertTrue(total == 120, "barang berubah jumlah: " + total);
			// Shift + klik mengosongkan, dan slot khusus menolak yang bukan isinya
			for (int i = 0; i < matrix.cells; i++) {
				menu.quickMoveStack(player, i);
			}
			helper.assertTrue(grid(matrix) == 0 && bag.countItem(Items.STICK) == 30, "shift klik");
			menu.setCarried(new ItemStack(Items.DIRT));
			menu.clicked(matrix.cells + MatrixBlockEntity.RUNE, 0, ContainerInput.PICKUP, player);
			menu.clicked(matrix.cells + MatrixBlockEntity.OUT, 0, ContainerInput.PICKUP, player);
			helper.assertTrue(menu.getCarried().is(Items.DIRT), "slot menerima tanah");
			menu.setCarried(ItemStack.EMPTY);
		} finally {
			player.discard();
		}
		helper.succeed();
	}

	private static void pour(AlloyBlockEntity smelter, AlloyRecipe recipe, int batches) {
		for (int i = 0; i < recipe.parts().size(); i++) {
			smelter.setItem(i, Cases.first(recipe.parts().get(i).ingredient()).copyWithCount(recipe.parts().get(i).count() * batches));
		}
	}

	private static int count(AlloyBlockEntity smelter, Item item, int from, int to) {
		int n = 0;
		for (int i = from; i < to; i++) {
			n += smelter.getItem(i).is(item) ? smelter.getItem(i).getCount() : 0;
		}
		return n;
	}

	@GameTest(maxTicks = 100)
	public void smelterBlendsBatches(GameTestHelper helper) {
		ServerPlayer player = user(helper);
		try {
			AlloyBlockEntity smelter = smelter(helper);
			var steel = recipe(helper, AlloyRecipe.TYPE, "alloy/rune_steel");
			pour(smelter, steel.value(), 3);
			smelter.setItem(AlloyBlockEntity.FUEL, new ItemStack(Items.OAK_PLANKS, 5));
			smelter.toggle(player);
			smelter.tick();
			helper.assertTrue(smelter.data.get(AlloyBlockEntity.D_NOTE) == Note.COLD.ordinal() && smelter.getItem(AlloyBlockEntity.FUEL).getCount() == 5, "kayu dibakar sia-sia");
			smelter.setItem(AlloyBlockEntity.FUEL, new ItemStack(Items.LAVA_BUCKET));
			smelter.setItem(AlloyBlockEntity.COOL, new ItemStack(Items.SNOW_BLOCK, 9));
			for (int i = 0; i < 1200; i++) {
				smelter.tick();
			}
			int made = count(smelter, Lab.RUNE_STEEL, AlloyBlockEntity.OUT, AlloyBlockEntity.SIZE);
			helper.assertTrue(made == steel.value().result().getCount() * 3 && smelter.data.get(AlloyBlockEntity.D_RUNNING) == 0, "tiga leburan jadi " + made);
			helper.assertTrue(smelter.getItem(AlloyBlockEntity.FUEL).is(Items.BUCKET) && smelter.getItem(AlloyBlockEntity.COOL).getCount() < 9 && smelter.getItem(AlloyBlockEntity.SLAG).getCount() == 3, "ember, pendingin, terak");
			helper.assertTrue(LabBook.made(player, steel.id().identifier()) && LabBook.of(player).log().size() == 1, "catatan beruntun " + LabBook.of(player).log().size());
		} finally {
			player.discard();
		}
		helper.succeed();
	}

	@GameTest(maxTicks = 100)
	public void pressureRuinsCarelessMelts(GameTestHelper helper) {
		ServerPlayer player = user(helper);
		try {
			var star = recipe(helper, AlloyRecipe.TYPE, "alloy/star_metal");
			for (boolean careful : new boolean[] {false, true}) {
				AlloyBlockEntity smelter = smelter(helper);
				pour(smelter, star.value(), 2);
				smelter.setItem(AlloyBlockEntity.FUEL, new ItemStack(Gear.SOUL_FLAME, 9));
				if (careful) {
					smelter.setItem(AlloyBlockEntity.VALVE, new ItemStack(Lab.VALVE));
					smelter.setItem(AlloyBlockEntity.COOL, new ItemStack(Items.ICE, 16));
					smelter.setItem(AlloyBlockEntity.FILTER, new ItemStack(Items.CHARCOAL, 16));
				}
				smelter.toggle(player);
				for (int i = 0; i < 2600; i++) {
					smelter.tick();
				}
				int made = count(smelter, Lab.STAR_METAL, AlloyBlockEntity.OUT, AlloyBlockEntity.SIZE), kept = count(smelter, Items.DIAMOND, 0, AlloyBlockEntity.INPUTS);
				Outcome worst = LabBook.of(player).log().getFirst().outcome();
				helper.assertTrue(careful ? made == 8 && worst == Outcome.SUCCESS : made == 2 && worst == Outcome.MELTDOWN && kept == 1, "hati-hati " + careful + ": " + made + " ingot, " + worst + ", berlian " + kept);
				smelter.clearContent();
				helper.setBlock(AT, net.minecraft.world.level.block.Blocks.AIR);
			}
		} finally {
			player.discard();
		}
		helper.succeed();
	}

	@GameTest(maxTicks = 100)
	public void nothingIsLostWhenStoppedSavedOrBroken(GameTestHelper helper) {
		ServerPlayer player = user(helper);
		try {
			var level = helper.getLevel();
			AlloyBlockEntity smelter = smelter(helper);
			var steel = recipe(helper, AlloyRecipe.TYPE, "alloy/rune_steel");
			pour(smelter, steel.value(), 1);
			smelter.setItem(AlloyBlockEntity.FUEL, new ItemStack(Items.COAL, 4));
			smelter.toggle(player);
			for (int i = 0; i < 160; i++) {
				smelter.tick();
			}
			helper.assertTrue(count(smelter, Items.IRON_INGOT, 0, AlloyBlockEntity.INPUTS) == 0 && smelter.data.get(AlloyBlockEntity.D_PROGRESS) > 0, "belum melebur");
			// Simpan dan muat di tengah leburan
			CompoundTag tag = smelter.saveWithoutMetadata(level.registryAccess());
			AlloyBlockEntity copy = new AlloyBlockEntity(smelter.getBlockPos(), smelter.getBlockState());
			Cases.load(helper.getLevel(), copy, tag);
			helper.assertTrue(copy.saveWithoutMetadata(level.registryAccess()).equals(tag), "simpanan berubah");
			smelter.toggle(player);
			helper.assertTrue(count(smelter, Items.IRON_INGOT, 0, AlloyBlockEntity.INPUTS) == 3, "bahan tidak kembali saat dihentikan");
			smelter.toggle(player);
			level.destroyBlock(helper.absolutePos(AT), false);
			AABB near = new AABB(helper.absolutePos(AT)).inflate(4);
			int iron = level.getEntitiesOfClass(ItemEntity.class, near, e -> e.getItem().is(Items.IRON_INGOT)).stream().mapToInt(e -> e.getItem().getCount()).sum();
			MatrixBlockEntity matrix = matrix(helper, 7);
			matrix.setItem(48, new ItemStack(Items.DIAMOND, 7));
			level.destroyBlock(helper.absolutePos(AT), false);
			int gems = level.getEntitiesOfClass(ItemEntity.class, near, e -> e.getItem().is(Items.DIAMOND)).stream().mapToInt(e -> e.getItem().getCount()).sum();
			level.getEntitiesOfClass(ItemEntity.class, near).forEach(ItemEntity::discard);
			helper.assertTrue(iron == 3 && gems == 7, "jatuh: besi " + iron + ", berlian " + gems);
		} finally {
			player.discard();
		}
		helper.succeed();
	}

	@GameTest(environment = Cases.BATCH + "lab_weapons", maxTicks = 100)
	public void weaponPerks(GameTestHelper helper) {
		ServerPlayer player = user(helper);
		try {
			LivingEntity husk = helper.spawnWithNoFreeWill(EntityTypes.HUSK, new BlockPos(4, 2, 4)), beside = helper.spawnWithNoFreeWill(EntityTypes.HUSK, new BlockPos(5, 2, 4));
			LivingEntity cow = helper.spawnWithNoFreeWill(EntityTypes.COW, new BlockPos(3, 2, 4));
			// Efeknya dipanggil langsung: lewat hurtEnemy, energi pemain habis sesudah beberapa pukulan
			List<com.mineadd.item.gear.WeaponItem.Hit> hits = List.of(LabStrikes::rune, LabStrikes::sun, LabStrikes::storm, LabStrikes::magma, LabStrikes::hollow, LabStrikes::prism, LabStrikes::prism, LabStrikes::prism, LabStrikes::star);
			for (int i = 0; i < hits.size(); i++) {
				husk.setHealth(20);
				beside.setHealth(20);
				beside.damageCooldownTime = 0;
				hits.get(i).land(helper.getLevel(), husk, player, ItemStack.EMPTY);
				helper.assertTrue((husk.getHealth() < 20) == (i == 1), "sasaran sesudah efek " + i + ": " + husk.getHealth());
				helper.assertTrue((beside.getHealth() < 20) == (i == 2 || i == 3 || i == 8), "musuh di samping sesudah efek " + i + ": " + beside.getHealth());
			}
			helper.assertTrue(husk.hasEffect(MobEffects.WITHER) && husk.isOnFire(), "efek: " + husk.getActiveEffects());
			helper.assertTrue(cow.getHealth() == cow.getMaxHealth(), "sapi ikut terluka");
		} finally {
			player.discard();
		}
		helper.succeed();
	}

	@GameTest(maxTicks = 100)
	public void noteTeachesOneRecipe(GameTestHelper helper) {
		ServerPlayer player = user(helper);
		try {
			ItemStack notes = new ItemStack(Lab.NOTE, 16);
			player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, notes);
			long hidden = java.util.stream.Stream.concat(LabRecipe.sorted(helper.getLevel(), MatrixRecipe.TYPE).stream().map(r -> r.value().known()), LabRecipe.sorted(helper.getLevel(), AlloyRecipe.TYPE).stream().map(r -> r.value().known())).filter(k -> !k).count();
			for (int i = 0; i < 16; i++) {
				Lab.NOTE.use(helper.getLevel(), player, net.minecraft.world.InteractionHand.MAIN_HAND);
			}
			java.util.Set<Identifier> known = LabBook.of(player).known();
			helper.assertTrue(known.size() == hidden && notes.getCount() == 16 - hidden, "belajar " + known.size() + " dari " + hidden + ", sisa " + notes.getCount());
		} finally {
			player.discard();
		}
		helper.succeed();
	}
}
