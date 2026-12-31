package com.mineadd.entity.monster;

import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.animal.wolf.WolfSoundVariant;
import net.minecraft.world.entity.animal.wolf.WolfSoundVariants;

/** Suara serigala biasa. Minecraft menyimpannya per ras, jadi diambil sekali di sini. */
public final class Wolves {
	private static final WolfSoundVariant.WolfSoundSet PLAIN = SoundEvents.WOLF_SOUNDS.get(WolfSoundVariants.SoundSet.CLASSIC).adultSounds();
	public static final SoundEvent GROWL = of(PLAIN.growlSound());
	public static final SoundEvent HURT = of(PLAIN.hurtSound());
	public static final SoundEvent DEATH = of(PLAIN.deathSound());
	/** Lolongan sudah tidak ada di Minecraft, jadi diganti rengekan yang diputar rendah. */
	public static final SoundEvent HOWL = of(PLAIN.whineSound());

	private Wolves() {}

	private static SoundEvent of(Optional<Holder<SoundEvent>> sound) {
		return sound.orElseThrow().value();
	}
}
