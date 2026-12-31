package com.mineadd.hydra;

import com.mineadd.test.Rig;
import com.mineadd.Balance;
import com.mineadd.Mineadd;
import com.mineadd.combat.Might;
import com.mineadd.entity.boss.Hydra;
import com.mineadd.entity.boss.HydraBoss;
import com.mineadd.entity.boss.HydraPart;
import com.mineadd.entity.monster.CaveMob;
import com.mineadd.registry.ModBlocks;
import com.mineadd.registry.ModMonsters;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.IntStream;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.Vec3;

/** Mendatangi beberapa lantai dungeon Hydra di game asli dan memotretnya: models/alat/hydra.sh. Aktif hanya dengan -Dmineadd.autopilot=hydra. */
public class HydraTour implements ClientModInitializer {
	private static final int SHOTS = 3;
	private final Deque<Runnable> steps = new ArrayDeque<>();
	private int wait = 40, total;
	private volatile String failure;
	private volatile BlockPos chest;

	@Override
	public void onInitializeClient() {
		if ("hydra".equals(System.getProperty("mineadd.autopilot"))) {
			ClientTickEvents.END_CLIENT_TICK.register(this::tick);
		}
	}

	private void tick(Minecraft mc) {
		if (++total > 20 * 450) {
			fail("waktu habis");
		}
		if (wait-- > 0 || mc.gui.overlay() != null) {
			return;
		}
		wait = 0;
		if (mc.level == null) {
			if (mc.gui.screen() instanceof TitleScreen) {
				mc.options.pauseOnLostFocus = false;
				mc.options.renderDistance().set(12);
				mc.createWorldOpenFlows().createFreshLevel("hydra", new LevelSettings("hydra", GameType.CREATIVE, new LevelSettings.DifficultySettings(Difficulty.NORMAL, false, false), true, WorldDataConfiguration.DEFAULT),
						new WorldOptions(1, System.getenv("GERBANG") != null, false), access -> access.lookupOrThrow(Registries.WORLD_PRESET).getOrThrow(System.getenv("GERBANG") == null ? WorldPresets.FLAT : WorldPresets.NORMAL).value().createWorldDimensions(), mc.gui.screen());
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
		Rig.hide(true);
		if (System.getenv("GERBANG") != null) {
			gate(mc);
			return;
		}
		if (System.getenv("KRITIS") != null) {
			// Pukulan yang sama ke empat monster: biasa dari depan, dari belakang, kepala, dan saat kedinginan
			String[] names = {"grave_knight", "grave_knight", "lost_miner", "slag_zombie"};
			add(1, () -> mc.player.connection.sendCommand("jurang 1"));
			add(200, () -> Rig.hide(false));
			for (int i = 0; i < names.length; i++) {
				int n = i;
				CaveMob[] mob = {null};
				add(5, () -> server(mc, p -> {
					p.setYRot(-90);
					mob[0] = ModMonsters.ALL.get(names[n]).create(p.level(), net.minecraft.world.entity.EntitySpawnReason.EVENT);
					mob[0].setNoAi(true);
					mob[0].snapTo(p.getX() + 3.2, p.getY(), p.getZ(), n == 1 ? -90 : 90, 0);
					mob[0].setYBodyRot(mob[0].getYRot());
					mob[0].setYHeadRot(mob[0].getYRot());
					if (n == 3) {
						mob[0].addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 200, 0));
					}
					p.level().addFreshEntity(mob[0]);
					p.teleportTo(p.level(), p.getX(), p.getY(), p.getZ(), java.util.Set.of(), -90, n == 2 ? 2 : 12, true);
				}));
				add(20, () -> server(mc, p -> mob[0].hurtOrSimulate(p.damageSources().playerAttack(p), 9)));
				add(7, () -> shot(mc, "bos-000-kritis-%d".formatted(n)));
				add(20, () -> server(mc, p -> mob[0].discard()));
			}
			add(0, () -> {
				Mineadd.LOG.info("[hydra] SEMUA LANGKAH LULUS");
				mc.stop();
			});
			return;
		}
		if (System.getenv("POTRET") != null) {
			for (String floor : System.getenv("POTRET").split(" ")) {
				portrait(mc, Integer.parseInt(floor) - 1);
			}
			add(0, () -> {
				Mineadd.LOG.info("[hydra] SEMUA LANGKAH LULUS");
				mc.stop();
			});
			return;
		}
		if (System.getenv("SARANG") != null) {
			for (String floor : System.getenv("SARANG").split(" ")) {
				den(mc, Integer.parseInt(floor) - 1);
			}
			add(0, () -> {
				Mineadd.LOG.info("[hydra] SEMUA LANGKAH LULUS");
				mc.stop();
			});
			return;
		}
		if (System.getenv("PETA") != null) {
			Rig.hide(false);
			for (String floor : System.getenv("PETA").split(" ")) {
				int number = Integer.parseInt(floor);
				add(200, () -> mc.player.connection.sendCommand("jurang " + number));
				add(5, () -> shot(mc, "bos-%03d-peta-0".formatted(number)));
				// Berjalan sepertiga jalan supaya ada yang terjelajahi, lalu buka peta penuh dengan tombolnya
				for (int i = 1; i <= 8; i++) {
					int part = i;
					add(12, () -> server(mc, p -> {
						List<BlockPos> route = HydraFloors.shape(p.level(), number - 1).route();
						int at = route.size() * part / 24;
						BlockPos to = HydraFloors.world(number - 1, HydraGenerator.stand(HydraFloors.shape(p.level(), number - 1), route.get(at).getX(), route.get(at).getZ()));
						BlockPos ahead = route.get(at + 4).subtract(route.get(at));
						p.teleportTo(p.level(), to.getX() + 0.5, to.getY(), to.getZ() + 0.5, java.util.Set.of(), (float) Math.toDegrees(Math.atan2(-ahead.getX(), ahead.getZ())), 5, true);
					}));
				}
				add(60, () -> { });
				add(5, () -> shot(mc, "bos-%03d-peta-1".formatted(number)));
				add(20, () -> KeyMapping.click(InputConstants.Type.KEYBOARD.getOrCreate(InputConstants.KEY_M)));
				add(5, () -> shot(mc, "bos-%03d-peta-2".formatted(number)));
				add(5, () -> {
					if (mc.gui.screen() == null) {
						fail("peta lantai " + number + " tidak terbuka");
					}
					mc.gui.setScreen(null);
				});
			}
			add(0, () -> {
				Mineadd.LOG.info("[hydra] SEMUA LANGKAH LULUS");
				mc.stop();
			});
			return;
		}
		if (System.getenv("PINTU") != null) {
			for (String floor : System.getenv("PINTU").split(" ")) {
				door(mc, Integer.parseInt(floor) - 1);
			}
			add(0, () -> {
				Mineadd.LOG.info("[hydra] SEMUA LANGKAH LULUS");
				mc.stop();
			});
			return;
		}
		if (System.getenv("BOS") != null) {
			if (System.getenv("LEVEL") != null) {
				add(20, () -> server(mc, p -> p.level().getServer().getCommands().performPrefixedCommand(p.createCommandSourceStack().withPermission(net.minecraft.server.permissions.LevelBasedPermissionSet.GAMEMASTER), "level atur " + System.getenv("LEVEL"))));
			}
			for (String floor : System.getenv("BOS").split(" ")) {
				if (floor.equals("100")) {
					lair(mc);
				} else {
					boss(mc, Integer.parseInt(floor) - 1);
				}
			}
			add(0, () -> {
				Mineadd.LOG.info("[hydra] SEMUA LANGKAH LULUS");
				mc.stop();
			});
			return;
		}
		add(100, () -> mc.player.connection.sendCommand("jurang"));
		add(0, () -> shot(mc, "hydra-000-masuk"));
		// Terjun sungguhan: lubang turun harus membawa pemain ke lantai berikutnya
		add(100, () -> server(mc, p -> {
			BlockPos exit = HydraFloors.shape(p.level(), 0).exit;
			p.getAbilities().flying = false;
			p.onUpdateAbilities();
			p.teleportTo(p.level(), exit.getX() + 0.5, exit.getY() + 1, exit.getZ() + 0.5, java.util.Set.of(), 0, 60, true);
		}));
		add(0, () -> {
			int floor = HydraFloors.floorAt(mc.player.getBlockX());
			if (floor != 1) {
				fail("terjun dari lantai 1 malah sampai di lantai " + (floor + 1));
			}
			Mineadd.LOG.info("[hydra] terjun ke lantai 2 berhasil");
		});
		// Dinding di sekitar pemain harus melahirkan monster dengan sendirinya
		add(420, () -> server(mc, p -> p.setGameMode(GameType.SURVIVAL)));
		add(20, () -> server(mc, p -> {
			var births = HydraRun.get(p.level().getServer()).births;
			if (births.alive().isEmpty()) {
				failure = "tidak ada monster yang lahir di lantai 2";
			}
			Mineadd.LOG.info("[hydra] lahir {}", births.alive().stream().map(m -> m.getType().getDescriptionId() + " HP " + m.getMaxHealth()).toList());
			births.alive().forEach(m -> m.discard());
			p.setGameMode(GameType.CREATIVE);
			p.level().getGameRules().set(GameRules.SPAWN_MOBS, false, p.level().getServer());
		}));
		add(0, () -> {
			if (failure != null) {
				fail(failure);
			}
		});
		// Peti di dunia asli harus punya isi, bukan hanya bloknya
		int deep = 79;
		add(100, () -> server(mc, p -> {
			ServerLevel level = p.level().getServer().getLevel(HydraFloors.DIMENSION);
			BlockPos at = HydraFloors.world(deep, HydraFloors.shape(level, deep).chests().getFirst());
			p.getAbilities().flying = true;
			p.onUpdateAbilities();
			p.teleportTo(level, at.getX() - 2.5, at.getY() + 1.5, at.getZ() + 0.5, java.util.Set.of(), -90, 40, true);
			chest = at;
		}));
		add(10, () -> shot(mc, "peti"));
		add(20, () -> server(mc, p -> {
			if (!(p.level().getBlockEntity(chest) instanceof BarrelBlockEntity box)) {
				failure = "peti di " + chest + " tidak punya isi: " + p.level().getBlockState(chest);
				return;
			}
			box.unpackLootTable(p);
			Mineadd.LOG.info("[hydra] peti lantai {}: {}", deep + 1, IntStream.range(0, box.getContainerSize()).mapToObj(box::getItem).filter(i -> !i.isEmpty()).toList());
			failure = box.isEmpty() ? "peti kosong" : failure;
		}));
		add(0, () -> {
			if (failure != null) {
				fail(failure);
			}
		});
		if (System.getenv("BAHAYA") != null) {
			int[] zones = {15, 25, 35, 65, 75};
			for (HydraHazards.Strike strike : HydraHazards.Strike.values()) {
				int floor = zones[strike.ordinal()] - 2;
				add(100, () -> server(mc, p -> view(p, floor, 1)));
				add(22, () -> server(mc, p -> {
					// Di lantai ruangan, delapan blok di depan kamera
					Vec3 ahead = p.position().add(16, 0, 0);
					BlockPos at = BlockPos.containing(ahead);
					while (at.getY() > 5 && p.level().getBlockState(at.below()).isAir()) {
						at = at.below();
					}
					p.teleportTo(p.level(), at.getX() - 7.5, at.getY() + 3.5, at.getZ() + 0.5, java.util.Set.of(), -90, 25, true);
					HydraRun.get(p.level().getServer()).hazards.warn(Vec3.atBottomCenterOf(at), strike, floor);
				}));
				add(12, () -> shot(mc, "bahaya-" + strike.ordinal() + "-1"));
				add(20, () -> shot(mc, "bahaya-" + strike.ordinal() + "-2"));
			}
		}
		String only = System.getenv("LANTAI");
		for (String word : (only == null ? "1 5 14 24 34 44 54 64 74 84 95 99 100" : only).split(" ")) {
			int number = Integer.parseInt(word);
			for (int n = 0; n < SHOTS; n++) {
				int i = n;
				add(number == HydraFloors.COUNT ? 260 : HydraFloors.isSafe(number - 1) ? 200 : 100, () -> server(mc, p -> view(p, number - 1, i)));
				add(2, () -> shot(mc, "hydra-%03d-%d".formatted(number, i + 1)));
			}
		}
		// Perintah lompat lantai, seperti yang diketik pemain: harus berdiri di lantai yang diminta, bukan jatuh ke jurang
		for (int number : new int[] {1, 10, 50, 99, 100}) {
			add(200, () -> mc.player.connection.sendCommand("jurang " + number));
			add(2, () -> shot(mc, "perintah-%03d".formatted(number)));
			add(0, () -> {
				int floor = HydraFloors.floorAt(mc.player.getBlockX()) + 1;
				Mineadd.LOG.info("[hydra] /jurang {} sampai di lantai {} tinggi {} berdiri {}", number, floor, mc.player.getBlockY(), mc.player.onGround());
				if (floor != number || !mc.player.isAlive() || mc.player.getBlockY() < 5) {
					fail("/jurang " + number + " sampai di lantai " + floor + " tinggi " + mc.player.getBlockY());
				}
			});
		}
		add(40, () -> mc.player.connection.sendCommand("jurang keluar"));
		add(0, () -> {
			if (HydraRun.isInside(mc.level)) {
				fail("tidak bisa keluar");
			}
			Mineadd.LOG.info("[hydra] SEMUA LANGKAH LULUS");
			mc.stop();
		});
	}

