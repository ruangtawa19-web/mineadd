package com.mineadd.rune;

import com.mineadd.furnace.Alloy;
import com.mineadd.furnace.Base;
import com.mineadd.furnace.Furnaces;
import com.mineadd.item.gear.Gear;
import com.mineadd.magic.fuse.Atom;
import com.mineadd.metal.Metal;
import com.mineadd.metal.Metals;
import com.mineadd.registry.Discovered;
import com.mineadd.test.Cases;
import com.mojang.serialization.JsonOps;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.zombie.Husk;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Rumus rune (berkas bagian 4 dan 7), mejanya, dan efeknya. */
public class RuneTests {
	private static final BlockPos AT = new BlockPos(2, 2, 2);
	private static final Identifier FANG = Identifier.parse("mineadd:hound_fang"), HEART = Identifier.parse("mineadd:crystal_heart");

	private static Carved carved(String id, int strength) {
		return new Carved(Rune.byId(id), strength);
	}

	private static ItemStack with(Item gear, String... runes) {
		ItemStack stack = new ItemStack(gear);
		for (String id : runes) {
			Runes.attach(stack, carved(id, 3));
		}
		return stack;
	}

	/** Semua kumpulan bahan sepanjang ini dari urutan start ke atas. */
	private static void combine(List<Object> pool, int start, List<Object> now, int size, List<List<Object>> out) {
		if (now.size() == size) {
			out.add(List.copyOf(now));
			return;
		}
		for (int i = start; i < pool.size(); i++) {
			now.add(pool.get(i));
			combine(pool, i, now, size, out);
			now.removeLast();
		}
	}

	private static Rune of(List<Object> parts, Identifier... catalysts) {
		return Rune.of(parts.stream().filter(p -> p instanceof Atom).map(p -> (Atom) p).toList(), parts.stream().filter(p -> p instanceof Base).map(p -> (Base) p).toList(), List.of(catalysts));
	}

	@GameTest
	public void runesFollowTheRules(GameTestHelper helper) {
		List<Object> pool = new ArrayList<>(Atom.ELEMENTS);
		pool.addAll(List.of(Base.values()));
		Set<String> plain = new HashSet<>(), wild = new HashSet<>();
		for (int size = 0; size <= Rune.MOST; size++) {
			List<List<Object>> all = new ArrayList<>();
			combine(pool, 0, new ArrayList<>(), size, all);
			for (List<Object> parts : all) {
				Rune rune = of(parts), other = of(parts, FANG);
				if (rune != null) {
					plain.add(rune.id());
					helper.assertTrue(rune.equals(Rune.byId(rune.id())), "tidak kembali: " + rune.id());
				}
				if (other != null) {
					wild.add(other.id());
					helper.assertTrue(other.equals(Rune.byId(other.id())), "tidak kembali: " + other.id());
				}
			}
		}
		helper.assertTrue(plain.size() == 2565 && wild.size() == 680, plain.size() + " rune, " + wild.size() + " per katalis");
		helper.assertTrue(RuneRules.count() == 2565 + 680 * RuneRules.rules().catalysts().size() && RuneRules.rules().catalysts().size() == 14, "jumlahnya " + RuneRules.count());
		helper.assertTrue(of(List.of(Atom.FIRE, Atom.FIRE, Base.IRON)).equals(of(List.of(Base.IRON, Atom.FIRE, Atom.FIRE))), "urutan mengubah hasil");
		helper.assertTrue(of(List.of(Base.IRON, Base.GOLD)) == null, "serbuk saja diterima");
		helper.assertTrue(of(List.of(), FANG, HEART) == null, "dua katalis diterima");
		helper.assertTrue(of(List.of(Atom.FIRE, Atom.FIRE, Atom.FIRE, Atom.FIRE, Atom.FIRE)) == null, "lima bahan diterima");
		helper.assertTrue(Rune.byId("fire/mineadd:sudah_dihapus") != null && Rune.byId("api_palsu") == null && Rune.byId("") == null, "id aneh salah dibaca");
		ItemStack blade = with(Gear.EMBER_GREATSWORD, "fire+iron/mineadd:hound_fang", "wind");
		var ops = helper.getLevel().registryAccess().createSerializationContext(JsonOps.INSTANCE);
		helper.assertTrue(ItemStack.matches(blade, ItemStack.CODEC.parse(ops, ItemStack.CODEC.encodeStart(ops, blade).getOrThrow()).getOrThrow()), "senjatanya berubah saat disimpan");
		helper.succeed();
	}

