package com.mineadd.client.menu;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.opengl.GL11;

/** Tokoh pemain dengan skin aslinya, untuk layar sebelum dunia terbuka. Di dalam dunia, inventori memakai pemain sungguhan lewat ScenePose. */
public final class Figure {
	private static final float RAD = Mth.DEG_TO_RAD;
	private static PlayerModel<AbstractClientPlayer> wide, slim;

	/** Sudut dalam derajat, aturan Minecraft: lengan x minus = terangkat ke depan, lengan kanan z plus = ke luar. */
	public record Posture(float[] rightArm, float[] leftArm, float[] rightLeg, float[] leftLeg, float[] head) {
		public void apply(PlayerModel<?> model, float seconds, float lookYaw, float lookPitch) {
			float breath = Mth.sin(seconds * 1.8f) * 2;
			model.head.setPos(0, 0, 0);
			model.body.setPos(0, 0, 0);
			model.body.setRotation(0, 0, 0);
			model.rightArm.setPos(-5, 2, 0);
			model.leftArm.setPos(5, 2, 0);
			model.rightLeg.setPos(-1.9f, 12, 0);
			model.leftLeg.setPos(1.9f, 12, 0);
			turn(model.rightArm, rightArm, 0, breath);
			turn(model.leftArm, leftArm, 0, -breath);
			turn(model.rightLeg, rightLeg, 0, 0);
			turn(model.leftLeg, leftLeg, 0, 0);
			model.head.setRotation((head[0] + lookPitch) * RAD, (head[1] + lookYaw) * RAD, head[2] * RAD);
			model.hat.copyFrom(model.head);
			model.jacket.copyFrom(model.body);
			model.rightSleeve.copyFrom(model.rightArm);
			model.leftSleeve.copyFrom(model.leftArm);
			model.rightPants.copyFrom(model.rightLeg);
			model.leftPants.copyFrom(model.leftLeg);
		}

		private static void turn(ModelPart part, float[] v, float x, float z) {
			part.setRotation((v[0] + x) * RAD, v[1] * RAD, (v[2] + z) * RAD);
		}
	}

	public static final Posture FLOAT = new Posture(new float[] {-30, 0, 96}, new float[] {10, 0, -118}, new float[] {-24, 0, 16}, new float[] {26, 0, -12}, new float[] {6, -10, 0});
	public static final Posture LAND = new Posture(new float[] {-30, 0, 52}, new float[] {20, 0, -58}, new float[] {-62, 0, 14}, new float[] {30, 0, -14}, new float[] {8, -14, 0});

	private Figure() {}

	private static PlayerSkin skin(Minecraft mc) {
		return mc.player != null ? mc.player.getSkin() : mc.getSkinManager().getInsecureSkin(mc.getGameProfile());
	}

	/** x, y = titik kaki di layar, size = piksel tampilan per blok. yaw = putar badan, pitch = condong, roll = miring. held boleh kosong. */
	public static void draw(GuiGraphics g, float x, float y, float size, float yaw, float pitch, float roll, Posture posture, ItemStack held, float heldSize) {
		Minecraft mc = Minecraft.getInstance();
		if (wide == null) {
			wide = new PlayerModel<>(mc.getEntityModels().bakeLayer(ModelLayers.PLAYER), false);
			slim = new PlayerModel<>(mc.getEntityModels().bakeLayer(ModelLayers.PLAYER_SLIM), true);
			wide.young = slim.young = false;
		}
		PlayerSkin skin = skin(mc);
		PlayerModel<AbstractClientPlayer> model = skin.model() == PlayerSkin.Model.SLIM ? slim : wide;
		posture.apply(model, Stage.seconds(), 0, 0);
		g.flush();
		PoseStack pose = g.pose();
		pose.pushPose();
		pose.translate(x, y, 300);
		pose.scale(size, size, size);
		pose.translate(0, -0.9f, 0); // berputar di pinggang
		pose.mulPose(Axis.ZP.rotationDegrees(roll));
		pose.mulPose(Axis.XP.rotationDegrees(pitch));
		pose.mulPose(Axis.YP.rotationDegrees(yaw));
		pose.scale(0.9375f, 0.9375f, -0.9375f);
		pose.translate(0, -0.54f, 0);
		Lighting.setupForEntityInInventory(Axis.XP.rotationDegrees(-5));
		model.renderToBuffer(pose, g.bufferSource().getBuffer(model.renderType(skin.texture())), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
		if (!held.isEmpty()) {
			pose.pushPose();
			model.translateToHand(HumanoidArm.RIGHT, pose);
			pose.mulPose(Axis.XP.rotationDegrees(-90));
			pose.mulPose(Axis.YP.rotationDegrees(180));
			pose.translate(1 / 16f, 0.125f, -0.625f);
			pose.scale(heldSize, heldSize, heldSize);
			mc.getItemRenderer().renderStatic(held, ItemDisplayContext.THIRD_PERSON_RIGHT_HAND, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, pose, g.bufferSource(), mc.level, 0);
			pose.popPose();
		}
		g.flush();
		Lighting.setupFor3DItems();
		pose.popPose();
		clearDepth();
	}

	/** Yang digambar sesudah ini selalu di depan tokohnya. */
	public static void clearDepth() {
		RenderSystem.clear(GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);
	}
}
