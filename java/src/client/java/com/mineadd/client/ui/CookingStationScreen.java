package com.mineadd.client.ui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.gui.GuiPipeline;
import com.mineadd.Mineadd;
import com.mineadd.client.cutscene.BlockCamera;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.BlockHitResult;
import com.mineadd.cooking.CookingStationBlockEntity;
import com.mineadd.cooking.CookingStationMenu;
import com.mineadd.cooking.CookRules;
import com.mineadd.cooking.Kitchen;
import com.mineadd.cooking.Method;
import com.mineadd.cooking.Plan;
import com.mineadd.cooking.StationRecipe;
import com.mineadd.cooking.Tool;
import com.mineadd.cooking.Upgrade;
import com.mineadd.furnace.Heat;
import com.mineadd.registry.Discovered;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

/** Layar stasiun masak: termometer, empat bahan, cara masak di atas alatnya, hidangan yang akan jadi, dan semua resep di kanan. Klik resep mengisi bahannya dari tas. */
public final class CookingStationScreen extends AbstractContainerScreen<CookingStationMenu> {
	private static final int GOLD = 0xFFF7DC84, DIM = 0xFF9AA2B8, DARK = 0xFF0B0C12, HOLE = 0xFF1C1F2B, LINE = 0xFF343A4D, GOOD = 0xFF74D86A, BAD = 0xFFF4715C;
	private static final int LIST = 222, BAR = 210, LIST_TOP = 20, COLUMNS = 5, CELL = 18, INFO = 80, INFO_WIDE = 136, BOX = 114, BOX_WIDE = 181, TAB_TOP = 81;
	/** Ujung atas termometernya. */
	private static final int HOTTEST = 1600, TUBE_TOP = 20, TUBE = 60;
	private List<StationRecipe> recipes = List.of();
	/** Resep yang diklik terakhir: bahan yang masih kurang digambar samar di grid. */
	private StationRecipe picked;
	private Plan plan;
	private Button cook, level, book;
	/** Daftar resep di kanan. Di layar sempit tertutup dulu, supaya pemain dan stasiunnya tetap terlihat. */
	private static Boolean listed;
	/** Prosesnya sedang berjalan: panelnya mengecil jadi bar. */
	private boolean small;
	private BlockPos block;

