package com.mineadd.client.ui;

import com.mineadd.Mineadd;
import com.mineadd.magic.fuse.Cast;
import com.mineadd.magic.fuse.Grimoire;
import com.mineadd.magic.fuse.Grimoire.Found;
import com.mineadd.magic.fuse.Thing;
import com.mineadd.registry.ModSounds;
import com.mojang.blaze3d.platform.InputConstants;
import java.text.DateFormat;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.Deque;
import java.util.List;
import java.util.Locale;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/** Grimoire: di kiri meja tempat dua benda ditumpuk jadi satu, di kanan semua yang sudah ditemukan. Hasilnya diputuskan server. */
public final class GrimoireScreen extends Screen {
	/** G di berkas prompt sudah dipakai tombol cepat. */
	public static final KeyMapping OPEN = new KeyMapping("key.mineadd.grimoire", InputConstants.KEY_I, VitalsHud.CATEGORY);
	private static final int WIDE = 416, TALL = 232, TABLE = 246, ROW = 18, ROWS = 8, CHIP = 20, MOST = 40;
	private static final int GOLD = 0xFFF7DC84, TEXT = 0xFFE6E8F0, DIM = 0xFF9AA2B8, LINE = 0xFF262A39, RED = 0xFFFF7A6B;
	/** Lama dua benda saling mendekat, dan lama tulisan penemuan tampil, dalam tick. */
	private static final int PULL = 7, BANNER = 50;

	private enum Tab {
		SPELL(Thing.all(true).stream().filter(t -> !t.isUltimate()).toList()), ULTIMATE(Thing.all(true).stream().filter(Thing::isUltimate).toList()),
		SKILL(Thing.all(false)), COMBO(Thing.combos());

		final List<Thing> all;

		Tab(List<Thing> all) {
			this.all = all;
		}

		Component title() {
			return Component.translatable("mineadd.fuse.tab." + name().toLowerCase(Locale.ROOT));
		}
	}

	private enum Sort { NEWEST, NAME, SIZE }

	/** Benda di atas meja; letaknya dari pojok kiri atas meja. */
	private static final class Chip {
		final Thing thing;
		double x, y;
		boolean busy;
		int shake, age;

		Chip(Thing thing, double x, double y) {
			this.thing = thing;
			this.x = x;
			this.y = y;
		}
	}

	/** Gabungan yang sudah diminta ke server. */
	private static final class Fusing {
		final Chip a, b;
		int age;
		Grimoire.Answer answer;

		Fusing(Chip a, Chip b) {
			this.a = a;
			this.b = b;
		}
	}

	private static final List<Chip> CHIPS = new ArrayList<>();
	/** Server menjawab menurut urutan permintaannya. */
	private static final Deque<Fusing> WAITING = new ArrayDeque<>();
	private static Tab tab = Tab.SPELL;
	private static Sort sort = Sort.NEWEST;

	private final List<Thing> shown = new ArrayList<>();
	private int version = -1, scroll, total;
	/** Baris yang dipilih dengan papan ketik, -1 = tidak ada. */
	private int cursor = -1;
	private EditBox search;
	/** Yang diklik lebih dulu dan menunggu pasangannya. */
	private Chip picked, dragged;
	private boolean moved;
	private Component message;
	private Thing banner;
	private int bannerAge = BANNER, messageAge;

	public GrimoireScreen() {
		super(Component.translatable("mineadd.fuse.title"));
	}

	static void forget() {
		CHIPS.clear();
		WAITING.clear();
	}

	static void answer(Grimoire.Answer answer) {
		WAITING.stream().filter(f -> f.answer == null).findFirst().ifPresent(f -> f.answer = answer);
	}

	private int left() {
		return (width - WIDE) / 2;
	}

	private int top() {
		return Math.max(2, (height - TALL) / 2);
	}

	private int tableX() {
		return left() + 7;
	}

	private int tableY() {
		return top() + 20;
	}

	private int tableTall() {
		return TALL - 27;
	}

	private int listX() {
		return left() + TABLE + 14;
	}

	private int listWide() {
		return WIDE - TABLE - 21;
	}

	private int listY() {
		return top() + 78;
	}

	private int wide(Thing thing) {
		return Math.min(22 + font.width(thing.name()) + 4, 130);
	}

	@Override
	protected void init() {
		String before = search == null ? "" : search.getValue();
		search = new EditBox(font, listX(), top() + 42, listWide(), 14, Component.translatable("mineadd.fuse.search"));
		search.setHint(Component.translatable("mineadd.fuse.search").withColor(DIM));
		search.setValue(before);
		search.setResponder(text -> refresh());
		addRenderableWidget(search);
		refresh();
	}

