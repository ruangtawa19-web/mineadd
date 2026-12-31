package com.mineadd.cooking;

import com.mineadd.item.gear.Meal;
import com.mineadd.test.Cases;
import static com.mineadd.cooking.CookingStationBlockEntity.FUEL;
import static com.mineadd.cooking.CookingStationBlockEntity.OUT;
import static com.mineadd.cooking.CookingStationBlockEntity.TOOLS;

import com.mineadd.Mineadd;
import com.mineadd.item.gear.Gear;
import com.mineadd.magic.Vitals;
import com.mineadd.furnace.Heat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.level.storage.loot.LootTable;

/** Stasiun masak: resep, alat, panas, gosong, dan barang yang tidak boleh hilang. */
public class StationTests {
	private static final BlockPos AT = new BlockPos(1, 2, 1);

	private static CookingStationBlockEntity place(GameTestHelper helper, Item fuel) {
		helper.setBlock(AT, Kitchen.STATION);
		CookingStationBlockEntity station = helper.getBlockEntity(AT, CookingStationBlockEntity.class);
		station.furnish();
		station.setItem(FUEL, new ItemStack(fuel, 4));
		station.tick();
		return station;
	}

	private static void run(CookingStationBlockEntity station, int ticks) {
		for (int i = 0; i < ticks; i++) {
			station.tick();
		}
	}

	private static void fill(CookingStationBlockEntity station, int count, Item... parts) {
		for (int i = 0; i < parts.length; i++) {
			station.setItem(i, new ItemStack(parts[i], count));
		}
	}

	private static ServerPlayer cook(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.setGameMode(GameType.SURVIVAL);
		player.getInventory().clearContent();
		return player;
	}

	/** Semua resep cocok dengan bahannya sendiri dan tidak direbut resep lain; semua masakan, alat, dan bahan bisa didapat. */
	@GameTest(maxTicks = 100)
	public void everyDishHasItsRecipe(GameTestHelper helper) {
		var level = helper.getLevel();
		List<StationRecipe> recipes = StationRecipe.all(level);
		Set<Item> made = new HashSet<>();
		for (StationRecipe recipe : recipes) {
			// Semua pengganti dicoba, misalnya daging mentah dan matang
			for (int pick = 0; pick < 2; pick++) {
				List<ItemStack> grid = new ArrayList<>();
				for (var part : recipe.parts()) {
					var choices = part.items().toList();
					grid.add(new ItemStack(choices.get(Math.min(pick, choices.size() - 1))));
				}
				Plan plan = Plan.of(level, grid, recipe.method(), 4, t -> true);
				helper.assertTrue(plan != null && plan.dish().is(recipe.result().getItem()) && plan.ready(), recipe.result() + " tertukar dengan " + plan);
				helper.assertTrue(grid.stream().allMatch(s -> CookingStationBlockEntity.accepts(level, 0, s)), "bahan ditolak grid: " + grid);
			}
			helper.assertTrue(!recipe.parts().isEmpty() && recipe.parts().size() <= Dish.MOST && recipe.tools().stream().filter(t -> Method.of(t) != null && Method.of(t).hot()).count() == (recipe.method().hot() ? 1 : 0), "bahan atau alat " + recipe.result());
			made.add(recipe.result().getItem());
		}
		helper.assertTrue(recipes.size() == 39 && made.size() == 39 && made.containsAll(Kitchen.dishes()), "resep " + recipes.size() + ", masakan " + made.size());
		Set<Item> found = Set.of(Kitchen.CHILI, Kitchen.GARLIC, Kitchen.RICE, Kitchen.CRAB_MEAT, Kitchen.TOAD_LEG, Kitchen.PEPPER, Kitchen.SHALLOT, Kitchen.GINGER, Kitchen.TURMERIC, Kitchen.CINNAMON, Kitchen.BURNT_DISH);
		for (Item item : Kitchen.all()) {
			if (item == Kitchen.HOME_DISH) { // hanya ada di world lama
				continue;
			}
			boolean craft = level.recipeAccess().getRecipes().stream().anyMatch(r -> Cases.result(r.value(), helper.getLevel()).is(item));
			helper.assertTrue(craft != found.contains(item), item + " tidak bisa didapat");
		}
		for (Tool tool : Tool.values()) {
			helper.assertTrue(new ItemStack(Kitchen.tools().get(tool.ordinal())).is(tool.tag), "tag alat " + tool);
		}
		helper.succeed();
	}

