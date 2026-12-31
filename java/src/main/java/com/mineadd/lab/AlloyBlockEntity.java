package com.mineadd.lab;

import net.minecraft.core.UUIDUtil;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import com.mineadd.lab.LabBook.Outcome;
import com.mineadd.registry.ModParticles.Element;
import com.mineadd.registry.ModSounds;
import com.mineadd.showcase.Fx;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Tungku Paduan Arkana. Satu leburan: panaskan sampai suhu resepnya, lalu campurannya matang sambil menaikkan tekanan dan polusi.
 * Keduanya di atas SAFE menurunkan kestabilan, dan kestabilan di akhir menentukan hasilnya. Selama bahannya cukup, leburan berikutnya mulai sendiri.
 */
public class AlloyBlockEntity extends BaseContainerBlockEntity implements WorldlyContainer {
	public static final int INPUTS = 18, OUTPUTS = 6, FUEL = INPUTS, COOL = FUEL + 1, FILTER = FUEL + 2, VALVE = FUEL + 3, SLAG = FUEL + 4, OUT = FUEL + 5, SIZE = OUT + OUTPUTS;
	/** Angka yang dikirim ke layar. RECIPE: resep yang sedang dilebur atau yang cocok dengan bahannya, nomor urut + 1. CLOSE: kedekatan campuran. */
	public static final int D_TEMP = 0, D_PRESSURE = 1, D_STABLE = 2, D_ENERGY = 3, D_POLLUTION = 4, D_PROGRESS = 5, D_RECIPE = 6, D_RUNNING = 7, D_CLOSE = 8, D_NOTE = 9, DATA = 10;
	static final int ROOM = 20, SAFE = 50, GOOD = 60, BREAKS = 30;
	private static final int HEAT_UP = 12, COOL_DOWN = 3;

	final ContainerData data = new SimpleContainerData(DATA);
	private NonNullList<ItemStack> items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
	/** Bahan yang sudah masuk tungku. Kembali kalau dibatalkan atau bloknya hancur. */
	private final List<ItemStack> melt = new ArrayList<>();
	private Identifier running;
	private UUID owner;
	private Outcome logged;
	private int fire, fireFull, heat, temp = ROOM, progress;
	private float pressure, pollution;
	private boolean stale = true;

	public AlloyBlockEntity(BlockPos pos, BlockState state) {
		super(Lab.ALLOY_ENTITY, pos, state);
	}

	static boolean accepts(int slot, ItemStack stack) {
		return switch (slot) {
			case FUEL -> Support.fuel(stack) != null;
			case COOL -> Support.cooling(stack) > 0;
			case FILTER -> Support.filter(stack) > 0;
			case VALVE -> stack.is(Lab.VALVE);
			default -> slot < INPUTS;
		};
	}

	private void note(Note note) {
		data.set(D_NOTE, note.ordinal());
	}

	int stability() {
		return Math.clamp(Math.round(100 - Math.max(0, pressure - SAFE) * 1.2f - Math.max(0, pollution - SAFE) * 0.8f), 0, 100);
	}

	private RecipeHolder<AlloyRecipe> byId(Identifier id) {
		return LabRecipe.sorted(level, AlloyRecipe.TYPE).stream().filter(r -> r.id().identifier().equals(id)).findFirst().orElse(null);
	}

	void tick() {
		RecipeHolder<AlloyRecipe> holder = running == null ? null : byId(running);
		if (running != null && holder == null) { // resepnya sudah tidak ada: bahannya dikembalikan
			stop(1);
		}
		boolean busy = holder != null;
		if (busy) {
			run(holder);
		} else {
			pressure = Math.max(0, pressure - 0.1f);
			pollution = Math.max(0, pollution - 0.05f);
		}
		if (fire > 0) {
			fire--;
		}
		int target = fire > 0 ? heat : ROOM;
		temp = temp < target ? Math.min(target, temp + HEAT_UP) : Math.max(target, temp - COOL_DOWN);
		relief();
		boolean lit = fire > 0;
		if (getBlockState().getValue(AlloyBlock.LIT) != lit) {
			level.setBlockAndUpdate(worldPosition, getBlockState().setValue(AlloyBlock.LIT, lit));
		}
		if (stale) {
			refresh();
		}
		data.set(D_TEMP, temp);
		data.set(D_PRESSURE, Math.round(Math.min(100, pressure)));
		data.set(D_POLLUTION, Math.round(Math.min(100, pollution)));
		data.set(D_STABLE, stability());
		data.set(D_ENERGY, fireFull == 0 ? 0 : fire * 100 / fireFull);
		if (busy || lit) {
			super.setChanged();
		}
	}

