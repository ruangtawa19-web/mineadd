package com.mineadd.cooking;

import net.minecraft.util.Prediction;
import com.mineadd.registry.Recipes;
import net.minecraft.core.HolderGetter;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import com.mineadd.cooking.CookingPotBlock.Soup;
import net.minecraft.core.particles.ParticleTypes;
import com.mineadd.showcase.Fx;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Isi panci: bahan satu per satu, atau masakan jadi yang tinggal diambil dengan mangkuk. */
public class CookingPotBlockEntity extends BlockEntity {
	public static final int SLOTS = 5;
	/** Lama mendidih, 10 detik. Menambah bahan mengulang dari awal, jadi masakan yang bahannya lebih banyak tidak terpotong. */
	public static final int COOK_TIME = 200;

	private final NonNullList<ItemStack> contents = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
	private ItemStack dish = ItemStack.EMPTY;
	private int cooked;
	/** Resep yang cocok dengan isi sekarang; dicari ulang tiap isi berubah. */
	private PotRecipe recipe;
	private boolean searched;

	public CookingPotBlockEntity(BlockPos pos, BlockState state) {
		super(Cooking.POT_ENTITY, pos, state);
	}

	public NonNullList<ItemStack> contents() {
		return contents;
	}

	/** Masakan yang sudah jadi; jumlahnya = porsi yang tersisa. */
	public ItemStack dish() {
		return dish;
	}

	private List<ItemStack> filled() {
		return contents.stream().filter(s -> !s.isEmpty()).toList();
	}

	/** Dipakai client dan server, supaya ayunan tangan sama. */
	boolean accepts(ItemStack stack) {
		return stack.is(Items.BOWL) || Recipes.all(level, PotRecipe.TYPE).stream()
				.anyMatch(r -> r.value().parts().stream().anyMatch(i -> i.test(stack)));
	}

	void give(Player player, ItemStack stack) {
		if (stack.is(Items.BOWL)) {
			serve(player, stack);
		} else if (!dish.isEmpty()) {
			tell(player, "need_bowl", dish.getHoverName());
		} else {
			int slot = filled().size();
			if (slot == SLOTS) {
				tell(player, "full");
				return;
			}
			contents.set(slot, stack.copyWithCount(1));
			stack.consume(1, player);
			sound(SoundEvents.GENERIC_SPLASH, 0.3f, 1.4f);
			changed();
			report(player);
		}
	}

	private void serve(Player player, ItemStack bowl) {
		if (dish.isEmpty()) {
			report(player);
			return;
		}
		ItemStack portion = dish.split(1);
		bowl.consume(1, player);
		if (!player.getInventory().add(portion)) {
			player.drop(portion, false, Prediction.SERVER_ONLY);
		}
		sound(SoundEvents.BOTTLE_FILL, 0.8f, 0.9f);
		changed();
	}

	void takeBack(Player player) {
		int last = filled().size() - 1;
		if (!dish.isEmpty()) {
			tell(player, "need_bowl", dish.getHoverName());
		} else if (last < 0) {
			tell(player, "empty");
		} else {
			player.setItemInHand(InteractionHand.MAIN_HAND, contents.set(last, ItemStack.EMPTY));
			sound(SoundEvents.ITEM_PICKUP, 0.4f, 0.8f);
			changed();
		}
	}

	/** Satu baris di atas hotbar: apa yang sedang terjadi, atau apa yang kurang. */
	private void report(Player player) {
		if (filled().isEmpty()) {
			tell(player, "empty");
		} else if (!CookingPotBlock.hot(level, worldPosition)) {
			tell(player, "no_fire");
		} else if (recipe() == null) {
			tell(player, "unknown");
		} else {
			tell(player, "boiling", recipe().dish().getHoverName());
		}
	}

	private static void tell(Player player, String key, Object... values) {
		player.sendOverlayMessage(Component.translatable("mineadd.pot." + key, values).withStyle(ChatFormatting.GOLD));
	}

	private PotRecipe recipe() {
		if (!searched) {
			List<ItemStack> in = filled();
			recipe = in.isEmpty() ? null : Recipes.find(level, PotRecipe.TYPE, CraftingInput.of(in.size(), 1, in)).orElse(null);
			searched = true;
		}
		return recipe;
	}

	void cook() {
		boolean boiling = dish.isEmpty() && CookingPotBlock.hot(level, worldPosition) && recipe() != null;
		if (boiling && ++cooked >= COOK_TIME) {
			dish = recipe.dish();
			contents.clear();
			changed();
			Vec3 at = Vec3.atCenterOf(worldPosition).add(0, 0.3, 0);
			Fx.burst((ServerLevel) level, at, ParticleTypes.WHITE_SMOKE, 10, 0.2, 0.04);
			sound(SoundEvents.NOTE_BLOCK_BELL.value(), 0.8f, 1.2f);
			return;
		}
		if (cooked > 0) {
			setChanged(); // supaya waktu masak ikut tersimpan
		}
		show(boiling);
	}

	/** Isi berubah: cari resep lagi, ulangi waktu masak, kirim ke pemain. */
	private void changed() {
		searched = false;
		cooked = 0;
		setChanged();
		show(false);
		level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
	}

	private void show(boolean boiling) {
		Soup soup = !dish.isEmpty() ? Soup.DONE : filled().isEmpty() ? Soup.EMPTY : boiling ? Soup.BOILING : Soup.RAW;
		if (getBlockState().getValue(CookingPotBlock.SOUP) != soup) {
			level.setBlockAndUpdate(worldPosition, getBlockState().setValue(CookingPotBlock.SOUP, soup));
		}
	}

	private void sound(SoundEvent sound, float volume, float pitch) {
		level.playSound(null, worldPosition, sound, SoundSource.BLOCKS, volume, pitch);
	}

	/** Masakan yang sudah jadi tumpah, bahannya tidak. */
	@Override
	public void preRemoveSideEffects(BlockPos pos, BlockState state) {
		net.minecraft.world.Containers.dropContents(level, pos, contents);
	}

	@Override
	protected void saveAdditional(ValueOutput tag) {
		super.saveAdditional(tag);
		ContainerHelper.saveAllItems(tag, contents);
		tag.store("dish", ItemStack.OPTIONAL_CODEC, dish);
		tag.putInt("cooked", cooked);
	}

	@Override
	protected void loadAdditional(ValueInput tag) {
		super.loadAdditional(tag);
		contents.clear();
		ContainerHelper.loadAllItems(tag, contents);
		dish = tag.read("dish", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);
		cooked = tag.getIntOr("cooked", 0);
		searched = false;
	}

	@Override
	public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
		return saveCustomOnly(registries);
	}

	@Override
	public Packet<ClientGamePacketListener> getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}
}