	/** Slot menurut rank, rune kembar ditolak, dan efek yang sama berbeda menurut bendanya. */
	@GameTest
	public void slotsAndPlaces(GameTestHelper helper) {
		Item starfall = BuiltInRegistries.ITEM.getValue(Identifier.parse("mineadd:starfall"));
		int[] slots = {Place.slots(new ItemStack(Gear.AZURE_DAGGER)), Place.slots(new ItemStack(Gear.EMBER_GREATSWORD)), Place.slots(new ItemStack(starfall)), Place.slots(new ItemStack(Gear.AZURE_SET.getFirst())),
				Place.slots(new ItemStack(Gear.EMBER_SET.getFirst())), Place.slots(new ItemStack(Items.DIAMOND_SWORD)), Place.slots(new ItemStack(Gear.GRAVE_SHIELD)), Place.slots(new ItemStack(Gear.CRYSTAL_BOW))};
		helper.assertTrue(java.util.Arrays.equals(slots, new int[] {1, 2, 3, 1, 2, 0, 0, 2}), "slotnya " + java.util.Arrays.toString(slots));
		helper.assertTrue(Place.of(new ItemStack(Metals.PICKAXES.get(Metal.GLACIUM))) == Place.TOOL && Place.of(new ItemStack(Gear.STAFF_FROST)) == Place.STAFF && Place.of(new ItemStack(Gear.EMBER_SET.getLast())) == Place.FEET, "jenis bendanya salah");
		ItemStack blade = new ItemStack(Gear.EMBER_GREATSWORD);
		helper.assertTrue(Runes.attach(blade, carved("fire", 2)) && !Runes.attach(blade, carved("fire", 5)), "rune kembar terpasang");
		helper.assertTrue(Runes.attach(blade, carved("wind", 1)) && !Runes.attach(blade, carved("dark", 1)) && !Runes.attach(new ItemStack(Items.IRON_SWORD), carved("fire", 1)), "lebih dari slotnya, atau di benda vanilla");
		helper.assertTrue(carved("fire", 2).equals(Runes.detach(blade, 0)) && Runes.of(blade).size() == 1 && Runes.detach(blade, 5) == null, "dilepas salah");
		for (Atom atom : Atom.ELEMENTS) {
			Carved rune = carved(atom.id(), 3);
			helper.assertTrue(!RuneRules.stats(rune, Place.BLADE).equals(RuneRules.stats(rune, Place.FEET)) && !RuneRules.stats(rune, Place.TOOL).isEmpty(), "efek sama di pedang dan sepatu: " + atom);
		}
		// Bahan yang sama menguat, tapi makin sedikit; lempeng yang lebih tinggi lebih kuat
		float one = RuneRules.stats(carved("fire", 3), Place.BLADE).get(Stat.FIRE_DAMAGE), four = RuneRules.stats(carved("fire+fire+fire+fire", 3), Place.BLADE).get(Stat.FIRE_DAMAGE);
		helper.assertTrue(four > one * 1.5f && four < one * 3 && RuneRules.stats(carved("fire", 5), Place.BLADE).get(Stat.FIRE_DAMAGE) > one, "satu " + one + ", empat " + four);
		helper.succeed();
	}

	private static RuneTableBlockEntity table(GameTestHelper helper, Item... parts) {
		helper.setBlock(AT, Blocks.AIR);
		helper.setBlock(AT, Runes.TABLE);
		RuneTableBlockEntity table = helper.getBlockEntity(AT, RuneTableBlockEntity.class);
		table.setItem(RuneTableBlockEntity.PLATE, Furnaces.bar(Alloy.byId("gold+diamond"), 5));
		for (int i = 0; i < parts.length; i++) {
			table.setItem(RuneTableBlockEntity.PART + i, new ItemStack(parts[i], 3));
		}
		return table;
	}

