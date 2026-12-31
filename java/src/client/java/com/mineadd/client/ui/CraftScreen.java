package com.mineadd.client.ui;

import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.gui.GuiPipeline;
import com.mineadd.Mineadd;
import com.mineadd.magic.craft.Boost;
import com.mineadd.magic.craft.Cost;
import com.mineadd.magic.craft.CraftBook;
import com.mineadd.magic.craft.CraftContent;
import com.mineadd.magic.craft.CraftPayloads;
import com.mineadd.magic.craft.ElementFx;
import com.mineadd.magic.craft.Extra;
import com.mineadd.magic.craft.Formula;
import com.mineadd.magic.craft.Shape;
import com.mineadd.registry.ModParticles.Element;
import com.mineadd.registry.ModSounds;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.function.BooleanSupplier;
import java.util.function.IntSupplier;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.util.Util;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** Layar Meja Racik Sihir: pilih bentuk, elemen, efek, dan penguat di kiri; hasil, bahan, dan slotnya di kanan. Muat di layar 400x230 ke atas. */
public final class CraftScreen extends Screen {
	private static final int CELL = 19, WIDE = 398, TALL = 226, PICKS = 8 * CELL + 58, GOLD = 0xFFF7DC84, TEXT = 0xFFE6E8F0, DIM = 0xFF9AA2B8, BAD = 0xFFF4715C, GOOD = 0xFF8BE08A;
	/** Pilihan terakhir tetap ada kalau layarnya dibuka lagi. */
	private static Shape shape = Shape.SPEAR;
	private static Element element = Element.ARCANE;
	private static List<Extra> extras = new ArrayList<>();
	private static List<Boost> boosts = new ArrayList<>();
	private static int slot;

	private final BlockPos bench;
	private Button brew, unload;

	public CraftScreen(BlockPos bench) {
		super(Component.translatable("mineadd.craft.title"));
		this.bench = bench;
	}

	private static Formula formula() {
		return new Formula(shape, element, extras, boosts);
	}

	private int left() {
		return (width - WIDE) / 2;
	}

	private int top() {
		return Math.max(2, (height - TALL) / 2);
	}

	/** Baris judul tiap kelompok pilihan. */
	private int row(int group) {
		return top() + new int[] {20, 74, 130, 164}[group];
	}

	@Override
	protected void init() {
		int x = left() + 8;
		List<Shape> spells = List.of(Shape.values()).stream().filter(s -> s.spell).toList(), skills = List.of(Shape.values()).stream().filter(s -> !s.spell).toList();
		for (int i = 0; i < spells.size(); i++) {
			shape(spells.get(i), x + i * CELL, row(0) + 11);
		}
		for (int i = 0; i < skills.size(); i++) {
			shape(skills.get(i), x + i * CELL, row(0) + 11 + CELL);
		}
		for (int i = 0; i < Formula.ELEMENTS.size(); i++) {
			Element e = Formula.ELEMENTS.get(i);
			pick("element/" + Formula.id(e), "element." + Formula.id(e), x + i % 10 * CELL, row(1) + 11 + i / 10 * CELL, () -> -1, () -> element == e, () -> 0, button -> element = e);
		}
		for (int i = 0; i < Extra.values().length; i++) {
			Extra e = Extra.values()[i];
			pick(e.id(), "extra." + e.id(), x + i * CELL, row(2) + 11, () -> -1, () -> extras.contains(e), () -> 0, button -> {
				if (!extras.remove(e)) {
					if (extras.size() >= Formula.EXTRAS) {
						extras.removeFirst(); // yang paling lama dipilih diganti
					}
					extras.add(e);
				}
			});
		}
		for (int i = 0; i < Boost.values().length; i++) {
			Boost b = Boost.values()[i];
			pick(b.id(), "boost." + b.id(), x + i * CELL, row(3) + 11, () -> -1, () -> boosts.contains(b), () -> Collections.frequency(boosts, b), button -> {
				if (button == 1) {
					boosts.remove(b);
				} else if (boosts.size() < Formula.BOOSTS) {
					boosts.add(b);
				}
			});
		}
		int right = left() + PICKS + 10;
		for (int i = 0; i < CraftBook.SLOTS; i++) {
			addRenderableWidget(new Slot(right + i * 26, top() + TALL - 52, i));
		}
		brew = addRenderableWidget(Button.builder(Component.translatable("mineadd.craft.brew"), b -> send(Optional.of(formula()))).bounds(right, top() + TALL - 26, 86, 20).build());
		unload = addRenderableWidget(Button.builder(Component.translatable("mineadd.craft.unload"), b -> send(Optional.empty())).bounds(right + 90, top() + TALL - 26, 80, 20)
				.tooltip(Tooltip.create(Component.translatable("mineadd.craft.unload.desc"))).build());
	}

