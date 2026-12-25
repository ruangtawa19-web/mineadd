package com.mineadd.magic.art;

import static com.mineadd.magic.art.Beat.*;

import com.mineadd.magic.Weapon;
import com.mineadd.magic.craft.Shape;
import com.mineadd.registry.ModParticles.Element;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Bentuk jurus. Yang untuk STAFF adalah spell (mana), sisanya skill senjata itu (energi). Satu bentuk dikali elemen menjadi banyak jurus, lihat {@link Art}.
 * Namanya tersimpan di dunia dan di setelan pemain: boleh menambah, jangan menghapus atau mengganti nama yang sudah dirilis.
 */
public enum Form {
	// Spell yang juga bisa diracik
	SPEAR(Shape.SPEAR, Area.LINE), NOVA(Shape.NOVA, Area.AROUND), RAIN(Shape.RAIN, Area.ZONE), TRAIL(Shape.TRAIL, Area.LINE), DOME(Shape.DOME, Area.AROUND),
	VORTEX(Shape.VORTEX, Area.ZONE), CRESCENT(Shape.CRESCENT, Area.CONE), CHAIN(Shape.CHAIN, Area.CHAIN), METEOR(Shape.METEOR, Area.ZONE), TRAP(Shape.TRAP, Area.ZONE),

	// Spell
	BOLT(Weapon.STAFF, Area.SINGLE, 14, "staff1", shot(1, 1, 24)),
	BREATH(Weapon.STAFF, Area.CONE, 30, "gale", cone(3, 1, 7, 32), cone(8, 1, 7, 32), cone(13, 1, 7, 32), cone(18, 1, 7, 32)),
	WALL(Weapon.STAFF, Area.ZONE, 34, "ward", wall(4, 1, 3.4), wall(18, 1, 3.4), wall(32, 1, 3.4), wall(46, 1, 3.4), wall(60, 1, 3.4)),
	ORBIT(Weapon.STAFF, Area.AROUND, 34, "staff3", orbit(4, 1, 3.4), orbit(14, 1, 3.4), orbit(24, 1, 3.4), orbit(34, 1, 3.4), orbit(44, 1, 3.4), orbit(54, 1, 3.4)),
	TIDE(Weapon.STAFF, Area.LINE, 30, "gale", wave(4, 1, 12, 3, 0), row(6, 1, 12, 3)),
	PILLAR(Weapon.STAFF, Area.ZONE, 26, "quake", pillar(6, 1, 2.2, 2.2), pillar(14, 1, 2.2, 3.2), pillar(22, 2, 2.4, 4.4)),
	TORNADO(Weapon.STAFF, Area.ZONE, 36, "storm", pull(2, 5, true), whirl(6, 1, 3, 0), pull(12, 5, true), whirl(16, 1, 3, 0.7), whirl(26, 1, 3, 1.4), pull(30, 5, true), whirl(36, 1, 3.2, 2), whirl(46, 1, 3.4, 2.4)),
	SWARM(Weapon.STAFF, Area.CHAIN, 30, "chain", seek(3, 1, 9, false), seek(6, 1, 9, false), seek(9, 1, 9, false), seek(12, 1, 9, false), seek(15, 1, 9, false), seek(18, 1, 9, false)),

	// Pedang
	TWIN_CUT(Weapon.SWORD, Area.CONE, 30, "sword1", cut(3, 1, 3.4, 65, 35), move(6, "sword2"), cut(9, 1, 3.4, 65, -35)),
	CROSS_WAVE(Weapon.SWORD, Area.LINE, 40, "sword2", wave(4, 1, 10, 1.8, 45), move(7, "sword3"), wave(10, 1, 10, 1.8, -45)),
	BLADE_DANCE(Weapon.SWORD, Area.AROUND, 50, "sword4", spin(3, 1, 3.2, 0.6), spin(8, 1, 3.2, 1), move(12, "sword4"), spin(15, 1, 3.4, 1.4), spin(20, 1.5f, 3.6, 1)),
	FLASH_STEP(Weapon.SWORD, Area.LINE, 36, "sword3", dash(1, 1.4, 0.1), stab(2, 1, 7, 1.7, 0)),
	MOON_RISE(Weapon.SWORD, Area.CONE, 38, "sword2", cut(4, 1, 3.4, 45, 90), dash(6, 0.3, 0.45), move(12, "sword4"), slam(17, 1.4f, 3, 1)),
	SWORD_RAIN(Weapon.SWORD, Area.ZONE, 55, "sword4", volley(3, 1, 3.4, 5), volley(9, 1, 3.4, 5), volley(15, 1, 3.6, 6), volley(21, 1, 3.6, 6)),