	/** Yang sudah ditemukan dulu, lalu bayangan yang bahannya sudah dipunyai. */
	private void refresh() {
		version = Finds.version();
		String query = search.getValue().toLowerCase(Locale.ROOT).strip();
		Comparator<Thing> name = Comparator.comparing(t -> t.name().getString());
		Comparator<Thing> size = Comparator.comparingInt(t -> t.atoms().size());
		Comparator<Thing> order = switch (sort) {
			case NEWEST -> Comparator.<Thing>comparingLong(t -> Finds.get(t) == null ? 0 : -Finds.get(t).at());
			case NAME -> name;
			case SIZE -> size.thenComparing(name);
		};
		List<Thing> found = tab.all.stream().filter(Finds::has).toList();
		total = found.size();
		shown.clear();
		shown.addAll(found.stream().filter(t -> t.name().getString().toLowerCase(Locale.ROOT).contains(query)).sorted(order).toList());
		if (query.isEmpty()) {
			tab.all.stream().filter(t -> !Finds.has(t) && t.reachable(Finds::has)).forEach(shown::add);
		}
		scroll = Math.clamp(scroll, 0, Math.max(0, shown.size() - ROWS));
		cursor = Math.min(cursor, shown.size() - 1);
	}

	@Override
	public void tick() {
		if (version != Finds.version()) {
			refresh();
		}
		for (Chip chip : CHIPS) {
			chip.shake = Math.max(0, chip.shake - 1);
			chip.age++;
		}
		messageAge++;
		if (bannerAge < BANNER) {
			bannerAge++;
		}
		for (Fusing fusing : WAITING) {
			fusing.age++;
			double x = (fusing.a.x + fusing.b.x) / 2, y = (fusing.a.y + fusing.b.y) / 2;
			for (Chip chip : List.of(fusing.a, fusing.b)) {
				chip.x += (x - chip.x) * 0.35;
				chip.y += (y - chip.y) * 0.35;
			}
		}
		while (!WAITING.isEmpty() && WAITING.peek().answer != null && WAITING.peek().age >= PULL) {
			finish(WAITING.poll());
		}
	}

	private void finish(Fusing fusing) {
		Thing thing = Thing.byId(fusing.answer.thing());
		if (thing == null) {
			fusing.a.busy = fusing.b.busy = false;
			fusing.a.shake = fusing.b.shake = 8;
			fusing.a.x -= wide(fusing.a.thing) * 0.6;
			fusing.b.x += wide(fusing.b.thing) * 0.6;
			hold(fusing.a);
			hold(fusing.b);
			if (!fusing.answer.problem().isEmpty()) {
				message = Thing.Problem.valueOf(fusing.answer.problem()).text();
				messageAge = 0;
			}
			minecraft.player.playSound(ModSounds.DENIED, 0.7f, 1);
			return;
		}
		CHIPS.remove(fusing.a);
		CHIPS.remove(fusing.b);
		put(thing, (fusing.a.x + fusing.b.x) / 2, (fusing.a.y + fusing.b.y) / 2);
		if (fusing.answer.isNew()) {
			banner = thing;
			bannerAge = 0;
			minecraft.player.playSound(ModSounds.READY, 1, thing.isUltimate() ? 0.7f : 1.1f);
		} else {
			message = Component.translatable("mineadd.fuse.again", thing.name());
			messageAge = 0;
			minecraft.player.playSound(ModSounds.KEY, 0.6f, 0.9f);
		}
	}

	/** @return benda yang baru ditaruh; yang paling lama tersingkir kalau mejanya penuh */
	private Chip put(Thing thing, double x, double y) {
		Chip chip = new Chip(thing, x, y);
		hold(chip);
		CHIPS.add(chip);
		if (CHIPS.size() > MOST) {
			CHIPS.stream().filter(c -> !c.busy && c != chip && c != picked).findFirst().ifPresent(CHIPS::remove);
		}
		return chip;
	}

	/** Jangan sampai keluar meja. */
	private void hold(Chip chip) {
		chip.x = Math.clamp(chip.x, 1, TABLE - 1 - wide(chip.thing));
		chip.y = Math.clamp(chip.y, 1, tableTall() - 1 - CHIP);
	}

	private void fuse(Chip a, Chip b) {
		picked = null;
		if (!ClientPlayNetworking.canSend(Grimoire.Ask.TYPE)) {
			return;
		}
		a.busy = b.busy = true;
		WAITING.add(new Fusing(a, b));
		ClientPlayNetworking.send(new Grimoire.Ask(a.thing.id(), b.thing.id()));
	}

