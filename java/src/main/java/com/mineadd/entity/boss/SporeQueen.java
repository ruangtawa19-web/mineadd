package com.mineadd.entity.boss;

import com.mineadd.entity.SkillFxEntity;
import com.mineadd.entity.monster.CaveMob;
import com.mineadd.registry.ModBlocks;
import com.mineadd.registry.ModMonsters;
import com.mineadd.registry.ModParticles;
import com.mineadd.registry.ModParticles.Element;
import com.mineadd.showcase.Fx;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Ratu Spora, bos lantai 50: hampir semua jurusnya soal berdiri di tempat yang tepat. Di fase dua ia menyusu dari taman jamurnya,
 * dan terhuyung kalau semuanya dicabut; lalu hujan spora memenuhi arena, dan hanya payung jamur yang melindungi.
 * Angka tick mengikuti detik gerakan di java/models/spore_queen.py.
 */
public class SporeQueen extends HydraBoss {
	private static final int SIGN = 0xC8F23C, WHIP = 0xF05060, SAFE = 0x7FE8FF;
	private static final int LEFT = 18, RIGHT = 26, BOTH = 36;
	private static final int BLOOM = 22, BLOOM_GAP = 12;
	/** Batas luar tiap cincin yang mekar. */
	private static final double[] RINGS = {4.5, 9, 14};
	private static final int OUT = 16, BACK = 36, HOME = 56;
	private static final double DANCE_SPEED = 0.75, DANCE_RADIUS = 3.2;
	private static final int ROOT = 10, STAB = 24, STAB_GAP = 12, STABS = 3;
	private static final double STAB_RADIUS = 1.9;
	private static final int SOW = 20, HARVEST = 180, PODS = 4;
	private static final double POD_HEALTH = 34;
	/** Bagian nyawa yang pulih tiap detik dari satu jamur. */
	private static final float SIP = 0.005f;
	private static final int UMBRELLA = 16, BURST = 80, UMBRELLAS = 3;
	private static final double SHELTER = 2.4, STORM = 40;

	private final BlockState glow = ModBlocks.VENOM_GLOW.defaultBlockState(), rock = ModBlocks.VENOM_ROCK.defaultBlockState();
	private final Skill garden;
	private final List<CaveMob> pods = new ArrayList<>();
	private final List<Vec3> shelters = new ArrayList<>();
	private final Set<LivingEntity> struck = new HashSet<>();
	private Vec3 spot = Vec3.ZERO;

	public SporeQueen(EntityType<? extends SporeQueen> type, Level level) {
		super(type, level, new Move(12, 25, 0, 3.4, 15), new Voice(SoundEvents.WARDEN_AMBIENT, SoundEvents.FUNGUS.breakSound().orElseThrow().value(), SoundEvents.WARDEN_DEATH, 1.3f));
		skill("lash", 1, 6, 52, 0, 8, this::lash);
		skill("bloom", 1, 6, 64, 0, 13, true, true, this::bloom);
		skill("waltz", 1, 8, 68, 4, 18, true, true, this::waltz);
		skill("roots", 1, ROOT, 64, 4, 30, this::roots);
		garden = skill("garden", 2, 4, 192, 0, 34, false, false, this::garden);
		skill("canopy", 2, 8, 108, 0, 34, true, true, this::canopy);
	}

	@Override
	protected Element element() {
		return Element.SPIRIT;
	}