	private void run(RecipeHolder<AlloyRecipe> holder) {
		AlloyRecipe recipe = holder.value();
		if (fire == 0 && !light(recipe.heat())) {
			return;
		}
		if (temp < recipe.heat()) {
			if (heat < recipe.heat()) { // sisa api yang kurang panas dari resep sebelumnya
				fire = 0;
			}
			note(Note.HEATING);
			return;
		}
		note(Note.RUNNING);
		pressure += (float) recipe.pressure() / recipe.time() * (items.get(VALVE).isEmpty() ? 1 : 0.5f);
		pollution += (float) recipe.pollution() / recipe.time();
		progress++;
		data.set(D_PROGRESS, progress * 100 / recipe.time());
		if (stability() < BREAKS) {
			meltdown(holder);
		} else if (progress >= recipe.time()) {
			finish(holder);
		}
	}

	/** Bahan bakar yang kurang panas tidak dibakar sia-sia. */
	private boolean light(int needed) {
		ItemStack stack = items.get(FUEL);
		Support.Fuel fuel = Support.fuel(stack);
		if (fuel == null || fuel.heat() < needed) {
			note(fuel == null ? Note.NO_FUEL : Note.COLD);
			return false;
		}
		fire = fireFull = fuel.ticks();
		heat = fuel.heat();
		use(FUEL);
		return true;
	}

	/** Pakai satu benda; ember kembali kosong. */
	private void use(int slot) {
		ItemStack stack = items.get(slot);
		ItemStackTemplate rest = stack.getItem().getCraftingRemainder();
		stack.shrink(1);
		if (rest != null) {
			if (stack.isEmpty()) {
				items.set(slot, rest.create());
			} else {
				drop(rest.create());
			}
		}
		super.setChanged();
	}

	/** Pendingin dan penyaring bekerja sendiri begitu ukurannya melewati batas aman. */
	private void relief() {
		if (pressure >= SAFE && Support.cooling(items.get(COOL)) > 0) {
			pressure = Math.max(0, pressure - Support.cooling(items.get(COOL)));
			use(COOL);
		}
		if (pollution >= SAFE && Support.filter(items.get(FILTER)) > 0) {
			pollution = Math.max(0, pollution - Support.filter(items.get(FILTER)));
			use(FILTER);
		}
	}

	private void finish(RecipeHolder<AlloyRecipe> holder) {
		boolean clean = stability() >= GOOD;
		ItemStack made = holder.value().result().copy();
		made.setCount(clean ? made.getCount() : Math.max(1, made.getCount() / 2));
		melt.clear();
		running = null;
		store(OUT, OUTPUTS, made);
		store(SLAG, 1, new ItemStack(Lab.SLAG, clean ? 1 : 3));
		log(holder, clean ? Outcome.SUCCESS : Outcome.UNSTABLE);
		Vec3 at = Vec3.atBottomCenterOf(worldPosition).add(0, 1.4, 0);
		Fx.hit((ServerLevel) level, at, holder.value().element(), clean ? 1 : 0.6);
		Fx.sound((ServerLevel) level, at, clean ? ModSounds.READY : ModSounds.hit(Element.STONE), 0.8f, clean ? 1.1f : 0.7f);
		if (holder.value().closeness(items.subList(0, INPUTS)) == 100 && fits(holder.value())) {
			begin(holder);
		} else {
			data.set(D_RUNNING, 0);
			data.set(D_PROGRESS, 0);
			note(clean ? Note.SUCCESS : Note.UNSTABLE);
		}
		stale = true;
		super.setChanged();
	}

