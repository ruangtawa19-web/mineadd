package com.mineadd.entity.boss;

import com.mineadd.entity.SkillFxEntity;
import com.mineadd.entity.monster.MobBolt;
import com.mineadd.registry.ModBlocks;
import com.mineadd.registry.ModParticles;
import com.mineadd.registry.ModParticles.Element;
import com.mineadd.showcase.Fx;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Penjaga Akar, bos lantai 10: gunungan akar yang menduduki lubang turun. Di fase dua ia membuka rusuknya untuk
 * menyembuhkan diri; memukul jantungnya saat itu jauh lebih sakit dan bisa membuatnya terhuyung.
 * Angka tick mengikuti detik gerakan di java/models/root_warden.py.
 */
public class RootWarden extends HydraBoss {
	private static final int SIGN = 0x7CCFFF;
	/** Tanda pukulannya muncul dan arahnya dikunci di tick ini; sisanya waktu untuk menghindar. */
	private static final int SIGHT = 5;
	private static final int POUND = 22, LASH = 21, HURL = 24, CAGE = 40;
	private static final double POUND_RADIUS = 3.6, LASH_LENGTH = 15, LASH_WIDTH = 1.5, SPROUT_RADIUS = 2.2, CAGE_RADIUS = 5;
	/** Rusuknya terbuka dari dan sampai tick ini. */
	private static final int OPEN = 16, SHUT = 100;
	private static final float HEART_WEAKNESS = 2.5f;
	/** Bagian nyawa yang harus hilang selama jantungnya terbuka supaya ia terhuyung, dan yang pulih tiap denyut. */
	private static final double HEART_BREAK = 0.08, HEART_BEAT = 0.015;

	private final BlockState root = Blocks.MANGROVE_ROOTS.defaultBlockState(), bark = ModBlocks.LUMA_LOG.defaultBlockState(), rock = ModBlocks.AZURE_ROCK.defaultBlockState();
	private final Skill heart;
	private final List<Vec3> marks = new ArrayList<>();
	private Vec3 spot = Vec3.ZERO;
	/** Nyawa saat rusuknya mulai terbuka, ditambah yang pulih sesudahnya. */
	private float before;
	private double gap;

	public RootWarden(EntityType<? extends RootWarden> type, Level level) {
		super(type, level, new Move(14, 30, 0, 3.4, 20), new Voice(SoundEvents.WARDEN_AMBIENT, SoundEvents.WOOD_BREAK, SoundEvents.WARDEN_DEATH, 0.55f));
		skill("pound", 1, SIGHT, 44, 0, 6, this::pound);
		skill("lash", 1, SIGHT, 36, 2, 13, this::lash);
		skill("sprout", 1, 10, 62, 0, 28, this::sprout);
		skill("hurl", 1, 20, 42, 6, 32, this::hurl);
		skill("cage", 2, 8, 54, 0, 22, true, true, this::cage);
		heart = skill("heart", 2, 4, 112, 0, 32, false, false, this::heart);
	}

	@Override
	protected Element element() {
		return Element.FROST;
	}

	@Override
	protected void attack(ServerLevel server, int tick) {
		if (tick == attack.hit()) {
			Fx.cut(server, ahead(3).add(0, 1.6, 0), Element.WIND, 4, 80);
			playSound(SoundEvents.WARDEN_ATTACK_IMPACT, 1.4f, 0.6f);
			strike(server, attack.max() + 1.5, 0, 1, Element.STONE);
		}
	}

	private void pound(ServerLevel server, int tick) {
		if (tick == SIGHT) {
			spot = ahead(4.6);
			warn(server, spot, POUND_RADIUS, POUND - SIGHT, SIGN);
			playSound(SoundEvents.WARDEN_ANGRY, 2, 0.5f);
		} else if (tick == POUND) {
			blast(server, spot, POUND_RADIUS, 1.6, 0.5);
			Fx.boom(server, spot, 1);
			thorns(server, spot, POUND_RADIUS * 0.8, 9, 0.3f, 1.8f);
		} else if (phase() == 2 && (tick == POUND + 7 || tick == POUND + 14)) {
			// Gelombang akar yang melebar: lompat tepat waktu, atau berdiri di dalamnya
			double out = tick == POUND + 7 ? 7 : 10;
			thorns(server, spot, out, (int) (out * 2.4), 0.25f, 1.4f);
			Fx.sound(server, spot, SoundEvents.ROOTED_DIRT_BREAK, 2, 0.5f);
			for (LivingEntity e : victims(spot, out + 1)) {
				if (e.onGround() && e.position().subtract(spot).horizontalDistance() > out - 1.4) {
					harm(e, 0.8);
				}
			}
		}
	}

