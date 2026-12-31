package com.mineadd.furnace;

import com.mineadd.magic.fuse.Atom;
import com.mineadd.registry.Discovered;
import com.mineadd.test.Cases;
import com.mojang.serialization.JsonOps;
import java.util.List;
import java.util.stream.Collectors;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

/** Rumus paduan (berkas bagian 7) dan panas (bagian 9.4). */
public class FurnaceTests {
	private static final BlockPos AT = new BlockPos(2, 2, 2);

	private static FurnaceBlockEntity furnace(GameTestHelper helper, Item fuel, Item... in) {
		helper.setBlock(AT, Blocks.AIR); // tanpa sisa isi yang lama
		helper.setBlock(AT, Furnaces.FURNACE);
		FurnaceBlockEntity furnace = helper.getBlockEntity(AT, FurnaceBlockEntity.class);
		for (int i = 0; i < in.length; i++) {
			furnace.setItem(i, new ItemStack(in[i], 4));
		}
		furnace.setItem(FurnaceBlockEntity.FUEL, new ItemStack(fuel, fuel.getDefaultMaxStackSize() > 1 ? 8 : 1));
		return furnace;
	}

	private static int get(FurnaceBlockEntity furnace, int index) {
		return furnace.data().get(index);
	}

	private static FurnaceBlockEntity.State state(FurnaceBlockEntity furnace) {
		return FurnaceBlockEntity.State.values()[get(furnace, FurnaceBlockEntity.D_STATE)];
	}

	/** Putar tungkunya sendiri, tanpa menunggu waktu dunia. */
	private static void run(FurnaceBlockEntity furnace, int ticks) {
		for (int i = 0; i < ticks; i++) {
			furnace.tick();
		}
	}

	@GameTest
	public void alloysFollowTheRules(GameTestHelper helper) {
		helper.assertTrue(Alloy.ALL.size() == 1148 && Alloy.ALL.stream().map(Alloy::id).distinct().count() == 1148, "jumlah paduan " + Alloy.ALL.size());
		helper.assertTrue(Alloy.ALL.stream().allMatch(a -> a.equals(Alloy.byId(a.id()))), "ada id yang tidak kembali ke paduannya");
		Alloy both = Alloy.of(List.of(Base.IRON, Base.GOLD), List.of()), fire = Alloy.of(List.of(Base.IRON, Base.GOLD), List.of(Atom.FIRE));
		helper.assertTrue(both.equals(Alloy.of(List.of(Base.GOLD, Base.IRON), List.of())), "urutan mengubah hasil");
		helper.assertTrue(!both.equals(fire) && both.id().equals("iron+gold") && fire.id().equals("iron+gold/fire"), both.id() + " " + fire.id());
		helper.assertTrue(Alloy.of(List.of(Base.IRON, Base.IRON, Base.IRON, Base.IRON), List.of()) == null, "empat bahan diterima");
		helper.assertTrue(Alloy.of(List.of(Base.IRON), List.of(Atom.FIRE, Atom.WATER)) == null, "dua esensi diterima");
		helper.assertTrue(Base.of(new ItemStack(Items.RAW_IRON)) == Base.IRON && Base.of(new ItemStack(Items.IRON_INGOT)) == Base.IRON && Base.of(new ItemStack(Items.DIRT)) == null, "bahan salah dikenali");
		// Urutan dan nama bahan tersimpan di item pemain
		helper.assertTrue(List.of(Base.values()).stream().map(Base::id).collect(Collectors.joining(" ")).startsWith("iron gold copper redstone lapis amethyst diamond emerald"), "urutan bahan berubah");
		ItemStack bar = Furnaces.bar(fire, 3);
		var ops = helper.getLevel().registryAccess().createSerializationContext(JsonOps.INSTANCE);
		ItemStack again = ItemStack.CODEC.parse(ops, ItemStack.CODEC.encodeStart(ops, bar).getOrThrow()).getOrThrow();
		helper.assertTrue(ItemStack.matches(bar, again), "batangannya berubah saat disimpan");
		helper.assertTrue(Alloy.of(List.of(Base.COPPER, Base.DIAMOND), List.of()).tier() == 5 && Alloy.of(List.of(Base.COPPER), List.of()).tier() == 1, "tingkatnya salah");
		helper.succeed();
	}

