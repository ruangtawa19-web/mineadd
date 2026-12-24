package com.mineadd.magic.craft;

import com.mineadd.magic.Vitals;
import com.mineadd.registry.ModParticles.Element;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/** Satu racikan: bentuk, elemen, efek tambahan, dan penguat. Hanya data; angka akhirnya selalu dihitung dari sini dan tidak pernah disimpan. */
public record Formula(Shape shape, Element element, List<Extra> extras, List<Boost> boosts) {
	public static final int EXTRAS = 2, BOOSTS = 3;
	/** Elemen yang bisa diracik. Baja tidak ikut karena tidak punya gelombang dan bekas di tanah. */
	public static final List<Element> ELEMENTS = Arrays.stream(Element.values()).filter(e -> e != Element.STEEL).toList();
	public static final Codec<Formula> CODEC = RecordCodecBuilder.create(i -> i.group(
			names(Shape.class).fieldOf("shape").forGetter(Formula::shape),
			names(Element.class).validate(e -> ELEMENTS.contains(e) ? DataResult.success(e) : DataResult.error(() -> "Elemen tidak bisa diracik: " + e)).fieldOf("element").forGetter(Formula::element),
			names(Extra.class).sizeLimitedListOf(EXTRAS).optionalFieldOf("extras", List.of()).forGetter(Formula::extras),
			names(Boost.class).sizeLimitedListOf(BOOSTS).optionalFieldOf("boosts", List.of()).forGetter(Formula::boosts))
			.apply(i, Formula::new));
	public static final StreamCodec<RegistryFriendlyByteBuf, Formula> STREAM_CODEC = ByteBufCodecs.fromCodecWithRegistries(CODEC);

	/** Urutan memilih tidak membedakan racikan. */
	public Formula {
		extras = extras.stream().distinct().sorted().toList();
		boosts = boosts.stream().sorted().toList();
	}

	private static <E extends Enum<E>> Codec<E> names(Class<E> type) {
		return Codec.STRING.comapFlatMap(name -> Arrays.stream(type.getEnumConstants()).filter(e -> id(e).equals(name)).findFirst()
				.map(DataResult::success).orElseGet(() -> DataResult.error(() -> type.getSimpleName() + " tidak dikenal: " + name)), Formula::id);
	}

	public static String id(Enum<?> part) {
		return part.name().toLowerCase(Locale.ROOT);
	}

	public int count(Boost boost) {
		return Collections.frequency(boosts, boost);
	}

	private static float power(float base, int times) {
		return (float) Math.pow(base, times);
	}

	/** Mana atau energi sebelum dibatasi. */
	public int cost() {
		float cost = shape.cost;
		for (Extra extra : extras) {
			cost *= extra.cost;
		}
		for (Boost boost : boosts) {
			cost *= boost.cost;
		}
		return Math.round(cost);
	}

	/** Yang benar-benar dibayar. Racikan lama tidak pernah menjadi mustahil dipakai walaupun rumusnya nanti berubah. */
	public int price() {
		return Math.min(Vitals.MAX, cost());
	}

	/** Damage sekali kena, sebelum elemen dan senjata dihitung. */
	public float damage() {
		return shape.damage * power(Boost.POWER_DAMAGE, count(Boost.POWER));
	}

	/** Semua damage ke satu musuh yang kena penuh, termasuk gemanya. */
	public float total() {
		return damage() * shape.hits * (1 + count(Boost.ECHO) * Boost.ECHO_DAMAGE);
	}

	public float size() {
		return shape.size * power(Boost.WIDE_SIZE, count(Boost.WIDE));
	}

	/** Ikut memanjang dengan biayanya. Energi pulih cepat, jadi untuk skill jedalah yang membatasi. */
	public int cooldown() {
		float heavy = (float) cost() / shape.cost;
		return Math.max(40, Math.round(shape.cooldown * (shape.spell ? 0.5f + heavy / 2 : heavy) * power(Boost.SWIFT_COOLDOWN, count(Boost.SWIFT))));
	}

	public int ticks(Extra extra) {
		return Math.round(extra.ticks * power(Boost.LASTING_TICKS, count(Boost.LASTING)));
	}

	/** Alasan racikan ini tidak boleh dibuat, sebagai kunci terjemahan; null = boleh. */
	public String problem() {
		if (extras.contains(Extra.LAUNCH) && shape == Shape.RISE) {
			return "mineadd.craft.problem.launch"; // bentuknya sendiri sudah melempar ke atas
		}
		if (boosts.contains(Boost.LASTING) && extras.stream().allMatch(e -> e.ticks == 0)) {
			return "mineadd.craft.problem.lasting";
		}
		return cost() > Vitals.MAX ? shape.spell ? "mineadd.craft.problem.mana" : "mineadd.craft.problem.energy" : null;
	}

	public Component name() {
		MutableComponent name = Component.translatable("mineadd.craft.name", Component.translatable("mineadd.shape." + shape.id()), Component.translatable("mineadd.element." + id(element)));
		return boosts.isEmpty() ? name : name.append(" +" + boosts.size());
	}
}
