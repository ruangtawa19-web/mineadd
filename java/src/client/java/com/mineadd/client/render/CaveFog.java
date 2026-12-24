package com.mineadd.client.render;

import com.mineadd.client.ui.Skin;
import com.mineadd.dungeon.CaveMood;
import com.mineadd.hydra.HydraFloors;
import com.mineadd.hydra.HydraRun;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.material.FogType;

/** Kabut di tempat kamera berada, supaya ujung gua menghilang pelan dan ruangannya terasa besar. */
public record CaveFog(float red, float green, float blue, float start, float end) {
	/** null = kabut bawaan. */
	public static CaveFog at(Camera camera) {
		var player = Minecraft.getInstance().player;
		if (player == null || camera.getFluidInCamera() != FogType.NONE
				|| player.hasEffect(MobEffects.BLINDNESS) || player.hasEffect(MobEffects.DARKNESS)) {
			return null;
		}
		CaveMood mood = HydraRun.isInside(player.level()) ? HydraFloors.mood(camera.getBlockPosition().getX())
				: Skin.inDungeon() ? CaveMood.at(camera.getPosition()) : null;
		return mood == null ? null : new CaveFog((mood.fog() >> 16 & 255) / 255f, (mood.fog() >> 8 & 255) / 255f, (mood.fog() & 255) / 255f, mood.near(), mood.far());
	}
}
