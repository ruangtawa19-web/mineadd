package com.mineadd.client.render;

import static com.mineadd.client.render.ArcaneFxRenderer.box;
import static com.mineadd.client.render.ArcaneFxRenderer.vertex;

import com.mineadd.entity.ArcaneFxEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.util.Mth;

/**
 * Efek milik Selin, Mira, dan Nesha. Hujan panah, serpihan, dan lantai es dihitung di client dari satu entity,
 * jadi server tidak perlu mengirim ratusan benda.
 */
final class CompanionFx {
	private static final float SKY = 14;
	private static final int ARROWS = 110, ARROW_CYCLE = 16, ARROW_FALL = 4;

	private CompanionFx() {}

	/** Angka acak 0 sampai 1 yang selalu sama untuk benih yang sama. */
	private static float hash(int seed) {
		int h = seed * 0x9E3779B9;
		h = (h ^ h >>> 15) * 0x85EBCA6B;
		return ((h ^ h >>> 13) & 0xFFFF) / 65535f;
	}

	/** Pilar cahaya turun dari langit; size = setengah lebarnya. */
	static void pillar(ArcaneFxEntity fx, float age, PoseStack pose, VertexConsumer out) {
		float drop = Math.clamp(age / 3, 0, 1), fade = Math.clamp((fx.life() - age) / 9, 0, 1);
		float r = fx.size() * (0.35f + 0.65f * fade) * (1 + 0.04f * Mth.sin(age * 0.9f));
		float y = SKY * (1 - drop);
		pose.mulPose(Axis.YP.rotationDegrees(age * 3));
		box(pose, out, r * 0.4f, y, SKY, 0.95f * fade);
		pose.mulPose(Axis.YP.rotationDegrees(-age * 7));
		box(pose, out, r * 0.7f, y, SKY, 0.45f * fade);
		pose.mulPose(Axis.YP.rotationDegrees(age * 5 + 45));
		box(pose, out, r, y, SKY, 0.22f * fade);
		// Gelang cahaya merambat ke atas.
		for (int i = 0; i < 3; i++) {
			float up = (age * 0.35f + i * 1.6f) % 4.8f;
			ring(pose, out, r * 1.3f, up, up + 0.16f * fx.size(), 0.12f * fx.size(), 0.8f * fade * drop);
		}
	}

	/** Teratai tiga lapis yang kelopaknya membuka pelan; size = panjang kelopak luar. */
	static void lotus(ArcaneFxEntity fx, float age, PoseStack pose, VertexConsumer out) {
		float open = Math.clamp(age / 44, 0, 1), fade = Math.clamp((fx.life() - age) / 10, 0, 1);
		open = open * open * (3 - 2 * open);
		float grow = Math.clamp(age / 10, 0, 1) * (0.4f + 0.6f * fade);
		pose.mulPose(Axis.YP.rotationDegrees(age * 0.6f));
		for (int layer = 0; layer < 3; layer++) {
			float length = fx.size() * (1 - layer * 0.22f) * grow, angle = Mth.lerp(open, 6, 76 - layer * 21);
			for (int i = 0; i < 8; i++) {
				pose.pushPose();
				pose.mulPose(Axis.YP.rotationDegrees(i * 45 + layer * 22.5f));
				pose.translate(0, 0.1f + layer * 0.06f, 0.5f - layer * 0.12f);
				pose.mulPose(Axis.XP.rotationDegrees(angle));
				// Ruas makin lebar lalu meruncing, tiap ruas sedikit melengkung ke atas.
				float[] widths = {0.14f, 0.19f, 0.16f, 0.08f};
				for (int part = 0; part < 4; part++) {
					float w = widths[part] * length;
					cuboid(pose, out, -w, 0, -0.06f, w, length * 0.27f, 0.06f, 0.95f * fade, 0.75f - part * 0.25f, 1 - part * 0.25f);
					pose.translate(0, length * 0.26f, 0);
					pose.mulPose(Axis.XP.rotationDegrees(-9 * open));
				}
				pose.popPose();
			}
		}
	}

