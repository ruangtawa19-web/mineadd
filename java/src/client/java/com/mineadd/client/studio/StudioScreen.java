package com.mineadd.client.studio;

import com.mineadd.Mineadd;
import com.mineadd.studio.StudioContent;
import com.mineadd.studio.StudioInstaller;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.util.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.MultiLineTextWidget;
import net.minecraft.client.gui.screens.AlertScreen;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.ChatFormatting;

/** Daftar paket Studio yang terpasang, dan pemasangan paket baru dengan menyeret file .zip. */
public class StudioScreen extends Screen {
	private static final int MAX_LINES = 8;
	private final Screen parent;

	public StudioScreen(Screen parent) {
		super(text("title"));
		this.parent = parent;
	}

	private static MutableComponent text(String key, Object... args) {
		return Component.translatable("mineadd.studio." + key, args);
	}

	public static void addTitleButton() {
		ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
			if (screen instanceof TitleScreen) {
				Screens.getButtons(screen).add(Button.builder(text("title"), b -> client.setScreen(new StudioScreen(screen)))
						.bounds(4, 4, 100, 20).build());
			}
		});
	}

	@Override
	protected void init() {
		MutableComponent body = text("hint").append("\n\n");
		List<String> loaded = StudioContent.loaded();
		if (loaded.isEmpty()) {
			body.append(text("empty")).append("\n");
		}
		loaded.stream().limit(MAX_LINES).forEach(line -> body.append(line + "\n"));
		StudioContent.problems().stream().limit(MAX_LINES).forEach(line ->
				body.append(Component.literal(line + "\n").withStyle(ChatFormatting.YELLOW)));
		int textWidth = Math.min(width - 40, 340);
		addRenderableWidget(new MultiLineTextWidget((width - textWidth) / 2, 40, body, font).setMaxWidth(textWidth));
		addRenderableWidget(Button.builder(text("open_folder"), b -> Util.getPlatform().openPath(StudioContent.folder()))
				.bounds(width / 2 - 154, height - 28, 150, 20).build());
		addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, b -> onClose())
				.bounds(width / 2 + 4, height - 28, 150, 20).build());
	}

	@Override
	public void renderBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partial) {
		super.renderBackground(graphics, mouseX, mouseY, partial);
		int panelWidth = Math.min(width - 16, 368);
		graphics.blitSprite(Mineadd.id("panel"), (width - panelWidth) / 2, 8, panelWidth, height - 42);
	}

	@Override
	public void render(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partial) {
		super.render(graphics, mouseX, mouseY, partial);
		graphics.drawCenteredString(font, title, width / 2, 18, 0xE9C46A);
	}

	@Override
	public void onClose() {
		minecraft.setScreen(parent);
	}

	/** @return false kalau file itu bukan untuk Mineadd dan harus ditangani Minecraft */
	public static boolean onDrop(List<Path> paths) {
		Minecraft mc = Minecraft.getInstance();
		Screen back = mc.screen;
		if (back == null || paths.size() != 1 || !StudioInstaller.isZip(paths.get(0))) {
			return false;
		}
		StudioInstaller.Info info;
		try {
			info = StudioInstaller.inspect(paths.get(0));
		} catch (IOException e) {
			if (back instanceof StudioScreen) {
				mc.setScreen(new AlertScreen(() -> mc.setScreen(back), text("failed"), Component.literal(e.getMessage())));
				return true;
			}
			return false;
		}
		mc.setScreen(new ConfirmScreen(yes -> {
			if (yes) {
				install(mc, back, info);
			} else {
				mc.setScreen(back);
			}
		}, text("install"), text("install.detail", info.file().getFileName().toString(), info.items(), info.mobs(), info.namespace())));
		return true;
	}

	private static void install(Minecraft mc, Screen back, StudioInstaller.Info info) {
		try {
			StudioInstaller.stage(StudioContent.folder(), info);
		} catch (IOException e) {
			Mineadd.LOG.error("Paket {} gagal disalin", info.file(), e);
			mc.setScreen(new AlertScreen(() -> mc.setScreen(back), text("failed"), Component.literal(e.getMessage())));
			return;
		}
		// Di dalam world tidak ada tombol tutup, supaya progres selalu tersimpan lewat menu biasa.
		if (mc.level != null) {
			mc.setScreen(new AlertScreen(() -> mc.setScreen(back), text("done"), text("done.detail")));
			return;
		}
		mc.setScreen(new ConfirmScreen(quit -> {
			if (quit) {
				mc.stop();
			} else {
				mc.setScreen(back);
			}
		}, text("done"), text("done.detail"), text("quit"), text("later")));
	}
}
