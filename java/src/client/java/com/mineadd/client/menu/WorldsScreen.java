package com.mineadd.client.menu;

import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import com.mineadd.Mineadd;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import net.minecraft.util.Util;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.client.gui.screens.worldselection.WorldSelectionList;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.LevelStorageException;
import net.minecraft.world.level.storage.LevelStorageSource.LevelCandidates;
import net.minecraft.world.level.storage.LevelSummary;
import com.mojang.blaze3d.platform.InputConstants;

/** Pilih dunia: tiap dunia satu pulau yang melayang di jurang. Mengubah nama dan menghapus tetap di daftar bawaan. */
class WorldsScreen extends Screen {
	private static final Identifier ABYSS = Stage.picture("menu/jurang"), RUBBLE = Stage.picture("menu/puing");
	private static final String[] ISLANDS = {"cherry", "snow", "sand", "moss", "crypt"};
	private final Screen parent;
	private Stage stage;
	private CompletableFuture<List<LevelSummary>> loading;
	private List<LevelSummary> worlds;
	private int picked;
	/** Bergeser halus menuju picked. */
	private float shown;
	private long last;

	/** Letak satu pulau: off = selisihnya dari yang dipilih. */
	private record Spot(float x, float y, float size) {
		static Spot at(float off) {
			float away = Math.min(1, Math.abs(off)), beyond = Math.max(0, Math.abs(off) - 1);
			float x = off < 0 ? -64 + 104 * off : -64 + 92 * off;
			return new Spot(x, Mth.lerp(away, 118, 74), Mth.lerp(away, 1, 0.52f) * (1 - Math.min(1, beyond)));
		}
	}

	WorldsScreen(Screen parent) {
		super(Component.translatable("mineadd.worlds.title"));
		this.parent = parent;
	}

	@Override
	protected void init() {
		stage = new Stage(width, height);
		if (loading == null) {
			load();
			if (minecraft.gui.screen() != this) {
				return;
			}
		}
		addRenderableWidget(new Plate(stage, -208, 222, 62, 15, 0.75f, CommonComponents.GUI_BACK, this::onClose));
		addRenderableWidget(new Plate(stage, -140, 222, 68, 15, 0.75f, Component.translatable("mineadd.worlds.new"), () -> CreateWorldScreen.openFresh(minecraft, () -> minecraft.gui.setScreen(this))));
		addRenderableWidget(new Plate(stage, -66, 222, 62, 15, 0.75f, Component.translatable("mineadd.worlds.list"), () -> minecraft.gui.setScreen(new Menus.WorldList(this))));
		addRenderableWidget(Plate.endingAt(stage, 208, 222, 15, 0.75f, Menus.label(), () -> minecraft.gui.setScreen(new StyleScreen(this, this))));
	}

	private void load() {
		try {
			LevelCandidates found = minecraft.getLevelSource().findLevelCandidates();
			if (found.isEmpty()) {
				loading = CompletableFuture.completedFuture(List.of());
				CreateWorldScreen.openFresh(minecraft, this::onClose);
				return;
			}
			loading = minecraft.getLevelSource().loadLevelSummaries(found);
		} catch (LevelStorageException e) {
			Mineadd.LOG.error("Daftar dunia tidak bisa dibaca", e);
			loading = CompletableFuture.completedFuture(List.of());
		}
	}

	/** Dipanggil lagi sesudah kembali dari layar lain, karena dunianya bisa sudah dihapus atau diganti namanya. */
	@Override
	public void added() {
		if (worlds != null) {
			worlds = null;
			loading = null;
		}
	}

	@Override
	public void tick() {
		if (worlds == null && loading != null && loading.isDone()) {
			worlds = loading.isCompletedExceptionally() ? List.of() : loading.join().stream().sorted().toList();
			picked = Math.clamp(picked, 0, Math.max(0, worlds.size() - 1));
			shown = picked;
		}
	}

	@Override
	public void onClose() {
		minecraft.gui.setScreen(parent == null ? new HomeScreen() : parent);
	}

	private void pick(int index) {
		if (worlds != null && index >= 0 && index < worlds.size() && index != picked) {
			picked = index;
			click();
		}
	}

