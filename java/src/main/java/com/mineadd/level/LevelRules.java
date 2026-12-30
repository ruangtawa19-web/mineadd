package com.mineadd.level;

import com.mineadd.entity.GravewardenEntity;
import com.mineadd.entity.boss.HydraBoss;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalEntityTypeTags;
import net.minecraft.core.Holder;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.DefaultAttributes;

/**
 * Semua angka level pemain, masih tebakan. Level 1 sama persis dengan kekuatan pemain sebelum ada level, dan level n kira-kira
 * sepadan dengan lantai n dungeon seratus lantai.
 */
public final class LevelRules {
	public static final int MAX = 100;

	// Yang didapat pemain
	/** Tambahan damage (semua sumber: senjata, spell, skill) dan kecepatan jalan tiap level. Di level 100: hampir dua kali dan +20%. */
	private static final double DAMAGE = 0.01, SPEED = 0.002;
	/** Satu hati tiap sekian level. */
	private static final int HEART_EVERY = 10;

	// Anti-farming
	/** Selisih level di atas monster: sampai EASY masih penuh, mulai WORTHLESS tidak dapat apa-apa. */
	private static final int EASY = 5, WORTHLESS = 15;
	/** Bonus paling besar karena melawan yang lebih kuat. */
	private static final double BRAVE = 1.5;
	/** Kill di satu tempat (kotak 64 blok): sampai FRESH masih penuh, mulai DRAINED tidak dapat apa-apa. Pulih satu kill tiap RECOVER tick. */
	static final int FRESH = 25, DRAINED = 50, RECOVER = 600;
	/** Bos yang sudah pernah dikalahkan pemain ini. */
	private static final double AGAIN = 0.25;
	/** Bagian dari satu level yang paling banyak didapat dari satu monster biasa dan satu bos. */
	private static final double MOB_LIMIT = 0.5, BOSS_LIMIT = 1.5;
	private static final int BOSS_WORTH = 40, FLOOR_WORTH = 5;
	private static final int GRAVEWARDEN = 15, OTHER_BOSS = 30;

	private LevelRules() {}

	public static float damage(int level) {
		return (float) (1 + DAMAGE * (level - 1));
	}

	public static double speed(int level) {
		return SPEED * (level - 1);
	}

	/** Tambahan nyawa; 2 = satu hati. */
	public static int health(int level) {
		return level / HEART_EVERY * 2;
	}

	/** Nilai dasar satu monster setara level ini. */
	private static int worth(int rank) {
		return 10 + 2 * rank;
	}

	/** XP untuk naik dari level ini: 8 monster setara di level 1, 48 di level 99. */
	public static int need(int level) {
		return (int) Math.round(worth(level) * (8 + 0.4 * level));
	}

	static boolean isBoss(EntityType<?> type, LivingEntity mob) {
		return mob instanceof HydraBoss || mob instanceof GravewardenEntity || type.is(ConventionalEntityTypeTags.BOSSES);
	}

	/** Setara level berapa monster ini, dari nyawa dan damage-nya, jadi mob dari mod lain dan dari Studio ikut terhitung. */
	static int rank(LivingEntity mob) {
		if (mob instanceof GravewardenEntity) {
			return GRAVEWARDEN;
		}
		if (mob instanceof HydraBoss) {
			// Angka bawaannya, bukan yang sudah ditambah karena pemainnya banyak
			return Math.clamp((int) ((Math.sqrt(base(mob, Attributes.MAX_HEALTH) * base(mob, Attributes.ATTACK_DAMAGE)) - 50) * 0.58), 1, MAX);
		}
		if (isBoss(mob.getType(), mob)) {
			return OTHER_BOSS;
		}
		double damage = mob.getAttributes().hasAttribute(Attributes.ATTACK_DAMAGE) ? mob.getAttributeValue(Attributes.ATTACK_DAMAGE) : 1;
		return Math.clamp((int) ((Math.sqrt(mob.getMaxHealth() * damage) - 6) * 1.7), 1, MAX);
	}

	@SuppressWarnings("unchecked") // semua LivingEntity punya atribut bawaan
	private static double base(LivingEntity mob, Holder<Attribute> attribute) {
		return DefaultAttributes.getSupplier((EntityType<? extends LivingEntity>) mob.getType()).getBaseValue(attribute);
	}

	static double gap(int level, int rank) {
		int over = level - rank;
		return over <= 0 ? Math.min(BRAVE, 1 - over * 0.02) : 1 - Math.clamp((over - EASY) / (double) (WORTHLESS - EASY), 0, 1);
	}

	/** kills = kill sebelumnya di tempat ini yang belum pulih. */
	static double freshness(double kills) {
		return 1 - Math.clamp((kills - FRESH) / (DRAINED - FRESH), 0, 1);
	}

	/** share = bagian pertarungan milik pemain ini, 0 sampai 1. */
	static int mob(int level, int rank, double share, double kills) {
		return (int) Math.ceil(Math.min(worth(rank) * gap(level, rank), need(level) * MOB_LIMIT) * freshness(kills) * share);
	}

	static int boss(int level, int rank, double share, boolean again) {
		return (int) Math.ceil(Math.min(worth(rank) * BOSS_WORTH * gap(level, rank), need(level) * BOSS_LIMIT) * (again ? AGAIN : 1) * share);
	}

	/** Pertama kali menginjak lantai ini. floor dimulai dari 0. */
	static int floor(int level, int floor) {
		return (int) Math.min(worth(floor + 1) * FLOOR_WORTH, need(level) * MOB_LIMIT);
	}
}
