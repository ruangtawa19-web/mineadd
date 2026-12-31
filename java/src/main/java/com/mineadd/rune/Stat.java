package com.mineadd.rune;

import java.util.Locale;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;

/** Yang bisa diberikan rune. Yang punya atribut dikerjakan Minecraft sendiri; sisanya dikerjakan {@link RuneEffects}. */
public enum Stat {
	/** Damage tambahan (bagian dari pukulannya) dan membakar. */
	FIRE_DAMAGE(true),
	/** Detik lambat pada yang kena. */
	CHILL(false), POWER(true), PUSH(false, Attributes.ATTACK_KNOCKBACK, Operation.ADD_VALUE),
	HASTE(true, Attributes.ATTACK_SPEED, Operation.ADD_MULTIPLIED_TOTAL),
	/** Damage ke mayat hidup dan mob gelap. */
	SMITE(true),
	/** Nyawa yang pulih tiap kena. */
	SIPHON(false),
	/** Bagian damage yang jadi nyawa. */
	LEECH(true), CRIT(true), SPELL(true),
	/** Mana per detik. */
	MANA(false),
	/** Nyawa per detik. */
	REGEN(false), WATER_REGEN(false), ARMOR(false, Attributes.ARMOR, Operation.ADD_VALUE), SPEED(true, Attributes.MOVEMENT_SPEED, Operation.ADD_MULTIPLIED_BASE),
	FIRE_WARD(true), WARD(true), BREATH(false, Attributes.OXYGEN_BONUS, Operation.ADD_VALUE),
	/** Tarikan busur lebih cepat. */
	DRAW(true),
	/** Jeda sihir temuan lebih pendek. */
	FOCUS(true), MINING(true, Attributes.BLOCK_BREAK_SPEED, Operation.ADD_MULTIPLIED_TOTAL), AQUA(true, Attributes.SUBMERGED_MINING_SPEED, Operation.ADD_VALUE),
	REACH(false, Attributes.BLOCK_INTERACTION_RANGE, Operation.ADD_VALUE),
	/** Lebih dari nol = hasil tambang langsung meleleh. */
	SMELT(true), FORTUNE(true), LOOT(true);

	/** Ditulis sebagai persen. */
	final boolean percent;
	final Holder<Attribute> attribute;
	final Operation operation;

	Stat(boolean percent) {
		this(percent, null, null);
	}

	Stat(boolean percent, Holder<Attribute> attribute, Operation operation) {
		this.percent = percent;
		this.attribute = attribute;
		this.operation = operation;
	}

	String id() {
		return name().toLowerCase(Locale.ROOT);
	}

	/** Seperti "+8% damage api". */
	public Component line(float value) {
		String number = percent ? Math.max(1, Math.round(value * 100)) + "%" : String.format(Locale.GERMANY, value < 10 ? "%.1f" : "%.0f", value).replaceAll(",0$", "");
		return Component.translatable("mineadd.rune.stat." + id(), number);
	}
}
