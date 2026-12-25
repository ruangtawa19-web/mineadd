package com.mineadd.showcase;

import com.mineadd.net.CutscenePayload;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * "Panggung" ultimate: satu NPC tampil beberapa detik dengan kamera, efek, dan suara.
 * Yang lain tetap bebas bergerak dan bertarung di tempatnya; hanya yang tampil dan sasarannya yang terikat.
 * Maksimal satu per dimensi, supaya ultimate selalu bergiliran dan tidak berat di HP.
 */
public final class Showcase {
	/** Satu kejadian di tick tertentu, dihitung dari awal showcase. */
	public record Step(int tick, Runnable action) {}

	public record Script(CutscenePayload camera, List<Step> steps) {}

	private static final double RANGE = 48;
	private static final Map<ServerLevel, Showcase> RUNNING = new WeakHashMap<>();

	private final List<Step> steps;
	private final int length;
	private final LivingEntity caster, target;
	private int tick;
	private int next;

	private Showcase(Script script, LivingEntity caster, LivingEntity target) {
		this.caster = caster;
		this.target = target;
		steps = new ArrayList<>(script.steps());
		steps.sort(Comparator.comparingInt(Step::tick));
		length = script.camera().length();
	}

	public static boolean isRunning(ServerLevel level) {
		return RUNNING.containsKey(level);
	}

	/** Sedang tampil, jadi geraknya diatur adegan. */
	public static boolean performs(LivingEntity entity) {
		Showcase s = entity.level() instanceof ServerLevel level ? RUNNING.get(level) : null;
		return s != null && s.caster == entity;
	}

	/** Sedang ditahan di titik jatuhnya ultimate. */
	public static boolean holds(LivingEntity entity) {
		Showcase s = entity.level() instanceof ServerLevel level ? RUNNING.get(level) : null;
		return s != null && s.target == entity;
	}

	/** caster dan target boleh null untuk adegan tanpa ultimate. */
	public static boolean start(ServerLevel level, Vec3 center, Script script, LivingEntity caster, LivingEntity target) {
		return start(level, center, RANGE, script, caster, target);
	}

	/** range = sejauh ini dari center pemain ikut menonton. */
	public static boolean start(ServerLevel level, Vec3 center, double range, Script script, LivingEntity caster, LivingEntity target) {
		if (isRunning(level)) {
			return false;
		}
		int length = script.camera().length();
		if (target != null) {
			// Efeknya jatuh di titik tetap, jadi sasarannya tidak boleh berjalan keluar. Musuh lain bebas.
			target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, length, 255, false, false));
			target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, length, 255, false, false));
		}
		for (ServerPlayer p : level.players()) {
			if (p.distanceToSqr(center) > range * range) {
				continue;
			}
			// Dari kamera atas pemain sulit menghindar, jadi selama adegan tidak bisa terluka.
			p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, length, 255, false, false));
			if (ServerPlayNetworking.canSend(p, CutscenePayload.TYPE)) {
				ServerPlayNetworking.send(p, script.camera());
			}
		}
		RUNNING.put(level, new Showcase(script, caster, target));
		return true;
	}

	public static void tick(ServerLevel level) {
		Showcase s = RUNNING.get(level);
		if (s == null) {
			return;
		}
		while (s.next < s.steps.size() && s.steps.get(s.next).tick() <= s.tick) {
			s.steps.get(s.next++).action().run();
		}
		if (s.tick++ >= s.length) {
			RUNNING.remove(level);
		}
	}

	public static void cancel(ServerLevel level) {
		RUNNING.remove(level);
	}

	public static void clearAll() {
		RUNNING.clear();
	}
}
