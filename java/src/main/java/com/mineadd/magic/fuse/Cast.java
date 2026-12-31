package com.mineadd.magic.fuse;

import com.mineadd.magic.Vitals;
import com.mineadd.registry.ModParticles.Element;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import net.minecraft.network.chat.Component;

/** Sihir temuan yang siap dipakai: isinya dan kategorinya. Semua angkanya dihitung dari sini; yang disimpan hanya {@link #id}. */
public record Cast(Thing thing, Kind kind) {
	/** Tambahan damage dan biaya untuk tiap isi sesudah yang pertama. */
	private static final float RICHER = 0.08f;

	public static boolean castable(Thing thing) {
		return thing.isSpell() && !thing.isUltimate();
	}

	/** Tersimpan di setelan pemain, jangan diubah susunannya. */
	public String id() {
		return thing.id() + "/" + kind.id();
	}

	/** @return null kalau tidak dikenal atau tidak sah */
	public static Cast byId(String id) {
		String[] parts = id.split("/", -1);
		Thing thing = parts.length == 2 ? Thing.byId(parts[0]) : null;
		if (thing == null || !castable(thing)) {
			return null;
		}
		for (Kind kind : Kind.values()) {
			if (kind.id().equals(parts[1])) {
				return new Cast(thing, kind);
			}
		}
		return null;
	}

	private float richness() {
		return 1 + RICHER * (thing.atoms().size() - 1);
	}

	public int price() {
		return Math.min(Vitals.MAX, Math.round(kind.mana * richness()));
	}

	/** Jeda sebelum sihir yang sama bisa dipakai lagi, dalam tick. */
	public int rest() {
		return kind.rest;
	}

	float damage() {
		return kind.damage * richness();
	}

	private static Element look(Atom atom) {
		return switch (atom) {
			case FIRE -> Element.FIRE;
			case WATER -> Element.WATER;
			case EARTH -> Element.STONE;
			case WIND -> Element.WIND;
			case LIGHT -> Element.HOLY;
			case DARK -> Element.SHADOW;
			default -> throw new IllegalArgumentException(atom.name());
		};
	}

	/** Rupa dan keunggulannya, paling banyak dua: listrik dan tanaman dulu kalau ada di dalamnya, lalu elemen yang paling banyak. */
	private List<Element> looks() {
		List<Atom> left = new ArrayList<>(thing.atoms());
		List<Element> looks = new ArrayList<>();
		if (left.contains(Atom.WIND) && left.contains(Atom.LIGHT)) {
			looks.add(Element.STORM);
			left.remove(Atom.WIND);
			left.remove(Atom.LIGHT);
		}
		if (left.contains(Atom.WATER) && left.contains(Atom.EARTH)) {
			looks.add(Element.SPIRIT);
			left.remove(Atom.WATER);
			left.remove(Atom.EARTH);
		}
		left.stream().distinct().sorted(Comparator.comparingInt(a -> -Collections.frequency(left, a))).map(Cast::look).forEach(looks::add);
		return looks;
	}

	public Element first() {
		return looks().getFirst();
	}

	/** @return null kalau hanya satu */
	public Element second() {
		List<Element> looks = looks();
		return looks.size() > 1 ? looks.get(1) : null;
	}

	public Component name() {
		return Component.translatable("mineadd.fuse.kind." + kind.name().toLowerCase(Locale.ROOT) + ".name", thing.name());
	}
}
