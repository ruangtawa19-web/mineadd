package com.mineadd.dungeon;

import com.mineadd.Mineadd;
import com.mineadd.entity.CompanionEntity;
import com.mineadd.entity.monster.CaveMob;
import com.mineadd.registry.ModEntities;
import com.mineadd.registry.ModMonsters;
import com.mineadd.registry.ModItems;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.ToIntFunction;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Menuruni semua lantai gua di game asli dan memotretnya: models/alat/gua.sh (LERENG=1: berjalan kaki turun ke lantai 2). Aktif hanya dengan -Dmineadd.autopilot=gua. */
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
			Mineadd.LOG.error("[gua] GAGAL: waktu habis. {}", state(mc));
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
			Prologue.get(p.server).enter(p);
		}));
		add(0, () -> shot(mc, "gua-1-00-masuk"));
		steps.add(() -> waitBuilt(mc));
		if (System.getenv("LERENG") != null) {
			planSlope(mc);
			return;
		}
		String only = System.getenv("GUA");
		if (System.getenv("MOB") != null) {
			planMobs(mc, only);
			return;
		}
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
				if (i == 5 && System.getenv("RAMAI") != null) {
					add(12, () -> KeyMapping.click(InputConstants.getKey("key.keyboard.m")));
					add(2, () -> shot(mc, "gua-" + (f + 1) + "-7-peta"));
					add(5, () -> mc.setScreen(null));
				}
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

	/** LERENG=1: turun berjalan kaki dari ujung lantai 1 sampai lantai 2, dengan tombol yang sama seperti pemain. */
	private void planSlope(Minecraft mc) {
		add(100, () -> server(mc, p -> {
			p.getAbilities().flying = false;
			p.onUpdateAbilities();
			Vec3 at = slope(p, 0).add(0, 1, 0);
			p.teleportTo(p.serverLevel(), at.x, at.y, at.z, 0, 20);
		}));
		steps.add(() -> walkDown(mc, 1, 0));
	}

	private static Vec3 slope(ServerPlayer p, int step) {
		DungeonFloors floors = Prologue.get(p.server).run().floors();
		FloorPlan.Path path = floors.await().getFirst().exit;
		int i = Math.min(step, path.last());
		return Vec3.atLowerCornerOf(floors.world(0, BlockPos.ZERO)).add(path.x()[i], path.y()[i], path.z()[i]);
	}

	private void walkDown(Minecraft mc, int step, int ticks) {
		ServerPlayer p = mc.getSingleplayerServer().getPlayerList().getPlayer(mc.player.getUUID());
		int last = Prologue.get(p.server).run().floors().await().getFirst().exit.last();
		Vec3 way = slope(p, step + 1).subtract(mc.player.position());
		boolean near = way.horizontalDistance() < 1.2;
		if (ticks > 60 || mc.player.position().y < slope(p, step).y - 6 || step >= last) {
			mc.options.keyUp.setDown(false);
			mc.options.keyJump.setDown(false);
			boolean arrived = step >= last;
			add(20, () -> shot(mc, arrived ? "lereng-9-sampai" : "lereng-9-gagal"));
			add(20, () -> {
				Mineadd.LOG.info(arrived ? "[gua] SEMUA LANGKAH LULUS: sampai di lantai 2 dengan berjalan kaki" : "[gua] GAGAL di langkah {} dari {}, {} blok di bawah lereng", step, last, slope(p, step).y - mc.player.getY());
				mc.stop();
			});
			return;
		}
		mc.player.setYRot((float) Math.toDegrees(Math.atan2(-way.x, way.z)));
		mc.player.setXRot(20);
		mc.options.keyUp.setDown(true);
		mc.options.keyJump.setDown(mc.player.horizontalCollision && mc.player.onGround());
		if (near && step % 8 == 0) {
			shot(mc, "lereng-" + (step < 10 ? "0" : "") + step);
		}
		steps.addFirst(() -> walkDown(mc, near ? step + 1 : step, near ? 0 : ticks + 1));
	}

	/** Tiap monster di lantainya sendiri. MOB=hydra: monster khusus dungeon Hydra, dipotret di lantai 1 dengan nama lantai 9. */
	private void planMobs(Minecraft mc, String only) {
		if (System.getenv("MOB").equals("hydra")) {
			List<EntityType<? extends Mob>> kinds = List.of(ModMonsters.STONE_PANGOLIN, ModMonsters.CORAL_CRAB, ModMonsters.PLAGUE_TOAD,
					ModMonsters.SNOW_APE, ModMonsters.STORM_IBEX, ModMonsters.HYDRA_SPAWN);
			planMobs(mc, 0, "mob-9-", kinds);
		} else {
			for (int floor : new int[] {0, 2, 5, 7}) {
				if (only == null || only.contains(String.valueOf(floor + 1))) {
					planMobs(mc, floor, "mob-" + (floor + 1) + "-", DungeonFloors.THEMES[floor].monsters);
				}
			}
		}
		add(20, () -> {
			Mineadd.LOG.info("[gua] SEMUA LANGKAH LULUS");
			mc.stop();
		});
	}

	/** Diam bersama, lalu satu per satu: diam, serangan biasa, aba-aba jurus, dan jurusnya kena. */
	private void planMobs(Minecraft mc, int floor, String prefix, List<EntityType<? extends Mob>> kinds) {
		add(100, () -> server(mc, p -> stage(p, floor)));
		add(0, () -> {
			mc.options.hideGui = true;
			mc.options.fov().set(kinds.size() > 5 ? 75 : 42);
		});
		add(25, () -> server(mc, p -> {
			for (int i = 0; i < kinds.size(); i++) {
				cast(p, kinds.get(i), new Vec3((i - (kinds.size() - 1) / 2.0) * 1.6, 0, 0)).setNoAi(true);
			}
		}));
		add(2, () -> shot(mc, prefix + "0"));
		add(0, () -> mc.options.fov().set(42));
		for (EntityType<? extends Mob> kind : kinds) {
			String name = prefix + EntityType.getKey(kind).getPath() + "-";
			act(mc, kind, mob -> {}, m -> 15, name + "a");
			act(mc, kind, CaveMob::startAttack, m -> m.attackMove().hit() + 1, name + "b");
			act(mc, kind, CaveMob::startSpecial, m -> m.specialMove().hit() - 3, name + "c");
			act(mc, kind, CaveMob::startSpecial, m -> m.specialMove().hit() + 2, name + "d");
		}
	}

	private Vec3 ground, across, toCamera;
	private Mob actor, prey;

	/** Cari tempat lapang di ruang sarang: across arah monster ke sasarannya, toCamera arah ke kamera. */
	private void stage(ServerPlayer p, int floor) {
		DungeonFloors floors = Prologue.get(p.server).run().floors();
		p.setGameMode(GameType.SPECTATOR);
		Vec3 first = floors.start(floor);
		p.teleportTo(p.serverLevel(), first.x, first.y, first.z, 0, 0);
		double best = -1;
		for (BlockPos spot : floors.await().get(floor).tour(4)) {
			Vec3 at = Vec3.atBottomCenterOf(floors.world(floor, spot));
			for (int a = 0; a < 8; a++) {
				Vec3 side = Vec3.directionFromRotation(0, a * 45), cam = side.yRot((float) Math.PI / 2);
				double room = Double.MAX_VALUE;
				for (Vec3 way : List.of(cam.scale(6.5), side.scale(5), side.scale(-5), cam.scale(-3), side.scale(3).add(cam.scale(3)), side.scale(-3).add(cam.scale(3)))) {
					Vec3 from = at.add(0, 1.2, 0);
					room = Math.min(room, p.serverLevel().clip(new ClipContext(from, from.add(way), ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, p)).getLocation().distanceTo(from) / way.length());
					BlockPos under = BlockPos.containing(at.add(way.scale(0.6)).subtract(0, 0.5, 0));
					if (p.serverLevel().getBlockState(under).isAir()) {
						room -= 0.3;
					}
				}
				if (room > best + 0.01) {
					best = room;
					ground = at;
					across = side;
					toCamera = cam;
				}
			}
		}
		Mineadd.LOG.info("[gua] panggung lantai {} lapang {}", floor + 1, best);
		look(p);
	}

	private void look(ServerPlayer p) {
		Vec3 at = ground.add(toCamera.scale(5.4)).add(0, 0.9, 0), look = ground.add(0, 1, 0).subtract(at.add(0, p.getEyeHeight(), 0));
		p.teleportTo(p.serverLevel(), at.x, at.y, at.z, (float) Math.toDegrees(Math.atan2(-look.x, look.z)), (float) -Math.toDegrees(Math.atan2(look.y, look.horizontalDistance())));
	}

	private void clear(ServerPlayer p) {
		p.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.Entity.class, AABB.ofSize(ground, 60, 40, 60), e -> !(e instanceof ServerPlayer)).forEach(net.minecraft.world.entity.Entity::discard);
	}

	/** at: x sepanjang across, z ke arah kamera. */
	private Mob cast(ServerPlayer p, EntityType<? extends Mob> kind, Vec3 at) {
		Mob mob = kind.create(p.serverLevel());
		Vec3 spot = ground.add(across.scale(at.x)).add(toCamera.scale(at.z)), face = kind == ModEntities.ARIA ? across.scale(-1) : toCamera;
		mob.moveTo(spot.x, spot.y, spot.z, (float) Math.toDegrees(Math.atan2(-face.x, face.z)) + 20, 0);
		mob.yBodyRot = mob.yHeadRot = mob.getYRot();
		mob.setPersistenceRequired();
		p.serverLevel().addFreshEntity(mob);
		return mob;
	}

	private void act(Minecraft mc, EntityType<? extends Mob> kind, Consumer<CaveMob> action, ToIntFunction<CaveMob> when, String name) {
		boolean still = name.endsWith("a");
		add(6, () -> server(mc, p -> {
			clear(p);
			look(p);
			actor = null;
		}));
		add(6, () -> server(mc, p -> {
			Mob mob = cast(p, kind, new Vec3(still ? 0 : -1.4, 0, 0));
			mob.setNoAi(true);
			prey = still ? null : cast(p, ModEntities.ARIA, new Vec3(name.endsWith("b") ? 0.4 : 1.6, 0, 0));
			if (prey != null) {
				prey.setNoAi(true);
			}
			actor = mob;
		}));
		add(0, () -> server(mc, p -> {
			if (!still) {
				actor.setNoAi(false);
				actor.setTarget(prey);
				action.accept((CaveMob) actor);
			}
			actor.tickCount = 0;
		}));
		steps.add(() -> await(mc, when, name));
	}

	private void await(Minecraft mc, ToIntFunction<CaveMob> when, String name) {
		if (!actor.isRemoved() && (actor.tickCount > 1000 || actor.tickCount < when.applyAsInt((CaveMob) actor))) {
			steps.addFirst(() -> await(mc, when, name));
		} else {
			shot(mc, name);
			wait = 2;
		}
	}

	/** Untuk laporan macet: siapa yang berhenti, servernya, pemainnya, atau pemasangannya. */
	private static String state(Minecraft mc) {
		var server = mc.getSingleplayerServer();
		if (server == null || server.getPlayerList().getPlayers().isEmpty()) {
			return "belum ada pemain di world, layar " + mc.screen;
		}
		ServerPlayer p = server.getPlayerList().getPlayers().getFirst();
		DungeonRun run = Prologue.get(server).run();
		StringBuilder out = new StringBuilder("tahap " + run.phase() + ", lantai jadi " + (run.floors() == null ? "-" : run.floors().built()) + ", tick server " + server.getTickCount() + ", jeda " + mc.isPaused()
				+ ", layar " + mc.screen + ", pemain di " + p.level().dimension().location() + " " + p.blockPosition().toShortString() + (p.isAlive() ? "" : " (mati)") + ", server sedang:");
		for (StackTraceElement at : server.getRunningThread().getStackTrace()) {
			out.append("\n\t").append(at);
		}
		return out.toString();
	}

	private void waitBuilt(Minecraft mc) {
		DungeonRun run = Prologue.get(mc.getSingleplayerServer()).run();
		if (run.phase() == DungeonRun.Phase.IDLE) {
			Mineadd.LOG.error("[gua] GAGAL: permainan berhenti sebelum gua selesai. {}", state(mc));
			Runtime.getRuntime().halt(1);
		}
		if (run.floors().built() < DungeonFloors.COUNT) {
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