	/** Gumpalan awan mendung yang berputar pelan dan berkedip dari dalam; size = jari-jarinya. */
	static void cloud(ArcaneFxEntity fx, float age, PoseStack pose, VertexConsumer out) {
		float grow = Math.clamp(age / 14, 0, 1), fade = Math.clamp((fx.life() - age) / 10, 0, 1);
		grow = grow * (2 - grow);
		pose.mulPose(Axis.YP.rotationDegrees(age * 0.8f));
		for (int i = 0; i < 26; i++) {
			float angle = i * 2.4f, dist = fx.size() * Mth.sqrt(i / 26f) * grow;
			float r = (1.35f - 0.7f * i / 26) * (0.8f + 0.4f * hash(i)) * grow;
			float y = 0.5f * hash(i + 50) + 0.08f * Mth.sin(age * 0.1f + i);
			pose.pushPose();
			pose.translate(Mth.cos(angle) * dist, y, Mth.sin(angle) * dist);
			box(pose, out, r, 0, r * 0.8f, 0.95f * fade);
			pose.popPose();
		}
	}

	/** Tiap panah jatuh, menancap sebentar, lalu muncul lagi di tempat lain; size = jari-jari hujannya. */
	static void arrowRain(ArcaneFxEntity fx, float age, PoseStack pose, VertexConsumer out) {
		for (int i = 0; i < ARROWS; i++) {
			float time = age - hash(i) * ARROW_CYCLE;
			int cycle = Mth.floor(time / ARROW_CYCLE);
			float t = time - cycle * ARROW_CYCLE;
			if (time < 0 || age - t > fx.life() - 12) {
				continue; // belum mulai, atau sudah terlalu dekat dengan akhir
			}
			int seed = i * 31 + cycle * 977;
			float angle = hash(seed) * Mth.TWO_PI, dist = fx.size() * Mth.sqrt(hash(seed + 1));
			float x = Mth.cos(angle) * dist, z = Mth.sin(angle) * dist;
			float y = ArcaneFxEntity.STORM_HEIGHT * Math.max(0, 1 - t / ARROW_FALL);
			float alpha = Math.clamp((ARROW_CYCLE - t) / 4, 0, 1);
			float lean = 0.22f, tall = t < ARROW_FALL ? 1.5f : 0.9f;
			prism(pose, out, x + y * lean, y, z, x + (y + tall) * lean, y + tall, z, 0.045f, alpha);
			if (t >= ARROW_FALL && t < ARROW_FALL + 3) {
				float ring = 0.12f + (t - ARROW_FALL) * 0.12f;
				cuboid(pose, out, x - ring, 0.02f, z - ring, x + ring, 0.08f, z + ring, 0.5f);
			}
		}
	}

	/** Petir patah-patah dari awan ke tanah, bentuknya berganti tiap 3 tick; size = tebalnya. */
	static void lightning(ArcaneFxEntity fx, float age, PoseStack pose, VertexConsumer out) {
		int seed = fx.getId() * 53 + (int) (age / 3) * 17, parts = 7;
		float alpha = Math.clamp((fx.life() - age) / 5, 0, 1), r = 0.09f * fx.size();
		float x = (hash(seed) - 0.5f) * 3, z = (hash(seed + 9) - 0.5f) * 3, top = ArcaneFxEntity.STORM_HEIGHT + 0.2f;
		for (int i = 1; i <= parts; i++) {
			float left = 1 - (float) i / parts, y = ArcaneFxEntity.STORM_HEIGHT * left;
			float nx = (hash(seed + i) - 0.5f) * 2.4f * left, nz = (hash(seed + i + 90) - 0.5f) * 2.4f * left;
			prism(pose, out, nx, y, nz, x, top, z, r, alpha);
			prism(pose, out, nx, y, nz, x, top, z, r * 2.4f, alpha * 0.3f);
			if (i == 3 || i == 5) {
				prism(pose, out, nx + (hash(seed + i + 7) - 0.5f) * 3, y - 1.3f, nz + (hash(seed + i + 8) - 0.5f) * 3, nx, y, nz, r * 0.55f, alpha);
			}
			x = nx;
			z = nz;
			top = y;
		}
	}