	private void shape(Shape s, int x, int y) {
		pick(s.id(), "shape." + s.id(), x, y, () -> ElementFx.of(element).color, () -> shape == s, () -> 0, button -> shape = s);
	}

	private void pick(String icon, String key, int x, int y, IntSupplier color, BooleanSupplier on, IntSupplier count, java.util.function.IntConsumer press) {
		Cell cell = new Cell(x, y, "craft/" + icon, Component.translatable("mineadd." + key), color, on, count, press);
		cell.setTooltip(Tooltip.create(Component.empty().append(cell.getMessage().copy().withColor(GOLD)).append("\n").append(Component.translatable("mineadd." + key + ".desc"))));
		addRenderableWidget(cell);
	}

	private void send(Optional<Formula> formula) {
		if (ClientPlayNetworking.canSend(CraftPayloads.Brew.TYPE)) {
			ClientPlayNetworking.send(new CraftPayloads.Brew(bench, slot, formula));
		}
	}

	private boolean affordable(Formula formula) {
		return minecraft.player.getAbilities().instabuild || Cost.of(formula).stream().allMatch(c -> c.owned(minecraft.player) >= c.count());
	}

	@Override
	public void tick() {
		if (!minecraft.player.isAlive() || minecraft.player.position().distanceTo(Vec3.atCenterOf(bench)) > 8 || !minecraft.level.getBlockState(bench).is(CraftContent.BENCH)) {
			onClose();
			return;
		}
		Formula formula = formula();
		brew.active = formula.problem() == null && !formula.equals(CraftHud.get(slot)) && affordable(formula);
		unload.active = CraftHud.get(slot) != null;
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor g) {
		int mouseX = g.mouseX(), mouseY = g.mouseY();
		super.extractBackground(g);
		g.blitSprite(GuiPipeline.TEXTURED, Mineadd.id("panel"), left(), top(), WIDE, TALL);
		g.fill(left() + PICKS + 2, top() + 20, left() + PICKS + 3, top() + TALL - 8, 0xFF343A4D);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g) {
		int mouseX = g.mouseX(), mouseY = g.mouseY();
		super.extractRenderState(g);
		int x = left() + 8;
		g.centeredText(font, Fonts.name(title), left() + WIDE / 2, top() + 7, GOLD);
		g.text(font, Component.translatable("mineadd.craft.shapes"), x, row(0), DIM);
		g.text(font, Component.translatable("mineadd.craft.elements"), x, row(1), DIM);
		g.text(font, Component.translatable("mineadd.craft.extras", extras.size(), Formula.EXTRAS), x, row(2), DIM);
		g.text(font, Component.translatable("mineadd.craft.boosts", boosts.size(), Formula.BOOSTS), x, row(3), DIM);
		g.text(font, Component.translatable("mineadd.craft.boosts.help"), x, row(3) + 11 + CELL + 3, 0xFF6A7090);
		result(g, left() + PICKS + 10, top() + 22, mouseX, mouseY);
	}

	private void result(GuiGraphicsExtractor g, int x, int y, int mouseX, int mouseY) {
		Formula f = formula();
		int room = WIDE - PICKS - 18;
		g.blitSprite(GuiPipeline.TEXTURED, Mineadd.id("skill/slot_ready"), x, y, 22, 22);
		CraftHud.icon(g, f, x + 3, y + 3);
		g.text(font, f.name(), x + 27, y + 2, ElementFx.of(element).color | 0xFF000000);
		g.text(font, Component.translatable(shape.spell ? "mineadd.craft.kind.spell" : "mineadd.craft.kind.skill"), x + 27, y + 13, DIM);
		int line = y + 27;
		for (FormattedCharSequence text : font.split(Component.translatable("mineadd.shape." + shape.id() + ".desc"), room).stream().limit(3).toList()) {
			g.text(font, text, x, line, TEXT);
			line += 10;
		}
		line = y + 59;
		boolean heavy = f.cost() > 100;
		g.text(font, Component.translatable(shape.spell ? "mineadd.craft.mana" : "mineadd.craft.energy", f.cost()), x, line, heavy ? BAD : TEXT);
		g.text(font, Component.translatable("mineadd.craft.damage", CraftContent.number(f.total())), x, line + 11, TEXT);
		g.text(font, Component.translatable("mineadd.craft.size", CraftContent.number(f.size())), x + room / 2, line + 11, TEXT);
		String problem = f.problem();
		if (problem != null) {
			int at = line + 25;
			for (FormattedCharSequence text : font.split(Component.translatable(problem), room)) {
				g.text(font, text, x, at, BAD);
				at += 10;
			}
		} else {
			materials(g, f, x, line + 25, mouseX, mouseY);
		}
		g.text(font, Component.translatable("mineadd.craft.slot", key(slot)), x, top() + TALL - 63, DIM);
	}

	static String key(int slot) {
		return String.valueOf(Combo.LETTERS.charAt(slot)).repeat(2);
	}

