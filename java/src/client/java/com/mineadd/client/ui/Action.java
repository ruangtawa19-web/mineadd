package com.mineadd.client.ui;

import net.minecraft.client.gui.GuiPipeline;
import com.mineadd.Mineadd;
import com.mineadd.dungeon.Prologue;
import com.mineadd.hydra.HydraFloors;
import com.mineadd.magic.Parry;
import com.mineadd.magic.Skill;
import com.mineadd.magic.Wands;
import com.mineadd.magic.art.Art;
import com.mineadd.magic.art.ArtBook;
import com.mineadd.magic.craft.CraftBook;
import com.mineadd.magic.craft.Formula;
import com.mineadd.magic.fuse.Cast;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;

/** Yang bisa dipasang ke satu kombo atau tombol cepat: gerakan bawaan, jurus senjata dari Buku Jurus, sihir dari Grimoire, atau slot racikan ke-craft kalau semuanya null. */
record Action(Skill skill, Art art, Cast cast, int craft) {
	private static final String ART = "jurus:", CAST = "sihir:";
	/** Isi bawaan sebelas gabungan huruf, urut seperti Combo.PLACES. Hanya sihir satu elemen, karena keenamnya sudah dikenal semua pemain sejak awal. */
	static final List<Action> STARTER = Stream.of("fire/damage", "light/damage", "water/damage", "earth/guard", "light/heal", "dark/aoe",
			"wind/area", "dark/stun", "wind/aoe", "earth/aoe", "fire/ultimate").map(id -> of(Cast.byId(id))).toList();
	/** Pilihan di ComboScreen. Jurus senjata dan sihir lain dipasang dari ArtScreen dan GrimoireScreen. */
	static final List<Action> ALL = all();

	private static List<Action> all() {
		List<Action> out = new ArrayList<>();
		for (Skill skill : Skill.values()) {
			if (skill != Skill.LANCE) { // selalu tahan klik kanan
				out.add(of(skill));
			}
		}
		for (int i = 0; i < CraftBook.SLOTS; i++) {
			out.add(new Action(null, null, null, i));
		}
		out.addAll(STARTER);
		return List.copyOf(out);
	}

	static Action of(Skill skill) {
		return new Action(skill, null, null, -1);
	}

	static Action of(Art art) {
		return new Action(null, art, null, -1);
	}

	static Action of(Cast cast) {
		return new Action(null, null, cast, -1);
	}

	/** @return null kalau tidak dikenal */
	static Action byId(String id) {
		if (id.startsWith(ART)) {
			Art art = Art.byId(id.substring(ART.length()));
			return art == null ? null : of(art);
		}
		if (id.startsWith(CAST)) {
			Cast cast = Cast.byId(id.substring(CAST.length()));
			return cast == null ? null : of(cast);
		}
		return ALL.stream().filter(a -> a.id().equals(id)).findFirst().orElse(null);
	}

	String id() {
		return skill != null ? skill.id() : art != null ? ART + art.id() : cast != null ? CAST + cast.id() : "racikan" + (craft + 1);
	}

	/** Ultimate dari Grimoire. */
	boolean isUltimate() {
		return cast != null && cast.isUltimate();
	}

	Component title() {
		if (skill != null) {
			return Component.translatable("mineadd.skill." + skill.id());
		}
		if (art != null) {
			return art.name();
		}
		if (cast != null) {
			return cast.name();
		}
		Formula formula = CraftHud.get(craft);
		return formula == null ? Component.translatable("mineadd.combo.crafted", craft + 1) : formula.name();
	}

	Component description() {
		if (cast != null) {
			return cast.kind().description();
		}
		return Component.translatable(skill != null ? "mineadd.skill." + skill.id() + ".desc" : art != null ? "mineadd.form." + art.form().id() + ".desc" : "mineadd.combo.crafted.desc");
	}

	/** Benda di tangan dan tempatnya cocok, tanpa melihat mananya. */
	boolean fits(LocalPlayer player) {
		if (art != null) {
			return ArtBook.holds(player, art);
		}
		if (cast != null) {
			return cast.holds(player);
		}
		if (skill == null) {
			Formula formula = CraftHud.get(craft);
			return formula != null && CraftBook.holds(player);
		}
		return skill == Skill.PARRY ? Parry.holds(player) : Wands.holds(player) || skill.evades() && inDungeon(player);
	}

	static boolean inDungeon(LocalPlayer player) {
		return player.level().dimension() == Prologue.DIMENSION || player.level().dimension() == HydraFloors.DIMENSION;
	}

	boolean ready(LocalPlayer player) {
		if (cast != null) {
			return fits(player) && Casts.ready(player, cast);
		}
		return fits(player) && (skill != null ? VitalsHud.ready(skill) : art != null ? VitalsHud.affords(player, 0, art.price()) : CraftHud.ready(player, craft));
	}

	void press(LocalPlayer player) {
		if (skill != null) {
			VitalsHud.press(player, skill, null);
		} else if (art != null) {
			Arts.press(player, art);
		} else if (cast != null) {
			Casts.press(player, cast);
		} else {
			CraftHud.press(player, craft);
		}
	}

	/** Kotak 22x22 dengan ikonnya. */
	void slot(GuiGraphicsExtractor g, Minecraft mc, int x, int y, boolean lit) {
		if (skill != null) {
			VitalsHud.slot(g, mc, skill, x, y, lit);
		} else if (art != null) {
			Arts.slot(g, art, x, y, lit, ready(mc.player));
		} else if (cast != null) {
			Casts.slot(g, mc, cast, x, y, lit, ready(mc.player));
		} else {
			CraftHud.slot(g, mc, craft, x, y, lit, ready(mc.player));
		}
	}

	/** Hanya ikonnya, 16x16. */
	void icon(GuiGraphicsExtractor g, Minecraft mc, int x, int y) {
		if (skill != null) {
			g.blitSprite(GuiPipeline.TEXTURED, Mineadd.id("skill/" + skill.id()), x, y, 16, 16);
			return;
		}
		if (art != null) {
			Arts.icon(g, art, x, y);
			return;
		}
		if (cast != null) {
			Casts.icon(g, cast, x, y);
			return;
		}
		Formula formula = CraftHud.get(craft);
		if (formula != null) {
			CraftHud.icon(g, formula, x, y);
		} else {
			g.centeredText(mc.font, String.valueOf(craft + 1), x + 8, y + 4, 0xFF8A6AC8);
		}
	}
}
