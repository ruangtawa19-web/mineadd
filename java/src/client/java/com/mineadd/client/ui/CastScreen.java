package com.mineadd.client.ui;

import com.mineadd.Mineadd;
import com.mineadd.magic.Weapon;
import com.mineadd.magic.art.Rank;
import com.mineadd.magic.fuse.Cast;
import com.mineadd.magic.fuse.CastBook;
import com.mineadd.magic.fuse.Difficulty;
import com.mineadd.magic.fuse.Kind;
import com.mineadd.magic.fuse.Practice;
import com.mineadd.magic.fuse.Thing;
import com.mineadd.registry.ModSounds;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;

/** Memasang satu sihir temuan: pilih kategorinya di atas, lalu tempatnya di bawah. */
public final class CastScreen extends Screen {
	private static final int WIDE = 300, TALL = 236, PER_ROW = 4, CELL = 71, CELL_TALL = 24, KINDS = 34, PLACE = 40, PLACE_TALL = 30, PLACES_ROW = 7, PLACES = 170, BAR = 60;
	private static final int GOLD = 0xFFF7DC84, TEXT = 0xFFE6E8F0, DIM = 0xFF9AA2B8, LINE = 0xFF262A39;
	/** Terakhir dipilih, supaya beberapa sihir bisa dipasang berturut-turut. */
	private static Kind kind = Kind.DAMAGE;

	private final Screen parent;
	private final Thing thing;
	private final List<Kind> kinds;

	public CastScreen(Screen parent, Thing thing) {
		super(thing.name());
		this.parent = parent;
		this.thing = thing;
		kinds = Cast.kinds(thing);
	}

	/** Yang terakhir dipilih, atau satu-satunya yang bisa dipakai isi ini. */
	private Kind kind() {
		return kinds.contains(kind) ? kind : kinds.getFirst();
	}

	private int left() {
		return (width - WIDE) / 2;
	}

	private int top() {
		return Math.max(2, (height - TALL) / 2);
	}

	private int kindX(int i) {
		return left() + 8 + i % PER_ROW * CELL;
	}

	private int kindY(int i) {
		return top() + KINDS + i / PER_ROW * CELL_TALL;
	}

	private int placeX(int i) {
		return left() + 10 + i % PLACES_ROW * PLACE;
	}

	private int placeY(int i) {
		return top() + PLACES + i / PLACES_ROW * PLACE_TALL;
	}

