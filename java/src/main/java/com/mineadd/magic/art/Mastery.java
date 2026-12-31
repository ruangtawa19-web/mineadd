package com.mineadd.magic.art;

import com.mineadd.Balance;
import com.mineadd.Mineadd;
import com.mineadd.entity.boss.HydraPart;
import com.mineadd.level.Levels;
import com.mineadd.magic.Wands;
import com.mineadd.magic.Weapon;
import com.mineadd.magic.craft.Formula;
import com.mineadd.magic.craft.Power;
import com.mineadd.magic.fuse.Practice;
import com.mineadd.net.BannerPayload;
import com.mineadd.registry.ModSounds;
import com.mineadd.showcase.Fx;
import com.mojang.serialization.Codec;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.stream.DoubleStream;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;

/**
 * Berapa kali tiap jurus sudah dipakai dengan sungguh-sungguh; rank-nya dihitung dari situ. Satu pemakaian bernilai paling banyak satu, dan hanya kalau
 * melukai monster yang lahir sendiri, cukup kuat untuk rank sekarang, dan bukan di tempat berburu yang sudah jenuh.
 */
public final class Mastery {
	/** id jurus -> jumlah pemakaian. Id yang tidak dikenal versi ini tetap disimpan. */
	private static final AttachmentType<Map<String, Integer>> SAVED = AttachmentRegistry.<Map<String, Integer>>builder()
			.persistent(Codec.unboundedMap(Codec.STRING, Codec.INT)).copyOnDeath().buildAndRegister(Mineadd.id("jurus"));
	/** Di monsternya: pemain dan jurus -> berapa kali ia sudah dihitung. Tidak disimpan. */
	private static final AttachmentType<Map<String, Integer>> TAUGHT = AttachmentRegistry.create(Mineadd.id("taught"));

	private Mastery() {}

	static void init() {}

	static Map<String, Integer> all(ServerPlayer player) {
		return player.getAttachedOrElse(SAVED, Map.of());
	}

	static int uses(ServerPlayer player, Art art) {
		return all(player).getOrDefault(art.id(), 0);
	}

	public static Rank rank(ServerPlayer player, Art art) {
		return Rank.of(uses(player, art));
	}

	/**
	 * Pengali damage dari rank dan tongkat, rata-rata jurus terkuat yang bisa dipakai dengan barang bawaannya. Rata-rata beberapa jurus, karena satu
	 * jurus SSS saja belum membuat seluruh serangannya sekuat itu. Paling kecil 1.
	 */
	public static double strength(ServerPlayer player) {
		Set<Weapon> weapons = EnumSet.noneOf(Weapon.class);
		for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
			Weapon weapon = Weapon.of(player.getInventory().getItem(i));
			if (weapon != null) {
				weapons.add(weapon);
			}
		}
		return DoubleStream.concat(Practice.strengths(player).map(d -> Math.max(1, d)), Art.all().stream().mapToDouble(art -> {
			float carried = art.form().spell() ? Wands.best(player, art.first(), art.second()) : weapons.contains(art.form().weapon) ? 1 : 0;
			return Math.max(1, rank(player, art).damage * carried);
		})).boxed().sorted(Comparator.reverseOrder()).limit(Balance.FOE_ARTS).mapToDouble(d -> d).average().orElse(1);
	}

	/** Racikan memakai rank jurus dengan bentuk dan elemen yang sama. Skill racikan belum punya pasangannya. */
	public static Power power(ServerPlayer player, Formula formula) {
		Form form = Form.of(formula.shape());
		return form == null ? Power.PLAIN : power(player, new Art(form, formula.element()));
	}

	static Power power(ServerPlayer player, Art art) {
		Rank rank = rank(player, art);
		float wand = art.form().spell() ? Wands.power(player, art.first(), art.second()) : 1;
		return new Power(rank.damage * wand, rank.size, rank.ticks, art.second(), counter(player, art));
	}

	/** Untuk satu pemakaian: hanya kena pertama yang bernilai. */
	private static Consumer<LivingEntity> counter(ServerPlayer player, Art art) {
		boolean[] counted = {false};
		return e -> {
			if (!counted[0] && worthy(player, art, e)) {
				counted[0] = true;
				add(player, art);
			}
		};
	}

	private static boolean worthy(ServerPlayer player, Art art, LivingEntity victim) {
		LivingEntity mob = victim instanceof HydraPart part && part.owner() != null ? part.owner() : victim;
		if (player.getAbilities().instabuild || player.isSpectator() || Levels.prey(mob) < rank(player, art).foe || Levels.freshness(player, mob) < Balance.RANK_FRESH) {
			return false;
		}
		Map<String, Integer> taught = mob.getAttachedOrCreate(TAUGHT, HashMap::new);
		return taught.merge(player.getUUID() + art.id(), 1, Integer::sum) <= (Levels.isBoss(mob) ? Balance.RANK_PER_BOSS : Balance.RANK_PER_MOB);
	}

	private static void add(ServerPlayer player, Art art) {
		int uses = uses(player, art);
		if (uses >= Rank.SSS.need) {
			return;
		}
		set(player, art, uses + 1);
		Rank now = Rank.of(uses + 1);
		if (now != Rank.of(uses)) {
			announce(player, art.name(), now);
		}
	}

	/** Satu jurus naik rank. */
	public static void announce(ServerPlayer player, Component name, Rank now) {
		Fx.sound(player.level(), player.position(), ModSounds.READY, 1, 0.7f + now.ordinal() * 0.1f);
		Component text = Component.translatable("mineadd.art.up", name, now.name()).withColor(now.color);
		// Judul besar menutupi layar, jadi hanya untuk rank S ke atas
		if (now.compareTo(Rank.S) >= 0 && ServerPlayNetworking.canSend(player, BannerPayload.TYPE)) {
			ServerPlayNetworking.send(player, new BannerPayload(Component.translatable("mineadd.art.rank", now.name()), name, now.color));
		} else {
			player.sendOverlayMessage(text);
		}
	}

	static void set(ServerPlayer player, Art art, int uses) {
		Map<String, Integer> next = new HashMap<>(all(player));
		next.put(art.id(), uses);
		player.setAttached(SAVED, Map.copyOf(next));
		ArtBook.sync(player, Map.of(art.id(), uses));
	}
}