	public CookingStationScreen(CookingStationMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, 320, 224);
	}

	@Override
	protected void init() {
		super.init();
		if (listed == null) {
			listed = width >= 600;
		}
		// Panelnya di kiri; sisanya untuk pemain dan stasiunnya
		leftPos = 6;
		updateSlotWidgets();
		recipes = StationRecipe.all(minecraft.level);
		cook = addRenderableWidget(Button.builder(Component.empty(), b -> press(CookingStationMenu.COOK)).bounds(leftPos + 176, topPos + 196, 40, 20).build());
		level = addRenderableWidget(Button.builder(Component.empty(), b -> minecraft.gui.setScreen(new UpgradeScreen(this, menu))).bounds(leftPos + 176, topPos + 172, 40, 20)
				.tooltip(Tooltip.create(Component.translatable("mineadd.station.upgrade.tip"))).build());
		book = addRenderableWidget(Button.builder(Component.translatable("mineadd.station.recipes"), b -> {
			listed = !listed;
			watch();
		}).bounds(leftPos + 160, topPos + 4, 56, 13).build());
		containerTick();
	}

	private int wide() {
		return listed ? imageWidth : LIST - 1;
	}

	/** Kamera dan bentuk panelnya mengikuti jalannya masakan. */
	private void watch() {
		if (block == null) {
			block = station();
		}
		if (block != null) {
			BlockCamera.show(menu, block, (leftPos + wide()) / (float) width, small);
		}
	}

	/** Stasiun yang sedang dibuka: yang dibidik, atau yang terdekat kalau dibuka tanpa membidik. */
	private BlockPos station() {
		if (minecraft.hitResult instanceof BlockHitResult hit && minecraft.level.getBlockState(hit.getBlockPos()).is(Kitchen.STATION)) {
			return hit.getBlockPos();
		}
		BlockPos feet = minecraft.player.blockPosition();
		return BlockPos.betweenClosedStream(feet.offset(-6, -4, -6), feet.offset(6, 4, 6)).filter(at -> minecraft.level.getBlockState(at).is(Kitchen.STATION)).map(BlockPos::immutable)
				.min(Comparator.comparingDouble(at -> at.distSqr(feet))).orElse(null);
	}

	private void press(int button) {
		minecraft.gameMode.handleInventoryButtonClick(menu.containerId, button);
	}

	@Override
	protected void containerTick() {
		plan = menu.plan();
		boolean can = plan != null && plan.ready() && !menu.slots.get(CookingStationBlockEntity.OUT).hasItem(), lit = menu.fire() > 0 && menu.top() > Heat.ROOM;
		cook.active = menu.cooking() || lit || can && (!plan.method().hot() || menu.fire() > 0 || menu.slots.get(CookingStationBlockEntity.FUEL).hasItem());
		cook.setMessage(Component.translatable(menu.cooking() ? "mineadd.station.stop" : lit && !can ? "mineadd.station.douse" : "mineadd.station.cook"));
		level.setMessage(Component.translatable("mineadd.station.level.short", menu.level()));
		// Menunggu bahan bakar bukan berjalan: panelnya dibutuhkan untuk mengisinya
		small = menu.cooking() && plan != null && (menu.state() == CookingStationBlockEntity.State.HEATING || menu.state() == CookingStationBlockEntity.State.WORKING || menu.state() == CookingStationBlockEntity.State.BURNING);
		level.setVisible(!small);
		book.setVisible(!small);
		cook.setPosition(small ? (width + BAR) / 2 - 44 : leftPos + 176, small ? height - 62 : topPos + 196);
		watch();
	}

	/** Belum pernah dibuat = namanya tidak dibocorkan. Masakan beresep selalu terlihat di daftar kanan. */
	private boolean known() {
		return plan != null && plan.problem() == null && (plan.formula() == null || Discovered.of(minecraft.player, CookingStationMenu.KIND).containsKey(plan.formula().id()));
	}

	private static String number(int value) {
		return String.format(Locale.GERMANY, "%,d", value);
	}

	private static void ghost(GuiGraphicsExtractor g, ItemStack stack, int x, int y) {
		g.fakeItem(stack, x, y);
		g.pose().pushMatrix();
		g.fill(x, y, x + 16, y + 16, 0xB01C1F2B);
		g.pose().popMatrix();
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor g) {
		// Tanpa super: dunianya tidak digelapkan dan tidak diburamkan, karena pemain dan stasiunnya yang dilihat
		if (small) {
			bar(g, (width - BAR) / 2, height - 66);
			return;
		}
		int mouseX = g.mouseX(), mouseY = g.mouseY();
		int x = leftPos, y = topPos;
		g.blitSprite(GuiPipeline.TEXTURED, Mineadd.id("panel"), x, y, wide(), imageHeight);
		if (listed) {
			g.fill(x + LIST - 5, y + 18, x + LIST - 4, y + imageHeight - 8, LINE);
		}
		for (Slot slot : menu.slots) {
			g.fill(x + slot.x - 1, y + slot.y - 1, x + slot.x + 17, y + slot.y + 17, slot.index == CookingStationBlockEntity.OUT ? 0xFFE0B04E : DARK);
			g.fill(x + slot.x, y + slot.y, x + slot.x + 16, y + slot.y + 16, HOLE);
		}
		int high = Math.round(16 * menu.fire());
		g.fill(x + 38, y + 66, x + 43, y + 84, DARK);
		g.fillGradient(x + 39, y + 83 - high, x + 42, y + 83, 0xFFFFC25A, 0xFFC2431B);
		thermometer(g, x, y);
		tabs(g, x, y);
		ghosts(g, x, y);
		about(g, x + INFO, y + 20);
		status(g, x + 8, y + BOX);
		if (listed) {
			list(g, x, y, mouseX, mouseY);
		}
	}

	/** Nama masakan, suhu, dan sisa waktunya, tepat di atas hotbar. */
	private void bar(GuiGraphicsExtractor g, int x, int y) {
		g.blitSprite(GuiPipeline.TEXTURED, Mineadd.id("panel"), x, y, BAR, 28);
		boolean burning = menu.burn() > 0, heating = menu.state() == CookingStationBlockEntity.State.HEATING;
		String name = known() ? plan.dish().getHoverName().getString() : menu.method().title().getString();
		int room = BAR - 56;
		g.text(font, font.plainSubstrByWidth(name, room), x + 7, y + 5, GOLD);
		CookRules.Way way = CookRules.way(menu.method());
		int left = Math.max(1, Math.round(plan.time(menu.level()) * (1 - menu.progress()) / 20f / CookRules.speed(menu.method(), menu.heat())));
		Component heat = Component.translatable("mineadd.alloy.heat", number(menu.heat()));
		g.text(font, !menu.method().hot() ? Component.translatable("mineadd.station.left", left) : heating ? Component.translatable("mineadd.station.warming", number(menu.heat()), number(way.min())) : Component.translatable("mineadd.station.heat_left", heat, left), x + 7, y + 15, burning ? BAD : heating ? DIM : GOOD);
		g.fill(x + 6, y + 24, x + BAR - 6, y + 26, DARK);
		g.fill(x + 6, y + 24, x + 6 + Math.round((BAR - 12) * Math.min(1, menu.progress())), y + 25, GOLD);
		g.fill(x + 6, y + 25, x + 6 + Math.round((BAR - 12) * menu.burn()), y + 26, BAD);
	}

	private static int mark(int degrees) {
		return Math.round(Math.clamp(degrees / (float) HOTTEST, 0, 1) * TUBE);
	}

	/** Isinya suhu sekarang; garis kuning = yang dibutuhkan alatnya, garis merah = di atasnya gosong. */
	private void thermometer(GuiGraphicsExtractor g, int x, int y) {
		CookRules.Way way = CookRules.way(menu.method());
		int top = y + TUBE_TOP, low = top + TUBE;
		g.fill(x + 13, top - 1, x + 23, low + 1, DARK);
		g.fill(x + 14, top, x + 22, low, HOLE);
		g.fillGradient(x + 14, low - mark(menu.heat()), x + 22, low, 0xFFFFC25A, 0xFFC2431B);
		if (menu.method().hot()) {
			g.fill(x + 10, low - mark(way.min()) - 1, x + 26, low - mark(way.min()), GOLD);
			if (!Upgrade.neverBurns(menu.level())) {
				g.fill(x + 10, low - mark(way.max()) - 1, x + 26, low - mark(way.max()), BAD);
			}
		}
		Component now = Component.translatable("mineadd.alloy.heat", number(menu.heat()));
		g.text(font, now, x + 9, y + 88, DIM);
	}

	/** Tombol cara masak di atas tiap alat yang bisa memasak: apinya menyala di yang terpilih. */
	private void tabs(GuiGraphicsExtractor g, int x, int y) {
		for (Method method : Method.values()) {
			int left = x + menu.slots.get(CookingStationBlockEntity.TOOLS + method.tool.ordinal()).x - 1, top = y + TAB_TOP;
			boolean chosen = menu.method() == method;
			g.fill(left, top, left + 18, top + 10, chosen ? GOLD : DARK);
			g.fill(left + 1, top + 1, left + 17, top + 10, chosen ? 0xFF8A6A2C : LINE);
			g.fill(left + 5, top + 4, left + 13, top + 6, chosen ? 0xFFFFFFFF : DIM);
		}
	}

	private Method tabAt(double mouseX, double mouseY) {
		int y = (int) mouseY - topPos - TAB_TOP;
		return y < 0 || y >= 10 ? null : Arrays.stream(Method.values()).filter(m -> {
			int x = (int) mouseX - leftPos - menu.slots.get(CookingStationBlockEntity.TOOLS + m.tool.ordinal()).x + 1;
			return x >= 0 && x < 18;
		}).findFirst().orElse(null);
	}

	private void ghosts(GuiGraphicsExtractor g, int x, int y) {
		for (Tool tool : Tool.values()) {
			Slot slot = menu.slots.get(CookingStationBlockEntity.TOOLS + tool.ordinal());
			if (!slot.hasItem()) {
				ghost(g, new ItemStack(Kitchen.tools().get(tool.ordinal())), x + slot.x, y + slot.y);
				if (plan != null && plan.missing().contains(tool) || plan == null && picked != null && picked.tools().contains(tool)) {
					g.outline(x + slot.x - 1, y + slot.y - 1, 18, 18, BAD);
				}
			}
		}
		if (picked != null && plan == null) {
			for (int i = 0; i < picked.parts().size(); i++) {
				Slot slot = menu.slots.get(i);
				if (!slot.hasItem()) {
					ghost(g, Shown.of(picked.parts().get(i)), x + slot.x, y + slot.y);
				}
			}
		}
	}

	/** Cara masak, nama hidangannya, lalu efeknya sebanyak yang muat; lengkapnya saat slot hasil disorot. */
	private void about(GuiGraphicsExtractor g, int x, int y) {
		int bottom = y + 58;
		g.text(font, Component.translatable("mineadd.station.method", menu.method().title()), x, y, DIM);
		y += 12;
		if (plan == null || plan.problem() != null) {
			return;
		}
		if (!known()) {
			wrap(g, Component.translatable("mineadd.station.unknown"), x, y, bottom, GOLD);
			return;
		}
		List<Component> lines = Screen.getTooltipFromItem(minecraft, plan.dish());
		y = wrap(g, plan.dish().getHoverName(), x, y, bottom, GOLD) + 1;
		for (Component line : lines.subList(1, lines.size())) {
			y = wrap(g, line, x, y, bottom, 0xFFE8E6F0);
		}
	}

	private int wrap(GuiGraphicsExtractor g, Component text, int x, int y, int bottom, int color) {
		List<FormattedCharSequence> lines = font.split(text, INFO_WIDE);
		if (y + lines.size() * 10 - 2 > bottom) {
			return bottom; // yang tidak muat utuh tidak ditulis sepotong
		}
		for (FormattedCharSequence line : lines) {
			g.text(font, line, x, y, color);
			y += 10;
		}
		return y;
	}

	/** Apa yang sedang terjadi atau yang masih kurang, dengan kemajuan (kuning) dan hitungan gosong (merah) di bawahnya. */
	private void status(GuiGraphicsExtractor g, int left, int top) {
		g.fill(left, top, left + BOX_WIDE, top + 23, DARK);
		Slot out = menu.slots.get(CookingStationBlockEntity.OUT);
		if (!out.hasItem() && known()) {
			ghost(g, plan.dish(), leftPos + out.x, topPos + out.y);
		}
		CookRules.Way way = CookRules.way(menu.method());
		Component text = Component.translatable("mineadd.station.no_plan");
		int color = DIM;
		CookingStationBlockEntity.State state = menu.state();
		if (state != CookingStationBlockEntity.State.IDLE) {
			boolean done = out.hasItem();
			text = Component.translatable("mineadd.station.state." + (done ? "leave" : state.name().toLowerCase(Locale.ROOT)), number(way.min()), number(menu.heat()), number(way.max()));
			color = state == CookingStationBlockEntity.State.WORKING ? GOOD : state == CookingStationBlockEntity.State.HEATING ? GOLD : BAD;
		} else if (out.hasItem()) {
			text = out.getItem().getHoverName();
			color = GOLD;
		} else if (plan != null && plan.problem() != null) {
			text = plan.problem();
			color = BAD;
		} else if (plan != null && !plan.ready()) {
			text = Component.translatable("mineadd.station.need", plan.missing().stream().map(t -> t.title().getString()).collect(Collectors.joining(", ")));
			color = BAD;
		} else if (plan != null) {
			text = Component.translatable("mineadd.station.ready", plan.dish().getCount() * plan.portions(), Math.max(1, Math.round(plan.time(menu.level()) / 20f)));
			color = GOOD;
		}
		List<FormattedCharSequence> lines = font.split(text, BOX_WIDE - 6);
		for (int i = 0; i < Math.min(2, lines.size()); i++) {
			g.text(font, lines.get(i), left + 3, top + 2 + i * 9, color);
		}
		g.fill(left, top + 21, left + Math.round(BOX_WIDE * Math.min(1, menu.progress())), top + 22, GOLD);
		g.fill(left, top + 22, left + Math.round(BOX_WIDE * menu.burn()), top + 23, BAD);
	}

	private void list(GuiGraphicsExtractor g, int x, int y, int mouseX, int mouseY) {
		for (int i = 0; i < recipes.size(); i++) {
			int cx = x + LIST + i % COLUMNS * CELL, cy = y + LIST_TOP + i / COLUMNS * CELL;
			boolean over = recipeAt(mouseX, mouseY) == i;
			g.fill(cx, cy, cx + 17, cy + 17, recipes.get(i) == picked ? 0xFF8A6A2C : over ? LINE : HOLE);
			g.fakeItem(recipes.get(i).result(), cx, cy);
		}
	}

	private int recipeAt(double mouseX, double mouseY) {
		if (!listed || small) {
			return -1;
		}
		int cx = (int) mouseX - leftPos - LIST, cy = (int) mouseY - topPos - LIST_TOP;
		if (cx < 0 || cy < 0 || cx >= COLUMNS * CELL) {
			return -1;
		}
		int i = cy / CELL * COLUMNS + cx / CELL;
		return i < recipes.size() ? i : -1;
	}

	@Override
	protected boolean hasClickedOutside(double x, double y) {
		return x < leftPos || y < topPos || x >= leftPos + wide() || y >= topPos + imageHeight;
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
		return small || super.mouseDragged(event, dx, dy);
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		return small ? cook.mouseReleased(event) : super.mouseReleased(event);
	}

	/** Selama bar kecil, slotnya tidak terlihat, jadi tombol angka dan Q tidak boleh menyentuhnya. */
	@Override
	public boolean keyPressed(KeyEvent event) {
		if (!small) {
			return super.keyPressed(event);
		}
		if (event.isEscape() || minecraft.options.keyInventory.matches(event)) {
			onClose();
		}
		return true;
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean twice) {
		if (small) {
			return cook.mouseClicked(event, twice);
		}
		int recipe = recipeAt(event.x(), event.y());
		Method tab = tabAt(event.x(), event.y());
		if (tab != null) {
			press(CookingStationMenu.METHOD + tab.ordinal());
			return true;
		}
		if (recipe >= 0) {
			picked = recipes.get(recipe);
			press(CookingStationMenu.FILL + recipe * 2 + (Minecraft.getInstance().hasShiftDown() ? 1 : 0));
			return true;
		}
		return super.mouseClicked(event, twice);
	}

	@Override
	protected void extractLabels(GuiGraphicsExtractor g) {
		g.text(font, Fonts.name(title), 8, 7, GOLD);
		if (!listed) {
			return;
		}
		g.text(font, Component.translatable("mineadd.station.recipes"), LIST, 8, DIM);
		int y = LIST_TOP + (recipes.size() + COLUMNS - 1) / COLUMNS * CELL + 4;
		for (FormattedCharSequence line : font.split(Component.translatable("mineadd.station.found", number(Discovered.of(minecraft.player, CookingStationMenu.KIND).size()), number(CookRules.count())), COLUMNS * CELL)) {
			g.text(font, line, LIST, y, DIM);
			y += 10;
		}
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g) {
		if (small) {
			cook.extractRenderState(g);
			return;
		}
		int mouseX = g.mouseX(), mouseY = g.mouseY();
		super.extractRenderState(g);
		int i = recipeAt(mouseX, mouseY);
		if (i >= 0) {
			g.setComponentTooltipForNextFrame(font, about(recipes.get(i)), mouseX, mouseY);
		} else if (tabAt(mouseX, mouseY) != null) {
			Method tab = tabAt(mouseX, mouseY);
			CookRules.Way way = CookRules.way(tab);
			g.setComponentTooltipForNextFrame(font, List.of(tab.title(), (tab.hot() ? Component.translatable("mineadd.station.method.heat", number(way.min()), number(way.max())) : Component.translatable("mineadd.station.method.cold")).withStyle(ChatFormatting.GRAY),
					Component.translatable("mineadd.method." + tab.id() + ".tip").withStyle(ChatFormatting.GRAY)), mouseX, mouseY);
		} else if (Shown.slot(getHoveredSlot()) == menu.slots.get(CookingStationBlockEntity.OUT) && !menu.slots.get(CookingStationBlockEntity.OUT).hasItem() && known()) {
			g.setTooltipForNextFrame(font, plan.dish(), mouseX, mouseY);
		}
		for (Tool tool : Tool.values()) {
			Slot slot = menu.slots.get(CookingStationBlockEntity.TOOLS + tool.ordinal());
			if (slot == Shown.slot(getHoveredSlot()) && !slot.hasItem()) {
				g.setTooltipForNextFrame(font, tool.title(), mouseX, mouseY);
			}
		}
	}

	/** Bahan yang ada di tas atau grid berwarna hijau, yang belum ada merah. */
	private List<Component> about(StationRecipe recipe) {
		List<Component> lines = new ArrayList<>(Screen.getTooltipFromItem(minecraft, recipe.result()));
		for (Ingredient part : recipe.parts()) {
			boolean have = menu.slots.stream().anyMatch(s -> part.test(s.getItem()));
			lines.add(Component.literal(have ? "+ " : "- ").append(Shown.of(part).getHoverName()).withStyle(have ? ChatFormatting.GREEN : ChatFormatting.RED));
		}
		MutableComponent tools = Component.empty();
		for (Tool tool : recipe.tools()) {
			tools.append(tools.getSiblings().isEmpty() ? "" : ", ").append(tool.title());
		}
		lines.add(Component.translatable("mineadd.station.uses", tools, recipe.method().title()).withStyle(ChatFormatting.GRAY));
		lines.add(Component.translatable("mineadd.station.fill", Upgrade.batch(menu.level())).withStyle(ChatFormatting.DARK_GRAY));
		return lines;
	}
}
