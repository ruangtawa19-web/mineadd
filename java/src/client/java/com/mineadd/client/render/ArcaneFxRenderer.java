package com.mineadd.client.render;

import com.mineadd.Mineadd;
import com.mineadd.entity.ArcaneFxEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Semua efek ultimate yang berbentuk balok. Teksturnya dari java/models/efek.py. */
public class ArcaneFxRenderer extends EntityRenderer<ArcaneFxEntity> {
	private static final ResourceLocation CIRCLE = Mineadd.id("textures/entity/magic_circle.png");
	private static final ResourceLocation STAR = Mineadd.id("textures/entity/star.png");
	private static final ResourceLocation FIRE_CIRCLE = Mineadd.id("textures/entity/magic_circle_fire.png");
	private static final ResourceLocation SOUL_CIRCLE = Mineadd.id("textures/entity/magic_circle_soul.png");
	private static final ResourceLocation ROCK = Mineadd.id("textures/entity/fx_rock.png");
	private static final ResourceLocation DOME = Mineadd.id("textures/entity/fx_dome.png");
	private static final ResourceLocation SLASH = Mineadd.id("textures/entity/fx_slash.png");
	private static final ResourceLocation SUN = Mineadd.id("textures/entity/fx_sun.png");
	private static final ResourceLocation HOLY_CIRCLE = Mineadd.id("textures/entity/magic_circle_holy.png");
	private static final ResourceLocation LIGHT = Mineadd.id("textures/entity/fx_light.png");
	private static final ResourceLocation PETAL = Mineadd.id("textures/entity/fx_petal.png");
	private static final ResourceLocation STORM_CIRCLE = Mineadd.id("textures/entity/magic_circle_storm.png");
	private static final ResourceLocation CLOUD = Mineadd.id("textures/entity/fx_cloud.png");
	private static final ResourceLocation BOLT = Mineadd.id("textures/entity/fx_bolt.png");
	private static final ResourceLocation ICE_CIRCLE = Mineadd.id("textures/entity/magic_circle_ice.png");
	private static final ResourceLocation ICE = Mineadd.id("textures/entity/fx_ice.png");
	private static final ResourceLocation ICE_BLOCK = Mineadd.id("textures/entity/fx_ice_block.png");
	private static final ResourceLocation FROST = Mineadd.id("textures/entity/fx_frost.png");
	private static final ResourceLocation CRACK = Mineadd.id("textures/entity/fx_crack.png");
	private static final ResourceLocation SHADOW = Mineadd.id("textures/entity/fx_shadow.png");
	private static final ResourceLocation SHADOW_SLASH = Mineadd.id("textures/entity/fx_slash_shadow.png");
	private static final ResourceLocation DUSK = Mineadd.id("textures/entity/fx_dusk.png");
	private static final ResourceLocation SPIRIT_CIRCLE = Mineadd.id("textures/entity/magic_circle_spirit.png");
	private static final ResourceLocation SPIRIT = Mineadd.id("textures/entity/fx_spirit.png");
	private static final ResourceLocation GATE = Mineadd.id("textures/entity/fx_gate.png");
	private static final ResourceLocation PORTAL = Mineadd.id("textures/entity/fx_portal.png");
	private static final float FALL_HEIGHT = 12;

	public ArcaneFxRenderer(EntityRendererProvider.Context context) {
		super(context);
	}

