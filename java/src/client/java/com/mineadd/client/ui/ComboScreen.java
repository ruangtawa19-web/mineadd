package com.mineadd.client.ui;

import net.minecraft.client.input.MouseButtonEvent;
import com.mineadd.client.render.DamageNumbers;
import com.mineadd.client.render.GradeTag;
import com.mineadd.client.sound.Backsound;
import com.mineadd.magic.Weapon;
import com.mineadd.magic.fuse.Difficulty;
import java.util.Locale;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import com.mojang.blaze3d.platform.InputConstants;

/** Memilih skill untuk tiap gabungan huruf dan tombol cepat: klik tempatnya di kiri, lalu skillnya di kanan. */
public final class ComboScreen extends Screen {
	public static final KeyMapping OPEN = new KeyMapping("key.mineadd.combos", InputConstants.KEY_J, VitalsHud.CATEGORY);
	private static final int ROWS = 7, ROW = 21, CELL = 138, LIST = CELL * 2 + 8, PER_ROW = 6, TILE = 24, WIDTH = LIST + PER_ROW * TILE;

	private int chosen;

	public ComboScreen() {
		super(Component.translatable("mineadd.combo.title"));
	}

	private int left() {
		return (width - WIDTH) / 2;
	}

	private int top() {
		return Math.max(32, (height - ROWS * ROW - 28) / 2);
	}

	private int placeX(int i) {
		return left() + i / ROWS * CELL;
	}

	private int placeY(int i) {
		return top() + i % ROWS * ROW;
	}

	private int placeAt(double x, double y) {
		for (int i = 0; i < Combo.PLACES.length; i++) {
			if (x >= placeX(i) && x < placeX(i) + CELL - 3 && y >= placeY(i) && y < placeY(i) + ROW - 1) {
				return i;
			}
		}
		return -1;
	}

	/** @return null kalau tidak di atas skill mana pun */
	private Action skillAt(double x, double y) {
		int column = Mth.floor((x - left() - LIST) / TILE), row = Mth.floor((y - top()) / TILE), i = row * PER_ROW + column;
		return column < 0 || column >= PER_ROW || row < 0 || i >= Action.ALL.size() ? null : Action.ALL.get(i);
	}

