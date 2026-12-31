package com.mineadd.client.render;

import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import com.mineadd.Mineadd;
import com.mineadd.entity.ArcaneFxEntity;
import com.mineadd.registry.ModParticles.Element;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Semua efek ultimate yang berbentuk balok. Teksturnya dari java/models/efek.py. */
public class ArcaneFxRenderer extends EntityRenderer<ArcaneFxEntity, FxState<ArcaneFxEntity>> {
	private static final Map<Element, Identifier> SIGILS = new EnumMap<>(Element.class);
	private static final Identifier STAR = Mineadd.id("textures/entity/star.png");
	private static final Identifier ROCK = Mineadd.id("textures/entity/fx_rock.png");
	private static final Identifier DOME = Mineadd.id("textures/entity/fx_dome.png");
	private static final Identifier SLASH = Mineadd.id("textures/entity/fx_slash.png");
	private static final Identifier SUN = Mineadd.id("textures/entity/fx_sun.png");
	private static final Identifier LIGHT = Mineadd.id("textures/entity/fx_light.png");
	private static final Identifier PETAL = Mineadd.id("textures/entity/fx_petal.png");
	private static final Identifier CLOUD = Mineadd.id("textures/entity/fx_cloud.png");
	private static final Identifier BOLT = Mineadd.id("textures/entity/fx_bolt.png");
	private static final Identifier ICE = Mineadd.id("textures/entity/fx_ice.png");
	private static final Identifier ICE_BLOCK = Mineadd.id("textures/entity/fx_ice_block.png");
	private static final Identifier FROST = Mineadd.id("textures/entity/fx_frost.png");
	private static final Identifier CRACK = Mineadd.id("textures/entity/fx_crack.png");
	private static final Identifier SHADOW = Mineadd.id("textures/entity/fx_shadow.png");
	private static final Identifier SHADOW_SLASH = Mineadd.id("textures/entity/fx_slash_shadow.png");
	private static final Identifier DUSK = Mineadd.id("textures/entity/fx_dusk.png");
	private static final Identifier SPIRIT = Mineadd.id("textures/entity/fx_spirit.png");
	private static final Identifier GATE = Mineadd.id("textures/entity/fx_gate.png");
	private static final Identifier PORTAL = Mineadd.id("textures/entity/fx_portal.png");
	private static final float FALL_HEIGHT = 12;
	/** Ukuran tiga cincin di gambar sigil, sama dengan models/lingkaran.py. */
	private static final int OUTER = 128, MIDDLE = 88, CORE = 40;

	static {
		for (Element element : Element.values()) {
			SIGILS.put(element, Mineadd.id("textures/entity/sigil_" + element.name().toLowerCase(Locale.ROOT) + ".png"));
		}
	}

	public ArcaneFxRenderer(EntityRendererProvider.Context context) {
		super(context);
	}

	@Override
	public FxState<ArcaneFxEntity> createRenderState() {
		return new FxState<>();
	}

	@Override
	public void extractRenderState(ArcaneFxEntity fx, FxState<ArcaneFxEntity> state, float partial) {
		super.extractRenderState(fx, state, partial);
		state.fx = fx;
		state.partial = partial;
		state.yaw = fx.getYRot(partial);
	}

	/** Efeknya jauh lebih besar dari kotak entity-nya. */
	@Override
	protected boolean affectedByCulling(ArcaneFxEntity fx) {
		return false;
	}

	private static Identifier texture(ArcaneFxEntity entity) {
		return switch (entity.kind()) {
			case CIRCLE, FIRE_CIRCLE, SOUL_CIRCLE, HOLY_CIRCLE, STORM_CIRCLE, ICE_CIRCLE, SPIRIT_CIRCLE, SIGIL_HAND, SIGIL_FLOOR, SIGIL_SKY -> SIGILS.get(entity.element());
			case STAR, BLAST -> STAR;
			case FIRE_BLAST, SUN -> SUN;
			case SPIKE -> ROCK;
			case DOME -> DOME;
			case SLASH -> SLASH;
			case LIGHT_PILLAR -> LIGHT;
			case LOTUS -> PETAL;
			case STORM_CLOUD -> CLOUD;
			case STORM_BLAST, ARROW_RAIN, LIGHTNING, BOLT_ARROW -> BOLT;
			case ICE_SHARD, ICE_SPIKE, ICE_BLAST -> ICE;
			case ICE_BLOCK, ICE_BURST -> ICE_BLOCK;
			case FROST_FLOOR -> FROST;
			case CRACK -> CRACK;
			case SHADOW_POOL -> SHADOW;
			case SHADOW_SLASH -> SHADOW_SLASH;
			case SHADOW_BLAST -> DUSK;
			case SPIRIT_BLAST -> SPIRIT;
			case GATE -> GATE;
		};
	}