	/** Cari gerbang di dunia biasa, potret, lompat ke lubangnya, lalu pastikan pulangnya di luar lubang. */
	private void gate(Minecraft mc) {
		add(300, () -> server(mc, p -> {
			ServerLevel level = p.level();
			var holder = level.registryAccess().lookupOrThrow(Registries.STRUCTURE).getOrThrow(ResourceKey.create(Registries.STRUCTURE, Mineadd.id("abyss_gate")));
			for (int i = 0; i < 3; i++) {
				var found = level.getChunkSource().getGenerator().findNearestMapStructure(level, HolderSet.direct(holder), p.blockPosition().offset(i * 1500, 0, 0), 60, false);
				if (found == null) {
					fail("gerbang tidak ditemukan");
				}
				Mineadd.LOG.info("[hydra] gerbang di {}", found.getFirst());
				chest = i == 0 ? found.getFirst() : chest;
			}
			// Tepat di tengah potongan ada lubangnya, jadi yang ketemu di sana adalah portal di dasarnya
			BlockPos portal = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, level.getChunk(chest).getPos().getMiddleBlockPosition(0));
			if (!level.getBlockState(portal).is(ModBlocks.HYDRA_PORTAL)) {
				fail("tidak ada portal di dasar gerbang " + portal);
			}
			chest = portal.above(HydraGate.DEPTH);
			p.getAbilities().flying = true;
			p.onUpdateAbilities();
			p.teleportTo(level, chest.getX() - 30, chest.getY() + 20, chest.getZ() + 0.5, java.util.Set.of(), -90, 26, true);
		}));
		steps.add(() -> settle(mc, 160));
		add(4, () -> shot(mc, "gerbang-1"));
		add(100, () -> server(mc, p -> p.teleportTo(p.level(), chest.getX() - 7, chest.getY() + 9, chest.getZ() + 7, java.util.Set.of(), -135, 48, true)));
		add(4, () -> shot(mc, "gerbang-2"));
		add(160, () -> server(mc, p -> {
			p.setGameMode(GameType.SURVIVAL);
			p.teleportTo(p.level(), chest.getX() + 0.5, chest.getY() + 1, chest.getZ() + 0.5, java.util.Set.of(), 0, 0, true);
		}));
		add(100, () -> server(mc, p -> {
			if (!HydraRun.isInside(p.level()) || p.getHealth() < p.getMaxHealth()) {
				fail("lompat ke gerbang berakhir di " + p.level().dimension().identifier() + " " + p.blockPosition() + ", HP " + p.getHealth());
			}
			HydraRun.get(p.level().getServer()).leave(p);
		}));
		add(10, () -> server(mc, p -> {
			if (HydraRun.isInside(p.level()) || Math.abs(p.getY() - chest.getY()) > 8 || p.isInWall()) {
				fail("pulang dari gerbang berakhir di " + p.level().dimension().identifier() + " " + p.blockPosition());
			}
			Mineadd.LOG.info("[hydra] masuk dan pulang lewat gerbang berhasil, di {}", p.blockPosition());
		}));
		add(0, () -> {
			Mineadd.LOG.info("[hydra] SEMUA LANGKAH LULUS");
			mc.stop();
		});
	}

	/** Gerbang ruang bos: tertutup dari jauh, terangkat saat didekati. */
	private void door(Minecraft mc, int floor) {
		HydraShape.Gate[] gate = {null};
		add(180, () -> server(mc, p -> {
			ServerLevel level = p.level().getServer().getLevel(HydraFloors.DIMENSION);
			gate[0] = HydraFloors.shape(level, floor).gates().stream().filter(HydraShape.Gate::main).findFirst().orElseThrow();
			p.getAbilities().flying = true;
			p.onUpdateAbilities();
			before(p, level, floor, gate[0], 16, 3);
		}));
		add(2, () -> shot(mc, "bos-%03d-00-gerbang-0".formatted(floor + 1)));
		add(45, () -> server(mc, p -> {
			if (!p.level().getBlockState(HydraFloors.world(floor, gate[0].at())).is(ModBlocks.BOSS_DOOR)) {
				fail("pintu lantai " + (floor + 1) + " tidak tertutup");
			}
			before(p, p.level(), floor, gate[0], 9, 1);
		}));
		add(0, () -> shot(mc, "bos-%03d-00-gerbang-1".formatted(floor + 1)));
		add(1, () -> server(mc, p -> {
			if (!p.level().getBlockState(HydraFloors.world(floor, gate[0].at())).isAir()) {
				fail("pintu lantai " + (floor + 1) + " tidak terbuka");
			}
		}));
	}

	private static void before(ServerPlayer p, ServerLevel level, int floor, HydraShape.Gate g, int away, double up) {
		BlockPos at = HydraFloors.world(floor, g.place(0, 0, away));
		p.teleportTo(level, at.getX() + 0.5, at.getY() + up, at.getZ() + 0.5, java.util.Set.of(), g.alongX() ? g.out() * 90 : g.out() > 0 ? 180 : 0, -8, true);
	}

	/** Sarangnya saja, tanpa bos: dari pintu masuk, dari pusat ke empat arah, dan dari atas. Penonton tidak membangunkan bosnya. */
	private void den(Minecraft mc, int floor) {
		double[][] views = HydraDen.isFlooded(HydraFloors.zone(floor)) ? new double[][] {{0.85, 0, 22, 20}, {0.1, 2.2, 6, -4}, {0.1, 4.2, 6, -4}, {0.75, 2.6, 20, 25}, {0.6, 1.2, 5, -35}, {0.6, 5, 8, 0}}
				: new double[][] {{0.8, 0, 3, -8}, {0.1, 2.2, 2, -12}, {0.1, 4.2, 2, -12}, {0.75, 2.6, 13, 14}, {0.45, 1.2, 4, -35}, {0.6, 5, 5, 0}};
		for (int i = 0; i < views.length; i++) {
			double[] v = views[i];
			int n = i;
			add(i == 0 ? 200 : 30, () -> server(mc, p -> {
				Rig.hide(true);
				p.setGameMode(GameType.SPECTATOR);
				p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 20000, 0, false, false));
				HydraShape shape = HydraFloors.shape(p.level().getServer().getLevel(HydraFloors.DIMENSION), floor);
				BlockPos mouth = HydraGuards.mouth(shape), exit = shape.exit;
				double a = Math.atan2(mouth.getZ() - exit.getZ(), mouth.getX() - exit.getX()) + v[1];
				// 0,1 = berdiri di pusat dan melihat ke luar; selain itu melihat ke pusat
				Vec3 at = Vec3.atBottomCenterOf(HydraFloors.world(floor, exit)).add(Math.cos(a) * v[0] * shape.arena, v[2], Math.sin(a) * v[0] * shape.arena);
				p.teleportTo(p.level().getServer().getLevel(HydraFloors.DIMENSION), at.x, at.y, at.z, java.util.Set.of(), (float) Math.toDegrees(a) + (v[0] < 0.2 ? -90 : 90), (float) v[3], true);
			}));
			add(0, () -> shot(mc, "bos-%03d-sarang-%d".formatted(floor + 1, n)));
		}
	}

	/** Bosnya dibekukan lalu difoto dari dekat, dari bawah, menghadap kamera. */
	private void portrait(Minecraft mc, int floor) {
		add(1, () -> server(mc, p -> {
			ServerLevel level = p.level().getServer().getLevel(HydraFloors.DIMENSION);
			p.getAbilities().flying = true;
			p.onUpdateAbilities();
			BlockPos at = HydraFloors.world(floor, HydraGuards.mouth(HydraFloors.shape(level, floor)));
			p.teleportTo(level, at.getX() + 0.5, at.getY() + 2, at.getZ() + 0.5, java.util.Set.of(), 0, 10, true);
		}));
		add(180, () -> server(mc, p -> {
			Rig.hide(false);
			look(p, floor, 0.4, 3);
		}));
		add(150, () -> shot(mc, "bos-%03d-potret-0".formatted(floor + 1)));
		add(1, () -> server(mc, p -> {
			Rig.hide(true);
			HydraBoss boss = HydraRun.get(p.level().getServer()).guards.boss(floor);
			p.level().getEntitiesOfClass(CaveMob.class, p.getBoundingBox().inflate(80), mob -> mob != boss).forEach(CaveMob::discard);
			boss.setNoAi(true);
			double far = Math.max(boss.getBbHeight(), boss.getBbWidth() * 1.4) * 1.15 + boss.getBbWidth() / 2;
			Vec3 way = p.position().subtract(boss.position()).multiply(1, 0, 1).normalize().yRot(0.35f).scale(far);
			float yaw = (float) Math.toDegrees(Math.atan2(way.x, -way.z));
			p.teleportTo(p.level(), boss.getX() + way.x, boss.getY() + 0.4, boss.getZ() + way.z, java.util.Set.of(), yaw, (float) -Math.toDegrees(Math.atan2(boss.getBbHeight() * 0.55 - 2, far)), true);
			float face = yaw + 180 + 20;
			boss.snapTo(boss.getX(), boss.getY(), boss.getZ(), face, 0);
			boss.setYHeadRot(face);
			boss.setYBodyRot(face);
		}));
		add(40, () -> shot(mc, "bos-%03d-potret-1".formatted(floor + 1)));
	}

	/** Nyawa bosnya harus mengikuti kekuatan pemain ini. */
	private void tough(String who, ServerPlayer p, double health, double usual) {
		double might = Might.of(p);
		Mineadd.LOG.info("[hydra] {} bernyawa {} dari {}, kekuatan pemain {}", who, health, usual, might);
		if (Math.abs(health - usual * Might.health(might)) > 1) {
			fail(who + " bernyawa " + health + ", seharusnya " + usual * Might.health(might));
		}
	}

	/** Datangi arena bos: lubangnya harus tertutup, bosnya bangkit, tiap jurus dipotret, lalu ia dikalahkan dan jalannya terbuka. */
	private void boss(Minecraft mc, int floor) {
		door(mc, floor);
		add(160, () -> server(mc, p -> {
			ServerLevel level = p.level().getServer().getLevel(HydraFloors.DIMENSION);
			p.getAbilities().flying = true;
			p.onUpdateAbilities();
			BlockPos at = HydraFloors.world(floor, HydraGuards.mouth(HydraFloors.shape(level, floor)));
			p.teleportTo(level, at.getX() + 0.5, at.getY() + 2, at.getZ() + 0.5, java.util.Set.of(), 0, 10, true);
		}));
		add(24, () -> server(mc, p -> {
			Rig.hide(false);
			if (!HydraGuards.isSealed(p.level(), HydraFloors.shape(p.level(), floor), floor)) {
				fail("lubang lantai " + (floor + 1) + " tidak tertutup");
			}
			look(p, floor, 0.6, 3);
		}));
		for (int i = 0; i < 4; i++) {
			int n = i;
			add(14, () -> shot(mc, "bos-%03d-00-muncul-%d".formatted(floor + 1, n)));
		}
		add(1, () -> server(mc, p -> {
			HydraBoss boss = HydraRun.get(p.level().getServer()).guards.boss(floor);
			if (boss == null) {
				fail("bos lantai " + (floor + 1) + " tidak bangkit");
				return;
			}
			tough("bos lantai " + (floor + 1), p, boss.getMaxHealth(), HydraFloors.zone(floor).guard.create(p.level(), net.minecraft.world.entity.EntitySpawnReason.EVENT).getMaxHealth());
			p.setGameMode(GameType.SURVIVAL);
			p.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 20000, 4, false, false));
			p.level().getEntitiesOfClass(CaveMob.class, p.getBoundingBox().inflate(80), mob -> mob != boss).forEach(CaveMob::discard);
		}));
		if (HydraDen.isFlooded(HydraFloors.zone(floor))) {
			chase(mc, floor);
		}
		List<String> names = ModMonsters.BOSSES.values().stream().filter(type -> type == HydraFloors.zone(floor).guard)
				.flatMap(type -> type.create(mc.level, net.minecraft.world.entity.EntitySpawnReason.EVENT).skills().stream()).map(HydraBoss.Skill::name).filter(name -> !name.equals("emerge")).toList();
		for (int k = 0; k < names.size(); k++) {
			String name = names.get(k);
			int index = k + 1;
			add(1, () -> server(mc, p -> {
				HydraBoss boss = HydraRun.get(p.level().getServer()).guards.boss(floor);
				BlockPos exit = HydraFloors.world(floor, HydraFloors.shape(p.level(), floor).exit);
				boss.setHealth(boss.getMaxHealth());
				boss.snapTo(exit.getX() + 0.5, boss.getY(), exit.getZ() + 0.5);
				look(p, floor, 0.36, 1);
				boss.setTarget(p);
				boss.start(boss.skills().stream().filter(s -> s.name().equals(name)).findFirst().orElseThrow());
			}));
			for (int i = 0; i < 6; i++) {
				int n = i;
				add(name.equals("heart") ? 14 : 8, () -> shot(mc, "bos-%03d-%02d-%s-%d".formatted(floor + 1, index, name, n)));
			}
		}
		add(10, () -> server(mc, p -> HydraRun.get(p.level().getServer()).guards.boss(floor).hurtOrSimulate(p.damageSources().genericKill(), 1e9f)));
		for (int i = 0; i < 4; i++) {
			int n = i;
			add(20, () -> shot(mc, "bos-%03d-99-kalah-%d".formatted(floor + 1, n)));
		}
		add(1, () -> server(mc, p -> {
			if (HydraGuards.isSealed(p.level(), HydraFloors.shape(p.level(), floor), floor)) {
				fail("lubang lantai " + (floor + 1) + " tetap tertutup sesudah bosnya kalah");
			}
			Mineadd.LOG.info("[hydra] bos lantai {} kalah, jalannya terbuka, HP pemain sisa {}", floor + 1, p.getHealth());
			p.setGameMode(GameType.CREATIVE);
		}));
	}

	/** Pemain berenang 14 blok di atas gurita: ia harus naik mengejar, dan pemainnya tidak kehabisan napas. */
	private void chase(Minecraft mc, int floor) {
		double[] from = {0};
		add(1, () -> server(mc, p -> {
			HydraBoss boss = HydraRun.get(p.level().getServer()).guards.boss(floor);
			from[0] = boss.getY();
			look(p, floor, 0.4, 14);
			boss.setTarget(p);
		}));
		for (int i = 0; i < 6; i++) {
			int n = i;
			add(20, () -> shot(mc, "bos-%03d-00-renang-%d".formatted(floor + 1, n)));
		}
		add(1, () -> server(mc, p -> {
			double up = HydraRun.get(p.level().getServer()).guards.boss(floor).getY() - from[0];
			Mineadd.LOG.info("[hydra] gurita naik {} blok, napas pemain {}, berkah {}", up, p.getAirSupply(), p.getActiveEffects());
			if (up < 4 || p.getAirSupply() < p.getMaxAirSupply() - 5) {
				fail("gurita hanya naik " + up + ", napas pemain " + p.getAirSupply());
			}
		}));
	}

	/** Turun ke sarang lantai seratus: Hydra bangkit, tiap jurus dipotret, kepalanya diputus satu per satu, lalu ia dikalahkan. */
	private void lair(Minecraft mc) {
		door(mc, HydraFloors.LAIR);
		int[] n = {0};
		Consumer<String> photo = name -> shot(mc, "bos-100-%02d-%s".formatted(n[0], name));
		add(200, () -> server(mc, p -> {
			ServerLevel level = p.level().getServer().getLevel(HydraFloors.DIMENSION);
			p.level().getGameRules().set(GameRules.SPAWN_MOBS, false, p.level().getServer());
			p.getAbilities().flying = true;
			p.onUpdateAbilities();
			BlockPos at = HydraFloors.world(HydraFloors.LAIR, HydraLair.mouth(HydraFloors.shape(level, HydraFloors.LAIR)));
			p.teleportTo(level, at.getX() + 0.5, at.getY() + 2, at.getZ() + 0.5, java.util.Set.of(), -90, 0, true);
		}));
		add(20, () -> {
			Rig.hide(false);
			photo.accept("bibir-0");
			server(mc, p -> stand(p, 70, 4, -14));
		});
		for (int i = 0; i < 12; i++) {
			int k = i;
			add(15, () -> photo.accept("muncul" + k / 6 + "-" + k % 6));
		}
		add(20, () -> photo.accept("diam-0"));
		add(50, () -> photo.accept("diam-1"));
		add(1, () -> server(mc, p -> {
			if (HydraRun.get(p.level().getServer()).lair.boss() == null) {
				fail("Hydra tidak bangkit");
				return;
			}
			tough("kepala Hydra", p, HydraRun.get(p.level().getServer()).lair.boss().head(1).getMaxHealth(), Balance.HYDRA_NECK);
			p.setGameMode(GameType.SURVIVAL);
			p.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 20000, 4, false, false));
		}));
		for (HydraBoss.Skill skill : ModMonsters.HYDRA.create(mc.level, net.minecraft.world.entity.EntitySpawnReason.EVENT).skills()) {
			String name = skill.name();
			if (name.equals("emerge")) {
				continue;
			}
			add(12, () -> server(mc, p -> {
				n[0]++;
				Hydra hydra = HydraRun.get(p.level().getServer()).lair.boss();
				Vec3 nest = HydraLair.nest(p.level());
				hydra.snapTo(nest.x, nest.y, nest.z, name.equals("tail") ? -90 : 90, 0);
				hydra.setYBodyRot(hydra.getYRot());
				stand(p, 74, 3, -14);
				hydra.setTarget(p);
				hydra.start(skill(hydra, name));
			}));
			for (int i = 0; i < 4; i++) {
				int k = i;
				add(i == 3 ? 4 : 13, () -> photo.accept(name + "-" + k));
			}
		}
		// Kepala kiri dan kanan putus bergantian; yang ketiga dibiarkan supaya jantungnya terlihat
		for (int neck = 1; neck < Hydra.NECKS.length; neck++) {
			int which = neck;
			add(16, () -> server(mc, p -> {
				n[0]++;
				Hydra hydra = HydraRun.get(p.level().getServer()).lair.boss();
				stand(p, 70, 3, -10);
				hydra.setTarget(p);
				hydra.start(skill(hydra, "topple"));
			}));
			add(10, () -> server(mc, p -> strike(HydraRun.get(p.level().getServer()).lair.boss().head(which), p)));
			add(6, () -> photo.accept("putus-" + which + "-0"));
			add(24, () -> photo.accept("putus-" + which + "-1"));
			add(4, () -> server(mc, p -> strike(HydraRun.get(p.level().getServer()).lair.boss().head(which), p)));
		}
		add(100, () -> photo.accept("raja-0"));
		add(30, () -> server(mc, p -> {
			Hydra hydra = HydraRun.get(p.level().getServer()).lair.boss();
			if (!hydra.exposed()) {
				fail("raja masih kebal");
			}
			hydra.start(skill(hydra, "topple"));
		}));
		add(4, () -> photo.accept("raja-1"));
		add(10, () -> server(mc, p -> strike(HydraRun.get(p.level().getServer()).lair.boss().head(0), p)));
		for (int i = 0; i < 6; i++) {
			int k = i;
			add(30, () -> photo.accept("kalah-" + k));
		}
		add(1, () -> server(mc, p -> {
			if (HydraRun.get(p.level().getServer()).lair.boss() != null || HydraRun.get(p.level().getServer()).lair.returns <= p.level().getGameTime()) {
				fail("Hydra belum tercatat kalah");
			}
			Mineadd.LOG.info("[hydra] Hydra kalah, HP pemain sisa {}", p.getHealth());
		}));
	}

	private static HydraBoss.Skill skill(HydraBoss boss, String name) {
		return boss.skills().stream().filter(s -> s.name().equals(name)).findFirst().orElseThrow();
	}

	private static void strike(HydraPart part, ServerPlayer p) {
		part.damageCooldownTime = 0;
		part.hurtOrSimulate(p.damageSources().playerAttack(p), 1e6f);
	}

	/** Agak menyerong dari jalan masuk sarang, supaya leher yang rebah tidak menutupi kamera. */
	private static void stand(ServerPlayer p, int far, double up, float pitch) {
		HydraShape shape = HydraFloors.shape(p.level().getServer().getLevel(HydraFloors.DIMENSION), HydraFloors.LAIR);
		BlockPos at = HydraFloors.world(HydraFloors.LAIR, HydraGenerator.stand(shape, -far, far / 3));
		p.teleportTo(p.level().getServer().getLevel(HydraFloors.DIMENSION), at.getX() + 0.5, at.getY() + up, at.getZ() + 0.5, java.util.Set.of(), -108, pitch, true);
	}

	/** Berdiri di arena sejauh share dari pusatnya, menghadap bos. */
	private static void look(ServerPlayer p, int floor, double share, double up) {
		HydraShape shape = HydraFloors.shape(p.level(), floor);
		BlockPos mouth = HydraGuards.mouth(shape), exit = shape.exit;
		// Diukur dari jari-jari arena, bukan dari mulut lorong: di lantai kecil gerbangnya jauh di luar arena
		double part = share * 1.15 * shape.arena / Math.hypot(mouth.getX() - exit.getX(), mouth.getZ() - exit.getZ());
		int x = (int) Mth.lerp(part, exit.getX(), mouth.getX()), z = (int) Mth.lerp(part, exit.getZ(), mouth.getZ());
		BlockPos at = HydraFloors.world(floor, HydraGenerator.stand(shape, x, z));
		float yaw = (float) Math.toDegrees(Math.atan2(-(exit.getX() - x), exit.getZ() - z));
		p.teleportTo(p.level(), at.getX() + 0.5, at.getY() + up, at.getZ() + 0.5, java.util.Set.of(), yaw, -8, true);
	}

	/** Tunggu layar memuat dunia hilang, lalu beri waktu potongan di sekitarnya tergambar. */
	private void settle(Minecraft mc, int after) {
		boolean near = mc.player.blockPosition().closerThan(chest == null ? BlockPos.ZERO : chest, 60);
		if (mc.gui.screen() != null || !near) {
			steps.addFirst(() -> settle(mc, after));
			wait = 10;
			return;
		}
		wait = after;
	}

	private static void fail(String why) {
		Mineadd.LOG.error("[hydra] GAGAL: {}", why);
		Runtime.getRuntime().halt(1);
	}

	private static void view(ServerPlayer p, int floor, int n) {
		ServerLevel level = p.level().getServer().getLevel(HydraFloors.DIMENSION);
		HydraShape shape = HydraFloors.shape(level, floor);
		List<BlockPos> route = shape.route();
		int i = Math.min(route.size() - 16, new int[] {4, route.size() / 2, route.size() - 22}[n]);
		BlockPos at = route.get(i), to = route.get(i + 15);
		p.getAbilities().flying = true;
		p.onUpdateAbilities();
		if (n == 1 && shape instanceof HydraCaves caves) {
			// Dari sisi atas ruangan terluas, supaya kolam dan langit-langitnya ikut terlihat
			HydraCaves.Room r = caves.widest();
			p.teleportTo(level, HydraFloors.centerX(floor) + r.x() - r.r() * 0.55, r.y() + r.r() * 0.45, r.z(), java.util.Set.of(), -90, 22, true);
			return;
		}
		if (n == 2 && floor == HydraFloors.LAIR) {
			p.teleportTo(level, HydraFloors.centerX(floor) - 62, 78, 0, java.util.Set.of(), -90, -14, true);
			return;
		}
		int up = floor == HydraFloors.LAIR || HydraFloors.isSafe(floor) ? new int[] {3, 26, 9}[n] : 2;
		int ground = shape.area(at.getX(), at.getZ(), at.getX(), at.getZ()).column(at.getX(), at.getZ()).floor;
		Vec3 from = Vec3.atBottomCenterOf(HydraFloors.world(floor, at.atY(ground + up))), look = Vec3.atBottomCenterOf(HydraFloors.world(floor, to)).subtract(from);
		p.teleportTo(level, from.x, from.y, from.z, java.util.Set.of(), (float) Math.toDegrees(Math.atan2(-look.x, look.z)), n == 2 ? 14 : up > 9 ? 10 : -4, true);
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
		Screenshot.grab(mc.gameDirectory, name + ".png", mc.gameRenderer.mainRenderTarget(), 1, text -> Mineadd.LOG.info("[hydra] {} ({} fps)", name, mc.getFps()));
	}
}