	private static boolean within(double mouseX, double mouseY, int x, int y, int wide, int tall) {
		return mouseX >= x && mouseX < x + wide && mouseY >= y && mouseY < y + tall;
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean twice) {
		for (int i = 0; i < kinds.size(); i++) {
			if (event.isLeftMouse() && within(event.x(), event.y(), kindX(i), kindY(i), CELL - 2, CELL_TALL - 2)) {
				kind = kinds.get(i);
				minecraft.player.playSound(ModSounds.KEY, 0.6f, 1.1f);
				return true;
			}
		}
		for (int i = 0; i < Combo.PLACES.length; i++) {
			if ((event.isLeftMouse() || event.isRightMouse()) && within(event.x(), event.y(), placeX(i), placeY(i), PLACE - 2, PLACE_TALL - 2)) {
				Combo.pick(i, event.isRightMouse() ? null : Action.of(new Cast(thing, kind())));
				Combo.save();
				minecraft.player.playSound(event.isRightMouse() ? ModSounds.KEY : ModSounds.READY, 0.6f, 1.3f);
				return true;
			}
		}
		return super.mouseClicked(event, twice);
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (GrimoireScreen.OPEN.matches(event)) {
			onClose();
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor g) {
		super.extractBackground(g);
		g.blitSprite(GuiPipeline.TEXTURED, Mineadd.id("panel"), left(), top(), WIDE, TALL);
	}

	private void box(GuiGraphicsExtractor g, int x, int y, int wide, int tall, boolean on) {
		g.fill(x, y, x + wide, y + tall, on ? 0xE0333A52 : 0xC0141722);
		g.outline(x, y, wide, tall, on ? GOLD : within(g.mouseX(), g.mouseY(), x, y, wide, tall) ? 0xFFFFFFFF : LINE);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g) {
		super.extractRenderState(g);
		Kind now = kind();
		Cast cast = new Cast(thing, now);
		Finds.icon(g, thing, left() + 9, top() + 9, true);
		g.text(font, cast.name(), left() + 30, top() + 8, GOLD);
		g.text(font, stats(cast), left() + 30, top() + 19, DIM);
		int points = Casts.points(cast), level = Practice.level(points), right = left() + WIDE - 12;
		Rank rank = Practice.rank(level);
		Component reached = Component.translatable("mineadd.fuse.use.level", level, rank.name());
		g.text(font, reached, right - font.width(reached), top() + 19, 0xFF000000 | rank.color);
		Component hard = Difficulty.of(cast).title();
		g.text(font, hard, right - font.width(hard), top() + 8, 0xFFFFFFFF);
		g.fill(right - BAR, top() + 29, right, top() + 31, LINE);
		g.fill(right - BAR, top() + 29, right - BAR + Math.round(BAR * Practice.progress(points)), top() + 31, 0xFF000000 | rank.color);
		for (int i = 0; i < kinds.size(); i++) {
			Kind each = kinds.get(i);
			int x = kindX(i), y = kindY(i);
			box(g, x, y, CELL - 2, CELL_TALL - 2, each == now);
			Casts.icon(g, new Cast(thing, each), x + 2, y + 3);
			g.text(font, font.plainSubstrByWidth(each.title().getString(), CELL - 23), x + 20, y + 7, each == now ? GOLD : TEXT);
		}
		Component hint = Difficulty.hint(cast), told = hint == null ? now.description() : Component.empty().append(now.description()).append(". ").append(hint.copy().withColor(Difficulty.of(cast).color));
		g.textWithWordWrap(font, told, left() + 10, top() + KINDS + 3 * CELL_TALL + 2, WIDE - 20, TEXT);
		g.textWithWordWrap(font, Component.translatable("mineadd.fuse.use.help"), left() + 10, top() + PLACES - 22, WIDE - 20, DIM);
		for (int i = 0; i < Combo.PLACES.length; i++) {
			int x = placeX(i), y = placeY(i);
			Action action = Combo.at(Weapon.STAFF, i);
			box(g, x, y, PLACE - 2, PLACE_TALL - 2, Action.of(cast).equals(action));
			if (action != null) {
				action.icon(g, minecraft, x + 11, y + 2);
				if (within(g.mouseX(), g.mouseY(), x, y, PLACE - 2, PLACE_TALL - 2)) {
					g.setTooltipForNextFrame(font, action.title(), g.mouseX(), g.mouseY());
				}
			}
			g.centeredText(font, i < Combo.CHORDS ? Combo.letters(Combo.PLACES[i]) : VitalsHud.quickName(i - Combo.CHORDS), x + PLACE / 2 - 1, y + 19, GOLD);
		}
	}

	/** Hanya yang benar-benar dibayar. */
	private Component stats(Cast cast) {
		CastBook.Bill bill = Casts.bill(minecraft.player, cast);
		List<Component> parts = new ArrayList<>();
		if (bill.mana() > 0) {
			parts.add(Component.translatable("mineadd.fuse.use.mana", bill.mana()));
		}
		if (bill.energy() > 0) {
			parts.add(Component.translatable("mineadd.fuse.use.energy", bill.energy()));
		}
		if (bill.rest() > 0) {
			parts.add(Component.translatable("mineadd.fuse.use.rest", bill.rest() / 20));
		}
		return ComponentUtils.formatList(parts, Component.literal(", "));
	}

	@Override
	public void onClose() {
		minecraft.gui.setScreen(parent);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
