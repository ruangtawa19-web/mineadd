package com.mineadd.registry;

import com.mineadd.Mineadd;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import net.fabricmc.fabric.api.particle.v1.FabricParticleTypes;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;

/** Semua partikel Mineadd. Gambarnya dari java/models/partikel.py, geraknya di client/render/PixelParticle. */
public final class ModParticles {
	/** Semua partikel menurut namanya, juga untuk didaftarkan di client. */
	public static final Map<String, SimpleParticleType> ALL = new LinkedHashMap<>();

	public static final SimpleParticleType ARCANE = add("arcane"), RUNE = add("rune"), EMBER = add("ember"), CINDER = add("cinder"),
			WISP = add("wisp"), GRAVE_HAND = add("grave_hand"), BONE = add("bone"), RUBBLE = add("rubble"), DUST = add("dust"),
			SMOKE = add("smoke"), PETAL = add("petal"), MOTE = add("mote"), HEART = add("heart"), SPARK = add("spark"),
			FEATHER = add("feather"), FLAKE = add("flake"), SHARD = add("shard"), LEAF = add("leaf"), SPIRIT = add("spirit"),
			FURY = add("fury"), EYE = add("eye"), DROP = add("drop"), BUBBLE = add("bubble");

	/** Tiap elemen punya bentuk benturan sendiri. shock: gelombang di tanah, cut: sabetan senjata; null = elemen itu tidak punya. */
	public enum Element {
		ARCANE, FIRE, SOUL, WIND, STEEL, HOLY, STORM, FROST, SHADOW, SPIRIT, RAGE, STONE, WATER;

		public final SimpleParticleType hit = add("hit_" + name().toLowerCase(Locale.ROOT));
		public final SimpleParticleType shock = name().equals("STEEL") ? null : add("shock_" + name().toLowerCase(Locale.ROOT));
		/** Percikan panjang yang melesat dari titik kena. */
		public final SimpleParticleType streak = add("streak_" + name().toLowerCase(Locale.ROOT));
		/** Kilat putih sekejap di titik kena, menutupi benturannya di tick pertama. */
		public final SimpleParticleType flash = add("flash_" + name().toLowerCase(Locale.ROOT));
		/** Pecahan kotak yang terlempar dan memantul. */
		public final SimpleParticleType bit = add("bit_" + name().toLowerCase(Locale.ROOT));
		/** Bekas menyala yang tertinggal di lantai. */
		public final SimpleParticleType scar = name().equals("STEEL") ? null : add("scar_" + name().toLowerCase(Locale.ROOT));
		public final SimpleParticleType cut = switch (name()) {
			case "STEEL", "WIND", "SHADOW", "RAGE" -> add("cut_" + name().toLowerCase(Locale.ROOT));
			default -> null;
		};
	}

	public static final ParticleType<SkillParticleOptions> SKILL =
			FabricParticleTypes.complex(true, SkillParticleOptions.CODEC, SkillParticleOptions.STREAM_CODEC);

	private ModParticles() {}

	private static SimpleParticleType add(String name) {
		SimpleParticleType type = FabricParticleTypes.simple(true); // tetap tampil dari jauh dan saat setelan partikel "Minimal"
		ALL.put(name, type);
		return type;
	}

	public static void register() {
		Element.values(); // enum baru dibuat saat pertama dipakai
		ALL.forEach((name, type) -> Registry.register(BuiltInRegistries.PARTICLE_TYPE, Mineadd.id(name), type));
		Registry.register(BuiltInRegistries.PARTICLE_TYPE, Mineadd.id("skill"), SKILL);
	}
}
