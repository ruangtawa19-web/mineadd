package com.mineadd.magic.craft;

import com.mineadd.registry.ModParticles.Element;
import java.util.function.Consumer;
import net.minecraft.world.entity.LivingEntity;

/** Yang menguatkan satu pemakaian di luar bentuknya: tongkat, rank, dan elemen kedua dari sihir gabungan (null = tidak ada). landed dipanggil tiap musuh kehilangan nyawa. */
public record Power(float damage, float size, float ticks, Element second, Consumer<LivingEntity> landed) {
	public static final Power PLAIN = new Power(1, 1, 1, null, e -> {});
}
