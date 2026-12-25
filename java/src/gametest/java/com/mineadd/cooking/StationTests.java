package com.mineadd.cooking;

import static com.mineadd.cooking.CookingStationBlockEntity.FUEL;
import static com.mineadd.cooking.CookingStationBlockEntity.OUT;
import static com.mineadd.cooking.CookingStationBlockEntity.STEP;
import static com.mineadd.cooking.CookingStationBlockEntity.TOOLS;

import com.mineadd.Mineadd;
import com.mineadd.item.gear.Gear;
import com.mineadd.magic.Vitals;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.storage.loot.LootTable;

/** Stasiun masak: resep, alat, panas, mutu, dan barang yang tidak boleh hilang. */
public class StationTests implements FabricGameTest {
	private static final BlockPos AT = new BlockPos(1, 2, 1);

	private static CookingStationBlockEntity place(GameTestHelper helper, Item fuel) {
		helper.setBlock(AT, Kitchen.STATION);
		CookingStationBlockEntity station = helper.getBlockEntity(AT);
		station.furnish();
		station.setItem(FUEL, new ItemStack(fuel, 4));
		return station;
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
	@GameTest(template = EMPTY_STRUCTURE)
	public void everyDishHasItsRecipe(GameTestHelper helper) {
		var level = helper.getLevel();
		List<StationRecipe> recipes = StationRecipe.all(level);
		Set<Item> made = new HashSet<>();
		for (StationRecipe recipe : recipes) {
			// Semua pengganti dicoba, misalnya daging mentah dan matang
			for (int pick = 0; pick < 2; pick++) {
				List<ItemStack> grid = new ArrayList<>();
				for (var part : recipe.parts()) {
					grid.add(part.getItems()[Math.min(pick, part.getItems().length - 1)].copy());
				}
				Plan plan = Plan.of(level, grid, t -> true);
				helper.assertTrue(plan != null && plan.dish().is(recipe.result().getItem()) && plan.ready(), recipe.result() + " tertukar dengan " + plan);
				helper.assertTrue(grid.stream().allMatch(s -> CookingStationBlockEntity.accepts(level, 0, s)), "bahan ditolak grid: " + grid);
			}
			helper.assertTrue(!recipe.tools().isEmpty() && recipe.heat() > 1 && recipe.heat() < CookingStationBlockEntity.LEVELS, "alat atau panas " + recipe.result());
			made.add(recipe.result().getItem());
		}
		helper.assertTrue(recipes.size() == 39 && made.size() == 39 && made.containsAll(Kitchen.dishes()), "resep " + recipes.size() + ", masakan " + made.size());
		Set<Item> found = Set.of(Kitchen.CHILI, Kitchen.GARLIC, Kitchen.RICE, Kitchen.CRAB_MEAT, Kitchen.TOAD_LEG, Kitchen.HOME_DISH, Kitchen.BURNT_DISH);
		for (Item item : Kitchen.all()) {
			boolean craft = level.getRecipeManager().getRecipes().stream().anyMatch(r -> r.value().getResultItem(level.registryAccess()).is(item));
			helper.assertTrue(craft != found.contains(item), item + " tidak bisa didapat");
		}
		for (Tool tool : Tool.values()) {
			helper.assertTrue(new ItemStack(Kitchen.tools().get(tool.ordinal())).is(tool.tag), "tag alat " + tool);
		}
		helper.succeed();
	}

	/** Setiap nama dan penjelasan ada di dua bahasa, setiap item punya gambar. */
	@GameTest(template = EMPTY_STRUCTURE)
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
			helper.assertTrue(Mineadd.class.getResource("/assets/mineadd/models/item/" + id + ".json") != null, "model " + id);
		}
		helper.succeed();
	}

	/** Api sihir di tingkat yang tepat: jarumnya diam di zona, hasilnya Sempurna, tiga porsi sekaligus, dan bahannya terpakai pas. */
	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 500)
	public void magicFireIsPerfect(GameTestHelper helper) {
		CookingStationBlockEntity station = place(helper, Gear.EMBER_CORE);
		fill(station, 3, Kitchen.RICE, Items.EGG, Kitchen.CHILI, Kitchen.GARLIC);
		station.setItem(1, new ItemStack(Items.EGG, 5));
		station.setKnob(7);
		station.toggle();
		helper.assertTrue(station.cooking(), "tidak mulai: " + station.plan());
		helper.succeedWhen(() -> {
			ItemStack out = station.getItem(OUT);
			helper.assertTrue(!out.isEmpty(), "belum matang");
			helper.assertTrue(out.is(Kitchen.FRIED_RICE) && out.getCount() == 3 && Quality.of(out) == Quality.PERFECT, "jadi " + out + " mutu " + Quality.of(out));
			helper.assertTrue(station.getItem(0).isEmpty() && station.getItem(1).getCount() == 2 && !station.getItem(TOOLS + Tool.WOK.ordinal()).isEmpty(), "sisa bahan " + station.grid());
			FoodProperties plain = new ItemStack(Kitchen.FRIED_RICE).get(DataComponents.FOOD), best = out.get(DataComponents.FOOD);
			helper.assertTrue(best.nutrition() == plain.nutrition() + 2 && best.effects().getFirst().effect().getDuration() == 2 * plain.effects().getFirst().effect().getDuration(), "efek " + best);
			helper.assertTrue(helper.getBlockState(AT).getValue(CookingStationBlock.LIT) && helper.getBlockState(AT).getValue(Tool.WOK.placed), "blok tidak menyala");
		});
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 600)
	public void tooHotBurns(GameTestHelper helper) {
		CookingStationBlockEntity station = place(helper, Gear.EMBER_CORE);
		fill(station, 1, Kitchen.RICE, Items.DRIED_KELP, Kitchen.SALT);
		station.setKnob(8);
		station.toggle();
		helper.succeedWhen(() -> helper.assertTrue(station.getItem(OUT).is(Kitchen.BURNT_DISH), "jadi " + station.getItem(OUT)));
	}

	/** Mutu dengan arang: dibiarkan saja jarang Sempurna, dijaga hampir selalu Sempurna. Diuji 40 kali masing-masing. */
	@GameTest(template = EMPTY_STRUCTURE)
	public void attentionPaysOff(GameTestHelper helper) {
		int[] left = new int[4], tended = new int[4];
		for (int run = 0; run < 80; run++) {
			CookingStationBlockEntity station = place(helper, Items.COAL);
			fill(station, 1, Items.BEEF, Kitchen.CHILI, Kitchen.CHILI, Kitchen.GARLIC, Items.BOWL);
			station.setKnob(6);
			station.toggle();
			CookingStationMenu menu = (CookingStationMenu) station.createMenu(1, helper.makeMockPlayer(GameType.SURVIVAL).getInventory());
			for (int tick = 0; tick < 2000 && station.cooking(); tick++) {
				station.tick();
				// Pemain bereaksi dua kali per detik
				if (run % 2 == 1 && tick % 10 == 0 && menu.heat() > 5 * STEP) {
					int off = menu.heat() - 6 * STEP;
					if (Math.abs(off) > 35) {
						station.setKnob(menu.knob() - Integer.signum(off));
					}
				}
			}
			ItemStack out = station.getItem(OUT);
			(run % 2 == 1 ? tended : left)[out.is(Kitchen.BURNT_DISH) ? 0 : Quality.of(out)]++;
			station.clearContent();
			helper.setBlock(AT, Blocks.AIR);
		}
		String now = "dibiarkan " + java.util.Arrays.toString(left) + ", dijaga " + java.util.Arrays.toString(tended);
		Mineadd.LOG.info("[dapur] mutu (gosong, biasa, lezat, sempurna): {}", now);
		helper.assertTrue(left[0] == 0 && left[3] <= 18 && tended[3] >= 19 && tended[0] == 0, now);
		helper.succeed();
	}

	/** Tanpa alat tidak mulai, alat yang dicabut menghentikan masakan, dan tidak ada bahan yang hilang. */
	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200)
	public void toolsAreNeeded(GameTestHelper helper) {
		CookingStationBlockEntity station = place(helper, Gear.EMBER_CORE);
		fill(station, 2, Kitchen.RICE, Items.SALMON, Items.DRIED_KELP, Items.SUGAR);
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
	@GameTest(template = EMPTY_STRUCTURE)
	public void changesAreNeverMissed(GameTestHelper helper) {
		helper.setBlock(AT, Kitchen.STATION);
		CookingStationBlockEntity station = helper.getBlockEntity(AT);
		station.furnish();
		fill(station, 1, Kitchen.RICE, Items.EGG, Kitchen.CHILI, Kitchen.GARLIC);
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

	/** Campuran tanpa resep jadi Masakan Rumahan menurut sifatnya; batu dan bahan tunggal tidak bisa dimasak. */
	@GameTest(template = EMPTY_STRUCTURE)
	public void mixturesFollowTags(GameTestHelper helper) {
		var level = helper.getLevel();
		Plan meat = Plan.of(level, List.of(new ItemStack(Items.BEEF), new ItemStack(Items.CHICKEN), new ItemStack(Items.POTATO)), t -> t == Tool.WOK);
		helper.assertTrue(meat != null && meat.ready() && meat.dish().is(Kitchen.HOME_DISH) && meat.dish().get(DataComponents.CUSTOM_MODEL_DATA).value() == FoodTag.PROTEIN.ordinal()
				&& meat.dish().get(DataComponents.FOOD).effects().stream().map(e -> e.effect().getEffect()).toList().equals(List.of(MobEffects.DAMAGE_BOOST)), "daging: " + meat);
		Plan bare = Plan.of(level, List.of(new ItemStack(Items.BEEF), new ItemStack(Items.POTATO)), t -> false);
		helper.assertTrue(!bare.ready(), "tanpa wadah: " + bare);
		helper.assertTrue(Plan.of(level, List.of(new ItemStack(Items.BEEF)), t -> true) == null && Plan.of(level, List.of(new ItemStack(Items.BEEF), new ItemStack(Items.STONE)), t -> true) == null, "batu ikut dimasak");
		helper.succeed();
	}

	/** Tombol resep mengambil bahan dan alat dari tas, klik shift memindah semua ke tempatnya, dan jumlah barang tetap. */
	@GameTest(template = EMPTY_STRUCTURE)
	public void menuMovesItemsSafely(GameTestHelper helper) {
		helper.setBlock(AT, Kitchen.STATION);
		CookingStationBlockEntity station = helper.getBlockEntity(AT);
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
	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 500)
	public void nothingIsLost(GameTestHelper helper) {
		CookingStationBlockEntity station = place(helper, Gear.EMBER_CORE);
		fill(station, 1, Items.HONEY_BOTTLE, Items.SWEET_BERRIES, Kitchen.GARLIC);
		station.setKnob(2);
		station.toggle();
		helper.assertTrue(station.canPlaceItemThroughFace(FUEL, new ItemStack(Items.COAL), Direction.EAST) && !station.canPlaceItemThroughFace(0, new ItemStack(Items.BEEF), Direction.UP)
				&& station.canTakeItemThroughFace(OUT, ItemStack.EMPTY, Direction.DOWN) && !station.canTakeItemThroughFace(TOOLS, ItemStack.EMPTY, Direction.DOWN), "corong");
		helper.runAfterDelay(60, () -> {
			var registries = helper.getLevel().registryAccess();
			CookingStationBlockEntity copy = new CookingStationBlockEntity(station.getBlockPos(), station.getBlockState());
			copy.loadWithComponents(station.saveWithoutMetadata(registries), registries);
			copy.setLevel(helper.getLevel());
			copy.tick();
			helper.assertTrue(copy.cooking() && copy.getItem(0).is(Items.HONEY_BOTTLE) && copy.getItem(TOOLS).is(Kitchen.KNIFE), "masakan berhenti sesudah dimuat lagi");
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

	/** Mana dan efek ikut mutu saat dimakan. */
	@GameTest(template = EMPTY_STRUCTURE)
	public void qualityCountsWhenEaten(GameTestHelper helper) {
		ServerPlayer player = cook(helper);
		Vitals vitals = Vitals.of(player);
		vitals.capMana(5);
		float before = vitals.mana();
		ItemStack pudding = Quality.apply(new ItemStack(Kitchen.AZURE_PUDDING), Quality.TASTY), soup = Quality.apply(new ItemStack(Gear.ORC_CURRY), Quality.PERFECT);
		pudding.getItem().finishUsingItem(pudding, helper.getLevel(), player);
		float gained = vitals.mana() - before;
		ItemStack left = soup.getItem().finishUsingItem(soup, helper.getLevel(), player);
		var effect = player.getEffect(MobEffects.FIRE_RESISTANCE);
		player.discard();
		helper.assertTrue(gained > 89 && gained < 92, "mana " + gained);
		helper.assertTrue(effect != null && effect.getDuration() == 20 * 360 && left.is(Items.BOWL), "kari sempurna " + effect + left);
		helper.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void ingredientsGrowAndDrop(GameTestHelper helper) {
		var level = helper.getLevel();
		for (Block crop : List.of(Kitchen.CHILI_CROP, Kitchen.GARLIC_CROP, Kitchen.RICE_CROP)) {
			helper.setBlock(1, 1, 1, Blocks.FARMLAND);
			helper.setBlock(1, 2, 1, crop);
			helper.assertTrue(helper.getBlockState(new BlockPos(1, 2, 1)).is(crop), "tidak bisa ditanam " + crop);
			var ripe = ((CropBlock) crop).getStateForAge(7);
			int young = 0, old = 0;
			for (int i = 0; i < 50; i++) {
				young += Block.getDrops(crop.defaultBlockState(), level, helper.absolutePos(AT), null).stream().filter(s -> s.is(crop.asItem())).mapToInt(ItemStack::getCount).sum();
				old += Block.getDrops(ripe, level, helper.absolutePos(AT), null).stream().filter(s -> s.is(crop.asItem())).mapToInt(ItemStack::getCount).sum();
			}
			helper.assertTrue(young == 50 && old > 110, crop + " muda " + young + ", matang " + old);
		}
		int seeds = 0;
		for (int i = 0; i < 1000; i++) {
			seeds += (int) Block.getDrops(Blocks.SHORT_GRASS.defaultBlockState(), level, helper.absolutePos(AT), null).stream().filter(s -> s.is(Kitchen.CHILI) || s.is(Kitchen.GARLIC) || s.is(Kitchen.RICE)).count();
		}
		helper.assertTrue(seeds > 50 && seeds < 140, "bahan dari 1000 rumput: " + seeds);
		helper.assertTrue(level.getServer().reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE, Mineadd.id("chests/pantry"))) != LootTable.EMPTY, "peti latihan kosong");
		helper.succeed();
	}
}