	@Override
	public ResourceLocation getTextureLocation(ArcaneFxEntity entity) {
		return switch (entity.kind()) {
			case CIRCLE -> CIRCLE;
			case FIRE_CIRCLE -> FIRE_CIRCLE;
			case SOUL_CIRCLE -> SOUL_CIRCLE;
			case STAR, BLAST -> STAR;
			case FIRE_BLAST, SUN -> SUN;
			case SPIKE -> ROCK;
			case DOME -> DOME;
			case SLASH -> SLASH;
			case HOLY_CIRCLE -> HOLY_CIRCLE;
			case LIGHT_PILLAR -> LIGHT;
			case LOTUS -> PETAL;
			case STORM_CIRCLE -> STORM_CIRCLE;
			case STORM_CLOUD -> CLOUD;
			case STORM_BLAST, ARROW_RAIN, LIGHTNING, BOLT_ARROW -> BOLT;
			case ICE_CIRCLE -> ICE_CIRCLE;
			case ICE_SHARD, ICE_SPIKE, ICE_BLAST -> ICE;
			case ICE_BLOCK, ICE_BURST -> ICE_BLOCK;
			case FROST_FLOOR -> FROST;
			case CRACK -> CRACK;
			case SHADOW_POOL -> SHADOW;
			case SHADOW_SLASH -> SHADOW_SLASH;
			case SHADOW_BLAST -> DUSK;
			case SPIRIT_CIRCLE -> SPIRIT_CIRCLE;
			case SPIRIT_BLAST -> SPIRIT;
			case GATE -> GATE;
		};
	}

	@Override
	public void render(ArcaneFxEntity fx, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
		float age = fx.tickCount + partial;
		VertexConsumer out = buffers.getBuffer(fx.kind() == ArcaneFxEntity.Kind.SPIKE || fx.kind() == ArcaneFxEntity.Kind.GATE
				? RenderType.entityCutoutNoCull(getTextureLocation(fx)) : RenderType.entityTranslucentEmissive(getTextureLocation(fx)));
		pose.pushPose();
		switch (fx.kind()) {
			case CIRCLE, FIRE_CIRCLE, SOUL_CIRCLE, HOLY_CIRCLE, STORM_CIRCLE, ICE_CIRCLE, SPIRIT_CIRCLE -> circle(fx, age, pose, out);
			case STAR -> star(fx, age, pose, out);
			case BLAST, FIRE_BLAST, STORM_BLAST, ICE_BLAST, SHADOW_BLAST, SPIRIT_BLAST -> blast(fx, age, pose, out);
			case SPIKE -> spike(fx, age, pose, out);
			case DOME -> dome(fx, age, pose, out);
			case SLASH, SHADOW_SLASH -> slash(fx, age, pose, out);
			case SUN -> sun(fx, age, pose, out);
			case LIGHT_PILLAR -> CompanionFx.pillar(fx, age, pose, out);
			case LOTUS -> CompanionFx.lotus(fx, age, pose, out);
			case STORM_CLOUD -> CompanionFx.cloud(fx, age, pose, out);
			case ARROW_RAIN -> CompanionFx.arrowRain(fx, age, pose, out);
			case LIGHTNING -> CompanionFx.lightning(fx, age, pose, out);
			case BOLT_ARROW -> CompanionFx.boltArrow(fx, age, pose, out);
			case ICE_SHARD -> CompanionFx.shard(fx, age, pose, out);
			case FROST_FLOOR -> CompanionFx.frost(fx, age, pose, out);
			case ICE_SPIKE -> CompanionFx.iceSpike(fx, age, pose, out);
			case ICE_BLOCK -> CompanionFx.iceBlock(fx, age, pose, out);
			case ICE_BURST -> CompanionFx.iceBurst(fx, age, pose, out);
			case CRACK -> crack(fx, age, pose, out);
			case SHADOW_POOL -> pool(fx, age, pose, out);
			case GATE -> gate(fx, yaw, age, pose, buffers);
		}
		pose.popPose();
		super.render(fx, yaw, partial, pose, buffers, light);
	}

	private static void circle(ArcaneFxEntity fx, float age, PoseStack pose, VertexConsumer out) {
		float grow = Mth.clamp(age / 10, 0, 1);
		grow = 1 - (1 - grow) * (1 - grow);
		float alpha = Mth.clamp((fx.life() - age) / 10, 0, 1);
		float r = fx.size() * grow;
		// Dua lapis berputar berlawanan arah, lapis kedua lebih kecil dan sedikit di atas.
		pose.mulPose(Axis.YP.rotationDegrees(age * 2.5f));
		flat(pose, out, r, 0, alpha);
		pose.mulPose(Axis.YP.rotationDegrees(-age * 6));
		flat(pose, out, r * 0.6f, 0.04f, alpha);
	}