	// Pedang besar
	EARTH_SPLIT(Weapon.GREATSWORD, Area.LINE, 45, "greatsword3", cut(7, 1, 3.8, 40, 90), row(8, 1.4f, 11, 1.7)),
	GIANT_SWEEP(Weapon.GREATSWORD, Area.CONE, 35, "greatsword2", cut(6, 1, 4.8, 105, 0)),
	STEEL_GALE(Weapon.GREATSWORD, Area.AROUND, 55, "greatsword1", spin(4, 1, 4, 0.8), spin(10, 1, 4, 1.1), move(12, "greatsword2"), spin(16, 1, 4, 0.8), spin(22, 1, 4.2, 1.1)),
	EXECUTION(Weapon.GREATSWORD, Area.SINGLE, 45, "greatsword3", dash(1, 0.5, 0.35), strike(11, 1, 90)),
	FALLING_BLADE(Weapon.GREATSWORD, Area.AROUND, 60, "greatsword3", dash(1, 0.35, 0.6), slam(14, 1, 4.6, 0), ring(18, 0.5f, 4.4)),
	TITAN_WAVE(Weapon.GREATSWORD, Area.CONE, 42, "greatsword2", fan(6, 1, 4, 50, 5), fan(11, 1, 6, 45, 7), fan(16, 1, 8, 40, 9)),

	// Belati
	SHADOW_STEP(Weapon.DAGGER, Area.SINGLE, 40, "dagger3", behind(1), strike(3, 1, 45), strike(7, 1, -45)),
	KNIFE_FAN(Weapon.DAGGER, Area.CONE, 32, "dagger2", fan(3, 1, 8, 35, 7)),
	HUNDRED_STABS(Weapon.DAGGER, Area.SINGLE, 42, "dagger1", strike(2, 1, 20), strike(4, 1, -30), move(6, "dagger4"), strike(6, 1, 70), strike(8, 1, -70), strike(10, 1, 10), move(11, "dagger1"), strike(12, 1, -20), strike(14, 1, 40), strike(17, 2, 90)),
	KNIFE_RING(Weapon.DAGGER, Area.AROUND, 42, "dagger4", ring(3, 1, 3.6), ring(9, 1, 4.4)),
	RETREAT_THROW(Weapon.DAGGER, Area.LINE, 34, "dagger2", stab(2, 1, 12, 1, 0.3), dash(3, -0.9, 0.3), stab(7, 1, 14, 1, -0.3)),
	PHANTOM_RUSH(Weapon.DAGGER, Area.CHAIN, 52, "dagger3", seek(2, 1, 7, true), seek(7, 1, 7, true), move(10, "dagger1"), seek(12, 1, 7, true), seek(17, 1.4f, 7, true)),

	// Kapak
	TREE_FELLER(Weapon.AXE, Area.SINGLE, 36, "axe1", strike(6, 1, 0), move(9, "axe3"), strike(15, 1.5f, 90)),
	AXE_STORM(Weapon.AXE, Area.AROUND, 50, "axe2", spin(4, 1, 3.4, 0.7), move(8, "axe2"), spin(11, 1, 3.6, 1.2), slam(18, 1.2f, 3.4, 0)),
	SKULL_DROP(Weapon.AXE, Area.CONE, 44, "axe3", dash(1, 0.6, 0.5), cut(13, 1, 3.6, 60, 90), slam(14, 1, 2.8, 1.4)),
	BOOMERANG(Weapon.AXE, Area.LINE, 38, "axe2", wave(4, 1, 11, 1.7, 0), wave(18, 1, 11, 1.7, 0)),
	RAGE_CHOP(Weapon.AXE, Area.CONE, 42, "axe1", cut(4, 1, 3.4, 60, 60), move(8, "axe2"), cut(10, 1, 3.4, 60, -60), move(14, "axe3"), cut(17, 1.6f, 3.8, 70, 90)),
	GROUND_CLAW(Weapon.AXE, Area.LINE, 44, "axe3", row(5, 1, 9, 2.6)),

