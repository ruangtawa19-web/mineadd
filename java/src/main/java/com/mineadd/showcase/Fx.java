package com.mineadd.showcase;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.game.ClientboundSoundEntityPacket;
import com.mineadd.magic.craft.ElementFx;
import com.mineadd.entity.ArcaneFxEntity;
import com.mineadd.net.ShakePayload;
import com.mineadd.registry.ModParticles;
import com.mineadd.registry.ModParticles.Element;
import com.mineadd.registry.ModSounds;
import com.mineadd.registry.SkillParticleOptions;
import java.util.EnumMap;
import java.util.Map;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Pembantu efek dari sisi server: partikel, suara, guncangan. */
public final class Fx {
	/** Tick terakhir suara kena tiap elemen berbunyi: sepuluh musuh yang kena bersamaan cukup satu suara. */
	private static final Map<Element, Long> HEARD = new EnumMap<>(Element.class);
	/** Mulai ukuran ini benturannya berbunyi sebagai ledakan. */
	private static final double BLAST = 2.2;
	private static long lastBlast = Long.MIN_VALUE;

	private Fx() {}

	public static void burst(ServerLevel level, Vec3 at, ParticleOptions type, int count, double spread, double speed) {
		level.sendParticles(type, at.x, at.y, at.z, count, spread, spread, spread, speed);
	}

	public static void arcane(ServerLevel level, Vec3 at, int count, double spread, double speed) {
		burst(level, at, ModParticles.ARCANE, count, spread, speed);
	}

	/** Pecahan lantai yang terlempar. */
	public static void debris(ServerLevel level, Vec3 at, int count, double spread) {
		level.sendParticles(ModParticles.RUBBLE, at.x, at.y + 0.2, at.z, count, spread, 0.1, spread, 0.12);
		level.sendParticles(ModParticles.DUST, at.x, at.y + 0.2, at.z, count / 5 + 1, spread, 0.1, spread, 0.05);
	}

	/** Benturan khas elemennya, tepat di titik kena, dengan percikan dan suaranya; size = setengah lebarnya. */
	public static void hit(ServerLevel level, Vec3 at, Element element, double size) {
		big(level, at, element.hit, size, 0);
		burst(level, at, element.streak, (int) Math.min(26, 5 + size * 4), size * 0.12, 0.2 + size * 0.09);
		big(level, at, element.flash, size * 1.2, 0);
		burst(level, at, element.bit, (int) Math.min(14, 3 + size * 3), size * 0.1, 0.1 + size * 0.04);
		Long before = HEARD.put(element, level.getGameTime());
		if (before != null && before == level.getGameTime()) {
			return;
		}
		if (size >= BLAST) {
			lastBlast = level.getGameTime();
			sound(level, at, ModSounds.blast(element), 1, vary(level, 1.1 - Math.min(5, size) * 0.04));
		} else {
			sound(level, at, ModSounds.hit(element), (float) Math.min(1, 0.5 + size * 0.25), vary(level, 1.1 - size * 0.07));
		}
	}

	/** Nada digeser sedikit tiap kali, supaya suara yang sering terdengar tidak seperti rekaman yang diulang. */
	private static float vary(ServerLevel level, double pitch) {
		return (float) (pitch * (0.96 + level.getRandom().nextFloat() * 0.08));
	}

	/** Sihir lepas dari tangan: lingkaran sihir di depan tangan dan di lantai, bunyi elemennya, dan kilat kecil. */
	public static void cast(ServerLevel level, LivingEntity caster, Vec3 hand, Element element) {
		cast(level, caster, hand, element, true);
	}

	/** floor = false untuk sihir yang sudah punya lingkarannya sendiri di kaki perapalnya. */
	public static void cast(ServerLevel level, LivingEntity caster, Vec3 hand, Element element, boolean floor) {
		ArcaneFxEntity.sigilHand(level, caster, element, hand, 0.62f, 16, false);
		if (floor) {
			ArcaneFxEntity.sigil(level, ArcaneFxEntity.Kind.SIGIL_FLOOR, element, ground(level, caster).add(0, 0.06, 0), 1.7f, 22);
		}
		big(level, hand, element.flash, 0.35, 0);
		burst(level, hand, element.bit, 5, 0.08, 0.08);
		sound(level, hand, ModSounds.cast(element), 0.9f, vary(level, 1));
	}

