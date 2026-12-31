package com.mineadd.client.ui;

import net.minecraft.tags.ItemTags;
import net.minecraft.client.gui.GuiPipeline;
import com.mineadd.Mineadd;
import com.mineadd.item.gear.HammerItem;
import com.mineadd.magic.Grade;
import com.mineadd.magic.Parry;
import com.mineadd.magic.Skill;
import com.mineadd.magic.art.Rank;
import com.mineadd.magic.Vitals;
import com.mineadd.magic.Wands;
import com.mineadd.magic.Weapon;
import com.mineadd.net.SkillPayload;
import com.mineadd.net.VitalsPayload;
import com.mineadd.registry.ModItems;
import com.mineadd.registry.ModSounds;
import com.mineadd.studio.skill.SkillWandItem;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.item.TridentItem;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import com.mojang.blaze3d.platform.InputConstants;

/** Mana di atas nyawa, energi di atas makanan, dan kotak tombol cepat di kanan bar tombol. Juga tombol langsung untuk memakainya; kombonya di Combo. */
public final class VitalsHud {
	public static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(Mineadd.id("main"));
	/** Ketuk = menghindar, tahan = kombo, lihat Combo. */
	public static final KeyMapping HOLD = new KeyMapping("key.mineadd.dodge", InputConstants.KEY_LALT, CATEGORY);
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
				KEYS.put(skill, new KeyMapping("key.mineadd." + id, InputConstants.UNKNOWN.getValue(), CATEGORY));
			}
		}
	}

	/** Tombol cepat: isinya dipilih di ComboScreen, bawaannya dua skill menghindar. */
	static final List<KeyMapping> QUICK = List.of(new KeyMapping("key.mineadd.quick1", InputConstants.KEY_Z, CATEGORY), new KeyMapping("key.mineadd.quick2", InputConstants.KEY_G, CATEGORY));

	private static final Identifier FRAME = Mineadd.id("vital/frame"), SLOT = Mineadd.id("skill/slot"), READY = Mineadd.id("skill/slot_ready"), MOUSE = Mineadd.id("skill/mouse");
	private static final int LENGTH = 71, SLOT_SIZE = 22, HOTBAR = 91, FLASH = 12;

	private static float mana = Vitals.MAX, energy = Vitals.MAX;
	private static float shownMana = Vitals.MAX, shownEnergy = Vitals.MAX;
	private static int attacking, evading, meal;
	private static int manaFlash, energyFlash;

	private VitalsHud() {}

	public static List<KeyMapping> keys() {
		List<KeyMapping> all = new ArrayList<>(List.of(HOLD, ComboScreen.OPEN, ArtScreen.OPEN));
		all.addAll(QUICK);
		all.addAll(QuickHud.keys());
		all.addAll(KEYS.values());
		all.addAll(CraftHud.KEYS);
		return all;
	}

	public static void update(VitalsPayload payload) {
		mana = payload.mana();
		energy = payload.energy();
		attacking = payload.attacking();
		evading = payload.evading();
		meal = payload.meal();
	}

	public static void clear() {
		mana = energy = shownMana = shownEnergy = Vitals.MAX;
		manaFlash = energyFlash = attacking = evading = meal = 0;
	}

	public static boolean ready(Skill skill) {
		LocalPlayer player = Minecraft.getInstance().player;
		return (skill.evades() ? evading : attacking) <= 0 && player != null && affords(player, skill.mana, skill.energy);
	}

	/** Kapak dan cangkul biasa adalah alat kerja: skillnya hanya keluar selama tombol kombo ditahan, supaya menebang pohon tidak memicu apa-apa. */
	static boolean tool(LocalPlayer player) {
		ItemStack stack = player.getMainHandItem();
		return (stack.is(ItemTags.AXES) || stack.is(ItemTags.HOES)) && !stack.is(Weapon.of(stack).tag);
	}

	/** Bar dan kotaknya hanya muncul saat ada gunanya: di dungeon, atau sedang memegang tongkat atau senjata. */
	static boolean visible(LocalPlayer player) {
		return player != null && !player.isSpectator() && (Action.inDungeon(player) || Wands.holds(player) || Weapon.of(player.getMainHandItem()) != null && (!tool(player) || HOLD.isDown() || Combo.active())
				|| player.isHolding(stack -> stack.getItem() instanceof SkillWandItem) || !tool(player) && CraftHud.usable(player));
	}

	public static void tick(Minecraft mc) {
		shownMana = Mth.lerp(0.4f, shownMana, mana);
		shownEnergy = Mth.lerp(0.4f, shownEnergy, energy);
		manaFlash = Math.max(0, manaFlash - 1);
		energyFlash = Math.max(0, energyFlash - 1);
		attacking = Math.max(0, attacking - 1);
		evading = Math.max(0, evading - 1);
		meal = Math.max(0, meal - 1);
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
		QuickHud.tick(mc);
		CraftHud.tick(mc);
		Combo.tick(mc);
		while (ComboScreen.OPEN.consumeClick()) {
			if (mc.gui.screen() == null) {
				mc.gui.setScreen(new ComboScreen());
			}
		}
		while (ArtScreen.OPEN.consumeClick()) {
			if (mc.gui.screen() == null) {
				mc.gui.setScreen(new ArtScreen(null));
			}
		}
	}

	/** Klik kanan dengan senjata jarak dekat yang tidak punya kegunaan klik kanan sendiri, dan tangan kiri kosong. Tombolnya ditahan = satu tangkisan. */
	private static int heldAt = -10;

	public static void registerParry() {
		ItemTooltipCallback.EVENT.register((stack, context, flag, lines) -> {
			if (Weapon.of(stack) != null) {
				Rank rank = Grade.of(stack);
				lines.add(Math.min(1, lines.size()), Component.translatable("mineadd.weapon.rank", rank.name()).withColor(rank.color));
			}
		});
		UseItemCallback.EVENT.register((player, level, hand) -> {
			ItemStack stack = player.getItemInHand(hand);
			if (!(player instanceof LocalPlayer local) || hand != InteractionHand.MAIN_HAND || !Parry.holds(player) || !player.getOffhandItem().isEmpty() || player.isSpectator()
					|| Weapon.of(stack) == Weapon.STAFF || stack.getItem() instanceof ProjectileWeaponItem || tool(local) || stack.getItem() instanceof TridentItem || stack.getItem() instanceof HammerItem) {
				return InteractionResult.PASS;
			}
			boolean again = local.tickCount - heldAt > 6 || local.tickCount < heldAt;
			heldAt = local.tickCount;
			if (again) {
				press(local, Skill.PARRY, null);
			}
			return InteractionResult.FAIL;
		});
	}

	/** way: x = ke kiri, y = ke depan; null = arah pemain sedang berjalan. */
	static void press(LocalPlayer player, Skill skill, Vec2 way) {
		if (!ready(skill)) {
			denied(player, skill);
			return;
		}
		Vec2 go = way == null ? player.input.getMoveVector() : way;
		Vec3 to = Vec3.directionFromRotation(0, player.getYRot()).scale(go.y).add(Vec3.directionFromRotation(0, player.getYRot() - 90).scale(go.x));
		if (ClientPlayNetworking.canSend(SkillPayload.TYPE)) {
			ClientPlayNetworking.send(new SkillPayload(skill, (float) to.x, (float) to.z));
		}
	}

	static float mana() {
		return mana;
	}

	/** Sisa tick jeda makan cepat. */
	static int meal() {
		return meal;
	}

	/** Gerakan serangan sebelumnya belum selesai. */
	static boolean busy() {
		return attacking > 0;
	}

	static boolean affords(LocalPlayer player, int manaCost, int energyCost) {
		return player.getAbilities().instabuild || mana >= manaCost && energy >= energyCost;
	}

	/** Belum bisa dipakai: gerakan sebelumnya belum selesai, atau bendanya cocok tapi mana atau energinya kurang. Bunyi dan kedipnya sekalian. */
	static boolean blocked(LocalPlayer player, boolean holds, int manaCost, int energyCost) {
		if (busy() || holds && !affords(player, manaCost, energyCost)) {
			denied(player, busy() ? 0 : manaCost, busy() ? 0 : energyCost);
			return true;
		}
		return false;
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
		player.playSound(ModSounds.DENIED, 0.7f, 1);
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

	public static void render(GuiGraphicsExtractor g) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.gui.hud.isHidden() || !visible(mc.player)) {
			return;
		}
		int middle = g.guiWidth() / 2;
		if (mc.gameMode.canHurtPlayer()) {
			int x = middle - HOTBAR, y = g.guiHeight() - left(mc.player);
			g.blitSprite(GuiPipeline.TEXTURED, Mineadd.id("vital/mana_icon"), x, y, 7, 7);
			gauge(g, "vital/mana", x + 8, y, shownMana, manaFlash, false);
			x = middle + HOTBAR;
			y = g.guiHeight() - right(mc.player);
			g.blitSprite(GuiPipeline.TEXTURED, Mineadd.id("vital/energy_icon"), x - 7, y, 7, 7);
			gauge(g, "vital/energy", x - 8 - LENGTH - 2, y, shownEnergy, energyFlash, true);
		}
		renderSkills(g, mc);
		ComboHud.render(g, mc);
	}

	/** Energi terisi dari kanan, searah dengan bar makanan di bawahnya. */
	private static void gauge(GuiGraphicsExtractor g, String fill, int x, int y, float amount, int flash, boolean fromRight) {
		g.blitSprite(GuiPipeline.TEXTURED, FRAME, x, y, LENGTH + 2, 7);
		int width = Mth.ceil(LENGTH * Math.clamp(amount / Vitals.MAX, 0, 1)), skip = fromRight ? LENGTH - width : 0;
		if (width > 0) {
			g.blitSprite(GuiPipeline.TEXTURED, Mineadd.id(fill), LENGTH, 5, skip, 0, x + 1 + skip, y + 1, width, 5);
		}
		if (flash > 0 && flash / 3 % 2 == 0) {
			g.fill(x + 1, y + 1, x + 1 + LENGTH, y + 6, 0xA0F4715C);
		}
	}

	private static void renderSkills(GuiGraphicsExtractor g, Minecraft mc) {
		int x = g.guiWidth() / 2 + HOTBAR + 8, y = g.guiHeight() - SLOT_SIZE;
		// Layar sempit: pindah ke atas bar energi, menempel tepi kanan
		int count = 1 + QUICK.size();
		if (x + count * (SLOT_SIZE + 1) > g.guiWidth()) {
			x = g.guiWidth() - count * (SLOT_SIZE + 1) - 2;
			y -= 44;
		}
		slot(g, mc, Skill.LANCE, x, y, usable(mc, Skill.LANCE));
		g.blitSprite(GuiPipeline.TEXTURED, MOUSE, x + 8, y - 10, 7, 9);
		for (int i = 0; i < QUICK.size(); i++) {
			x += SLOT_SIZE + 1;
			Action action = Combo.at(Combo.CHORDS + i);
			if (action == null) {
				g.blitSprite(GuiPipeline.TEXTURED, SLOT, x, y, SLOT_SIZE, SLOT_SIZE);
				continue;
			}
			boolean usable = action.ready(mc.player);
			action.slot(g, mc, x, y, usable);
			label(g, mc.font, quickName(i), x + 11, y - 9, usable);
		}
		QuickHud.render(g, mc, x + SLOT_SIZE + 1, y);
	}

	static String quickName(int i) {
		return shortName(QUICK.get(i));
	}

	/** Nama tombol, paling banyak tiga huruf. */
	static String shortName(KeyMapping mapping) {
		String key = mapping.isUnbound() ? "-" : mapping.getTranslatedKeyMessage().getString();
		return key.length() > 3 ? key.substring(0, 3) : key;
	}

	private static boolean usable(Minecraft mc, Skill skill) {
		return ready(skill) && (skill == Skill.LANCE ? mc.player.isHolding(ModItems.WAND_BEGINNER) : Action.of(skill).fits(mc.player));
	}

	/** Satu kotak skill dengan ikonnya, meredup kalau mana atau energinya kurang. */
	static void slot(GuiGraphicsExtractor g, Minecraft mc, Skill skill, int x, int y, boolean lit) {
		g.blitSprite(GuiPipeline.TEXTURED, lit ? READY : SLOT, x, y, SLOT_SIZE, SLOT_SIZE);
		g.blitSprite(GuiPipeline.TEXTURED, Mineadd.id("skill/" + skill.id()), x + 3, y + 3, 16, 16);
		// Setengah detik gerakan serangan tidak ikut meredupkan, supaya semua kotak tidak berkedip tiap skill keluar
		if (!Action.of(skill).fits(mc.player) || !affords(mc.player, skill.mana, skill.energy)) {
			g.fill(x + 3, y + 3, x + 19, y + 19, 0xA0101018);
		}
	}

	static void label(GuiGraphicsExtractor g, Font font, String key, int center, int y, boolean usable) {
		g.centeredText(font, Component.literal(key), center, y, usable ? 0xFFF7DC84 : 0xFF9AA2B8);
	}
}