	private static void star(ArcaneFxEntity fx, float age, PoseStack pose, VertexConsumer out) {
		float s = fx.size();
		float fall = Mth.clamp(age / ArcaneFxEntity.STAR_FALL_TICKS, 0, 1);
		float after = Math.max(0, age - ArcaneFxEntity.STAR_FALL_TICKS);
		float alpha = Mth.clamp(1 - after / 6, 0, 1);
		float y = FALL_HEIGHT * (1 - fall * fall);
		if (after == 0) {
			box(pose, out, s / 2, y, y + s, 1);
		}
		// Ekor cahaya: balok tipis dari bintang ke atas, menyempit setelah mendarat.
		float tail = s * 0.38f * alpha;
		box(pose, out, tail, y + s * 0.5f, Math.max(y + s, FALL_HEIGHT * 0.9f), 0.65f * alpha);
	}

	/** Ledakan kotak: dua kubus yang membesar cepat lalu memudar. */
	private static void blast(ArcaneFxEntity fx, float age, PoseStack pose, VertexConsumer out) {
		float t = Mth.clamp(age / fx.life(), 0, 1);
		float r = fx.size() * (1 - (1 - t) * (1 - t));
		float alpha = (1 - t) * 0.7f;
		pose.mulPose(Axis.YP.rotationDegrees(45 * t));
		box(pose, out, r * 0.6f, 0.02f, r * 1.2f, alpha);
		pose.mulPose(Axis.YP.rotationDegrees(45));
		box(pose, out, r, 0.02f, r * 0.5f, alpha * 0.6f);
	}

	/** Tebing batu bertingkat yang menyembul dari lantai, lalu tenggelam lagi. */
	private static void spike(ArcaneFxEntity fx, float age, PoseStack pose, VertexConsumer out) {
		float s = fx.size();
		float up = Mth.clamp(age / 4, 0, 1), down = Mth.clamp((age - fx.life() + 4) / 4, 0, 1);
		pose.mulPose(Axis.YP.rotationDegrees(fx.getId() * 47));
		pose.mulPose(Axis.ZP.rotationDegrees(fx.getId() % 2 == 0 ? 7 : -7));
		pose.translate(0, -3.2f * s * (1 - up * (2 - up) + down), 0);
		box(pose, out, 0.75f * s, -0.5f, 1.1f * s, 1);
		box(pose, out, 0.52f * s, 1.1f * s, 2 * s, 1);
		box(pose, out, 0.3f * s, 2 * s, 2.8f * s, 1);
		box(pose, out, 0.13f * s, 2.8f * s, 3.2f * s, 1);
	}

	/** Kubah bertingkat; berdenyut makin cepat menjelang pecah. */
	private static void dome(ArcaneFxEntity fx, float age, PoseStack pose, VertexConsumer out) {
		float grow = Mth.clamp(age / 12, 0, 1), t = age / fx.life();
		float r = fx.size() * grow * (2 - grow) * (1 + 0.02f * Mth.sin(age * (0.3f + t)));
		float alpha = 0.45f + 0.2f * Mth.sin(age * (0.3f + t)) * t;
		box(pose, out, r, 0.02f, r * 0.45f, alpha);
		box(pose, out, r * 0.82f, r * 0.45f, r * 0.75f, alpha);
		box(pose, out, r * 0.52f, r * 0.75f, r * 0.95f, alpha);
	}

