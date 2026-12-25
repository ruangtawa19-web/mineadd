package com.mineadd.test;

import com.mineadd.Mineadd;
import com.mineadd.entity.ArcaneFxEntity;
import com.mineadd.entity.ArcaneFxEntity.Kind;
import com.mineadd.registry.ModItems;
import com.mineadd.registry.ModParticles.Element;
import com.mineadd.showcase.Fx;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** Lingkaran sihir: gambarnya lengkap, muncul saat merapal, dan tidak tertinggal di dunia. */
public class SigilTests implements FabricGameTest {
	@GameTest(template = EMPTY_STRUCTURE)
	public void everyElementHasASigil(GameTestHelper helper) {
		for (Element element : Element.values()) {
			String file = "sigil_" + element.name().toLowerCase(java.util.Locale.ROOT) + ".png";
			helper.assertTrue(Mineadd.class.getResource("/assets/mineadd/textures/entity/" + file) != null, "gambar hilang: " + file);
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
	public void castingShowsHandAndFloorThenBothFade(GameTestHelper helper) {
		ServerPlayer player = player(helper);
		Fx.cast(helper.getLevel(), player, player.getEyePosition(), Element.FROST);
		helper.assertTrue(near(player, Kind.SIGIL_HAND).size() == 1, "lingkaran tangan tidak muncul");
		helper.assertTrue(near(player, Kind.SIGIL_FLOOR).size() == 1, "lingkaran lantai tidak muncul");
		helper.assertTrue(near(player, Kind.SIGIL_FLOOR).get(0).element() == Element.FROST, "elemennya salah");
		helper.runAfterDelay(40, () -> {
			helper.assertTrue(near(player, Kind.SIGIL_HAND).isEmpty() && near(player, Kind.SIGIL_FLOOR).isEmpty(), "lingkaran tertinggal");
			leave(player);
			helper.succeed();
		});
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
	public void chargingSigilFollowsTheButton(GameTestHelper helper) {
		ServerPlayer player = player(helper);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.WAND_BEGINNER));
		player.startUsingItem(InteractionHand.MAIN_HAND);
		ArcaneFxEntity.sigilHand(helper.getLevel(), player, Element.ARCANE, player.getEyePosition(), 0.8f, 1200, true);
		helper.runAfterDelay(30, () -> {
			helper.assertTrue(near(player, Kind.SIGIL_HAND).size() == 1, "hilang padahal tombol masih ditahan");
			player.stopUsingItem();
		});
		helper.runAfterDelay(50, () -> {
			helper.assertTrue(near(player, Kind.SIGIL_HAND).isEmpty(), "tertinggal sesudah tombol dilepas");
			leave(player);
			helper.succeed();
		});
	}

	private static ServerPlayer player(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		Vec3 at = helper.absoluteVec(new Vec3(4, 2, 4));
		player.moveTo(at.x, at.y, at.z, 0, 0);
		return player;
	}

	/** Pemain yang tertinggal membuat mob tes lain hilang sendiri: Minecraft membuang mob yang jauh dari pemain. */
	private static void leave(ServerPlayer player) {
		player.server.getPlayerList().remove(player);
	}

	private static List<ArcaneFxEntity> near(ServerPlayer player, Kind kind) {
		return player.serverLevel().getEntitiesOfClass(ArcaneFxEntity.class, player.getBoundingBox().inflate(3), fx -> fx.kind() == kind && !fx.isRemoved());
	}
}
