package com.mineadd.client.ui;

import com.mineadd.Mineadd;
import com.mineadd.cooking.CookRules;
import com.mineadd.cooking.CookingStationMenu;
import com.mineadd.cooking.Dish;
import com.mineadd.cooking.Food;
import com.mineadd.cooking.Kitchen;
import com.mineadd.furnace.Alloy;
import com.mineadd.furnace.FurnaceMenu;
import com.mineadd.furnace.Furnaces;
import com.mineadd.magic.art.Rank;
import com.mineadd.magic.fuse.Bestiary;
import com.mineadd.magic.fuse.Cast;
import com.mineadd.magic.fuse.Difficulty;
import com.mineadd.magic.fuse.Grimoire;
import com.mineadd.magic.fuse.Grimoire.Found;
import com.mineadd.magic.fuse.Hints;
import com.mineadd.magic.fuse.Practice;
import com.mineadd.magic.fuse.Thing;
import com.mineadd.registry.Discovered;
import com.mineadd.registry.ModSounds;
import com.mineadd.rune.Carved;
import com.mineadd.rune.Rune;
import com.mineadd.rune.RuneRules;
import com.mineadd.rune.Runes;
import com.mojang.blaze3d.platform.InputConstants;
import java.text.DateFormat;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Date;
import java.util.Deque;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;

/** Grimoire: di kiri meja tempat dua benda ditumpuk jadi satu, di kanan semua yang sudah ditemukan. Hasilnya diputuskan server. */
public final class GrimoireScreen extends Screen {
	/** G di berkas prompt sudah dipakai tombol cepat. */
	public static final KeyMapping OPEN = new KeyMapping("key.mineadd.grimoire", InputConstants.KEY_I, VitalsHud.CATEGORY);
	private static final int WIDE = 416, TALL = 232, TABLE = 246, ROW = 18, ROWS = 8, CHIP = 20, MOST = 40;
	private static final int GOLD = 0xFFF7DC84, TEXT = 0xFFE6E8F0, DIM = 0xFF9AA2B8, LINE = 0xFF262A39, RED = 0xFFFF7A6B;
	/** Lama dua benda saling mendekat, dan lama tulisan penemuan tampil, dalam tick. */
	private static final int PULL = 7, BANNER = 50;

	/** Empat yang terakhir hanya untuk dibaca: bendanya dibuat di dunia, bukan di meja ini. */
	private enum Tab {
		SPELL(Hints.Of.SPELL), ULTIMATE(Hints.Of.ULTIMATE), SKILL(Hints.Of.SKILL), COMBO(Hints.Of.COMBO), ALLOY(null), RUNE(null), DISH(null), BESTIARY(null);

		final Hints.Of of;

		Tab(Hints.Of of) {
			this.of = of;
		}

		Component title() {
			return Component.translatable("mineadd.fuse.tab." + name().toLowerCase(Locale.ROOT));
		}
	}

	/** Satu baris daftar. thing null = hanya untuk dibaca. stack = gambarnya, kalau bendanya item. words = kata lain yang juga menemukannya saat dicari. */
	private record Row(Thing thing, boolean known, Component name, long at, int size, String words, ItemStack stack, Bestiary met, Difficulty hard, Rank rank) {
		static Row of(Thing thing) {
			boolean known = Finds.has(thing);
			Found found = Finds.get(thing);
			List<Cast> casts = known ? Cast.kinds(thing).stream().map(kind -> new Cast(thing, kind)).toList() : List.of();
			return new Row(thing, known, known ? thing.name() : Component.translatable("mineadd.fuse.hidden"), found == null ? 0 : found.at(), thing.atoms().size(), "", null, null,
					casts.stream().map(Difficulty::of).max(Comparator.naturalOrder()).orElse(null),
					casts.stream().map(cast -> Practice.rank(Practice.level(Casts.points(cast)))).max(Comparator.naturalOrder()).orElse(null));
		}

		static Row of(ItemStack stack, Component name, long at, int size, String words) {
			return new Row(null, true, name, at, size, words, stack, null, null, null);
		}

		static Row of(Bestiary met, long at) {
			return new Row(null, true, met.name(), at, 1, "", null, met, null, null);
		}
	}

