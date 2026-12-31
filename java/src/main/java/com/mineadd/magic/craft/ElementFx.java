package com.mineadd.magic.craft;

import com.mineadd.entity.ArcaneFxEntity;
import com.mineadd.entity.SkillFxEntity;
import com.mineadd.registry.ModParticles;
import com.mineadd.registry.ModParticles.Element;
import com.mineadd.registry.SkillParticleOptions;
import com.mineadd.showcase.Fx;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Rupa tiap elemen. Tanah, angin, dan baja sengaja tidak memakai DUST dan RUBBLE: keduanya pecahan crypt yang berwarna ungu. Yang punya gambar sendiri dari ultimate memakainya; yang tidak memakai bentuk balok berwarna milik Studio. */
public enum ElementFx {
	ARCANE(0xA86BF0, ModParticles.ARCANE, ModParticles.RUNE, ArcaneFxEntity.Kind.BLAST, null),
	FIRE(0xFF8A2A, ModParticles.EMBER, ModParticles.CINDER, ArcaneFxEntity.Kind.FIRE_BLAST, null),
	SOUL(0x2FBFD0, ModParticles.WISP, ModParticles.WISP, null, null),
	WIND(0xB8FBE0, ModParticles.LEAF, new SkillParticleOptions(0xE4FFF4, 1.3f, 0), null, null),
	HOLY(0xFFE9A0, ModParticles.MOTE, ModParticles.PETAL, null, null),
	STORM(0xFFD02A, ModParticles.SPARK, ModParticles.SPARK, ArcaneFxEntity.Kind.STORM_BLAST, null),
	FROST(0x7CC4F6, ModParticles.FLAKE, ModParticles.SHARD, ArcaneFxEntity.Kind.ICE_BLAST, ArcaneFxEntity.Kind.ICE_SPIKE),
	SHADOW(0x6A34B8, ModParticles.SMOKE, ModParticles.EYE, ArcaneFxEntity.Kind.SHADOW_BLAST, null),
	SPIRIT(0x86CC3A, ModParticles.SPIRIT, ModParticles.LEAF, ArcaneFxEntity.Kind.SPIRIT_BLAST, null),
	RAGE(0xF0401E, ModParticles.FURY, ModParticles.CINDER, null, null),
	STONE(0xA08C70, new BlockParticleOption(ParticleTypes.BLOCK, Blocks.PACKED_MUD.defaultBlockState()), new SkillParticleOptions(0xC8AE86, 1.4f, 0.2f), null, ArcaneFxEntity.Kind.SPIKE),
	WATER(0x3A8CF0, ModParticles.DROP, ModParticles.BUBBLE, null, null),
	/** Hanya untuk jurus senjata; tidak bisa diracik. */
	STEEL(0xD6DEEA, ModParticles.SPARK, new SkillParticleOptions(0xF2F6FF, 1.1f, 0), null, null);

	public final int color;
	public final ParticleOptions main, second;
	private final ArcaneFxEntity.Kind blast, spike;

	ElementFx(int color, ParticleOptions main, ParticleOptions second, ArcaneFxEntity.Kind blast, ArcaneFxEntity.Kind spike) {
		this.color = color;
		this.main = main;
		this.second = second;
		this.blast = blast;
		this.spike = spike;
	}

	public static ElementFx of(Element element) {
		return valueOf(element.name());
	}

	/** Lingkaran sihir di lantai. */
	public ArcaneFxEntity circle(ServerLevel level, Vec3 at, double radius, int life) {
		return ArcaneFxEntity.sigil(level, ArcaneFxEntity.Kind.SIGIL_FLOOR, Element.valueOf(name()), at.add(0, 0.07, 0), (float) radius * 0.95f, life);
	}

	public void blast(ServerLevel level, Vec3 at, double radius) {
		if (blast == null) {
			SkillFxEntity.spawn(level, SkillFxEntity.Kind.BLAST, at, color, (float) radius, 0, 13);
		} else {
			ArcaneFxEntity.spawn(level, blast, at, (float) radius * 0.9f, 13);
		}
		Fx.burst(level, at.add(0, 0.6, 0), main, 14, radius * 0.25, 0.12);
		Fx.burst(level, at.add(0, 0.8, 0), second, 6, radius * 0.3, 0.06);
	}

	/** Duri dari lantai; tall kira-kira tingginya dalam blok. */
	public void spike(ServerLevel level, Vec3 at, double tall, int life) {
		if (spike == null) {
			SkillFxEntity.spawn(level, SkillFxEntity.Kind.PILLAR, at, color, 0.24f, (float) tall, life);
		} else {
			ArcaneFxEntity.spawn(level, spike, at, (float) tall * 0.42f, life);
		}
	}

	public void beam(ServerLevel level, Vec3 from, Vec3 to, float width, int life) {
		Vec3 path = to.subtract(from);
		SkillFxEntity.spawn(level, SkillFxEntity.Kind.BEAM, from, path.normalize(), color, width, (float) path.length(), life);
		trail(level, from, to, 0.7);
	}

	/** Batu elemen yang keluar dari lingkaran sihir di langit dan mendarat di at tepat life tick lagi. */
	public void falling(ServerLevel level, Vec3 at, float size, float high, int life) {
		ArcaneFxEntity.sigil(level, ArcaneFxEntity.Kind.SIGIL_SKY, Element.valueOf(name()), at.add(0, high, 0), size * 1.6f, life + 4);
		SkillFxEntity.spawn(level, SkillFxEntity.Kind.METEOR, at, color, size, high, life);
	}

	public void trail(ServerLevel level, Vec3 from, Vec3 to, double gap) {
		Vec3 path = to.subtract(from);
		int steps = Math.min(40, Math.max(1, (int) (path.length() / gap)));
		for (int i = 0; i <= steps; i++) {
			Fx.burst(level, from.add(path.scale((double) i / steps)), i % 4 == 3 ? second : main, 1, 0.08, 0.02);
		}
	}

	/** Sabit piksel: busur dari kiri ke kanan di depan. front dan side harus tegak lurus; from dan to dalam derajat, 0 = lurus ke depan. */
	public void arc(ServerLevel level, Vec3 center, Vec3 front, Vec3 side, double radius, double from, double to) {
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
