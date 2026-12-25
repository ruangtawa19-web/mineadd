package com.mineadd.magic;

import com.mineadd.Mineadd;
import com.mineadd.level.Levels;
import com.mineadd.magic.art.Rank;
import java.util.Locale;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TieredItem;

/** Rank senjata dan rank musuh, D sampai SSS, untuk diadu saat menangkis. Senjata tidak naik rank: untuk itu buat senjata yang lebih baik. */
public final class Grade {
	/** Setara level berapa monster mulai masuk C, B, A, S, SS, SSS. Masih tebakan. */
	private static final int[] FOE = {5, 12, 22, 35, 55, 80};
	@SuppressWarnings("unchecked")
	private static final TagKey<Item>[] TAGS = new TagKey[Rank.values().length];

	static {
		for (Rank rank : Rank.values()) {
			TAGS[rank.ordinal()] = TagKey.create(Registries.ITEM, Mineadd.id("rank/" + rank.name().toLowerCase(Locale.ROOT)));
		}
	}

	private Grade() {}

	/** Tag mineadd:rank/... menang; tanpa tag ditebak dari bahannya, jadi senjata mod lain ikut. */
	public static Rank of(ItemStack stack) {
		for (int i = TAGS.length - 1; i >= 0; i--) {
			if (stack.is(TAGS[i])) {
				return Rank.values()[i];
			}
		}
		float bonus = stack.getItem() instanceof TieredItem item ? item.getTier().getAttackDamageBonus() : 0;
		return bonus >= 4 ? Rank.A : bonus >= 3 ? Rank.B : bonus >= 2 ? Rank.C : Rank.D;
	}

	/** Pemain: senjatanya. Monster: yang lebih tinggi antara kekuatannya dan senjata di tangannya; bos naik satu rank. null (misalnya dispenser) = D. */
	public static Rank of(LivingEntity foe) {
		if (foe == null) {
			return Rank.D;
		}
		int held = of(foe.getMainHandItem()).ordinal(), own = 0;
		if (!(foe instanceof Player)) {
			int strength = Levels.strength(foe);
			while (own < FOE.length && strength >= FOE[own]) {
				own++;
			}
			own += Levels.isBoss(foe) ? 1 : 0;
		}
		return Rank.values()[Math.min(Math.max(held, own), Rank.SSS.ordinal())];
	}
}
