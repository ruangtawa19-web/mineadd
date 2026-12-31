package com.mineadd.cooking;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import java.util.Arrays;
import java.util.Locale;
import net.minecraft.network.chat.Component;

/**
 * Cara masak, ditentukan alatnya. Pisau tidak memakai api. Alat baru ditambah di akhir.
 * Nama dan urutannya tersimpan di item pemain dan di stasiun: jangan menghapus, mengganti nama, atau menukar urutannya.
 */
public enum Method {
	BOIL(Tool.POT, "rebus"), FRY(Tool.WOK, "goreng"), GRILL(Tool.GRILL, "panggang"), STEAM(Tool.STEAMER, "kukus"), CUT(Tool.KNIFE, "iris");

	static final Codec<Method> CODEC = Codec.STRING.comapFlatMap(id -> byId(id) == null ? DataResult.error(() -> "cara masak tidak dikenal: " + id) : DataResult.success(byId(id)), Method::id);
	public final Tool tool;
	/** Bagian id itemnya: hidangan_rebus, dan seterusnya. */
	public final String word;

	Method(Tool tool, String word) {
		this.tool = tool;
		this.word = word;
	}

	public boolean hot() {
		return this != CUT;
	}

	public String id() {
		return name().toLowerCase(Locale.ROOT);
	}

	public Component title() {
		return Component.translatable("mineadd.method." + id());
	}

	static Method byId(String id) {
		return Arrays.stream(values()).filter(m -> m.id().equals(id)).findFirst().orElse(null);
	}

	/** @return null kalau alat ini hanya pembantu */
	static Method of(Tool tool) {
		return Arrays.stream(values()).filter(m -> m.tool == tool).findFirst().orElse(null);
	}
}
