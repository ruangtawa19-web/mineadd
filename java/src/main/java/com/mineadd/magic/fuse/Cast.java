package com.mineadd.magic.fuse;

import com.mineadd.magic.Vitals;
import com.mineadd.magic.Wands;
import com.mineadd.magic.Weapon;
import com.mineadd.registry.ModParticles.Element;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;

/** Sihir, skill, atau combo temuan yang siap dipakai: isinya dan kategorinya. Semua angkanya dihitung dari sini; yang disimpan hanya {@link #id}. */
public record Cast(Thing thing, Kind kind) {
	/** Ultimate dari lima isi: lebih kuat, dan jedanya sepuluh menit. */
	private static final float FIVE = 1.5f;
	private static final int FIVE_REST = 12000;
	/** Tambahan jeda combo untuk tiap isinya. */
	private static final int COMBO_REST = 20;
	/** Tambahan energi untuk tiap gerakan, dan mana untuk tiap elemen sebuah combo. */
	private static final int MOTION = 8, MOTION_JAB = 4, SPICE = 5;
	/** Nama jeda yang dipakai bersama semua ultimate. */
	static final String ULTIMATE = "ultimate";
	/** Tambahan damage dan biaya untuk tiap isi sesudah yang pertama. */
	private static final float RICHER = 0.08f;

	/** Kategori yang bisa dipakai isi ini. Sihir dari lima isi hanya bisa jadi ultimate. */
	public static List<Kind> kinds(Thing thing) {
		return thing.isUltimate() ? List.of(Kind.ULTIMATE) : Kind.of(thing.isSpell() ? Kind.Of.SPELL : thing.isSkill() ? Kind.Of.SKILL : Kind.Of.COMBO);
	}

	/** Tersimpan di setelan pemain, jangan diubah susunannya. */
	public String id() {
		return thing.id() + "/" + kind.id();
	}

	/** @return null kalau tidak dikenal atau tidak sah */
	public static Cast byId(String id) {
		String[] parts = id.split("/", -1);
		Thing thing = parts.length == 2 ? Thing.byId(parts[0]) : null;
		if (thing == null) {
			return null;
		}
		for (Kind kind : kinds(thing)) {
			if (kind.id().equals(parts[1])) {
				return new Cast(thing, kind);
			}
		}
		return null;
	}

	private float richness() {
		return 1 + RICHER * (thing.atoms().size() - 1);
	}

	/** Bagian sihirnya; null untuk skill murni. */
	Thing essence() {
		return thing.isSkill() ? null : thing.part(true);
	}

	private int motions() {
		return thing.isSpell() ? 0 : thing.part(false).atoms().size();
	}

	/** Bendanya cocok: tongkat untuk sihir, senjata apa saja atau tongkat untuk yang bergerak. */
	public boolean holds(Player player) {
		return Wands.holds(player) || !thing.isSpell() && Weapon.of(player.getMainHandItem()) != null;
	}

	/** Energinya. Gerakan yang lebih panjang lebih melelahkan. */
	public int energy() {
		return Math.min(Vitals.MAX, kind.isUltimate() ? kind.energy : kind.energy + motions() * (kind == Kind.JAB ? MOTION_JAB : MOTION));
	}

	/** Mananya. */
	public int price() {
		if (thing.isSkill()) {
			return 0;
		}
		if (thing.isCombo()) {
			return kind.isUltimate() ? kind.mana : kind.mana + SPICE * essence().atoms().size();
		}
		return Math.min(Vitals.MAX, Math.round(kind.mana * richness()));
	}

	/** Jeda sebelum bisa dipakai lagi, dalam tick. */
	public int rest() {
		return thing.isUltimate() ? FIVE_REST : thing.isCombo() && !kind.isUltimate() ? kind.rest + COMBO_REST * thing.atoms().size() : kind.rest;
	}

	public boolean isUltimate() {
		return kind.isUltimate();
	}

	/** Nama jeda yang dimulai saat dipakai: tiap sihir sendiri-sendiri, combo mengunci kedua penyusunnya, semua ultimate bersama. */
	public List<String> locks() {
		return isUltimate() ? List.of(ULTIMATE) : thing.isCombo() ? List.of(thing.part(false).id(), thing.part(true).id()) : List.of(id());
	}

	/** Nama semua jeda yang harus habis dulu: miliknya sendiri, dan milik isinya yang habis dipakai di dalam combo. */
	public List<String> waits() {
		return isUltimate() || thing.isCombo() ? locks() : List.of(id(), thing.id());
	}

	float damage() {
		return kind.damage * richness() * (thing.isUltimate() ? FIVE : 1);
	}

	public static Element look(Atom atom) {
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
		if (thing.isSkill()) {
			return List.of(Element.STEEL);
		}
		List<Atom> left = new ArrayList<>(essence().atoms());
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
		if (thing.isUltimate()) {
			return thing.name();
		}
		return Component.translatable("mineadd.fuse.kind." + kind.name().toLowerCase(Locale.ROOT) + ".name", thing.name());
	}
}
