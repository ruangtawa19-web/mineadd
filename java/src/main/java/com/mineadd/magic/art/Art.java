package com.mineadd.magic.art;

import com.mineadd.magic.Vitals;
import com.mineadd.magic.craft.Extra;
import com.mineadd.registry.ModParticles.Element;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import net.minecraft.network.chat.Component;

/** Satu jurus: bentuk dan elemennya. Semua angkanya dihitung dari sini; yang disimpan hanya {@link #id}. */
public record Art(Form form, Element element) {
	public boolean valid() {
		return form.allows(element);
	}

	public static List<Art> all() {
		List<Art> all = new ArrayList<>();
		for (Form form : Form.values()) {
			for (Element element : Element.values()) {
				all.add(new Art(form, element));
			}
		}
		return all.stream().filter(Art::valid).toList();
	}

	private static String id(Element element) {
		return element.name().toLowerCase(Locale.ROOT);
	}

	/** Tersimpan di dunia dan di setelan pemain, jangan diubah susunannya. */
	public String id() {
		return form.id() + "/" + id(element);
	}

	/** @return null kalau tidak dikenal atau tidak sah, termasuk spell lama yang sudah dihapus */
	public static Art byId(String id) {
		String[] parts = id.split("/", -1);
		Form form = Form.byId(parts[0]);
		Element element = parts.length == 2 ? element(parts[1]) : null;
		return form != null && element != null && form.allows(element) ? new Art(form, element) : null;
	}

	private static Element element(String id) {
		return Arrays.stream(Element.values()).filter(e -> id(e).equals(id)).findFirst().orElse(null);
	}

	/** Efek bawaan elemennya. Baja dan Bintang tidak punya, jadi paling murah. */
	public List<Extra> effects() {
		return switch (element) {
			case FIRE -> List.of(Extra.BURN);
			case WATER -> List.of(Extra.PUSH);
			case WIND -> List.of(Extra.LAUNCH);
			case FROST, STONE -> List.of(Extra.CHILL);
			case STORM -> List.of(Extra.HASTE);
			case HOLY -> List.of(Extra.SHIELD);
			case SHADOW -> List.of(Extra.DECAY);
			case SOUL -> List.of(Extra.LEECH);
			case SPIRIT -> List.of(Extra.VENOM);
			case RAGE -> List.of(Extra.WEAKEN);
			case ARCANE, STEEL -> List.of();
		};
	}

	/** Energinya. Efek bawaan dibayar sama seperti di Meja Racik. */
	public int price() {
		float price = form.cost;
		for (Extra extra : effects()) {
			price *= extra.cost;
		}
		return Math.min(Vitals.MAX, Math.round(price));
	}

	public Component name() {
		return Component.translatable("mineadd.craft.name", Component.translatable("mineadd.form." + form.id()), Component.translatable("mineadd.element." + id(element)));
	}
}