	private void meltdown(RecipeHolder<AlloyRecipe> holder) {
		stop(0.5f);
		store(SLAG, 1, new ItemStack(Lab.SLAG, 4));
		pressure = pollution = 30;
		fire = 0;
		log(holder, Outcome.MELTDOWN);
		note(Note.MELTDOWN);
		Vec3 at = Vec3.atBottomCenterOf(worldPosition).add(0, 1.2, 0);
		Fx.hit((ServerLevel) level, at, Element.FIRE, 2);
		Fx.sound((ServerLevel) level, at, ModSounds.blast(Element.FIRE), 1, 0.8f);
		Fx.shake((ServerLevel) level, at, 8, 0.4f, 10);
	}

	/** Hanya satu catatan untuk leburan beruntun yang hasilnya sama. */
	private void log(RecipeHolder<AlloyRecipe> holder, Outcome outcome) {
		if (outcome != logged && owner != null && level.getServer().getPlayerList().getPlayer(owner) instanceof ServerPlayer player) {
			AlloyRecipe recipe = holder.value();
			LabBook.write(player, holder, outcome, outcome == Outcome.MELTDOWN ? Optional.empty() : Optional.of(recipe.result().getItem()),
					recipe.parts().stream().limit(4).map(p -> p.ingredient().items().findFirst().orElseThrow().value()).toList(), stability());
		}
		logged = outcome;
	}

	/** Tombol utama: mulai, atau hentikan dan ambil lagi bahannya. */
	void toggle(ServerPlayer player) {
		if (running != null) {
			stop(1);
			note(Note.NONE);
			return;
		}
		refresh();
		List<ItemStack> inputs = items.subList(0, INPUTS);
		if (inputs.stream().allMatch(ItemStack::isEmpty)) {
			note(Note.EMPTY);
			return;
		}
		int number = data.get(D_RECIPE);
		if (number == 0) {
			LabBook.write(player, null, Outcome.UNKNOWN, Optional.empty(), inputs.stream().filter(s -> !s.isEmpty()).map(ItemStack::getItem).distinct().limit(4).toList(), data.get(D_CLOSE));
			note(Note.UNKNOWN);
			return;
		}
		RecipeHolder<AlloyRecipe> holder = LabRecipe.sorted(level, AlloyRecipe.TYPE).get(number - 1);
		if (!fits(holder.value())) {
			note(Note.FULL);
			return;
		}
		owner = player.getUUID();
		logged = null;
		begin(holder);
	}

	private void begin(RecipeHolder<AlloyRecipe> holder) {
		for (LabRecipe.Part part : holder.value().parts()) {
			int left = part.count();
			for (int i = 0; i < INPUTS && left > 0; i++) {
				if (part.ingredient().test(items.get(i))) {
					ItemStack taken = items.get(i).split(left);
					left -= taken.getCount();
					melt.add(taken);
				}
			}
		}
		running = holder.id().identifier();
		progress = 0;
		data.set(D_PROGRESS, 0);
		data.set(D_RUNNING, 1);
		note(Note.HEATING);
		stale = true;
		super.setChanged();
	}

	private void stop(float share) {
		giveBack(share);
		running = null;
		progress = 0;
		data.set(D_RUNNING, 0);
		data.set(D_PROGRESS, 0);
		stale = true;
		super.setChanged();
	}

	/** Kembalikan isi tungku ke kotak bahan, yang tidak muat jatuh di atasnya. share kurang dari 1: sebagian hilang, dibulatkan untung pemain. */
	void giveBack(float share) {
		for (ItemStack stack : melt) {
			stack.setCount((int) Math.ceil(stack.getCount() * share));
			store(0, INPUTS, stack);
		}
		melt.clear();
	}

	private boolean fits(AlloyRecipe recipe) {
		int room = 0;
		for (int i = OUT; i < OUT + OUTPUTS; i++) {
			ItemStack now = items.get(i);
			room += now.isEmpty() ? recipe.result().getMaxStackSize() : ItemStack.isSameItemSameComponents(now, recipe.result()) ? now.getMaxStackSize() - now.getCount() : 0;
		}
		return room >= recipe.result().getCount();
	}