	/** Panah petir melesat ke depan (sumbu z) dan meninggalkan jejak yang menipis; size = jaraknya. */
	static void boltArrow(ArcaneFxEntity fx, float age, PoseStack pose, VertexConsumer out) {
		aim(fx, pose);
		float head = fx.size() * Math.clamp((age + 1) / 3, 0, 1), alpha = Math.clamp((fx.life() - age) / (fx.life() - 2f), 0, 1);
		float r = 0.05f * alpha;
		cuboid(pose, out, -r, -r, 0, r, r, head, alpha);
		cuboid(pose, out, -r * 2, -r * 2, 0, r * 2, r * 2, head, alpha * 0.22f);
		if (age < 3) {
			pose.translate(0, 0, head);
			pose.mulPose(Axis.ZP.rotationDegrees(45));
			cuboid(pose, out, -0.2f, -0.2f, -0.7f, 0.2f, 0.2f, 0, 1);
			cuboid(pose, out, -0.1f, -0.1f, 0, 0.1f, 0.1f, 0.35f, 1);
		}
	}

	/** Serpihan es runcing yang terbang ke sasaran sambil berputar; size = jaraknya. */
	static void shard(ArcaneFxEntity fx, float age, PoseStack pose, VertexConsumer out) {
		aim(fx, pose);
		float t = Math.clamp((age + 1) / 4, 0, 1), alpha = Math.clamp((fx.life() - age) / 3, 0, 1);
		cuboid(pose, out, -0.03f, -0.03f, fx.size() * t * 0.4f, 0.03f, 0.03f, fx.size() * t, alpha * 0.5f);
		pose.translate(0, 0, fx.size() * t);
		pose.mulPose(Axis.ZP.rotationDegrees(age * 40));
		cuboid(pose, out, -0.16f, -0.16f, -0.6f, 0.16f, 0.16f, 0, alpha);
		cuboid(pose, out, -0.09f, -0.09f, 0, 0.09f, 0.09f, 0.4f, alpha);
		cuboid(pose, out, -0.08f, -0.08f, -1, 0.08f, 0.08f, -0.6f, alpha);
	}

	/** Lantai membeku per kotak dari tengah ke luar dengan tepi yang tidak rata; size = jari-jarinya. */
	static void frost(ArcaneFxEntity fx, float age, PoseStack pose, VertexConsumer out) {
		int r = Mth.ceil(fx.size());
		float fade = Math.clamp((fx.life() - age) / 12, 0, 1);
		PoseStack.Pose p = pose.last();
		for (int x = -r; x < r; x++) {
			for (int z = -r; z < r; z++) {
				float dist = Mth.sqrt((x + 0.5f) * (x + 0.5f) + (z + 0.5f) * (z + 0.5f)) + hash(x * 71 + z * 13) * 1.6f;
				float grow = Math.clamp(age * 0.55f - dist, 0, 1), alpha = grow * fade * (0.6f + 0.3f * hash(x * 7 + z * 131));
				if (dist > fx.size() || alpha <= 0) {
					continue;
				}
				float a = 0.5f * grow, cx = x + 0.5f, cz = z + 0.5f;
				vertex(p, out, cx - a, 0, cz - a, 0, 0, alpha);
				vertex(p, out, cx - a, 0, cz + a, 0, 1, alpha);
				vertex(p, out, cx + a, 0, cz + a, 1, 1, alpha);
				vertex(p, out, cx + a, 0, cz - a, 1, 0, alpha);
			}
		}
	}

