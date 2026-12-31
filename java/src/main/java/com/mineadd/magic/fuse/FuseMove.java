package com.mineadd.magic.fuse;

import com.mineadd.entity.ArcaneFxEntity;
import com.mineadd.level.Levels;
import com.mineadd.magic.Later;
import com.mineadd.magic.Spells;
import com.mineadd.magic.Vitals;
import com.mineadd.magic.art.Rank;
import com.mineadd.magic.craft.ElementFx;
import com.mineadd.net.MovePayload;
import com.mineadd.registry.ModSounds;
import com.mineadd.showcase.Fx;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

/** Skill dan combo: badannya mengikuti {@link Course}, tiap gerakan memukul dengan caranya sendiri, dan combo menambahkan sihirnya di atas gerakan itu. */
final class FuseMove extends FuseCast {
	private static final int PATCH_PULSES = 4, SECOND = 20, HOLD = 24;
	/** Lebih jauh dari ini dari jalurnya berarti pemainnya dipindahkan sesuatu yang lain. */
	private static final double ASTRAY = 10;
	private static final float RALLY_MOST = 6, CLOSE = 3.5f;

	/** Lama tambahan untuk yang jalurnya masih bisa berubah. */
	private static final int SLACK = 40;

	private final Course course;
	/** Nomor jalur yang sedang berlaku dan tick mulainya: mengarahkan pantulan menggantinya di tengah jalan. */
	private int plan, since;
	private final Set<LivingEntity> passed = new HashSet<>();
	private final List<Vec3> patches = new ArrayList<>();
	/** Pukulan ini membawa sifat sihirnya. */
	private boolean infused;
	private final Set<LivingEntity> gripped = new HashSet<>();
	private float rallied;

	FuseMove(ServerPlayer player, Cast cast, Charge charge, Course course) {
		super(player, cast, charge, Spells.floor(player.level(), player, course.end()));
		this.course = course;
	}

	FuseMove(Mob mob, Cast cast, float damage, Rank rank, Course course) {
		super(mob, cast, damage, rank, Spells.floor((ServerLevel) mob.level(), mob, course.end()));
		this.course = course;
	}

	private void protect(int ticks) {
		if (player != null) {
			Vitals.of(player).protect(ticks);
		}
	}

	@Override
	int length() {
		return course.points.size();
	}

	/** Jangkauan gerakannya. */
	private double reach() {
		return grown(Growth.SIZE) * (cast.kind() == Kind.CONTROL ? 1.3 : cast.isUltimate() ? 1.25 : cast.kind() == Kind.JAB ? 0.8 : 1);
	}

	@Override
	void run() {
		if (cast.kind() == Kind.TRAIL) {
			last(length() + longer(PATCH_PULSES) * SECOND + SLACK, 3);
		} else if (cast.kind() == Kind.CLOAK) {
			bless(List.of(user), 100, 1);
		}
		begin();
		switch (cast.kind()) {
			case ESCAPE -> {
				protect(length());
				give(user, MobEffects.SPEED, 60, 1);
				foes(origin, 10).forEach(e -> {
					if (e instanceof Mob mob && !Levels.isBoss(e)) {
						mob.setTarget(null);
					}
				});
			}
			case SUPPORT -> friends().forEach(e -> {
				give(e, MobEffects.STRENGTH, 160, 0);
				give(e, MobEffects.RESISTANCE, 160, 0);
			});
			case MASTER -> later(length(), () -> burst(target, size, 2, 1.2f));
			case CALAMITY -> {
				fx().circle(level, target, size, length() + cast.essence().atoms().size() * ACT + FINALE);
				later(length(), () -> infused = true);
				acts(length() + 4);
			}
			default -> {}
		}
	}

