package com.mineadd.vista;

import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Server tes tidak memuat dimensi dari datapack, jadi di sini hanya rancangannya yang diperiksa. Yang di dunia sungguhan ada di {@link VistaTour}. */
public class VistaTests implements FabricGameTest {
	private static void assertOpen(GameTestHelper helper, Vec3 at, String what) {
		BlockPos feet = BlockPos.containing(at);
		helper.assertTrue(Relief.height(feet.getX(), feet.getZ()) == feet.getY() - 1, what + " tidak menapak tanah di " + feet);
		for (int up = -1; up < 3; up++) {
			BlockState block = Places.HAMLET.sketch().get(feet.getX(), feet.getY() + up, feet.getZ());
			helper.assertTrue(block == null || block.isAir(), what + " tertutup " + block + " di " + feet.above(up));
		}
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void hamletLeavesRoomForTheStory(GameTestHelper helper) {
		assertOpen(helper, Vista.arrival().pos(), "titik muncul");
		assertOpen(helper, Vista.exit().pos(), "pintu keluar");
		List<Vista.Spot> friends = Vista.companions();
		helper.assertTrue(friends.size() == 10, "titik pendamping harus sepuluh");
		for (int i = 0; i < 10; i++) {
			assertOpen(helper, friends.get(i).pos(), "pendamping " + (i + 1));
			for (int j = 0; j < i; j++) {
				helper.assertTrue(friends.get(i).pos().distanceTo(friends.get(j).pos()) > 1, "pendamping " + (j + 1) + " dan " + (i + 1) + " bertumpuk");
			}
		}
		for (double x = Vista.companions().get(5).pos().x; x < Vista.exit().pos().x; x++) {
			for (int side = -1; side <= 1; side++) {
				BlockPos at = BlockPos.containing(x, 0, Vista.exit().pos().z + side);
				assertOpen(helper, Vec3.atBottomCenterOf(at.atY(Relief.height(at.getX(), at.getZ()) + 1)), "jalan ke luar desa");
			}
		}
		helper.succeed();
	}

	/** Alur prolog harus tetap bisa selesai walau dunianya tidak ada: play menjawab false dan pemain tidak disentuh. */
	@GameTest(template = EMPTY_STRUCTURE, batch = "desa_tanpa_dunia")
	public void endingRefusesWithoutItsWorld(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.setGameMode(GameType.SURVIVAL);
		boolean started = Ending.play(player.server, List.of(player), () -> {});
		boolean same = player.level() == helper.getLevel() && player.gameMode.getGameModeForPlayer() == GameType.SURVIVAL;
		player.server.getPlayerList().remove(player);
		helper.assertTrue(!started && !Ending.isPlaying() && same, "penutup berjalan tanpa dunianya");
		helper.succeed();
	}
}