	/** Kristal es: satu tiang utama dan dua anak yang condong keluar, masing-masing meruncing. */
	static void iceSpike(ArcaneFxEntity fx, float age, PoseStack pose, VertexConsumer out) {
		float s = fx.size(), up = Math.clamp(age / 4, 0, 1), alpha = Math.clamp((fx.life() + 1 - age) / 2, 0, 1);
		up = up * (2 - up);
		for (int i = 0; i < 3; i++) {
			int seed = fx.getId() * 13 + i;
			float angle = hash(seed) * Mth.TWO_PI, lean = (i == 0 ? 0.12f : 0.45f) * s, tall = (i == 0 ? 3.1f : 1.7f) * s * up, r = (i == 0 ? 0.4f : 0.27f) * s;
			float dx = Mth.cos(angle) * lean, dz = Mth.sin(angle) * lean, x = i == 0 ? 0 : dx * 0.7f, z = i == 0 ? 0 : dz * 0.7f;
			prism(pose, out, x, -0.2f, z, x + dx * 0.6f, tall * 0.6f, z + dz * 0.6f, r, alpha);
			prism(pose, out, x + dx * 0.6f, tall * 0.6f, z + dz * 0.6f, x + dx * 0.85f, tall * 0.85f, z + dz * 0.85f, r * 0.62f, alpha);
			prism(pose, out, x + dx * 0.85f, tall * 0.85f, z + dz * 0.85f, x + dx, tall, z + dz, r * 0.28f, alpha);
		}
	}

	/** Bongkahan es yang membungkus sasaran, retak dan bergetar menjelang pecah; size = tinggi sasaran. */
	static void iceBlock(ArcaneFxEntity fx, float age, PoseStack pose, VertexConsumer out) {
		float h = fx.size(), grow = Math.clamp(age / 5, 0, 1), end = Math.clamp((age - fx.life() + 8) / 8, 0, 1);
		grow = grow * (2 - grow);
		pose.translate(0.05f * end * Mth.sin(age * 5), 0, 0.05f * end * Mth.cos(age * 6));
		box(pose, out, 0.4f * h, 0, h * 1.12f * grow, 0.62f);
		for (int i = 0; i < 7; i++) {
			pose.pushPose();
			pose.mulPose(Axis.YP.rotationDegrees(i * 51.4f));
			pose.translate(0, 0, 0.36f * h);
			pose.mulPose(Axis.XP.rotationDegrees(16 + 16 * hash(i)));
			float tall = h * (0.45f + 0.4f * hash(i + 20)) * grow, r = h * 0.12f;
			box(pose, out, r, -0.2f, tall, 0.8f);
			box(pose, out, r * 0.55f, tall, tall * 1.3f, 0.8f);
			pose.popPose();
		}
	}

	/** Pecahan es beterbangan lalu jatuh; size = tinggi sasaran yang tadinya terbungkus. */
	static void iceBurst(ArcaneFxEntity fx, float age, PoseStack pose, VertexConsumer out) {
		float fade = Math.clamp((fx.life() - age) / 8, 0, 1);
		for (int i = 0; i < 46; i++) {
			int seed = fx.getId() * 91 + i * 5;
			float angle = hash(seed) * Mth.TWO_PI, speed = 0.12f + 0.3f * hash(seed + 1), r = 0.1f + 0.2f * hash(seed + 2);
			float y = fx.size() * hash(seed + 3) + (0.12f + 0.22f * hash(seed + 4)) * age - 0.022f * age * age;
			pose.pushPose();
			pose.translate(Mth.cos(angle) * (0.6f + speed * age), Math.max(r, y), Mth.sin(angle) * (0.6f + speed * age));
			if (y > r) {
				pose.mulPose(Axis.YP.rotationDegrees(age * 20 + i * 40));
				pose.mulPose(Axis.XP.rotationDegrees(age * 25));
			}
			box(pose, out, r, -r, r * 1.6f, 0.95f * fade);
			pose.popPose();
		}
	}

