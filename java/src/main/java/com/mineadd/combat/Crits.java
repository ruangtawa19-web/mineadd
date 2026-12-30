package com.mineadd.combat;

import com.mineadd.Balance;
import com.mineadd.entity.boss.HydraBoss;
import com.mineadd.entity.boss.HydraPart;
import com.mineadd.registry.ModParticles.Element;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/**
 * Critical dari keadaan musuh, bukan dari untung-untungan. Urutannya: damage penyerang (senjata, skill, level) dikali critical di
 * sini, lalu dikurangi armor. Hanya pukulan pemain; pendamping tidak, supaya lama pertarungan bos tetap terukur.
 */
public final class Crits {
	/** reason null = pukulan biasa. */
	public record Crit(float factor, Flaw reason) {}

	private static final Crit NONE = new Crit(1, null);
	/** Elemen sihir yang pukulannya sedang berjalan, dan apakah mengenai kelemahannya; pengalinya sudah dihitung di Affinity. */
	private static Element element;
	private static boolean weak;

	private Crits() {}

	/** Damage biasa tidak membawa elemennya, jadi dititipkan selama blow berjalan. Hanya dari thread server. */
	public static void withElement(Element of, boolean hitsWeakness, Runnable blow) {
		element = of;
		weak = hitsWeakness;
		try {
			blow.run();
		} finally {
			element = null;
			weak = false;
		}
	}

	public static boolean isFire(DamageSource source) {
		return element == Element.FIRE || source.is(DamageTypeTags.IS_FIRE);
	}

	public static Crit of(LivingEntity victim, DamageSource source) {
		if (victim.level().isClientSide() || !(source.getEntity() instanceof Player player) || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
			return NONE;
		}
		if (victim instanceof HydraBoss boss && boss.isOpen()) {
			return new Crit(1, Flaw.OPENING); // sudah dikali di bosnya sendiri, tiap jendela punya angkanya
		}
		if (victim instanceof HydraPart part && part.isOpen()) {
			return new Crit(Balance.CRIT, Flaw.OPENING);
		}
		Flaw flaw = Flaw.of(victim.getType());
		if (flaw != null && flaw.isOpen(victim, player)) {
			return new Crit(Balance.CRIT, flaw);
		}
		return weak ? new Crit(1, Flaw.ELEMENT) : NONE;
	}
}
