package com.mineadd.item.gear;

import java.util.function.Supplier;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.Block;
import com.mineadd.Mineadd;

/** Ketahanan senjata dan bahan untuk memperbaikinya di landasan. Damage diatur per senjata, bukan di sini. */
record GearTier(int getUses, Supplier<Item> repair) implements Tier {
	@Override
	public float getSpeed() {
		return 4;
	}

	@Override
	public float getAttackDamageBonus() {
		return 0;
	}

	@Override
	public TagKey<Block> getIncorrectBlocksForDrops() {
		return BlockTags.INCORRECT_FOR_IRON_TOOL;
	}

	@Override
	public int getEnchantmentValue() {
		return 16;
	}

	@Override
	public Ingredient getRepairIngredient() {
		return Ingredient.of(repair.get());
	}

	/** damage dan speed adalah angka akhir yang dilihat pemain; dasar tangan kosong (1 dan 4) dikurangi di sini. */
	static ItemAttributeModifiers attributes(float damage, float speed, float reach) {
		ItemAttributeModifiers.Builder all = ItemAttributeModifiers.builder()
				.add(Attributes.ATTACK_DAMAGE, new AttributeModifier(Item.BASE_ATTACK_DAMAGE_ID, damage - 1, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
				.add(Attributes.ATTACK_SPEED, new AttributeModifier(Item.BASE_ATTACK_SPEED_ID, speed - 4, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND);
		if (reach > 0) {
			all.add(Attributes.ENTITY_INTERACTION_RANGE, new AttributeModifier(Mineadd.id("weapon_reach"), reach, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND);
		}
		return all.build();
	}
}
