package com.mineadd.magic.craft;

import com.mineadd.entity.ArcaneFxEntity;
import com.mineadd.entity.SkillFxEntity;
import com.mineadd.registry.ModParticles;
import com.mineadd.registry.ModParticles.Element;
import com.mineadd.registry.SkillParticleOptions;
import com.mineadd.showcase.Fx;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

/** Rupa tiap elemen untuk racikan. Yang punya gambar sendiri dari ultimate memakainya; yang tidak memakai bentuk balok berwarna milik Studio. */
public enum ElementFx {
	ARCANE(0xA86BF0, ModParticles.ARCANE, ModParticles.RUNE, ArcaneFxEntity.Kind.CIRCLE, ArcaneFxEntity.Kind.BLAST, null),
	FIRE(0xFF8A2A, ModParticles.EMBER, ModParticles.CINDER, ArcaneFxEntity.Kind.FIRE_CIRCLE, ArcaneFxEntity.Kind.FIRE_BLAST, null),
	SOUL(0x2FBFD0, ModParticles.WISP, ModParticles.WISP, ArcaneFxEntity.Kind.SOUL_CIRCLE, null, null),
	WIND(0xB8FBE0, ModParticles.LEAF, ModParticles.DUST, null, null, null),
	HOLY(0xFFE9A0, ModParticles.MOTE, ModParticles.PETAL, ArcaneFxEntity.Kind.HOLY_CIRCLE, null, null),
	STORM(0xFFD02A, ModParticles.SPARK, ModParticles.SPARK, ArcaneFxEntity.Kind.STORM_CIRCLE, ArcaneFxEntity.Kind.STORM_BLAST, null),
	FROST(0x7CC4F6, ModParticles.FLAKE, ModParticles.SHARD, ArcaneFxEntity.Kind.ICE_CIRCLE, ArcaneFxEntity.Kind.ICE_BLAST, ArcaneFxEntity.Kind.ICE_SPIKE),
	SHADOW(0x6A34B8, ModParticles.SMOKE, ModParticles.EYE, null, ArcaneFxEntity.Kind.SHADOW_BLAST, null),
	SPIRIT(0x86CC3A, ModParticles.SPIRIT, ModParticles.LEAF, ArcaneFxEntity.Kind.SPIRIT_CIRCLE, ArcaneFxEntity.Kind.SPIRIT_BLAST, null),
	RAGE(0xF0401E, ModParticles.FURY, ModParticles.CINDER, null, null, null),
	STONE(0xA08C70, ModParticles.RUBBLE, ModParticles.DUST, null, null, ArcaneFxEntity.Kind.SPIKE);

	public final int color;
	final ParticleOptions main, second;
	private final ArcaneFxEntity.Kind circle, blast, spike;

	ElementFx(int color, ParticleOptions main, ParticleOptions second, ArcaneFxEntity.Kind circle, ArcaneFxEntity.Kind blast, ArcaneFxEntity.Kind spike) {
		this.color = color;
		this.main = main;
		this.second = second;
		this.circle = circle;
		this.blast = blast;
		this.spike = spike;
	}

	public static ElementFx of(Element element) {
		return valueOf(element.name());
	}

	/** Lingkaran sihir di lantai. */
	void circle(ServerLevel level, Vec3 at, double radius, int life) {
		if (circle == null) {
			SkillFxEntity.spawn(level, SkillFxEntity.Kind.CIRCLE, at.add(0, 0.07, 0), color, (float) radius, 0, life);
		} else {
			ArcaneFxEntity.spawn(level, circle, at.add(0, 0.07, 0), (float) radius * 0.85f, life);
		}
	}

	void blast(ServerLevel level, Vec3 at, double radius) {
		if (blast == null) {
			SkillFxEntity.spawn(level, SkillFxEntity.Kind.BLAST, at, color, (float) radius, 0, 13);
		} else {
			ArcaneFxEntity.spawn(level, blast, at, (float) radius * 0.9f, 13);
		}
		Fx.burst(level, at.add(0, 0.6, 0), main, 14, radius * 0.25, 0.12);
		Fx.burst(level, at.add(0, 0.8, 0), second, 6, radius * 0.3, 0.06);
	}

	/** Duri dari lantai; tall kira-kira tingginya dalam blok. */
	void spike(ServerLevel level, Vec3 at, double tall, int life) {
		if (spike == null) {
			SkillFxEntity.spawn(level, SkillFxEntity.Kind.PILLAR, at, color, 0.24f, (float) tall, life);
		} else {
			ArcaneFxEntity.spawn(level, spike, at, (float) tall * 0.42f, life);
		}
	}

	void beam(ServerLevel level, Vec3 from, Vec3 to, float width, int life) {
		Vec3 path = to.subtract(from);
		SkillFxEntity.spawn(level, SkillFxEntity.Kind.BEAM, from, path.normalize(), color, width, (float) path.length(), life);
		trail(level, from, to, 0.7);
	}

	/** Batu elemen yang mendarat di at tepat life tick lagi. */
	void falling(ServerLevel level, Vec3 at, float size, float high, int life) {
		SkillFxEntity.spawn(level, SkillFxEntity.Kind.METEOR, at, color, size, high, life);
	}

	void trail(ServerLevel level, Vec3 from, Vec3 to, double gap) {
		Vec3 path = to.subtract(from);
		int steps = Math.min(40, Math.max(1, (int) (path.length() / gap)));
		for (int i = 0; i <= steps; i++) {
			Fx.burst(level, from.add(path.scale((double) i / steps)), i % 4 == 3 ? second : main, 1, 0.08, 0.02);
		}
	}

	/** Sabit piksel: busur dari kiri ke kanan di depan. front dan side harus tegak lurus; from dan to dalam derajat, 0 = lurus ke depan. */
	void arc(ServerLevel level, Vec3 center, Vec3 front, Vec3 side, double radius, double from, double to) {
		int points = (int) Math.min(26, 6 + radius * Math.abs(to - from) / 45);
		for (int i = 0; i <= points; i++) {
			double t = (double) i / points, a = Math.toRadians(from + (to - from) * t), thick = Math.sin(Math.PI * t);
			Vec3 out = front.scale(Math.cos(a)).add(side.scale(Math.sin(a)));
			for (int layer = 0; layer < 3; layer++) {
				Vec3 at = center.add(out.scale(radius - layer * 0.22 * thick));
				level.sendParticles(new SkillParticleOptions(color, (float) (1.1 + thick * 1.2 - layer * 0.3), 0), at.x, at.y, at.z, 1, 0, 0, 0, 0);
			}
			if (i % 5 == 2) {
				Fx.burst(level, center.add(out.scale(radius)), main, 1, 0.1, 0.05);
			}
		}
	}
}