	/** Setiap nama dan penjelasan ada di dua bahasa, setiap item punya gambar. */
	@GameTest(maxTicks = 100)
	public void everythingHasNameAndPicture(GameTestHelper helper) throws java.io.IOException {
		for (String lang : List.of("id_id", "en_us")) {
			try (var in = Mineadd.class.getResourceAsStream("/assets/mineadd/lang/" + lang + ".json")) {
				var names = com.google.gson.JsonParser.parseReader(new java.io.InputStreamReader(in, java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
				for (Item item : Kitchen.all()) {
					helper.assertTrue(names.has(item.getDescriptionId()), lang + ": " + item.getDescriptionId());
				}
				for (Tool tool : Tool.values()) {
					helper.assertTrue(names.has("mineadd.tool." + tool.getSerializedName()), lang + ": " + tool);
				}
			}
		}
		for (Item item : Kitchen.all()) {
			String id = BuiltInRegistries.ITEM.getKey(item).getPath();
			helper.assertTrue(Mineadd.class.getResource("/assets/mineadd/items/" + id + ".json") != null, "model " + id);
		}
		helper.succeed();
	}

	/** Tiga porsi nasi goreng: menunggu panas dulu, bahannya terpakai pas, wajannya aus satu, dan wajannya terlihat di blok yang menyala. */
	@GameTest(maxTicks = 700)
	public void cooksThreePortions(GameTestHelper helper) {
		CookingStationBlockEntity station = place(helper, Gear.EMBER_CORE);
		fill(station, 3, Kitchen.RICE, Items.EGG, Kitchen.CHILI, Kitchen.GARLIC);
		station.setItem(1, new ItemStack(Items.EGG, 5));
		station.setMethod(Method.FRY);
		station.toggle();
		helper.assertTrue(station.cooking(), "tidak mulai: " + station.plan());
		helper.succeedWhen(() -> {
			ItemStack out = station.getItem(OUT), wok = station.getItem(TOOLS + Tool.WOK.ordinal());
			helper.assertTrue(!out.isEmpty(), "belum matang");
			helper.assertTrue(out.is(Kitchen.FRIED_RICE) && out.getCount() == 3, "jadi " + out);
			helper.assertTrue(station.getItem(0).isEmpty() && station.getItem(1).getCount() == 2 && wok.getDamageValue() == 1, "sisa bahan " + station.grid() + wok.getDamageValue());
			helper.assertTrue(helper.getBlockState(AT).getValue(CookingStationBlock.LIT) && helper.getBlockState(AT).getValue(Tool.WOK.placed), "blok tidak menyala");
		});
	}

	/** Kayu (600) cukup untuk panci, tidak pernah cukup untuk wajan dan karena itu tidak dibakar. Lebih panas = lebih cepat matang. */
	@GameTest(maxTicks = 100)
	public void heatDecides(GameTestHelper helper) {
		CookingStationBlockEntity station = place(helper, Items.OAK_PLANKS);
		fill(station, 1, Items.BEEF);
		station.setMethod(Method.FRY);
		station.toggle();
		run(station, 50);
		helper.assertTrue(station.cooking() && station.getItem(FUEL).getCount() == 4 && station.heat() == Heat.ROOM && state(station, helper) == CookingStationBlockEntity.State.WEAK_FUEL, "kayu terbakar percuma " + state(station, helper));
		station.setMethod(Method.BOIL);
		run(station, 1);
		helper.assertTrue(!station.cooking(), "ganti cara tidak menghentikan masakan");
		int wood = ticksToCook(station);
		station.clearContent();
		station.furnish();
		run(station, 2000); // dingin lagi
		station.setItem(FUEL, new ItemStack(Items.COAL, 4));
		fill(station, 1, Items.BEEF);
		int coal = ticksToCook(station);
		helper.assertTrue(coal > 0 && wood > coal, "kayu " + wood + " tick, arang " + coal);
		helper.succeed();
	}

	private static int ticksToCook(CookingStationBlockEntity station) {
		station.setMethod(Method.BOIL);
		station.toggle();
		for (int i = 1; i < 3000; i++) {
			station.tick();
			if (!station.getItem(OUT).isEmpty()) {
				return i;
			}
		}
		return -1;
	}

	private static CookingStationBlockEntity.State state(CookingStationBlockEntity station, GameTestHelper helper) {
		return ((CookingStationMenu) station.createMenu(1, helper.makeMockPlayer(GameType.SURVIVAL).getInventory())).state();
	}

	/** Lava (1.400) di atas batas panggangan menghanguskan; hasil matang yang ditinggal di atas api juga hangus. Keduanya tidak terjadi mulai level 7. */
	@GameTest(maxTicks = 100)
	public void burnsUntilLevelSeven(GameTestHelper helper) {
		List<String> wrong = new ArrayList<>();
		for (int rank : new int[] {1, 6, 7, 10}) {
			boolean safe = rank >= 7;
			CookingStationBlockEntity hot = place(helper, Items.LAVA_BUCKET);
			hot.setRank(rank);
			run(hot, 1);
			// Masakan pertama selesai sebelum apinya mencapai 1.400; yang kedua dimulai saat sudah terlalu panas
			fill(hot, 32, Items.BEEF, Items.CARROT, Items.EGG, Items.APPLE);
			hot.setMethod(Method.GRILL);
			hot.toggle();
			run(hot, 420);
			hot.removeItemNoUpdate(OUT);
			hot.toggle();
			run(hot, 420);
			if (hot.getItem(OUT).is(Kitchen.BURNT_DISH) == safe) {
				wrong.add("lava level " + rank + ": " + hot.getItem(OUT));
			}
			if (safe && hot.getItem(OUT).getCount() != Upgrade.batch(rank)) {
				wrong.add("porsi level " + rank + ": " + hot.getItem(OUT));
			}
			helper.setBlock(AT, Blocks.AIR);
			CookingStationBlockEntity left = place(helper, Items.COAL);
			left.setRank(rank);
			run(left, 1);
			fill(left, 2, Items.BEEF);
			left.setMethod(Method.BOIL);
			int ticks = ticksToCook(left);
			run(left, CookRules.way(Method.BOIL).burn() - 20);
			boolean early = left.getItem(OUT).is(Kitchen.BURNT_DISH);
			run(left, 40);
			if (early || left.getItem(OUT).is(Kitchen.BURNT_DISH) == safe || left.getItem(OUT).getCount() != 2) {
				wrong.add("ditinggal level " + rank + " sesudah " + ticks + ": " + early + left.getItem(OUT));
			}
			left.clearContent();
			helper.setBlock(AT, Blocks.AIR);
		}
		helper.assertTrue(wrong.isEmpty(), wrong.toString());
		helper.succeed();
	}

	/** Mengirisnya tanpa api sama sekali, dan pisaunya pecah tepat pada pemakaian terakhir. */
	@GameTest(maxTicks = 100)
	public void knifeNeedsNoFire(GameTestHelper helper) {
		CookingStationBlockEntity station = place(helper, Items.COAL);
		ItemStack knife = station.getItem(TOOLS + Tool.KNIFE.ordinal());
		knife.setDamageValue(knife.getMaxDamage() - 2);
		station.setMethod(Method.CUT);
		for (int left = 1; left >= 0; left--) {
			fill(station, 1, Items.APPLE, Items.MELON_SLICE);
			station.toggle();
			run(station, 200);
			ItemStack out = station.removeItemNoUpdate(OUT);
			helper.assertTrue(out.has(Kitchen.DISH) && out.get(Kitchen.DISH).id().equals("cut:fruit+fruit") && station.getItem(FUEL).getCount() == 4 && station.heat() == Heat.ROOM, "irisan " + out);
			helper.assertTrue(station.getItem(TOOLS + Tool.KNIFE.ordinal()).isEmpty() == (left == 0), "pisau sisa " + left);
		}
		helper.succeed();
	}

	/** Isi stasiun 3x3 dari world lama: empat bahan pertama, alat, bahan bakar, dan hasil pindah tempat; lima bahan sisanya dijatuhkan. */
	@GameTest(maxTicks = 100)
	public void oldStationsMoveIn(GameTestHelper helper) {
		var level = helper.getLevel();
		NonNullList<ItemStack> old = NonNullList.withSize(17, ItemStack.EMPTY);
		for (int i = 0; i < 9; i++) {
			old.set(i, new ItemStack(i < 4 ? Items.BEEF : Items.CARROT, i + 1));
		}
		for (int i = 0; i < 6; i++) {
			old.set(9 + i, new ItemStack(Kitchen.tools().get(i)));
		}
		old.set(15, new ItemStack(Items.COAL, 7));
		old.set(16, new ItemStack(Kitchen.HOME_DISH, 3));
		TagValueOutput saved = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
		ContainerHelper.saveAllItems(saved, old);
		saved.putInt("level", 5);
		saved.putInt("knob", 6);
		helper.setBlock(AT, Kitchen.STATION);
		CookingStationBlockEntity station = helper.getBlockEntity(AT, CookingStationBlockEntity.class);
		Cases.load(level, station, saved.buildResult());
		// Disimpan sebelum sempat berjalan: sisanya tetap menunggu
		Cases.load(level, station, station.saveWithoutMetadata(level.registryAccess()));
		station.tick();
		boolean tools = Arrays.stream(Tool.values()).allMatch(t -> station.getItem(TOOLS + t.ordinal()).is(t.tag) == (t != Tool.GRILL));
		helper.assertTrue(station.level() == 5 && station.getItem(3).getCount() == 4 && tools && station.getItem(FUEL).getCount() == 7 && station.getItem(OUT).getCount() == 3 && !station.cooking(), "isi " + station.grid());
		helper.assertItemEntityCountIs(Items.CARROT, AT, 3, 5 + 6 + 7 + 8 + 9);
		station.tick();
		helper.assertItemEntityCountIs(Items.CARROT, AT, 3, 35);
		helper.succeed();
	}

	/** Dari level 1 sampai 10: biayanya diambil pas, kurang satu ditolak, dan levelnya selamat saat blok dibongkar lalu dipasang lagi. */
	@GameTest(maxTicks = 100)
	public void upgradesCostAndStay(GameTestHelper helper) {
		CookingStationBlockEntity station = place(helper, Items.COAL);
		ServerPlayer player = cook(helper);
		var bag = player.getInventory();
		CookingStationMenu menu = (CookingStationMenu) station.createMenu(1, bag);
		List<String> wrong = new ArrayList<>();
		for (int level = 2; level <= Upgrade.MAX; level++) {
			bag.clearContent();
			List<ItemStack> cost = Upgrade.cost(level);
			for (int i = 0; i < cost.size(); i++) { // dipecah ke dua tumpukan, dan yang terakhir kurang satu
				ItemStack part = cost.get(i);
				int count = part.getCount() + (i == 0 ? 3 : i == cost.size() - 1 ? -1 : 0);
				bag.setItem(i * 2, part.copyWithCount(Math.min(1, count)));
				bag.setItem(20 + i, part.copyWithCount(Math.max(0, count - 1)));
			}
			int before = bag.getNonEquipmentItems().stream().mapToInt(ItemStack::getCount).sum();
			if (menu.clickMenuButton(player, CookingStationMenu.UPGRADE) || station.level() != level - 1 || bag.getNonEquipmentItems().stream().mapToInt(ItemStack::getCount).sum() != before) {
				wrong.add("level " + level + " bisa dibeli dengan bahan kurang");
			}
			bag.add(cost.getLast().copyWithCount(1));
			if (!menu.clickMenuButton(player, CookingStationMenu.UPGRADE) || station.level() != level || bag.getNonEquipmentItems().stream().mapToInt(ItemStack::getCount).sum() != 3) {
				wrong.add("level " + level + " sisa " + bag.getNonEquipmentItems().stream().filter(s -> !s.isEmpty()).toList());
			}
			if (Upgrade.batch(level) < Upgrade.batch(level - 1)) {
				wrong.add("angka level " + level);
			}
		}
		boolean over = menu.clickMenuButton(player, CookingStationMenu.UPGRADE);
		player.discard();
		helper.assertTrue(wrong.isEmpty() && !over, wrong + ", lewat batas " + over);
		station.tick();
		helper.assertTrue(helper.getBlockState(AT).getValue(CookingStationBlock.LOOK) == 2, "hiasan tidak berubah");
		var pos = helper.absolutePos(AT);
		ItemStack item = Block.getDrops(station.getBlockState(), helper.getLevel(), pos, station, null, ItemStack.EMPTY).getFirst();
		CookingStationBlockEntity again = new CookingStationBlockEntity(pos, Kitchen.STATION.defaultBlockState()), old = new CookingStationBlockEntity(pos, Kitchen.STATION.defaultBlockState());
		again.applyComponentsFromItemStack(item);
		Cases.load(helper.getLevel(), old, new net.minecraft.nbt.CompoundTag());
		helper.assertTrue(item.getOrDefault(Upgrade.COMPONENT, 0) == 10 && again.level() == 10 && old.level() == 1, item + " level " + again.level() + ", stasiun lama " + old.level());
		helper.succeed();
	}

	/** Tanpa alat tidak mulai, alat yang dicabut menghentikan masakan, dan tidak ada bahan yang hilang. */
	@GameTest(maxTicks = 200)
	public void toolsAreNeeded(GameTestHelper helper) {
		CookingStationBlockEntity station = place(helper, Gear.EMBER_CORE);
		fill(station, 2, Kitchen.RICE, Items.SALMON, Items.DRIED_KELP, Items.SUGAR);
		station.setMethod(Method.BOIL);
		ItemStack board = station.removeItem(TOOLS + Tool.BOARD.ordinal(), 1);
		station.toggle();
		helper.assertTrue(!station.cooking() && station.plan().missing().equals(List.of(Tool.BOARD)), "mulai tanpa talenan " + station.plan());
		station.setItem(TOOLS + Tool.BOARD.ordinal(), board);
		station.toggle();
		helper.assertTrue(station.cooking(), "tidak mulai dengan alat lengkap");
		helper.runAfterDelay(40, () -> station.removeItem(TOOLS + Tool.BOARD.ordinal(), 1));
		helper.runAfterDelay(45, () -> {
			helper.assertTrue(!station.cooking() && station.grid().stream().limit(4).allMatch(s -> s.getCount() == 2), "bahan " + station.grid());
			helper.assertTrue(!helper.getBlockState(AT).getValue(Tool.BOARD.placed), "talenan masih terlihat");
			helper.succeed();
		});
	}

	/** Alat langsung terlihat di blok, dan bahan yang ditukar menghentikan masakan, walau rencananya sudah dihitung lebih dulu. */
	@GameTest(maxTicks = 100)
	public void changesAreNeverMissed(GameTestHelper helper) {
		helper.setBlock(AT, Kitchen.STATION);
		CookingStationBlockEntity station = helper.getBlockEntity(AT, CookingStationBlockEntity.class);
		station.furnish();
		fill(station, 1, Kitchen.RICE, Items.EGG, Kitchen.CHILI, Kitchen.GARLIC);
		station.setItem(FUEL, new ItemStack(Items.COAL));
		station.setMethod(Method.FRY);
		station.toggle();
		station.tick();
		for (Tool tool : Tool.values()) {
			helper.assertTrue(helper.getBlockState(AT).getValue(tool.placed), tool + " tidak terlihat");
		}
		helper.assertTrue(station.cooking(), "tidak mulai");
		station.clearContent();
		station.furnish();
		fill(station, 1, Items.BEEF, Items.POTATO);
		helper.assertTrue(station.plan().ready(), "campuran " + station.plan());
		station.tick();
		helper.assertTrue(!station.cooking(), "masakan lama diteruskan dengan bahan baru");
		helper.succeed();
	}

	/** Alat masak yang baru dipasang langsung dipilih; kalau dicabut, pindah ke yang masih ada. Resep bernama hanya jadi dengan cara masaknya. */
	@GameTest(maxTicks = 100)
	public void toolPicksTheMethod(GameTestHelper helper) {
		helper.setBlock(AT, Kitchen.STATION);
		CookingStationBlockEntity station = helper.getBlockEntity(AT, CookingStationBlockEntity.class);
		station.tick();
		for (Method method : Method.values()) {
			station.setItem(TOOLS + method.tool.ordinal(), new ItemStack(Kitchen.tools().get(method.tool.ordinal())));
			station.tick();
			helper.assertTrue(station.method() == method, method + " tidak terpilih, tetap " + station.method());
		}
		station.removeItem(TOOLS + Tool.KNIFE.ordinal(), 1);
		station.tick();
		helper.assertTrue(station.method() == Method.BOIL, "alat yang dicabut masih terpilih " + station.method());
		var level = helper.getLevel();
		List<ItemStack> rice = List.of(new ItemStack(Kitchen.RICE), new ItemStack(Items.EGG), new ItemStack(Kitchen.CHILI), new ItemStack(Kitchen.GARLIC));
		Plan fried = Plan.of(level, rice, Method.FRY, 4, t -> true), soup = Plan.of(level, rice, Method.BOIL, 4, t -> false);
		helper.assertTrue(fried.dish().is(Kitchen.FRIED_RICE) && fried.formula() == null && soup.formula().id().equals("boil:grain+egg+chili+garlic") && soup.missing().equals(List.of(Tool.POT)), fried + " " + soup);
		helper.succeed();
	}

	/** Tombol resep mengambil bahan dan alat dari tas, klik shift memindah semua ke tempatnya, dan jumlah barang tetap. */
	@GameTest(maxTicks = 100)
	public void menuMovesItemsSafely(GameTestHelper helper) {
		helper.setBlock(AT, Kitchen.STATION);
		CookingStationBlockEntity station = helper.getBlockEntity(AT, CookingStationBlockEntity.class);
		ServerPlayer player = cook(helper);
		var bag = player.getInventory();
		Item[] parts = {Kitchen.RICE, Items.EGG, Kitchen.CHILI, Kitchen.GARLIC};
		for (int i = 0; i < parts.length; i++) {
			bag.setItem(9 + i, new ItemStack(parts[i], 3 + i));
		}
		bag.setItem(20, new ItemStack(Kitchen.WOK));
		bag.setItem(21, new ItemStack(Items.COAL, 9));
		bag.setItem(22, new ItemStack(Items.DIRT, 5));
		bag.setItem(23, new ItemStack(Kitchen.KNIFE));
		CookingStationMenu menu = (CookingStationMenu) station.createMenu(1, bag);
		List<StationRecipe> recipes = StationRecipe.all(helper.getLevel());
		int rice = recipes.indexOf(recipes.stream().filter(r -> r.result().is(Kitchen.FRIED_RICE)).findFirst().orElseThrow());
		menu.clickMenuButton(player, CookingStationMenu.FILL + rice * 2 + 1);
		boolean filled = station.plan() != null && station.plan().dish().is(Kitchen.FRIED_RICE) && station.plan().ready() && station.plan().portions() == 3;
		String grid = station.grid().toString() + station.plan();
		menu.clickMenuButton(player, CookingStationMenu.FILL + rice * 2);
		boolean single = station.plan().portions() == 1 && station.grid().stream().mapToInt(ItemStack::getCount).sum() == 4;
		boolean junk = menu.clickMenuButton(player, 9999) || menu.clickMenuButton(player, -5);
		for (int i = CookingStationBlockEntity.SIZE; i < menu.slots.size(); i++) {
			menu.quickMoveStack(player, i);
		}
		boolean placed = station.getItem(FUEL).getCount() == 9 && station.getItem(TOOLS).is(Kitchen.KNIFE) && station.getItem(TOOLS + Tool.WOK.ordinal()).is(Kitchen.WOK) && bag.countItem(Items.DIRT) == 5;
		for (int i = 0; i < CookingStationBlockEntity.SIZE; i++) {
			menu.quickMoveStack(player, i);
		}
		boolean back = station.isEmpty() && bag.countItem(Items.COAL) == 9 && bag.countItem(Kitchen.WOK) == 1;
		for (int i = 0; i < parts.length; i++) {
			back &= bag.countItem(parts[i]) == 3 + i;
		}
		player.discard();
		helper.assertTrue(filled, "isi otomatis: " + grid);
		helper.assertTrue(single && !junk, "satu porsi " + single + ", tombol asal diterima " + junk);
		helper.assertTrue(placed, "klik shift salah tempat");
		helper.assertTrue(back, "barang hilang");
		helper.succeed();
	}

	/** Botol madu kembali kosong, isi selamat sesudah dunia ditutup, corong hanya menyentuh bahan bakar dan hasil, dan isi jatuh saat dibongkar. */
	@GameTest(maxTicks = 500)
	public void nothingIsLost(GameTestHelper helper) {
		CookingStationBlockEntity station = place(helper, Gear.EMBER_CORE);
		fill(station, 1, Items.HONEY_BOTTLE, Items.SWEET_BERRIES, Kitchen.GARLIC);
		station.setMethod(Method.BOIL);
		station.toggle();
		helper.assertTrue(station.canPlaceItemThroughFace(FUEL, new ItemStack(Items.COAL), Direction.EAST) && !station.canPlaceItemThroughFace(0, new ItemStack(Items.BEEF), Direction.UP)
				&& station.canTakeItemThroughFace(OUT, ItemStack.EMPTY, Direction.DOWN) && !station.canTakeItemThroughFace(TOOLS, ItemStack.EMPTY, Direction.DOWN), "corong");
		helper.runAfterDelay(60, () -> {
			var registries = helper.getLevel().registryAccess();
			CookingStationBlockEntity copy = new CookingStationBlockEntity(station.getBlockPos(), station.getBlockState());
			Cases.load(helper.getLevel(), copy, station.saveWithoutMetadata(registries));
			copy.setLevel(helper.getLevel());
			copy.tick();
			helper.assertTrue(copy.cooking() && copy.method() == Method.BOIL && copy.heat() >= station.heat() - 5 && copy.getItem(0).is(Items.HONEY_BOTTLE) && copy.getItem(TOOLS).is(Kitchen.KNIFE), "masakan berhenti sesudah dimuat lagi");
		});
		helper.runAfterDelay(400, () -> {
			helper.assertTrue(station.getItem(OUT).is(Kitchen.HERBAL_TONIC) && station.getItem(0).is(Items.GLASS_BOTTLE), "jamu " + station.getItem(OUT) + station.getItem(0));
			helper.getLevel().destroyBlock(helper.absolutePos(AT), true);
		});
		helper.runAfterDelay(410, () -> {
			for (Item item : List.of(Kitchen.STATION_ITEM, Kitchen.HERBAL_TONIC, Items.GLASS_BOTTLE, Kitchen.KNIFE, Cooking.POT_ITEM)) {
				helper.assertItemEntityCountIs(item, AT, 4, 1);
			}
			helper.succeed();
		});
	}

	/** Masakan bermutu dari world lama tetap memberi mana lebih. */
	@GameTest(maxTicks = 100)
	public void qualityCountsWhenEaten(GameTestHelper helper) {
		ServerPlayer player = cook(helper);
		Vitals vitals = Vitals.of(player);
		vitals.capMana(5);
		float before = vitals.mana();
		ItemStack pudding = new ItemStack(Kitchen.AZURE_PUDDING), soup = new ItemStack(Gear.ORC_CURRY);
		pudding.set(Quality.COMPONENT, Quality.TASTY);
		pudding.finishUsingItem(helper.getLevel(), player);
		float gained = vitals.mana() - before;
		ItemStack left = soup.finishUsingItem(helper.getLevel(), player);
		var effect = player.getEffect(MobEffects.FIRE_RESISTANCE);
		player.discard();
		helper.assertTrue(gained > 89 && gained < 92, "mana " + gained);
		helper.assertTrue(effect != null && effect.getDuration() == 20 * 180 && left.is(Items.BOWL), "kari " + effect + left);
		helper.succeed();
	}

	@GameTest(maxTicks = 100)
	public void ingredientsGrowAndDrop(GameTestHelper helper) {
		var level = helper.getLevel();
		for (Block crop : List.of(Kitchen.CHILI_CROP, Kitchen.GARLIC_CROP, Kitchen.RICE_CROP, Kitchen.PEPPER_CROP, Kitchen.SHALLOT_CROP, Kitchen.GINGER_CROP, Kitchen.TURMERIC_CROP, Kitchen.CINNAMON_CROP)) {
			helper.setBlock(1, 1, 1, Blocks.FARMLAND);
			helper.setBlock(1, 2, 1, crop);
			helper.assertTrue(helper.getBlockState(new BlockPos(1, 2, 1)).is(crop), "tidak bisa ditanam " + crop);
			var ripe = ((CropBlock) crop).getStateForAge(7);
			int young = 0, old = 0;
			for (int i = 0; i < 50; i++) {
				young += Block.getDrops(crop.defaultBlockState(), level, helper.absolutePos(AT), null, null, ItemStack.EMPTY).stream().filter(s -> s.is(crop.asItem())).mapToInt(ItemStack::getCount).sum();
				old += Block.getDrops(ripe, level, helper.absolutePos(AT), null, null, ItemStack.EMPTY).stream().filter(s -> s.is(crop.asItem())).mapToInt(ItemStack::getCount).sum();
			}
			helper.assertTrue(young == 50 && old > 110, crop + " muda " + young + ", matang " + old);
		}
		int seeds = 0;
		for (int i = 0; i < 1000; i++) {
			seeds += (int) Block.getDrops(Blocks.SHORT_GRASS.defaultBlockState(), level, helper.absolutePos(AT), null, null, ItemStack.EMPTY).stream().filter(s -> s.is(Kitchen.CHILI) || s.is(Kitchen.GARLIC) || s.is(Kitchen.RICE)).count();
		}
		helper.assertTrue(seeds > 50 && seeds < 140, "bahan dari 1000 rumput: " + seeds);
		helper.assertTrue(level.getServer().reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE, Mineadd.id("chests/pantry"))) != LootTable.EMPTY, "peti latihan kosong");
		helper.succeed();
	}
}
