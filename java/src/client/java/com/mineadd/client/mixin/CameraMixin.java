package com.mineadd.client.mixin;

import com.mineadd.client.cutscene.CutsceneCamera;
import com.mineadd.client.cutscene.ScreenShake;
import com.mineadd.client.cutscene.ShoulderCamera;
import net.minecraft.client.Camera;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Camera.class)
abstract class CameraMixin {
	@Shadow
	private boolean detached;
	@Shadow
	private float xRot;
	@Shadow
	private float yRot;

	@Shadow
	protected abstract void setPosition(Vec3 pos);

	@Shadow
	protected abstract void setRotation(float yaw, float pitch);

	@Inject(method = "setup", at = @At("TAIL"))
	private void mineadd$cutscene(BlockGetter level, Entity entity, boolean detached, boolean mirrored, float partial, CallbackInfo ci) {
		CutsceneCamera.Pose pose = CutsceneCamera.isActive() ? CutsceneCamera.pose(partial) : ShoulderCamera.pose(level, entity, partial);
		if (pose != null) {
			this.detached = true; // supaya badan pemain ikut terlihat
			setPosition(pose.pos());
			setRotation(pose.yaw(), pose.pitch());
		}
		float yaw = ScreenShake.angle(0, partial);
		float pitch = ScreenShake.angle(1, partial);
		if (yaw != 0 || pitch != 0) {
			setRotation(yRot + yaw, xRot + pitch);
		}
	}
}
