package com.mineadd.magic.art;

import com.mineadd.entity.SkillFxEntity;
import com.mineadd.item.BeginnerWandItem;
import com.mineadd.magic.Spells;
import com.mineadd.magic.craft.Blow;
import com.mineadd.magic.craft.ElementFx;
import com.mineadd.magic.craft.Power;
import com.mineadd.net.MovePayload;
import com.mineadd.registry.ModParticles;
import com.mineadd.registry.ModSounds;
import com.mineadd.showcase.Fx;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;

/** Satu jurus yang sedang berjalan: menjalankan ketukan dari {@link Form}. Arahnya dikunci saat dipakai, tempatnya mengikuti pemain. */
final class ArtCast extends Blow {
	private static final int DROP = 8, FALL = 14, MINE_LIFE = 200;
	private static final double ARM = 4.2, STEP = 1.9;
	/** Benda sekali jalan ini sudah mengunjungi siapa saja, untuk mencari sasaran berikutnya. */
	private final List<LivingEntity> hunted = new ArrayList<>();
	private final Rank rank;

	private ArtCast(ServerPlayer player, Art art, Rank rank, Power power) {
		super(player, art.form().spell(), art.first(), art.effects(), 1, 1, 0, power, Spells.aim(player.level(), player));
		this.rank = rank;
	}

	static boolean hasTarget(ServerPlayer player, Art art) {
		return !art.form().hunts() || new ArtCast(player, art, Rank.D, Power.PLAIN).first() != null;
	}

	static void start(ServerPlayer player, Art art, Rank rank, Power power) {
		ArtCast cast = new ArtCast(player, art, rank, power);
		cast.self();
		cast.flourish();
		if (art.form().area == Area.ZONE) {
			cast.fx().circle(cast.level, cast.target, 2.8 * cast.size, 30);
		}
		for (Beat beat : art.form().beats) {
			cast.later(beat.delay(), () -> beat.act().accept(cast, art.form().share(beat)));
		}
	}

	/** Mulai rank S jurusnya berhias: cincin emas di kaki, makin ramai sampai SSS. */
	private void flourish() {
		for (int i = Rank.S.ordinal(); i <= rank.ordinal(); i++) {
			Fx.ring(level, origin.add(0, 0.15 + (i - Rank.S.ordinal()) * 0.55, 0), 1.1, 14, ModParticles.MOTE);
		}
	}

	private Vec3 here() {
		return player.position();
	}

	private static double cos(double half) {
		return Math.cos(Math.toRadians(half));
	}

	private static Vec3 around(Vec3 at, double angle, double far) {
		return at.add(Math.cos(angle) * far, 0, Math.sin(angle) * far);
	}

	private void whoosh(float pitch) {
		Fx.sound(level, here(), ModSounds.SLASH, 0.9f, pitch);
	}

	// Gerakan badan

	void pose(String clip) {
		MovePayload.send(player, clip);
	}

	void dash(double speed, double up) {
		if (player.isPassenger()) {
			return;
		}
		player.setDeltaMovement(front.scale(speed).add(0, up, 0));
		player.syncVelocity = true;
		player.resetFallDistance();
		Fx.debris(level, here(), 5, 0.3);
		Fx.sound(level, here(), ModSounds.DODGE, 0.7f, 0.9f);
	}

	void behind() {
		LivingEntity foe = first();
		if (foe == null || player.isPassenger()) {
			return;
		}
		hunted.add(foe);
		Vec3 back = foe.position().subtract(here()).multiply(1, 0, 1).normalize();
		appear(foe, foe.position().add(back.scale(foe.getBbWidth() / 2 + 1)));
	}

	/** Pindah sekejap ke dekat musuh dan menghadapnya. Tempat yang buntu, tidak berlantai, atau di balik dinding dilewati. */
	private void appear(LivingEntity foe, Vec3 want) {
		Vec3 at = floor(want), from = here();
		if (Math.abs(at.y - foe.getY()) > 1.6 || !level.noCollision(player, player.getBoundingBox().move(at.subtract(from))) || Spells.blocked(level, player, eye, at.add(0, 1, 0))) {
			return;
		}
		Vec3 to = foe.position().subtract(at);
		Fx.burst(level, from.add(0, 0.9, 0), fx().main, 14, 0.3, 0.05);
		player.teleportTo(level, at.x, at.y, at.z, java.util.Set.of(), (float) Math.toDegrees(Math.atan2(-to.x, to.z)), player.getXRot(), true);
		player.resetFallDistance();
		Fx.burst(level, at.add(0, 0.9, 0), fx().second, 8, 0.4, 0.05);
		Fx.sound(level, at, ModSounds.BLINK, 0.6f, 1.1f);
	}