	@Override
	protected void attack(ServerLevel server, int tick) {
		if (tick == attack.hit()) {
			Fx.cut(server, ahead(2.6).add(0, 1.8, 0), Element.RAGE, 3, -20);
			playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.4f, 0.7f);
			strike(server, attack.max() + 1, 0.4, 1, Element.RAGE);
		}
	}

	/** Cambuk kiri, cambuk kanan, lalu keempatnya sekaligus di depan. */
	private void lash(ServerLevel server, int tick) {
		if (tick == 6) {
			spot = forward();
			whip(30, at -> warn(server, at, 2, LEFT - 6, WHIP));
			playSound(SoundEvents.WEEPING_VINES.breakSound().orElseThrow().value(), 3, 0.4f);
		} else if (tick == LEFT) {
			whip(30, at -> crack(server, at, 2, 1));
			whip(-30, at -> warn(server, at, 2, RIGHT - LEFT, WHIP));
		} else if (tick == RIGHT) {
			whip(-30, at -> crack(server, at, 2, 1));
			warn(server, position().add(spot.scale(6)), 4, BOTH - RIGHT, WHIP);
		} else if (tick == BOTH) {
			crack(server, position().add(spot.scale(6)), 4, 1.7);
			Fx.boom(server, position().add(spot.scale(6)), 1);
		}
	}

	private void whip(double degrees, Consumer<Vec3> each) {
		Vec3 way = spot.yRot((float) Math.toRadians(degrees));
		for (int i = 0; i < 2; i++) {
			each.accept(position().add(way.scale(3.6 + i * 3.4)));
		}
	}

	private void crack(ServerLevel server, Vec3 at, double radius, double factor) {
		Fx.shock(server, at, Element.RAGE, radius);
		Fx.debris(server, at, 14, radius * 0.4);
		Fx.sound(server, at, SoundEvents.PLAYER_ATTACK_SWEEP, 2, 0.5f);
		for (LivingEntity e : victims(at, radius)) {
			if (harm(e, factor)) {
				Fx.hit(server, e.getBoundingBox().getCenter(), Element.RAGE, 1);
				push(e, position(), 0.7);
			}
		}
	}

	/** Lantai mekar per cincin dari dalam ke luar. Pindah ke cincin yang sudah meletus. */
	private void bloom(ServerLevel server, int tick) {
		if (tick == 6) {
			playSound(SoundEvents.WARDEN_NEARBY_CLOSER, 3, 1.3f);
		}
		for (int i = 0; i < RINGS.length; i++) {
			double inner = i == 0 ? 0 : RINGS[i - 1], outer = RINGS[i];
			int burst = BLOOM + i * BLOOM_GAP;
			if (tick == burst - 16) {
				ring(inner, outer).forEach(at -> warn(server, at, inner == 0 ? outer : (outer - inner) / 2, 16, SIGN));
			} else if (tick == burst) {
				for (Vec3 at : ring(inner, outer)) {
					Fx.burst(server, at.add(0, 0.4, 0), ModParticles.LEAF, 14, 0.9, 0.12);
					stab(server, at, 0.4f, 1.6f, rock, glow);
				}
				Fx.shock(server, position(), element(), outer);
				playSound(SoundEvents.PUFFER_FISH_BLOW_UP, 3, 0.5f + i * 0.1f);
				for (LivingEntity e : victims(position(), outer)) {
					if (e.position().subtract(position()).horizontalDistance() >= inner && harm(e, 1.2)) {
						poison(e, 60);
					}
				}
			}
		}
	}

	/** Titik-titik yang menutup cincin ini; cincin pertama cukup satu. */
	private List<Vec3> ring(double inner, double outer) {
		if (inner == 0) {
			return List.of(position());
		}
		List<Vec3> spots = new ArrayList<>();
		double mid = (inner + outer) / 2;
		int count = (int) Math.ceil(Math.PI * 2 * mid / (outer - inner));
		for (int i = 0; i < count; i++) {
			double a = Math.PI * 2 * i / count;
			spots.add(position().add(Math.cos(a) * mid, 0, Math.sin(a) * mid));
		}
		return spots;
	}

	/** Berputar lurus ke depan, lalu pulang lewat jalan yang sama. */
	private void waltz(ServerLevel server, int tick) {
		if (tick == 8) {
			struck.clear();
			spot = forward();
			for (double d = 0; d <= (BACK - OUT) * DANCE_SPEED; d += 5) {
				warn(server, position().add(spot.scale(d)), DANCE_RADIUS, OUT - 8 + (int) (d / DANCE_SPEED), SIGN);
			}
			playSound(SoundEvents.WARDEN_AGITATED, 3, 1.4f);
		} else if (tick == HOME) {
			setDeltaMovement(Vec3.ZERO);
		}
		if (tick < OUT || tick >= HOME) {
			return;
		}
		if (tick == BACK) {
			struck.clear();
		}
		double pace = tick < BACK ? DANCE_SPEED : -DANCE_SPEED;
		setDeltaMovement(spot.x * pace, -0.3, spot.z * pace);
		if (tick % 5 == 0) {
			playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.6f, 0.6f);
			Fx.burst(server, position().add(0, 1, 0), ModParticles.LEAF, 16, 1.6, 0.1);
		}
		for (LivingEntity e : victims(position(), DANCE_RADIUS)) {
			if (struck.add(e) && harm(e, 1.3)) {
				Fx.hit(server, e.getBoundingBox().getCenter(), Element.RAGE, 1);
				push(e, position(), 1);
			}
		}
	}

	/** Akar menusuk tiga kali, tiap kali di tempat sasaran berdiri saat tandanya muncul. */
	private void roots(ServerLevel server, int tick) {
		for (int i = 0; i < STABS; i++) {
			int hit = STAB + i * STAB_GAP;
			if (tick == (i == 0 ? ROOT : hit - STAB_GAP)) {
				if (i > 0) {
					pierce(server);
				}
				spot = targetSpot(8);
				warn(server, spot, STAB_RADIUS, hit - tick, SIGN);
				Fx.sound(server, spot, SoundEvents.ROOTED_DIRT.breakSound().orElseThrow().value(), 2, 0.5f);
			}
		}
		if (tick == STAB + STABS * STAB_GAP - STAB_GAP) {
			pierce(server);
		}
	}

	private void pierce(ServerLevel server) {
		blast(server, spot, STAB_RADIUS, 1.3, 0.5);
		stab(server, spot, 0.7f, 3.4f, rock, glow);
		thorns(server, spot, STAB_RADIUS * 0.7, 6, 0.3f, 1.8f, rock, glow);
	}

	/** Empat jamur menyalurkan nyawa kepadanya. Cabut semuanya, dan ia terhuyung. */
	private void garden(ServerLevel server, int tick) {
		if (tick == SOW) {
			pods.clear();
			double turn = random.nextDouble() * Math.PI;
			for (int i = 0; i < PODS; i++) {
				double a = turn + Math.PI * 2 * i / PODS;
				CaveMob pod = minion(server, ModMonsters.SPORE_CREEPER, position().add(Math.cos(a) * 8, 0, Math.sin(a) * 8), POD_HEALTH);
				if (pod != null) {
					pod.setNoAi(true);
					pods.add(pod);
					Fx.shock(server, pod.position(), element(), 2);
				}
			}
			playSound(SoundEvents.ROOTED_DIRT.breakSound().orElseThrow().value(), 3, 0.4f);
		}
		if (tick <= SOW || tick >= HARVEST) {
			if (tick == HARVEST) {
				wither(server);
			}
			return;
		}
		pods.removeIf(p -> !p.isAlive());
		if (pods.isEmpty()) {
			Fx.hit(server, position().add(0, 3, 0), element(), 3);
			playSound(SoundEvents.WARDEN_HURT, 3, 1.2f);
			stun();
		} else if (tick % 20 == 0) {
			for (CaveMob pod : pods) {
				Vec3 from = pod.position().add(0, 1.6, 0), to = position().add(0, 3, 0).subtract(from);
				SkillFxEntity.spawn(server, SkillFxEntity.Kind.BEAM, from, to.normalize(), SIGN, 0.12f, (float) to.length(), 18);
				heal(getMaxHealth() * SIP);
			}
			playSound(SoundEvents.HONEY_DRINK, 2, 0.5f);
		}
	}

	/** Taman yang terputus di tengah jalan, misalnya oleh cutscene, tidak boleh tertinggal. */
	@Override
	protected void customServerAiStep(ServerLevel level) {
		super.customServerAiStep(level);
		if (!pods.isEmpty() && skill() != garden) {
			wither((ServerLevel) level());
		}
	}

	private void wither(ServerLevel server) {
		for (CaveMob pod : pods) {
			if (pod.isAlive()) {
				Fx.burst(server, pod.position().add(0, 1, 0), ModParticles.LEAF, 20, 0.5, 0.1);
				pod.discard();
			}
		}
		pods.clear();
	}

	public List<CaveMob> pods() {
		return pods;
	}

	/** Seluruh arena kena, kecuali yang berdiri di bawah payung jamur. */
	private void canopy(ServerLevel server, int tick) {
		if (tick == UMBRELLA) {
			shelters.clear();
			Vec3 center = targetSpot(6);
			double turn = random.nextDouble() * Math.PI * 2;
			for (int i = 0; i < UMBRELLAS; i++) {
				double a = turn + Math.PI * 2 * i / UMBRELLAS;
				Vec3 at = center.add(Math.cos(a) * 7, 0, Math.sin(a) * 7);
				shelters.add(at);
				warn(server, at, SHELTER, BURST - UMBRELLA, SAFE);
				SkillFxEntity.thorn(server, rock, at, 0.3f, 3, BURST - UMBRELLA + 14);
				SkillFxEntity.thorn(server, glow, at.add(0, 2.6, 0), 1.3f, 1.3f, BURST - UMBRELLA + 14);
				Fx.sound(server, at, SoundEvents.BIG_DRIPLEAF_TILT_UP, 3, 0.5f);
			}
		} else if (tick > UMBRELLA && tick < BURST) {
			if (tick % 4 == 0) {
				Fx.burst(server, position().add(0, 4, 0), ModParticles.LEAF, tick / 2, 9, 0.02);
			}
			if (tick % 16 == 0) {
				playSound(SoundEvents.WARDEN_HEARTBEAT, 3, 0.6f + tick * 0.008f);
			}
		} else if (tick == BURST) {
			Fx.boom(server, position(), 2);
			Fx.shake(server, position(), STORM, 0.7f, 18);
			playSound(SoundEvents.PUFFER_FISH_BLOW_UP, 4, 0.4f);
			for (double r = 6; r <= 18; r += 6) {
				Fx.shock(server, position(), element(), r);
			}
			Fx.burst(server, position().add(0, 1.5, 0), ModParticles.LEAF, 260, 11, 0.2);
			for (LivingEntity e : victims(position(), STORM)) {
				if (shelters.stream().noneMatch(s -> e.position().subtract(s).horizontalDistance() < SHELTER + 0.3) && harm(e, 2.2)) {
					poison(e, 120);
				}
			}
		}
	}

	private void poison(LivingEntity e, int ticks) {
		e.addEffect(new MobEffectInstance(MobEffects.POISON, ticks), this);
	}

	@Override
	protected void enrage(ServerLevel server) {
		Fx.burst(server, position().add(0, 2, 0), ModParticles.LEAF, 160, 6, 0.15);
		for (int r = 4; r <= 10; r += 3) {
			thorns(server, position(), r, r * 2, 0.4f, 1.8f, rock, glow);
		}
	}

	/** Tamannya layu bersamanya. */
	@Override
	public void remove(Entity.RemovalReason reason) {
		pods.forEach(Entity::discard);
		super.remove(reason);
	}

	@Override
	public AABB getBoundingBoxForCulling() {
		return super.getBoundingBoxForCulling().inflate(3);
	}
}
