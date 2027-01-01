package com.mineadd.client.menu;

import com.mineadd.Mineadd;
import com.mineadd.client.ui.Fonts;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Axis;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;

/**
 * Panggung menu dan inventori. Semua letak ditulis dalam satuan panggung: tinggi layar selalu {@link #HEIGHT} satuan, x = 0 di tengah.
 * Di layar 1920x991 dengan GUI scale 4, satu satuan = satu piksel tampilan.
 */
public final class Stage {
	/** Latar digambar 2400x991 piksel, 4 piksel per satuan. */
	public static final float HEIGHT = 991 / 4f, BACKDROP = 600;
	/** Lebar yang selalu terlihat. Layar yang lebih sempit dari 16:9 mendapat bar hitam di atas dan bawah. */
	private static final float WIDTH = 424;

	public final int width, height;
	/** Satuan panggung ke piksel tampilan. */
	public final float scale;
	/** Skala tulisan dan ikon, dibulatkan supaya tiap pikselnya tetap utuh di layar. */
	public final float text;
	private final float gui, middle, top;

	public Stage(int width, int height) {
		this.width = width;
		this.height = height;
		gui = (float) Minecraft.getInstance().getWindow().getGuiScale();
		float exactWidth = Minecraft.getInstance().getWindow().getWidth() / gui, exactHeight = Minecraft.getInstance().getWindow().getHeight() / gui;
		scale = Math.min(exactHeight / HEIGHT, exactWidth / WIDTH);
		middle = exactWidth / 2;
		top = (exactHeight - HEIGHT * scale) / 2;
		text = Math.max(1, Mth.floor(scale * gui * 1.05f)) / gui;
	}

	public float x(float x) {
		return middle + x * scale;
	}

	public float y(float y) {
		return top + y * scale;
	}

	/** Kebalikan x dan y, untuk letak mouse. */
	public float stageX(double x) {
		return (float) (x - middle) / scale;
	}

	public float stageY(double y) {
		return (float) (y - top) / scale;
	}

	/** Pembesaran yang diminta, dibulatkan ke piksel layar utuh. */
	public float whole(float size) {
		return Math.max(1, Math.round(size * text * gui)) / gui;
	}

	public static ResourceLocation picture(String name) {
		return Mineadd.id("textures/gui/" + name + ".png");
	}

	/** Gambar selebar panggung. shift = geser ke kanan dalam satuan. */
	public void backdrop(GuiGraphics g, ResourceLocation picture, float shift, float alpha) {
		picture(g, picture, -BACKDROP / 2 + shift, 0, BACKDROP, HEIGHT, alpha);
	}

	public void picture(GuiGraphics g, ResourceLocation picture, float x, float y, float w, float h, float alpha) {
		picture(g, picture, x, y, w, h, 0, 1, alpha);
	}

	/** v0 dan v1: bagian gambar dari atas ke bawah, boleh terbalik. */
	public void picture(GuiGraphics g, ResourceLocation picture, float x, float y, float w, float h, float v0, float v1, float alpha) {
		// Diperhalus, karena jarang tepat satu piksel gambar per piksel layar
		Minecraft.getInstance().getTextureManager().getTexture(picture).setFilter(true, false);
		quad(g, picture, x(x), y(y), w * scale, h * scale, v0, v1, alpha);
	}

	private static void quad(GuiGraphics g, ResourceLocation picture, float x, float y, float w, float h, float v0, float v1, float alpha) {
		g.flush();
		RenderSystem.setShaderTexture(0, picture);
		RenderSystem.setShader(GameRenderer::getPositionTexShader);
		RenderSystem.setShaderColor(1, 1, 1, alpha);
		RenderSystem.enableBlend();
		RenderSystem.defaultBlendFunc();
		Matrix4f m = g.pose().last().pose();
		var buffer = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
		buffer.addVertex(m, x, y, 0).setUv(0, v0);
		buffer.addVertex(m, x, y + h, 0).setUv(0, v1);
		buffer.addVertex(m, x + w, y + h, 0).setUv(1, v1);
		buffer.addVertex(m, x + w, y, 0).setUv(1, v0);
		BufferUploader.drawWithShader(buffer.buildOrThrow());
		RenderSystem.setShaderColor(1, 1, 1, 1);
	}

	/** Gambar persegi yang berputar di titik tengahnya. */
	public void spin(GuiGraphics g, ResourceLocation picture, float x, float y, float size, float degrees, float alpha) {
		g.pose().pushPose();
		g.pose().translate(x(x), y(y), 0);
		g.pose().mulPose(Axis.ZP.rotationDegrees(degrees));
		quad(g, picture, -size * scale / 2, -size * scale / 2, size * scale, size * scale, 0, 1, alpha);
		g.pose().popPose();
	}