	/** Klik satu lalu klik yang lain. */
	private void pick(Chip chip) {
		if (picked == null || picked.busy || !CHIPS.contains(picked)) {
			picked = chip;
		} else if (picked == chip) {
			picked = null;
		} else {
			fuse(picked, chip);
		}
	}

	private Chip chipAt(double mouseX, double mouseY, Chip except) {
		for (int i = CHIPS.size() - 1; i >= 0; i--) {
			Chip chip = CHIPS.get(i);
			double x = mouseX - tableX() - chip.x, y = mouseY - tableY() - chip.y;
			if (chip != except && !chip.busy && x >= 0 && x < wide(chip.thing) && y >= 0 && y < CHIP) {
				return chip;
			}
		}
		return null;
	}

	/** @return null kalau tidak di atas baris */
	private Thing rowAt(double mouseX, double mouseY) {
		int row = (int) Math.floor((mouseY - listY()) / ROW);
		return mouseX >= listX() && mouseX < listX() + listWide() && row >= 0 && row < ROWS && row + scroll < shown.size() ? shown.get(row + scroll) : null;
	}

	private static boolean within(double mouseX, double mouseY, int x, int y, int wide, int tall) {
		return mouseX >= x && mouseX < x + wide && mouseY >= y && mouseY < y + tall;
	}

	private int tabWide() {
		return listWide() / 2;
	}

	/** Tempat kosong untuk benda yang ditaruh tanpa diseret. */
	private Chip place(Thing thing) {
		int spot = CHIPS.size() % 12;
		return put(thing, 12 + spot % 2 * 118, 34 + spot / 2 * 25);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean twice) {
		double x = event.x(), y = event.y();
		if (super.mouseClicked(event, twice)) {
			return true;
		}
		setFocused(null);
		if (event.isRightMouse()) {
			Thing thing = rowAt(x, y);
			if (thing != null) {
				use(thing);
				return true;
			}
			Chip chip = chipAt(x, y, null);
			CHIPS.remove(chip);
			return true;
		}
		if (!event.isLeftMouse()) {
			return false;
		}
		for (Tab each : Tab.values()) {
			if (within(x, y, listX() + each.ordinal() % 2 * tabWide(), top() + 8 + each.ordinal() / 2 * 16, tabWide() - 1, 15)) {
				show(each);
				return true;
			}
		}
		if (within(x, y, listX(), top() + 60, listWide(), 14)) {
			sort = Sort.values()[(sort.ordinal() + 1) % Sort.values().length];
			click();
			refresh();
			return true;
		}
		if (within(x, y, tableX() + TABLE - 86, top() + 5, 86, 13)) {
			CHIPS.removeIf(c -> !c.busy);
			picked = null;
			click();
			return true;
		}
		if (within(x, y, tableX() + TABLE - 176, top() + 5, 86, 13)) {
			use(picked == null || !CHIPS.contains(picked) ? null : picked.thing);
			return true;
		}
		Thing row = rowAt(x, y);
		Chip chip = row == null ? chipAt(x, y, null) : Finds.has(row) ? new Chip(row, x - tableX() - 10, y - tableY() - CHIP / 2.0) : null;
		if (chip != null) {
			dragged = chip;
			moved = false;
			CHIPS.remove(chip);
			click();
		}
		return true;
	}

	/** Buka layar pemasangannya. null = belum ada yang dipilih. */
	private void use(Thing thing) {
		if (thing != null && Finds.has(thing) && !Cast.kinds(thing).isEmpty()) {
			click();
			minecraft.gui.setScreen(new CastScreen(this, thing));
			return;
		}
		message = Component.translatable(thing == null ? "mineadd.fuse.use.none" : !Finds.has(thing) ? "mineadd.fuse.hidden.tip" : "mineadd.fuse.use.later");
		messageAge = 0;
		minecraft.player.playSound(ModSounds.DENIED, 0.7f, 1);
	}

	private void show(Tab next) {
		tab = next;
		scroll = 0;
		cursor = -1;
		click();
		refresh();
	}

	private void click() {
		minecraft.player.playSound(ModSounds.KEY, 0.6f, 1.1f);
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
		if (dragged == null) {
			return super.mouseDragged(event, dx, dy);
		}
		dragged.x += dx;
		dragged.y += dy;
		moved |= Math.abs(dx) + Math.abs(dy) > 0.5;
		return true;
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		if (dragged == null) {
			return super.mouseReleased(event);
		}
		Chip chip = dragged;
		dragged = null;
		boolean onTable = within(event.x(), event.y(), tableX(), tableY(), TABLE, tableTall());
		if (!moved && !onTable) {
			pick(place(chip.thing));
			return true;
		}
		if (!onTable) {
			if (picked == chip) {
				picked = null;
			}
			return true; // diseret keluar meja = dibuang
		}
		Chip under = chipAt(event.x(), event.y(), chip);
		hold(chip);
		CHIPS.add(chip);
		if (!moved) {
			pick(chip);
		} else if (under != null) {
			fuse(under, chip);
		}
		return true;
	}

