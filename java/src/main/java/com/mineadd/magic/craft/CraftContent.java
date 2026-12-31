package com.mineadd.magic.craft;

import com.mineadd.registry.Ids;
import net.minecraft.world.item.component.TooltipDisplay;
import java.util.function.Consumer;
import com.mineadd.Mineadd;
import com.mineadd.block.PropBlock;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;

/** Meja Racik Sihir dan Gulungan Racikan. Gambar, model, resep, dan tag bahannya dibuat models/racik.py. */
public final class CraftContent {
	public static final DataComponentType<Formula> FORMULA = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, Mineadd.id("formula"),
			DataComponentType.<Formula>builder().persistent(Formula.CODEC).networkSynchronized(Formula.STREAM_CODEC).build());
	public static final Block BENCH = Registry.register(BuiltInRegistries.BLOCK, Mineadd.id("spell_bench"),
			new Bench(Ids.block("spell_bench").mapColor(MapColor.COLOR_PURPLE).strength(2.5f, 8).sound(BlockSoundSets.WOOD).lightLevel(state -> 9).noOcclusion()));
	public static final Item BENCH_ITEM = Registry.register(BuiltInRegistries.ITEM, Mineadd.id("spell_bench"), new BlockItem(BENCH, Ids.blockItem("spell_bench")));
	public static final Item SCROLL = Registry.register(BuiltInRegistries.ITEM, Mineadd.id("spell_scroll"), new Scroll(Ids.item("spell_scroll").stacksTo(1).rarity(Rarity.UNCOMMON)));

	private CraftContent() {}

	public static void register() {
		CraftPayloads.register();
		CraftBook.register();
		CreativeModeTabEvents.modifyOutputEvent(ResourceKey.create(Registries.CREATIVE_MODE_TAB, Mineadd.id("gear"))).register(tab -> tab.accept(BENCH_ITEM));
	}

	public static ItemStack scroll(Formula formula) {
		ItemStack stack = new ItemStack(SCROLL);
		stack.set(FORMULA, formula);
		return stack;
	}

	/** Isi racikan dalam beberapa baris, untuk gulungan. */
	static void describe(Formula f, Consumer<Component> lines) {
		if (f.shape().spell) {
			lines.accept(Component.translatable("mineadd.craft.problem.old").withStyle(ChatFormatting.GRAY));
			return;
		}
		lines.accept(Component.translatable("mineadd.shape." + f.shape().id() + ".desc").withStyle(ChatFormatting.GRAY));
		MutableComponent parts = Component.empty();
		f.extras().forEach(e -> parts.append(parts.getSiblings().isEmpty() ? "" : ", ").append(Component.translatable("mineadd.extra." + e.id())));
		f.boosts().forEach(b -> parts.append(parts.getSiblings().isEmpty() ? "" : ", ").append(Component.translatable("mineadd.boost." + b.id())));
		if (!parts.getSiblings().isEmpty()) {
			lines.accept(parts.withStyle(ChatFormatting.LIGHT_PURPLE));
		}
		lines.accept(Component.translatable("mineadd.craft.tip.skill", f.price(), number(f.total())).withStyle(ChatFormatting.AQUA));
		lines.accept(Component.translatable("mineadd.craft.tip.learn").withStyle(ChatFormatting.DARK_GRAY));
	}

	/** Satu angka di belakang koma, tanpa ",0". */
	public static String number(float value) {
		float round = Math.round(value * 10) / 10f;
		return round == (int) round ? String.valueOf((int) round) : String.valueOf(round);
	}

	private static final class Bench extends PropBlock {
		Bench(Properties properties) {
			super(properties, Block.box(0, 0, 0, 16, 14, 16), false);
		}

		@Override
		protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
			if (player instanceof ServerPlayer sp && ServerPlayNetworking.canSend(sp, CraftPayloads.Open.TYPE)) {
				CraftBook.sync(sp);
				ServerPlayNetworking.send(sp, new CraftPayloads.Open(pos));
			}
			return InteractionResult.SUCCESS;
		}
	}

	private static final class Scroll extends Item {
		Scroll(Properties properties) {
			super(properties);
		}

		@Override
		public InteractionResult use(Level level, Player player, InteractionHand hand) {
			ItemStack stack = player.getItemInHand(hand);
			if (player instanceof ServerPlayer sp && !CraftBook.learn(sp, stack)) {
				return InteractionResult.FAIL;
			}
			return InteractionResult.SUCCESS;
		}

		@Override
		public Component getName(ItemStack stack) {
			Formula formula = stack.get(FORMULA);
			return formula == null ? super.getName(stack) : Component.translatable("item.mineadd.spell_scroll.of", formula.name());
		}

		@Override
		public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay shown, Consumer<Component> lines, TooltipFlag flag) {
			Formula formula = stack.get(FORMULA);
			if (formula == null) {
				lines.accept(Component.translatable("item.mineadd.spell_scroll.empty").withStyle(ChatFormatting.GRAY));
			} else {
				describe(formula, lines);
			}
		}
	}
}
