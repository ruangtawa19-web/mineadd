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
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * "Panggung" ultimate: satu NPC tampil beberapa detik dengan kamera, efek, dan suara.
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
	private int tick;
	private int next;

	private Showcase(Script script) {
		steps = new ArrayList<>(script.steps());
		steps.sort(Comparator.comparingInt(Step::tick));
		length = script.camera().length();
	}

	public static boolean isRunning(ServerLevel level) {
		return RUNNING.containsKey(level);
	}

	public static boolean start(ServerLevel level, Vec3 center, Script script) {
		if (isRunning(level)) {
			return false;
		}
		int length = script.camera().length();
		for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class,
				AABB.ofSize(center, RANGE * 2, RANGE, RANGE * 2), e -> e instanceof Enemy)) {
			// Musuh membeku selama adegan karena pemain tidak bisa bergerak.
			e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, length, 255, false, false));
			e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, length, 255, false, false));
		}
		for (ServerPlayer p : level.players()) {
			if (p.distanceToSqr(center) > RANGE * RANGE) {
				continue;
			}
			// Skeleton masih bisa menembak walau membeku, jadi pemain dibuat kebal.
			p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, length, 255, false, false));
			if (ServerPlayNetworking.canSend(p, CutscenePayload.TYPE)) {
				ServerPlayNetworking.send(p, script.camera());
			}
		}
		RUNNING.put(level, new Showcase(script));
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