	/** Setiap paduan bisa dilebur oleh sesuatu, dan besi pertama tidak butuh besi. */
	@GameTest
	public void everyAlloyCanMelt(GameTestHelper helper) {
		Heat.Rules rules = Heat.rules();
		int hottest = Heat.of(new ItemStack(Items.LAVA_BUCKET)) + rules.pump() + rules.fireEssence();
		int need = Alloy.ALL.stream().mapToInt(Heat::needed).max().orElseThrow();
		helper.assertTrue(need <= hottest, "paduan terberat butuh " + need + ", paling panas " + hottest);
		helper.assertTrue(Heat.needed(Alloy.byId("copper")) <= Heat.of(new ItemStack(Items.CHARCOAL)), "tembaga tidak bisa dengan arang");
		helper.assertTrue(Heat.needed(Alloy.byId("iron")) <= Heat.of(new ItemStack(Items.COAL_BLOCK)) + rules.pump(), "besi pertama tidak bisa dilebur");
		helper.succeed();
	}

	@GameTest
	public void coldFurnaceKeepsEverything(GameTestHelper helper) {
		FurnaceBlockEntity furnace = furnace(helper, Items.COAL_BLOCK, Items.IRON_INGOT, Items.GOLD_INGOT);
		run(furnace, 3000);
		helper.assertTrue(furnace.getItem(FurnaceBlockEntity.OUT).isEmpty() && furnace.getItem(0).getCount() == 4, "tetap jadi padahal kurang panas");
		helper.assertTrue(state(furnace) == FurnaceBlockEntity.State.WEAK_FUEL && furnace.getItem(FurnaceBlockEntity.FUEL).getCount() == 8 && get(furnace, FurnaceBlockEntity.D_NEED) == 1250,
				state(furnace) + ", bahan bakar " + furnace.getItem(FurnaceBlockEntity.FUEL).getCount() + ", butuh " + get(furnace, FurnaceBlockEntity.D_NEED));
		// Pompa di sebelahnya: apinya menyala, tapi baru cukup sesudah pompanya ditekan
		helper.setBlock(AT.east(), Furnaces.PUMP);
		run(furnace, 1500);
		helper.assertTrue(state(furnace) == FurnaceBlockEntity.State.TOO_COLD && get(furnace, FurnaceBlockEntity.D_TEMP) == 1200, state(furnace) + " " + get(furnace, FurnaceBlockEntity.D_TEMP));
		helper.setBlock(AT.east(), Furnaces.PUMP.defaultBlockState().setValue(PumpBlock.BLOWING, true));
		run(furnace, 40 + Heat.time(Alloy.byId("iron+gold"), 4));
		ItemStack out = furnace.getItem(FurnaceBlockEntity.OUT);
		helper.assertTrue(out.getCount() == 4 && Alloy.byId("iron+gold").equals(out.get(Furnaces.ALLOY)) && furnace.getItem(0).isEmpty(), "hasilnya " + out + " " + out.get(Furnaces.ALLOY));
		helper.succeed();
	}

