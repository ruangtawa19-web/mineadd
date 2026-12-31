package com.mineadd.rune;

import com.mineadd.furnace.Base;
import com.mineadd.magic.fuse.Atom;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;

/** Satu rune: satu sampai empat bahan tanpa urutan, dengan paling sedikit satu esensi atau satu katalis. catalyst = item dari mob, null = tanpa. */
public record Rune(List<Atom> essences, List<Base> powders, Identifier catalyst) {
	public static final int MOST = 4;
	/** Rune tanpa katalis, dan tambahannya untuk tiap katalis; dihitung ulang di RuneTests. */
	private static final int PLAIN = 2565, EACH = 680;
	public static final Codec<Rune> CODEC = Codec.STRING.comapFlatMap(id -> {
		Rune rune = byId(id);
		return rune == null ? DataResult.error(() -> "rune tidak dikenal: " + id) : DataResult.success(rune);
	}, Rune::id);
	public static final StreamCodec<ByteBuf, Rune> STREAM_CODEC = ByteBufCodecs.STRING_UTF8.map(Rune::byId, Rune::id);

	public Rune {
		essences = essences.stream().sorted().toList();
		powders = powders.stream().sorted().toList();
		int size = essences.size() + powders.size() + (catalyst == null ? 0 : 1);
		if (size > MOST || essences.isEmpty() && catalyst == null || essences.stream().anyMatch(a -> !a.spell)) {
			throw new IllegalArgumentException(essences + " " + powders + " " + catalyst);
		}
	}

	/** @return null kalau melanggar aturan: serbuk saja, dua katalis, atau lebih dari empat bahan */
	public static Rune of(Collection<Atom> essences, Collection<Base> powders, Collection<Identifier> catalysts) {
		return catalysts.size() > 1 || essences.isEmpty() && catalysts.isEmpty() || essences.size() + powders.size() + catalysts.size() > MOST ? null
				: new Rune(List.copyOf(essences), List.copyOf(powders), catalysts.stream().findFirst().orElse(null));
	}

	/** Rune yang bisa dibuat kalau katalisnya sebanyak ini. */
	public static int count(int catalysts) {
		return PLAIN + EACH * catalysts;
	}

	/** Seperti "fire+fire+iron" atau "fire+iron/mineadd:hound_fang". */
	public String id() {
		List<String> parts = new ArrayList<>();
		essences.forEach(e -> parts.add(e.id()));
		powders.forEach(p -> parts.add(p.id()));
		return String.join("+", parts) + (catalyst == null ? "" : "/" + catalyst);
	}

	/** Katalis yang sudah tidak ada di daftar tetap diterima, supaya rune lama tidak hilang. @return null kalau tidak dikenal */
	public static Rune byId(String id) {
		int cut = id.indexOf('/');
		Identifier catalyst = cut < 0 ? null : Identifier.tryParse(id.substring(cut + 1));
		if (cut >= 0 && catalyst == null) {
			return null;
		}
		List<Atom> essences = new ArrayList<>();
		List<Base> powders = new ArrayList<>();
		for (String part : Arrays.stream((cut < 0 ? id : id.substring(0, cut)).split("\\+")).filter(s -> !s.isEmpty()).toList()) {
			Atom atom = Atom.of(part);
			Base base = Base.byId(part);
			if (atom != null && atom.spell) {
				essences.add(atom);
			} else if (base != null) {
				powders.add(base);
			} else {
				return null;
			}
		}
		return of(essences, powders, catalyst == null ? List.of() : List.of(catalyst));
	}

	private static <T> void words(MutableComponent all, List<T> parts, java.util.function.Function<T, Component> word) {
		for (T part : parts.stream().distinct().toList()) {
			long count = parts.stream().filter(p -> p == part).count();
			all.append(" ").append(count == 1 ? word.apply(part) : Component.translatable("mineadd.alloy.times." + count, word.apply(part)));
		}
	}

	/** Seperti "Rune Api Ganda Besi: Taring Anjing Bara". */
	public Component name() {
		MutableComponent all = Component.translatable("mineadd.rune.name");
		words(all, essences, a -> Component.translatable("mineadd.fuse." + a.id()));
		words(all, powders, Base::word);
		return catalyst == null ? all : all.append(essences.isEmpty() && powders.isEmpty() ? " " : ": ").append(BuiltInRegistries.ITEM.getOptional(catalyst)
				.map(item -> (Component) Component.translatable(item.getDescriptionId())).orElse(Component.literal(catalyst.getPath())));
	}

	/** Warna batunya: dari serbuk, atau abu-abu batu. */
	public int stone() {
		return powders.isEmpty() ? 0x8E94A8 : mix(powders.stream().mapToInt(p -> p.color).toArray());
	}

	/** Warna ukirannya: dari esensi. */
	public int glyph() {
		return essences.isEmpty() ? 0xE8E6F0 : mix(essences.stream().mapToInt(Atom::color).toArray());
	}

	/** Warna uratnya: dari elemen katalis, atau sewarna batunya kalau tanpa katalis. */
	public int vein() {
		RuneRules.Catalyst from = RuneRules.catalyst(this);
		return from == null ? stone() : from.element().color();
	}

	private static int mix(int[] colors) {
		int out = 0;
		for (int shift = 16; shift >= 0; shift -= 8) {
			int at = shift;
			out |= Arrays.stream(colors).map(c -> c >> at & 0xFF).sum() / colors.length << shift;
		}
		return out;
	}
}