	/** Semua yang mengikuti jalurnya, mulai dari tick since. */
	private void begin() {
		glide();
		for (Course.Stage stage : course.stages) {
			if (stage.end() > since) {
				play(stage);
			}
		}
		switch (cast.kind()) {
			case TRAIL -> trail();
			case TIP -> on(length(), () -> infuse(() -> {
				Vec3 at = floor(course.end());
				fx().circle(level, at, size, 16);
				burst(at, size, 1.3f, 0.7f);
				scar(cast.essence(), at, size, 1);
			}));
			case CLOAK -> cloak();
			default -> {}
		}
		if (grown(Growth.CLOSE) > 0) {
			on(length(), () -> burst(floor(course.end()), CLOSE, grown(Growth.CLOSE), 0.6f));
		}
		if (course.steers()) { // paling akhir, supaya yang lain di tick itu sudah berjalan
			for (int i = 0; i < course.turns.size(); i++) {
				int turn = i;
				on(course.turns.get(i).tick(), () -> steer(turn));
			}
		}
	}

	/** Pemainnya menempel di tembok: pandangan ke arah yang terbuka jadi arah berikutnya, dan pukulan sesudahnya sekuat arahannya. */
	private void steer(int turn) {
		int tick = course.turns.get(turn).tick();
		Difficulty.Rule rule = Difficulty.of(cast).rule();
		boolean aimed = course.steer(turn, user.getLookAngle());
		strength = aimed ? rule.best() : rule.worst();
		CastBook.judge(player, aimed ? CastBook.Verdict.TURNED : CastBook.Verdict.DRIFTED);
		if (aimed) {
			plan++;
			since = tick;
			passed.clear();
			patches.removeIf(p -> !walked(p, tick));
			Vitals.of(player).busy(player, length() - tick);
			begin();
		}
	}

	private boolean walked(Vec3 patch, int tick) {
		return course.points.subList(0, tick + 1).contains(patch);
	}

	private void infuse(Runnable strike) {
		boolean before = infused;
		infused = true;
		strike.run();
		infused = before;
	}

	/** Badannya digerakkan client pemakainya sendiri, supaya mulus; pemain tanpa client digerakkan di sini. */
	private void glide() {
		List<Vec3> points = course.points;
		boolean told = player != null && ServerPlayNetworking.canSend(player, CastBook.Glide.TYPE);
		if (told) {
			ServerPlayNetworking.send(player, new CastBook.Glide(List.copyOf(points.subList(plan == 0 ? 0 : since + 1, points.size()))));
		}
		for (int i = 0; i < points.size(); i++) {
			Vec3 at = points.get(i);
			on(i, () -> {
				if (!told) {
					user.setPos(at);
				} else if (user.position().distanceTo(at) > ASTRAY) {
					over = true;
				}
				user.resetFallDistance();
			});
		}
	}

	/** Pada tick itu di jalurnya; batal kalau pemainnya sudah tidak di sana atau jalurnya sudah berganti. Yang sudah lewat tidak diulang. */
	private void on(int tick, Runnable action) {
		int mine = plan;
		if (plan > 0 && tick <= since) {
			return;
		}
		later(tick - since, () -> {
			if (!over && mine == plan) {
				action.run();
			}
		});
	}

	private Vec3 point(int tick) {
		return course.points.get(Math.clamp(tick, 0, course.points.size() - 1));
	}

	private static Vec3 chest(Vec3 feet) {
		return feet.add(0, 1, 0);
	}

