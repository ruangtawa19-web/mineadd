package com.mineadd.magic;

import com.mineadd.Balance;
import com.mineadd.net.VitalsPayload;
import com.mineadd.rune.RuneEffects;
import com.mineadd.rune.Stat;
import java.util.Map;
import java.util.WeakHashMap;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/** Mana dan energi satu pemain, dan tempo serangannya. Dihitung di server; client hanya menampilkan. Penuh lagi tiap kali pemain masuk atau hidup kembali. */
public final class Vitals {
	public static final int MAX = 100;
	private static final Map<ServerPlayer, Vitals> ALL = new WeakHashMap<>();

	private float mana = MAX, energy = MAX;
	/** Sisa tick sebelum energi mulai pulih lagi. */
	private int tired;
	/** Sisa tick kebal, dari menghindar atau baru bangkit. */
	private int safe;
	/** Sisa tick gerakan serangan dan gerakan menghindar. Terpisah, supaya pemain selalu bisa menghindar di tengah serangan. */
	private int attacking, evading;
	/** Sisa tick sebelum tombol makan cepat bisa dipakai lagi. */
	private int meal;
	private Skill last;
	private VitalsPayload sent;

	private Vitals() {}

	public static Vitals of(ServerPlayer player) {
		return ALL.computeIfAbsent(player, p -> new Vitals());
	}

	public static void clearAll() {
		ALL.clear();
	}

	public static void tickAll(MinecraftServer server) {
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			of(player).tick(player);
		}
	}

	private void tick(ServerPlayer player) {
		mana = Math.min(MAX, mana + (Balance.MANA_REGEN + RuneEffects.of(player, Stat.MANA)) / 20);
		if (tired > 0) {
			tired--;
		} else {
			energy = Math.min(MAX, energy + Balance.ENERGY_REGEN / 20);
		}
		if (safe > 0) {
			safe--;
		}
		boolean ended = attacking == 1 || evading == 1;
		attacking = Math.max(0, attacking - 1);
		evading = Math.max(0, evading - 1);
		meal = Math.max(0, meal - 1);
		// Client menghitung temponya sendiri, jadi cukup dikirim saat angkanya berubah dan paling sering 5 kali sedetik
		if (sent == null || ended || player.tickCount % 4 == 0 && ((int) mana != sent.mana() || (int) energy != sent.energy())) {
			sync(player);
		}
	}

	private void sync(ServerPlayer player) {
		if (ServerPlayNetworking.canSend(player, VitalsPayload.TYPE)) {
			sent = new VitalsPayload((int) mana, (int) energy, attacking, evading, meal);
			ServerPlayNetworking.send(player, sent);
		}
	}

	public boolean ready(ServerPlayer player, Skill skill) {
		return (skill.evades() ? evading : attacking) <= 0 && affords(player, skill.mana, skill.energy);
	}

	private boolean affords(ServerPlayer player, int manaCost, int energyCost) {
		return player.getAbilities().instabuild || mana >= manaCost && energy >= energyCost;
	}

	/** Bayar dan mulai gerakannya. @return false kalau belum siap; tidak ada yang terpotong */
	public boolean spend(ServerPlayer player, Skill skill) {
		if (!ready(player, skill)) {
			return false;
		}
		take(player, skill.mana, skill.energy);
		if (skill.evades()) {
			evading = skill == Skill.PARRY ? Balance.PARRY_REST : Balance.TEMPO;
		} else {
			attacking = Balance.TEMPO;
		}
		last = skill;
		sync(player);
		return true;
	}

	/** Bayar serangan yang bukan Skill: racikan dan tongkat elemen. ticks = lama gerakannya. @return false kalau kurang atau masih bergerak; tidak ada yang terpotong */
	public boolean pay(ServerPlayer player, int manaCost, int energyCost, int ticks) {
		if (busy() || !affords(player, manaCost, energyCost)) {
			return false;
		}
		take(player, manaCost, energyCost);
		attacking = ticks;
		sync(player);
		return true;
	}

	private void take(ServerPlayer player, int manaCost, int energyCost) {
		if (!player.getAbilities().instabuild) {
			mana -= manaCost;
			energy -= energyCost;
			if (energyCost > 0) {
				tired = Balance.ENERGY_REST;
			}
		}
	}

	/** Gerakan serangan sebelumnya belum selesai. */
	public boolean busy() {
		return attacking > 0;
	}

	/** Gerakan yang sedang berjalan jadi lebih panjang. */
	public void busy(ServerPlayer player, int ticks) {
		if (ticks > attacking) {
			attacking = ticks;
			sync(player);
		}
	}

	/** Mulai jeda makan cepat. @return false kalau jeda sebelumnya belum habis */
	public boolean eat(ServerPlayer player) {
		if (meal > 0) {
			return false;
		}
		meal = Balance.MEAL_REST;
		sync(player);
		return true;
	}

	/** Menahan yang terlalu kuat: energi terkuras, paling banyak sampai habis. */
	void strain(ServerPlayer player, float amount) {
		energy = player.getAbilities().instabuild ? energy : Math.max(0, energy - amount);
		sync(player);
	}

	/** Tangkisan berhasil: energi kembali dan bisa langsung bergerak lagi. */
	void reward(ServerPlayer player, float amount) {
		energy = Math.min(MAX, energy + amount);
		tired = 0;
		rest();
		sync(player);
	}

	/** Bisa langsung menyerang dan menghindar lagi. */
	public void rest() {
		attacking = evading = 0;
	}

	/** Tenaga untuk satu pukulan senjata. @return false kalau kurang; tidak ada yang terpotong */
	public boolean swing(ServerPlayer player, int cost) {
		if (player.getAbilities().instabuild) {
			return true;
		}
		if (energy < cost) {
			return false;
		}
		energy -= cost;
		return true;
	}

	/** Skill terakhir yang keluar, null kalau belum ada. */
	public Skill last() {
		return last;
	}

	/** Semuanya penuh dan semua skill siap. */
	public void refill() {
		mana = energy = MAX;
		rest();
		last = null;
		sent = null;
	}

	public void gainMana(float amount) {
		mana = Math.min(MAX, mana + amount);
	}

	public void gainEnergy(float amount) {
		energy = Math.min(MAX, energy + amount);
	}

	/** Habiskan sebagian mana, misalnya saat tumbang. */
	public void capMana(float most) {
		mana = Math.min(mana, most);
	}

	public void protect(int ticks) {
		safe = Math.max(safe, ticks);
	}

	public boolean isSafe() {
		return safe > 0;
	}

	public float mana() {
		return mana;
	}

	public float energy() {
		return energy;
	}
}
