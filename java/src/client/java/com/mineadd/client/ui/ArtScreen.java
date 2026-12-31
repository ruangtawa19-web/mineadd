package com.mineadd.client.ui;

import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.gui.GuiPipeline;
import com.mineadd.Mineadd;
import com.mineadd.item.gear.Gear;
import com.mineadd.magic.Wands;
import com.mineadd.magic.Weapon;
import com.mineadd.magic.art.Area;
import com.mineadd.magic.art.Art;
import com.mineadd.magic.art.Form;
import com.mineadd.magic.art.Rank;
import com.mineadd.magic.craft.CraftContent;
import com.mineadd.magic.craft.ElementFx;
import com.mineadd.registry.ModItems;
import com.mineadd.registry.ModParticles.Element;
import com.mineadd.registry.ModSounds;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import com.mojang.blaze3d.platform.InputConstants;

/** Buku Jurus: pilih senjata, elemen, lalu bentuknya menurut jenis jangkauan; di kanan keterangannya dan tempat memasangnya. */
public final class ArtScreen extends Screen {
	public static final KeyMapping OPEN = new KeyMapping("key.mineadd.arts", InputConstants.KEY_U, VitalsHud.CATEGORY);
	private static final int WIDE = 416, TALL = 232, LEFT = 222, CELL = 20, TAB = 19, GOLD = 0xFFF7DC84, TEXT = 0xFFE6E8F0, DIM = 0xFF9AA2B8, LINE = 0xFF262A39;
	private static final int PLACE = 26, PLACE_TALL = 30, PER_ROW = 7, ROW = 21, ROWS = 9;
	private static final List<Weapon> TABS = List.of(Weapon.STAFF, Weapon.SWORD, Weapon.GREATSWORD, Weapon.DAGGER, Weapon.AXE, Weapon.HAMMER, Weapon.SPEAR, Weapon.SCYTHE, Weapon.BOW, Weapon.CROSSBOW);

	/** Kotak yang bisa diklik; disusun ulang tiap kali pilihannya berubah. */
	private record Spot(int x, int y, int wide, int tall, Component tip, Consumer<Boolean> press) {
		boolean holds(double mouseX, double mouseY) {
			return mouseX >= x && mouseX < x + wide && mouseY >= y && mouseY < y + tall;
		}
	}

	/** Terakhir dibuka, supaya layar ini kembali ke tempat yang sama. */
	private static Art shown = new Art(Form.BOLT, Element.FIRE);
	private final Screen parent;
	private final List<Spot> spots = new ArrayList<>();
	private boolean mine;
	private int scroll;

	public ArtScreen(Screen parent) {
		super(Component.translatable("mineadd.art.title"));
		this.parent = parent;
	}

	private static Item icon(Weapon weapon) {
		return switch (weapon) {
			case STAFF -> ModItems.WAND_BEGINNER;
			case SWORD -> Items.IRON_SWORD;
			case GREATSWORD -> Gear.EMBER_GREATSWORD;
			case DAGGER -> Gear.AZURE_DAGGER;
			case AXE -> Items.IRON_AXE;
			case HAMMER -> Gear.WARDEN_HAMMER;
			case SPEAR -> Gear.THORN_SPEAR;
			case SCYTHE -> Gear.UMBRA_SCYTHE;
			case BOW -> Items.BOW;
			case CROSSBOW -> Items.CROSSBOW;
		};
	}

	private int left() {
		return (width - WIDE) / 2;
	}

	private int top() {
		return Math.max(2, (height - TALL) / 2);
	}

	@Override
	protected void init() {
		Weapon held = Weapon.of(minecraft.player.getMainHandItem());
		if (held != null && held != shown.form().weapon && spots.isEmpty()) {
			show(first(held));
		}
		arrange();
	}

	/** Bentuk pertama senjata itu, dengan elemen yang sedang dipilih kalau bisa. */
	private static Art first(Weapon weapon) {
		Form form = weapon == Weapon.STAFF ? Form.BOLT : Form.of(weapon).getFirst();
		Element element = form.allows(shown.first()) ? shown.first() : form.spell() ? Element.FIRE : Element.STEEL;
		return new Art(form, element);
	}

	private void show(Art art) {
		shown = art;
	}

	private void spot(int x, int y, int wide, int tall, Component tip, Consumer<Boolean> press) {
		spots.add(new Spot(x, y, wide, tall, tip, press));
	}

	private static Component weapon(Weapon weapon) {
		return Component.translatable("mineadd.weapon." + weapon.id());
	}

	static Component area(Area area) {
		return Component.translatable("mineadd.area." + area.id());
	}

	private List<Element> elements() {
		return List.of(Element.values()).stream().filter(shown.form()::allows).toList();
	}