	private void play(Course.Stage stage) {
		int start = stage.start();
		double reach = reach();
		if (player != null) {
			on(start, () -> MovePayload.send(player, clip(stage)));
		}
		switch (stage.motion()) {
			case PULL -> on(start + 2, () -> {
				Vec3 at = point(start);
				Fx.ring(level, at.add(0, 0.5, 0), 6 * reach, 20, fx().main);
				Fx.sound(level, at, ModSounds.PULL, 0.6f, 1.2f);
				for (LivingEntity e : foes(at, 7 * reach)) {
					strike(e, 0.3f, at);
					Vec3 to = at.subtract(e.position()).multiply(1, 0, 1);
					if (!Levels.isBoss(e) && to.length() > 2) {
						e.setDeltaMovement(to.normalize().scale(Math.min(0.9, to.length() * 0.22)).add(0, 0.1, 0));
						e.syncVelocity = true;
					}
				}
			});
			case DODGE -> on(start, () -> {
				protect(stage.end() - start + 4);
				Fx.burst(level, chest(point(start)), fx().second, 8, 0.3, 0.05);
				Fx.sound(level, point(start), ModSounds.DODGE, 0.8f, 1);
			});
			case LEAP -> on(start, () -> {
				Vec3 at = point(start);
				shock(at, 2 * reach);
				Fx.debris(level, at, 6, 0.4);
				Fx.sound(level, at, ModSounds.DODGE, 0.8f, 0.8f);
				foes(at, 2.5 * reach).forEach(e -> {
					strike(e, 0.4f, at);
					if (!Levels.isBoss(e)) {
						Spells.toss(e, 0.45);
					}
				});
			});
			case DASH -> dash(stage, reach);
			case SPIN -> {
				for (int i = 0; i < 2; i++) {
					double roll = i * 90;
					on(start + 1 + i * 3, () -> {
						Vec3 at = point(start);
						for (int half = 0; half < 2; half++) {
							Vec3 ahead = stage.way().yRot((float) Math.toRadians(roll + half * 180));
							fx().arc(level, chest(at), ahead, new Vec3(-ahead.z, 0, ahead.x), 2.9 * reach, -90, 90);
						}
						Fx.sound(level, at, ModSounds.SLASH, 0.9f, 1.1f);
						around(at, 3.4 * reach).forEach(e -> strike(e, 0.55f, at));
					});
				}
			}
			case SLASH -> on(start + 2, () -> {
				Vec3 at = point(start), ahead = stage.way(), across = new Vec3(-ahead.z, stage.turn() % 2 == 0 ? 0.6 : -0.6, ahead.x).normalize();
				fx().arc(level, chest(at), ahead, across, 3 * reach, -75, 75);
				fx().arc(level, chest(at), ahead, across, 2.1 * reach, -65, 65);
				Fx.sound(level, at, ModSounds.SLASH, 1, 0.95f);
				around(at, 3.8 * reach).stream().filter(e -> {
					Vec3 to = e.position().subtract(at).multiply(1, 0, 1);
					return to.lengthSqr() < 1 || to.normalize().dot(ahead) > 0.2;
				}).forEach(e -> strike(e, 1, at));
			});
			case THRUST -> on(start + 2, () -> {
				Vec3 from = chest(point(start)), to = wall(from, stage.way(), 6 * reach);
				fx().beam(level, from, to, 0.16f, 6);
				Fx.sound(level, from, ModSounds.LANCE, 0.7f, 1.3f);
				along(from, to, 1.2 * reach, new HashSet<>(), 1.1f);
			});
			case SLAM -> on(stage.end() - 3, () -> {
				Vec3 at = point(stage.end() - 1);
				double high = Math.clamp(point(start).y - at.y, 0, 8), wide = (3 + high * 0.2) * reach;
				for (int i = 0; i < 8; i++) {
					double a = Math.PI * i / 4;
					fx().spike(level, floor(at.add(Math.cos(a) * wide * 0.7, 0, Math.sin(a) * wide * 0.7)), 1.2, 12);
				}
				bloom(at, wide, 0.7f);
				scar(Thing.of(Atom.SLAM), at, wide * 0.7, 0);
				foes(at, wide).forEach(e -> strike(e, 1.2f + (float) high * 0.08f, at));
			});
			default -> throw new IllegalStateException(stage.motion().name());
		}
	}

	/** Semua yang dilewati, sekali tiap lesatan. */
	private void dash(Course.Stage stage, double reach) {
		on(stage.start(), passed::clear);
		on(stage.start(), () -> Fx.sound(level, point(stage.start()), ModSounds.DODGE, 0.9f, 0.7f));
		for (int i = stage.start(); i < stage.end(); i++) {
			int tick = i;
			on(i, () -> {
				Vec3 a = chest(point(tick - 1)), b = chest(point(tick));
				fx().trail(level, a, b, 0.4);
				if (tick > 0 && course.bounces.contains(point(tick)) && !point(tick).equals(point(tick - 1))) {
					Fx.hit(level, b, element, 1.1);
					Fx.debris(level, b, 6, 0.3);
					Fx.sound(level, b, ModSounds.BOOM, 0.4f, 1.6f);
				}
				along(a, b, 1.6 * reach, passed, 0.9f);
			});
		}
	}

