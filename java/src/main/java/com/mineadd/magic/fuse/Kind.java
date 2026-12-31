package com.mineadd.magic.fuse;

import java.util.Locale;
import net.minecraft.network.chat.Component;

/**
 * Kategori sihir: menentukan bentuknya dan siapa yang kena; isinya menentukan sifatnya. Semua angkanya masih tebakan.
 * Namanya tersimpan di setelan pemain: boleh menambah di akhir, jangan menghapus atau mengganti nama.
 */
public enum Kind {
	// gerakan pemain, mana, jeda dalam tick, damage sekali kena, ukuran dalam blok
	BASIC("staff1", 5, 0, 6, 0.4f),
	DAMAGE("lance", 22, 60, 18, 1.8f),
	AOE("nova", 30, 120, 15, 4),
	AREA("storm", 36, 240, 5, 4),
	BUFF("ward", 30, 600, 0, 8),
	HEAL("mend", 35, 300, 0, 8),
	GUARD("ward", 30, 300, 0, 4),
	STUN("quake", 28, 200, 5, 3.5f),
	DOMAIN("quake", 60, 1200, 3, 8),
	SUMMON("mend", 45, 900, 5, 1.2f),
	/** Jedanya dipakai bersama semua ultimate. */
	ULTIMATE("comet", 85, 3600, 35, 9);

	/** Nama gerakannya di client/anim/Moves. */
	final String move;
	final int mana, rest;
	final float damage, size;

	Kind(String move, int mana, int rest, float damage, float size) {
		this.move = move;
		this.mana = mana;
		this.rest = rest;
		this.damage = damage;
		this.size = size;
	}

	public String id() {
		return name().toLowerCase(Locale.ROOT);
	}

	public Component title() {
		return Component.translatable("mineadd.fuse.kind." + id());
	}

	public Component description() {
		return Component.translatable("mineadd.fuse.kind." + id() + ".desc");
	}
}