	private static void aim(ArcaneFxEntity fx, PoseStack pose) {
		pose.mulPose(Axis.YP.rotationDegrees(-fx.getYRot()));
		pose.mulPose(Axis.XP.rotationDegrees(fx.getXRot()));
	}

	/** Gelang persegi yang berongga di tengahnya. */
	private static void ring(PoseStack pose, VertexConsumer out, float r, float y0, float y1, float thick, float alpha) {
		cuboid(pose, out, -r, y0, -r, r, y1, thick - r, alpha);
		cuboid(pose, out, -r, y0, r - thick, r, y1, r, alpha);
		cuboid(pose, out, -r, y0, thick - r, thick - r, y1, r - thick, alpha);
		cuboid(pose, out, r - thick, y0, thick - r, r, y1, r - thick, alpha);
	}

	private static void cuboid(PoseStack pose, VertexConsumer out, float x0, float y0, float z0, float x1, float y1, float z1, float alpha) {
		cuboid(pose, out, x0, y0, z0, x1, y1, z1, alpha, 0, 1);
	}

	/** v0 dan v1: bagian tekstur di sisi atas dan bawah, supaya beberapa balok bisa berbagi satu gambar yang menyambung. */
	private static void cuboid(PoseStack pose, VertexConsumer out, float x0, float y0, float z0, float x1, float y1, float z1, float alpha, float v0, float v1) {
		PoseStack.Pose p = pose.last();
		quad(p, out, alpha, v0, v1, x0, y0, z0, x0, y1, z0, x1, y1, z0, x1, y0, z0);
		quad(p, out, alpha, v0, v1, x0, y0, z1, x0, y1, z1, x1, y1, z1, x1, y0, z1);
		quad(p, out, alpha, v0, v1, x0, y0, z0, x0, y1, z0, x0, y1, z1, x0, y0, z1);
		quad(p, out, alpha, v0, v1, x1, y0, z0, x1, y1, z0, x1, y1, z1, x1, y0, z1);
		quad(p, out, alpha, v0, v1, x0, y0, z0, x0, y0, z1, x1, y0, z1, x1, y0, z0);
		quad(p, out, alpha, v0, v1, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0);
	}

	/** Balok miring dari titik bawah ke titik atas; penampangnya tetap mendatar. */
	private static void prism(PoseStack pose, VertexConsumer out, float x0, float y0, float z0, float x1, float y1, float z1, float r, float alpha) {
		PoseStack.Pose p = pose.last();
		quad(p, out, alpha, 0, 1, x0 - r, y0, z0 - r, x1 - r, y1, z1 - r, x1 + r, y1, z1 - r, x0 + r, y0, z0 - r);
		quad(p, out, alpha, 0, 1, x0 - r, y0, z0 + r, x1 - r, y1, z1 + r, x1 + r, y1, z1 + r, x0 + r, y0, z0 + r);
		quad(p, out, alpha, 0, 1, x0 - r, y0, z0 - r, x1 - r, y1, z1 - r, x1 - r, y1, z1 + r, x0 - r, y0, z0 + r);
		quad(p, out, alpha, 0, 1, x0 + r, y0, z0 - r, x1 + r, y1, z1 - r, x1 + r, y1, z1 + r, x0 + r, y0, z0 + r);
	}

	/** Empat titik berurutan: kiri bawah, kiri atas, kanan atas, kanan bawah. */
	private static void quad(PoseStack.Pose p, VertexConsumer out, float alpha, float v0, float v1, float... c) {
		vertex(p, out, c[0], c[1], c[2], 0, v1, alpha);
		vertex(p, out, c[3], c[4], c[5], 0, v0, alpha);
		vertex(p, out, c[6], c[7], c[8], 1, v0, alpha);
		vertex(p, out, c[9], c[10], c[11], 1, v1, alpha);
	}
}
