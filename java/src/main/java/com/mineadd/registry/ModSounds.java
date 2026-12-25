package com.mineadd.registry;

import com.mineadd.Mineadd;
import com.mineadd.registry.ModParticles.Element;
import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;

/** Suara buatan sendiri dari java/models/suara.py. */
public final class ModSounds {
	/** Jarak terdengar dalam blok, harus sama dengan REACH dan FAR di suara.py. Bawaan Minecraft 16, terlalu dekat untuk sihir jarak jauh. */
	private static final float REACH = 32, FAR = 64;
	/** swing: pukulan tongkat, cut: senjata kena badan, spike: duri tumbuh, fall: benda jatuh dari langit, pull: sedotan, charge dan full: mengisi tombak, ready: skill siap lagi, key: satu huruf kombo, end_*: penutup rantai pukulan. */
	public static final SoundEvent CAST = add("cast"), SWING = add("swing"), SLASH = add("slash"), FALL = add("fall"), BOOM = add("boom"),
			LANCE = add("lance"), CUT = add("cut"), SPIKE = add("spike"), DRAIN = add("drain"), CHARGE = add("charge"), FULL = add("full"), BLINK = add("blink"),
			WARD = add("ward"), MEND = add("mend"), PULL = add("pull"), DODGE = add("dodge"), READY = add("ready"), KEY = add("key"), DENIED = add("denied"),
			/** Dungeon kedua: napas, geram, dan raungan dari sesuatu yang tidak pernah terlihat, lalu akhirnya. */
			BEAST_BREATH = add("beast_breath"), BEAST_GROWL = add("beast_growl"), BEAST_ROAR = add("beast_roar"), CRUSH = add("crush"),
			END_BLAST = add("end_blast"), END_THRUST = add("end_thrust"), END_SWEEP = add("end_sweep");
	private static final Map<Element, SoundEvent> HITS = new EnumMap<>(Element.class), BLASTS = new EnumMap<>(Element.class), CASTS = new EnumMap<>(Element.class);

	static {
		for (Element element : Element.values()) {
			String name = element.name().toLowerCase(Locale.ROOT);
			HITS.put(element, add("hit_" + name));
			BLASTS.put(element, add("blast_" + name));
			CASTS.put(element, add("cast_" + name));
		}
	}

	private ModSounds() {}

	private static SoundEvent add(String name) {
		ResourceLocation id = Mineadd.id(name);
		boolean far = name.startsWith("blast_") || name.equals("boom") || name.equals("fall") || name.equals("lance") || name.startsWith("beast_");
		return Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createFixedRangeEvent(id, far ? FAR : REACH));
	}

	/** Suara kena, berbeda tiap elemen. */
	public static SoundEvent hit(Element element) {
		return HITS.get(element);
	}

	/** Ledakan besar elemen itu. */
	public static SoundEvent blast(Element element) {
		return BLASTS.get(element);
	}

	/** Saat sihir elemen itu lepas dari tangan. */
	public static SoundEvent cast(Element element) {
		return CASTS.get(element);
	}

	/** Memanggilnya cukup untuk mendaftarkan semuanya. */
	public static void register() {}
}
