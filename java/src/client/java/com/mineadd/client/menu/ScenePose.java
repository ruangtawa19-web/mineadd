package com.mineadd.client.menu;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Sikap pemain sungguhan selagi digambar di layar inventori. Mixin pemain menanyakan {@link #active} sebelum memakai pose biasa. */
public enum ScenePose {
	/** Melangkah di lembah dengan senjata di tangan. */
	STRIDE(new Figure.Posture(new float[] {-24, 0, 40}, new float[] {14, 0, -22}, new float[] {-16, 0, 8}, new float[] {18, 0, -8}, new float[] {0, 0, 0}), -24, 0, 0, 1.35f),
	/** Berdiri di depan rak, tangan kosong. */
	STAND(new Figure.Posture(new float[] {-10, 0, 9}, new float[] {8, 0, -8}, new float[] {-5, 0, 5}, new float[] {7, 0, -5}, new float[] {0, 0, 0}), 14, 0, 0, 0),
	/** Duduk bersila, dilihat dari atas. */
	SIT(new Figure.Posture(new float[] {-40, 0, 14}, new float[] {-34, 0, -16}, new float[] {-88, 28, 0}, new float[] {-88, -28, 0}, new float[] {10, 0, 0}), 0, 32, -0.62f, 0);

	private static ScenePose active;
	private static float lookYaw, lookPitch;
	private static boolean helmet;

	private final Figure.Posture posture;
	private final float yaw, tilt, sink, held;

	ScenePose(Figure.Posture posture, float yaw, float tilt, float sink, float held) {
		this.posture = posture;
		this.yaw = yaw;
		this.tilt = tilt;
		this.sink = sink;
		this.held = held;
	}

	public static ScenePose active() {
		return active;
	}

	/** Helm menutupi wajah, jadi hanya digambar kalau pemain memintanya. */
	public static boolean hidesHelmet() {
		return active != null && !helmet;
	}

	/** x, y = titik kaki di layar, size = piksel tampilan per blok. */
	public void draw(GuiGraphics g, AbstractClientPlayer player, float x, float y, float size, float toYaw, float toPitch, boolean showHelmet) {
		active = this;
		lookYaw = toYaw - yaw;
		lookPitch = toPitch;
		helmet = showHelmet;
		g.flush();
		g.pose().pushPose();
		g.pose().translate(0, 0, 250); // seluruh badannya di depan latar
		try {
			InventoryScreen.renderEntityInInventory(g, x, y, size / player.getScale(), new Vector3f(), new Quaternionf().rotateZ((float) Math.PI).rotateX((float) Math.toRadians(-tilt)), null, player);
		} finally {
			active = null;
			g.pose().popPose();
		}
		Figure.clearDepth();
	}

	public void pose(PlayerModel<?> model) {
		posture.apply(model, Stage.seconds(), lookYaw, lookPitch);
	}

	/** Menggantikan putaran badan bawaan, jadi berenang atau mengantuk tidak ikut terbawa ke layar. */
	public void turn(PoseStack pose) {
		pose.mulPose(Axis.YP.rotationDegrees(-yaw));
		pose.translate(0, sink, 0);
	}

	/** 0 = tangan kosong. */
	public float held() {
		return held;
	}
}