	private void click() {
		minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1, 0.25f));
	}

	private void join() {
		if (worlds == null || worlds.isEmpty()) {
			return;
		}
		click();
		LevelSummary world = worlds.get(picked);
		// Dunia yang rusak, terkunci, atau perlu diubah dulu ditangani daftar bawaan, lengkap dengan peringatannya
		if (world.isDisabled() || !world.primaryActionActive() || world instanceof LevelSummary.SymlinkLevelSummary || world.requiresManualConversion()) {
			minecraft.gui.setScreen(new Menus.WorldList(this));
			return;
		}
		minecraft.createWorldOpenFlows().openWorld(world.getLevelId(), () -> minecraft.gui.setScreen(this));
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean twice) {
		double x = event.x(), y = event.y();
		if (super.mouseClicked(event, twice)) {
			return true;
		}
		int at = event.button() == InputConstants.MOUSE_BUTTON_LEFT ? under(x, y) : -1;
		if (at < 0) {
			return false;
		}
		if (at == picked) {
			join();
		} else {
			pick(at);
		}
		return true;
	}

	private int under(double x, double y) {
		float sx = stage.stageX(x), sy = stage.stageY(y);
		for (int i = 0; worlds != null && i < worlds.size(); i++) {
			Spot spot = Spot.at(i - picked);
			if (spot.size > 0.3f && Math.abs(sx - spot.x) < 48 * spot.size && sy > spot.y - 62 * spot.size && sy < plateY(spot) + 26 * spot.size) {
				return i;
			}
		}
		return -1;
	}

	private static float plateY(Spot spot) {
		return spot.y + 63 * spot.size;
	}

	@Override
	public boolean mouseScrolled(double x, double y, double across, double up) {
		pick(picked - (int) Math.signum(up == 0 ? -across : up));
		return true;
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (event.key() == InputConstants.KEY_LEFT || event.key() == InputConstants.KEY_RIGHT) {
			pick(picked + (event.key() == InputConstants.KEY_LEFT ? -1 : 1));
			return true;
		}
		if (event.isConfirmation() && getFocused() == null) {
			join();
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor g) {
		int mouseX = g.mouseX(), mouseY = g.mouseY();
		long now = Util.getMillis();
		float passed = Math.min(0.1f, (now - last) / 1000f), seconds = Stage.seconds();
		last = now;
		shown = Mth.lerp(1 - (float) Math.exp(-passed * 9), shown, picked);
		stage.backdrop(g, ABYSS, Math.clamp(-shown * 6, -50, 50), 1);
		rubble(g, stage, seconds, 14, 9);
		if (worlds != null) {
			// Yang dipilih digambar terakhir
			for (int i = 0; i < worlds.size(); i++) {
				if (i != picked) {
					island(g, i, seconds, mouseX, mouseY);
				}
			}
			if (!worlds.isEmpty()) {
				island(g, picked, seconds, mouseX, mouseY);
			}
		}
		Figure.draw(g, stage.x(118), stage.y(160 + Mth.sin(seconds * 0.9f) * 4), 47 * stage.scale, 18 + Mth.sin(seconds * 0.5f) * 8, -8, 10 + Mth.sin(seconds * 0.7f) * 4, Figure.FLOAT, ItemStack.EMPTY, 0);
		stage.motes(g, 44, seconds, 12, 3, 1.3f, 0xC0B8FFF4, 0, 248);
		stage.write(g, title, -208, 27, 1, 0, 0xFFFFFFFF);
		if (worlds != null && worlds.size() > 1) {
			stage.write(g, Component.literal(picked + 1 + " / " + worlds.size()), -208, 40, 0.5f, 0, 0xFFB8C4F0);
		}
		stage.curtains(g, 0);
	}

	/** Puing yang terlewati saat jatuh. */
	static void rubble(GuiGraphicsExtractor g, Stage stage, float seconds, int count, float speed) {
		for (int i = 0; i < count; i++) {
			float size = 6 + 16 * Mth.frac(i * 0.443f), pace = speed * (0.5f + size / 16);
			float y = 260 - Mth.frac(i * 0.618f + seconds * pace / 280) * 280, x = Mth.frac(i * 0.381f + 0.2f) * 500 - 250;
			stage.spin(g, RUBBLE, x, y, size, seconds * (12 + i * 5 % 30) * (i % 2 == 0 ? 1 : -1), 0.9f);
		}
	}

	private void island(GuiGraphicsExtractor g, int i, float seconds, int mouseX, int mouseY) {
		Spot spot = Spot.at(i - shown);
		if (spot.size < 0.05f) {
			return;
		}
		LevelSummary world = worlds.get(i);
		boolean main = i == picked;
		float bob = Mth.sin(seconds * 0.8f + i * 2) * 2.5f * spot.size, w = 118 * spot.size, h = w * 1.2f;
		String look = ISLANDS[Math.floorMod(world.getLevelId().hashCode(), ISLANDS.length)];
		stage.picture(g, Stage.picture("menu/pulau_" + look), spot.x - w / 2, spot.y - h / 2 + bob, w, h, Math.min(1, spot.size * 2));
		if (spot.size < 0.4f) {
			return;
		}
		boolean lit = under(mouseX, mouseY) == i;
		float wide = main ? 96 : 76, tall = main ? 26 : 21, x = spot.x - wide / 2, y = plateY(spot);
		stage.frame(g, x, y, wide, tall, 1, main ? 0xFF8CF6E4 : lit ? 0xFFFFFFFF : 0xFF4A5A98);
		stage.rect(g, x, y, wide, tall, main ? lit ? 0xFF28BCB2 : 0xFF1F9E98 : 0xE0121A36);
		Component name = Component.literal(world.getLevelName().isBlank() ? world.getLevelId() : world.getLevelName());
		float size = main ? 0.75f : 0.5f;
		while (name.getString().length() > 4 && stage.measure(name, size) > wide - 6) {
			name = Component.literal(name.getString().substring(0, name.getString().length() - 3).stripTrailing() + "..");
		}
		stage.write(g, name, spot.x, y + tall * 0.45f, size, 0.5f, 0xFFFFFFFF);
		Component info = world.isHardcore() ? Component.translatable("gameMode.hardcore") : world.getGameMode().getShortDisplayName();
		if (world.getLastPlayed() > 0) {
			info = info.copy().append(", " + WorldSelectionList.DATE_FORMAT.format(ZonedDateTime.ofInstant(Instant.ofEpochMilli(world.getLastPlayed()), ZoneId.systemDefault())));
		}
		stage.write(g, info, spot.x, y + tall - 4, 0.5f, 0.5f, main ? 0xFFE0FFF8 : 0xFFA8B4E8);
	}
}