	@GameTest
	public void tableCarvesSetsAndRemoves(GameTestHelper helper) {
		Item fire = Furnaces.ESSENCES.get(Atom.FIRE), iron = Runes.POWDERS.get(Base.IRON);
		helper.assertTrue(!table(helper, iron, iron).start() && !table(helper, fire, Gear.HOUND_FANG, Gear.CRYSTAL_HEART).start(), "serbuk saja atau dua katalis terukir");
		RuneTableBlockEntity table = table(helper, iron, fire, Gear.HOUND_FANG);
		helper.assertTrue(table.start() && !table.start(), "tidak mulai, atau mulai dua kali");
		for (int i = 0; i < 1000 && table.getItem(RuneTableBlockEntity.OUT).isEmpty(); i++) {
			table.tick();
		}
		ItemStack made = table.getItem(RuneTableBlockEntity.OUT).copy();
		helper.assertTrue(made.getCount() == 3 && carved("fire+iron/mineadd:hound_fang", 5).equals(made.get(Runes.CARVED)) && table.getItem(RuneTableBlockEntity.PLATE).getCount() == 2 && table.getItem(1).isEmpty(),
				"hasilnya " + made + " " + made.get(Runes.CARVED));
		// Bahan diambil di tengah jalan: batal dan tidak ada yang hilang
		RuneTableBlockEntity half = table(helper, fire);
		half.start();
		half.tick();
		half.setItem(RuneTableBlockEntity.PART, ItemStack.EMPTY);
		half.tick();
		helper.assertTrue(half.data().get(RuneTableBlockEntity.D_TIME) == 0 && half.getItem(RuneTableBlockEntity.PLATE).getCount() == 5, "tidak dibatalkan");
		// Tersimpan di tengah jalan
		RuneTableBlockEntity saving = table(helper, fire);
		saving.start();
		saving.tick();
		var saved = saving.saveWithoutMetadata(helper.getLevel().registryAccess());
		helper.setBlock(AT, Blocks.AIR);
		helper.setBlock(AT, Runes.TABLE);
		RuneTableBlockEntity again = helper.getBlockEntity(AT, RuneTableBlockEntity.class);
		Cases.load(helper.getLevel(), again, saved);
		helper.assertTrue(again.data().get(RuneTableBlockEntity.D_PROGRESS) >= 1 && again.data().get(RuneTableBlockEntity.D_PORTIONS) == 3, "kemajuannya tidak tersimpan");

		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.getInventory().clearContent();
		again.setItem(RuneTableBlockEntity.OUT, made.copy());
		RuneMenu menu = new RuneMenu(1, player.getInventory(), again, again.data());
		menu.quickMoveStack(player, RuneTableBlockEntity.OUT);
		boolean known = Discovered.of(player, Runes.KIND).keySet().equals(Set.of("fire+iron/mineadd:hound_fang"));
		again.setItem(RuneTableBlockEntity.RUNE, made.copy());
		again.setItem(RuneTableBlockEntity.GEAR, new ItemStack(Gear.EMBER_GREATSWORD));
		boolean set = menu.clickMenuButton(player, RuneMenu.ATTACH), twice = menu.clickMenuButton(player, RuneMenu.ATTACH), free = menu.clickMenuButton(player, RuneMenu.DETACH);
		again.setItem(RuneTableBlockEntity.FEE, new ItemStack(Furnaces.ESSENCES.get(Atom.WATER), 2));
		int before = player.getInventory().countItem(Runes.RUNE);
		boolean off = menu.clickMenuButton(player, RuneMenu.DETACH), wrong = menu.clickMenuButton(player, 99) || menu.clickMenuButton(player, -3);
		int back = player.getInventory().countItem(Runes.RUNE) - before, fee = again.getItem(RuneTableBlockEntity.FEE).getCount(), left = again.getItem(RuneTableBlockEntity.RUNE).getCount();
		player.discard();
		helper.assertTrue(known && set && !twice && left == 2, "tercatat " + known + ", terpasang " + set + ", dua kali " + twice + ", sisa " + left);
		helper.assertTrue(!free && off && !wrong && back == 1 && fee == 1 && Runes.of(again.getItem(RuneTableBlockEntity.GEAR)).isEmpty(), "dilepas gratis " + free + ", dilepas " + off + ", kembali " + back + ", sisa biaya " + fee);
		helper.succeed();
	}

