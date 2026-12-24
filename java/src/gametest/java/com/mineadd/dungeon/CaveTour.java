package com.mineadd.dungeon;

import com.mineadd.Mineadd;
import com.mineadd.entity.CompanionEntity;
import com.mineadd.registry.ModItems;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.function.Consumer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.Vec3;

/** Menuruni semua lantai gua di game asli dan memotretnya: models/alat/gua.sh. Aktif hanya dengan -Dmineadd.autopilot=gua. */
public class CaveTour implements ClientModInitializer {
	private final Deque<Runnable> steps = new ArrayDeque<>();
	private int wait = 40, total;

	@Override
	public void onInitializeClient() {
		if ("gua".equals(System.getProperty("mineadd.autopilot"))) {
			ClientTickEvents.END_CLIENT_TICK.register(this::tick);
		}
	}

	private void tick(Minecraft mc) {
		if (++total > 20 * 400) {
			Mineadd.LOG.error("[gua] GAGAL: waktu habis");
			Runtime.getRuntime().halt(1);
		}
		if (wait-- > 0 || mc.getOverlay() != null) {
			return;
		}
		wait = 0;
		if (mc.level == null) {
			if (mc.screen instanceof TitleScreen) {
				mc.options.pauseOnLostFocus = false;
				mc.options.renderDistance().set(12);
				mc.createWorldOpenFlows().createFreshLevel("gua", new LevelSettings("gua", GameType.CREATIVE, false, Difficulty.NORMAL, true, new GameRules(), WorldDataConfiguration.DEFAULT),
						new WorldOptions(1, false, false), access -> access.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions(), mc.screen);
				wait = 60;
			}
			return;
		}
		if (steps.isEmpty()) {
			plan(mc);
		}
		steps.poll().run();
	}

	private void plan(Minecraft mc) {
		add(100, () -> server(mc, p -> {
			p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.WAND_BEGINNER));
			Prologue.get(p.server).toggle(p);
		}));
		add(0, () -> shot(mc, "gua-1-00-masuk"));
		steps.add(() -> waitBuilt(mc));
		String only = System.getenv("GUA");
		for (int floor = 0; floor < DungeonFloors.COUNT; floor++) {
			int f = floor;
			if (only != null && !only.contains(String.valueOf(f + 1))) {
				continue;
			}
			add(0, () -> {
				mc.options.hideGui = System.getenv("RAMAI") == null;
				mc.options.setCameraType(mc.options.hideGui ? CameraType.FIRST_PERSON : CameraType.THIRD_PERSON_BACK);
			});
			for (int n = 0; n < 6; n++) {
				int i = n;
				add(f == DungeonFloors.SAFE ? 400 : 60, () -> server(mc, p -> view(p, f, i))); // gua besar perlu waktu untuk digambar tanpa GPU
				add(2, () -> shot(mc, "gua-" + (f + 1) + "-" + (i + 1)));
			}
			if (f == 0 || f == 5) {
				add(20, () -> server(mc, p -> {
					DungeonFloors floors = Prologue.get(p.server).run().floors();
					floors.crack(p.serverLevel(), p, f, 5);
				}));
				add(14, () -> shot(mc, "lahir-" + (f + 1) + "-a"));
				add(10, () -> shot(mc, "lahir-" + (f + 1) + "-b"));
				add(2, () -> shot(mc, "lahir-" + (f + 1) + "-c"));
			}
		}
		add(20, () -> {
			Mineadd.LOG.info("[gua] SEMUA LANGKAH LULUS");
			mc.stop();
		});
	}

	private void waitBuilt(Minecraft mc) {
		if (Prologue.get(mc.getSingleplayerServer()).run().floors().built() < DungeonFloors.COUNT) {
			steps.addFirst(() -> waitBuilt(mc));
			wait = 10;
		} else {
			Mineadd.LOG.info("[gua] semua lantai terpasang di tick {}", total);
		}
	}

	private static void view(ServerPlayer p, int floor, int n) {
		// Foto pemandangan tanpa rombongan, supaya bentuk guanya yang terlihat
		p.serverLevel().getEntitiesOfClass(CompanionEntity.class, p.getBoundingBox().inflate(200)).forEach(c -> c.setInvisible(System.getenv("RAMAI") == null));
		p.getAbilities().flying = false;
		DungeonFloors floors = Prologue.get(p.server).run().floors();
		FloorPlan plan = floors.await().get(floor);
		BlockPos at, to;
		if (floor == DungeonFloors.SAFE) {
			BlockPos start = plan.start, way = plan.waystone;
			List<BlockPos> spots = List.of(start.offset(0, 1, 0), way.offset(5, 1, 5), new BlockPos(100, 34, 100), new BlockPos(220, 45, 220), way.offset(-30, 14, 0), way.offset(2, 1, -3));
			at = spots.get(n);
			to = n == 0 || n == 5 ? new BlockPos(160, 18, 160) : n == 4 ? new BlockPos(240, 8, 160) : way;
			p.getAbilities().flying = true;
		} else {
			List<BlockPos> tour = plan.tour(4);
			int i = n * (tour.size() - 4) / 5;
			at = tour.get(i);
			to = tour.get(i + 3);
		}
		p.onUpdateAbilities();
		Vec3 from = Vec3.atBottomCenterOf(floors.world(floor, at)), look = Vec3.atBottomCenterOf(floors.world(floor, to)).subtract(from);
		p.teleportTo(p.serverLevel(), from.x, from.y, from.z, (float) Math.toDegrees(Math.atan2(-look.x, look.z)), (float) -Math.toDegrees(Math.atan2(look.y + 1, look.horizontalDistance())));
	}

	private void add(int after, Runnable step) {
		steps.add(() -> {
			step.run();
			wait = after;
		});
	}

	private static void server(Minecraft mc, Consumer<ServerPlayer> action) {
		var server = mc.getSingleplayerServer();
		server.execute(() -> action.accept(server.getPlayerList().getPlayer(mc.player.getUUID())));
	}

	private static void shot(Minecraft mc, String name) {
		Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(), text -> Mineadd.LOG.info("[gua] {} ({} fps)", name, mc.getFps()));
	}
}