	/** Menutup yang di luar panggung. bar = tebal bar film di dalam panggung, atas dan bawah. */
	public void curtains(GuiGraphics g, float bar) {
		int above = Mth.ceil(y(bar)), below = Mth.floor(y(HEIGHT - bar)), left = Mth.ceil(x(-BACKDROP / 2)), right = Mth.floor(x(BACKDROP / 2));
		g.fill(0, 0, width, above, 0xFF000000);
		g.fill(0, below, width, height, 0xFF000000);
		if (left > 0) {
			g.fill(0, 0, left, height, 0xFF000000);
			g.fill(right, 0, width, height, 0xFF000000);
		}
	}

	public void rect(GuiGraphics g, float x, float y, float w, float h, int argb) {
		shape(g, x, x + w, y, x, x + w, y + h, argb);
	}

	/** Bingkai setebal thick di luar kotaknya. */
	public void frame(GuiGraphics g, float x, float y, float w, float h, float thick, int argb) {
		rect(g, x - thick, y - thick, w + 2 * thick, thick, argb);
		rect(g, x - thick, y + h, w + 2 * thick, thick, argb);
		rect(g, x - thick, y, thick, h, argb);
		rect(g, x + w, y, thick, h, argb);
	}

	/** Trapesium: sisi atas dari x0 sampai x1, sisi bawah dari x2 sampai x3. */
	public void shape(GuiGraphics g, float x0, float x1, float y0, float x2, float x3, float y1, int argb) {
		VertexConsumer buffer = g.bufferSource().getBuffer(RenderType.gui());
		Matrix4f m = g.pose().last().pose();
		buffer.addVertex(m, x(x0), y(y0), 0).setColor(argb);
		buffer.addVertex(m, x(x2), y(y1), 0).setColor(argb);
		buffer.addVertex(m, x(x3), y(y1), 0).setColor(argb);
		buffer.addVertex(m, x(x1), y(y0), 0).setColor(argb);
	}

	/** Tulisan huruf Mineadd bergaris tepi. align: 0 = mulai di x, 0,5 = di tengah x, 1 = berakhir di x. */
	public void write(GuiGraphics g, Component text, float x, float baseline, float size, float align, int argb) {
		Font font = Minecraft.getInstance().font;
		Component named = Fonts.name(text);
		float s = whole(size);
		PoseStack pose = g.pose();
		pose.pushPose();
		pose.translate(snap(x(x) - font.width(named) * s * align), snap(y(baseline)), 0);
		pose.scale(s, s, 1);
		Fonts.outlined(g, font, named, 0, 0, argb);
		pose.popPose();
	}

	/** Lebar tulisan dalam satuan panggung. */
	public float measure(Component text, float size) {
		return Minecraft.getInstance().font.width(Fonts.name(text)) * whole(size) / scale;
	}

	float snap(float v) {
		return Math.round(v * gui) / gui;
	}

	/** Titik melayang: kelopak (naik negatif), kunang-kunang, atau bara. Hanya rumus, jadi tidak ada yang perlu disimpan. */
	public void motes(GuiGraphics g, int count, float seconds, float rise, float drift, float size, int argb, float from, float to) {
		for (int i = 0; i < count; i++) {
			float a = Mth.frac(i * 0.618034f + 0.13f), b = Mth.frac(i * 0.381966f + i * i * 0.0137f), pace = 0.6f + 0.8f * Mth.frac(i * 0.2718f);
			float run = Mth.frac(b + seconds * Math.abs(rise) * pace / (to - from));
			float y = rise > 0 ? to - run * (to - from) : from + run * (to - from);
			float x = Mth.frac(a + seconds * drift * pace / 480) * 480 - 240 + Mth.sin(seconds * pace + i) * 6;
			float fade = Math.min(1, Math.min(run, 1 - run) * 8) * (rise > 0 ? 0.55f + 0.45f * Mth.sin(seconds * 3 * pace + i * 2) : 1);
			float s = size * (0.6f + 0.8f * Mth.frac(i * 0.731f));
			int alpha = (int) ((argb >>> 24) * fade);
			if (alpha > 4) {
				rect(g, x, y, s, rise > 0 ? s : s * (0.6f + 0.4f * Mth.abs(Mth.sin(seconds * 2.4f * pace + i))), alpha << 24 | argb & 0xFFFFFF);
			}
		}
	}

	public static float seconds() {
		return Util.getMillis() % 3_600_000 / 1000f;
	}

	public static float ease(float t) {
		t = 1 - Mth.clamp(t, 0, 1);
		return 1 - t * t * t;
	}
}