	/** Pasangan yang bisa digabung dengan elemen pertama yang dipilih. */
	private List<Art> fusions() {
		Element base = base();
		return Art.FUSIONS.stream().filter(pair -> pair.contains(base)).map(pair -> {
			EnumSet<Element> other = EnumSet.copyOf(pair);
			other.remove(base);
			return new Art(shown.form(), base, other.iterator().next());
		}).toList();
	}

	/** Elemen yang ditekan pemain; pada gabungan urutannya bisa tertukar, jadi disimpan sendiri. */
	private Element base = shown.first();

	private Element base() {
		return base == shown.first() || base == shown.second() ? base : shown.first();
	}

	private void arrange() {
		spots.clear();
		int x = left() + 8, y = top() + 6;
		for (int i = 0; i < TABS.size(); i++) {
			Weapon weapon = TABS.get(i);
			spot(x + i * TAB, y, CELL - 1, CELL - 1, weapon == Weapon.STAFF ? Component.translatable("mineadd.craft.kind.spell") : weapon(weapon), right -> {
				mine = false;
				if (shown.form().weapon != weapon) {
					show(first(weapon));
				}
			});
		}
		spot(x + TABS.size() * TAB, y, CELL - 1, CELL - 1, Component.translatable("mineadd.art.mine"), right -> {
			mine = true;
			scroll = 0;
		});
		if (mine) {
			List<Art> all = Arts.mine();
			for (int i = 0; i < ROWS && i + scroll < all.size(); i++) {
				Art art = all.get(i + scroll);
				spot(x, y + 24 + i * ROW, LEFT - 16, ROW - 1, null, right -> show(art));
			}
		} else {
			List<Element> elements = elements();
			for (int i = 0; i < elements.size(); i++) {
				Element element = elements.get(i);
				Component name = Component.translatable("mineadd.element." + id(element)).append("\n").append(Component.translatable("mineadd.element." + id(element) + ".desc").withColor(DIM));
				spot(x + i * 17, y + 24, 16, 16, name, right -> {
					base = element;
					show(new Art(shown.form(), element));
				});
			}
			if (shown.form().spell()) {
				List<Art> fusions = fusions();
				for (int i = 0; i < fusions.size(); i++) {
					Art art = fusions.get(i);
					spot(x + 62 + i * 72, y + 43, 70, 14, null, right -> show(art.equals(shown) ? new Art(art.form(), base()) : art));
				}
			}
			for (Area area : Area.values()) {
				List<Form> forms = forms(area);
				for (int i = 0; i < forms.size(); i++) {
					Form form = forms.get(i);
					spot(x + 62 + i * CELL, forms(area.ordinal()), CELL - 1, CELL - 1, Component.translatable("mineadd.form." + form.id()), right -> show(new Art(form, shown.first(), shown.second())));
				}
			}
		}
		for (int i = 0; i < Combo.PLACES.length; i++) {
			int place = i;
			spot(left() + LEFT + 4 + i % PER_ROW * PLACE, top() + TALL - 2 * PLACE_TALL - 5 + i / PER_ROW * PLACE_TALL, PLACE - 1, PLACE_TALL - 1, null, right -> {
				Combo.pick(shown.form().weapon, place, right ? null : Action.of(shown));
				Combo.save();
			});
		}
	}

	private int forms(int row) {
		return top() + 68 + row * (CELL + 6);
	}

	private static List<Form> forms(Area area) {
		return Form.of(shown.form().weapon).stream().filter(f -> f.area == area).toList();
	}

	private static String id(Element element) {
		return element.name().toLowerCase(java.util.Locale.ROOT);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean twice) {
		double x = event.x(), y = event.y();
		for (Spot spot : spots) {
			if ((event.isLeftMouse() || event.isRightMouse()) && spot.holds(x, y)) {
				spot.press.accept(event.isRightMouse());
				minecraft.player.playSound(ModSounds.KEY, 0.6f, 1.1f);
				arrange();
				return true;
			}
		}
		return super.mouseClicked(event, twice);
	}

