package com.mineadd.magic.craft;

import com.mineadd.Balance;
import com.mineadd.combat.Crits;
import com.mineadd.item.BeginnerWandItem;
import com.mineadd.item.gear.CrystalBowItem;
import com.mineadd.item.gear.GearBalance;
import com.mineadd.magic.Later;
import com.mineadd.magic.Spells;
import com.mineadd.magic.Weapon;
import com.mineadd.registry.ModParticles.Element;
import com.mineadd.showcase.Fx;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.Vec3;

/** Satu serangan yang sedang berjalan, dasar racikan dan jurus: siapa, ke mana, elemennya, dan cara mengenai musuh. Posisi dan arahnya dikunci saat dipakai. */
public abstract class Blow {
	protected final ServerLevel level;
	protected final LivingEntity user;
	/** Pemakainya kalau ia pemain, null kalau mob. */
	protected final ServerPlayer player;
	/** second hanya ada di sihir gabungan. */
	protected final Element element, second;
	protected final float size;
	protected final Vec3 origin, eye, tip, look, front, side, target;
	/** Damage dikali ini: 1 untuk yang asli, lebih kecil untuk gema. */
	protected float strength = 1;
	private final boolean spell;
	private final List<Extra> extras;
	private final float damage;
	private final int lasting;
	private final Power power;
	/** Nyawa yang sudah diserap, dipakai bersama semua gemanya. */
	private final float[] leeched;
	/** Yang sudah kena efek tambahan. Damage boleh berkali-kali, efeknya sekali. */
	private final Set<LivingEntity> touched = new HashSet<>();
	private boolean other;

	/** damage = sekali kena, sebelum elemen dan senjata dihitung. lasting = berapa kali penguat Awet. */
	protected Blow(LivingEntity user, boolean spell, Element element, List<Extra> extras, float damage, float size, int lasting, Power power, Vec3 target) {
		this.user = user;
		player = user instanceof ServerPlayer p ? p : null;
		this.spell = spell;
		this.element = element;
		this.extras = extras;
		this.lasting = lasting;
		this.power = power;
		this.target = target;
		this.damage = damage * power.damage() * (spell || player == null ? 1 : weapon(player));
		this.size = size * power.size();
		second = power.second();
		level = (ServerLevel) user.level();
		origin = user.position();
		eye = user.getEyePosition();
		look = user.getLookAngle();
		tip = player == null ? eye.add(look.scale(user.getBbWidth() * 0.5 + 0.3)) : BeginnerWandItem.tip(player);
		front = Vec3.directionFromRotation(0, user.getYRot());
		side = new Vec3(-front.z, 0, front.x);
		leeched = new float[1];
	}

	/** Gemanya: semua sama, kecuali efeknya boleh kena lagi. */
	protected Blow(Blow from) {
		user = from.user;
		player = from.player;
		spell = from.spell;
		element = from.element;
		second = from.second;
		extras = from.extras;
		damage = from.damage;
		size = from.size;
		lasting = from.lasting;
		power = from.power;
		level = from.level;
		origin = from.origin;
		eye = from.eye;
		tip = from.tip;
		look = from.look;
		front = from.front;
		side = from.side;
		target = from.target;
		leeched = from.leeched;
	}

	/** Senjata yang lebih kuat membuat skill lebih kuat, dengan batas supaya senjata mod lain tidak merusak keseimbangan. */
	public static float weapon(ServerPlayer player) {
		Weapon weapon = Weapon.of(player.getMainHandItem());
		if (weapon == Weapon.BOW || weapon == Weapon.CROSSBOW) { // damagenya ada di panah, bukan di atribut
			return player.getMainHandItem().getItem() instanceof CrystalBowItem ? GearBalance.BOW_SKILL : 1;
		}
		return (float) Math.clamp(player.getAttributeValue(Attributes.ATTACK_DAMAGE) / 8, 0.6, 1.75);
	}

	/** Rupa elemennya; sihir gabungan bergantian antara keduanya. */
	protected final ElementFx fx() {
		return ElementFx.of(turn());
	}

