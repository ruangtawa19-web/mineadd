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
				Plan plan = Plan.of(level, grid, 4, t -> true);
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

	/** Mutu dengan arang: dibiarkan saja jarang Sempurna, dijaga hampir selalu Sempurna. Diuji 40 kali masing-masing. Di level 10 lebih mudah tanpa dijaga. */
	@GameTest(template = EMPTY_STRUCTURE)
	public void attentionPaysOff(GameTestHelper helper) {
		int[][] first = cookMany(helper, 1), last = cookMany(helper, Upgrade.MAX);
		String now = "level 1 " + java.util.Arrays.deepToString(first) + ", level 10 " + java.util.Arrays.deepToString(last);
		Mineadd.LOG.info("[dapur] mutu [dibiarkan, dijaga] (gosong, biasa, lezat, sempurna): {}", now);
		helper.assertTrue(first[0][0] == 0 && first[0][3] <= 14 && first[1][3] >= 15 && first[1][0] == 0, now);
		helper.assertTrue(last[0][0] == 0 && last[1][0] == 0 && last[1][3] >= 15, now);
		helper.succeed();
	}

	/** 40 masakan yang apinya dibiarkan, lalu 40 yang dijaga. */
	private static int[][] cookMany(GameTestHelper helper, int rank) {
		int[][] all = new int[2][4];
		for (int run = 0; run < 80; run++) {
			CookingStationBlockEntity station = place(helper, Items.COAL);
			station.setRank(rank);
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
			all[run % 2][out.is(Kitchen.BURNT_DISH) ? 0 : Quality.of(out)]++;
			station.clearContent();
			helper.setBlock(AT, Blocks.AIR);
		}
		return all;
	}

	/** Dari level 1 sampai 10: biayanya diambil pas, kurang satu ditolak, dan levelnya selamat saat blok dibongkar lalu dipasang lagi. */
	@GameTest(template = EMPTY_STRUCTURE)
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
			int before = bag.items.stream().mapToInt(ItemStack::getCount).sum();
			if (menu.clickMenuButton(player, CookingStationMenu.UPGRADE) || station.level() != level - 1 || bag.items.stream().mapToInt(ItemStack::getCount).sum() != before) {
				wrong.add("level " + level + " bisa dibeli dengan bahan kurang");
			}
			bag.add(cost.getLast().copyWithCount(1));
			if (!menu.clickMenuButton(player, CookingStationMenu.UPGRADE) || station.level() != level || bag.items.stream().mapToInt(ItemStack::getCount).sum() != 3) {
				wrong.add("level " + level + " sisa " + bag.items.stream().filter(s -> !s.isEmpty()).toList());
			}
			if (Upgrade.gust(level) <= Upgrade.zone(level) || Upgrade.batch(level) < Upgrade.batch(level - 1)) {
				wrong.add("angka level " + level);
			}
		}
		boolean over = menu.clickMenuButton(player, CookingStationMenu.UPGRADE);
		player.discard();
		helper.assertTrue(wrong.isEmpty() && !over, wrong + ", lewat batas " + over);
		station.tick();
		helper.assertTrue(helper.getBlockState(AT).getValue(CookingStationBlock.LOOK) == 2, "hiasan tidak berubah");
		var pos = helper.absolutePos(AT);
		ItemStack item = Block.getDrops(station.getBlockState(), helper.getLevel(), pos, station).getFirst();
		CookingStationBlockEntity again = new CookingStationBlockEntity(pos, Kitchen.STATION.defaultBlockState()), old = new CookingStationBlockEntity(pos, Kitchen.STATION.defaultBlockState());
		again.applyComponentsFromItemStack(item);
		old.loadWithComponents(new net.minecraft.nbt.CompoundTag(), helper.getLevel().registryAccess());
		helper.assertTrue(item.getOrDefault(Upgrade.COMPONENT, 0) == 10 && again.level() == 10 && old.level() == 1, item + " level " + again.level() + ", stasiun lama " + old.level());
		helper.succeed();
	}

	/** Level 10: 16 porsi dalam separuh waktu, efeknya lebih lama, dan api terlalu besar tidak menghanguskan. */
	@GameTest(template = EMPTY_STRUCTURE)
	public void topLevelCooksBetter(GameTestHelper helper) {
		CookingStationBlockEntity station = place(helper, Gear.EMBER_CORE);
		station.setRank(Upgrade.MAX);
		fill(station, 16, Kitchen.RICE, Items.EGG, Kitchen.CHILI, Kitchen.GARLIC);
		station.setKnob(7);
		station.toggle();
		for (int i = 0; i < 400 && station.cooking(); i++) {
			station.tick();
		}
		ItemStack out = station.removeItemNoUpdate(OUT);
		int plain = new ItemStack(Kitchen.FRIED_RICE).get(DataComponents.FOOD).effects().getFirst().effect().getDuration();
		helper.assertTrue(out.is(Kitchen.FRIED_RICE) && out.getCount() == 16 && Quality.of(out) == Quality.PERFECT && out.get(DataComponents.FOOD).effects().getFirst().effect().getDuration() == plain * 5 / 2, "jadi " + out);
		station.setItem(FUEL, new ItemStack(Gear.EMBER_CORE, 4));
		fill(station, 1, Kitchen.RICE, Items.DRIED_KELP, Kitchen.SALT);
		station.setKnob(8);
		station.toggle();
		for (int i = 0; i < 600 && station.cooking(); i++) {
			station.tick();
		}
		helper.assertTrue(station.getItem(OUT).is(Kitchen.ONIGIRI) && Quality.of(station.getItem(OUT)) == Quality.PLAIN, "terlalu panas jadi " + station.getItem(OUT));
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
		Plan meat = Plan.of(level, List.of(new ItemStack(Items.BEEF), new ItemStack(Items.CHICKEN), new ItemStack(Items.POTATO)), 4, t -> t == Tool.WOK);
		helper.assertTrue(meat != null && meat.ready() && meat.dish().is(Kitchen.HOME_DISH) && meat.dish().get(DataComponents.CUSTOM_MODEL_DATA).value() == FoodTag.PROTEIN.ordinal()
				&& meat.dish().get(DataComponents.FOOD).effects().stream().map(e -> e.effect().getEffect()).toList().equals(List.of(MobEffects.DAMAGE_BOOST)), "daging: " + meat);
		Plan bare = Plan.of(level, List.of(new ItemStack(Items.BEEF), new ItemStack(Items.POTATO)), 4, t -> false);
		helper.assertTrue(!bare.ready(), "tanpa wadah: " + bare);
		helper.assertTrue(Plan.of(level, List.of(new ItemStack(Items.BEEF)), 4, t -> true) == null && Plan.of(level, List.of(new ItemStack(Items.BEEF), new ItemStack(Items.STONE)), 4, t -> true) == null, "batu ikut dimasak");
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