	@Override
	public boolean mouseScrolled(double x, double y, double sideways, double amount) {
		if (mine) {
			scroll = Math.clamp(scroll - (int) Math.signum(amount), 0, Math.max(0, Arts.mine().size() - ROWS));
			arrange();
		}
		return true;
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (OPEN.matches(event)) {
			onClose();
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor g) {
		int mouseX = g.mouseX(), mouseY = g.mouseY();
		super.extractBackground(g);
		g.blitSprite(GuiPipeline.TEXTURED, Mineadd.id("panel"), left(), top(), WIDE, TALL);
		g.fill(left() + LEFT - 4, top() + 8, left() + LEFT - 3, top() + TALL - 8, 0xFF343A4D);
	}

	private void box(GuiGraphicsExtractor g, int x, int y, int wide, int tall, boolean on, int mouseX, int mouseY) {
		boolean over = mouseX >= x && mouseX < x + wide && mouseY >= y && mouseY < y + tall;
		g.fill(x, y, x + wide, y + tall, on ? 0xE0333A52 : 0xC0141722);
		g.outline(x, y, wide, tall, on ? GOLD : over ? 0xFFFFFFFF : LINE);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g) {
		int mouseX = g.mouseX(), mouseY = g.mouseY();
		super.extractRenderState(g);
		int x = left() + 8, y = top() + 6;
		for (int i = 0; i < TABS.size(); i++) {
			box(g, x + i * TAB, y, CELL - 1, CELL - 1, !mine && shown.form().weapon == TABS.get(i), mouseX, mouseY);
			g.item(icon(TABS.get(i)).getDefaultInstance(), x + i * TAB + 1, y + 1);
		}
		box(g, x + TABS.size() * TAB, y, CELL - 1, CELL - 1, mine, mouseX, mouseY);
		g.item(Items.WRITTEN_BOOK.getDefaultInstance(), x + TABS.size() * TAB + 1, y + 1);
		if (mine) {
			mine(g, x, y + 24, mouseX, mouseY);
		} else {
			choices(g, x, y + 24, mouseX, mouseY);
		}
		details(g, left() + LEFT + 4, top() + 8);
		places(g, mouseX, mouseY);
		for (Spot spot : spots) {
			if (spot.tip != null && spot.holds(mouseX, mouseY)) {
				g.setTooltipForNextFrame(font, font.split(spot.tip, 180), mouseX, mouseY);
			}
		}
	}

	private void choices(GuiGraphicsExtractor g, int x, int y, int mouseX, int mouseY) {
		List<Element> elements = elements();
		for (int i = 0; i < elements.size(); i++) {
			Element element = elements.get(i);
			int at = x + i * 17;
			boolean on = element == shown.first() || element == shown.second();
			g.blitSprite(GuiPipeline.TEXTURED, Mineadd.id("craft/element/" + id(element)), at, y, 16, 16);
			if (on) {
				g.fill(at + 1, y + 17, at + 15, y + 18, GOLD);
			}
		}
		if (shown.form().spell()) {
			g.text(font, Component.translatable("mineadd.art.second"), x, y + 22, DIM);
			List<Art> fusions = fusions();
			for (int i = 0; i < fusions.size(); i++) {
				Art art = fusions.get(i);
				int at = x + 62 + i * 72;
				box(g, at, y + 19, 70, 14, art.equals(shown), mouseX, mouseY);
				Element other = art.first() == base() ? art.second() : art.first();
				g.centeredText(font, font.plainSubstrByWidth(art.elements().getString(), 66), at + 35, y + 22, bright(other));
			}
		} else if (shown.form().weapon != Weapon.STAFF) {
			g.text(font, weapon(shown.form().weapon), x, y + 22, DIM);
		}
		for (Area area : Area.values()) {
			List<Form> forms = forms(area);
			int row = forms(area.ordinal());
			int line = row + 6 - (font.split(area(area), 58).size() - 1) * 5;
			for (FormattedCharSequence text : font.split(area(area), 58)) {
				g.text(font, text, x, line, forms.isEmpty() ? 0xFF4A526A : TEXT);
				line += 10;
			}
			for (int i = 0; i < forms.size(); i++) {
				Art art = new Art(forms.get(i), shown.first(), shown.second());
				int at = x + 62 + i * CELL;
				box(g, at, row, CELL - 1, CELL - 1, forms.get(i) == shown.form(), mouseX, mouseY);
				Arts.icon(g, art, at + 1, row + 1);
				if (Arts.rank(art) != Rank.D) {
					g.fill(at + 1, row + CELL - 1, at + CELL - 2, row + CELL, 0xFF000000 | Arts.rank(art).color);
				}
			}
		}
	}

	private static int bright(Element element) {
		return 0xFF000000 | ElementFx.of(element).color;
	}

	private void mine(GuiGraphicsExtractor g, int x, int y, int mouseX, int mouseY) {
		List<Art> all = Arts.mine();
		if (all.isEmpty()) {
			g.textWithWordWrap(font, Component.translatable("mineadd.art.empty"), x, y + 4, LEFT - 20, DIM);
			g.textWithWordWrap(font, Component.translatable("mineadd.art.rule"), x, y + 30, LEFT - 20, DIM);
			return;
		}
		for (int i = 0; i < ROWS && i + scroll < all.size(); i++) {
			Art art = all.get(i + scroll);
			int row = y + i * ROW;
			box(g, x, row, LEFT - 16, ROW - 1, art.equals(shown), mouseX, mouseY);
			Arts.icon(g, art, x + 2, row + 2);
			g.text(font, font.plainSubstrByWidth(art.name().getString(), LEFT - 64), x + 22, row + 6, TEXT);
			String rank = Arts.rank(art).name();
			g.text(font, rank, x + LEFT - 20 - font.width(rank), row + 6, 0xFF000000 | Arts.rank(art).color);
		}
	}

	private void details(GuiGraphicsExtractor g, int x, int y) {
		Form form = shown.form();
		Rank rank = Arts.rank(shown), next = rank.next();
		int room = WIDE - LEFT - 14;
		g.blitSprite(GuiPipeline.TEXTURED, Mineadd.id("skill/slot_ready"), x, y, 22, 22);
		Arts.icon(g, shown, x + 3, y + 3);
		g.text(font, font.plainSubstrByWidth(shown.name().getString(), room - 27), x + 27, y + 2, bright(shown.first()));
		g.text(font, font.plainSubstrByWidth(weapon(form.weapon).getString() + ", " + area(form.area).getString(), room - 27), x + 27, y + 13, DIM);
		int line = y + 28;
		for (FormattedCharSequence text : font.split(Component.translatable("mineadd.form." + form.id() + ".desc"), room).stream().limit(3).toList()) {
			g.text(font, text, x, line, TEXT);
			line += 10;
		}
		line = y + 61;
		float wand = form.spell() ? Wands.power(minecraft.player, shown.first(), shown.second()) : 1;
		int cost = form.spell() ? Arts.mana(minecraft.player, shown) : Arts.energy(minecraft.player, shown);
		g.text(font, Component.translatable("mineadd.art.damage", CraftContent.number(form.damage() * rank.damage * wand)), x, line, TEXT);
		g.text(font, Component.translatable(form.spell() ? "mineadd.art.mana" : "mineadd.art.energy", cost), x + room / 2, line, form.spell() ? 0xFF7CC4F6 : 0xFF8BE08A);
		line += 11;
		String effects = String.join(", ", shown.effects().stream().map(e -> Component.translatable("mineadd.extra." + e.id()).getString()).toList());
		g.text(font, font.plainSubstrByWidth(effects, room), x, line, DIM);
		line += 14;
		int color = 0xFF000000 | rank.color;
		g.pose().pushMatrix();
		g.pose().translate(x, line);
		g.pose().scale(2, 2);
		g.text(font, rank.name(), 0, 0, color);
		g.pose().popMatrix();
		int from = x + 44, wide = room - 44;
		g.fill(from, line + 2, from + wide, line + 7, 0xFF0B0C12);
		float part = next == null ? 1 : (Arts.uses(shown) - rank.need) / (float) (next.need - rank.need);
		g.fill(from + 1, line + 3, from + 1 + Math.round((wide - 2) * Math.clamp(part, 0, 1)), line + 6, color);
		Component told = next == null ? Component.translatable("mineadd.art.max") : Component.translatable("mineadd.art.next", Arts.uses(shown) - rank.need, next.need - rank.need, next.name());
		g.text(font, told, from, line + 10, DIM);
		if (next != null) {
			g.text(font, Component.translatable("mineadd.art.foe", rank.foe), x, line + 21, DIM);
		}
	}

	private void places(GuiGraphicsExtractor g, int mouseX, int mouseY) {
		int x = left() + LEFT + 4, y = top() + TALL - 2 * PLACE_TALL - 5;
		g.text(font, Component.translatable("mineadd.art.set"), x, y - 11, DIM);
		for (int i = 0; i < Combo.PLACES.length; i++) {
			Action action = Combo.at(shown.form().weapon, i);
			int at = x + i % PER_ROW * PLACE, row = y + i / PER_ROW * PLACE_TALL;
			box(g, at, row, PLACE - 1, PLACE_TALL - 1, Action.of(shown).equals(action), mouseX, mouseY);
			if (action != null) {
				action.icon(g, minecraft, at + 4, row + 2);
			}
			String key = i < Combo.CHORDS ? Combo.letters(Combo.PLACES[i]) : VitalsHud.quickName(i - Combo.CHORDS);
			g.centeredText(font, key, at + 13, row + 19, GOLD);
			if (action != null && mouseX >= at && mouseX < at + PLACE - 1 && mouseY >= row && mouseY < row + PLACE_TALL - 1) {
				g.setTooltipForNextFrame(font, action.title(), mouseX, mouseY);
			}
		}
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
