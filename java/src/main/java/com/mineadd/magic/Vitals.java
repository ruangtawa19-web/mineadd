package com.mineadd.magic;

import com.mineadd.Balance;
import com.mineadd.net.VitalsPayload;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/** Mana, energi, dan jeda skill satu pemain. Dihitung di server; client hanya menampilkan. Penuh lagi tiap kali pemain masuk atau hidup kembali. */
public final class Vitals {
	public static final int MAX = 100;
	private static final Map<ServerPlayer, Vitals> ALL = new WeakHashMap<>();

	private float mana = MAX, energy = MAX;
	/** Sisa tick sebelum energi mulai pulih lagi. */
	private int tired;
	/** Sisa tick kebal, dari menghindar atau baru bangkit. */
	private int safe;
	private final int[] cooldown = new int[Skill.values().length];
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
		mana = Math.min(MAX, mana + Balance.MANA_REGEN / 20);
		if (tired > 0) {
			tired--;
		} else {
			energy = Math.min(MAX, energy + Balance.ENERGY_REGEN / 20);
		}
		if (safe > 0) {
			safe--;
		}
		boolean ended = false;
		for (int i = 0; i < cooldown.length; i++) {
			ended |= cooldown[i] > 0 && --cooldown[i] == 0;
		}
		// Client menghitung jedanya sendiri, jadi cukup dikirim saat angkanya berubah dan paling sering 5 kali sedetik
		if (sent == null || ended || player.tickCount % 4 == 0 && ((int) mana != sent.mana() || (int) energy != sent.energy())) {
			sync(player);
		}
	}

	private void sync(ServerPlayer player) {
		if (ServerPlayNetworking.canSend(player, VitalsPayload.TYPE)) {
			sent = new VitalsPayload((int) mana, (int) energy, Arrays.stream(cooldown).boxed().toList());
			ServerPlayNetworking.send(player, sent);
		}
	}

	public boolean ready(ServerPlayer player, Skill skill) {
		return cooldown[skill.ordinal()] <= 0 && (player.getAbilities().instabuild || mana >= skill.mana && energy >= skill.energy);
	}

	/** Bayar dan mulai jedanya. @return false kalau belum siap; tidak ada yang terpotong */
	public boolean spend(ServerPlayer player, Skill skill) {
		if (!ready(player, skill)) {
			return false;
		}
		if (!player.getAbilities().instabuild) {
			mana -= skill.mana;
			energy -= skill.energy;
			if (skill.energy > 0) {
				tired = Balance.ENERGY_REST;
			}
		}
		cooldown[skill.ordinal()] = skill.cooldown;
		sync(player);
		return true;
	}

	/** Bayar tanpa jeda skill, untuk racikan yang menghitung jedanya sendiri. @return false kalau kurang; tidak ada yang terpotong */
	public boolean pay(ServerPlayer player, int manaCost, int energyCost) {
		if (player.getAbilities().instabuild) {
			return true;
		}
		if (mana < manaCost || energy < energyCost) {
			return false;
		}
		mana -= manaCost;
		energy -= energyCost;
		if (energyCost > 0) {
			tired = Balance.ENERGY_REST;
		}
		sync(player);
		return true;
	}

	/** Semuanya penuh dan semua skill siap. */
	public void refill() {
		mana = energy = MAX;
		Arrays.fill(cooldown, 0);
		sent = null;
	}

	public void gainMana(float amount) {
		mana = Math.min(MAX, mana + amount);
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

	public List<Integer> cooldowns() {
		return Arrays.stream(cooldown).boxed().toList();
	}
}