	private void store(int from, int count, ItemStack stack) {
		for (int pass = 0; pass < 2; pass++) {
			for (int i = from; i < from + count && !stack.isEmpty(); i++) {
				ItemStack now = items.get(i);
				if (pass == 0 && !now.isEmpty() && ItemStack.isSameItemSameComponents(now, stack)) {
					int moved = Math.min(stack.getCount(), now.getMaxStackSize() - now.getCount());
					now.grow(moved);
					stack.shrink(moved);
				} else if (pass == 1 && now.isEmpty()) {
					items.set(i, stack.copyAndClear());
				}
			}
		}
		if (!stack.isEmpty() && from != SLAG) { // terak yang tidak muat dibuang saja
			drop(stack);
		}
	}

	private void drop(ItemStack stack) {
		Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY() + 1.3, worldPosition.getZ(), stack);
	}

	private void refresh() {
		stale = false;
		List<RecipeHolder<AlloyRecipe>> all = LabRecipe.sorted(level, AlloyRecipe.TYPE);
		int best = 0, number = 0;
		for (int i = 0; i < all.size(); i++) {
			int close = all.get(i).value().closeness(items.subList(0, INPUTS));
			best = Math.max(best, close);
			if (running == null ? close == 100 : all.get(i).id().identifier().equals(running)) {
				number = i + 1;
			}
		}
		data.set(D_CLOSE, best);
		data.set(D_RECIPE, number);
	}

	@Override
	public void setChanged() {
		stale = true;
		if (running == null) {
			note(Note.NONE);
		}
		super.setChanged();
	}

	@Override
	public boolean canPlaceItem(int slot, ItemStack stack) {
		return accepts(slot, stack);
	}

	/** Corong: samping = bahan bakar, pendingin, penyaring; bawah = hasil dan terak. Kotak bahan diisi dengan tangan. */
	@Override
	public int[] getSlotsForFace(Direction side) {
		return side == Direction.DOWN ? java.util.stream.IntStream.range(SLAG, SIZE).toArray() : side == Direction.UP ? new int[0] : new int[] {FUEL, COOL, FILTER};
	}

	@Override
	public boolean canPlaceItemThroughFace(int slot, ItemStack stack, Direction side) {
		return side != Direction.DOWN && canPlaceItem(slot, stack);
	}

	@Override
	public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
		return side == Direction.DOWN;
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
	}

	@Override
	protected Component getDefaultName() {
		return getBlockState().getBlock().getName();
	}

	@Override
	protected AbstractContainerMenu createMenu(int id, Inventory inventory) {
		return new AlloyMenu(id, inventory, this, data);
	}

	/** Setengah leburan dikembalikan bersama isi kotaknya. */
	@Override
	public void preRemoveSideEffects(BlockPos pos, BlockState state) {
		giveBack(1);
		super.preRemoveSideEffects(pos, state);
	}

	@Override
	protected void saveAdditional(ValueOutput tag) {
		super.saveAdditional(tag);
		ContainerHelper.saveAllItems(tag, items);
		tag.store("melt", ItemStack.CODEC.listOf(), melt.stream().filter(s -> !s.isEmpty()).toList());
		if (running != null) {
			tag.putString("running", running.toString());
		}
		tag.storeNullable("owner", UUIDUtil.CODEC, owner);
		tag.putIntArray("fire", new int[] {fire, fireFull, heat, temp, progress});
		tag.putFloat("pressure", pressure);
		tag.putFloat("pollution", pollution);
	}

	@Override
	protected void loadAdditional(ValueInput tag) {
		super.loadAdditional(tag);
		items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
		ContainerHelper.loadAllItems(tag, items);
		melt.clear();
		tag.listOrEmpty("melt", ItemStack.CODEC).forEach(melt::add);
		running = tag.getString("running").map(Identifier::tryParse).orElse(null);
		owner = tag.read("owner", UUIDUtil.CODEC).orElse(null);
		int[] saved = tag.getIntArray("fire").orElse(new int[0]);
		if (saved.length == 5) {
			fire = saved[0];
			fireFull = saved[1];
			heat = saved[2];
			temp = saved[3];
			progress = saved[4];
		}
		pressure = tag.getFloatOr("pressure", 0);
		pollution = tag.getFloatOr("pollution", 0);
		data.set(D_RUNNING, running == null ? 0 : 1);
		stale = true;
	}
}
