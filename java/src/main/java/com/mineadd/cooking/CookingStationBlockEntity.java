package com.mineadd.cooking;

import com.mineadd.showcase.Fx;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Stasiun masak: grid 3x3, satu slot per alat, bahan bakar, dan hasil.
 * Api bergoyang sendiri di sekitar tingkat yang dipilih. Makin lama jarumnya di Perfect Zone, makin bagus mutu masakannya.
 */
public class CookingStationBlockEntity extends BaseContainerBlockEntity implements WorldlyContainer {
	public static final int GRID = 9, TOOLS = GRID, FUEL = TOOLS + Tool.values().length, OUT = FUEL + 1, SIZE = OUT + 1;
	public static final int LEVELS = 8;
	/** Satu tingkat = STEP derajat. Zona sempurna selebar ZONE ke kiri dan kanan; goyangan api paling jauh Upgrade.gust, jadi selalu ada tingkat yang mengembalikan jarumnya. */
	public static final int STEP = 100, ZONE = 55;
	private static final int SPEED = 4, COLD = 150, HOT = 120, MAGIC_TIME = 2400;
	/** Bagian waktu di Perfect Zone untuk tiap mutu. */
	static final float PERFECT_AT = 0.75f, TASTY_AT = 0.4f;
	/** Angka yang dikirim ke layar, menurut urutan di ContainerData. */
	static final int FIRE = 0, FIRE_FULL = 1, HEAT = 2, KNOB = 3, PROGRESS = 4, COOKING = 5, GOOD = 6, TOTAL = 7, LEVEL = 8, DATA = 9;
	/** Level disimpan sendiri, sisanya sebagai satu deret. */
	private static final int SAVED = LEVEL;

	private NonNullList<ItemStack> items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
	private final ContainerData data = new SimpleContainerData(DATA);
	private int hot, gust, gustLeft;
	/** changed: rencana harus dihitung lagi. unseen: tick belum memeriksa perubahan isinya. */
	private boolean magic, changed = true, unseen = true;
	/** started: rencana yang sedang dimasak. */
	private Plan plan, started;

	public CookingStationBlockEntity(BlockPos pos, BlockState state) {
		super(Kitchen.STATION_ENTITY, pos, state);
		data.set(KNOB, 3);
		data.set(LEVEL, 1);
	}

	private int get(int i) {
		return data.get(i);
	}

	private void add(int i, int amount) {
		data.set(i, data.get(i) + amount);
	}

	static int fuel(ItemStack stack) {
		return stack.is(Kitchen.MAGIC_FUEL) ? MAGIC_TIME : Math.min(Short.MAX_VALUE, AbstractFurnaceBlockEntity.getFuel().getOrDefault(stack.getItem(), 0));
	}

	/** Memasang semua alat dan bahan bakar yang belum ada, untuk stasiun yang sudah tersedia di dunia (ruang harta, desa). */
	public void furnish() {
		for (int i = 0; i < Tool.values().length; i++) {
			if (items.get(TOOLS + i).isEmpty()) {
				setItem(TOOLS + i, new ItemStack(Kitchen.tools().get(i)));
			}
		}
		if (items.get(FUEL).isEmpty()) {
			setItem(FUEL, new ItemStack(Items.COAL, 16));
		}
	}

	public Plan plan() {
		if (changed) {
			plan = Plan.of(level, items.subList(0, GRID), Upgrade.batch(level()), tool -> !items.get(TOOLS + tool.ordinal()).isEmpty());
			changed = false;
		}
		return plan;
	}

	public int level() {
		return get(LEVEL);
	}

	void setRank(int to) {
		data.set(LEVEL, Math.clamp(to, 1, Upgrade.MAX));
		setChanged();
	}

	/** Naik satu level dengan bahan dari tas pemain. */
	boolean upgrade(Player player) {
		if (level() >= Upgrade.MAX || !Upgrade.pay(player, level() + 1)) {
			return false;
		}
		setRank(level() + 1);
		Vec3 at = Vec3.atCenterOf(worldPosition).add(0, 0.8, 0);
		Fx.burst((ServerLevel) level, at, ParticleTypes.WAX_ON, 24, 0.5, 0.3);
		sound(SoundEvents.SMITHING_TABLE_USE, 0.9f, 1);
		sound(SoundEvents.PLAYER_LEVELUP, 0.6f, 0.8f + level() * 0.06f);
		return true;
	}

	void setKnob(int knob) {
		data.set(KNOB, Math.clamp(knob, 1, LEVELS));
		super.setChanged();
	}

	public boolean cooking() {
		return get(COOKING) != 0;
	}

	/** Tombol MASAK: mulai, atau berhenti tanpa kehilangan bahan. */
	void toggle() {
		if (cooking()) {
			stop();
		} else if (plan() != null && plan.ready() && items.get(OUT).isEmpty() && (get(FIRE) > 0 || fuel(items.get(FUEL)) > 0)) {
			stop();
			data.set(COOKING, 1);
			started = plan;
			sound(SoundEvents.FLINTANDSTEEL_USE, 0.7f, 1);
		}
	}

