package com.mineadd.client.render;

import com.mineadd.client.cutscene.CutsceneCamera;
import com.mineadd.client.cutscene.ShoulderCamera;
import com.mineadd.entity.CompanionEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.util.Color;

public class CompanionRenderer<T extends CompanionEntity> extends MineaddGeoRenderer<T> {
	private static final double INSIDE = 1.6, FADE_NEAR = 2.4, FADE_FAR = 3.6;

	public CompanionRenderer(EntityRendererProvider.Context context, String name) {
		super(context, name, 0.5f);
	}

	/** 1 = utuh. Teman yang berdiri di depan kamera bahu memudar supaya tidak menutupi musuh. */
	private float opacity(T entity) {
		if (!ShoulderCamera.isActive()) {
			return 1;
		}
		double distance = entity.getBoundingBox().getCenter().distanceTo(entityRenderDispatcher.camera.getPosition());
		return distance < INSIDE ? 0 : (float) Mth.clampedMap(distance, FADE_NEAR, FADE_FAR, 0.2, 1);
	}

	@Override
	public boolean shouldRender(T entity, Frustum frustum, double x, double y, double z) {
		return opacity(entity) > 0 && super.shouldRender(entity, frustum, x, y, z);
	}

	@Override
	public Color getRenderColor(T entity, float partial, int light) {
		return Color.ofRGBA(1, 1, 1, opacity(entity));
	}

	@Override
	public RenderType getRenderType(T entity, ResourceLocation texture, MultiBufferSource buffers, float partial) {
		return opacity(entity) < 1 ? RenderType.entityTranslucent(texture) : super.getRenderType(entity, texture, buffers, partial);
	}

	@Override
	public boolean shouldShowName(T entity) {
		if (opacity(entity) <= 0.6f || CutsceneCamera.isActive()) {
			return false;
		}
		// Sepuluh papan nama sekaligus menutupi bos, jadi hanya yang sedang dilihat
		Camera camera = entityRenderDispatcher.camera;
		Vec3 to = entity.getBoundingBox().getCenter().subtract(camera.getPosition());
		return to.lengthSqr() < 24 * 24 && to.normalize().dot(new Vec3(camera.getLookVector())) > 0.97;
	}

	@Override
	protected void renderNameTag(T entity, Component name, PoseStack pose, MultiBufferSource buffers, int light, float partial) {
		Nameplate.render(pose, buffers, getFont(), entityRenderDispatcher.cameraOrientation(), name, entity.getHealth() / entity.getMaxHealth(), entity.getBbHeight() + 0.95);
	}
}
