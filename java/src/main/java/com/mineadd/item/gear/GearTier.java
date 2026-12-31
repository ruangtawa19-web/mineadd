package com.mineadd.item.gear;

import com.mineadd.Mineadd;
import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.Tool;
import net.minecraft.world.level.block.Block;

/** Ketahanan, sihir meja, bahan perbaikan, dan angka tiap senjata. */
public final class GearTier {
	private static final int ENCHANT = 16;

	private GearTier() {}

	/** Bekal semua senjata: ketahanan dan bahan untuk memperbaikinya di landasan. */
	static Item.Properties weapon(Item.Properties properties, int uses, Item repair) {
		return properties.durability(uses).repairable(repair).enchantable(ENCHANT).component(DataComponents.WEAPON, new net.minecraft.world.item.component.Weapon(1));
	}

	/** tooWeak = blok yang tidak menjatuhkan apa-apa kalau ditambang dengan beliung ini. */
	public static Item.Properties pickaxe(Item.Properties properties, int uses, Item repair, int enchant, TagKey<Block> tooWeak, float speed) {
		return properties.durability(uses).repairable(repair).enchantable(enchant).component(DataComponents.WEAPON, new net.minecraft.world.item.component.Weapon(2))
				.delayedComponent(DataComponents.TOOL, context -> new Tool(List.of(Tool.Rule.deniesDrops(context.getOrThrow(tooWeak)),
						Tool.Rule.minesAndDrops(context.getOrThrow(BlockTags.MINEABLE_WITH_PICKAXE), speed)), 1, 1, true));
	}

	/** damage dan speed adalah angka akhir yang dilihat pemain; dasar tangan kosong (1 dan 4) dikurangi di sini. */
	public static ItemAttributeModifiers attributes(float damage, float speed, float reach) {
		ItemAttributeModifiers.Builder all = ItemAttributeModifiers.builder()
				.add(Attributes.ATTACK_DAMAGE, new AttributeModifier(Item.BASE_ATTACK_DAMAGE_ID, damage - 1, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
				.add(Attributes.ATTACK_SPEED, new AttributeModifier(Item.BASE_ATTACK_SPEED_ID, speed - 4, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND);
		if (reach > 0) {
			all.add(Attributes.ENTITY_INTERACTION_RANGE, new AttributeModifier(Mineadd.id("weapon_reach"), reach, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND);
		}
		return all.build();
	}
}
