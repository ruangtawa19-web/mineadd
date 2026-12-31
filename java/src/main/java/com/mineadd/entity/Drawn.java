package com.mineadd.entity;

import net.minecraft.world.phys.AABB;

/** Mob yang gambarnya keluar dari hitbox. Tanpa ini mob hilang begitu hitbox-nya saja yang lewat tepi layar. */
public interface Drawn {
	/** Kotak yang benar-benar tergambar, dilebarkan dari hitbox-nya. */
	AABB drawnBox(AABB body);
}