	private void stop() {
		for (int i : new int[] {COOKING, PROGRESS, GOOD, TOTAL}) {
			data.set(i, 0);
		}
		hot = 0;
		super.setChanged();
	}

	void tick() {
		if (unseen) {
			unseen = false;
			Plan now = plan();
			// started kosong hanya sesudah dunia dimuat lagi: masakannya diteruskan
			if (cooking() && (now == null || !now.ready() || started != null && !started.same(now))) {
				stop(); // bahan atau alatnya diganti di tengah jalan
			}
			started = now;
			showTools();
		}
		boolean burning = get(FIRE) > 0;
		if (burning) {
			add(FIRE, -1);
		}
		if (cooking() && get(FIRE) == 0 && !light() && get(HEAT) == 0) {
			stop();
		}
		boolean lit = get(FIRE) > 0;
		if (lit && --gustLeft <= 0) {
			gustLeft = 30 + level.getRandom().nextInt(30);
			gust = magic ? 0 : level.getRandom().nextIntBetweenInclusive(-Upgrade.gust(level()), Upgrade.gust(level()));
		}
		int goal = lit ? get(KNOB) * STEP + gust : 0;
		data.set(HEAT, get(HEAT) + Math.clamp(goal - get(HEAT), -SPEED, SPEED));
		if (cooking()) {
			cook();
		}
		if (lit != getBlockState().getValue(CookingStationBlock.LIT)) {
			level.setBlockAndUpdate(worldPosition, getBlockState().setValue(CookingStationBlock.LIT, lit));
		}
		if (burning || lit || get(HEAT) > 0) {
			super.setChanged();
		}
	}

	private void cook() {
		Plan now = plan();
		int off = get(HEAT) - now.heat() * STEP;
		if (off < -COLD) {
			return; // belum cukup panas: menunggu, tidak mengurangi mutu
		}
		add(TOTAL, 1);
		add(GOOD, Math.abs(off) <= Upgrade.zone(level()) ? 1 : 0);
		hot += off > HOT ? 1 : 0;
		add(PROGRESS, off >= -Upgrade.zone(level()) || get(TOTAL) % 2 == 0 ? 1 : 0); // api kecil: matang dua kali lebih lama
		if (get(TOTAL) % 24 == 0) {
			sound(SoundEvents.CAMPFIRE_CRACKLE, 0.8f, 1.1f);
		}
		if (get(PROGRESS) >= Upgrade.time(level(), now.time())) {
			finish(now);
		}
	}

	static int quality(int good, int hot, int total) {
		float share = (float) good / total;
		return hot * 2 > total ? Quality.BURNT : share >= PERFECT_AT ? Quality.PERFECT : share >= TASTY_AT ? Quality.TASTY : Quality.PLAIN;
	}

	private void finish(Plan done) {
		int quality = quality(get(GOOD), Upgrade.neverBurns(level()) ? 0 : hot, get(TOTAL));
		ItemStack dish = quality == Quality.BURNT ? new ItemStack(Kitchen.BURNT_DISH, done.portions()) : Quality.apply(done.dish().copyWithCount(done.dish().getCount() * done.portions()), quality, Upgrade.stretch(level()));
		stop();
		for (int i = 0; i < GRID; i++) {
			ItemStack part = items.get(i);
			if (part.isEmpty()) {
				continue;
			}
			var rest = part.getItem().getCraftingRemainingItem();
			part.shrink(done.portions());
			if (rest != null) { // botol madu dan ember kembali kosong
				ItemStack left = new ItemStack(rest, done.portions());
				if (part.isEmpty()) {
					items.set(i, left);
				} else {
					Containers.dropItemStack(level, worldPosition.getX() + 0.5, worldPosition.getY() + 1.1, worldPosition.getZ() + 0.5, left);
				}
			}
		}
		setItem(OUT, dish);
		Vec3 at = Vec3.atCenterOf(worldPosition).add(0, 0.8, 0);
		Fx.burst((ServerLevel) level, at, quality == Quality.BURNT ? ParticleTypes.LARGE_SMOKE : ParticleTypes.WHITE_SMOKE, 12, 0.25, 0.04);
		if (quality == Quality.PERFECT) {
			Fx.burst((ServerLevel) level, at, ParticleTypes.WAX_ON, 14, 0.4, 0.2);
			sound(SoundEvents.PLAYER_LEVELUP, 0.5f, 1.6f);
		}
		sound(quality == Quality.BURNT ? SoundEvents.FIRE_EXTINGUISH : SoundEvents.NOTE_BLOCK_BELL.value(), 0.8f, 0.9f + quality * 0.15f);
	}

