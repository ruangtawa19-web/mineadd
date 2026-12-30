package com.mineadd.metal;

import com.mineadd.item.gear.GearTier;
import net.minecraft.world.item.component.TooltipDisplay;
import java.util.function.Consumer;
import com.mineadd.Mineadd;
import com.mineadd.magic.Vitals;
import java.util.List;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalBlockTags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Beliung logam langka, masing-masing dengan satu kelebihan saat menambang. */
public class MetalPickaxe extends Item {
	static final int REPAIR = 12;
	static final float MANA = 10, DOUBLE_CHANCE = 0.35f;
	private static final double REACH = 2.5;
	/** Sedang menghancurkan petak 3x3: blok-blok itu tidak memicu petak baru. Hanya disentuh thread server. */
	private static boolean spreading;

	private final Metal metal;

	MetalPickaxe(Metal metal, Properties properties) {
		super(GearTier.pickaxe(properties, metal.uses, Metals.INGOTS.get(metal), metal.enchant(), metal.tooWeak(), metal.speed).attributes(attributes(metal)));
		this.metal = metal;
	}

	private static ItemAttributeModifiers attributes(Metal metal) {
		ItemAttributeModifiers base = GearTier.attributes(metal.high ? 6 : 5, 1.2f, 0);
		return metal != Metal.ASTRALITE ? base : base.withModifierAdded(Attributes.BLOCK_INTERACTION_RANGE,
				new AttributeModifier(Mineadd.id("pickaxe_reach"), REACH, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND);
	}

	@Override
	public boolean mineBlock(ItemStack stack, Level world, BlockState state, BlockPos pos, LivingEntity miner) {
		boolean done = super.mineBlock(stack, world, state, pos, miner);
		if (world instanceof ServerLevel level && miner instanceof ServerPlayer player && state.is(BlockTags.MINEABLE_WITH_PICKAXE)) {
			perk(level, player, stack, state, pos);
		}
		return done;
	}

	private void perk(ServerLevel level, ServerPlayer player, ItemStack stack, BlockState state, BlockPos pos) {
		boolean ore = state.is(ConventionalBlockTags.ORES);
		switch (metal) {
			case GLACIUM -> freeze(level, pos);
			case SOLARITE -> player.addEffect(new MobEffectInstance(MobEffects.HASTE, 60, 0, true, false, true));
			case VIRIDIUM -> {
				if (ore && !stack.isEmpty()) {
					stack.setDamageValue(Math.max(0, stack.getDamageValue() - REPAIR));
				}
			}
			case ABYSSITE -> spread(level, player, stack, state, pos);
			case INFERNITE -> {
				// Dengan Silk Touch yang jatuh adalah bloknya sendiri, dan menggandakannya berarti ore tanpa batas
				boolean silk = EnchantmentHelper.getItemEnchantmentLevel(level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SILK_TOUCH), stack) > 0;
				if (ore && !silk && isCorrectToolForDrops(stack, state) && level.getRandom().nextFloat() < DOUBLE_CHANCE) {
					Block.dropResources(state, level, pos, null, player, stack);
				}
			}
			case MYTHRIL -> {
				if (ore) {
					Vitals.of(player).gainMana(MANA);
				}
			}
			case ASTRALITE -> { } // jangkauannya dari atribut
		}
	}

	/** Lava di sekeliling blok yang baru hancur membeku sebelum mengalir. */
	private static void freeze(ServerLevel level, BlockPos pos) {
		for (Direction side : Direction.values()) {
			BlockPos at = pos.relative(side);
			// Hanya blok lava murni; blok lain yang berisi lava tidak diganti
			if (level.getBlockState(at).is(Blocks.LAVA) && level.getFluidState(at).is(FluidTags.LAVA)) {
				level.setBlockAndUpdate(at, (level.getFluidState(at).isSource() ? Blocks.OBSIDIAN : Blocks.COBBLESTONE).defaultBlockState());
				level.playSound(null, at, SoundEvents.LAVA_EXTINGUISH, SoundSource.BLOCKS, 0.5f, 1.4f);
			}
		}
	}

	/** 3x3 tegak lurus arah pandang. Lewat jalur menambang biasa, jadi larangan menghancurkan blok tetap berlaku. Jongkok: satu blok saja. */
	private void spread(ServerLevel level, ServerPlayer player, ItemStack stack, BlockState state, BlockPos pos) {
		if (spreading || player.isShiftKeyDown()) {
			return;
		}
		Direction.Axis axis = Direction.orderedByNearest(player)[0].getAxis();
		spreading = true;
		try {
			for (BlockPos at : BlockPos.betweenClosed(pos.offset(-1, -1, -1), pos.offset(1, 1, 1))) {
				BlockState next = level.getBlockState(at);
				float hard = next.getDestroySpeed(level, at);
				if (at.equals(pos) || at.get(axis) != pos.get(axis) || !next.is(BlockTags.MINEABLE_WITH_PICKAXE) || next.hasBlockEntity()
						|| hard < 0 || hard > state.getDestroySpeed(level, pos) + 1.5f || !isCorrectToolForDrops(stack, next)) {
					continue;
				}
				player.gameMode.destroyBlock(at.immutable());
				if (player.getMainHandItem() != stack || stack.isEmpty()) {
					return; // beliungnya patah
				}
			}
		} finally {
			spreading = false;
		}
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay shown, Consumer<Component> lines, TooltipFlag flag) {
		Metals.tip(this, lines);
	}
}