	/** Lantai di bawah kaki, paling jauh 3 blok; kalau tidak ada, di kakinya. */
	private static Vec3 ground(ServerLevel level, LivingEntity who) {
		Vec3 from = who.position().add(0, 0.5, 0);
		HitResult floor = level.clip(new ClipContext(from, from.add(0, -3.5, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, who));
		return floor.getType() == HitResult.Type.MISS ? who.position() : floor.getLocation();
	}

	/** Dentuman besar dengan guncangan, untuk ledakan penutup. */
	public static void boom(ServerLevel level, Vec3 at, float strength) {
		// Ledakan elemen di tick yang sama sudah berisi dentuman; dua dentuman penuh sekaligus malah jadi keruh
		boolean covered = lastBlast == level.getGameTime();
		sound(level, at, ModSounds.BOOM, covered ? 0.45f : 0.8f + strength * 0.5f, 1.15f - strength * 0.15f);
		shake(level, at, 20 + strength * 10, 0.25f + strength * 0.2f, 8 + (int) (strength * 5));
	}

	/** Gelombang yang melebar di tanah sampai radius. */
	public static void shock(ServerLevel level, Vec3 at, Element element, double radius) {
		double lift = level.getRandom().nextDouble() * 0.03;
		big(level, at.add(0, 0.09 + lift, 0), element.shock, radius * 1.09, 0);
		big(level, at.add(0, 0.04 + lift, 0), element.scar, radius * 0.75, 0);
	}

	/** Sabetan senjata; roll memutar sabitnya dalam derajat, 0 = dari atas ke bawah. */
	public static void cut(ServerLevel level, Vec3 at, Element element, double size, double roll) {
		big(level, at, element.cut, size, Math.toRadians(roll));
	}

	/** Jumlah 0 berarti tepat satu partikel dan "kecepatannya" sampai apa adanya di client, jadi dipakai membawa ukuran. */
	private static void big(ServerLevel level, Vec3 at, ParticleOptions type, double size, double roll) {
		if (type == null) { // elemen ini tidak punya gambarnya; mengirimnya akan memutus koneksi pemain
			if (FabricLoader.getInstance().isDevelopmentEnvironment()) {
				throw new IllegalArgumentException("Partikel ini tidak ada untuk elemen itu");
			}
			return;
		}
		level.sendParticles(type, at.x, at.y, at.z, 0, size, roll, 0, 1);
	}

	/** Kepulan saat Lio atau klonnya muncul dan lenyap. */
	public static void shadow(ServerLevel level, Vec3 at, int count) {
		burst(level, at, ModParticles.SMOKE, count, 0.3, 0.03);
		burst(level, at, ModParticles.EYE, 2, 0.45, 0);
	}

	public static void line(ServerLevel level, Vec3 from, Vec3 to) {
		arc(level, from, to, Vec3.ZERO);
	}

	/** Seperti {@link #line}, tapi melengkung sejauh bend di tengah jalan. */
	public static void arc(ServerLevel level, Vec3 from, Vec3 to, Vec3 bend) {
		Vec3 delta = to.subtract(from);
		int steps = Math.max(1, (int) (delta.length() / 0.35));
		for (int i = 0; i <= steps; i++) {
			double t = (double) i / steps;
			Vec3 p = from.add(delta.scale(t)).add(bend.scale(Math.sin(Math.PI * t)));
			level.sendParticles(i % 5 == 2 ? ModParticles.RUNE : ModParticles.ARCANE, p.x, p.y, p.z, 1, 0.03, 0.03, 0.03, 0);
		}
	}

	/** Lengkungan sihir dasar: piksel berwarna elemennya, diselingi partikelnya. */
	public static void arc(ServerLevel level, Vec3 from, Vec3 to, Vec3 bend, Element element) {
		ElementFx fx = ElementFx.of(element);
		Vec3 delta = to.subtract(from);
		int steps = Math.max(1, (int) (delta.length() / 0.35));
		for (int i = 0; i <= steps; i++) {
			double t = (double) i / steps;
			Vec3 p = from.add(delta.scale(t)).add(bend.scale(Math.sin(Math.PI * t)));
			level.sendParticles(i % 6 == 2 ? fx.second : i % 3 == 0 ? fx.main : new SkillParticleOptions(fx.color, 1.1f, 0), p.x, p.y, p.z, 1, 0.03, 0.03, 0.03, 0);
		}
	}

	public static void ring(ServerLevel level, Vec3 center, double radius, int points, ParticleOptions type) {
		for (int i = 0; i < points; i++) {
			double a = Math.PI * 2 * i / points;
			level.sendParticles(type, center.x + Math.cos(a) * radius, center.y, center.z + Math.sin(a) * radius,
					1, 0, 0, 0, 0);
		}
	}

	/** Bunyi yang hanya didengar satu pemain. */
	public static void whisper(ServerPlayer player, SoundEvent sound, float volume, float pitch) {
		player.connection.send(new ClientboundSoundEntityPacket(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(sound), SoundSource.HOSTILE, player, volume, pitch, player.getRandom().nextLong()));
	}

	public static void sound(ServerLevel level, Vec3 at, SoundEvent sound, float volume, float pitch) {
		level.playSound(null, at.x, at.y, at.z, sound, SoundSource.HOSTILE, volume, pitch);
	}

	public static void shake(ServerLevel level, Vec3 center, double range, float strength, int ticks) {
		for (ServerPlayer p : level.players()) {
			if (p.distanceToSqr(center) < range * range && ServerPlayNetworking.canSend(p, ShakePayload.TYPE)) {
				ServerPlayNetworking.send(p, new ShakePayload(strength, ticks));
			}
		}
	}
}
