package com.mineadd.magic.trace;

import com.mojang.serialization.Codec;
import java.util.Locale;
import net.minecraft.world.level.block.state.BlockState;

/** Jenis bekas jurus. Namanya tersimpan di dunia: boleh menambah di akhir, jangan menghapus atau mengganti nama. */
public enum Mark {
	/** Lapisan tipis di atas tanah. */
	FLAME, FROST, SCORCH, SHADE, LITTER, CRACK, MUD,
	/** Mengubah bentuk medannya, jadi tidak pernah muncul di dungeon. PIT tidak punya blok: tanahnya diambil lalu dikembalikan. */
	PIT, TRUNK, CROWN;

	static final Codec<Mark> CODEC = Codec.STRING.xmap(s -> valueOf(s.toUpperCase(Locale.ROOT)), Mark::id);

	public String id() {
		return name().toLowerCase(Locale.ROOT);
	}

	public boolean isFlat() {
		return ordinal() < PIT.ordinal();
	}

	/** Isi bloknya masih seperti yang ditinggalkan bekas ini, belum diganti pemain. */
	boolean isAt(BlockState state) {
		return this == PIT ? state.canBeReplaced() : state.getBlock() instanceof TraceBlock block && block.mark == this;
	}
}
