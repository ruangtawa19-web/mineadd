package com.mineadd.client.ui;

import static com.mineadd.furnace.FurnaceBlockEntity.BOOST;
import static com.mineadd.furnace.FurnaceBlockEntity.D_FIRE;
import static com.mineadd.furnace.FurnaceBlockEntity.D_FULL;
import static com.mineadd.furnace.FurnaceBlockEntity.D_NEED;
import static com.mineadd.furnace.FurnaceBlockEntity.D_PORTIONS;
import static com.mineadd.furnace.FurnaceBlockEntity.D_PROGRESS;
import static com.mineadd.furnace.FurnaceBlockEntity.D_TEMP;
import static com.mineadd.furnace.FurnaceBlockEntity.D_TIME;
import static com.mineadd.furnace.FurnaceBlockEntity.D_TOP;
import static com.mineadd.furnace.FurnaceBlockEntity.ESSENCE;
import static com.mineadd.furnace.FurnaceBlockEntity.FUEL;
import static com.mineadd.furnace.FurnaceBlockEntity.OUT;

import com.mineadd.Mineadd;
import com.mineadd.furnace.Alloy;
import com.mineadd.furnace.FurnaceBlockEntity.State;
import com.mineadd.furnace.FurnaceMenu;
import com.mineadd.furnace.Furnaces;
import com.mineadd.magic.fuse.Atom;
import com.mineadd.registry.Discovered;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Layar Tungku Lanjutan: termometer di kiri, bahan di atas, paduan yang akan jadi di kanan. */
public final class FurnaceScreen extends AbstractContainerScreen<FurnaceMenu> {
	private static final int SIDE = 176, WIDE = 272, GOLD = 0xFFF7DC84, INK = 0xFFE8E6F0, DIM = 0xFF9AA2B8, RED = 0xFFFF7A6A, GREEN = 0xFF9AD48A, DARK = 0xFF0B0C12, HOLE = 0xFF1C1F2B;
	/** Ujung atas termometernya. */
	private static final int HOTTEST = 2000, TUBE_Y = 22, TUBE = 60;