	/** Cara masak, golongan, dan rempahnya dengan nama biasa: di nama hidangan, lada hanya tertulis "Berlada". */
	private static String words(Dish dish) {
		return Stream.concat(Stream.of(dish.method().title()), dish.foods().stream().map(Food::word)).map(Component::getString).collect(Collectors.joining(" "));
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
	/** Tanpa petunjuk, bayangan, dan catatan resep. Disimpan bersama kombonya. */
	static boolean pure;

	private final List<Row> shown = new ArrayList<>();
	private int version = -1, scroll, total;
	/** Baris yang dipilih dengan papan ketik, -1 = tidak ada. */
	private int cursor = -1;
	private EditBox search;
	/** Yang diklik lebih dulu dan menunggu pasangannya. */
	private Chip picked, dragged;
	private boolean moved;
	private Component message;
	private Thing banner;
	private int bannerAge = BANNER, messageAge, messageColor;
	private boolean first;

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

	static void hinted(Hints.Hint hint) {
		if (Minecraft.getInstance().gui.screen() instanceof GrimoireScreen screen) {
			Thing part = Thing.byId(hint.part()), result = Thing.byId(hint.result());
			String key = "mineadd.fuse.hint." + hint.reply().name().toLowerCase(Locale.ROOT);
			if (hint.reply() == Hints.Reply.TOLD && part != null && result != null) {
				screen.put(part, TABLE / 2.0 - 40, TABLE / 2.0 - 40);
				screen.say(Component.translatable(key, result.name(), part.name()), GOLD);
				screen.minecraft.player.playSound(ModSounds.READY, 0.7f, 1.4f);
			} else {
				screen.refuse(Component.translatable(key, hint.number()));
			}
		}
	}

	private void say(Component text, int color) {
		message = text;
		messageColor = color;
		messageAge = 0;
	}

	private void refuse(Component text) {
		say(text, RED);
		minecraft.player.playSound(ModSounds.DENIED, 0.7f, 1);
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
		search.setValue(before);
		search.setResponder(text -> refresh());
		addRenderableWidget(search);
		refresh();
	}

	/** Yang sudah ditemukan dulu, lalu bayangan yang bahannya sudah dipunyai. */
	private void refresh() {
		version = Finds.version();
		String query = search.getValue().toLowerCase(Locale.ROOT).strip();
		search.setHint(Component.translatable(tab == Tab.DISH ? "mineadd.fuse.search.dish" : "mineadd.fuse.search").withColor(DIM));
		Comparator<Row> name = Comparator.comparing(row -> row.name().getString());
		Comparator<Row> order = switch (sort) {
			case NEWEST -> Comparator.<Row>comparingLong(row -> -row.at());
			case NAME -> name;
			case SIZE -> Comparator.comparingInt(Row::size).thenComparing(name);
		};
		List<Row> found = found();
		total = found.size();
		shown.clear();
		shown.addAll(found.stream().filter(row -> matches(row, query)).sorted(order).toList());
		if (query.isEmpty() && !pure && tab.of != null) {
			tab.of.all.stream().filter(t -> !Finds.has(t) && t.reachable(Finds::has)).map(Row::of).forEach(shown::add);
		}
		scroll = Math.clamp(scroll, 0, Math.max(0, shown.size() - ROWS));
		cursor = Math.min(cursor, shown.size() - 1);
	}

	/** Semua kata yang diketik harus ada, dalam urutan apa pun. */
	private static boolean matches(Row row, String query) {
		String all = (row.name().getString() + " " + row.words()).toLowerCase(Locale.ROOT);
		return Arrays.stream(query.split("[\\s,]+")).allMatch(all::contains);
	}

	private List<Row> found() {
		if (tab.of != null) {
			return tab.of.all.stream().filter(Finds::has).map(Row::of).toList();
		}
		List<Row> rows = new ArrayList<>();
		Discovered.of(minecraft.player, tab == Tab.ALLOY ? FurnaceMenu.KIND : tab == Tab.RUNE ? Runes.KIND : tab == Tab.DISH ? CookingStationMenu.KIND : Bestiary.KIND).forEach((id, at) -> {
			// Yang tidak dikenal versi ini dilewati, tapi tetap tersimpan
			Alloy alloy = tab == Tab.ALLOY ? Alloy.byId(id) : null;
			Rune rune = tab == Tab.RUNE ? Rune.byId(id) : null;
			Dish dish = tab == Tab.DISH ? Dish.byId(id) : null;
			Bestiary met = tab == Tab.BESTIARY ? Bestiary.byId(id) : null;
			if (alloy != null) {
				rows.add(Row.of(Furnaces.bar(alloy, 1), alloy.name(), at, alloy.bases().size(), ""));
			} else if (rune != null) {
				rows.add(Row.of(Runes.item(new Carved(rune, 1), 1), rune.name(), at, rune.essences().size() + rune.powders().size(), ""));
			} else if (dish != null) {
				rows.add(Row.of(Kitchen.dish(dish, 1), dish.name(), at, dish.foods().size() + (dish.part() == null ? 0 : 1), words(dish)));
			} else if (met != null) {
				rows.add(Row.of(met, at));
			}
		});
		return rows;
	}

	private Component count() {
		return tab == Tab.BESTIARY ? Component.translatable("mineadd.fuse.count.met", total)
				: Component.translatable("mineadd.fuse.count", total, tab.of != null ? tab.of.all.size() : tab == Tab.ALLOY ? Alloy.ALL.size() : tab == Tab.DISH ? String.format(Locale.GERMANY, "%,d", CookRules.count()) : RuneRules.count());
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
				say(Thing.Problem.valueOf(fusing.answer.problem()).text(), RED);
			}
			minecraft.player.playSound(ModSounds.DENIED, 0.7f, 1);
			return;
		}
		CHIPS.remove(fusing.a);
		CHIPS.remove(fusing.b);
		put(thing, (fusing.a.x + fusing.b.x) / 2, (fusing.a.y + fusing.b.y) / 2);
		if (fusing.answer.isNew()) {
			banner = thing;
			first = fusing.answer.first();
			bannerAge = 0;
			minecraft.player.playSound(ModSounds.READY, 1, thing.isUltimate() ? 0.7f : 1.1f);
		} else {
			say(Component.translatable("mineadd.fuse.again", thing.name()), DIM);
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
	private Row rowAt(double mouseX, double mouseY) {
		int row = (int) Math.floor((mouseY - listY()) / ROW);
		return mouseX >= listX() && mouseX < listX() + listWide() && row >= 0 && row < ROWS && row + scroll < shown.size() ? shown.get(row + scroll) : null;
	}

	private static boolean within(double mouseX, double mouseY, int x, int y, int wide, int tall) {
		return mouseX >= x && mouseX < x + wide && mouseY >= y && mouseY < y + tall;
	}

	private static final int TAB_TALL = 13, TABS_ROW = 3, BUTTON = 62;

	private int tabWide() {
		return listWide() / TABS_ROW;
	}

	private int tabX(int i) {
		return listX() + i % TABS_ROW * tabWide();
	}

	private int tabY(int i) {
		return top() + 5 + i / TABS_ROW * TAB_TALL;
	}

	/** Tombol di atas meja, dihitung dari kanan. */
	private int buttonX(int i) {
		return tableX() + TABLE - (i + 1) * (BUTTON + 2) + 2;
	}

	private boolean onButton(double x, double y, int i) {
		return within(x, y, buttonX(i), top() + 5, BUTTON, 13);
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
			Row row = rowAt(x, y);
			if (row != null) {
				if (row.thing() != null) {
					use(row.thing());
				}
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
			if (within(x, y, tabX(each.ordinal()), tabY(each.ordinal()), tabWide() - 1, TAB_TALL - 1)) {
				show(each);
				return true;
			}
		}
		if (onPure(x, y)) {
			pure = !pure;
			Combo.save();
			click();
			refresh();
			return true;
		}
		if (within(x, y, listX(), top() + 60, listWide(), 14)) {
			sort = Sort.values()[(sort.ordinal() + 1) % Sort.values().length];
			click();
			refresh();
			return true;
		}
		if (onButton(x, y, 0)) {
			CHIPS.removeIf(c -> !c.busy);
			picked = null;
			click();
			return true;
		}
		if (onButton(x, y, 2) && !pure) {
			if (tab.of == null) {
				refuse(Component.translatable("mineadd.fuse.hint.tab"));
			} else if (ClientPlayNetworking.canSend(Hints.Ask.TYPE)) {
				click();
				ClientPlayNetworking.send(new Hints.Ask(tab.of));
			}
			return true;
		}
		if (onButton(x, y, 1)) {
			use(picked == null || !CHIPS.contains(picked) ? null : picked.thing);
			return true;
		}
		Row row = rowAt(x, y);
		Chip chip = row == null ? chipAt(x, y, null) : row.thing() != null && row.known() ? new Chip(row.thing(), x - tableX() - 10, y - tableY() - CHIP / 2.0) : null;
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
		if (thing != null && Finds.has(thing)) {
			click();
			minecraft.gui.setScreen(new CastScreen(this, thing));
			return;
		}
		refuse(Component.translatable(thing == null ? "mineadd.fuse.use.none" : "mineadd.fuse.hidden.tip"));
	}

	/** Di petak kosong sesudah tab terakhir. */
	private boolean onPure(double x, double y) {
		return within(x, y, tabX(Tab.values().length), tabY(Tab.values().length), tabWide() - 1, TAB_TALL - 1);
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
		if (key == InputConstants.KEY_RETURN && cursor >= 0 && cursor < shown.size() && shown.get(cursor).thing() != null && shown.get(cursor).known()) {
			pick(place(shown.get(cursor).thing()));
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
		button(g, 0, "clear", false);
		button(g, 1, "use", picked != null && CHIPS.contains(picked) && !Cast.kinds(picked.thing).isEmpty());
		if (!pure) {
			button(g, 2, "hint", false);
		}
		for (Tab each : Tab.values()) {
			int x = tabX(each.ordinal()), y = tabY(each.ordinal());
			box(g, x, y, tabWide() - 1, TAB_TALL - 1, each == tab);
			g.centeredText(font, each.title(), x + tabWide() / 2, y + 2, each == tab ? GOLD : TEXT);
		}
		int last = Tab.values().length;
		box(g, tabX(last), tabY(last), tabWide() - 1, TAB_TALL - 1, pure);
		g.centeredText(font, Component.translatable("mineadd.fuse.pure_mode"), tabX(last) + tabWide() / 2, tabY(last) + 2, pure ? GOLD : DIM);
		if (onPure(mouseX, mouseY)) {
			g.setTooltipForNextFrame(font, font.split(Component.translatable("mineadd.fuse.pure_mode.tip"), 190), mouseX, mouseY);
		}
		box(g, listX(), top() + 60, listWide(), 14, false);
		g.text(font, Component.translatable("mineadd.fuse.sort." + sort.name().toLowerCase(Locale.ROOT)), listX() + 4, top() + 63, DIM);
		String count = count().getString();
		g.text(font, count, listX() + listWide() - 4 - font.width(count), top() + 63, TEXT);
		for (int i = 0; i < ROWS && i + scroll < shown.size(); i++) {
			row(g, shown.get(i + scroll), listY() + i * ROW, i + scroll == cursor);
		}
		if (total == 0 && tab.of == null) {
			g.textWithWordWrap(font, Component.translatable("mineadd.fuse.empty." + tab.name().toLowerCase(Locale.ROOT)), listX() + 4, listY() + 6, listWide() - 8, DIM);
		}
		if (CHIPS.isEmpty() && dragged == null) {
			g.textWithWordWrap(font, Component.translatable("mineadd.fuse.help"), tableX() + 30, tableY() + tableTall() / 2 - 14, TABLE - 60, DIM);
		}
		CHIPS.forEach(chip -> chip(g, chip));
		if (messageAge < BANNER && message != null) {
			List<FormattedCharSequence> lines = font.split(message, TABLE - 12);
			for (int i = 0; i < lines.size(); i++) {
				g.centeredText(font, lines.get(i), tableX() + TABLE / 2, tableY() + tableTall() - 4 - (lines.size() - i) * 10, messageColor);
			}
		}
		banner(g);
		if (dragged != null) {
			chip(g, dragged);
			return;
		}
		Chip over = chipAt(mouseX, mouseY, null);
		Row row = over == null ? rowAt(mouseX, mouseY) : null;
		if (over != null || row != null) {
			List<Component> lines = over != null ? List.of(tip(over.thing)) : row.stack() != null ? tip(row) : List.of(row.met() != null ? tip(row.met()) : tip(row.thing()));
			g.setTooltipForNextFrame(font, lines.stream().flatMap(line -> font.split(line, 190).stream()).toList(), mouseX, mouseY);
		}
	}

	private void button(GuiGraphicsExtractor g, int i, String name, boolean on) {
		box(g, buttonX(i), top() + 5, BUTTON, 13, on);
		g.centeredText(font, fit(Component.translatable("mineadd.fuse." + name), BUTTON - 4), buttonX(i) + BUTTON / 2, top() + 8, on ? GOLD : DIM);
	}

	/** Garis di kiri = kesulitannya, huruf di kanan = rank tertingginya. */
	private void row(GuiGraphicsExtractor g, Row row, int y, boolean on) {
		box(g, listX(), y, listWide(), ROW - 1, on);
		if (row.stack() != null) {
			g.item(row.stack(), listX() + 1, y);
		} else if (row.met() != null) {
			if (row.met().cast() != null) {
				Casts.icon(g, row.met().cast(), listX() + 1, y);
			} else {
				CraftHud.tinted(g, "craft/trap", 0x9A6BD0, listX() + 1, y);
			}
		} else {
			Finds.icon(g, row.thing(), listX() + 1, y, row.known());
		}
		if (row.hard() != null) {
			g.fill(listX(), y, listX() + 2, y + ROW - 1, row.hard().color);
		}
		int room = listWide() - 24;
		if (row.rank() != null) {
			String rank = row.rank().name();
			g.text(font, rank, listX() + listWide() - 3 - font.width(rank), y + 5, 0xFF000000 | row.rank().color);
			room -= font.width(rank) + 4;
		}
		g.text(font, fit(row.name(), room), listX() + 21, y + 5, row.known() ? TEXT : 0xFF5A627A);
	}

	/** Keterangan itemnya, cara masak dan panasnya kalau hidangan, dan kapan ditemukan. */
	private List<Component> tip(Row row) {
		List<Component> lines = new ArrayList<>(Screen.getTooltipFromItem(minecraft, row.stack()));
		Dish dish = row.stack().get(Kitchen.DISH);
		if (dish != null) {
			CookRules.Way way = CookRules.way(dish.method());
			lines.add(Component.translatable("mineadd.station.method", dish.method().title()).withColor(GOLD));
			lines.add((dish.method().hot() ? Component.translatable("mineadd.station.method.heat", way.min(), way.max()) : Component.translatable("mineadd.station.method.cold")).withColor(DIM));
		}
		lines.add(foundAt(row.at()));
		return lines;
	}

	private static Component foundAt(long at) {
		return Component.translatable("mineadd.fuse.found_at", DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(new Date(at))).withColor(DIM);
	}

	private Component tip(Bestiary met) {
		MutableComponent tip = Component.empty().append(met.name().copy().withColor(met.cast() == null ? 0x9A6BD0 : met.cast().thing().color())).append("\n")
				.append(Component.translatable("mineadd.bestiary.by", met.mob().getDescription()).withColor(TEXT)).append("\n").append(met.description().copy().withColor(DIM));
		return met.own() ? tip.append("\n").append(Component.translatable("mineadd.bestiary.only").withColor(GOLD)) : tip;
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
		Component name = banner.name(), head = Component.translatable(banner.isUltimate() ? "mineadd.fuse.banner.ultimate" : first ? "mineadd.fuse.banner.first" : "mineadd.fuse.banner.new");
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
		Row row = Row.of(thing);
		if (row.hard() != null) {
			tip.append("\n").append(Component.translatable("mineadd.fuse.row", row.hard().title(), Component.literal(row.rank().name()).withColor(row.rank().color)).withColor(DIM));
			tip.append("\n").append(Component.translatable("mineadd.fuse.use.tip").withColor(GOLD));
		}
		if (thing.atoms().size() == 1) {
			return tip.append("\n").append(Component.translatable("mineadd.fuse.base").withColor(DIM));
		}
		String atoms = String.join(" + ", thing.atoms().stream().map(a -> Thing.of(a).name().getString()).toList());
		tip.append("\n").append(Component.literal(atoms).withColor(TEXT));
		Found found = Finds.get(thing);
		Thing a = found == null ? null : Thing.byId(found.a()), b = found == null ? null : Thing.byId(found.b());
		if (a != null && b != null && !pure) {
			tip.append("\n").append(Component.translatable("mineadd.fuse.found_from", a.name(), b.name()).withColor(DIM));
			tip.append("\n").append(foundAt(found.at()));
		}
		return tip;
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