	/** Bekas tebasan miring: menyala saat muncul, meredup, lalu menyala lagi saat terbuka. */
	private static void slash(ArcaneFxEntity fx, float age, PoseStack pose, VertexConsumer out) {
		float open = Mth.clamp((age - fx.life() + 6) / 3, 0, 1);
		float grow = Mth.clamp(age / 2, 0, 1), alpha = Math.max(Mth.clamp(1.2f - age / 8, 0.45f, 1), open);
		float half = fx.size() * grow, wide = (0.16f + 0.3f * open) * Mth.clamp(fx.life() + 1 - age, 0, 1) * Math.max(1, fx.size() / 4);
		pose.mulPose(Axis.YP.rotationDegrees(fx.getId() * 67));
		pose.mulPose(Axis.ZP.rotationDegrees(fx.getId() * 41 % 100 - 50));
		PoseStack.Pose p = pose.last();
		for (int i = 0; i < 2; i++) {
			float y = i == 0 ? wide : 0, z = i == 0 ? 0 : wide;
			vertex(p, out, -half, -y, -z, 0, 0, alpha);
			vertex(p, out, -half, y, z, 0, 1, alpha);
			vertex(p, out, half, y, z, 1, 1, alpha);
			vertex(p, out, half, -y, -z, 1, 0, alpha);
		}
	}

	/** Tiga kubus berputar berlawanan arah di dalam selubung panas, membesar di langit lalu jatuh. */
	private static void sun(ArcaneFxEntity fx, float age, PoseStack pose, VertexConsumer out) {
		float fall = Mth.clamp((age - fx.life() + ArcaneFxEntity.SUN_FALL_TICKS) / ArcaneFxEntity.SUN_FALL_TICKS, 0, 1);
		float grow = Mth.clamp(age / (fx.life() * 0.75f), 0.08f, 1);
		float r = fx.size() * grow * (1 + 0.05f * Mth.sin(age * 0.6f));
		pose.translate(0, Mth.lerp(fall * fall, ArcaneFxEntity.SUN_HEIGHT, 1), 0);
		for (int i = 0; i < 3; i++) {
			pose.pushPose();
			pose.mulPose(Axis.YP.rotationDegrees(age * (i % 2 == 0 ? 5 : -7) + i * 30));
			pose.mulPose(Axis.XP.rotationDegrees(45 * i + age * 3));
			pose.mulPose(Axis.ZP.rotationDegrees(45 * i));
			box(pose, out, r * (0.8f - 0.08f * i), -r * (0.8f - 0.08f * i), r * (0.8f - 0.08f * i), 1);
			pose.popPose();
		}
		pose.mulPose(Axis.YP.rotationDegrees(-age * 4));
		box(pose, out, r * 1.25f, -r * 1.25f, r * 1.25f, 0.22f);
	}

	/** Lantai robek seketika, lalu baranya padam. */
	private static void crack(ArcaneFxEntity fx, float age, PoseStack pose, VertexConsumer out) {
		float r = fx.size() * Mth.clamp(0.4f + age / 5, 0, 1);
		pose.mulPose(Axis.YP.rotationDegrees(fx.getId() * 73));
		flat(pose, out, r, 0, Mth.clamp((fx.life() - age) / 12, 0, 1));
	}

	/** Genangan yang melebar pelan dan tepinya bergeser seperti cairan. */
	private static void pool(ArcaneFxEntity fx, float age, PoseStack pose, VertexConsumer out) {
		float grow = Mth.clamp(age / 12, 0, 1), alpha = Mth.clamp((fx.life() - age) / 8, 0, 1);
		float r = fx.size() * grow * (2 - grow) * (1 + 0.04f * Mth.sin(age * 0.25f));
		pose.mulPose(Axis.YP.rotationDegrees(age * 1.5f));
		flat(pose, out, r, 0, alpha);
		pose.mulPose(Axis.YP.rotationDegrees(40 - age * 3.5f));
		flat(pose, out, r * 0.7f, 0.02f, alpha * 0.8f);
	}

