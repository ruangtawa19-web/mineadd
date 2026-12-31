package com.mineadd.cooking;

import com.mineadd.registry.Recipes;
import net.minecraft.world.item.ItemStackTemplate;
import com.mineadd.registry.Fuels;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import com.mineadd.showcase.Fx;
import com.mineadd.furnace.Heat;
import java.util.Arrays;
import java.util.Objects;
import net.minecraft.core.HolderGetter;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.Block;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.particles.ParticleTypes;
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
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Stasiun masak: empat bahan, satu slot per alat, bahan bakar, dan hasil. Alat yang dipilih menentukan cara masaknya.
 * Apinya memanas pelan sampai suhu bahan bakarnya. Kurang panas = menunggu; terlalu panas, atau hasilnya dibiarkan di atas api = gosong.
 */
public class CookingStationBlockEntity extends BaseContainerBlockEntity implements WorldlyContainer {
	public static final int GRID = Dish.MOST, TOOLS = GRID, FUEL = TOOLS + Tool.values().length, OUT = FUEL + 1, SIZE = OUT + 1;
	/** Angka yang dikirim ke layar, menurut urutan di ContainerData. STATE = nomor urut State. */
	static final int FIRE = 0, FIRE_FULL = 1, HEAT = 2, TOP = 3, PROGRESS = 4, COOKING = 5, METHOD = 6, LEVEL = 7, BURN = 8, STATE = 9, DATA = 10;
	/** Kemajuan penuh, dalam persen. */
	static final int DONE = 100;
	private static final int MAGIC_TIME = 2400;
	/** Susunan slot sebelum Uji Coba 7: grid 3x3, enam alat, bahan bakar, hasil. */
	private static final int OLD_GRID = 9, OLD_TOOLS = 6, OLD_SIZE = OLD_GRID + OLD_TOOLS + 2;

	/** Yang ditulis di layar. */
	public enum State {
		IDLE, NO_FUEL,
		/** Bahan bakar ini tidak akan pernah cukup panas untuk alatnya, jadi tidak dibakar. */
		WEAK_FUEL,
		HEATING, WORKING,
		/** Hitungan gosong berjalan. */
		BURNING
	}

	private NonNullList<ItemStack> items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
	private final ContainerData data = new SimpleContainerData(DATA);
	/** Isi stasiun lama yang tidak muat lagi, dijatuhkan begitu bloknya berjalan. */
	private List<ItemStack> spill = List.of();
	private float heat = Heat.ROOM, progress;
	private int fuelHeat, burn;
	/** on = apinya menyala; dimatikan pemain = sisa bahan bakarnya disimpan. fromFire = hasilnya masih bisa hangus. */
	private boolean on, fromFire;
	/** changed: rencana harus dihitung lagi. unseen: tick belum memeriksa perubahan isinya. */
	private boolean changed = true, unseen = true;
	/** started: rencana yang sedang dimasak. */
	private Plan plan, started;
	/** Alat yang terpasang saat terakhir diperiksa; null = belum pernah. */
	private Set<Tool> known;

	/** Pemain yang layarnya terbuka; gerakan memasaknya dimainkan di semua client. */
	private Player viewer;
	/** Yang terakhir dikirim ke client, supaya hanya perubahan yang dikirim. */
	private int shown;
	/** Hanya di client: kemajuan per tick, nomor pemain yang memasak, dan kapan kabarnya sampai. */
	private float rate;
	private int cook;
	private long heard;

	public CookingStationBlockEntity(BlockPos pos, BlockState state) {
		super(Kitchen.STATION_ENTITY, pos, state);
		data.set(LEVEL, 1);
		data.set(HEAT, Heat.ROOM);
	}

	private int get(int i) {
		return data.get(i);
	}

	static int fuel(ItemStack stack) {
		return stack.is(Kitchen.MAGIC_FUEL) ? MAGIC_TIME : Math.min(Short.MAX_VALUE, Fuels.ticks(stack));
	}

