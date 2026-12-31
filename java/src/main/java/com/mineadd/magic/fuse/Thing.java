package com.mineadd.magic.fuse;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.minecraft.network.chat.Component;

/**
 * Sihir, skill, atau combo yang bisa ditemukan. Dikenali dari isinya saja, jadi urutan dan cara menggabungnya tidak berpengaruh.
 * Tidak ada daftar yang ditulis tangan; semuanya dihitung dari {@link Atom}.
 */
public record Thing(List<Atom> atoms) {
	/** Isi terbanyak. Sihir yang isinya tepat ULTIMATE hanya bisa jadi ultimate. */
	public static final int ULTIMATE = 5, SKILL = 4, COMBO = 4;
	/** Yang isinya lebih dari dua tapi punya nama sendiri, dari prompt-sihir-gabungan.md bagian 2.7. */
	static final Set<String> NAMED = Set.of("water+earth+wind", "water+earth+earth", "water+water+earth", "water+water+earth+earth+earth");

	/** Alasan dua benda tidak bisa digabung. */
	public enum Problem {
		UNSTABLE, INERT;

		public Component text() {
			return Component.translatable("mineadd.fuse.problem." + name().toLowerCase(Locale.ROOT));
		}
	}

	public Thing {
		atoms = atoms.stream().sorted().toList();
		if (atoms.isEmpty()) {
			throw new IllegalArgumentException("Benda tanpa isi");
		}
	}

	public static Thing of(Atom... atoms) {
		return new Thing(List.of(atoms));
	}

	/** @return null kalau ada isi yang tidak dikenal atau isinya melewati batas */
	public static Thing byId(String id) {
		List<Atom> atoms = Stream.of(id.split("\\+", -1)).map(Atom::of).toList();
		if (atoms.contains(null)) {
			return null;
		}
		Thing thing = new Thing(atoms);
		return thing.fits() ? thing : null;
	}

	/** Tersimpan di dunia pemain. */
	public String id() {
		return atoms.stream().map(Atom::id).collect(Collectors.joining("+"));
	}

	private int elements() {
		return (int) atoms.stream().filter(a -> a.spell).count();
	}

	public boolean isSpell() {
		return elements() == atoms.size();
	}

	public boolean isSkill() {
		return elements() == 0;
	}

	public boolean isCombo() {
		return !isSpell() && !isSkill();
	}

	public boolean isUltimate() {
		return isSpell() && atoms.size() == ULTIMATE;
	}

	private boolean fits() {
		return atoms.size() <= (isSpell() ? ULTIMATE : isSkill() ? SKILL : COMBO);
	}

	/** @return null kalau boleh digabung */
	public Problem problem(Thing other) {
		if (isCombo() || other.isCombo()) {
			return Problem.INERT;
		}
		return join(other).fits() ? null : Problem.UNSTABLE;
	}

	/** Hanya sah kalau {@link #problem} null. */
	public Thing join(Thing other) {
		return new Thing(Stream.concat(atoms.stream(), other.atoms.stream()).toList());
	}

	/** Semua yang isinya elemen saja (spell) atau gerakan saja, dari yang isinya paling sedikit. */
	public static List<Thing> all(boolean spell) {
		List<Thing> all = new ArrayList<>(), last = List.of();
		for (int size = 1; size <= (spell ? ULTIMATE : SKILL); size++) {
			List<Thing> next = new ArrayList<>();
			for (Atom atom : spell ? Atom.ELEMENTS : Atom.MOTIONS) {
				if (size == 1) {
					next.add(of(atom));
				}
				for (Thing base : last) {
					if (base.atoms.getLast().compareTo(atom) <= 0) {
						next.add(base.join(of(atom)));
					}
				}
			}
			all.addAll(next);
			last = next;
		}
		return all;
	}

	public static List<Thing> combos() {
		List<Thing> spells = all(true);
		return all(false).stream().flatMap(skill -> spells.stream().filter(spell -> skill.problem(spell) == null).map(skill::join)).toList();
	}

	/** Ada dua benda di have yang gabungannya persis ini. */
	public boolean reachable(Predicate<Thing> have) {
		return pair(have) != null;
	}

	/** @return dua benda di have yang gabungannya persis ini, null kalau tidak ada */
	List<Thing> pair(Predicate<Thing> have) {
		for (int mask = 1; mask < (1 << atoms.size()) - 1; mask += 2) {
			List<Atom> in = new ArrayList<>(), out = new ArrayList<>();
			for (int i = 0; i < atoms.size(); i++) {
				((mask >> i & 1) == 1 ? in : out).add(atoms.get(i));
			}
			Thing a = new Thing(in), b = new Thing(out);
			if (a.problem(b) == null && have.test(a) && have.test(b)) {
				return List.of(a, b);
			}
		}
		return null;
	}

	/** Seberapa besar bagian dari isinya yang bisa disusun jadi benda lain itu, 0 sampai 1. */
	float share(Thing small) {
		int times = small.atoms.stream().distinct().mapToInt(a -> Collections.frequency(atoms, a) / Collections.frequency(small.atoms, a)).min().orElse(0);
		return (float) times * small.atoms.size() / atoms.size();
	}

	/** Bagian combo yang elemen atau gerakannya saja. */
	public Thing part(boolean spell) {
		return new Thing(atoms.stream().filter(a -> a.spell == spell).toList());
	}

	private Component pair(int a, int b) {
		return new Thing(List.of(atoms.get(a), atoms.get(b))).name();
	}

	/**
	 * Isi satu, dua, dan yang di {@link #NAMED} bernama sendiri. Sisanya disusun dari nama pasangan di dalamnya, sehingga selalu ada dan tidak pernah
	 * kembar.
	 */
	public Component name() {
		if (isCombo()) {
			return Component.translatable("mineadd.fuse.combo", part(false).name(), part(true).name());
		}
		int size = atoms.size();
		if (size <= 2 || NAMED.contains(id())) {
			return Component.translatable("mineadd.fuse." + id());
		}
		if (atoms.stream().distinct().count() == 1) {
			return Component.translatable("mineadd.fuse.pure", of(atoms.getFirst()).name(), List.of("III", "IV", "V").get(size - 3));
		}
		return switch (size) {
			case 3 -> Component.translatable("mineadd.fuse.three", pair(0, 2), atoms.get(1).trait());
			case 4 -> Component.translatable("mineadd.fuse.four", pair(0, 2), pair(1, 3));
			default -> Component.translatable("mineadd.fuse.five", pair(0, 3), pair(1, 4), atoms.get(2).trait());
		};
	}

	/** Rata-rata warna elemen di dalamnya menurut jumlahnya; skill murni abu-abu terang. */
	public int color() {
		switch (id()) { // warna khusus dari prompt-sihir-gabungan.md bagian 2.7
			case "water+earth": return 0x4FB83C;
			case "water+earth+wind": return 0xA6E85A;
			case "water+earth+earth": return 0x8A9A3E;
			case "water+water+earth+earth+earth": return 0x2FA548;
			case "wind+light": return 0xF4F08A;
			default:
		}
		List<Atom> atoms = isSkill() ? this.atoms : part(true).atoms;
		int red = 0, green = 0, blue = 0;
		for (Atom atom : atoms) {
			int color = atom.color();
			red += color >> 16 & 255;
			green += color >> 8 & 255;
			blue += color & 255;
		}
		return red / atoms.size() << 16 | green / atoms.size() << 8 | blue / atoms.size();
	}
}