	/** Gerbang batu menghadap yaw: naik dari lantai, dua daun pintunya terbuka keluar, pusaran roh di dalamnya. */
	private static void gate(ArcaneFxEntity fx, float yaw, float age, PoseStack pose, MultiBufferSource buffers) {
		float rise = Mth.clamp(age / ArcaneFxEntity.GATE_RISE_TICKS, 0, 1), sink = Mth.clamp((age - fx.life() + 12) / 12, 0, 1);
		float open = Mth.clamp((age - ArcaneFxEntity.GATE_OPEN_TICK) / 12, 0, 1);
		open = open * open * (3 - 2 * open);
		pose.mulPose(Axis.YP.rotationDegrees(-yaw));
		pose.scale(fx.size(), fx.size(), fx.size());
		pose.translate(0, -7 * (1 - rise * (2 - rise) + sink * sink), 0);

		// Semua batu dulu, baru cahayanya: satu jenis render harus selesai sebelum yang lain dimulai.
		VertexConsumer stone = buffers.getBuffer(RenderType.entityCutoutNoCull(GATE));
		cuboid(pose, stone, -3.3f, -0.5f, -1.1f, 3.3f, 0.3f, 1.1f, 1);
		cuboid(pose, stone, -3.4f, 4.7f, -0.75f, 3.4f, 5.5f, 0.75f, 1);
		cuboid(pose, stone, -2.4f, 5.5f, -0.6f, 2.4f, 6.1f, 0.6f, 1);
		cuboid(pose, stone, -1.1f, 6.1f, -0.45f, 1.1f, 6.8f, 0.45f, 1);
		for (int side = -1; side <= 1; side += 2) {
			cuboid(pose, stone, side * 2.35f - 0.6f, 0.3f, -0.6f, side * 2.35f + 0.6f, 4.7f, 0.6f, 1);
			cuboid(pose, stone, side * 2.35f - 0.75f, 0.3f, -0.75f, side * 2.35f + 0.75f, 0.9f, 0.75f, 1);
			cuboid(pose, stone, side * 2.35f - 0.75f, 4.1f, -0.75f, side * 2.35f + 0.75f, 4.7f, 0.75f, 1);
			cuboid(pose, stone, side * 3.1f - 0.3f, 5.5f, -0.3f, side * 3.1f + 0.3f, 6.7f, 0.3f, 1);
			pose.pushPose();
			pose.translate(side * 1.75f, 0, 0.35f);
			pose.mulPose(Axis.YP.rotationDegrees(side * 105 * open));
			cuboid(pose, stone, Math.min(0, -side * 1.74f), 0.3f, -0.12f, Math.max(0, -side * 1.74f), 4.7f, 0.12f, 1);
			pose.popPose();
		}

		VertexConsumer runes = buffers.getBuffer(RenderType.entityTranslucentEmissive(SPIRIT));
		for (int side = -1; side <= 1; side += 2) {
			for (int i = 0; i < 3; i++) {
				float y = 1.35f + i * 0.9f, glow = Mth.clamp((age - 6 - i * 4) / 4, 0, 1);
				cuboid(pose, runes, side * 2.35f - 0.14f, y, -0.66f, side * 2.35f + 0.14f, y + 0.5f, 0.66f, glow);
				cuboid(pose, runes, side * 2.35f - 0.3f, y + 0.16f, -0.65f, side * 2.35f + 0.3f, y + 0.32f, 0.65f, glow);
			}
		}
		cuboid(pose, runes, -0.35f, 4.85f, -0.82f, 0.35f, 5.35f, 0.82f, open);

		VertexConsumer portal = buffers.getBuffer(RenderType.entityTranslucentEmissive(PORTAL));
		PoseStack.Pose p = pose.last();
		// Pusaran berputar per langkah 3 tick, seperti animasi tekstur Minecraft.
		float spin = (int) (age / 3) * 0.3f, cos = Mth.cos(spin) * 0.36f, sin = Mth.sin(spin) * 0.36f;
		float[][] corner = {{-1.75f, 4.7f}, {-1.75f, 0.3f}, {1.75f, 0.3f}, {1.75f, 4.7f}};
		for (float[] c : corner) {
			float u = c[0] / 1.75f, v = (c[1] - 2.5f) / 2.2f;
			vertex(p, portal, c[0], c[1], 0, 0.5f + u * cos - v * sin, 0.5f + u * sin + v * cos, 0.95f);
		}
	}

