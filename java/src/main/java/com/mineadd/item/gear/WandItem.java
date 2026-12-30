package com.mineadd.item.gear;

import net.minecraft.world.item.component.TooltipDisplay;
import java.util.function.Consumer;
import com.mineadd.magic.Wands;
import com.mineadd.magic.art.Art;
import com.mineadd.magic.art.ArtBook;
import com.mineadd.magic.art.Form;
import com.mineadd.magic.craft.ElementFx;
import com.mineadd.registry.ModParticles.Element;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Tongkat elemen bertingkat: memperkuat spell (lihat {@link Wands}), dan klik kanan langsung merapal satu spell elemennya, makin besar menurut tingkatnya. */
public class WandItem extends Item {
	private final Wands.Tier tier;
	private final Element element;
	private final Art art;

	WandItem(Wands.Tier tier, Element element, Properties properties) {
		super(properties);
		this.tier = tier;
		this.element = element;
		art = new Art(switch (tier) {
			case COMMON -> Form.BOLT;
			case RARE -> Form.BREATH;
			case LEGEND -> Form.METEOR;
		}, element);
		Wands.add(this, tier, element);
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		if (player instanceof ServerPlayer caster) {
			ArtBook.use(caster, art);
		}
		return InteractionResult.CONSUME;
	}

	/** Tongkat legenda memancarkan elemennya selama dipegang. Hanya di client, jadi tidak membebani server. */
	@Override
	public void inventoryTick(ItemStack stack, Level level, Entity holder, int slot, boolean selected) {
		if (level.isClientSide() && selected && tier == Wands.Tier.LEGEND && holder.tickCount % 4 == 0) {
			Vec3 front = Vec3.directionFromRotation(0, holder.getYRot()), at = holder.position().add(front.scale(0.6)).add(new Vec3(-front.z, 0, front.x).scale(0.5));
			ElementFx fx = ElementFx.of(element);
			level.addParticle(holder.tickCount % 12 == 0 ? fx.second : fx.main, at.x + (level.getRandom().nextDouble() - 0.5) * 0.4, at.y + 1.1 + level.getRandom().nextDouble() * 0.8, at.z + (level.getRandom().nextDouble() - 0.5) * 0.4, 0, 0.02, 0);
		}
	}

	/** Tingkat dan penguatnya, dipakai juga oleh tongkat lama. */
	static void describe(Item item, Consumer<Component> lines) {
		Wands.Wand wand = Wands.of(new ItemStack(item));
		if (wand == null) {
			return;
		}
		Component element = Component.translatable("mineadd.element." + wand.element().name().toLowerCase(java.util.Locale.ROOT));
		lines.accept(Component.translatable("mineadd.wand.tier." + wand.tier().id()).withStyle(wand.tier() == Wands.Tier.LEGEND ? ChatFormatting.GOLD : ChatFormatting.LIGHT_PURPLE));
		lines.accept(Component.translatable("mineadd.wand.boost", element, wand.tier().percent(true), wand.tier().percent(false)).withStyle(ChatFormatting.GRAY));
		if (wand.tier() == Wands.Tier.LEGEND) {
			lines.accept(Component.translatable("mineadd.wand.thrift", element).withStyle(ChatFormatting.GRAY));
		}
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay shown, Consumer<Component> lines, TooltipFlag flag) {
		describe(this, lines);
		lines.accept(Component.translatable("mineadd.wand.click", art.name(), art.price()).withStyle(ChatFormatting.DARK_AQUA));
	}
}