	@Override
	protected void init() {
		int y = top() + ROWS * ROW + 6, each = WIDTH / 5;
		button(0, each, y, Component.translatable("mineadd.combo.reset"), Combo::reset);
		button(1, each, y, Component.translatable("mineadd.combo.numbers", state(DamageNumbers.enabled)), () -> DamageNumbers.enabled ^= true);
		button(2, each, y, Component.translatable("mineadd.combo.quick", state(Combo.quick)), () -> Combo.quick ^= true)
				.setTooltip(Tooltip.create(Component.translatable("mineadd.combo.quick.desc", VitalsHud.HOLD.getTranslatedKeyMessage())));
		button(3, each, y, Component.translatable("mineadd.combo.music", state(Backsound.enabled)), () -> Backsound.enabled ^= true)
				.setTooltip(Tooltip.create(Component.translatable("mineadd.combo.music.desc")));
		addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, b -> onClose()).bounds(left() + 4 * each, y, each - 4, 20).build());
		addRenderableWidget(Button.builder(Component.translatable("mineadd.combo.grades", state(GradeTag.enabled)), b -> {
			GradeTag.enabled ^= true;
			rebuildWidgets();
		}).bounds(left() + 4, Math.max(1, top() - 32), 104, 16).build()).setTooltip(Tooltip.create(Component.translatable("mineadd.combo.grades.desc")));
		addRenderableWidget(Button.builder(Component.translatable("mineadd.fuse.ease", Component.translatable("mineadd.fuse.ease." + Casts.ease.name().toLowerCase(Locale.ROOT))), b -> {
			Casts.ease = Difficulty.Ease.values()[(Casts.ease.ordinal() + 1) % Difficulty.Ease.values().length];
			rebuildWidgets();
		}).bounds(left() + WIDTH - 180, Math.max(1, top() - 32), 88, 16).build()).setTooltip(Tooltip.create(Component.translatable("mineadd.fuse.ease.desc")));
		addRenderableWidget(Button.builder(Component.translatable("mineadd.art.open"), b -> minecraft.gui.setScreen(new ArtScreen(this))).bounds(left() + WIDTH - 88, Math.max(1, top() - 32), 84, 16).build());
		addRenderableWidget(Button.builder(Component.translatable("mineadd.combo.grimoire"), b -> minecraft.gui.setScreen(new GrimoireScreen())).bounds(left() + LIST, top() + ROWS * ROW - 20, PER_ROW * TILE - 2, 18).build());
	}

	private Button button(int i, int each, int y, Component text, Runnable press) {
		return addRenderableWidget(Button.builder(text, b -> {
			press.run();
			rebuildWidgets();
		}).bounds(left() + i * each, y, each - 4, 20).build());
	}

	private static Component state(boolean on) {
		return on ? CommonComponents.OPTION_ON : CommonComponents.OPTION_OFF;
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean twice) {
		double x = event.x(), y = event.y();
		int place = placeAt(x, y);
		Action skill = skillAt(x, y);
		if (place >= 0) {
			chosen = place;
			if (event.isRightMouse()) {
				Combo.pick(place, null);
			}
		} else if (skill != null) {
			Combo.pick(chosen, skill);
		} else {
			return super.mouseClicked(event, twice);
		}
		minecraft.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK, 1, 0.25f));
		return true;
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g) {
		int mouseX = g.mouseX(), mouseY = g.mouseY();
		super.extractRenderState(g);
		g.centeredText(font, Fonts.name(title), width / 2, top() - 27, 0xFFF7DC84);
		g.centeredText(font, Component.translatable("mineadd.combo.help"), width / 2, top() - 13, 0xFF9AA2B8);
		int over = placeAt(mouseX, mouseY);
		for (int i = 0; i < Combo.PLACES.length; i++) {
			int x = placeX(i), y = placeY(i);
			Action action = Combo.at(Weapon.STAFF, i);
			g.fill(x, y, x + CELL - 3, y + ROW - 1, i == chosen ? 0xE0333A52 : 0xC0141722);
			g.outline(x, y, CELL - 3, ROW - 1, i == chosen ? 0xFFF7DC84 : i == over ? 0xFFFFFFFF : 0xFF262A39);
			if (i < Combo.CHORDS) {
				ComboHud.letters(g, x + 13, y + 3, Combo.PLACES[i], 0);
			} else {
				g.fill(x + 5, y + 3, x + 21, y + 17, 0xFF8A5A2B);
				g.fill(x + 5, y + 3, x + 21, y + 15, 0xFFE0B04E);
				String key = VitalsHud.quickName(i - Combo.CHORDS);
				g.text(font, key, x + 13 - font.width(key) / 2, y + 5, 0xFF2A1A08, false);
			}
			if (action != null) {
				action.icon(g, minecraft, x + 24, y + 2);
			}
			String name = (action == null ? Component.translatable("mineadd.combo.empty") : action.title()).getString();
			g.text(font, font.plainSubstrByWidth(name, CELL - 45), x + 42, y + 6, action == null ? 0xFF5A6078 : 0xFFE6E8F0);
		}
		Action current = Combo.at(Weapon.STAFF, chosen), hovered = skillAt(mouseX, mouseY);
		for (int i = 0; i < Action.ALL.size(); i++) {
			Action action = Action.ALL.get(i);
			int x = left() + LIST + i % PER_ROW * TILE, y = top() + i / PER_ROW * TILE;
			g.fill(x, y, x + TILE - 2, y + TILE - 2, action.equals(current) ? 0xE0333A52 : 0xC0141722);
			g.outline(x, y, TILE - 2, TILE - 2, action.equals(current) ? 0xFFF7DC84 : action.equals(hovered) ? 0xFFFFFFFF : action.skill() == null ? 0xFF6A4AA8 : 0xFF262A39);
			action.icon(g, minecraft, x + 3, y + 3);
		}
		Action told = hovered != null ? hovered : over >= 0 ? Combo.at(Weapon.STAFF, over) : current;
		if (told != null) {
			int x = left() + LIST, y = top() + Mth.positiveCeilDiv(Action.ALL.size(), PER_ROW) * TILE + 5;
			g.text(font, font.plainSubstrByWidth(told.title().getString(), PER_ROW * TILE), x, y, 0xFFF7DC84);
			g.textWithWordWrap(font, told.description(), x, y + 12, PER_ROW * TILE, 0xFFB4BACB);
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
