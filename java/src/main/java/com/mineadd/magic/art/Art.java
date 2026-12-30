package com.mineadd.magic.art;

import com.mineadd.magic.Vitals;
import com.mineadd.magic.craft.Extra;
import com.mineadd.registry.ModParticles.Element;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import net.minecraft.network.chat.Component;

/** Satu jurus: bentuk dan elemennya. second = elemen kedua sihir gabungan, atau null. Semua angkanya dihitung dari sini; yang disimpan hanya {@link #id}. */
public record Art(Form form, Element first, Element second) {
	/** Pasangan yang bisa digabung; tiap elemen ikut dua kali. Menambah satu pasangan menambah 18 spell, dan namanya ditulis di models/jurus.py. */
	public static final List<Set<Element>> FUSIONS = List.of(
		EnumSet.of(Element.ARCANE, Element.FROST), EnumSet.of(Element.ARCANE, Element.SHADOW), EnumSet.of(Element.FIRE, Element.WIND), EnumSet.of(Element.FIRE, Element.STONE),
		EnumSet.of(Element.SOUL, Element.HOLY), EnumSet.of(Element.SOUL, Element.SHADOW), EnumSet.of(Element.WIND, Element.FROST), EnumSet.of(Element.HOLY, Element.SPIRIT),
		EnumSet.of(Element.STORM, Element.RAGE), EnumSet.of(Element.STORM, Element.WATER), EnumSet.of(Element.SPIRIT, Element.STONE), EnumSet.of(Element.RAGE, Element.WATER));

	/** Urutan memilih dua elemen tidak membedakan jurusnya. */
	public Art {
		if (second != null && second.compareTo(first) < 0) {
			Element swap = first;
			first = second;
			second = swap;
		}
	}

	public Art(Form form, Element element) {
		this(form, element, null);
	}

	/** Aturannya: skill satu elemen milik senjatanya, spell satu elemen atau satu pasangan dari {@link #FUSIONS}. */
	public boolean valid() {
		return form.allows(first) && (second == null || form.spell() && FUSIONS.contains(EnumSet.of(first, second)));
	}

	public static List<Art> all() {
		List<Art> all = new ArrayList<>();
		for (Form form : Form.values()) {
			for (Element first : Element.values()) {
				all.add(new Art(form, first));
				for (Element second : Element.values()) {
					if (second.compareTo(first) > 0) {
						all.add(new Art(form, first, second));
					}
				}
			}
		}
		return all.stream().filter(Art::valid).toList();
	}

	private static String id(Element element) {
		return element.name().toLowerCase(Locale.ROOT);
	}

	/** Tersimpan di dunia dan di setelan pemain, jangan diubah susunannya. */
	public String id() {
		return form.id() + "/" + id(first) + (second == null ? "" : "+" + id(second));
	}

	/** @return null kalau tidak dikenal atau tidak sah */
	public static Art byId(String id) {
		String[] parts = id.split("[/+]", -1);
		Form form = Form.byId(parts[0]);
		if (form == null || parts.length < 2 || parts.length > 3) {
			return null;
		}
		Element first = element(parts[1]), second = parts.length == 3 ? element(parts[2]) : null;
		Art art = first == null || parts.length == 3 && second == null ? null : new Art(form, first, second);
		return art != null && art.valid() && art.id().equals(id) ? art : null;
	}

	private static Element element(String id) {
		return Arrays.stream(Element.values()).filter(e -> id(e).equals(id)).findFirst().orElse(null);
	}

	/** Efek bawaan tiap elemen. Bintang dan Baja tidak punya: yang satu selalu sedikit lebih kuat, yang lain paling murah. */
	private static Extra effect(Element element) {
		return switch (element) {
			case FIRE -> Extra.BURN;
			case WATER -> Extra.PUSH;
			case WIND -> Extra.LAUNCH;
			case FROST, STONE -> Extra.CHILL;
			case STORM -> Extra.HASTE;
			case HOLY -> Extra.SHIELD;
			case SHADOW -> Extra.DECAY;
			case SOUL -> Extra.LEECH;
			case SPIRIT -> Extra.VENOM;
			case RAGE -> Extra.WEAKEN;
			case ARCANE, STEEL -> null;
		};
	}

	public List<Extra> effects() {
		List<Extra> all = new ArrayList<>();
		for (Element element : second == null ? new Element[] {first} : new Element[] {first, second}) {
			Extra extra = effect(element);
			if (extra != null && !all.contains(extra)) {
				all.add(extra);
			}
		}
		return all;
	}

	/** Mana atau energi. Efek bawaan dibayar sama seperti di Meja Racik. */
	public int price() {
		float price = form.cost;
		for (Extra extra : effects()) {
			price *= extra.cost;
		}
		return Math.min(Vitals.MAX, Math.round(price));
	}

	/** Nama elemennya; sihir gabungan punya nama sendiri. */
	public Component elements() {
		return Component.translatable(second == null ? "mineadd.element." + id(first) : "mineadd.fusion." + id(first) + "_" + id(second));
	}

	public Component name() {
		return Component.translatable("mineadd.craft.name", Component.translatable("mineadd.form." + form.id()), elements());
	}
}