	/** Lurus ke depan; yang kena ditarik ke dekatnya. */
	private void lash(ServerLevel server, int tick) {
		if (tick == SIGHT) {
			spot = forward();
			for (double d = 2.5; d < LASH_LENGTH; d += 2.4) {
				warn(server, position().add(spot.scale(d)), LASH_WIDTH, LASH - SIGHT, SIGN);
			}
			playSound(SoundEvents.ROOTED_DIRT_BREAK, 2, 0.6f);
		} else if (tick == LASH) {
			playSound(SoundEvents.TRIDENT_RIPTIDE_3.value(), 1.6f, 0.7f);
			for (double d = 2; d < LASH_LENGTH; d += 1.1) {
				Vec3 at = position().add(spot.scale(d));
				SkillFxEntity.thorn(server, root, at.add(random.nextGaussian() * 0.4, 0, random.nextGaussian() * 0.4), 0.22f, 1.1f, 14);
				Fx.debris(server, at, 4, 0.4);
			}
			for (LivingEntity e : victims(position(), LASH_LENGTH + 1)) {
				Vec3 to = e.position().subtract(position()).multiply(1, 0, 1);
				double along = to.dot(spot);
				if (along > 0 && to.subtract(spot.scale(along)).length() < LASH_WIDTH + e.getBbWidth() / 2 && harm(e, 1.1)) {
					Fx.hit(server, e.getBoundingBox().getCenter(), Element.WIND, 0.8);
					Vec3 pull = spot.scale(-Math.min(1.6, along * 0.13));
					e.setDeltaMovement(pull.x, 0.35, pull.z);
					e.hurtMarked = true;
				}
			}
		}
	}

	/** Tiga gelombang akar di bawah kaki semua lawan. Berhenti bergerak berarti kena. */
	private void sprout(ServerLevel server, int tick) {
		int beat = tick - 12;
		if (tick == 0) {
			marks.clear();
		}
		if (beat < 0 || beat > 42 || beat % 14 != 0) {
			return;
		}
		for (Vec3 at : marks) {
			blast(server, at, SPROUT_RADIUS, 1.1, 0.55);
			SkillFxEntity.thorn(server, bark, at, 0.5f, 3.4f, 18);
			thorns(server, at, 1.3, 5, 0.25f, 2);
		}
		marks.clear();
		if (beat < 42) {
			victims(position(), 30).stream().limit(8).forEach(e -> marks.add(new Vec3(e.getX(), e.onGround() ? e.getY() : Math.min(e.getY(), getY() + 1), e.getZ())));
			marks.forEach(at -> warn(server, at, SPROUT_RADIUS, 14, SIGN));
			playSound(SoundEvents.ROOTED_DIRT_BREAK, 2, 0.5f);
		}
	}

	/** Mencabut batu dari lantai lalu melemparnya; di fase dua tiga sekaligus. */
	private void hurl(ServerLevel server, int tick) {
		if (tick == 10) {
			Fx.debris(server, ahead(2), 30, 1);
			playSound(SoundEvents.DEEPSLATE_BREAK, 2, 0.5f);
		} else if (tick == 16) {
			marks.clear();
			Vec3 aim = targetSpot(12).subtract(position());
			for (int i = phase() == 2 ? -1 : 0; i <= (phase() == 2 ? 1 : 0); i++) {
				Vec3 at = position().add(aim.yRot((float) Math.toRadians(i * 24)));
				marks.add(at);
				warn(server, at, 3, HURL - 16 + 18, SIGN);
			}
		} else if (tick == HURL) {
			playSound(SoundEvents.WARDEN_ATTACK_IMPACT, 2, 0.5f);
			Vec3 hand = ahead(1.5).add(0, 7.2, 0);
			double gravity = 0.05;
			int time = 18;
			for (Vec3 at : marks) {
				Vec3 way = at.subtract(hand).scale(1.0 / time).add(0, gravity * (time - 1) / 2, 0);
				MobBolt.hurl(this, hand, way, rock, 1.3f, Element.STONE, ModParticles.RUBBLE).falling(gravity).then((level, victim) -> {
					Vec3 hit = victim == null ? at : victim.position();
					blast(level, hit, 3, 1.4, 0.4);
					thorns(level, hit, 1.8, 5, 0.22f, 1.2f);
				});
			}
		}
	}

