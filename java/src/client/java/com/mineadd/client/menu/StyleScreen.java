package com.mineadd.client.menu;

import com.mineadd.client.cutscene.BlockCamera;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

/** Pilih gaya inventori. Muncul sekali sebelum masuk dunia, dan bisa dibuka lagi dari pilih dunia, jeda, atau inventorinya sendiri. */
class StyleScreen extends Screen {
	private static final Identifier ABYSS = Stage.picture("menu/jurang");
	private static final float WIDE = 132, TALL = 68;

	private final class Choice extends Plate {
		private final InventoryStyle style;
		private float raised;

		Choice(InventoryStyle style, float x) {
			super(StyleScreen.this.stage, x, 66, WIDE, TALL + 38, 1, style.title(), () -> choose(style));
			this.style = style;
		}

		@Override
		protected void extractContents(GuiGraphicsExtractor g) {
			boolean lit = isHighlighted(), now = InventoryStyle.isChosen() && InventoryStyle.current() == style;
			raised = Mth.lerp(0.3f, raised, lit ? 5 : 0);
			float y = top - raised;
			stage.frame(g, left, y, wide, tall, 1, lit ? 0xFFFFFFFF : now ? 0xFFF7DC84 : 0xFF4A5A98);
			stage.rect(g, left, y, wide, tall, lit ? 0xFF1F9E98 : 0xE8121A36);
			stage.picture(g, Stage.picture("inventori/gaya_" + style.id()), left, y, WIDE, TALL, 1);
			stage.write(g, getMessage(), left + 6, y + TALL + 16, 1, 0, now ? 0xFFF7DC84 : 0xFFFFFFFF);
			stage.write(g, style.about(), left + 6, y + TALL + 29, 0.5f, 0, 0xFFD0DAFF);
		}
	}

	private final Screen back, next;
	private Stage stage;

	/** next = layar yang dibuka sesudah memilih. */
	StyleScreen(Screen back, Screen next) {
		super(Component.translatable("mineadd.inventory.choose"));
		this.back = back;
		this.next = next;
	}

	@Override
	protected void init() {
		stage = new Stage(width, height);
		addRenderableWidget(new Choice(InventoryStyle.LEMBAH, -208));
		addRenderableWidget(new Choice(InventoryStyle.RAK, -WIDE / 2));
		addRenderableWidget(new Choice(InventoryStyle.GELAR, 208 - WIDE));
		addRenderableWidget(new Plate(stage, -208, 214, 62, 15, 0.75f, CommonComponents.GUI_BACK, this::onClose));
		addRenderableWidget(new Plate(stage, -66, 214, 132, 15, 0.75f, InventoryStyle.KLASIK.title(), () -> choose(InventoryStyle.KLASIK)));
		addRenderableWidget(new Plate(stage, 208 - WIDE, 214, WIDE, 15, 0.75f, Component.translatable(InventoryStyle.showsHelmet() ? "mineadd.inventory.helmet.on" : "mineadd.inventory.helmet.off"), () -> {
			InventoryStyle.helmet(!InventoryStyle.showsHelmet());
			rebuildWidgets();
		}));
		addRenderableWidget(new Plate(stage, -66, 231, 132, 13, 0.65f, Component.translatable(BlockCamera.isOn() ? "mineadd.camera.block.on" : "mineadd.camera.block.off"), () -> {
			BlockCamera.turn(!BlockCamera.isOn());
			rebuildWidgets();
		}));
	}

	private void choose(InventoryStyle style) {
		InventoryStyle.choose(style);
		open(next);
	}

	/** Inventorinya dibuat ulang supaya gaya yang baru langsung terlihat. */
	private void open(Screen screen) {
		if (screen instanceof SceneInventoryScreen || screen instanceof Menus.ClassicInventory) {
			minecraft.gui.setScreen(new InventoryScreen(minecraft.player));
		} else {
			minecraft.gui.setScreen(screen);
		}
	}

	@Override
	public void onClose() {
		open(back);
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor g) {
		float seconds = Stage.seconds();
		stage.backdrop(g, ABYSS, Mth.sin(seconds * 0.2f) * 8, 1);
		stage.rect(g, -300, 0, 600, Stage.HEIGHT, 0x60060818);
		stage.motes(g, 40, seconds, 10, 3, 1.2f, 0xB0B8FFF4, 0, 248);
		stage.write(g, title, -208, 34, 1.5f, 0, 0xFFFFFFFF);
		stage.write(g, Component.translatable("mineadd.inventory.choose.hint"), -207, 48, 0.5f, 0, 0xFFB8C4F0);
		stage.curtains(g, 0);
	}
}