	/** Bahan bakar habis di tengah jalan: berhenti di tempat, mendingin, lalu lanjut. Semuanya ikut tersimpan. */
	@GameTest
	public void progressWaitsForFire(GameTestHelper helper) {
		FurnaceBlockEntity furnace = furnace(helper, Items.LAVA_BUCKET, Items.RAW_IRON, Items.COPPER_INGOT);
		run(furnace, 1000);
		int half = get(furnace, FurnaceBlockEntity.D_PROGRESS);
		helper.assertTrue(half > 0 && furnace.getItem(FurnaceBlockEntity.FUEL).is(Items.BUCKET), "kemajuan " + half + ", sisa " + furnace.getItem(FurnaceBlockEntity.FUEL));
		var saved = furnace.saveWithoutMetadata(helper.getLevel().registryAccess());
		helper.setBlock(AT, Blocks.AIR);
		helper.setBlock(AT, Furnaces.FURNACE);
		FurnaceBlockEntity again = helper.getBlockEntity(AT, FurnaceBlockEntity.class);
		saved.putIntArray("fire", new int[] {0, 20000, 1400, 0, half, 4}); // apinya tepat habis
		Cases.load(helper.getLevel(), again, saved);
		int warm = get(again, FurnaceBlockEntity.D_TEMP);
		again.setItem(FurnaceBlockEntity.FUEL, ItemStack.EMPTY);
		run(again, 400);
		helper.assertTrue(warm >= 1250 && get(again, FurnaceBlockEntity.D_PROGRESS) == half && get(again, FurnaceBlockEntity.D_TEMP) <= warm - 199, "suhu " + warm + " jadi " + get(again, FurnaceBlockEntity.D_TEMP) + ", kemajuan " + half + " jadi " + get(again, FurnaceBlockEntity.D_PROGRESS));
		again.setItem(FurnaceBlockEntity.FUEL, new ItemStack(Items.LAVA_BUCKET));
		run(again, 600);
		helper.assertTrue(again.getItem(FurnaceBlockEntity.OUT).getCount() == 4, "tidak dilanjutkan: " + state(again));
		helper.succeed();
	}

	/** Esensi api hanya terbakar kalau memang kurang panas; enam belas porsi paling banyak; hasilnya tercatat sekali. */
	@GameTest
	public void essenceBatchesAndFinds(GameTestHelper helper) {
		FurnaceBlockEntity furnace = furnace(helper, Items.LAVA_BUCKET, Items.DIAMOND, Items.EMERALD, Items.IRON_INGOT);
		for (int i = 0; i < 3; i++) {
			furnace.getItem(i).setCount(20);
		}
		furnace.setItem(FurnaceBlockEntity.ESSENCE, new ItemStack(Furnaces.ESSENCES.get(Atom.LIGHT), 20));
		furnace.setItem(FurnaceBlockEntity.BOOST, new ItemStack(Furnaces.ESSENCES.get(Atom.FIRE), 3));
		for (int i = 0; i < 3000 && furnace.getItem(FurnaceBlockEntity.OUT).isEmpty(); i++) {
			furnace.tick();
		}
		helper.assertTrue(furnace.getItem(FurnaceBlockEntity.OUT).getCount() == 16 && furnace.getItem(0).getCount() == 4, "porsinya " + furnace.getItem(FurnaceBlockEntity.OUT).getCount() + " " + state(furnace));
		helper.assertTrue(furnace.getItem(FurnaceBlockEntity.BOOST).getCount() < 3, "esensi api tidak terpakai");
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		FurnaceMenu menu = new FurnaceMenu(1, player.getInventory(), furnace, furnace.data());
		menu.quickMoveStack(player, FurnaceBlockEntity.OUT);
		boolean known = Discovered.of(player, FurnaceMenu.KIND).keySet().equals(java.util.Set.of("iron+diamond+emerald/light"));
		boolean again = Discovered.add(player, FurnaceMenu.KIND, "iron+diamond+emerald/light");
		int held = player.getInventory().countItem(Furnaces.BAR);
		player.discard();
		helper.assertTrue(known && !again && held == 16, "tercatat " + known + ", dua kali " + again + ", di tas " + held);
		FurnaceBlockEntity cheap = furnace(helper, Items.COAL, Items.COPPER_INGOT);
		cheap.setItem(FurnaceBlockEntity.BOOST, new ItemStack(Furnaces.ESSENCES.get(Atom.FIRE), 3));
		run(cheap, 1200);
		helper.assertTrue(cheap.getItem(FurnaceBlockEntity.BOOST).getCount() == 3 && !cheap.getItem(FurnaceBlockEntity.OUT).isEmpty(), "esensi api terbuang untuk tembaga");
		helper.succeed();
	}

	@GameTest(maxTicks = 100)
	public void pumpBlowsWithRedstone(GameTestHelper helper) {
		helper.setBlock(AT.below(), Blocks.STONE);
		helper.setBlock(AT, Furnaces.PUMP);
		helper.setBlock(AT.east(), Blocks.REDSTONE_BLOCK);
		helper.assertBlockProperty(AT, PumpBlock.BLOWING, true);
		helper.succeed();
	}
}