	// Palu
	QUAKE_SLAM(Weapon.HAMMER, Area.AROUND, 55, "hammer2", slam(9, 1.4f, 4, 0.4), ring(13, 1, 4.6)),
	SKY_HAMMER(Weapon.HAMMER, Area.ZONE, 58, "hammer2", fall(4, 1, 4)),
	PENDULUM(Weapon.HAMMER, Area.CONE, 42, "hammer1", cut(6, 1, 3.8, 80, 10), move(11, "hammer1"), cut(17, 1.2f, 3.8, 80, -10)),
	BONE_BREAKER(Weapon.HAMMER, Area.SINGLE, 40, "hammer2", strike(10, 1, 90)),
	LONG_CRACK(Weapon.HAMMER, Area.LINE, 48, "hammer2", slam(9, 1, 2.4, 1.6), row(10, 1, 14, 2)),
	GRAVITY_PULL(Weapon.HAMMER, Area.AROUND, 58, "hammer1", pull(2, 7, false), pull(7, 7, false), move(8, "hammer2"), pull(12, 7, false), slam(18, 1, 4.4, 0)),

	// Tombak
	FLURRY(Weapon.SPEAR, Area.LINE, 38, "spear3", stab(2, 1, 5.5, 1.1, 0.4), stab(5, 1, 5.5, 1.1, -0.4), stab(8, 1, 5.5, 1.1, 0.2), move(10, "spear1"), stab(12, 1.5f, 6.5, 1.3, 0)),
	DRAGON_DIVE(Weapon.SPEAR, Area.ZONE, 56, "spear2", dash(1, 0.5, 0.7), fall(6, 1, 3.6)),
	POLE_SWEEP(Weapon.SPEAR, Area.AROUND, 40, "spear2", spin(5, 1, 4.4, 0.5)),
	SKEWER_CHARGE(Weapon.SPEAR, Area.LINE, 46, "spear1", dash(1, 1.6, 0.1), stab(3, 1, 9, 1.7, 0)),
	JAVELIN(Weapon.SPEAR, Area.LINE, 36, "spear1", stab(6, 1, 20, 1, 0)),
	SPEAR_FOREST(Weapon.SPEAR, Area.ZONE, 54, "spear2", pillar(6, 1, 3, 2), pillar(14, 1, 3.4, 2.6), pillar(22, 1.2f, 3.8, 3.2)),

	// Sabit
	HARVEST(Weapon.SCYTHE, Area.CONE, 36, "scythe1", cut(5, 1, 4.6, 100, 15)),
	SOUL_REAP(Weapon.SCYTHE, Area.SINGLE, 42, "scythe2", strike(5, 1, 45), strike(16, 1.4f, -45)),
	DEATH_WHEEL(Weapon.SCYTHE, Area.LINE, 46, "scythe3", wave(4, 1, 10, 2, 90), wave(9, 1, 10, 2, 0), wave(14, 1, 10, 2, 90)),
	GRIM_HOOK(Weapon.SCYTHE, Area.CONE, 44, "scythe2", pull(2, 7, false), pull(6, 7, false), move(8, "scythe1"), cut(12, 1, 4.4, 95, -15)),
	SCYTHE_FIELD(Weapon.SCYTHE, Area.ZONE, 54, "scythe3", whirl(5, 1, 3.4, 0), whirl(13, 1, 3.4, 0), whirl(21, 1, 3.6, 0), whirl(29, 1, 3.6, 0)),
	NIGHT_DANCE(Weapon.SCYTHE, Area.AROUND, 52, "scythe3", spin(4, 1, 4, 0.5), move(9, "scythe1"), spin(11, 1, 4, 1.5), move(16, "scythe3"), spin(18, 1.4f, 4.4, 1)),

	// Busur
	HEAVY_ARROW(Weapon.BOW, Area.SINGLE, 36, "bow1", shot(6, 1, 30)),
	ARROW_RAIN(Weapon.BOW, Area.ZONE, 54, "bow1", volley(6, 1, 4, 5), volley(11, 1, 4, 5), volley(16, 1, 4, 5), volley(21, 1, 4, 5), volley(26, 1, 4, 5)),
	SPLIT_ARROW(Weapon.BOW, Area.CONE, 38, "bow1", fan(6, 1, 12, 25, 7)),
	PIERCING_ARROW(Weapon.BOW, Area.LINE, 40, "bow1", stab(8, 1, 24, 1.1, 0)),
	HUNTER_ARROWS(Weapon.BOW, Area.CHAIN, 46, "bow1", seek(6, 1, 12, false), seek(9, 1, 12, false), seek(12, 1, 12, false), seek(15, 1, 12, false)),
	BURST_ARROW(Weapon.BOW, Area.ZONE, 48, "bow1", zone(8, 1, 3.6)),