	public FurnaceScreen(FurnaceMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, WIDE, 194);
	}

	private static int mark(int degrees) {
		return Math.round(Math.clamp(degrees / (float) HOTTEST, 0, 1) * TUBE);
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor g) {
		super.extractBackground(g);
		int x = leftPos, y = topPos;
		g.blitSprite(GuiPipeline.TEXTURED, Mineadd.id("panel"), x, y, imageWidth, imageHeight);
		g.fill(x + SIDE - 5, y + 18, x + SIDE - 4, y + imageHeight - 8, 0xFF343A4D);
		for (Slot slot : menu.slots) {
			g.fill(x + slot.x - 1, y + slot.y - 1, x + slot.x + 17, y + slot.y + 17, slot.index == OUT ? 0xFFE0B04E : slot.index == ESSENCE || slot.index == BOOST ? 0xFF7A5AB8 : DARK);
			g.fill(x + slot.x, y + slot.y, x + slot.x + 16, y + slot.y + 16, HOLE);
			ghost(g, slot);
		}
		// Termometer: isinya suhu sekarang, garis kuning = yang dibutuhkan, garis merah = yang bisa dicapai api ini
		int high = mark(menu.get(D_TEMP)), need = menu.get(D_NEED), top = y + TUBE_Y, low = top + TUBE;
		g.fill(x + 11, top - 1, x + 21, low + 1, DARK);
		g.fill(x + 12, top, x + 20, low, HOLE);
		g.fillGradient(x + 12, low - high, x + 20, low, menu.get(D_TEMP) >= 900 ? 0xFFFFE08A : 0xFFF0812B, 0xFFC2431B);
		if (menu.get(D_FIRE) > 0) {
			g.fill(x + 10, low - mark(menu.get(D_TOP)) - 1, x + 22, low - mark(menu.get(D_TOP)), 0xFFC2431B);
		}
		if (need > 0) {
			g.fill(x + 8, low - mark(need) - 1, x + 24, low - mark(need), GOLD);
		}
		// Sisa api di kiri bahan bakar, kemajuan mengalir ke hasil
		int flame = menu.get(D_FULL) == 0 ? 0 : 16 * menu.get(D_FIRE) / menu.get(D_FULL);
		g.fill(x + 36, y + 63, x + 41, y + 81, DARK);
		g.fillGradient(x + 37, y + 80 - flame, x + 40, y + 80, 0xFFFFC25A, 0xFFC2431B);
		int done = menu.get(D_TIME) == 0 ? 0 : 88 * menu.get(D_PROGRESS) / menu.get(D_TIME);
		g.fill(x + 36, y + 49, x + 126, y + 55, DARK);
		g.fill(x + 37, y + 50, x + 37 + done, y + 54, 0xFFF0812B);
		g.fill(x + 37, y + 50, x + 37 + done, y + 51, 0xFFFFC25A);
	}

	/** Bayangan contoh isi di slot yang masih kosong. */
	private void ghost(GuiGraphicsExtractor g, Slot slot) {
		ItemStack shown = slot.hasItem() ? ItemStack.EMPTY : slot.index == FUEL ? new ItemStack(Items.COAL) : slot.index == BOOST ? new ItemStack(Furnaces.ESSENCES.get(Atom.FIRE)) : ItemStack.EMPTY;
		if (!shown.isEmpty()) {
			g.fakeItem(shown, leftPos + slot.x, topPos + slot.y);
			g.fill(leftPos + slot.x, topPos + slot.y, leftPos + slot.x + 16, topPos + slot.y + 16, 0xB01C1F2B);
		}
	}

	private int wrap(GuiGraphicsExtractor g, Component text, int y, int color) {
		for (FormattedCharSequence line : font.split(text, WIDE - SIDE - 8)) {
			g.text(font, line, SIDE, y, color);
			y += 10;
		}
		return y;
	}

	@Override
	protected void extractLabels(GuiGraphicsExtractor g) {
		g.text(font, Fonts.name(title), 8, 7, GOLD);
		State state = menu.state();
		Component message = Component.translatable("mineadd.alloy.state." + state.name().toLowerCase(Locale.ROOT), degrees(menu.get(D_NEED)), degrees(menu.get(D_TEMP)), degrees(menu.get(D_TOP)));
		int color = switch (state) {
			case WORKING -> GREEN;
			case EMPTY, HEATING -> DIM;
			default -> RED;
		};
		g.text(font, message, 8, 88, color);
		g.text(font, Component.translatable("mineadd.alloy.heat", degrees(menu.get(D_TEMP))), 86, 68, INK);
		g.text(font, playerInventoryTitle, 8, 100, DIM);

		Map<String, Long> found = Discovered.of(minecraft.player, FurnaceMenu.KIND);
		g.text(font, Component.translatable("mineadd.alloy.found", found.size(), String.format(Locale.GERMANY, "%,d", Alloy.ALL.size())), SIDE, 7, DIM);
		Alloy alloy = menu.mix();
		if (alloy == null) {
			return;
		}
		boolean known = found.containsKey(alloy.id());
		g.pose().pushMatrix();
		g.pose().translate(SIDE, 22);
		g.pose().scale(2, 2);
		if (known) {
			g.fakeItem(Furnaces.bar(alloy, 1), 0, 0);
		} else {
			g.text(font, "?", 6, 4, DIM);
		}
		g.pose().popMatrix();
		g.text(font, Component.translatable("mineadd.alloy.portions", menu.get(D_PORTIONS)), SIDE + 38, 34, INK);
		int y = wrap(g, known ? alloy.name() : Component.translatable("mineadd.alloy.unknown"), 60, GOLD) + 4;
		if (known) {
			for (Component line : alloy.lines()) {
				y = wrap(g, line, y, INK);
			}
		}
	}

	private static String degrees(int value) {
		return String.format(Locale.GERMANY, "%,d", value);
	}
}
