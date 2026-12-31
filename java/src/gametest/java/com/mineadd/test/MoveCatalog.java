package com.mineadd.test;

import com.mineadd.client.anim.PlayerMoves;
import com.mineadd.client.cutscene.CutsceneCamera;
import com.mineadd.net.CutscenePayload;
import com.mineadd.registry.ModItems;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/** Foto semua gerakan pemain dari samping depan, enam saat per gerakan, lalu sikap diam dan berlari. Hanya jalan dengan MINEADD_KATALOG=gerak. */
final class MoveCatalog {
	private static final Map<String, Item> ITEMS = Map.of("sword", Items.DIAMOND_SWORD, "greatsword", Items.NETHERITE_SWORD, "dagger", Items.IRON_SWORD, "axe", Items.DIAMOND_AXE,
			"hammer", Items.MACE, "spear", Items.TRIDENT, "scythe", Items.DIAMOND_HOE, "bow", Items.BOW, "crossbow", Items.CROSSBOW, "fist", Items.AIR);
	private static final Vec3 AT = new Vec3(9.5, 64, 0.5);
	private static final int SHOTS = 6;
	private static final List<String> TODO = new ArrayList<>();
	private static int index, age = -1;

	private MoveCatalog() {}

	static boolean done(Minecraft mc) {
		if (TODO.isEmpty()) {
			TODO.addAll(PlayerMoves.names());
			ITEMS.keySet().stream().sorted().forEach(k -> TODO.add("sikap_" + k));
			TODO.add("sikap_staff");
			String only = System.getenv("GERAK");
			if (only != null) {
				TODO.removeIf(n -> !n.matches(only));
			}
		}
		mc.gui.toastManager().clear();
		if (index >= TODO.size()) {
			CutsceneCamera.stop();
			mc.options.keyUp.setDown(false);
			return true;
		}
		String name = TODO.get(index);
		boolean stance = name.startsWith("sikap_");
		String family = stance ? name.substring(6) : name.replaceAll("\\d$", "");
		age++;
		if (age == 0) {
			mc.options.keyUp.setDown(false);
			mc.options.keySprint.setDown(false);
			server(mc, p -> {
				p.level().getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(60)).forEach(Entity::discard);
				p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ITEMS.getOrDefault(family, ModItems.WAND_BEGINNER)));
				p.teleportTo(p.level(), AT.x, AT.y, AT.z, java.util.Set.of(), -90, 0, true);
			});
			if (stance) {
				CutsceneCamera.stop();
				mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
			} else {
				Vec3 look = AT.add(0.2, 1.05, 0);
				CutsceneCamera.play(new CutscenePayload(400, Component.empty(), Component.empty(), new CutscenePayload.Caption(500, false),
						List.of(new CutscenePayload.Shot(0, 0, look.add(2.3, 0.5, 2.6), look)), List.of()));
			}
			return false;
		}
		if (stance) {
			if (age == 16) {
				shot(mc, name, 0);
				mc.options.keySprint.setDown(true);
				mc.options.keyUp.setDown(true);
			}
			if (age == 28 || age == 31) {
				shot(mc, name, age);
			}
			if (age > 31) {
				next();
			}
			return false;
		}
		int length = PlayerMoves.length(name), t = age - 8;
		if (t == 0) {
			PlayerMoves.play(mc.player, name);
		}
		for (int i = 0; i < SHOTS; i++) {
			if (t == Math.round(1 + i * (length - 1f) / (SHOTS - 1))) {
				shot(mc, name, i);
			}
		}
		if (t > length + 1) {
			next();
		}
		return false;
	}

	private static void next() {
		index++;
		age = -1;
	}

	private static void server(Minecraft mc, java.util.function.Consumer<ServerPlayer> action) {
		var server = mc.getSingleplayerServer();
		server.execute(() -> action.accept(server.getPlayerList().getPlayers().getFirst()));
	}

	private static void shot(Minecraft mc, String name, int n) {
		Screenshot.grab(mc.gameDirectory, "gerak-%03d-%s-%02d.png".formatted(index, name, n), mc.gameRenderer.mainRenderTarget(), 1, m -> {});
	}
}
