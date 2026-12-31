package com.mineadd.client.menu;

import com.mineadd.Mineadd;
import com.mineadd.client.ui.Fonts;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.renderpearl.api.textures.FilterMode;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import org.joml.Matrix3x2f;
import org.joml.Vector2f;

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

	public static Identifier picture(String name) {
		return Mineadd.id("textures/gui/" + name + ".png");
	}

	/** Gambar selebar panggung. shift = geser ke kanan dalam satuan. */
	public void backdrop(GuiGraphicsExtractor g, Identifier picture, float shift, float alpha) {
		picture(g, picture, -BACKDROP / 2 + shift, 0, BACKDROP, HEIGHT, alpha);
	}

	public void picture(GuiGraphicsExtractor g, Identifier picture, float x, float y, float w, float h, float alpha) {
		picture(g, picture, x, y, w, h, 0, 1, alpha);
	}

	/** v0 dan v1: bagian gambar dari atas ke bawah, boleh terbalik. */
	public void picture(GuiGraphicsExtractor g, Identifier picture, float x, float y, float w, float h, float v0, float v1, float alpha) {
		quad(g, picture, x(x), y(y), w * scale, h * scale, v0, v1, alpha);
	}

	/** Segi empat bebas: tampilan bawaan hanya menerima piksel bulat dan sisi tegak. Urutan titiknya kiri atas, kiri bawah, kanan bawah, kanan atas. */
	private record Quad(GuiPipeline pipeline, TextureSetup textureSetup, Matrix3x2f pose, float[] x, float[] y, float v0, float v1, int argb, ScreenRectangle scissorArea, ScreenRectangle bounds) implements GuiElementRenderState {
		static void add(GuiGraphicsExtractor g, Identifier picture, float[] x, float[] y, float v0, float v1, int argb) {
			Matrix3x2f pose = new Matrix3x2f(g.pose());
			float left = Float.MAX_VALUE, top = left, right = -left, bottom = -left;
			for (int i = 0; i < 4; i++) {
				Vector2f at = pose.transformPosition(x[i], y[i], new Vector2f());
				left = Math.min(left, at.x);
				right = Math.max(right, at.x);
				top = Math.min(top, at.y);
				bottom = Math.max(bottom, at.y);
			}
			int x0 = Mth.floor(left), y0 = Mth.floor(top);
			ScreenRectangle bounds = new ScreenRectangle(x0, y0, Mth.ceil(right) - x0, Mth.ceil(bottom) - y0), scissor = g.scissorStack.peek();
			TextureSetup texture = TextureSetup.noTexture();
			if (picture != null) {
				// Diperhalus, karena jarang tepat satu piksel gambar per piksel layar
				texture = TextureSetup.singleTexture(Minecraft.getInstance().getTextureManager().getTexture(picture).textureView(), RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
			}
			g.guiRenderState.addGuiElement(new Quad(picture == null ? GuiPipeline.DEFAULT : GuiPipeline.TEXTURED, texture, pose, x, y, v0, v1, argb, scissor, scissor == null ? bounds : scissor.intersection(bounds)));
		}

		@Override
		public void buildVertices(VertexConsumer out) {
			for (int i = 0; i < 4; i++) {
				out.addVertexWith2DPose(pose, x[i], y[i]);
				if (pipeline == GuiPipeline.TEXTURED) {
					out.setUv(i < 2 ? 0 : 1, i == 0 || i == 3 ? v0 : v1);
				}
				out.setColor(argb);
			}
		}
	}

	private static void quad(GuiGraphicsExtractor g, Identifier picture, float x, float y, float w, float h, float v0, float v1, float alpha) {
		Quad.add(g, picture, new float[] {x, x, x + w, x + w}, new float[] {y, y + h, y + h, y}, v0, v1, ARGB.white(Math.clamp(alpha, 0, 1)));
	}

	/** Gambar persegi yang berputar di titik tengahnya. */
	public void spin(GuiGraphicsExtractor g, Identifier picture, float x, float y, float size, float degrees, float alpha) {
		g.pose().pushMatrix();
		g.pose().translate(x(x), y(y));
		g.pose().rotate(degrees * Mth.DEG_TO_RAD);
		quad(g, picture, -size * scale / 2, -size * scale / 2, size * scale, size * scale, 0, 1, alpha);
		g.pose().popMatrix();
	}

	/** Menutup yang di luar panggung. bar = tebal bar film di dalam panggung, atas dan bawah. */
	public void curtains(GuiGraphicsExtractor g, float bar) {
		int above = Mth.ceil(y(bar)), below = Mth.floor(y(HEIGHT - bar)), left = Mth.ceil(x(-BACKDROP / 2)), right = Mth.floor(x(BACKDROP / 2));
		g.fill(0, 0, width, above, 0xFF000000);
		g.fill(0, below, width, height, 0xFF000000);
		if (left > 0) {
			g.fill(0, 0, left, height, 0xFF000000);
			g.fill(right, 0, width, height, 0xFF000000);
		}
	}

	public void rect(GuiGraphicsExtractor g, float x, float y, float w, float h, int argb) {
		shape(g, x, x + w, y, x, x + w, y + h, argb);
	}

	/** Bingkai setebal thick di luar kotaknya. */
	public void frame(GuiGraphicsExtractor g, float x, float y, float w, float h, float thick, int argb) {
		rect(g, x - thick, y - thick, w + 2 * thick, thick, argb);
		rect(g, x - thick, y + h, w + 2 * thick, thick, argb);
		rect(g, x - thick, y, thick, h, argb);
		rect(g, x + w, y, thick, h, argb);
	}

	/** Trapesium: sisi atas dari x0 sampai x1, sisi bawah dari x2 sampai x3. */
	public void shape(GuiGraphicsExtractor g, float x0, float x1, float y0, float x2, float x3, float y1, int argb) {
		Quad.add(g, null, new float[] {x(x0), x(x2), x(x3), x(x1)}, new float[] {y(y0), y(y1), y(y1), y(y0)}, 0, 0, argb);
	}

	/** Tulisan huruf Mineadd bergaris tepi. align: 0 = mulai di x, 0,5 = di tengah x, 1 = berakhir di x. */
	public void write(GuiGraphicsExtractor g, Component text, float x, float baseline, float size, float align, int argb) {
		Font font = Minecraft.getInstance().font;
		Component named = Fonts.name(text);
		float s = whole(size);
		g.pose().pushMatrix();
		g.pose().translate(snap(x(x) - font.width(named) * s * align), snap(y(baseline)));
		g.pose().scale(s, s);
		Fonts.outlined(g, font, named, 0, 0, argb);
		g.pose().popMatrix();
	}

	/** Lebar tulisan dalam satuan panggung. */
	public float measure(Component text, float size) {
		return Minecraft.getInstance().font.width(Fonts.name(text)) * whole(size) / scale;
	}

	float snap(float v) {
		return Math.round(v * gui) / gui;
	}

	/** Titik melayang: kelopak (naik negatif), kunang-kunang, atau bara. Hanya rumus, jadi tidak ada yang perlu disimpan. */
	public void motes(GuiGraphicsExtractor g, int count, float seconds, float rise, float drift, float size, int argb, float from, float to) {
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
		t = 1 - Math.clamp(t, 0, 1);
		return 1 - t * t * t;
	}
}
