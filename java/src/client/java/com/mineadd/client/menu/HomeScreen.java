package com.mineadd.client.menu;

import net.minecraft.client.Minecraft;
import com.mineadd.Mineadd;
import com.mineadd.client.studio.StudioScreen;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.SharedConstants;
import net.minecraft.util.Util;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.CreditsAndAttributionScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.multiplayer.SafetyScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

/** Menu utama: kerajaan di belakang, lima kartu di bawah. Kartu yang disorot membesar. */
public class HomeScreen extends TitleScreen {
	private static final Identifier SKY = Stage.picture("menu/langit"), LAND = Stage.picture("menu/kerajaan"), LOGO = Stage.picture("menu/logo");
	private static final float SMALL_WIDTH = 76, SMALL_HEIGHT = 56, BIG_WIDTH = 96, BIG_HEIGHT = 66, GAP = 4, BOTTOM = 240;
	private static final float FLOW = 480 + 90;

	private final class Card extends Plate {
		private final ItemStack icon;
		private float grown;

		Card(String text, String item, Runnable action) {
			super(HomeScreen.this.stage, 0, 0, 0, 0, 1, Component.translatable(text), action);
			// Sebelum dunia dimuat item belum punya komponen, jadi modelnya disebut langsung
			Identifier id = Mineadd.id(item);
			icon = new ItemStack(Holder.direct(BuiltInRegistries.ITEM.getValue(id), DataComponentMap.builder().set(DataComponents.ITEM_MODEL, id).build()));
		}

		@Override
		protected void extractContents(GuiGraphicsExtractor g) {
			boolean big = this == picked;
			stage.frame(g, left, top, wide, tall, 1, big ? 0xFFFFFFFF : 0xFF5A5CC8);
			stage.rect(g, left, top, wide, tall, big ? 0xF04A3AD8 : 0xD8161440);
			float size = stage.whole(Mth.lerp(grown, 1.5f, 2));
			g.pose().pushMatrix();
			g.pose().translate(stage.snap(stage.x(left + wide / 2) - 8 * size), stage.snap(stage.y(top + tall * 0.36f) - 8 * size));
			g.pose().scale(size, size);
			g.item(icon, 0, 0);
			g.pose().popMatrix();
			float text = stage.measure(getMessage(), grown > 0.5f ? 1 : 0.75f) > wide - 6 ? 0.5f : grown > 0.5f ? 1 : 0.75f;
			stage.write(g, getMessage(), left + wide / 2, top + tall - 9, text, 0.5f, 0xFFFFFFFF);
		}
	}

	private Stage stage;
	private final List<Card> cards = new ArrayList<>();
	private Card picked;
	private long last;
	private float lean;

	@Override
	protected void init() {
		stage = new Stage(width, height);
		int before = picked == null ? 0 : cards.indexOf(picked);
		cards.clear();
		cards.add(new Card("mineadd.home.play", "ember_greatsword", () -> minecraft.gui.setScreen(new SelectWorldScreen(this))));
		cards.add(new Card("mineadd.home.together", "grave_shield", () -> minecraft.gui.setScreen(minecraft.options.skipMultiplayerWarning ? new JoinMultiplayerScreen(this) : new SafetyScreen(this))));
		cards.add(new Card("mineadd.studio.title", "spell_scroll", () -> minecraft.gui.setScreen(new StudioScreen(this))));
		cards.add(new Card("mineadd.home.options", "warden_hammer", () -> minecraft.gui.setScreen(new OptionsScreen(this, minecraft.options))));
		cards.add(new Card("menu.quit", "umbra_boots", minecraft::stop));
		cards.get(1).active = minecraft.allowsMultiplayer();
		picked = cards.get(before);
		picked.grown = 1;
		arrange();
		cards.forEach(this::addRenderableWidget);
		Component credit = Component.literal("Minecraft " + SharedConstants.getCurrentVersion().name() + "  Copyright Mojang AB. Do not distribute!");
		addRenderableWidget(new Plate(stage, 212 - stage.measure(credit, 0.5f), 1, stage.measure(credit, 0.5f), 9, 0.5f, credit, () -> minecraft.gui.setScreen(new CreditsAndAttributionScreen(this))) {
			@Override
			protected void extractContents(GuiGraphicsExtractor g) {
				stage.write(g, getMessage(), left, top + 7, 0.5f, 0, isHighlighted() ? 0xFFFFFFFF : 0xC0FFFFFF);
			}
		});
	}

	private void arrange() {
		float x = -(4 * SMALL_WIDTH + BIG_WIDTH + 4 * GAP) / 2;
		for (Card card : cards) {
			float w = Mth.lerp(card.grown, SMALL_WIDTH, BIG_WIDTH), h = Mth.lerp(card.grown, SMALL_HEIGHT, BIG_HEIGHT);
			card.place(x, BOTTOM - h, w, h);
			x += w + GAP;
		}
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor g) {}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g) {
		int mouseX = g.mouseX(), mouseY = g.mouseY();
		long now = Util.getMillis();
		float passed = Math.min(0.1f, (now - last) / 1000f);
		last = now;
		for (Card card : cards) {
			if (card.active && (card.isMouseOver(mouseX, mouseY) || card.isFocused() && minecraft.getLastInputType().isKeyboard())) {
				picked = card;
			}
		}
		for (Card card : cards) {
			card.grown = Math.clamp(card.grown + (card == picked ? passed : -passed) * 8, 0, 1);
		}
		arrange();
		lean = Mth.lerp(1 - (float) Math.exp(-passed * 4), lean, Math.clamp(stage.stageX(mouseX) / 240, -1, 1));
		scenery(g);
		stage.rect(g, -300, 150, 600, 98, 0x38080A20);
		float bob = Mth.sin(Stage.seconds() * 1.2f) * 1.5f;
		stage.picture(g, LOGO, -67, 14 + bob, 134, 30, 1);
		stage.curtains(g, 0);
		for (AbstractWidget button : Screens.getWidgets(this)) { // termasuk tombol yang ditambahkan mod lain
			button.extractRenderState(g);
		}
	}

	private void scenery(GuiGraphicsExtractor g) {
		float seconds = Stage.seconds();
		stage.backdrop(g, SKY, -lean * 2, 1);
		for (int i = 0; i < 7; i++) {
			// Yang kecil lebih jauh, jadi lebih pelan
			float size = 0.6f + 0.13f * (i * 3 % 7), x = Mth.frac(i * 0.37f + seconds * 0.0016f * size * size) * FLOW - FLOW / 2 - 45;
			float w = 128 * size, y = 24 + i * 5 % 7 * 11;
			stage.picture(g, Stage.picture("menu/awan_" + i % 3), x - lean * 3 * size, y, w, w / 4, 0.92f);
		}
		stage.backdrop(g, LAND, -lean * 7, 1);
		stage.motes(g, 36, seconds, 5, 6, 1, 0xB0FFF0B8, 90, 240);
	}
}
