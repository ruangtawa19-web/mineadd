package com.mineadd.client.ui;

import com.mineadd.Mineadd;
import com.mineadd.client.render.DamageNumbers;
import com.mineadd.magic.Skill;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

/** Mengubah gabungan huruf tiap skill. Klik hurufnya untuk menyalakan atau mematikan. */
public final class ComboScreen extends Screen {
	public static final KeyMapping OPEN = new KeyMapping("key.mineadd.combos", GLFW.GLFW_KEY_J, VitalsHud.CATEGORY);
	private static final int ROW = 24, KEY = 18, HALF = 208;

	public ComboScreen() {
		super(Component.translatable("mineadd.combo.title"));
	}

	private int top() {
		return Math.max(34, (height - rows() * ROW) / 2 - 6);
	}

	private static int rows() {
		return (Combo.SKILLS.size() + 1) / 2;
	}

	private int left(int i) {
		return width / 2 + (i < rows() ? -HALF : 4);
	}

	private int y(int i) {
		return top() + i % rows() * ROW;
	}

	@Override
	protected void init() {
		for (int i = 0; i < Combo.SKILLS.size(); i++) {
			Skill skill = Combo.SKILLS.get(i);
			for (int k = 0; k < Combo.LETTERS.length(); k++) {
				int bit = 1 << k;
				boolean on = (Combo.of(skill) & bit) != 0;
				Key key = new Key(left(i) + 204 - (4 - k) * (KEY + 1), y(i) + 2, String.valueOf(Combo.LETTERS.charAt(k)), on, () -> {
					Combo.set(skill, Combo.of(skill) ^ bit);
					rebuildWidgets();
				});
				key.setTooltip(Tooltip.create(Component.translatable("mineadd.skill." + skill.id() + ".desc")));
				addRenderableWidget(key);
			}
		}
		int bottom = top() + rows() * ROW + 16;
		addRenderableWidget(Button.builder(Component.translatable("mineadd.combo.reset"), b -> {
			Combo.reset();
			rebuildWidgets();
		}).bounds(width / 2 - 186, bottom, 120, 20).build());
		addRenderableWidget(Button.builder(Component.translatable("mineadd.combo.numbers", DamageNumbers.enabled ? CommonComponents.OPTION_ON : CommonComponents.OPTION_OFF), b -> {
			DamageNumbers.enabled ^= true;
			rebuildWidgets();
		}).bounds(width / 2 - 60, bottom, 120, 20).build());
		addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, b -> onClose()).bounds(width / 2 + 66, bottom, 120, 20).build());
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
		super.render(g, mouseX, mouseY, partial);
		g.drawCenteredString(font, Fonts.name(title), width / 2, top() - 26, 0xFFF7DC84);
		g.drawCenteredString(font, Component.translatable("mineadd.combo.help", VitalsHud.HOLD.getTranslatedKeyMessage()), width / 2, top() - 13, 0xFF9AA2B8);
		if (top() + rows() * ROW + 50 < height) {
			g.drawCenteredString(font, Component.translatable("mineadd.craft.combo", VitalsHud.HOLD.getTranslatedKeyMessage()), width / 2, top() + rows() * ROW + 40, 0xFFB9A2E8);
		}
		boolean wrong = false;
		for (int i = 0; i < Combo.SKILLS.size(); i++) {
			Skill skill = Combo.SKILLS.get(i);
			int x = left(i), y = y(i), bits = Combo.of(skill);
			boolean twin = Combo.SKILLS.stream().anyMatch(s -> s != skill && bits != 0 && Combo.of(s) == bits), lone = Integer.bitCount(bits) == 1;
			wrong |= twin || lone;
			g.blitSprite(Mineadd.id("skill/" + skill.id()), x, y + 3, 16, 16);
			g.drawString(font, Component.translatable("mineadd.skill." + skill.id()), x + 21, y + 7, twin || lone ? 0xFFF4715C : bits == 0 ? 0xFF5A6078 : 0xFFE6E8F0);
		}
		if (wrong) {
			g.drawCenteredString(font, Component.translatable("mineadd.combo.wrong"), width / 2, top() + rows() * ROW + 3, 0xFFF4715C);
		}
	}

	/** Satu tutup tombol keyboard: emas = bagian dari kombonya. */
	private static final class Key extends AbstractButton {
		private final boolean on;
		private final Runnable press;

		Key(int x, int y, String letter, boolean on, Runnable press) {
			super(x, y, KEY, KEY, Component.literal(letter));
			this.on = on;
			this.press = press;
		}

		@Override
		public void onPress() {
			press.run();
		}

		@Override
		protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partial) {
			int x = getX(), y = getY();
			g.fill(x, y, x + KEY, y + KEY, isHoveredOrFocused() ? 0xFFFFFFFF : 0xFF0B0C12);
			g.fill(x + 1, y + 1, x + KEY - 1, y + KEY - 1, on ? 0xFF8A5A2B : 0xFF171A26);
			g.fill(x + 1, y + 1, x + KEY - 1, y + KEY - 3, on ? 0xFFE0B04E : 0xFF262A39);
			g.drawString(Minecraft.getInstance().font, getMessage(), x + 6, y + 4, on ? 0xFF2A1A08 : 0xFF6A7090, false);
		}

		@Override
		protected void updateWidgetNarration(NarrationElementOutput out) {
			defaultButtonNarrationText(out);
		}
	}

	@Override
	public void onClose() {
		Combo.save();
		super.onClose();
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
