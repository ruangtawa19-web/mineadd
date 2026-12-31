package com.mineadd.client.ui;

import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.gui.GuiPipeline;
import com.mineadd.Mineadd;
import com.mineadd.net.MapPayload;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/** Peta satu lantai penuh: geser dengan mouse, perbesar dengan roda. Game tetap berjalan di belakangnya. */
final class MapScreen extends Screen {
	private static final int GOLD = 0xFFE9C46A, DIM = 0xFF9AA2B8;
	private double centerX, centerZ;
	private float zoom;

	MapScreen() {
		super(Component.translatable("key.mineadd.map"));
	}

	@Override
	protected void init() {
		if (zoom == 0) {
			centerX = DungeonMap.map().centerX();
			zoom = least();
		}
	}

	private float least() {
		return Math.min(width - 32, height - 62) / (float) (DungeonMap.map().size() + 24);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g) {
		int mouseX = g.mouseX(), mouseY = g.mouseY();
		super.extractRenderState(g);
		if (!DungeonMap.isReady(minecraft.player)) {
			onClose();
			return;
		}
		MapPayload map = DungeonMap.map();
		g.blitSprite(GuiPipeline.TEXTURED, Mineadd.id("panel"), 8, 8, width - 16, height - 16);
		Component title = Component.translatable("mineadd.floor.title", map.floor() + 1).append(" · ").append(Component.translatable(map.name()));
		Fonts.centered(g, font, Fonts.name(title), width / 2f, 23, GOLD);
		DungeonMap.draw(g, 16, 29, width - 32, height - 62, centerX, centerZ, zoom, g.partialTicks());
		Component goal = DungeonMap.length() == 0 ? Component.empty() : Component.empty().append(DungeonMap.goal()).append(": ").append(Component.translatable("mineadd.map.far", DungeonMap.length()));
		g.text(font, goal, 18, height - 26, GOLD, true);
		Component help = Component.translatable("mineadd.map.help");
		g.text(font, help, Math.max(24 + font.width(goal), width - 18 - font.width(help)), height - 26, DIM, true);
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
		MapPayload map = DungeonMap.map();
		if (map != null) {
			double half = map.size() / 2.0;
			centerX = Math.clamp(centerX - dx / zoom, map.centerX() - half, map.centerX() + half);
			centerZ = Math.clamp(centerZ - dy / zoom, -half, half);
		}
		return true;
	}

	@Override
	public boolean mouseScrolled(double x, double y, double sideways, double by) {
		if (DungeonMap.map() != null) {
			float before = zoom;
			zoom = Math.clamp(zoom * (by > 0 ? 1.25f : 0.8f), least(), Math.max(least(), 3));
			// Titik di bawah kursor tetap di tempatnya
			double left = x - width / 2.0, top = y - (29 + (height - 62) / 2.0);
			centerX += left / before - left / zoom;
			centerZ += top / before - top / zoom;
		}
		return true;
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (DungeonMap.OPEN.matches(event)) {
			onClose();
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
