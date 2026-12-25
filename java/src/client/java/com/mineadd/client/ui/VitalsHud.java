package com.mineadd.client.ui;

import com.mineadd.Mineadd;
import com.mineadd.magic.Skill;
import com.mineadd.magic.Vitals;
import com.mineadd.net.SkillPayload;
import com.mineadd.net.VitalsPayload;
import com.mineadd.registry.ModItems;
import com.mineadd.registry.ModSounds;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.glfw.GLFW;

/** Mana di atas nyawa, energi di atas makanan, dan kotak tombol cepat di kanan bar tombol. Juga tombol langsung untuk memakainya; kombonya di Combo. */
public final class VitalsHud {
	static final String CATEGORY = "key.categories.mineadd";
	/** Ketuk = menghindar, tahan = kombo, lihat Combo. */
	public static final KeyMapping HOLD = new KeyMapping("key.mineadd.dodge", GLFW.GLFW_KEY_LEFT_ALT, CATEGORY);
	/**
	 * Satu tombol langsung untuk tiap skill, di samping kombonya. Sengaja kosong dan bisa diisi di menu Kontrol.
	 * Tombol bawaan harus yang belum dipakai Minecraft (C dan X sudah) maupun Iris (R, K, dan O sudah).
	 */
	private static final Map<Skill, KeyMapping> KEYS = new EnumMap<>(Skill.class);

	static {
		for (Skill skill : Skill.values()) {
			if (skill != Skill.LANCE && skill != Skill.DODGE) {
				// Dua ini dulu memakai Z dan G. Namanya diganti supaya pengaturan lama yang tersimpan tidak merebut tombol cepat
				String id = skill == Skill.CHAIN || skill == Skill.NOVA ? "direct." + skill.id() : skill.id();
				KEYS.put(skill, new KeyMapping("key.mineadd." + id, GLFW.GLFW_KEY_UNKNOWN, CATEGORY));
			}
		}
	}

	/** Tombol cepat: isinya dipilih di ComboScreen, bawaannya dua skill menghindar. */
	static final List<KeyMapping> QUICK = List.of(new KeyMapping("key.mineadd.quick1", GLFW.GLFW_KEY_Z, CATEGORY), new KeyMapping("key.mineadd.quick2", GLFW.GLFW_KEY_G, CATEGORY));

	/** Tongkat lain yang memakai mana. */
	private static final TagKey<Item> WANDS = TagKey.create(Registries.ITEM, Mineadd.id("wands"));
	private static final ResourceLocation FRAME = Mineadd.id("vital/frame"), SLOT = Mineadd.id("skill/slot"), READY = Mineadd.id("skill/slot_ready"), MOUSE = Mineadd.id("skill/mouse");
	private static final int LENGTH = 71, SLOT_SIZE = 22, HOTBAR = 91, FLASH = 12;

	private static float mana = Vitals.MAX, energy = Vitals.MAX;
	private static float shownMana = Vitals.MAX, shownEnergy = Vitals.MAX;
	private static final int[] COOLDOWN = new int[Skill.values().length];
	private static int manaFlash, energyFlash;

	private VitalsHud() {}

	public static List<KeyMapping> keys() {
		List<KeyMapping> all = new ArrayList<>(List.of(HOLD, ComboScreen.OPEN));
		all.addAll(QUICK);
		all.addAll(KEYS.values());
		all.addAll(CraftHud.KEYS);
		return all;
	}

	public static void update(VitalsPayload payload) {
		mana = payload.mana();
		energy = payload.energy();
		for (int i = 0; i < COOLDOWN.length && i < payload.cooldowns().size(); i++) {
			COOLDOWN[i] = payload.cooldowns().get(i);
		}
	}

	public static void clear() {
		mana = energy = shownMana = shownEnergy = Vitals.MAX;
		Arrays.fill(COOLDOWN, 0);
		manaFlash = energyFlash = 0;
	}

	public static boolean ready(Skill skill) {
		LocalPlayer player = Minecraft.getInstance().player;
		return COOLDOWN[skill.ordinal()] <= 0 && player != null && (player.getAbilities().instabuild || mana >= skill.mana && energy >= skill.energy);
	}

	/** Bar dan kotaknya hanya muncul saat ada gunanya: di dungeon, atau sedang memegang tongkat. */
	static boolean visible(LocalPlayer player) {
		return player != null && !player.isSpectator() && (Action.inDungeon(player) || player.isHolding(ModItems.WAND_BEGINNER) || player.isHolding(stack -> stack.is(WANDS)) || CraftHud.usable(player));
	}