	@Override
	public void submit(FxState<ArcaneFxEntity> state, PoseStack pose, SubmitNodeCollector out, CameraRenderState camera) {
		ArcaneFxEntity fx = state.fx;
		float age = fx.tickCount + state.partial;
		pose.pushPose();
		if (fx.kind() == ArcaneFxEntity.Kind.GATE) {
			gate(fx, state.yaw, age, pose, out);
		} else {
			Paint.later(out, pose, fx.kind() == ArcaneFxEntity.Kind.SPIKE ? RenderTypes.entityCutout(texture(fx)) : RenderTypes.entityTranslucentEmissive(texture(fx)),
					(own, buffer) -> draw(fx, age, state.partial, own, buffer));
		}
		pose.popPose();
		super.submit(state, pose, out, camera);
	}

	private static void draw(ArcaneFxEntity fx, float age, float partial, PoseStack pose, VertexConsumer out) {
		switch (fx.kind()) {
			case CIRCLE, FIRE_CIRCLE, SOUL_CIRCLE, HOLY_CIRCLE, STORM_CIRCLE, ICE_CIRCLE, SPIRIT_CIRCLE, SIGIL_FLOOR, SIGIL_SKY -> sigil(fx, age, pose, out, 1);
			case SIGIL_HAND -> hand(fx, age, partial, pose, out);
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
			case GATE -> { }
		}
	}

	/**
	 * Tiga cincin yang muncul bergantian dari inti ke luar, berputar berlawanan arah, lalu mekar dan memudar.
	 * Lapisnya bertumpuk ke atas (sumbu y) supaya terlihat berongga, bukan stiker.
	 */
	private static void sigil(ArcaneFxEntity fx, float age, PoseStack pose, VertexConsumer out, float strength) {
		boolean hand = fx.kind() == ArcaneFxEntity.Kind.SIGIL_HAND, floor = !hand && fx.kind() != ArcaneFxEntity.Kind.SIGIL_SKY;
		float left = fx.life() - age, fade = Math.min(6, fx.life() * 0.35f), gone = Math.clamp(1 - left / fade, 0, 1);
		float alpha = (1 - gone) * strength, bloom = 1 + 0.18f * gone * gone, r = fx.size();
		// Jarak antarlapis: di tangan jauh supaya seperti laras, di lantai rapat dan terangkat saat memudar
		float gap = hand ? r * 0.3f : 0.035f + r * 0.05f * gone;
		ring(pose, out, r * bloom * pop(age, 2, 5), 0, age * 2.2f, 0, 0, OUTER, alpha);
		ring(pose, out, r * bloom * pop(age, 1, 4) * MIDDLE / OUTER, gap, -age * 3.6f, OUTER, 0, MIDDLE, alpha);
		ring(pose, out, r * pop(age, 0, 3) * CORE / OUTER, gap * 2, hand ? 0 : age * 1.2f, OUTER, MIDDLE, CORE, alpha);
		if (!floor) {
			return;
		}
		// Gema cincin luar yang naik sekali, dan batang cahaya di sepanjang tepinya
		float echo = Math.clamp((age - 5) / 9, 0, 1);
		if (echo > 0 && echo < 1) {
			ring(pose, out, r * (1 - 0.12f * echo), Math.min(1.4f, r * 0.6f) * echo, age * 2.2f, 0, 0, OUTER, alpha * (1 - echo) * 0.55f);
		}
		int bars = Math.clamp(Math.round(r * 7), 10, 28);
		float tall = Math.min(2.2f, 0.5f + r * 0.35f), rise = pop(age, 3, 6);
		for (int i = 0; i < bars; i++) {
			pose.pushPose();
			pose.rotateDegrees(Axis.YP, age * 2.2f + 360f * i / bars);
			float high = tall * rise * (0.55f + 0.45f * Mth.sin(age * 0.35f + i * 2.4f)), wide = 0.05f + r * 0.012f;
			PoseStack.Pose p = pose.last();
			float u0 = (OUTER + CORE) / 256f, u1 = u0 + 8 / 256f, v0 = MIDDLE / 128f, v1 = v0 + 32 / 128f, z = r * bloom * 0.9f;
			vertex(p, out, -wide, high, z, u0, v0, alpha * 0.8f);
			vertex(p, out, -wide, 0.02f, z, u0, v1, alpha * 0.8f);
			vertex(p, out, wide, 0.02f, z, u1, v1, alpha * 0.8f);
			vertex(p, out, wide, high, z, u1, v0, alpha * 0.8f);
			pose.popPose();
		}
	}

