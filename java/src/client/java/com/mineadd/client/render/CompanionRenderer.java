package com.mineadd.client.render;

import net.minecraft.util.ARGB;
import net.minecraft.client.Minecraft;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.constant.DataTickets;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import com.mineadd.client.cutscene.CutsceneCamera;
import com.mineadd.client.cutscene.ShoulderCamera;
import com.mineadd.entity.CompanionEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public class CompanionRenderer<T extends CompanionEntity> extends MineaddGeoRenderer<T> {
	private static final double INSIDE = 1.6, FADE_NEAR = 2.4, FADE_FAR = 3.6;
	/** Sejauh ini di depan kamera, teman yang tepat di garis bidik ikut memudar. */
	private static final double SIGHT = 7, SIGHT_WIDTH = 1.1;

	private static final DataTicket<Float> HEALTH = DataTicket.create("mineadd_health", Float.class);

	public CompanionRenderer(EntityRendererProvider.Context context, String name) {
		super(context, name, 0.5f);
	}

	/** 1 = utuh. Teman yang berdiri di depan kamera bahu memudar supaya tidak menutupi musuh. */
	private float opacity(T entity) {
		if (!ShoulderCamera.isActive()) {
			return 1;
		}
		Camera camera = Minecraft.getInstance().gameRenderer.mainCamera();
		Vec3 to = entity.getBoundingBox().getCenter().subtract(camera.position()), look = new Vec3(camera.forwardVector());
		double distance = to.length(), ahead = to.dot(look);
		if (distance < INSIDE) {
			return 0;
		}
		double near = Mth.clampedMap(distance, FADE_NEAR, FADE_FAR, 0.2, 1);
		double sight = ahead < 0 || ahead > SIGHT ? 1 : Mth.clampedMap(to.subtract(look.scale(ahead)).horizontalDistance(), SIGHT_WIDTH * 0.5, SIGHT_WIDTH, 0.3, 1);
		return (float) Math.min(near, sight);
	}

	@Override
	public boolean shouldRender(T entity, Frustum frustum, double x, double y, double z, float partial) {
		return opacity(entity) > 0 && super.shouldRender(entity, frustum, x, y, z, partial);
	}

	@Override
	public int getRenderColor(T entity, Void none, float partial) {
		return ARGB.white(opacity(entity));
	}

	@Override
	public void addRenderData(T entity, Void none, LivingEntityRenderState state, float partial) {
		state.addGeckolibData(HEALTH, entity.getHealth() / entity.getMaxHealth());
	}

	@Override
	public RenderType getRenderType(LivingEntityRenderState state, Identifier texture) {
		return ARGB.alpha(state.getOrDefaultGeckolibData(DataTickets.RENDER_COLOR, -1)) < 255 ? RenderTypes.entityTranslucent(texture) : super.getRenderType(state, texture);
	}

	@Override
	public boolean shouldShowName(T entity, double distance) {
		if (opacity(entity) <= 0.6f || CutsceneCamera.isActive()) {
			return false;
		}
		// Sepuluh papan nama sekaligus menutupi bos, jadi hanya yang sedang dilihat
		Camera camera = Minecraft.getInstance().gameRenderer.mainCamera();
		Vec3 to = entity.getBoundingBox().getCenter().subtract(camera.position());
		return to.lengthSqr() < 24 * 24 && to.normalize().dot(new Vec3(camera.forwardVector())) > 0.97;
	}

	@Override
	protected void submitNameDisplay(LivingEntityRenderState state, PoseStack pose, SubmitNodeCollector out, CameraRenderState camera) {
		if (state.nameTag != null) {
			Nameplate.submit(pose, out, getFont(), camera.orientation, state.nameTag, state.getOrDefaultGeckolibData(HEALTH, 1f), state.boundingBoxHeight + 0.95);
		}
	}
}
