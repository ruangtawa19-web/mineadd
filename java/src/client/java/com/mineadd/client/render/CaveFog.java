package com.mineadd.client.render;

import com.mineadd.client.ui.Skin;
import com.mineadd.dungeon.CaveMood;
import com.mineadd.hydra.HydraFloors;
import com.mineadd.hydra.HydraRun;
import com.mineadd.story.DeepPlace;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.material.FogType;

/** Kabut di tempat kamera berada, supaya ujung gua menghilang pelan dan ruangannya terasa besar. */
public record CaveFog(float red, float green, float blue, float start, float end) {
	/** Laut dalam di lantai 40: biru hampir hitam, dan seberangnya tidak terlihat. */
	private static final CaveFog SEA = new CaveFog(0.012f, 0.1f, 0.17f, -4, 74);
	/** Terkena tinta di dalam laut: warnanya tetap air gelap, bukan biru terang bawaan. */
	private static final CaveFog INK = new CaveFog(0.004f, 0.02f, 0.035f, 0.5f, 6);

	/** Dungeon kedua: aulanya berkabut ungu yang jauh, lorongnya makin pekat, dan ruang terakhir hitam sampai sejengkal dari mata. */
	private static CaveFog deep(DeepPlace.Zone zone, double x) {
		if (zone == DeepPlace.Zone.HALL || zone == DeepPlace.Zone.GORGE) {
			return new CaveFog(0.05f, 0.022f, 0.075f, 10, 150);
		}
		float in = Math.clamp((float) (x - DeepPlace.QUIET) / (DeepPlace.DARK - DeepPlace.QUIET), 0, 1), dim = 1 - in;
		if (zone == DeepPlace.Zone.QUIET) {
			return new CaveFog(0.045f * dim, 0.02f * dim, 0.05f * dim, 6 * dim, 24 + 66 * dim);
		}
		float near = Math.clamp((float) (x - DeepPlace.DARK) / 9, 0, 1);
		return new CaveFog(0, 0, 0, -2 * near, 24 - 20.5f * near);
	}

	/** null = kabut bawaan. */
	public static CaveFog at(Camera camera) {
		var player = Minecraft.getInstance().player;
		if (player == null) {
			return null;
		}
		boolean blind = player.hasEffect(MobEffects.BLINDNESS) || player.hasEffect(MobEffects.DARKNESS);
		if (camera.getFluidInCamera() == FogType.WATER && HydraRun.isInside(player.level()) && HydraFloors.hasSea(camera.getBlockPosition().getX())) {
			return blind ? INK : SEA;
		}
		if (blind || camera.getFluidInCamera() != FogType.NONE) {
			return null;
		}
		DeepPlace.Zone deep = Skin.inDungeon() ? DeepPlace.zone(camera.getPosition()) : null;
		if (deep != null) {
			return deep(deep, camera.getPosition().x - DeepPlace.ORIGIN.getX());
		}
		CaveMood mood = HydraRun.isInside(player.level()) ? HydraFloors.mood(camera.getBlockPosition().getX())
				: Skin.inDungeon() ? CaveMood.at(camera.getPosition()) : null;
		return mood == null ? null : new CaveFog((mood.fog() >> 16 & 255) / 255f, (mood.fog() >> 8 & 255) / 255f, (mood.fog() & 255) / 255f, mood.near(), mood.far());
	}
}
