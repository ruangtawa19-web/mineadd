package com.mineadd.client.ui;

import net.minecraft.client.gui.GuiPipeline;
import com.mineadd.Mineadd;
import com.mineadd.magic.Weapon;
import com.mineadd.magic.art.Art;
import com.mineadd.magic.art.ArtBook;
import com.mineadd.magic.art.Form;
import com.mineadd.magic.art.Rank;
import com.mineadd.magic.craft.ElementFx;
import com.mineadd.registry.ModParticles.Element;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;

/** Jurus di sisi client: rank yang dikirim server, tombolnya, dan ikonnya. */
public final class Arts {
	private static final Map<String, Integer> USES = new HashMap<>();

	private Arts() {}

	public static void register() {
		ClientPlayNetworking.registerGlobalReceiver(ArtBook.Uses.TYPE, (payload, context) -> {
			if (payload.fresh()) {
				USES.clear();
			}
			USES.putAll(payload.uses());
		});
	}

	public static void clear() {
		USES.clear();
	}

	static int uses(Art art) {
		return USES.getOrDefault(art.id(), 0);
	}

	static Rank rank(Art art) {
		return Rank.of(uses(art));
	}

	/** Yang pernah naik, dari yang paling sering dipakai. */
	static List<Art> mine() {
		return USES.entrySet().stream().filter(e -> e.getValue() > 0).sorted(Map.Entry.<String, Integer>comparingByValue(Comparator.reverseOrder()).thenComparing(Map.Entry.comparingByKey()))
				.map(e -> Art.byId(e.getKey())).filter(Objects::nonNull).toList();
	}

	/** Enam skill baja senjata ini mengisi enam gabungan dua huruf, sampai pemain memilih sendiri. */
	static Action standard(Weapon weapon, int place) {
		List<Form> forms = Form.of(weapon);
		return weapon == Weapon.STAFF || place >= forms.size() ? null : Action.of(new Art(forms.get(place), Element.STEEL));
	}

	static int mana(LocalPlayer player, Art art) {
		return art.form().spell() ? ArtBook.price(player, art) : 0;
	}

	static int energy(LocalPlayer player, Art art) {
		return art.form().spell() ? 0 : ArtBook.price(player, art);
	}

	/** Senjata yang salah tetap dikirim: server yang menjelaskan apa yang kurang. */
	static void press(LocalPlayer player, Art art) {
		if (VitalsHud.blocked(player, ArtBook.holds(player, art), mana(player, art), energy(player, art))) {
			return;
		}
		if (ClientPlayNetworking.canSend(ArtBook.Use.TYPE)) {
			ClientPlayNetworking.send(new ArtBook.Use(art.id()));
		}
	}

	/** Kotak 22x22; garis di bawah ikonnya berwarna rank. */
	static void slot(GuiGraphicsExtractor g, Art art, int x, int y, boolean lit, boolean usable) {
		g.blitSprite(GuiPipeline.TEXTURED, Mineadd.id(lit ? "skill/slot_ready" : "skill/slot"), x, y, CraftHud.SLOT, CraftHud.SLOT);
		icon(g, art, x + 3, y + 3);
		if (!usable) {
			g.fill(x + 3, y + 3, x + 19, y + 19, 0xA0101018);
		}
		if (rank(art) != Rank.D) {
			g.fill(x + 3, y + 18, x + 19, y + 19, 0xFF000000 | rank(art).color);
		}
	}

	/** Sihir gabungan: separuh atas warna elemen pertama, separuh bawah yang kedua. */
	static void icon(GuiGraphicsExtractor g, Art art, int x, int y) {
		String sprite = "craft/" + art.form().id();
		CraftHud.tinted(g, sprite, ElementFx.of(art.first()).color, x, y);
		if (art.second() != null) {
			g.blitSprite(GuiPipeline.TEXTURED, Mineadd.id(sprite), 16, 16, 0, 8, x, y + 8, 16, 8, CraftHud.tint(ElementFx.of(art.second()).color));
		}
	}
}
