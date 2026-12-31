package com.mineadd.client.menu;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.util.Mth;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Sikap pemain sungguhan selagi digambar di layar inventori. Minecraft menggambar belakangan, jadi sikapnya dititipkan ke render state lewat {@link #SCENE}. */
public enum ScenePose {
	/** Melangkah di lembah dengan senjata di tangan. */
	STRIDE(new Figure.Posture(new float[] {-24, 0, 40}, new float[] {14, 0, -22}, new float[] {-16, 0, 8}, new float[] {18, 0, -8}, new float[] {0, 0, 0}), -24, 0, 0, 1.1f),
	/** Berdiri di depan rak, tangan kosong. */
	STAND(new Figure.Posture(new float[] {-10, 0, 9}, new float[] {8, 0, -8}, new float[] {-5, 0, 5}, new float[] {7, 0, -5}, new float[] {0, 0, 0}), 14, 0, 0, 0),
	/** Duduk bersila, dilihat dari atas. */
	SIT(new Figure.Posture(new float[] {-40, 0, 14}, new float[] {-34, 0, -16}, new float[] {-88, 28, 0}, new float[] {-88, -28, 0}, new float[] {10, 0, 0}), 0, 32, -0.62f, 0);

	public static final RenderStateDataKey<Scene> SCENE = RenderStateDataKey.create(() -> "mineadd:scene");
	/** Jangkauan terjauh dari kaki ke segala arah dalam blok, termasuk senjata panjang. */
	private static final float REACH = 3.4f;

	/** Terisi hanya selagi data pemain disalin untuk layar inventori. */
	private static Scene active;

	private final Figure.Posture posture;
	private final float yaw, tilt, sink, held;

	public record Scene(ScenePose style, float seconds, float lookYaw, float lookPitch, boolean helmet) {
		public void pose(PlayerModel model) {
			style.posture.apply(model, seconds, lookYaw, lookPitch);
		}

		/** Menggantikan putaran badan bawaan, jadi berenang atau mengantuk tidak ikut terbawa ke layar. */
		public void turn(PoseStack pose) {
			pose.rotateDegrees(Axis.YP, -style.yaw);
			pose.translate(0, style.sink, 0);
		}

		/** 0 = tangan kosong. */
		public float held() {
			return style.held;
		}
	}

	ScenePose(Figure.Posture posture, float yaw, float tilt, float sink, float held) {
		this.posture = posture;
		this.yaw = yaw;
		this.tilt = tilt;
		this.sink = sink;
		this.held = held;
	}

	public static Scene active() {
		return active;
	}

	/** Helm menutupi wajah, jadi hanya digambar kalau pemain memintanya. */
	public static boolean hidesHelmet() {
		return active != null && !active.helmet;
	}

	/** x, y = titik kaki di layar, size = piksel tampilan per blok. */
	public void draw(GuiGraphicsExtractor g, AbstractClientPlayer player, float x, float y, float size, float toYaw, float toPitch, boolean showHelmet) {
		EntityRenderState state;
		active = new Scene(this, Stage.seconds(), toYaw - yaw, toPitch, showHelmet);
		try {
			state = Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(player).createRenderState(player, 1);
		} finally {
			active = null;
		}
		state.shadowPieces.clear();
		state.outlineColor = 0;
		if (state instanceof LivingEntityRenderState living) {
			living.scale = 1;
		}
		int reach = Mth.ceil(size * REACH), left = Mth.floor(x) - reach, top = Mth.floor(y) - reach;
		Vector3f shift = new Vector3f((x - left - reach) / size, (y - top - reach) / size, 0);
		g.entity(state, size, shift, new Quaternionf().rotateZ(Mth.PI).rotateX(-tilt * Mth.DEG_TO_RAD), null, left, top, left + 2 * reach, top + 2 * reach);
	}
}