	private boolean has(Tool tool) {
		return !items.get(TOOLS + tool.ordinal()).isEmpty();
	}

	/** Memasang semua alat dan bahan bakar yang belum ada, untuk stasiun yang sudah tersedia di dunia (ruang harta, desa). */
	public void furnish() {
		for (Tool tool : Tool.values()) {
			if (!has(tool)) {
				setItem(TOOLS + tool.ordinal(), new ItemStack(Kitchen.tools().get(tool.ordinal())));
			}
		}
		if (items.get(FUEL).isEmpty()) {
			setItem(FUEL, new ItemStack(Items.COAL, 16));
		}
	}

	public Plan plan() {
		if (changed) {
			plan = Plan.of(level, items.subList(0, GRID), method(), Upgrade.batch(level()), this::has);
			changed = false;
		}
		return plan;
	}

	public Method method() {
		return Method.values()[get(METHOD)];
	}

	void setMethod(Method method) {
		if (method != method()) {
			data.set(METHOD, method.ordinal());
			setChanged();
		}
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
		Fx.burst((ServerLevel) level, top(), ParticleTypes.WAX_ON, 24, 0.5, 0.3);
		sound(SoundEvents.SMITHING_TABLE_USE, 0.9f, 1);
		sound(SoundEvents.PLAYER_LEVELUP, 0.6f, 0.8f + level() * 0.06f);
		return true;
	}

	public boolean cooking() {
		return get(COOKING) != 0;
	}

	public int heat() {
		return Math.round(heat);
	}

	private boolean lit() {
		return on && get(FIRE) > 0;
	}

	/** Tombol utamanya: masak, berhenti tanpa kehilangan bahan, atau mematikan api yang masih menyala. */
	void toggle() {
		if (cooking()) {
			stop();
			on = false;
		} else if (plan() != null && plan.ready() && items.get(OUT).isEmpty()) {
			stop();
			data.set(COOKING, 1);
			started = plan;
			if (plan.method().hot()) {
				on = true;
				sound(SoundEvents.FLINTANDSTEEL_USE, 0.7f, 1);
			}
		} else {
			if (lit()) {
				sound(SoundEvents.FIRE_EXTINGUISH, 0.5f, 1.2f);
			}
			on = false;
		}
	}

	private void stop() {
		data.set(COOKING, 0);
		data.set(PROGRESS, 0);
		progress = 0;
		burn = 0;
		super.setChanged();
	}

	void tick() {
		spill.forEach(stack -> Containers.dropItemStack(level, worldPosition.getX() + 0.5, worldPosition.getY() + 1.1, worldPosition.getZ() + 0.5, stack));
		spill = List.of();
		if (unseen) {
			look();
		}
		boolean wasLit = lit(), busy = cooking() || on || heat > Heat.ROOM;
		Plan now = cooking() ? plan() : null;
		CookRules.Way way = now == null || !now.method().hot() ? null : CookRules.way(now.method());
		State state = State.IDLE;
		if (way != null && on && get(FIRE) == 0) {
			state = fuel(items.get(FUEL)) == 0 ? State.NO_FUEL : Heat.of(items.get(FUEL)) < way.min() ? State.WEAK_FUEL : State.HEATING;
			if (state == State.HEATING) {
				light();
			}
		} else if (way == null && get(FIRE) == 0) {
			on = false;
		}
		if (lit()) {
			data.set(FIRE, get(FIRE) - 1);
		}
		rate = 0;
		int top = wasLit || lit() ? fuelHeat : Heat.ROOM;
		heat = heat < top ? Math.min(top, heat + CookRules.rules().stove().rise() * Upgrade.rise(level())) : Math.max(top, heat - CookRules.rules().stove().fall());
		if (now != null) {
			state = cook(now, way, state);
		} else {
			state = linger(state);
		}
		data.set(HEAT, Math.round(heat));
		data.set(TOP, top);
		data.set(PROGRESS, Math.round(progress));
		data.set(BURN, burn);
		data.set(STATE, state.ordinal());
		if (lit() != getBlockState().getValue(CookingStationBlock.LIT)) {
			level.setBlockAndUpdate(worldPosition, getBlockState().setValue(CookingStationBlock.LIT, lit()));
		}
		if (busy) {
			super.setChanged();
		}
		show();
	}