	/** Pagar akar mengelilingi sasaran dengan satu celah, lalu isinya diremas. */
	private void cage(ServerLevel server, int tick) {
		if (tick == 10) {
			spot = targetSpot(6);
			gap = random.nextDouble() * Math.PI * 2;
			for (int i = 0; i < 16; i++) {
				double a = gap + Math.PI * 2 * (i + 1.5) / 18; // dua batang di kanan kiri gap dikosongkan
				SkillFxEntity.thorn(server, i % 2 == 0 ? bark : root, spot.add(Math.cos(a) * CAGE_RADIUS, 0, Math.sin(a) * CAGE_RADIUS), 0.4f, 3.2f, CAGE + 6 - 10);
			}
			warn(server, spot, CAGE_RADIUS - 0.4, CAGE - 10, SIGN);
			Fx.sound(server, spot, SoundEvents.ROOTED_DIRT_BREAK, 2, 0.5f);
		} else if (tick > 12 && tick < CAGE && tick % 4 == 0) {
			for (LivingEntity e : victims(spot, CAGE_RADIUS + 0.8)) {
				Vec3 to = e.position().subtract(spot).multiply(1, 0, 1);
				double off = Math.abs(Math.IEEEremainder(Math.atan2(to.z, to.x) - gap, Math.PI * 2));
				if (to.length() > CAGE_RADIUS - 0.6 && off > 0.5 && harm(e, 0.4)) {
					Vec3 back = to.normalize().scale(to.length() < CAGE_RADIUS ? -0.5 : 0.5);
					e.setDeltaMovement(back.x, 0.2, back.z);
					e.hurtMarked = true;
				}
			}
		} else if (tick == CAGE) {
			blast(server, spot, CAGE_RADIUS - 0.4, 2, 0.7);
			Fx.boom(server, spot, 1);
			for (double r = 1.2; r < CAGE_RADIUS; r += 1.4) {
				thorns(server, spot, r, (int) (r * 4), 0.35f, 3);
			}
		}
	}

	private void heart(ServerLevel server, int tick) {
		if (tick == OPEN) {
			before = getHealth();
			playSound(SoundEvents.WARDEN_SONIC_CHARGE, 2, 0.6f);
		}
		if (tick < OPEN || tick >= SHUT) {
			return;
		}
		if (tick % 20 == OPEN) {
			float grow = (float) (getMaxHealth() * HEART_BEAT);
			heal(grow);
			before += grow;
			Vec3 chest = ahead(1.8).add(0, 3.4, 0);
			Fx.sound(server, chest, SoundEvents.WARDEN_HEARTBEAT, 3, 0.7f);
			Fx.ring(server, position().add(0, 0.2, 0), 4, 18, ModParticles.LEAF);
			Fx.burst(server, chest, ModParticles.WISP, 10, 0.5, 0.05);
		}
		if (before - getHealth() > getMaxHealth() * HEART_BREAK) {
			Fx.hit(server, ahead(1.8).add(0, 3.4, 0), Element.FROST, 2.5);
			Fx.sound(server, position(), SoundEvents.AMETHYST_CLUSTER_BREAK, 3, 0.5f);
			stun();
		}
	}

	private boolean exposed() {
		return skill() == heart && actTick() >= OPEN && actTick() < SHUT;
	}

	@Override
	protected float weakness() {
		return exposed() ? HEART_WEAKNESS : super.weakness();
	}

	@Override
	protected void enrage(ServerLevel server) {
		for (int r = 4; r <= 10; r += 3) {
			thorns(server, position(), r, r * 3, 0.35f, 2.6f);
		}
	}

	@Override
	public void die(DamageSource source) {
		super.die(source);
		if (level() instanceof ServerLevel server) {
			Fx.sound(server, position(), SoundEvents.AMETHYST_CLUSTER_BREAK, 3, 0.4f);
			Fx.burst(server, position().add(0, 3.4, 0), ModParticles.WISP, 60, 0.8, 0.15);
		}
	}

	private void thorns(ServerLevel server, Vec3 at, double radius, int count, float width, float height) {
		double turn = random.nextDouble();
		for (int i = 0; i < count; i++) {
			double a = Math.PI * 2 * (i + turn) / count;
			SkillFxEntity.thorn(server, i % 3 == 0 ? bark : root, at.add(Math.cos(a) * radius, 0, Math.sin(a) * radius), width, height * (0.8f + random.nextFloat() * 0.4f), 18);
		}
	}
}
