package com.mineadd.furnace;

import com.mineadd.magic.fuse.Atom;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/** Satu paduan: satu sampai tiga bahan dasar tanpa urutan, ditambah satu esensi atau tidak sama sekali. Essence null = tanpa esensi. */
public record Alloy(List<Base> bases, Atom essence) {
	public static final int MOST = 3;
	/** Semua paduan yang ada, dengan urutan tetap. */
	public static final List<Alloy> ALL = all();
	private static final Map<String, Alloy> BY_ID = ALL.stream().collect(Collectors.toUnmodifiableMap(Alloy::id, a -> a));
	public static final Codec<Alloy> CODEC = Codec.STRING.comapFlatMap(id -> {
		Alloy alloy = byId(id);
		return alloy == null ? DataResult.error(() -> "paduan tidak dikenal: " + id) : DataResult.success(alloy);
	}, Alloy::id);
	public static final StreamCodec<ByteBuf, Alloy> STREAM_CODEC = ByteBufCodecs.STRING_UTF8.map(Alloy::byId, Alloy::id);

	public Alloy {
		if (bases.isEmpty() || bases.size() > MOST || essence != null && !essence.spell) {
			throw new IllegalArgumentException(bases + " " + essence);
		}
		bases = bases.stream().sorted().toList();
	}

	private static List<Alloy> all() {
		List<Alloy> all = new ArrayList<>();
		List<Atom> essences = new ArrayList<>(Atom.ELEMENTS);
		essences.addFirst(null);
		List<List<Base>> layer = List.of(List.of());
		for (int size = 1; size <= MOST; size++) {
			List<List<Base>> next = new ArrayList<>();
			for (List<Base> smaller : layer) {
				for (Base base : Base.values()) {
					if (smaller.isEmpty() || smaller.getLast().compareTo(base) <= 0) {
						List<Base> bigger = new ArrayList<>(smaller);
						bigger.add(base);
						next.add(bigger);
					}
				}
			}
			next.forEach(bases -> essences.forEach(e -> all.add(new Alloy(bases, e))));
			layer = next;
		}
		return List.copyOf(all);
	}

	/** Isi tungku apa adanya. @return null kalau kosong atau melanggar aturannya: lebih dari tiga bahan atau lebih dari satu esensi */
	public static Alloy of(Collection<Base> bases, Collection<Atom> essences) {
		return bases.isEmpty() || bases.size() > MOST || essences.size() > 1 ? null : new Alloy(List.copyOf(bases), essences.stream().findFirst().orElse(null));
	}

	/** Seperti "iron+gold" atau "iron+iron+gold/fire". */
	public String id() {
		return bases.stream().map(Base::id).collect(Collectors.joining("+")) + (essence == null ? "" : "/" + essence.id());
	}

	/** @return null kalau tidak dikenal */
	public static Alloy byId(String id) {
		return BY_ID.get(id);
	}

	public int tier() {
		return bases.stream().mapToInt(b -> b.tier).max().orElseThrow();
	}

	public int count(Base base) {
		return (int) bases.stream().filter(b -> b == base).count();
	}

	private List<Base> kinds() {
		return bases.stream().distinct().toList();
	}

	/** Warna bahannya dirata-rata. */
	public int color() {
		int[] sum = new int[3];
		for (Base base : bases) {
			for (int i = 0; i < 3; i++) {
				sum[i] += base.color >> 16 - i * 8 & 0xFF;
			}
		}
		return sum[0] / bases.size() << 16 | sum[1] / bases.size() << 8 | sum[2] / bases.size();
	}

	/** Kilaunya: warna esensi, atau warna paduannya yang lebih terang. */
	public int shine() {
		if (essence != null) {
			return essence.color();
		}
		int c = color(), out = 0;
		for (int shift = 16; shift >= 0; shift -= 8) {
			int part = c >> shift & 0xFF;
			out |= part + (255 - part) * 3 / 5 << shift;
		}
		return out;
	}

	/** Seperti "Paduan Besi Ganda Emas Berapi". */
	public Component name() {
		MutableComponent words = Component.empty();
		for (Base base : kinds()) {
			words.append(words.getSiblings().isEmpty() ? "" : " ");
			int count = count(base);
			words.append(count == 1 ? base.word() : Component.translatable("mineadd.alloy.times." + count, base.word()));
		}
		Component plain = Component.translatable(kinds().size() == 1 ? "mineadd.alloy.pure" : "mineadd.alloy.mixed", words);
		return essence == null ? plain : Component.translatable("mineadd.alloy.charged", plain, essence.trait());
	}

	/** Isi tooltip: tingkat, sifat tiap bahan, dan elemennya. */
	public List<Component> lines() {
		List<Component> lines = new ArrayList<>();
		lines.add(Component.translatable("mineadd.alloy.tier", tier()).withStyle(ChatFormatting.GOLD));
		for (Base base : kinds()) {
			lines.add(Component.empty().append(base.trait()).append(" " + "I".repeat(count(base))).withStyle(s -> s.withColor(base.color)));
		}
		if (essence != null) {
			lines.add(Component.translatable("mineadd.alloy.element", essence.trait()).withStyle(s -> s.withColor(essence.color())));
		}
		return lines;
	}
}