	public static void tick(Minecraft mc) {
		shownMana = Mth.lerp(0.4f, shownMana, mana);
		shownEnergy = Mth.lerp(0.4f, shownEnergy, energy);
		manaFlash = Math.max(0, manaFlash - 1);
		energyFlash = Math.max(0, energyFlash - 1);
		for (int i = 0; i < COOLDOWN.length; i++) {
			if (COOLDOWN[i] > 0 && --COOLDOWN[i] == 0 && Skill.values()[i].cooldown > 40 && visible(mc.player)) {
				mc.player.playSound(ModSounds.READY, 0.35f, 1);
			}
		}
		KEYS.forEach((skill, key) -> {
			while (key.consumeClick()) {
				if (visible(mc.player)) {
					press(mc.player, skill, null);
				}
			}
		});
		for (int i = 0; i < QUICK.size(); i++) {
			Action action = Combo.at(Combo.CHORDS + i);
			while (QUICK.get(i).consumeClick()) {
				if (visible(mc.player) && action != null) {
					action.press(mc.player);
				}
			}
		}
		CraftHud.tick(mc);
		Combo.tick(mc);
		while (ComboScreen.OPEN.consumeClick()) {
			if (mc.screen == null) {
				mc.setScreen(new ComboScreen());
			}
		}
	}

	/** way: x = ke kiri, y = ke depan; null = arah pemain sedang berjalan. */
	static void press(LocalPlayer player, Skill skill, Vec2 way) {
		if (!ready(skill)) {
			denied(player, skill);
			return;
		}
		float ahead = way == null ? player.input.forwardImpulse : way.y, left = way == null ? player.input.leftImpulse : way.x;
		Vec3 to = Vec3.directionFromRotation(0, player.getYRot()).scale(ahead).add(Vec3.directionFromRotation(0, player.getYRot() - 90).scale(left));
		if (ClientPlayNetworking.canSend(SkillPayload.TYPE)) {
			ClientPlayNetworking.send(new SkillPayload(skill, (float) to.x, (float) to.z));
		}
	}

	static boolean affords(LocalPlayer player, int manaCost, int energyCost) {
		return player.getAbilities().instabuild || mana >= manaCost && energy >= energyCost;
	}

	private static void denied(LocalPlayer player, Skill skill) {
		denied(player, skill.mana, skill.energy);
	}

	static void denied(LocalPlayer player, int manaCost, int energyCost) {
		if (mana < manaCost) {
			manaFlash = FLASH;
		}
		if (energy < energyCost) {
			energyFlash = FLASH;
		}
		player.playSound(ModSounds.DENIED, 0.5f, 1);
	}

	/** Seberapa tinggi tumpukan bar di atas nyawa, supaya kotak dialog tidak menimpanya. */
	static int height(Minecraft mc) {
		return visible(mc.player) && mc.gameMode.canHurtPlayer() ? Math.max(left(mc.player), right(mc.player)) + 4 : 52;
	}

	/** Chat Minecraft berhenti 40 piksel dari bawah. */
	public static int chatLift(Minecraft mc) {
		return visible(mc.player) && mc.gameMode.canHurtPlayer() ? left(mc.player) + 4 - 40 : 0;
	}

	/** Nama benda di tangan berakhir 50 piksel dari bawah. */
	public static int textLift(Minecraft mc) {
		return visible(mc.player) && mc.gameMode.canHurtPlayer() ? Math.max(0, height(mc) - 50) : 0;
	}

	/** Baris mana, dihitung dari bawah layar: di atas semua baris nyawa dan zirah. */
	private static int left(LocalPlayer player) {
		int rows = Mth.positiveCeilDiv(Mth.ceil(player.getMaxHealth() + player.getAbsorptionAmount()), 20);
		return 49 + (rows - 1) * Math.max(3, 12 - rows) + (player.getArmorValue() > 0 ? 10 : 0);
	}

	private static int right(LocalPlayer player) {
		return 49 + (player.getAirSupply() < player.getMaxAirSupply() ? 10 : 0);
	}