	@Override
	public boolean mouseScrolled(double x, double y, double sideways, double amount) {
		scroll = Math.clamp(scroll - (int) Math.signum(amount) * 2, 0, Math.max(0, shown.size() - ROWS));
		return true;
	}

	/** Panah memilih baris, Enter menaruhnya; dua kali Enter menggabung. */
	@Override
	public boolean keyPressed(KeyEvent event) {
		int key = event.key();
		if (key == InputConstants.KEY_DOWN || key == InputConstants.KEY_UP) {
			cursor = Math.clamp(cursor + (key == InputConstants.KEY_DOWN ? 1 : -1), 0, Math.max(0, shown.size() - 1));
			scroll = Math.clamp(scroll, Math.max(0, cursor - ROWS + 1), cursor);
			return true;
		}
		if (key == InputConstants.KEY_RETURN && cursor >= 0 && cursor < shown.size() && Finds.has(shown.get(cursor))) {
			pick(place(shown.get(cursor)));
			click();
			return true;
		}
		if (!search.isFocused()) {
			if (key == InputConstants.KEY_LEFT || key == InputConstants.KEY_RIGHT) {
				show(Tab.values()[Math.floorMod(tab.ordinal() + (key == InputConstants.KEY_RIGHT ? 1 : -1), Tab.values().length)]);
				return true;
			}
			if (OPEN.matches(event)) {
				onClose();
				return true;
			}
		}
		return super.keyPressed(event);
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor g) {
		super.extractBackground(g);
		g.blitSprite(GuiPipeline.TEXTURED, Mineadd.id("panel"), left(), top(), WIDE, TALL);
		g.fill(tableX(), tableY(), tableX() + TABLE, tableY() + tableTall(), 0xC00E1019);
		g.outline(tableX(), tableY(), TABLE, tableTall(), LINE);
	}

	private void box(GuiGraphicsExtractor g, int x, int y, int wide, int tall, boolean on) {
		g.fill(x, y, x + wide, y + tall, on ? 0xE0333A52 : 0xC0141722);
		g.outline(x, y, wide, tall, on ? GOLD : within(g.mouseX(), g.mouseY(), x, y, wide, tall) ? 0xFFFFFFFF : LINE);
	}

	private String fit(Component text, int room) {
		String all = text.getString();
		return font.width(all) <= room ? all : font.plainSubstrByWidth(all, room - 6) + "..";
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g) {
		super.extractRenderState(g);
		int mouseX = g.mouseX(), mouseY = g.mouseY();
		g.text(font, title, tableX() + 2, top() + 8, GOLD);
		box(g, tableX() + TABLE - 86, top() + 5, 86, 13, false);
		g.centeredText(font, fit(Component.translatable("mineadd.fuse.clear"), 82), tableX() + TABLE - 43, top() + 8, DIM);
		boolean usable = picked != null && CHIPS.contains(picked) && !Cast.kinds(picked.thing).isEmpty();
		box(g, tableX() + TABLE - 176, top() + 5, 86, 13, usable);
		g.centeredText(font, fit(Component.translatable("mineadd.fuse.use"), 82), tableX() + TABLE - 133, top() + 8, usable ? GOLD : DIM);
		for (Tab each : Tab.values()) {
			int x = listX() + each.ordinal() % 2 * tabWide(), y = top() + 8 + each.ordinal() / 2 * 16;
			box(g, x, y, tabWide() - 1, 15, each == tab);
			g.centeredText(font, each.title(), x + tabWide() / 2, y + 4, each == tab ? GOLD : TEXT);
		}
		box(g, listX(), top() + 60, listWide(), 14, false);
		g.text(font, Component.translatable("mineadd.fuse.sort." + sort.name().toLowerCase(Locale.ROOT)), listX() + 4, top() + 63, DIM);
		String count = Component.translatable("mineadd.fuse.count", total, tab.all.size()).getString();
		g.text(font, count, listX() + listWide() - 4 - font.width(count), top() + 63, TEXT);
		for (int i = 0; i < ROWS && i + scroll < shown.size(); i++) {
			Thing thing = shown.get(i + scroll);
			boolean known = Finds.has(thing);
			int y = listY() + i * ROW;
			box(g, listX(), y, listWide(), ROW - 1, i + scroll == cursor);
			Finds.icon(g, thing, listX() + 1, y, known);
			g.text(font, known ? fit(thing.name(), listWide() - 24) : Component.translatable("mineadd.fuse.hidden").getString(), listX() + 21, y + 5, known ? TEXT : 0xFF5A627A);
		}
		if (CHIPS.isEmpty() && dragged == null) {
			g.textWithWordWrap(font, Component.translatable("mineadd.fuse.help"), tableX() + 30, tableY() + tableTall() / 2 - 14, TABLE - 60, DIM);
		}
		CHIPS.forEach(chip -> chip(g, chip));
		if (messageAge < BANNER && message != null) {
			g.centeredText(font, message, tableX() + TABLE / 2, tableY() + tableTall() - 14, RED);
		}
		banner(g);
		if (dragged != null) {
			chip(g, dragged);
			return;
		}
		Chip over = chipAt(mouseX, mouseY, null);
		Thing thing = over != null ? over.thing : rowAt(mouseX, mouseY);
		if (thing != null) {
			g.setTooltipForNextFrame(font, font.split(tip(thing), 190), mouseX, mouseY);
		}
	}

