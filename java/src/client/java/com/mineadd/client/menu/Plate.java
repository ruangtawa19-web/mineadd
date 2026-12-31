package com.mineadd.client.menu;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/** Tombol datar bergaris tepi untuk semua layar menu. Letaknya dalam satuan panggung. */
class Plate extends AbstractButton {
	private static final int FILL = 0xE0121A36, EDGE = 0xFF3A4A80, LIT = 0xFF1F9E98, LIT_EDGE = 0xFFA0F6E8;
	protected final Stage stage;
	protected float left, top, wide, tall;
	private final float size;
	private final Runnable action;

	Plate(Stage stage, float x, float y, float w, float h, float size, Component text, Runnable action) {
		super(0, 0, 0, 0, text);
		this.stage = stage;
		this.size = size;
		this.action = action;
		place(x, y, w, h);
	}

	/** Tombol selebar tulisannya, berakhir di right. */
	static Plate endingAt(Stage stage, float right, float y, float h, float size, Component text, Runnable action) {
		float w = stage.measure(text, size) + 10;
		return new Plate(stage, right - w, y, w, h, size, text, action);
	}

	void place(float x, float y, float w, float h) {
		left = x;
		top = y;
		wide = w;
		tall = h;
		setRectangle(Mth.ceil(w * stage.scale), Mth.ceil(h * stage.scale), Mth.floor(stage.x(x)), Mth.floor(stage.y(y)));
	}

	@Override
	public void onPress(InputWithModifiers input) {
		action.run();
	}

	@Override
	protected void extractContents(GuiGraphicsExtractor g) {
		boolean lit = isHighlighted();
		stage.frame(g, left, top, wide, tall, 1, lit ? LIT_EDGE : EDGE);
		stage.rect(g, left, top, wide, tall, lit ? LIT : FILL);
		stage.write(g, getMessage(), left + wide / 2, top + tall / 2 + 5 * stage.whole(size) / stage.scale, size, 0.5f, 0xFFFFFFFF);
	}

	@Override
	protected void updateWidgetNarration(NarrationElementOutput output) {
		defaultButtonNarrationText(output);
	}
}
