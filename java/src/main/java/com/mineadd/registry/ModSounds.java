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
	/** swing: pukulan tongkat, fall: benda jatuh dari langit, pull: sedotan, ready: skill siap lagi, key: satu huruf kombo. */
	public static final SoundEvent CAST = add("cast"), SWING = add("swing"), SLASH = add("slash"), FALL = add("fall"), BOOM = add("boom"),
			WARD = add("ward"), MEND = add("mend"), PULL = add("pull"), DODGE = add("dodge"), READY = add("ready"), KEY = add("key"), DENIED = add("denied");
	private static final Map<Element, SoundEvent> HITS = new EnumMap<>(Element.class);

	static {
		for (Element element : Element.values()) {
			HITS.put(element, add("hit_" + element.name().toLowerCase(Locale.ROOT)));
		}
	}

	private ModSounds() {}

	private static SoundEvent add(String name) {
		ResourceLocation id = Mineadd.id(name);
		return Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
	}

	/** Suara kena, berbeda tiap elemen. */
	public static SoundEvent hit(Element element) {
		return HITS.get(element);
	}

	/** Memanggilnya cukup untuk mendaftarkan semuanya. */
	public static void register() {}
}
