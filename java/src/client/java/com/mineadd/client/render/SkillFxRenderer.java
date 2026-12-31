package com.mineadd.client.render;

import net.minecraft.client.renderer.block.model.BlockDisplayContext;
import net.minecraft.client.renderer.block.BlockModelResolver;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import com.mineadd.Mineadd;
import com.mineadd.entity.SkillFxEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;

/** Bentuk balok skill dari Studio. Teksturnya putih, warnanya dari skill. */
public class SkillFxRenderer extends EntityRenderer<SkillFxEntity, FxState<SkillFxEntity>> {
	private static final Identifier CUBE = Mineadd.id("textures/entity/fx_skill_cube.png");
	private static final Identifier CIRCLE = Mineadd.id("textures/entity/fx_skill_circle.png");

	private static final BlockDisplayContext CONTEXT = BlockDisplayContext.create();
	private final BlockModelResolver blocks;

	public SkillFxRenderer(EntityRendererProvider.Context context) {
		super(context);
		blocks = context.getBlockModelResolver();
	}

	@Override
	public FxState<SkillFxEntity> createRenderState() {
		return new FxState<>();
	}

	@Override
	public void extractRenderState(SkillFxEntity fx, FxState<SkillFxEntity> state, float partial) {
		super.extractRenderState(fx, state, partial);
		state.fx = fx;
		state.partial = partial;
		state.yaw = fx.getYRot(partial);
		state.block.clear();
		if (solid(fx)) {
			blocks.update(state.block, Block.stateById(fx.color()), CONTEXT);
		}
	}

	/** Efeknya jauh lebih besar dari kotak entity-nya. */
	@Override
	protected boolean affectedByCulling(SkillFxEntity fx) {
		return false;
	}

	/** Duri dan batu memakai balok sungguhan dari tempat itu. */
	private static boolean solid(SkillFxEntity fx) {
		return fx.kind() == SkillFxEntity.Kind.THORN || fx.kind() == SkillFxEntity.Kind.BOULDER;
	}

	private static Identifier texture(SkillFxEntity fx) {
		return fx.kind() == SkillFxEntity.Kind.CIRCLE ? CIRCLE : CUBE;
	}

	/** Kuas untuk satu gambar: warna tetap, transparansi berubah per balok. */
	private record Brush(PoseStack pose, VertexConsumer out, float r, float g, float b) {
		void vertex(float x, float y, float z, float u, float v, float alpha) {
			PoseStack.Pose p = pose.last();
			out.addVertex(p, x, y, z).setColor(r, g, b, alpha).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY)
					.setLight(LightCoordsUtil.FULL_BRIGHT).setNormal(p, 0, 1, 0);
		}

		void quad(float[] a, float[] b, float[] c, float[] d, float alpha) {
			vertex(a[0], a[1], a[2], 0, 0, alpha);
			vertex(b[0], b[1], b[2], 0, 1, alpha);
			vertex(c[0], c[1], c[2], 1, 1, alpha);
			vertex(d[0], d[1], d[2], 1, 0, alpha);
		}

		void box(float w, float y0, float y1, float z0, float z1, float alpha) {
			float[][] low = {{-w, y0, z0}, {-w, y0, z1}, {w, y0, z1}, {w, y0, z0}};
			float[][] high = {{-w, y1, z0}, {-w, y1, z1}, {w, y1, z1}, {w, y1, z0}};
			for (int i = 0; i < 4; i++) {
				int j = (i + 1) % 4;
				quad(high[i], low[i], low[j], high[j], alpha);
			}
			quad(low[0], low[1], low[2], low[3], alpha);
			quad(high[0], high[1], high[2], high[3], alpha);
		}

