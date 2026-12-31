package com.mineadd.studio.skill;

import net.minecraft.world.item.component.TooltipDisplay;
import java.util.function.Consumer;
import com.mineadd.Balance;
import com.mineadd.magic.Streak;
import com.mineadd.magic.Vitals;
import com.mineadd.studio.StudioContent;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** Tongkat dari Studio: klik kanan mengeluarkan satu skill, dibayar mana. Jeda yang ditulis pembuatnya menjadi harganya, jadi skill berjeda panjang tetap mahal. */
public class SkillWandItem extends Item {
	private final Identifier skillId;

	public SkillWandItem(Properties properties, Identifier skillId) {
		super(properties);
		this.skillId = skillId;
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		StudioSkill skill = StudioContent.skill(skillId);
		if (skill == null) {
			return InteractionResult.PASS;
		}
		if (level instanceof ServerLevel server && player instanceof ServerPlayer sp && !Vitals.of(sp).busy()) {
			if (Vitals.of(sp).pay(sp, mana(skill), 0, skill.castTicks() + Balance.TEMPO)) {
				SkillCast.start(server, player, skill, null);
				Streak.of(sp).link(sp, skillId.toString());
				player.swing(hand, player.getItemInHand(hand).getAttackAnimation(), true);
			} else {
				player.sendOverlayMessage(Component.translatable("mineadd.staff.no_mana", (int) Vitals.of(sp).mana(), mana(skill)));
			}
		}
		return InteractionResult.CONSUME;
	}

	/** Sebanyak mana yang pulih selama jeda aslinya. */
	private static int mana(StudioSkill skill) {
		return Math.clamp(Math.round(skill.cooldown() * Balance.MANA_REGEN / 20), 5, Vitals.MAX);
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay shown, Consumer<Component> lines, TooltipFlag flag) {
		StudioSkill skill = StudioContent.skill(skillId);
		if (skill == null) {
			return;
		}
		lines.accept(Component.translatable("mineadd.studio.wand.skill", skill.name()).withStyle(style -> style.withColor(skill.color())));
		Component power = skill.kind() == StudioSkill.Kind.BUFF
				? Component.translatable("mineadd.studio.wand.heal", trim(skill.heal()), mana(skill))
				: Component.translatable("mineadd.studio.wand.damage", trim(skill.damage()), mana(skill));
		lines.accept(power.copy().withStyle(ChatFormatting.GRAY));
	}

	private static String trim(float value) {
		return value == Math.rint(value) ? Integer.toString((int) value) : Float.toString(value);
	}
}
