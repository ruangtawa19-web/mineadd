package com.mineadd.client.mixin;

import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import net.minecraft.world.level.Level;
import com.mineadd.client.cutscene.BlockCamera;
import com.mineadd.client.cutscene.CutsceneCamera;
import com.mineadd.client.cutscene.ScreenShake;
import com.mineadd.client.cutscene.ShoulderCamera;
import net.minecraft.client.Camera;
import net.minecraft.world.entity.Entity;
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
	private Vec3 position;
	@Shadow
	private Level level;
	@Shadow
	private Entity entity;

	@Shadow
	protected abstract void setPosition(Vec3 pos);

	@Shadow
	protected abstract void setRotation(float yaw, float pitch);

	@Inject(method = "alignWithEntity", at = @At("TAIL"))
	private void mineadd$cutscene(float partial, CallbackInfo ci) {
		CutsceneCamera.Pose pose = CutsceneCamera.isActive() ? CutsceneCamera.pose(partial) : ShoulderCamera.pose(level, entity, partial);
		CutsceneCamera.Pose block = BlockCamera.pose(level, entity, pose != null ? pose : new CutsceneCamera.Pose(position, yRot, xRot), partial);
		pose = block != null ? block : pose;
		if (pose != null) {
			this.detached = block == null || BlockCamera.isOutside(); // supaya badan pemain ikut terlihat
			setPosition(pose.pos());
			setRotation(pose.yaw(), pose.pitch());
		}
		float yaw = ScreenShake.angle(0, partial);
		float pitch = ScreenShake.angle(1, partial);
		if (yaw != 0 || pitch != 0) {
			setRotation(yRot + yaw, xRot + pitch);
		}
	}

	/** Hanya pandangan dunia. Ukuran tangan pemain dihitung terpisah dan harus tetap. */
	@Inject(method = "calculateFov", at = @At("RETURN"), cancellable = true)
	private void mineadd$zoom(float partial, CallbackInfoReturnable<Float> cir) {
		if (!CutsceneCamera.isActive()) {
			cir.setReturnValue((float) (cir.getReturnValue() * ShoulderCamera.zoom(partial)));
		}
	}
}
