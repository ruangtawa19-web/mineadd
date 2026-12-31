package com.mineadd.client.menu;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.function.Supplier;
import net.fabricmc.fabric.api.client.rendering.v1.PictureInPictureRendererRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.pip.PictureInPictureRenderer;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.gui.pip.PictureInPictureRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** Tokoh pemain dengan skin aslinya, untuk layar sebelum dunia terbuka. Di dalam dunia, inventori memakai pemain sungguhan lewat ScenePose. */
public final class Figure {
	private static final float RAD = Mth.DEG_TO_RAD;
	/** Jangkauan terjauh dari pinggang ke segala arah dalam blok, termasuk senjata panjang yang dibesarkan. */
	private static final float REACH = 2.6f;
	private static Supplier<PlayerSkin> ownSkin;

	/** Sudut dalam derajat, aturan Minecraft: lengan x minus = terangkat ke depan, lengan kanan z plus = ke luar. */
	public record Posture(float[] rightArm, float[] leftArm, float[] rightLeg, float[] leftLeg, float[] head) {
		public void apply(PlayerModel model, float seconds, float lookYaw, float lookPitch) {
			float breath = Mth.sin(seconds * 1.8f) * 2;
			model.head.setPos(0, 0, 0);
			model.body.setPos(0, 0, 0);
			model.body.setRotation(0, 0, 0);
			model.rightArm.setPos(-5, 2, 0);
			model.leftArm.setPos(5, 2, 0);
			model.rightLeg.setPos(-1.9f, 12, 0);
			model.leftLeg.setPos(1.9f, 12, 0);
			turn(model.rightArm, rightArm, breath);
			turn(model.leftArm, leftArm, -breath);
			turn(model.rightLeg, rightLeg, 0);
			turn(model.leftLeg, leftLeg, 0);
			model.head.setRotation((head[0] + lookPitch) * RAD, (head[1] + lookYaw) * RAD, head[2] * RAD);
		}

		private static void turn(ModelPart part, float[] v, float z) {
			part.setRotation(v[0] * RAD, v[1] * RAD, (v[2] + z) * RAD);
		}
	}

	public static final Posture FLOAT = new Posture(new float[] {-30, 0, 96}, new float[] {10, 0, -118}, new float[] {-24, 0, 16}, new float[] {26, 0, -12}, new float[] {6, -10, 0});
	public static final Posture LAND = new Posture(new float[] {-30, 0, 52}, new float[] {20, 0, -58}, new float[] {-62, 0, 14}, new float[] {30, 0, -14}, new float[] {8, -14, 0});

	/** Satu tokoh yang dititipkan untuk digambar. shiftX dan shiftY = pecahan piksel tampilan dari tengah kotaknya ke pinggang. */
	private record Shown(PlayerSkin skin, Posture posture, float seconds, float yaw, float pitch, float roll, ItemStackRenderState held, float heldSize, float shiftX, float shiftY,
			int x0, int y0, int x1, int y1, float scale, ScreenRectangle scissorArea, ScreenRectangle bounds) implements PictureInPictureRenderState {}

	/** Sikapnya dipasang tepat sebelum digambar, karena dua tokoh bisa memakai model yang sama. */
	private static final class Body extends Model<Shown> {
		private final PlayerModel player;

		Body(ModelPart root, boolean slim) {
			super(root, RenderTypes::entityTranslucent);
			player = new PlayerModel(root, slim);
		}

		@Override
		public void setupAnim(Shown shown) {
			super.setupAnim(shown);
			shown.posture.apply(player, shown.seconds, 0, 0);
		}
	}

	private static final class Renderer extends PictureInPictureRenderer<Shown> {
		/** Baru dibuat saat dipakai: penggambar ini didaftarkan sebelum model mana pun dimuat. */
		private Body wide, slim;

		private Body body(boolean thin) {
			var models = Minecraft.getInstance().getEntityModels();
			if (thin) {
				return slim == null ? slim = new Body(models.bakeLayer(ModelLayers.PLAYER_SLIM), true) : slim;
			}
			return wide == null ? wide = new Body(models.bakeLayer(ModelLayers.PLAYER), false) : wide;
		}

		@Override
		public Class<Shown> getRenderStateClass() {
			return Shown.class;
		}

		@Override
		protected float getTranslateY(int height, int guiScale) {
			return height / 2f;
		}

		@Override
		protected void renderToTexture(Shown shown, PoseStack pose, SubmitNodeCollector out) {
			Minecraft.getInstance().gameRenderer.lighting().setupFor(Lighting.Entry.ENTITY_IN_UI);
			Body body = body(shown.skin.model() == PlayerModelType.SLIM);
			pose.translate(shown.shiftX / shown.scale, shown.shiftY / shown.scale, 0);
			pose.rotateDegrees(Axis.ZP, shown.roll);
			pose.rotateDegrees(Axis.XP, -shown.pitch); // sumbu kedalaman di sini sudah terbalik
			pose.rotateDegrees(Axis.YP, -shown.yaw);
			pose.scale(0.9375f, 0.9375f, 0.9375f);
			pose.translate(0, -0.54f, 0);
			out.submitModel(body, shown, pose, shown.skin.body().texturePath(), LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 0);
			if (!shown.held.isEmpty()) {
				body.setupAnim(shown);
				pose.pushPose();
				body.player.translateToHand(null, HumanoidArm.RIGHT, pose);
				pose.rotateDegrees(Axis.XP, -90);
				pose.rotateDegrees(Axis.YP, 180);
				pose.translate(1 / 16f, 0.125f, -0.625f);
				pose.scale(shown.heldSize, shown.heldSize, shown.heldSize);
				shown.held.submit(pose, out, LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 0);
				pose.popPose();
			}
		}

		@Override
		protected String getTextureLabel() {
			return "mineadd figure";
		}
	}

	private Figure() {}

	public static void register() {
		PictureInPictureRendererRegistry.register(context -> new Renderer());
	}

	private static PlayerSkin skin(Minecraft mc) {
		if (mc.player != null) {
			return mc.player.getSkin();
		}
		if (ownSkin == null) {
			ownSkin = mc.getSkinManager().createLookup(mc.getGameProfile(), false);
		}
		return ownSkin.get();
	}

	/** x, y = titik kaki di layar, size = piksel tampilan per blok. yaw = putar badan, pitch = condong, roll = miring. held boleh kosong. */
	public static void draw(GuiGraphicsExtractor g, float x, float y, float size, float yaw, float pitch, float roll, Posture posture, ItemStack held, float heldSize) {
		Minecraft mc = Minecraft.getInstance();
		ItemStackRenderState item = new ItemStackRenderState();
		if (!held.isEmpty()) {
			mc.getItemModelResolver().updateForTopItem(item, held, ItemDisplayContext.THIRD_PERSON_RIGHT_HAND, mc.level, null, 0);
		}
		y -= 0.9f * size; // berputar di pinggang
		int reach = Mth.ceil(size * REACH), left = Mth.floor(x) - reach, top = Mth.floor(y) - reach, right = left + 2 * reach, bottom = top + 2 * reach;
		ScreenRectangle scissor = g.scissorStack.peek();
		g.guiRenderState.addPicturesInPictureState(new Shown(skin(mc), posture, Stage.seconds(), yaw, pitch, roll, item, heldSize, x - left - reach, y - top - reach,
				left, top, right, bottom, size, scissor, PictureInPictureRenderState.getBounds(left, top, right, bottom, scissor)));
	}
}