	/** Menempel di depan tangan perapalnya dan menghadap ke arah pandangnya. Dari mata pemain sendiri digeser ke samping dan dibuat tipis supaya bidikan tetap terlihat. */
	private static void hand(ArcaneFxEntity fx, float age, float partial, PoseStack pose, VertexConsumer out) {
		LivingEntity owner = fx.owner();
		float yaw = fx.getYRot(), pitch = fx.getXRot(), strength = 1;
		if (owner != null) {
			yaw = owner.getViewYRot(partial);
			pitch = owner.getViewXRot(partial);
			boolean own = owner == Minecraft.getInstance().getCameraEntity() && Minecraft.getInstance().options.getCameraType().isFirstPerson();
			Vec3 look = Vec3.directionFromRotation(pitch, yaw), right = Vec3.directionFromRotation(0, yaw + 90);
			Vec3 at = owner.getEyePosition(partial).add(look.scale(own ? 1.7 : 1.15)).add(right.scale(own ? 0.85 : 0.3)).add(0, own ? -0.45 : -0.25, 0)
					.subtract(fx.getPosition(partial));
			pose.translate(at.x, at.y, at.z);
			strength = own ? 0.6f : 1;
		}
		pose.rotateDegrees(Axis.YP, -yaw);
		pose.rotateDegrees(Axis.XP, 90 + pitch);
		sigil(fx, age, pose, out, strength);
	}

	/** 0 ke 1 mulai tick start selama long tick, sedikit kebablasan di ujungnya supaya terasa menyentak. */
	private static float pop(float age, float start, float length) {
		float t = Math.clamp((age - start) / length, 0, 1) - 1;
		return 1 + 2.7f * t * t * t + 1.7f * t * t;
	}

	/** Satu cincin dari gambar sigil: kotak size piksel mulai (u, v). */
	private static void ring(PoseStack pose, VertexConsumer out, float r, float y, float spin, float u, float v, float size, float alpha) {
		if (r <= 0 || alpha <= 0) {
			return;
		}
		pose.pushPose();
		pose.rotateDegrees(Axis.YP, spin);
		PoseStack.Pose p = pose.last();
		float u0 = u / 256, u1 = (u + size) / 256, v0 = v / 128, v1 = (v + size) / 128;
		vertex(p, out, -r, y, -r, u0, v0, alpha);
		vertex(p, out, -r, y, r, u0, v1, alpha);
		vertex(p, out, r, y, r, u1, v1, alpha);
		vertex(p, out, r, y, -r, u1, v0, alpha);
		pose.popPose();
	}

	private static void star(ArcaneFxEntity fx, float age, PoseStack pose, VertexConsumer out) {
		float s = fx.size();
		float fall = Math.clamp(age / ArcaneFxEntity.STAR_FALL_TICKS, 0, 1);
		float after = Math.max(0, age - ArcaneFxEntity.STAR_FALL_TICKS);
		float alpha = Math.clamp(1 - after / 6, 0, 1);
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
		float t = Math.clamp(age / fx.life(), 0, 1);
		float r = fx.size() * (1 - (1 - t) * (1 - t));
		float alpha = (1 - t) * 0.7f;
		pose.rotateDegrees(Axis.YP, 45 * t);
		box(pose, out, r * 0.6f, 0.02f, r * 1.2f, alpha);
		pose.rotateDegrees(Axis.YP, 45);
		box(pose, out, r, 0.02f, r * 0.5f, alpha * 0.6f);
	}

	/** Tebing batu bertingkat yang menyembul dari lantai, lalu tenggelam lagi. */
	private static void spike(ArcaneFxEntity fx, float age, PoseStack pose, VertexConsumer out) {
		float s = fx.size();
		float up = Math.clamp(age / 4, 0, 1), down = Math.clamp((age - fx.life() + 4) / 4, 0, 1);
		pose.rotateDegrees(Axis.YP, fx.getId() * 47);
		pose.rotateDegrees(Axis.ZP, fx.getId() % 2 == 0 ? 7 : -7);
		pose.translate(0, -3.2f * s * (1 - up * (2 - up) + down), 0);
		box(pose, out, 0.75f * s, -0.5f, 1.1f * s, 1);
		box(pose, out, 0.52f * s, 1.1f * s, 2 * s, 1);
		box(pose, out, 0.3f * s, 2 * s, 2.8f * s, 1);
		box(pose, out, 0.13f * s, 2.8f * s, 3.2f * s, 1);
	}

