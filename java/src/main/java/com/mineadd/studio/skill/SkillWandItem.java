package com.mineadd.studio.skill;

import com.mineadd.showcase.Showcase;
import com.mineadd.studio.StudioContent;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** Tongkat dari Studio: klik kanan mengeluarkan satu skill, jedanya terlihat di ikon. */
public class SkillWandItem extends Item {
	private final ResourceLocation skillId;

	public SkillWandItem(Properties properties, ResourceLocation skillId) {
		super(properties);
		this.skillId = skillId;
	}

	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		StudioSkill skill = StudioContent.skill(skillId);
		if (skill == null) {
			return InteractionResultHolder.pass(stack);
		}
		if (level instanceof ServerLevel server) {
			if (Showcase.isRunning(server)) {
				return InteractionResultHolder.fail(stack);
			}
			SkillCast.start(server, player, skill, null);
		}
		player.getCooldowns().addCooldown(this, skill.castTicks() + skill.cooldown());
		return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
		StudioSkill skill = StudioContent.skill(skillId);
		if (skill == null) {
			return;
		}
		lines.add(Component.translatable("mineadd.studio.wand.skill", skill.name()).withStyle(style -> style.withColor(skill.color())));
		String wait = String.format(java.util.Locale.ROOT, "%.1f", skill.cooldown() / 20.0);
		Component power = skill.kind() == StudioSkill.Kind.BUFF
				? Component.translatable("mineadd.studio.wand.heal", trim(skill.heal()), wait)
				: Component.translatable("mineadd.studio.wand.damage", trim(skill.damage()), wait);
		lines.add(power.copy().withStyle(ChatFormatting.GRAY));
	}

	private static String trim(float value) {
		return value == Math.rint(value) ? Integer.toString((int) value) : Float.toString(value);
	}
}
