package com.mineadd.test;

import net.minecraft.world.entity.EntityTypes;
import com.mineadd.client.cutscene.CutsceneCamera;
import com.mineadd.entity.CompanionEntity;
import com.mineadd.net.CutscenePayload;
import com.mineadd.registry.ModEntities;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

/** Foto efek semua pendamping: serangan dasar dari samping, lalu ultimate-nya. Hanya jalan dengan MINEADD_KATALOG=1. */
final class FxCatalog {
	private static final List<EntityType<? extends CompanionEntity>> CAST = List.of(ModEntities.ARIA, ModEntities.GARRAN, ModEntities.KAEL,
			ModEntities.TOREN, ModEntities.SELIN, ModEntities.MIRA, ModEntities.NESHA, ModEntities.RHODAN, ModEntities.LIO, ModEntities.ELDWYN);
	private static final Vec3 HALL = new Vec3(9.5, 64, 0.5), ARENA = new Vec3(50.5, 64, 0.5);
	private static final int[] MOMENTS = {24, 60, 70, 80, 90, 98, 102, 106, 109, 112, 115, 120, 124, 128};

	private static int index, age = -1, shots;
	private static boolean arrived;

	private FxCatalog() {}

	static boolean done(Minecraft mc) {
		if (index >= CAST.size() * 2) {
			CutsceneCamera.stop();
			return true;
		}
		EntityType<? extends CompanionEntity> type = CAST.get(index % CAST.size());
		String name = EntityType.getKey(type).getPath();
		mc.gui.toastManager().clear();
		age++;
		if (index < CAST.size()) {
			double range = type == ModEntities.KAEL || type == ModEntities.GARRAN || type == ModEntities.RHODAN || type == ModEntities.LIO ? 1.9 : 4.5;
			if (age == 0) {
				server(mc, p -> {
					clear(p);
					Mob husk = put(p, EntityTypes.HUSK, HALL.add(range, 0, 0), 90);
					husk.setNoAi(true);
					husk.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(500);
					husk.setHealth(500);
					put(p, type, HALL, -90);
				});
				Vec3 look = HALL.add(range * 0.5, 1.1, 0);
				CutsceneCamera.play(new CutscenePayload(400, Component.empty(), Component.empty(), new CutscenePayload.Caption(500, false),
						List.of(new CutscenePayload.Shot(0, 0, look.add(-0.6, 0.9, 3 + range * 0.6), look)), List.of()));
			}
			if (age > 14 && (shots > 0 || casting(mc, type)) && age % 2 == 0) {
				shot(mc, "%s-%02d".formatted(name, ++shots));
			}
			if (shots >= 13 || age > 160) {
				next();
			}
			return false;
		}
		if (!arrived) {
			// Masuk arena pertama kali memicu kemunculan bos; tunggu adegannya lewat
			if (age == 0) {
				CutsceneCamera.stop();
				server(mc, p -> p.teleportTo((ServerLevel) p.level(), 43.5, 64, 7.5, java.util.Set.of(), -140, 0, true));
			}
			if (age > 60 && !CutsceneCamera.isActive()) {
				arrived = true;
				age = -1;
			}
			return false;
		}
		if (age == 0) {
			CutsceneCamera.stop();
			server(mc, p -> {
				clear(p);
				Mob boss = put(p, ModEntities.GRAVEWARDEN, ARENA, 90);
				boss.setNoAi(true);
				p.teleportTo((ServerLevel) p.level(), 43.5, 64, 7.5, java.util.Set.of(), -140, 0, true);
				put(p, type, ARENA.add(-6, 0, 0), -90);
			});
		}
		if (age == 12) {
			server(mc, p -> {
				ServerLevel level = p.level();
				level.getEntities(type, Entity::isAlive).getFirst().castUltimate(level, level.getEntities(ModEntities.GRAVEWARDEN, Entity::isAlive).getFirst());
			});
		}
		if (age > 12 && shots < MOMENTS.length && CutsceneCamera.isActive() && CutsceneCamera.currentTick() >= MOMENTS[shots]) {
			shot(mc, "u-%s-%03d".formatted(name, MOMENTS[shots++]));
		}
		if (age > 60 && !CutsceneCamera.isActive() || age > 600) {
			next();
		}
		return false;
	}

	private static boolean casting(Minecraft mc, EntityType<?> type) {
		for (Entity e : mc.level.entitiesForRendering()) {
			if (e.getType() == type && ((Mob) e).isAggressive()) {
				return true;
			}
		}
		return false;
	}

	private static void next() {
		index++;
		age = -1;
		shots = 0;
	}

	private static void clear(ServerPlayer p) {
		p.level().getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(80)).forEach(Entity::discard);
	}

	private static <T extends Mob> T put(ServerPlayer p, EntityType<T> type, Vec3 at, float yaw) {
		T mob = type.create(p.level(), net.minecraft.world.entity.EntitySpawnReason.EVENT);
		mob.snapTo(at.x, at.y, at.z, yaw, 0);
		mob.setYBodyRot(yaw);
		mob.setYHeadRot(yaw);
		p.level().addFreshEntity(mob);
		return mob;
	}

	private static void server(Minecraft mc, java.util.function.Consumer<ServerPlayer> action) {
		var server = mc.getSingleplayerServer();
		server.execute(() -> action.accept(server.getPlayerList().getPlayers().getFirst()));
	}

	private static void shot(Minecraft mc, String name) {
		Screenshot.grab(mc.gameDirectory, "katalog-" + name + ".png", mc.gameRenderer.mainRenderTarget(), 1, m -> {});
	}
}
