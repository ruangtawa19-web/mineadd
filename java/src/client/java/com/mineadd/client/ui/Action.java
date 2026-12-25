package com.mineadd.client.ui;

import com.mineadd.Mineadd;
import com.mineadd.dungeon.Prologue;
import com.mineadd.hydra.HydraFloors;
import com.mineadd.magic.Skill;
import com.mineadd.magic.craft.CraftBook;
import com.mineadd.magic.craft.Formula;
import com.mineadd.registry.ModItems;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;

/** Yang bisa dipasang ke satu kombo atau tombol cepat: skill bawaan, atau slot racikan ke-craft kalau skill null. */
record Action(Skill skill, int craft) {
	static final List<Action> ALL = all();

	private static List<Action> all() {
		List<Action> out = new ArrayList<>();
		for (Skill skill : Skill.values()) {
			if (skill != Skill.LANCE) { // selalu tahan klik kanan
				out.add(new Action(skill, -1));
			}
		}
		for (int i = 0; i < CraftBook.SLOTS; i++) {
			out.add(new Action(null, i));
		}
		return List.copyOf(out);
	}

	static Action of(Skill skill) {
		return new Action(skill, -1);
	}

	/** @return null kalau tidak dikenal */
	static Action byId(String id) {
		return ALL.stream().filter(a -> a.id().equals(id)).findFirst().orElse(null);
	}

	String id() {
		return skill != null ? skill.id() : "racikan" + (craft + 1);
	}

	Component title() {
		if (skill != null) {
			return Component.translatable("mineadd.skill." + skill.id());
		}
		Formula formula = CraftHud.get(craft);
		return formula == null ? Component.translatable("mineadd.combo.crafted", craft + 1) : formula.name();
	}

	Component description() {
		return Component.translatable(skill != null ? "mineadd.skill." + skill.id() + ".desc" : "mineadd.combo.crafted.desc");
	}

	/** Benda di tangan dan tempatnya cocok, tanpa melihat mana atau jedanya. */
	boolean fits(LocalPlayer player) {
		if (skill == null) {
			Formula formula = CraftHud.get(craft);
			return formula != null && CraftBook.holds(player, formula);
		}
		return player.isHolding(ModItems.WAND_BEGINNER) || skill.evades() && inDungeon(player);
	}

	static boolean inDungeon(LocalPlayer player) {
		return player.level().dimension() == Prologue.DIMENSION || player.level().dimension() == HydraFloors.DIMENSION;
	}

	boolean ready(LocalPlayer player) {
		return fits(player) && (skill != null ? VitalsHud.ready(skill) : CraftHud.ready(player, craft));
	}

	void press(LocalPlayer player) {
		if (skill != null) {
			VitalsHud.press(player, skill, null);
		} else {
			CraftHud.press(player, craft);
		}
	}

	/** Kotak 22x22 dengan ikon dan sisa jedanya. */
	void slot(GuiGraphics g, Minecraft mc, int x, int y, boolean lit) {
		if (skill != null) {
			VitalsHud.slot(g, mc, skill, x, y, lit);
		} else {
			CraftHud.slot(g, mc, craft, x, y, lit, ready(mc.player));
		}
	}

	/** Hanya ikonnya, 16x16. */
	void icon(GuiGraphics g, Minecraft mc, int x, int y) {
		if (skill != null) {
			g.blitSprite(Mineadd.id("skill/" + skill.id()), x, y, 16, 16);
			return;
		}
		Formula formula = CraftHud.get(craft);
		if (formula != null) {
			CraftHud.icon(g, formula, x, y);
		} else {
			g.drawCenteredString(mc.font, String.valueOf(craft + 1), x + 8, y + 4, 0xFF8A6AC8);
		}
	}
}