	private String clip(Course.Stage stage) {
		return switch (stage.motion()) {
			case PULL -> "chain";
			case DODGE -> "dodge_b";
			case LEAP -> "dodge_f";
			case DASH -> "spear1";
			case SPIN -> "scythe3";
			case SLASH -> stage.turn() % 2 == 0 ? "sword1" : "sword2";
			case THRUST -> "sword3";
			default -> "quake";
		};
	}

	private List<LivingEntity> around(Vec3 feet, double radius) {
		return near(chest(feet), radius).stream().filter(e -> !Spells.blocked(level, user, chest(feet), e.getBoundingBox().getCenter())).toList();
	}

	private void along(Vec3 a, Vec3 b, double wide, Set<LivingEntity> passed, float part) {
		for (LivingEntity e : near(a.add(b).scale(0.5), a.distanceTo(b) / 2 + wide)) {
			var box = e.getBoundingBox().inflate(wide / 2);
			if ((box.contains(a) || box.clip(a, b).isPresent()) && !Spells.blocked(level, user, a, e.getBoundingBox().getCenter()) && passed.add(e)) {
				strike(e, part, a);
			}
		}
	}

	/** Pukulan gerakannya sendiri. */
	private void strike(LivingEntity e, float part, Vec3 from) {
		boolean before = infused;
		infused |= cast.kind() == Kind.TOUCH || cast.kind() == Kind.CALAMITY;
		hit(e, infused ? part * 1.25f : part, from);
		infused = before;
	}

	@Override
	protected float bonus(LivingEntity e) {
		return infused ? super.bonus(e) : 1;
	}

	@Override
	protected void landed(LivingEntity e, float dealt, Vec3 from) {
		struck |= dealt > 0;
		if (infused) {
			super.landed(e, dealt, from);
		} else if (cast.kind() == Kind.CONTROL && gripped.add(e)) {
			freeze(e, HOLD, true);
		} else if (cast.kind() == Kind.SUPPORT && gripped.add(e)) {
			give(e, MobEffects.WEAKNESS, 80, 0);
			if (rallied < RALLY_MOST) {
				rallied++;
				friends().forEach(f -> f.heal(1));
			}
		}
	}

	// Cara sihir combo menyatu

	/** Sihirnya tertinggal di sepanjang jalur dan melukai yang menginjaknya selama empat detik. */
	private void trail() {
		int pulses = longer(PATCH_PULSES), life = length() + pulses * SECOND;
		for (int i = 0; i < length(); i++) {
			Vec3 at = point(i);
			if (patches.stream().noneMatch(p -> p.distanceToSqr(at) < 1.4 * 1.4)) {
				Vec3 floor = floor(at);
				patches.add(at);
				on(i, () -> {
					props.add(fx().circle(level, at.y - floor.y < 5 ? floor : at, size, life - 4));
					scar(cast.essence(), at, 1, 0);
				});
			}
		}
		for (int pulse = 0; pulse < pulses; pulse++) {
			on(length() + pulse * SECOND + 2, () -> {
				met.clear();
				repeat = true;
				Set<LivingEntity> burnt = new HashSet<>();
				for (Vec3 patch : patches) {
					Vec3 floor = floor(patch), at = patch.y - floor.y < 5 ? floor : patch;
					Fx.burst(level, at.add(0, 0.3, 0), fx().main, 4, 0.5, 0.04);
					foes(at, size + 0.4).stream().filter(burnt::add).forEach(e -> infuse(() -> hit(e, 0.35f, at)));
				}
			});
		}
	}

	/** Sihirnya mengelilingi pemakainya sepanjang gerakan. */
	private void cloak() {
		for (int i = 0; i < Math.max(12, length()); i += 4) {
			int tick = i;
			on(i, () -> {
				Vec3 at = point(tick);
				ElementFx fx = fx();
				for (int side = 0; side < 2; side++) {
					Vec3 ahead = front.yRot((float) (tick * 0.5 + side * Math.PI));
					fx.arc(level, chest(at), ahead, new Vec3(-ahead.z, 0, ahead.x), size * 0.7, -70, 70);
				}
				met.clear();
				foes(at, size).forEach(e -> infuse(() -> hit(e, 0.3f, at)));
				repeat = true;
			});
		}
	}
}