	private Element turn() {
		other = second != null && !other;
		return other ? second : element;
	}

	protected final boolean present() {
		return user.isAlive() && user.level() == level && (player == null || !player.hasDisconnected());
	}

	/** Seperti Later, tapi berhenti kalau pemiliknya sudah pergi atau mati. */
	protected final void later(int delay, Runnable action) {
		Later.run(level, delay, () -> {
			if (present()) {
				action.run();
			}
		});
	}

	private int ticks(Extra extra) {
		return Math.round(extra.ticks * power.ticks() * (float) Math.pow(Boost.LASTING_TICKS, lasting));
	}

	/** Efek untuk pemakainya sendiri. */
	protected final void self() {
		for (Extra extra : extras) {
			if (extra == Extra.SHIELD) {
				user.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, ticks(extra), 0, false, false, true));
			} else if (extra == Extra.HASTE) {
				user.addEffect(new MobEffectInstance(MobEffects.SPEED, ticks(extra), 1, false, false, true));
			}
		}
	}

	/** Sihir gabungan memakai elemen yang lebih menguntungkan melawan musuh ini. */
	protected final void hit(LivingEntity e, float part, Vec3 from) {
		float affinity = player == null ? 1 : Affinity.of(element, player, e), also = second == null || player == null ? 0 : Affinity.of(second, player, e);
		Element best = also > affinity ? second : element;
		float factor = Math.max(affinity, also), amount = damage * strength * part * factor * bonus(e);
		float before = e.getHealth() + e.getAbsorptionAmount();
		e.damageCooldownTime = 0; // racikan bisa kena berkali-kali dengan cepat, semuanya harus terhitung
		Crits.withElement(best, factor >= Affinity.STRONG, () -> e.hurtOrSimulate(spell ? level.damageSources().indirectMagic(user, user) : player == null ? level.damageSources().mobAttack(user) : level.damageSources().playerAttack(player), amount));
		Fx.hit(level, e.getBoundingBox().getCenter(), turn(), Math.clamp(0.7 + amount * 0.04, 0.8, 1.9));
		// Dari nyawa yang benar-benar hilang, supaya memukul musuh kebal tidak menyembuhkan dan tidak menaikkan rank
		float dealt = Math.max(0, before - e.getHealth() - e.getAbsorptionAmount());
		if (dealt > 0) {
			power.landed().accept(e);
		}
		if (extras.contains(Extra.LEECH) && leeched[0] < Extra.LEECH_MOST) {
			float heal = Math.min(Extra.LEECH_MOST - leeched[0], dealt * Extra.LEECH_PART);
			leeched[0] += heal;
			user.heal(heal);
			if (heal > 0) {
				fx().trail(level, e.getBoundingBox().getCenter(), user.position().add(0, 1, 0), 0.8);
			}
		}
		if (e.isAlive() && touched.add(e)) {
			extras.forEach(extra -> apply(extra, e, from));
		}
		landed(e, dealt, from);
	}

	/** Pengali damage khusus melawan musuh ini. */
	protected float bonus(LivingEntity e) {
		return 1;
	}

	/** Dipanggil sesudah tiap kena; dealt = nyawa yang benar-benar hilang. */
	protected void landed(LivingEntity e, float dealt, Vec3 from) {}

	private void apply(Extra extra, LivingEntity e, Vec3 from) {
		int ticks = ticks(extra);
		switch (extra) {
			case BURN -> e.igniteForTicks(ticks);
			case CHILL -> e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, ticks, 2), user);
			case VENOM -> e.addEffect(new MobEffectInstance(MobEffects.POISON, ticks, 1), user);
			case DECAY -> e.addEffect(new MobEffectInstance(MobEffects.WITHER, ticks, 1), user);
			case WEAKEN -> e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, ticks, 0), user);
			case LAUNCH -> Spells.toss(e, 0.5);
			case PUSH -> {
				Vec3 away = e.position().subtract(from);
				e.knockback(1.3, -away.x, -away.z, e.damageSources().generic(), 0);
			}
			default -> {} // untuk pemakainya, sudah di self()
		}
	}

	/** Lawan pemakainya: monster untuk pemain, pemain dan pendampingnya untuk mob. */
	protected final List<LivingEntity> near(Vec3 at, double radius) {
		return player == null ? Spells.friends(level, at, radius).stream().filter(e -> e.getBoundingBox().distanceToSqr(at) <= radius * radius).toList() : Spells.enemies(level, at, radius);
	}

	/** Musuh dalam radius yang tidak terhalang dinding dari titik itu. */
	protected final List<LivingEntity> foes(Vec3 at, double radius) {
		return near(at.add(0, 0.5, 0), radius).stream().filter(e -> !Spells.blocked(level, user, at.add(0, 1, 0), e.getBoundingBox().getCenter())).toList();
	}

	/** Gelombang di tanah. Baja tidak punya gambarnya, jadi memakai debu batu. */
	protected final void shock(Vec3 at, double radius) {
		Element of = turn();
		Fx.shock(level, at, of == Element.STEEL ? Element.STONE : of, radius);
	}

	/** Gambar ledakannya saja, tanpa mengenai siapa pun. */
	protected final void bloom(Vec3 at, double radius, float shake) {
		fx().blast(level, at, radius);
		if (second != null) {
			Fx.burst(level, at.add(0, 0.8, 0), fx().main, 16, radius * 0.3, 0.14);
		}
		// Ledakan di tubuh sendiri digambar lebih kecil, supaya tidak menutupi layar pemakainya
		Fx.hit(level, at.add(0, 0.9, 0), turn(), at.distanceTo(user.position()) < 1.5 ? 1.2 : Math.min(3, radius * 0.6));
		shock(at, radius);
		if (shake > 0) {
			Fx.debris(level, at, 8, 0.6);
			Fx.boom(level, at, shake);
		}
	}

	protected final void burst(Vec3 at, double radius, float part, float shake) {
		bloom(at, radius, shake);
		foes(at, radius).forEach(e -> hit(e, part, at));
	}

	protected final Vec3 floor(Vec3 at) {
		return Spells.floor(level, user, at);
	}

	protected final Vec3 wall(Vec3 from, Vec3 way, double reach) {
		return level.clip(new ClipContext(from, from.add(way.scale(reach)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, user)).getLocation();
	}

	protected final void line(Vec3 from, Vec3 to, double width, float part) {
		Vec3 middle = from.add(to).scale(0.5);
		for (LivingEntity e : near(middle, from.distanceTo(to) / 2 + width)) {
			if (e.getBoundingBox().inflate(width / 2).clip(from, to).isPresent() || e.getBoundingBox().inflate(width / 2).contains(from)) {
				hit(e, part, from);
			}
		}
	}

	/** Semua musuh di depan titik itu; cos = kosinus setengah sudutnya. */
	protected final List<LivingEntity> sweep(Vec3 at, double reach, double cos, float part) {
		List<LivingEntity> struck = foes(at, reach).stream().filter(e -> {
			Vec3 to = e.position().subtract(at).multiply(1, 0, 1);
			return to.lengthSqr() < 1 || to.normalize().dot(front) >= cos;
		}).toList();
		struck.forEach(e -> hit(e, part, at));
		return struck;
	}

	/** Sasaran pertama rantai: yang dibidik, atau yang terdekat di depan. */
	protected final LivingEntity first() {
		LivingEntity aimed = player == null ? null : BeginnerWandItem.aimed(level, player);
		return aimed != null && near(aimed.getBoundingBox().getCenter(), 0.5).contains(aimed) ? aimed : next(eye.add(look.scale(5)), Balance.CHAIN_JUMP, List.of());
	}

	protected final LivingEntity next(Vec3 at, double range, List<LivingEntity> skip) {
		return near(at, range).stream().filter(e -> !skip.contains(e) && !Spells.blocked(level, user, at, e.getBoundingBox().getCenter()))
				.min(Comparator.comparingDouble(e -> e.distanceToSqr(at))).orElse(null);
	}
}