		void cube(float half, float alpha) {
			box(half, -half, half, -half, half, alpha);
		}
	}

	@Override
	public void submit(FxState<SkillFxEntity> state, PoseStack pose, SubmitNodeCollector out, CameraRenderState camera) {
		SkillFxEntity fx = state.fx;
		float age = fx.tickCount + state.partial;
		pose.pushPose();
		if (fx.kind() == SkillFxEntity.Kind.THORN) {
			thorn(state, age, pose, out);
		} else if (fx.kind() == SkillFxEntity.Kind.BOULDER) {
			boulder(state, age, pose, out);
		} else {
			Paint.later(out, pose, RenderTypes.entityTranslucentEmissive(texture(fx)), (own, buffer) -> draw(fx, age, own, buffer));
		}
		pose.popPose();
		super.submit(state, pose, out, camera);
	}

	private static void draw(SkillFxEntity fx, float age, PoseStack pose, VertexConsumer out) {
		int c = fx.color();
		// Sedikit diputihkan, karena warna gelap hampir tidak terlihat sebagai cahaya.
		Brush brush = new Brush(pose, out, 0.15f + 0.85f * (c >> 16 & 255) / 255f, 0.15f + 0.85f * (c >> 8 & 255) / 255f, 0.15f + 0.85f * (c & 255) / 255f);
		switch (fx.kind()) {
			case ORB -> orb(fx.size(), age, brush);
			case CIRCLE -> circle(fx, age, brush);
			case BLAST -> blast(fx, age, brush);
			case BEAM -> beam(fx, age, brush);
			case PILLAR -> pillar(fx, age, brush);
			case METEOR -> meteor(fx, age, brush);
			case SPIRIT -> spirit(fx, age, brush, new Brush(pose, out, 1, 1, 1));
			default -> { }
		}
	}

	/** Empat balok blok yang makin mengecil ke atas dan sedikit membengkok, miringnya beda tiap duri. */
	private static void thorn(FxState<SkillFxEntity> state, float age, PoseStack pose, SubmitNodeCollector out) {
		SkillFxEntity fx = state.fx;
		float up = Math.clamp(age / 3, 0, 1), down = Math.clamp((fx.life() - age) / 6, 0, 1);
		float h = fx.length() / 4, w = fx.size() * 2;
		int seed = fx.getId() * 37;
		pose.rotateDegrees(Axis.YP, Math.floorMod(seed, 360));
		pose.translate(0, (up * down - 1) * fx.length() - 0.05f, 0);
		for (int i = 0; i < 4; i++) {
			pose.rotateDegrees(Axis.ZP, 3 + Math.floorMod(seed, 6));
			float s = w * (1 - i * 0.24f);
			block(state, pose, out, s, h * 1.08f);
			pose.translate(0, h, 0);
		}
	}

	private static void boulder(FxState<SkillFxEntity> state, float age, PoseStack pose, SubmitNodeCollector out) {
		SkillFxEntity fx = state.fx;
		pose.rotateDegrees(Axis.YP, age * 9);
		pose.rotateDegrees(Axis.XP, age * 16);
		for (int i = 0; i < 3; i++) {
			float s = fx.size() * (1.5f - i * 0.22f);
			pose.rotateDegrees(Axis.ZP, i * 38);
			pose.pushPose();
			pose.translate(0, -s / 2, 0);
			block(state, pose, out, s, s);
			pose.popPose();
		}
	}

	private static void block(FxState<SkillFxEntity> state, PoseStack pose, SubmitNodeCollector out, float width, float height) {
		pose.pushPose();
		pose.scale(width, height, width);
		pose.translate(-0.5f, 0, -0.5f);
		state.block.submit(pose, out, state.lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
		pose.popPose();
	}

	private static void orb(float size, float age, Brush b) {
		b.pose.rotateDegrees(Axis.YP, age * 18);
		b.pose.rotateDegrees(Axis.XP, age * 11);
		b.cube(size * 0.5f, 1);
		b.pose.rotateDegrees(Axis.ZP, 45);
		b.cube(size * 0.8f, 0.35f);
	}

	/** Badan balok tanpa kaki, kepala bermata putih, dua tangan melayang, dan tiga pecahan yang mengitarinya. */
	private static void spirit(SkillFxEntity fx, float age, Brush b, Brush white) {
		float s = fx.size() * Math.min(Math.clamp(age / 8, 0, 1), Math.clamp((fx.life() - age) / 8, 0, 1)), sway = Mth.sin(age * 0.12f) * 0.06f;
		b.pose.rotateDegrees(Axis.YP, -fx.getYRot());
		b.pose.scale(s, s, s);
		b.pose.translate(0, sway, 0);
		b.box(0.22f, -0.1f, 0.3f, -0.13f, 0.13f, 1);
		b.box(0.14f, -0.32f, -0.1f, -0.08f, 0.08f, 0.8f);
		b.box(0.07f, -0.5f, -0.32f, -0.04f, 0.04f, 0.6f);
		b.box(0.2f, 0.36f, 0.76f, -0.2f, 0.2f, 1);
		b.box(0.26f, 0.7f, 0.84f, -0.26f, 0.26f, 0.45f);
		for (int side = -1; side <= 1; side += 2) {
			b.pose.pushPose();
			b.pose.translate(side * 0.1f, 0.54f, 0.2f);
			white.box(0.045f, -0.05f, 0.05f, 0, 0.02f, 1);
			b.pose.popPose();
			b.pose.pushPose();
			b.pose.translate(side * 0.42f, 0.1f + Mth.sin(age * 0.15f + side) * 0.05f, 0.08f);
			b.box(0.09f, -0.2f, 0.14f, -0.09f, 0.09f, 0.9f);
			b.pose.popPose();
		}
		for (int i = 0; i < 3; i++) {
			b.pose.pushPose();
			b.pose.rotateDegrees(Axis.YP, age * 5 + i * 120);
			b.pose.translate(0.7f, 0.2f + i * 0.12f, 0);
			b.pose.rotateDegrees(Axis.YP, age * 9);
			b.cube(0.07f, 0.9f);
			b.pose.popPose();
		}
	}

	private static void circle(SkillFxEntity fx, float age, Brush b) {
		float grow = Math.clamp(age / 6, 0, 1);
		grow = 1 - (1 - grow) * (1 - grow);
		float alpha = Math.clamp((fx.life() - age) / 6, 0, 1);
		b.pose.rotateDegrees(Axis.YP, age * 2);
		flat(b, fx.size() * grow, 0, alpha);
		b.pose.rotateDegrees(Axis.YP, -age * 5);
		flat(b, fx.size() * grow * 0.55f, 0.03f, alpha);
	}

	private static void flat(Brush b, float r, float y, float alpha) {
		b.quad(new float[] {-r, y, -r}, new float[] {-r, y, r}, new float[] {r, y, r}, new float[] {r, y, -r}, alpha);
	}

	private static void blast(SkillFxEntity fx, float age, Brush b) {
		float t = Math.clamp(age / fx.life(), 0, 1);
		float r = fx.size() * (1 - (1 - t) * (1 - t));
		float alpha = (1 - t) * 0.65f;
		b.pose.rotateDegrees(Axis.YP, 45 * t);
		b.box(r * 0.55f, 0.02f, r * 0.9f, -r * 0.55f, r * 0.55f, alpha);
		b.pose.rotateDegrees(Axis.YP, 45);
		b.box(r * 0.85f, 0.02f, r * 0.35f, -r * 0.85f, r * 0.85f, alpha * 0.6f);
	}

	private static void beam(SkillFxEntity fx, float age, Brush b) {
		float t = Math.clamp(age / fx.life(), 0, 1);
		float w = fx.size() * (1 - t * t);
		b.pose.rotateDegrees(Axis.YP, -fx.getYRot());
		b.pose.rotateDegrees(Axis.XP, fx.getXRot());
		b.box(w * 0.5f, -w * 0.5f, w * 0.5f, 0, fx.length(), 1);
		b.box(w, -w, w, 0, fx.length(), 0.35f * (1 - t));
	}

	private static void pillar(SkillFxEntity fx, float age, Brush b) {
		// Tinggi tiap tiang sedikit berbeda dan munculnya bergiliran.
		int seed = fx.getId();
		float up = Math.clamp((age - Math.floorMod(seed, 4)) / 5, 0, 1);
		float down = Math.clamp((age - fx.life() + 6) / 6, 0, 1);
		float h = fx.length() * (0.8f + Math.floorMod(seed * 7, 5) * 0.08f) * up * (1 - down);
		float w = fx.size();
		b.box(w, 0, h, -w, w, 0.45f);
		b.box(w * 0.6f, 0, h + 0.35f * up * (1 - down), -w * 0.6f, w * 0.6f, 0.85f);
	}

	private static void meteor(SkillFxEntity fx, float age, Brush b) {
		float t = Math.clamp(age / fx.life(), 0, 1);
		float y = fx.length() * (1 - t * t);
		float s = fx.size();
		b.box(s * 0.25f, y + s * 0.4f, y + s * 0.4f + Math.min(5, fx.length() - y + 0.2f), -s * 0.25f, s * 0.25f, 0.45f);
		b.pose.translate(0, y + s * 0.5f, 0);
		b.pose.rotateDegrees(Axis.YP, age * 22);
		b.pose.rotateDegrees(Axis.ZP, age * 15);
		b.cube(s * 0.55f, 1);
	}
}