	private boolean light() {
		ItemStack stack = items.get(FUEL);
		int time = fuel(stack);
		if (time == 0) {
			return false;
		}
		magic = stack.is(Kitchen.MAGIC_FUEL);
		gustLeft = 0;
		data.set(FIRE, time);
		data.set(FIRE_FULL, time);
		var rest = stack.getItem().getCraftingRemainingItem();
		stack.shrink(1);
		if (stack.isEmpty() && rest != null) {
			items.set(FUEL, new ItemStack(rest));
		}
		return true;
	}

	private void showTools() {
		BlockState state = getBlockState();
		for (Tool tool : Tool.values()) {
			state = state.setValue(tool.placed, !items.get(TOOLS + tool.ordinal()).isEmpty());
		}
		state = state.setValue(CookingStationBlock.LOOK, Upgrade.look(level()));
		if (state != getBlockState()) {
			level.setBlockAndUpdate(worldPosition, state);
		}
	}

	private void sound(SoundEvent sound, float volume, float pitch) {
		level.playSound(null, worldPosition, sound, SoundSource.BLOCKS, volume, pitch);
	}

	/** Dipanggil tiap isi slot berubah: rencana masaknya dihitung lagi. */
	@Override
	public void setChanged() {
		changed = unseen = true;
		super.setChanged();
	}

	@Override
	public boolean canPlaceItem(int slot, ItemStack stack) {
		return accepts(level, slot, stack);
	}

	static boolean accepts(Level level, int slot, ItemStack stack) {
		if (slot < GRID) {
			return FoodTag.any(stack) || level.getRecipeManager().getAllRecipesFor(StationRecipe.TYPE).stream().anyMatch(r -> r.value().parts().stream().anyMatch(i -> i.test(stack)));
		}
		return slot < FUEL ? stack.is(Tool.values()[slot - TOOLS].tag) : slot == FUEL && fuel(stack) > 0;
	}

	/** Corong hanya mengisi bahan bakar dari samping dan mengambil hasil dari bawah; isi grid diatur pemain. */
	@Override
	public int[] getSlotsForFace(Direction side) {
		return side == Direction.UP ? new int[0] : side == Direction.DOWN ? new int[] {OUT} : new int[] {FUEL};
	}

	@Override
	public boolean canPlaceItemThroughFace(int slot, ItemStack stack, Direction side) {
		return slot == FUEL && canPlaceItem(slot, stack);
	}

	@Override
	public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
		return slot == OUT;
	}

	@Override
	public int getContainerSize() {
		return SIZE;
	}

	@Override
	protected NonNullList<ItemStack> getItems() {
		return items;
	}

	@Override
	protected void setItems(NonNullList<ItemStack> items) {
		this.items = items;
		changed = unseen = true;
	}

	@Override
	public void clearContent() {
		super.clearContent();
		setChanged();
	}

	public List<ItemStack> grid() {
		return items.subList(0, GRID);
	}

	@Override
	protected Component getDefaultName() {
		return Component.translatable("block.mineadd.cooking_station");
	}

	@Override
	protected AbstractContainerMenu createMenu(int id, Inventory inventory) {
		return new CookingStationMenu(id, inventory, this, data);
	}

	@Override
	protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
		super.saveAdditional(tag, registries);
		ContainerHelper.saveAllItems(tag, items, registries);
		tag.putInt("level", level());
		int[] saved = new int[SAVED + 2];
		for (int i = 0; i < SAVED; i++) {
			saved[i] = get(i);
		}
		saved[SAVED] = hot;
		saved[SAVED + 1] = magic ? 1 : 0;
		tag.putIntArray("stove", saved);
	}

	@Override
	protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
		super.loadAdditional(tag, registries);
		items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
		ContainerHelper.loadAllItems(tag, items, registries);
		data.set(LEVEL, Math.clamp(tag.getIntOr("level", 0), 1, Upgrade.MAX)); // stasiun lama tanpa level = 1
		int[] saved = tag.getIntArray("stove").orElse(new int[0]).orElse(new int[0]);
		if (saved.length == SAVED + 2) {
			for (int i = 0; i < SAVED; i++) {
				data.set(i, saved[i]);
			}
			hot = saved[SAVED];
			magic = saved[SAVED + 1] != 0;
		}
		changed = unseen = true;
	}

	/** Level pindah ke item saat bloknya dibongkar (loot_table/blocks/cooking_station) dan kembali saat dipasang. */
	@Override
	protected void collectImplicitComponents(DataComponentMap.Builder builder) {
		super.collectImplicitComponents(builder);
		if (level() > 1) {
			builder.set(Upgrade.COMPONENT, level());
		}
	}

	@Override
	protected void applyImplicitComponents(DataComponentInput input) {
		super.applyImplicitComponents(input);
		setRank(input.getOrDefault(Upgrade.COMPONENT, 1));
	}

	@Override
	public void removeComponentsFromTag(CompoundTag tag) {
		super.removeComponentsFromTag(tag);
		tag.remove("level");
	}
}