	/** Mengabari client untuk animasinya: tiap ada yang berubah, dan tiap detik selama memasak. */
	private void show() {
		cook = viewer != null && viewer.containerMenu instanceof CookingStationMenu menu && menu.of(this) ? viewer.getId() : 0;
		int now = Objects.hash(get(STATE), get(COOKING), get(METHOD), cook);
		for (int i = 0; i < SIZE; i++) {
			now = i >= TOOLS && i <= FUEL ? now : 31 * now + ItemStack.hashItemAndComponents(items.get(i));
		}
		if (now != shown || cooking() && level.getGameTime() % 20 == 0) {
			shown = now;
			level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
		}
	}

	@Override
	public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
		CompoundTag tag = saveCustomOnly(registries);
		tag.putInt("state", get(STATE));
		tag.putFloat("rate", rate);
		tag.putInt("cook", cook);
		return tag;
	}

	@Override
	public Packet<ClientGamePacketListener> getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}

	/** Kemajuan yang halus untuk digambar, 0 sampai 1. */
	public float shownProgress(float partial) {
		if (heard < 0) {
			heard = level.getGameTime();
		}
		return Math.clamp((progress + rate * (level.getGameTime() - heard + partial)) / DONE, 0, 1);
	}

	/** Nomor entity pemain yang memasak di sini, 0 = tidak ada yang membuka layarnya. */
	public int cook() {
		return cook;
	}

	public State state() {
		return State.values()[get(STATE)];
	}

	public ItemStack result() {
		return items.get(OUT);
	}

	/** Isinya berubah: bahan atau alat yang diganti di tengah jalan menghentikan masakan, dan alat yang baru dipasang langsung dipilih. */
	private void look() {
		Set<Tool> tools = Arrays.stream(Tool.values()).filter(this::has).collect(Collectors.toSet());
		List<Method> can = Arrays.stream(Method.values()).filter(m -> tools.contains(m.tool)).toList();
		List<Method> fresh = known == null ? List.of() : can.stream().filter(m -> !known.contains(m.tool)).toList();
		if (!cooking() && fresh.size() == 1) {
			setMethod(fresh.getFirst());
		} else if (!cooking() && !can.isEmpty() && !can.contains(method())) {
			setMethod(can.getFirst());
		}
		unseen = false; // sesudah setMethod, yang menandainya lagi
		known = tools;
		Plan now = plan();
		// started kosong hanya sesudah dunia dimuat lagi: masakannya diteruskan
		if (cooking() && (now == null || !now.ready() || started != null && !started.same(now))) {
			stop();
		}
		started = now;
		if (items.get(OUT).isEmpty()) {
			fromFire = false;
			burn = cooking() ? burn : 0;
		}
		showTools();
	}

	/** Satu tick memasak. way null = pisau, tanpa api. */
	private State cook(Plan now, CookRules.Way way, State waiting) {
		float speed = 1;
		if (way != null) {
			if (heat > way.max() && !Upgrade.neverBurns(level())) {
				if (scorch(way.burn(), 1 + Math.round((heat - way.max()) / CookRules.rules().stove().scorch()))) {
					finish(now, true);
					return State.IDLE;
				}
			} else {
				burn = Math.max(0, burn - 1);
			}
			if (heat < way.min()) {
				return waiting == State.IDLE ? State.HEATING : waiting; // belum cukup panas: menunggu di tempat
			}
			speed = CookRules.speed(now.method(), heat);
		}
		rate = DONE * speed / Math.max(1, now.time(level()));
		progress += rate;
		if (level.getGameTime() % 24 == 0) {
			sound(way == null ? SoundEvents.PUMPKIN_CARVE : SoundEvents.CAMPFIRE_CRACKLE, 0.6f, 1.2f);
		}
		if (progress >= DONE) {
			finish(now, false);
			return State.IDLE;
		}
		return burn > 0 ? State.BURNING : State.WORKING;
	}

	/** Hasil matang yang dibiarkan di atas api. */
	private State linger(State state) {
		ItemStack out = items.get(OUT);
		if (!fromFire || out.isEmpty() || !lit() || Upgrade.neverBurns(level())) {
			burn = Math.max(0, burn - 1);
			return state;
		}
		if (scorch(CookRules.way(method()).burn(), 1)) {
			setItem(OUT, new ItemStack(Kitchen.BURNT_DISH, out.getCount()));
			charred();
			return State.IDLE;
		}
		return State.BURNING;
	}

	/** Mendesis dan berasap makin tebal sampai hangus. @return true kalau hitungannya habis */
	private boolean scorch(int limit, int step) {
		if (level.getGameTime() % 20 == 0) {
			sound(SoundEvents.FIRE_EXTINGUISH, 0.25f + 0.4f * burn / limit, 1.6f);
			Fx.burst((ServerLevel) level, top(), ParticleTypes.LARGE_SMOKE, 2 + 8 * burn / limit, 0.2, 0.02);
		}
		burn += step;
		return burn >= limit;
	}

	private void charred() {
		fromFire = false;
		burn = 0;
		Fx.burst((ServerLevel) level, top(), ParticleTypes.LARGE_SMOKE, 16, 0.25, 0.04);
		sound(SoundEvents.FIRE_EXTINGUISH, 0.8f, 0.8f);
	}

	private Vec3 top() {
		return Vec3.atCenterOf(worldPosition).add(0, 0.8, 0);
	}

	private void finish(Plan done, boolean burnt) {
		ItemStack dish = burnt ? new ItemStack(Kitchen.BURNT_DISH, done.portions()) : done.dish().copyWithCount(done.dish().getCount() * done.portions());
		stop();
		for (int i = 0; i < GRID; i++) {
			ItemStack part = items.get(i);
			if (part.isEmpty()) {
				continue;
			}
			ItemStackTemplate rest = part.getItem().getCraftingRemainder();
			part.shrink(done.portions());
			if (rest != null) { // botol madu dan ember kembali kosong
				ItemStack left = rest.withCount(done.portions()).create();
				if (part.isEmpty()) {
					items.set(i, left);
				} else {
					Containers.dropItemStack(level, worldPosition.getX() + 0.5, worldPosition.getY() + 1.1, worldPosition.getZ() + 0.5, left);
				}
			}
		}
		wear(done.method().tool);
		setItem(OUT, dish);
		if (burnt) {
			charred();
			return;
		}
		fromFire = done.method().hot();
		Fx.burst((ServerLevel) level, top(), ParticleTypes.WHITE_SMOKE, 12, 0.25, 0.04);
		sound(SoundEvents.NOTE_BLOCK_BELL.value(), 0.8f, 1.2f);
	}

	private void wear(Tool tool) {
		ItemStack stack = items.get(TOOLS + tool.ordinal());
		Kitchen.wear(stack);
		if (!Upgrade.gentle(level()) || level.getRandom().nextBoolean()) {
			stack.hurtAndBreak(1, (ServerLevel) level, null, broken -> sound(SoundEvents.ITEM_BREAK.value(), 0.8f, 0.9f));
		}
	}

	private void light() {
		ItemStack stack = items.get(FUEL);
		int time = Math.min(Short.MAX_VALUE, Math.round(fuel(stack) * Upgrade.fuel(level())));
		fuelHeat = Heat.of(stack);
		data.set(FIRE, time);
		data.set(FIRE_FULL, time);
		ItemStackTemplate rest = stack.getItem().getCraftingRemainder();
		stack.shrink(1);
		if (stack.isEmpty() && rest != null) {
			items.set(FUEL, rest.create());
		}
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

	/** Yang beracun boleh ditaruh, supaya layarnya bisa menjelaskan kenapa tidak bisa dimasak. */
	static boolean accepts(Level level, int slot, ItemStack stack) {
		if (slot < GRID) {
			return Food.of(stack) != null || stack.has(Kitchen.PART) || stack.is(Food.TOXIC) || Recipes.all(level, StationRecipe.TYPE).stream().anyMatch(r -> r.value().parts().stream().anyMatch(i -> i.test(stack)));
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
		viewer = inventory.player;
		return new CookingStationMenu(id, inventory, this, data);
	}

	@Override
	protected void saveAdditional(ValueOutput tag) {
		super.saveAdditional(tag);
		ContainerHelper.saveAllItems(tag, items);
		tag.putInt("layout", GRID);
		tag.putInt("level", level());
		tag.putString("method", method().id());
		tag.putFloat("heat", heat);
		tag.putFloat("progress", progress);
		tag.putIntArray("fire", new int[] {get(FIRE), get(FIRE_FULL), fuelHeat, burn, on ? 1 : 0, fromFire ? 1 : 0, get(COOKING)});
		tag.store("spill", ItemStack.CODEC.listOf(), spill);
	}

	@Override
	protected void loadAdditional(ValueInput tag) {
		super.loadAdditional(tag);
		items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
		spill = tag.read("spill", ItemStack.CODEC.listOf()).orElse(List.of());
		if (tag.getIntOr("layout", 0) == GRID) {
			ContainerHelper.loadAllItems(tag, items);
		} else {
			loadOld(tag);
		}
		data.set(LEVEL, Math.clamp(tag.getIntOr("level", 0), 1, Upgrade.MAX)); // stasiun lama tanpa level = 1
		Method method = Method.byId(tag.getStringOr("method", ""));
		data.set(METHOD, method == null ? 0 : method.ordinal());
		heat = tag.getFloatOr("heat", Heat.ROOM);
		progress = tag.getFloatOr("progress", 0);
		int[] saved = tag.getIntArray("fire").orElse(new int[0]);
		if (saved.length >= 7) {
			data.set(FIRE, saved[0]);
			data.set(FIRE_FULL, saved[1]);
			fuelHeat = saved[2];
			burn = saved[3];
			on = saved[4] != 0;
			fromFire = saved[5] != 0;
			data.set(COOKING, saved[6]);
		}
		data.set(HEAT, Math.round(heat));
		data.set(PROGRESS, Math.round(progress));
		started = null;
		known = null;
		changed = unseen = true;
		// Hanya ada di kabar untuk client
		data.set(STATE, Math.clamp(tag.getIntOr("state", 0), 0, State.values().length - 1));
		rate = tag.getFloatOr("rate", 0);
		cook = tag.getIntOr("cook", 0);
		heard = -1;
	}

	/** Stasiun dari sebelum Uji Coba 7: empat bahan pertama, semua alat, bahan bakar, dan hasilnya pindah ke tempat barunya; sisanya dijatuhkan, tidak ada yang hilang. */
	private void loadOld(ValueInput tag) {
		NonNullList<ItemStack> old = NonNullList.withSize(OLD_SIZE, ItemStack.EMPTY);
		ContainerHelper.loadAllItems(tag, old);
		for (int i = 0; i < GRID; i++) {
			items.set(i, old.get(i));
		}
		for (int i = 0; i < OLD_TOOLS; i++) {
			items.set(TOOLS + i, old.get(OLD_GRID + i));
		}
		items.set(FUEL, old.get(OLD_GRID + OLD_TOOLS));
		items.set(OUT, old.get(OLD_GRID + OLD_TOOLS + 1));
		spill = old.subList(GRID, OLD_GRID).stream().filter(stack -> !stack.isEmpty()).toList();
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
	protected void applyImplicitComponents(DataComponentGetter input) {
		super.applyImplicitComponents(input);
		setRank(input.getOrDefault(Upgrade.COMPONENT, 1));
	}

	@Override
	public void removeComponentsFromTag(ValueOutput tag) {
		super.removeComponentsFromTag(tag);
		tag.discard("level");
	}
}