	/** Kubah bertingkat; berdenyut makin cepat menjelang pecah. */
	private static void dome(ArcaneFxEntity fx, float age, PoseStack pose, VertexConsumer out) {
		float grow = Math.clamp(age / 12, 0, 1), t = age / fx.life();
		float r = fx.size() * grow * (2 - grow) * (1 + 0.02f * Mth.sin(age * (0.3f + t)));
		float alpha = 0.45f + 0.2f * Mth.sin(age * (0.3f + t)) * t;
		box(pose, out, r, 0.02f, r * 0.45f, alpha);
		box(pose, out, r * 0.82f, r * 0.45f, r * 0.75f, alpha);
		box(pose, out, r * 0.52f, r * 0.75f, r * 0.95f, alpha);
	}

	/** Bekas tebasan miring: menyala saat muncul, meredup, lalu menyala lagi saat terbuka. */
	private static void slash(ArcaneFxEntity fx, float age, PoseStack pose, VertexConsumer out) {
		float open = Math.clamp((age - fx.life() + 6) / 3, 0, 1);
		float grow = Math.clamp(age / 2, 0, 1), alpha = Math.max(Math.clamp(1.2f - age / 8, 0.45f, 1), open);
		float half = fx.size() * grow, wide = (0.16f + 0.3f * open) * Math.clamp(fx.life() + 1 - age, 0, 1) * Math.max(1, fx.size() / 4);
		pose.rotateDegrees(Axis.YP, fx.getId() * 67);
		pose.rotateDegrees(Axis.ZP, fx.getId() * 41 % 100 - 50);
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
		float fall = Math.clamp((age - fx.life() + ArcaneFxEntity.SUN_FALL_TICKS) / ArcaneFxEntity.SUN_FALL_TICKS, 0, 1);
		float grow = Math.clamp(age / (fx.life() * 0.75f), 0.08f, 1);
		float r = fx.size() * grow * (1 + 0.05f * Mth.sin(age * 0.6f));
		pose.translate(0, Mth.lerp(fall * fall, ArcaneFxEntity.SUN_HEIGHT, 1), 0);
		for (int i = 0; i < 3; i++) {
			pose.pushPose();
			pose.rotateDegrees(Axis.YP, age * (i % 2 == 0 ? 5 : -7) + i * 30);
			pose.rotateDegrees(Axis.XP, 45 * i + age * 3);
			pose.rotateDegrees(Axis.ZP, 45 * i);
			box(pose, out, r * (0.8f - 0.08f * i), -r * (0.8f - 0.08f * i), r * (0.8f - 0.08f * i), 1);
			pose.popPose();
		}
		pose.rotateDegrees(Axis.YP, -age * 4);
		box(pose, out, r * 1.25f, -r * 1.25f, r * 1.25f, 0.22f);
	}

	/** Lantai robek seketika, lalu baranya padam. */
	private static void crack(ArcaneFxEntity fx, float age, PoseStack pose, VertexConsumer out) {
		float r = fx.size() * Math.clamp(0.4f + age / 5, 0, 1);
		pose.rotateDegrees(Axis.YP, fx.getId() * 73);
		flat(pose, out, r, 0, Math.clamp((fx.life() - age) / 12, 0, 1));
	}

	/** Genangan yang melebar pelan dan tepinya bergeser seperti cairan. */
	private static void pool(ArcaneFxEntity fx, float age, PoseStack pose, VertexConsumer out) {
		float grow = Math.clamp(age / 12, 0, 1), alpha = Math.clamp((fx.life() - age) / 8, 0, 1);
		float r = fx.size() * grow * (2 - grow) * (1 + 0.04f * Mth.sin(age * 0.25f));
		pose.rotateDegrees(Axis.YP, age * 1.5f);
		flat(pose, out, r, 0, alpha);
		pose.rotateDegrees(Axis.YP, 40 - age * 3.5f);
		flat(pose, out, r * 0.7f, 0.02f, alpha * 0.8f);
	}