	void pull(double radius, boolean aimed) {
		Vec3 at = aimed ? target : here();
		double reach = radius * size;
		for (int i = 0; i < 12; i++) {
			Vec3 edge = around(Vec3.ZERO, Math.PI * i / 6, reach);
			level.sendParticles(i % 2 == 0 ? fx().main : fx().second, at.x + edge.x, at.y + 0.6, at.z + edge.z, 0, -edge.x * 0.14, 0.03, -edge.z * 0.14, 1);
		}
		Fx.sound(level, at, ModSounds.PULL, 0.5f, 1.3f);
		for (LivingEntity e : foes(at, reach)) {
			Vec3 to = at.subtract(e.position()).multiply(1, 0, 1);
			double weight = 1 - e.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE), far = to.length() - 1.6;
			if (far > 0 && weight > 0) {
				e.setDeltaMovement(to.normalize().scale(Math.min(0.75, far * 0.3) * weight).add(0, 0.08, 0));
				e.syncVelocity = true;
			}
		}
	}

	// Dari pemain

	void cut(float part, double reach, double half, double tilt) {
		double a = Math.toRadians(tilt), arc = Math.min(half + 15, 110), far = reach * size;
		Vec3 across = side.scale(Math.cos(a)).add(0, Math.sin(a), 0), middle = here().add(0, 1.1, 0);
		fx().arc(level, middle, front, across, far * 0.9, -arc, arc);
		fx().arc(level, middle, front, across, far * 0.6, -arc * 0.85, arc * 0.85);
		whoosh(1.15f - (float) reach * 0.06f);
		sweep(here(), far, cos(half), part);
	}

	void spin(float part, double radius, double height) {
		double turn = level.getRandom().nextInt(360), far = radius * size;
		fx().arc(level, here().add(0, height, 0), front, side, far * 0.92, turn, turn + 320);
		whoosh(1 + (float) height * 0.12f);
		foes(here(), far).forEach(e -> hit(e, part, here()));
	}

	void stab(float part, double reach, double width, double shift) {
		Vec3 from = player.getEyePosition().add(0, -0.35, 0).add(side.scale(shift)), end = wall(from, look, reach * size);
		fx().beam(level, from.add(look.scale(0.7)), end, (float) (0.09 + width * 0.05), 7);
		Fx.hit(level, end, element, 0.7);
		whoosh(1.35f);
		line(from, end, width * size, part);
	}

	void wave(float part, double reach, double width, double tilt) {
		Vec3 from = player.getEyePosition().add(0, -0.4, 0), up = side.cross(look);
		double a = Math.toRadians(tilt), wide = width * size;
		Vec3 across = side.scale(Math.cos(a)).add(up.scale(Math.sin(a)));
		Set<LivingEntity> done = new HashSet<>();
		whoosh(0.95f);
		for (int i = 1; i * 1.4 <= reach; i++) {
			int step = i;
			later(i - 1, () -> {
				Vec3 at = from.add(look.scale(step * 1.4));
				if (Spells.blocked(level, player, from, at)) {
					return;
				}
				fx().arc(level, at.subtract(look.scale(wide * 0.6)), look, across, wide * 0.95, -62, 62);
				for (LivingEntity e : foes(at.subtract(0, 1, 0), wide)) {
					if (done.add(e)) {
						hit(e, part, from);
					}
				}
			});
		}
	}

	void slam(float part, double radius, double ahead) {
		Vec3 at = floor(here().add(front.scale(ahead)));
		spikes(at, radius * size * 0.7, 8, 1.2);
		burst(at, radius * size, part, (float) Math.min(1.2, radius * 0.22));
	}

	private void spikes(Vec3 at, double far, int count, double tall) {
		for (int i = 0; i < count; i++) {
			Vec3 out = around(at, Math.PI * 2 * i / count + 0.2, far);
			if (!Spells.blocked(level, player, at.add(0, 1, 0), out.add(0, 1, 0))) {
				fx().spike(level, floor(out), tall + i % 3 * 0.3, 15);
			}
		}
	}

	void row(float part, double length, double width) {
		Vec3 from = here();
		Set<LivingEntity> done = new HashSet<>();
		int steps = (int) (length * size / STEP);
		for (int i = 0; i < steps; i++) {
			int step = i;
			later(i, () -> {
				Vec3 want = from.add(front.scale(1.6 + step * STEP));
				if (Spells.blocked(level, player, from.add(0, 1.2, 0), want.add(0, 1.2, 0))) {
					return;
				}
				Vec3 at = floor(want);
				for (int s = -1; s <= 1; s++) {
					fx().spike(level, floor(want.add(side.scale(s * width * size * 0.45))), (s == 0 ? 1.7 : 1.1) + step * 0.06, 16);
				}
				Fx.debris(level, at, 4, 0.4);
				Fx.sound(level, at, ModSounds.hit(element), 0.5f, 0.9f + step * 0.05f);
				for (LivingEntity e : foes(at, Math.max(width, STEP) * size)) {
					if (done.add(e)) {
						hit(e, part, from);
					}
				}
			});
		}
	}

	void cone(float part, double reach, double half) {
		Vec3 from = BeginnerWandItem.tip(player);
		double spread = Math.tan(Math.toRadians(half)) * 0.6;
		for (int i = 0; i < 26; i++) {
			var random = level.getRandom();
			Vec3 out = look.add(random.nextGaussian() * spread * 0.5, random.nextGaussian() * spread * 0.3, random.nextGaussian() * spread * 0.5);
			level.sendParticles(i % 4 == 0 ? fx().second : fx().main, from.x, from.y, from.z, 0, out.x, out.y, out.z, 0.35 + random.nextDouble() * reach * 0.06);
		}
		Fx.sound(level, from, ModSounds.cast(element), 0.6f, 0.8f);
		sweep(here(), reach * size, cos(half), part);
	}

	void fan(float part, double reach, double half, int count) {
		Vec3 from = player.getEyePosition().add(0, -0.4, 0);
		for (int i = 0; i < count; i++) {
			Vec3 way = look.yRot((float) Math.toRadians(half * (1 - 2.0 * i / (count - 1))));
			fx().beam(level, from.add(way.scale(0.8)), wall(from, way, reach * size), 0.08f, 6);
		}
		whoosh(1.4f);
		sweep(here(), reach * size, cos(half), part);
	}

	void ring(float part, double radius) {
		double far = radius * size;
		spikes(here(), far * 0.75, 10, 1.1);
		shock(here(), far);
		Fx.sound(level, here(), ModSounds.SPIKE, 0.8f, 1);
		foes(here(), far).forEach(e -> hit(e, part, here()));
	}

	void orbit(float part, double radius, int delay) {
		double far = radius * size;
		for (int i = 0; i < 4; i++) {
			double a = Math.PI * i / 2 + delay * 0.09;
			Vec3 from = around(here(), a, far * 0.8).add(0, 1, 0), to = around(here(), a + 0.8, far * 0.8).add(0, 1, 0);
			SkillFxEntity.spawn(level, SkillFxEntity.Kind.ORB, from, ElementFx.of(element).color, 0.32f, 0, 9);
			fx().trail(level, from, to, 0.35);
		}
		foes(here(), far).forEach(e -> hit(e, part, here()));
	}

	// Di titik yang dibidik

	void zone(float part, double radius) {
		fx().beam(level, tip, target.add(0, 0.6, 0), 0.12f, 6);
		burst(target, radius * size, part, 0.8f);
	}

	void volley(float part, double radius, int count, int seed) {
		double far = radius * size;
		for (int i = 0; i < count; i++) {
			// Spiral bunga matahari: merata tanpa undian
			Vec3 at = floor(around(target, (seed + i) * 2.4, far * 0.9 * Math.sqrt((i + 0.5) / count)));
			SkillFxEntity.spawn(level, SkillFxEntity.Kind.METEOR, at, fx().color, 0.38f, 8, DROP);
			later(DROP, () -> Fx.hit(level, at.add(0, 0.4, 0), element, 0.9));
		}
		later(DROP, () -> foes(target, far).forEach(e -> hit(e, part, target)));
	}

	void fall(float part, double radius) {
		fx().falling(level, target, (float) (0.8 + radius * 0.3), 11, FALL);
		Fx.sound(level, target, ModSounds.FALL, 1, 1.1f);
		later(FALL, () -> burst(target, radius * size, part, 1.1f));
	}

	void pillar(float part, double radius, double tall) {
		double far = radius * size;
		fx().spike(level, target, tall, 14);
		spikes(target, far * 0.6, 5, tall * 0.7);
		shock(target, far);
		Fx.sound(level, target, ModSounds.SPIKE, 0.9f, 1.2f - (float) tall * 0.1f);
		foes(target, far).forEach(e -> hit(e, part, target));
	}

	void whirl(float part, double radius, double drift) {
		Vec3 want = target.add(front.scale(drift)), at = floor(Spells.blocked(level, player, target.add(0, 1, 0), want.add(0, 1, 0)) ? target : want);
		double far = radius * size, turn = level.getRandom().nextInt(360);
		for (int i = 0; i < 3; i++) {
			fx().arc(level, at.add(0, 0.4 + i * 0.9, 0), front, side, far * (0.55 + i * 0.2), turn + i * 90, turn + i * 90 + 260);
		}
		whoosh(0.8f);
		foes(at, far).forEach(e -> hit(e, part, at));
	}

	void wall(float part, double width) {
		double half = width * size;
		for (int i = -3; i <= 3; i++) {
			Vec3 at = floor(target.add(side.scale(half * i / 3)));
			fx().spike(level, at, 2.4 - Math.abs(i) * 0.15, 15);
			Fx.burst(level, at.add(0, 1.2, 0), fx().main, 3, 0.3, 0.03);
		}
		Fx.sound(level, target, ModSounds.cast(element), 0.7f, 0.8f);
		Vec3 up = target.add(0, 0.9, 0);
		line(up.add(side.scale(-half)), up.add(side.scale(half)), 2, part);
	}

	void mine(float part, double radius) {
		boolean[] sprung = {false};
		double far = radius * size;
		fx().circle(level, target, far * 0.6, MINE_LIFE);
		for (int t = 10; t <= MINE_LIFE; t += 4) {
			later(t, () -> {
				if (!sprung[0] && !foes(target, far * 0.6).isEmpty()) {
					sprung[0] = true;
					spikes(target, far * 0.5, 7, 1.4);
					burst(target, far, part, 0.8f);
				}
			});
		}
	}

	// Ke satu sasaran

	void shot(float part, double reach) {
		LivingEntity aimed = BeginnerWandItem.aimed(level, player);
		Vec3 from = BeginnerWandItem.tip(player), way = (aimed == null ? eye.add(look.scale(reach)) : aimed.getBoundingBox().getCenter()).subtract(from).normalize();
		Vec3 end = wall(from, way, reach);
		double full = from.distanceTo(end), pace = 2.6;
		boolean[] landed = {false};
		Fx.sound(level, from, ModSounds.cast(element), 0.5f, 1.3f);
		for (int i = 0; i * pace < full; i++) {
			int step = i;
			later(i, () -> {
				if (landed[0]) {
					return;
				}
				Vec3 a = from.add(way.scale(step * pace)), b = from.add(way.scale(Math.min(full, (step + 1) * pace)));
				fx().beam(level, a, b, 0.16f, 3);
				LivingEntity struck = Spells.enemies(level, a.add(b).scale(0.5), pace).stream()
						.filter(e -> e.getBoundingBox().inflate(0.4).clip(a, b).isPresent() || e.getBoundingBox().inflate(0.4).contains(a))
						.min(java.util.Comparator.comparingDouble(e -> e.distanceToSqr(from))).orElse(null);
				if (struck != null || (step + 1) * pace >= full) {
					landed[0] = true;
					if (struck != null) {
						hit(struck, part, from);
					} else {
						Fx.hit(level, b, element, 0.9);
					}
				}
			});
		}
	}

	void strike(float part, double roll) {
		LivingEntity foe = hunted.isEmpty() ? null : hunted.getLast();
		if (foe == null || !foe.isAlive() || foe.distanceTo(player) > ARM + foe.getBbWidth()) {
			foe = foes(here(), ARM * size).stream().filter(e -> e.position().subtract(here()).multiply(1, 0, 1).normalize().dot(front) > 0.2 || e.distanceTo(player) < 1.2)
					.min(java.util.Comparator.comparingDouble(player::distanceToSqr)).orElse(null);
		}
		Vec3 way = foe == null ? front : foe.position().subtract(here()).multiply(1, 0, 1).normalize(), across = new Vec3(-way.z, 0, way.x);
		double a = Math.toRadians(roll);
		fx().arc(level, here().add(0, 1.1, 0), way.lengthSqr() < 0.1 ? front : way, across.scale(Math.cos(a)).add(0, Math.sin(a), 0), 2.4, -60, 60);
		whoosh(1.2f);
		if (foe != null) {
			hunted.add(foe);
			hit(foe, part, here());
		}
	}

	void seek(float part, double range, boolean rush) {
		hunted.removeIf(e -> !e.isAlive());
		LivingEntity last = hunted.isEmpty() ? null : hunted.getLast(), foe;
		Vec3 from = last == null || rush ? rush ? here().add(0, 1, 0) : tip : last.getBoundingBox().getCenter();
		if (last == null) {
			foe = first();
		} else {
			foe = next(last.getBoundingBox().getCenter(), range * size, hunted);
			if (foe == null) { // semua sudah kena, mulai lagi dari yang pertama
				foe = hunted.getFirst();
				hunted.clear();
			}
		}
		if (foe == null) {
			return;
		}
		hunted.add(foe);
		if (rush && foe.distanceTo(player) > 1.8) {
			appear(foe, foe.position().add(here().subtract(foe.position()).multiply(1, 0, 1).normalize().scale(foe.getBbWidth() / 2 + 0.9)));
		}
		fx().beam(level, from, foe.getBoundingBox().getCenter(), 0.11f, 7);
		whoosh(1.3f);
		hit(foe, part, from);
	}
}