	/** Balok dengan tekstur yang berulang tiap 2 blok, dan sisi yang lebih gelap supaya bentuknya terbaca. */
	private static void cuboid(PoseStack pose, VertexConsumer out, float x0, float y0, float z0, float x1, float y1, float z1, float alpha) {
		PoseStack.Pose p = pose.last();
		for (float z : new float[] {z0, z1}) {
			shaded(p, out, 0.88f, alpha, new float[][] {{x0, y1, z, x0, -y1}, {x0, y0, z, x0, -y0}, {x1, y0, z, x1, -y0}, {x1, y1, z, x1, -y1}});
		}
		for (float x : new float[] {x0, x1}) {
			shaded(p, out, 0.66f, alpha, new float[][] {{x, y1, z0, z0, -y1}, {x, y0, z0, z0, -y0}, {x, y0, z1, z1, -y0}, {x, y1, z1, z1, -y1}});
		}
		shaded(p, out, 1, alpha, new float[][] {{x0, y1, z0, x0, z0}, {x0, y1, z1, x0, z1}, {x1, y1, z1, x1, z1}, {x1, y1, z0, x1, z0}});
		shaded(p, out, 0.5f, alpha, new float[][] {{x0, y0, z0, x0, z0}, {x0, y0, z1, x0, z1}, {x1, y0, z1, x1, z1}, {x1, y0, z0, x1, z0}});
	}

	private static void shaded(PoseStack.Pose pose, VertexConsumer out, float shade, float alpha, float[][] corners) {
		for (float[] c : corners) {
			out.addVertex(pose, c[0], c[1], c[2]).setColor(shade, shade, shade, alpha).setUv(c[3] / 2, c[4] / 2).setOverlay(OverlayTexture.NO_OVERLAY)
					.setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0, 1, 0);
		}
	}

	private static void flat(PoseStack pose, VertexConsumer out, float r, float y, float alpha) {
		PoseStack.Pose p = pose.last();
		vertex(p, out, -r, y, -r, 0, 0, alpha);
		vertex(p, out, -r, y, r, 0, 1, alpha);
		vertex(p, out, r, y, r, 1, 1, alpha);
		vertex(p, out, r, y, -r, 1, 0, alpha);
	}

	static void box(PoseStack pose, VertexConsumer out, float r, float y0, float y1, float alpha) {
		PoseStack.Pose p = pose.last();
		float[][] c = {{-r, -r}, {-r, r}, {r, r}, {r, -r}};
		for (int i = 0; i < 4; i++) {
			float[] a = c[i];
			float[] b = c[(i + 1) % 4];
			vertex(p, out, a[0], y1, a[1], 0, 0, alpha);
			vertex(p, out, a[0], y0, a[1], 0, 1, alpha);
			vertex(p, out, b[0], y0, b[1], 1, 1, alpha);
			vertex(p, out, b[0], y1, b[1], 1, 0, alpha);
		}
		for (float y : new float[] {y0, y1}) {
			vertex(p, out, -r, y, -r, 0, 0, alpha);
			vertex(p, out, -r, y, r, 0, 1, alpha);
			vertex(p, out, r, y, r, 1, 1, alpha);
			vertex(p, out, r, y, -r, 1, 0, alpha);
		}
	}

	static void vertex(PoseStack.Pose pose, VertexConsumer out, float x, float y, float z, float u, float v, float alpha) {
		out.addVertex(pose, x, y, z).setColor(1, 1, 1, alpha).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY)
				.setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0, 1, 0);
	}
}