	/** Gerbang batu menghadap yaw: naik dari lantai, dua daun pintunya terbuka keluar, pusaran roh di dalamnya. */
	private static void gate(ArcaneFxEntity fx, float yaw, float age, PoseStack pose, SubmitNodeCollector out) {
		float rise = Math.clamp(age / ArcaneFxEntity.GATE_RISE_TICKS, 0, 1), sink = Math.clamp((age - fx.life() + 12) / 12, 0, 1);
		float wide = Math.clamp((age - ArcaneFxEntity.GATE_OPEN_TICK) / 12, 0, 1), open = wide * wide * (3 - 2 * wide);
		pose.rotateDegrees(Axis.YP, -yaw);
		pose.scale(fx.size(), fx.size(), fx.size());
		pose.translate(0, -7 * (1 - rise * (2 - rise) + sink * sink), 0);

		Paint.later(out, pose, RenderTypes.entityCutout(GATE), (own, stone) -> {
			cuboid(own, stone, -3.3f, -0.5f, -1.1f, 3.3f, 0.3f, 1.1f, 1);
			cuboid(own, stone, -3.4f, 4.7f, -0.75f, 3.4f, 5.5f, 0.75f, 1);
			cuboid(own, stone, -2.4f, 5.5f, -0.6f, 2.4f, 6.1f, 0.6f, 1);
			cuboid(own, stone, -1.1f, 6.1f, -0.45f, 1.1f, 6.8f, 0.45f, 1);
			for (int side = -1; side <= 1; side += 2) {
				cuboid(own, stone, side * 2.35f - 0.6f, 0.3f, -0.6f, side * 2.35f + 0.6f, 4.7f, 0.6f, 1);
				cuboid(own, stone, side * 2.35f - 0.75f, 0.3f, -0.75f, side * 2.35f + 0.75f, 0.9f, 0.75f, 1);
				cuboid(own, stone, side * 2.35f - 0.75f, 4.1f, -0.75f, side * 2.35f + 0.75f, 4.7f, 0.75f, 1);
				cuboid(own, stone, side * 3.1f - 0.3f, 5.5f, -0.3f, side * 3.1f + 0.3f, 6.7f, 0.3f, 1);
				own.pushPose();
				own.translate(side * 1.75f, 0, 0.35f);
				own.mulPose(Axis.YP.rotationDegrees(side * 105 * open));
				cuboid(own, stone, Math.min(0, -side * 1.74f), 0.3f, -0.12f, Math.max(0, -side * 1.74f), 4.7f, 0.12f, 1);
				own.popPose();
			}
		});
		Paint.later(out, pose, RenderTypes.entityTranslucentEmissive(SPIRIT), (own, runes) -> {
			for (int side = -1; side <= 1; side += 2) {
				for (int i = 0; i < 3; i++) {
					float y = 1.35f + i * 0.9f, glow = Math.clamp((age - 6 - i * 4) / 4, 0, 1);
					cuboid(own, runes, side * 2.35f - 0.14f, y, -0.66f, side * 2.35f + 0.14f, y + 0.5f, 0.66f, glow);
					cuboid(own, runes, side * 2.35f - 0.3f, y + 0.16f, -0.65f, side * 2.35f + 0.3f, y + 0.32f, 0.65f, glow);
				}
			}
			cuboid(own, runes, -0.35f, 4.85f, -0.82f, 0.35f, 5.35f, 0.82f, open);
		});
		Paint.later(out, pose, RenderTypes.entityTranslucentEmissive(PORTAL), (own, portal) -> {
			PoseStack.Pose p = own.last();
			// Pusaran berputar per langkah 3 tick, seperti animasi tekstur Minecraft.
			float spin = (int) (age / 3) * 0.3f, cos = Mth.cos(spin) * 0.36f, sin = Mth.sin(spin) * 0.36f;
			float[][] corner = {{-1.75f, 4.7f}, {-1.75f, 0.3f}, {1.75f, 0.3f}, {1.75f, 4.7f}};
			for (float[] c : corner) {
				float u = c[0] / 1.75f, v = (c[1] - 2.5f) / 2.2f;
				vertex(p, portal, c[0], c[1], 0, 0.5f + u * cos - v * sin, 0.5f + u * sin + v * cos, 0.95f);
			}
		});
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
					.setLight(LightCoordsUtil.FULL_BRIGHT).setNormal(pose, 0, 1, 0);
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
				.setLight(LightCoordsUtil.FULL_BRIGHT).setNormal(pose, 0, 1, 0);
	}
}