	// Busur silang
	RAPID_BOLTS(Weapon.CROSSBOW, Area.SINGLE, 42, "crossbow1", shot(3, 1, 22), shot(6, 1, 22), shot(9, 1, 22), shot(12, 1, 22), shot(15, 1, 22)),
	SCATTER_BOLTS(Weapon.CROSSBOW, Area.CONE, 36, "crossbow1", fan(4, 1, 6.5, 40, 9)),
	GRENADE_BOLT(Weapon.CROSSBOW, Area.ZONE, 50, "crossbow1", fall(4, 1, 4)),
	RAIL_BOLT(Weapon.CROSSBOW, Area.LINE, 46, "crossbow1", stab(12, 1, 28, 1.5, 0)),
	BOLT_MINE(Weapon.CROSSBOW, Area.ZONE, 42, "crossbow1", mine(4, 1, 3.4)),
	RECOIL_BLAST(Weapon.CROSSBOW, Area.AROUND, 42, "crossbow1", slam(3, 1, 3.4, 0.4), dash(4, -1, 0.4));

	private static final Map<Weapon, List<Form>> BY_WEAPON = new HashMap<>();
	private static final Map<Shape, Form> BY_SHAPE = new HashMap<>();
	private static final Map<String, Form> BY_ID = new HashMap<>();

	static {
		for (Form form : values()) {
			BY_ID.put(form.id(), form);
			if (form.shape != null) {
				BY_SHAPE.put(form.shape, form);
			}
		}
		for (Weapon weapon : Weapon.values()) {
			BY_WEAPON.put(weapon, Arrays.stream(values()).filter(f -> f.weapon == weapon).toList());
		}
	}

	public final Weapon weapon;
	public final Area area;
	/** Dijalankan oleh CraftCast kalau ada, jadi beats-nya kosong. */
	public final Shape shape;
	public final String move;
	final int cost;
	final List<Beat> beats;
	private final float parts;

	Form(Shape shape, Area area) {
		this(Weapon.STAFF, area, shape, shape.cost, shape.move);
	}

	Form(Weapon weapon, Area area, int cost, String move, Beat... beats) {
		this(weapon, area, null, cost, move, beats);
	}

	Form(Weapon weapon, Area area, Shape shape, int cost, String move, Beat... beats) {
		this.weapon = weapon;
		this.area = area;
		this.shape = shape;
		this.cost = cost;
		this.move = move;
		this.beats = List.of(beats);
		parts = (float) this.beats.stream().mapToDouble(Beat::part).sum();
	}

	public boolean spell() {
		return weapon == Weapon.STAFF;
	}

	/** Semua damage ke satu musuh yang kena penuh, sebelum elemen, senjata, rank, dan tongkat. */
	public float damage() {
		return shape != null ? shape.damage * shape.hits : area.damage(cost, spell());
	}

	/** Damage ketukan ini. */
	float share(Beat beat) {
		return damage() * beat.part() / parts;
	}

	boolean hunts() {
		return beats.stream().anyMatch(Beat::hunts);
	}

	/** Spell bisa semua elemen kecuali baja. Senjata punya baja dan dua elemen yang jadi wataknya; menambah elemen di sini langsung menambah enam skill. */
	public boolean allows(Element element) {
		if (spell() || element == Element.STEEL) {
			return spell() != (element == Element.STEEL);
		}
		return switch (weapon) {
			case SWORD -> element == Element.HOLY || element == Element.FROST;
			case GREATSWORD -> element == Element.FIRE || element == Element.STONE;
			case DAGGER -> element == Element.SHADOW || element == Element.WIND;
			case AXE -> element == Element.RAGE || element == Element.FIRE;
			case HAMMER -> element == Element.STONE || element == Element.STORM;
			case SPEAR -> element == Element.STORM || element == Element.WIND;
			case SCYTHE -> element == Element.SOUL || element == Element.SHADOW;
			case BOW -> element == Element.SPIRIT || element == Element.WATER;
			case CROSSBOW -> element == Element.ARCANE || element == Element.FIRE;
			case STAFF -> false;
		};
	}

	/** Racikan ikut memakai rank bentuk ini. @return null untuk bentuk skill racikan */
	static Form of(Shape shape) {
		return BY_SHAPE.get(shape);
	}

	static Form byId(String id) {
		return BY_ID.get(id);
	}

	public static List<Form> of(Weapon weapon) {
		return BY_WEAPON.get(weapon);
	}

	public String id() {
		return name().toLowerCase(Locale.ROOT);
	}
}