	public static void render(GuiGraphics g) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.options.hideGui || !visible(mc.player)) {
			return;
		}
		int middle = g.guiWidth() / 2;
		if (mc.gameMode.canHurtPlayer()) {
			int x = middle - HOTBAR, y = g.guiHeight() - left(mc.player);
			g.blitSprite(Mineadd.id("vital/mana_icon"), x, y, 7, 7);
			gauge(g, "vital/mana", x + 8, y, shownMana, manaFlash, false);
			x = middle + HOTBAR;
			y = g.guiHeight() - right(mc.player);
			g.blitSprite(Mineadd.id("vital/energy_icon"), x - 7, y, 7, 7);
			gauge(g, "vital/energy", x - 8 - LENGTH - 2, y, shownEnergy, energyFlash, true);
		}
		renderSkills(g, mc);
		ComboHud.render(g, mc);
	}

	/** Energi terisi dari kanan, searah dengan bar makanan di bawahnya. */
	private static void gauge(GuiGraphics g, String fill, int x, int y, float amount, int flash, boolean fromRight) {
		g.blitSprite(FRAME, x, y, LENGTH + 2, 7);
		int width = Mth.ceil(LENGTH * Mth.clamp(amount / Vitals.MAX, 0, 1)), skip = fromRight ? LENGTH - width : 0;
		if (width > 0) {
			g.blitSprite(Mineadd.id(fill), LENGTH, 5, skip, 0, x + 1 + skip, y + 1, width, 5);
		}
		if (flash > 0 && flash / 3 % 2 == 0) {
			g.fill(x + 1, y + 1, x + 1 + LENGTH, y + 6, 0xA0F4715C);
		}
	}

	private static void renderSkills(GuiGraphics g, Minecraft mc) {
		int x = g.guiWidth() / 2 + HOTBAR + 8, y = g.guiHeight() - SLOT_SIZE;
		// Layar sempit: pindah ke atas bar energi, menempel tepi kanan
		int count = 1 + QUICK.size();
		if (x + count * (SLOT_SIZE + 1) > g.guiWidth()) {
			x = g.guiWidth() - count * (SLOT_SIZE + 1) - 2;
			y -= 44;
		}
		slot(g, mc, Skill.LANCE, x, y, usable(mc, Skill.LANCE));
		g.blitSprite(MOUSE, x + 8, y - 10, 7, 9);
		for (int i = 0; i < QUICK.size(); i++) {
			x += SLOT_SIZE + 1;
			Action action = Combo.at(Combo.CHORDS + i);
			if (action == null) {
				g.blitSprite(SLOT, x, y, SLOT_SIZE, SLOT_SIZE);
				continue;
			}
			boolean usable = action.ready(mc.player);
			action.slot(g, mc, x, y, usable);
			label(g, mc.font, quickName(i), x + 11, y - 9, usable);
		}
	}

	/** Nama tombol cepat, paling banyak tiga huruf. */
	static String quickName(int i) {
		String key = QUICK.get(i).isUnbound() ? "-" : QUICK.get(i).getTranslatedKeyMessage().getString();
		return key.length() > 3 ? key.substring(0, 3) : key;
	}

	private static boolean usable(Minecraft mc, Skill skill) {
		return ready(skill) && (skill == Skill.LANCE ? mc.player.isHolding(ModItems.WAND_BEGINNER) : Action.of(skill).fits(mc.player));
	}

	/** Satu kotak skill dengan ikon dan sisa jedanya. */
	static void slot(GuiGraphics g, Minecraft mc, Skill skill, int x, int y, boolean lit) {
		g.blitSprite(lit ? READY : SLOT, x, y, SLOT_SIZE, SLOT_SIZE);
		g.blitSprite(Mineadd.id("skill/" + skill.id()), x + 3, y + 3, 16, 16);
		int left = COOLDOWN[skill.ordinal()];
		if (left > 0) {
			int tall = Mth.ceil(16f * left / skill.cooldown);
			g.fill(x + 3, y + 3, x + 19, y + 19, 0x70101018);
			g.fill(x + 3, y + 19 - tall, x + 19, y + 19, 0xB0101018);
			if (skill.cooldown > 40) {
				g.drawCenteredString(mc.font, String.valueOf(Mth.positiveCeilDiv(left, 20)), x + 11, y + 7, 0xFFFFFFFF);
			}
		} else if (!usable(mc, skill)) {
			g.fill(x + 3, y + 3, x + 19, y + 19, 0xA0101018);
		}
	}

	private static void label(GuiGraphics g, Font font, String key, int center, int y, boolean usable) {
		g.drawCenteredString(font, Component.literal(key), center, y, usable ? 0xFFF7DC84 : 0xFF9AA2B8);
	}
}