	/** Tiap bahan bergantian menampilkan item yang boleh dipakai. */
	private void materials(GuiGraphicsExtractor g, Formula f, int x, int y, int mouseX, int mouseY) {
		g.text(font, Component.translatable("mineadd.craft.materials"), x, y, DIM);
		List<Cost> costs = Cost.of(f);
		for (int i = 0; i < costs.size(); i++) {
			Cost cost = costs.get(i);
			List<Item> items = cost.items();
			if (items.isEmpty()) {
				continue;
			}
			int left = x + i * 42, top = y + 10;
			boolean enough = minecraft.player.getAbilities().instabuild || cost.owned(minecraft.player) >= cost.count();
			ItemStack shown = new ItemStack(items.get((int) (Util.getMillis() / 1200 % items.size())));
			g.item(shown, left, top);
			g.text(font, "x" + cost.count(), left + 18, top + 5, enough ? GOOD : BAD);
			if (mouseX >= left && mouseX < left + 40 && mouseY >= top && mouseY < top + 16) {
				List<Component> lines = new ArrayList<>(List.of(Component.translatable("mineadd.craft.any").withColor(DIM)));
				items.forEach(item -> lines.add(item.getName(ItemStack.EMPTY)));
				g.setComponentTooltipForNextFrame(font, lines, mouseX, mouseY);
			}
		}
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	/** Satu pilihan: ikon 16x16 di kotak batu. Klik kanan mengurangi, hanya untuk penguat. */
	private final class Cell extends AbstractWidget {
		private final String icon;
		private final IntSupplier color, count;
		private final BooleanSupplier on;
		private final java.util.function.IntConsumer press;

		Cell(int x, int y, String icon, Component name, IntSupplier color, BooleanSupplier on, IntSupplier count, java.util.function.IntConsumer press) {
			super(x, y, CELL - 1, CELL - 1, name);
			this.icon = icon;
			this.color = color;
			this.on = on;
			this.count = count;
			this.press = press;
		}

		@Override
		protected boolean isValidClickButton(MouseButtonInfo button) {
			return button.isLeftMouse() || button.isRightMouse();
		}

		@Override
		public boolean mouseClicked(MouseButtonEvent event, boolean twice) {
			if (!active || !visible || !isValidClickButton(event.buttonInfo()) || !isMouseOver(event.x(), event.y())) {
				return false;
			}
			choose(event.isRightMouse() ? 1 : 0);
			return true;
		}

		@Override
		public boolean keyPressed(KeyEvent event) {
			if (event.isSelection()) { // Enter, spasi, Enter angka
				choose(0);
				return true;
			}
			return false;
		}

		private void choose(int button) {
			press.accept(button);
			minecraft.player.playSound(ModSounds.KEY, 0.6f, 1.1f);
		}

		@Override
		protected void extractWidgetRenderState(GuiGraphicsExtractor g) {
			int mouseX = g.mouseX(), mouseY = g.mouseY();
			int x = getX(), y = getY(), size = CELL - 1;
			g.fill(x, y, x + size, y + size, on.getAsBoolean() ? 0xFFE0B04E : isHighlighted() ? 0xFF7A8098 : 0xFF0B0C12);
			g.fill(x + 1, y + 1, x + size - 1, y + size - 1, on.getAsBoolean() ? 0xFF3A2F4E : 0xFF1C1F2B);
			CraftHud.tinted(g, icon, color.getAsInt(), x + 1, y + 1);
			if (count.getAsInt() > 1) {
				g.pose().pushMatrix();
				g.text(font, String.valueOf(count.getAsInt()), x + 12, y + 10, 0xFFFFFFFF);
				g.pose().popMatrix();
			}
		}

		@Override
		protected void updateWidgetNarration(NarrationElementOutput out) {
			defaultButtonNarrationText(out);
		}
	}

	/** Salah satu dari empat slot pemain. Yang terpilih akan diisi. */
	private final class Slot extends AbstractWidget {
		private final int index;

		Slot(int x, int y, int index) {
			super(x, y, CraftHud.SLOT, CraftHud.SLOT, Component.translatable("mineadd.craft.slot", key(index)));
			this.index = index;
		}

		@Override
		public void onClick(MouseButtonEvent event, boolean twice) {
			slot = index;
		}

		@Override
		protected void extractWidgetRenderState(GuiGraphicsExtractor g) {
			int mouseX = g.mouseX(), mouseY = g.mouseY();
			CraftHud.slot(g, minecraft, index, getX(), getY(), slot == index, true);
			Formula inside = CraftHud.get(index);
			setTooltip(inside == null ? null : Tooltip.create(inside.name()));
			if (inside == null) {
				g.centeredText(font, key(index).substring(0, 1), getX() + 11, getY() + 7, 0xFF4A526A);
			}
		}

		@Override
		protected void updateWidgetNarration(NarrationElementOutput out) {
			defaultButtonNarrationText(out);
		}
	}
}