	private void chip(GuiGraphicsExtractor g, Chip chip) {
		int x = tableX() + (int) Math.round(chip.x) + (chip.shake > 0 ? chip.shake % 2 * 4 - 2 : 0), y = tableY() + (int) Math.round(chip.y), wide = wide(chip.thing);
		int color = 0xFF000000 | chip.thing.color();
		g.fill(x, y, x + wide, y + CHIP, 0xF01B1F2E);
		g.outline(x, y, wide, CHIP, chip == picked ? GOLD : color);
		if (chip.age < 6 && chip != dragged) {
			int out = chip.age * 2; // cincin yang melebar saat baru muncul
			g.outline(x - out, y - out, wide + 2 * out, CHIP + 2 * out, color & 0xFFFFFF | (0xC0 - chip.age * 0x20) << 24);
		}
		Finds.icon(g, chip.thing, x + 2, y + 2, true);
		g.text(font, fit(chip.thing.name(), wide - 24), x + 21, y + 6, TEXT);
	}

	private void banner(GuiGraphicsExtractor g) {
		if (bannerAge >= BANNER || banner == null) {
			return;
		}
		Component name = banner.name(), head = Component.translatable(banner.isUltimate() ? "mineadd.fuse.banner.ultimate" : "mineadd.fuse.banner.new");
		int wide = Math.min(TABLE - 8, Math.max(font.width(name), font.width(head)) + 52), x = tableX() + (TABLE - wide) / 2, y = tableY() + 4;
		g.fill(x, y, x + wide, y + 40, 0xF4141722);
		g.outline(x, y, wide, 40, 0xFF000000 | banner.color());
		g.pose().pushMatrix();
		g.pose().translate(x + 5, y + 4);
		g.pose().scale(2, 2);
		Finds.icon(g, banner, 0, 0, true);
		g.pose().popMatrix();
		g.text(font, head, x + 43, y + 9, GOLD);
		g.text(font, fit(name, wide - 48), x + 43, y + 22, TEXT);
	}

	private Component tip(Thing thing) {
		if (!Finds.has(thing)) {
			return Component.translatable("mineadd.fuse.hidden").append("\n").append(Component.translatable("mineadd.fuse.hidden.tip").withColor(DIM));
		}
		MutableComponent tip = Component.empty().append(thing.name().copy().withColor(thing.color()));
		if (!Cast.kinds(thing).isEmpty()) {
			tip.append("\n").append(Component.translatable("mineadd.fuse.use.tip").withColor(GOLD));
		}
		if (thing.atoms().size() == 1) {
			return tip.append("\n").append(Component.translatable("mineadd.fuse.base").withColor(DIM));
		}
		String atoms = String.join(" + ", thing.atoms().stream().map(a -> Thing.of(a).name().getString()).toList());
		tip.append("\n").append(Component.literal(atoms).withColor(TEXT));
		Found found = Finds.get(thing);
		Thing a = found == null ? null : Thing.byId(found.a()), b = found == null ? null : Thing.byId(found.b());
		if (a != null && b != null) {
			tip.append("\n").append(Component.translatable("mineadd.fuse.found_from", a.name(), b.name()).withColor(DIM));
			tip.append("\n").append(Component.translatable("mineadd.fuse.found_at", DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(new Date(found.at()))).withColor(DIM));
		}
		return tip;
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