	private static Husk husk(ServerLevel level, Vec3 at) {
		Husk husk = EntityTypes.HUSK.create(level, EntitySpawnReason.EVENT);
		husk.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);
		husk.getAttribute(Attributes.ARMOR).setBaseValue(0);
		husk.setHealth(1000);
		husk.setNoAi(true);
		husk.setNoGravity(true);
		husk.snapTo(at);
		level.addFreshEntity(husk);
		return husk;
	}

	private static float hit(ServerPlayer player, Husk husk, float amount) {
		RuneEffects.refresh(player);
		com.mineadd.magic.Streak.of(player).lose();
		husk.clearFire();
		husk.damageCooldownTime = 0;
		float before = husk.getHealth();
		husk.hurtServer(player.level(), player.level().damageSources().playerAttack(player), amount);
		return before - husk.getHealth();
	}

	@GameTest
	public void effectsWork(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		Vec3 at = helper.absoluteVec(new Vec3(0, 60, 0));
		player.snapTo(at);
		Husk husk = husk(level, at.add(2, 0, 0));
		player.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Gear.EMBER_GREATSWORD));
		float bare = hit(player, husk, 10);
		player.setItemSlot(EquipmentSlot.MAINHAND, with(Gear.EMBER_GREATSWORD, "earth+water+diamond", "light+dark"));
		player.setHealth(10);
		float strong = hit(player, husk, 10), healed = player.getHealth() - 10;
		boolean slow = husk.hasEffect(net.minecraft.world.effect.MobEffects.SLOWNESS);
		double push = player.getAttributeValue(Attributes.ATTACK_KNOCKBACK);
		// Dibatasi walaupun runenya berlebihan
		ItemStack mad = with(BuiltInRegistries.ITEM.getValue(Identifier.parse("mineadd:starfall")));
		mad.set(Runes.SET, List.of(carved("earth+earth+earth+earth", 5), carved("earth+earth+earth+diamond", 5), carved("light+light+earth+earth", 5), carved("fire", 5)));
		player.setItemSlot(EquipmentSlot.MAINHAND, mad);
		float capped = hit(player, husk, 10);
		boolean fourth = husk.isOnFire();

		// Zirah: atribut dan pertahanan, dan hilang saat dilepas
		player.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
		RuneEffects.refresh(player);
		double speed = player.getAttributeValue(Attributes.MOVEMENT_SPEED), armor = player.getAttributeValue(Attributes.ARMOR);
		player.setItemSlot(EquipmentSlot.FEET, with(Gear.EMBER_SET.getLast(), "wind", "earth+dark"));
		RuneEffects.refresh(player);
		double faster = player.getAttributeValue(Attributes.MOVEMENT_SPEED), harder = player.getAttributeValue(Attributes.ARMOR);
		float ward = RuneEffects.ward(player, level.damageSources().mobAttack(husk)), void_ = RuneEffects.ward(player, level.damageSources().fellOutOfWorld());
		player.setItemSlot(EquipmentSlot.FEET, ItemStack.EMPTY);
		player.setItemSlot(EquipmentSlot.MAINHAND, with(Gear.EMBER_SET.getLast(), "wind"));
		RuneEffects.refresh(player);
		double off = player.getAttributeValue(Attributes.MOVEMENT_SPEED);

		// Jurus katalis: damagenya bagian dari pukulannya, tidak dikali lagi dan tidak memicu dirinya
		player.setItemSlot(EquipmentSlot.MAINHAND, with(Gear.EMBER_GREATSWORD, "dark/mineadd:hound_fang"));
		RuneEffects.refresh(player);
		float before = husk.getHealth();
		RuneEffects.burst(player, husk, Atom.FIRE, 20);
		float burst = before - husk.getHealth();
		husk.discard();
		player.discard();
		helper.assertTrue(strong > bare * 1.2f && strong < bare * 1.4f && healed > 0 && slow && push > 0, "tanpa " + bare + ", dengan rune " + strong + ", pulih " + healed + ", lambat " + slow + ", dorong " + push);
		helper.assertTrue(capped <= bare * 1.81f && capped > bare * 1.7f && !fourth, "tanpa " + bare + ", berlebihan " + capped + ", rune keempat jalan " + fourth);
		helper.assertTrue(faster > speed * 1.04 && harder > armor + 0.9 && ward < 1 && void_ == 1 && Math.abs(off - speed) < 1e-6, "lari " + speed + " " + faster + " " + off + ", zirah " + armor + " " + harder + ", tahan " + ward);
		helper.assertTrue(Math.abs(burst - 10) < 0.01f, "ledakan katalis " + burst);
		helper.succeed();
	}

	/** Alat: bijih meleleh dan bertambah, tapi blok yang bisa ditaruh lagi tidak pernah berlipat. */
	@GameTest
	public void toolRunesMine(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		BlockPos pos = helper.absolutePos(AT);
		ItemStack pick = new ItemStack(Metals.PICKAXES.get(Metal.MYTHRIL));
		pick.set(Runes.SET, List.of(carved("fire", 3), carved("light+light+light+light", 5)));
		player.setItemSlot(EquipmentSlot.MAINHAND, pick);
		RuneEffects.refresh(player);
		int coal = 0;
		for (int i = 0; i < 200; i++) {
			coal += Block.getDrops(Blocks.COAL_ORE.defaultBlockState(), level, pos, null, player, pick).stream().mapToInt(ItemStack::getCount).sum();
		}
		List<ItemStack> stone = Block.getDrops(Blocks.COBBLESTONE.defaultBlockState(), level, pos, null, player, pick), dirt = new ArrayList<>();
		for (int i = 0; i < 50; i++) {
			dirt.addAll(Block.getDrops(Blocks.OAK_LOG.defaultBlockState(), level, pos, null, player, pick));
		}
		player.discard();
		helper.assertTrue(coal > 230 && coal < 330, "200 bijih memberi " + coal);
		helper.assertTrue(stone.size() == 1 && stone.getFirst().is(Items.STONE), "batu tidak meleleh: " + stone);
		helper.assertTrue(dirt.stream().mapToInt(ItemStack::getCount).sum() == 50, "kayu berlipat: " + dirt.size());
		helper.succeed();
	}
}
