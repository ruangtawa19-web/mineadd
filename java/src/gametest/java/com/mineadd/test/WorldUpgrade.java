package com.mineadd.test;

import com.mineadd.Mineadd;
import com.mineadd.dungeon.Prologue;
import com.mineadd.entity.CompanionEntity;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.BackupConfirmScreen;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.input.KeyEvent;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

/**
 * World pemain harus tetap utuh sesudah mod di-update. NAIK=buat (dijalankan dengan versi lama) menaruh semua blok dan item
 * Mineadd lalu menyimpan selagi pemain di dalam dungeon; NAIK=buka (versi baru) membuka world yang sama dan mencocokkannya.
 * NAIK_DI=the_nether atau the_end: pemainnya disimpan di dimensi itu, dan versi baru harus memulangkannya tanpa mengubah isi dimensinya.
 * Aktif hanya dengan -Dmineadd.autopilot=tinggi dan NAIK terisi. Dijalankan models/alat/naik.sh; berkas ini harus tetap bisa
 * dikompilasi oleh versi lama, jadi jangan memakai kelas yang baru.
 */
public class WorldUpgrade implements ClientModInitializer {
	private static final String WORLD = "naik";
	private static final Path LIST = Path.of("naik.txt");
	private static final int FLOOR = 100;
	/** Jauh dari titik 0, 0, karena di End Minecraft membangun portal keluarnya di sana dan menimpa blok lain. */
	private static final BlockPos MARK = new BlockPos(42, FLOOR + 1, 42);
	private final boolean create = "buat".equals(System.getenv("NAIK"));
	private final String away = System.getenv("NAIK_DI");
	private int step, wait = 40, total;
	private volatile String failure;
	private volatile boolean done;

	@Override
	public void onInitializeClient() {
		if (System.getenv("NAIK") != null) {
			ClientTickEvents.END_CLIENT_TICK.register(this::tick);
		}
	}

	private void tick(Minecraft mc) {
		if (++total > 20 * 170) {
			finish(mc, "waktu habis di langkah " + step);
		}
		if (failure != null) {
			finish(mc, failure);
		}
		if (wait-- > 0) {
			return;
		}
		wait = 0;
		if (step == 0) {
			if (mc.gui.overlay() != null || !(mc.gui.screen() instanceof TitleScreen)) {
				return;
			}
			mc.options.pauseOnLostFocus = false;
			mc.options.renderDistance().set(6);
			if (create) {
				mc.createWorldOpenFlows().createFreshLevel(WORLD, new LevelSettings(WORLD, GameType.SURVIVAL, new LevelSettings.DifficultySettings(Difficulty.NORMAL, false, false), true, WorldDataConfiguration.DEFAULT),
						new WorldOptions(7, true, false), access -> access.lookupOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.NORMAL).value().createWorldDimensions(), mc.gui.screen());
			} else {
				mc.createWorldOpenFlows().openWorld(WORLD, () -> failure = "world lama tidak bisa dibuka");
			}
			next(100);
			return;
		}
		if (mc.player == null && !create && (mc.gui.screen() instanceof BackupConfirmScreen || mc.gui.screen() instanceof ConfirmScreen)) {
			// Layar bawaan untuk world dari versi Minecraft lama: buat cadangan dulu, lalu masuk. Tombol pertama selalu yang setuju
			var screen = mc.gui.screen();
			Mineadd.LOG.info("[naik] layar {}: {}", screen.getClass().getSimpleName(), screen.getTitle().getString());
			shot(mc, "0-" + screen.getClass().getSimpleName());
			for (var child : screen.children()) {
				if (child instanceof Button button) {
					button.onPress(new KeyEvent(InputConstants.KEY_RETURN, InputConstants.KEY_RETURN, 0, false));
					break;
				}
			}
			wait = 20;
			return;
		}
		if (mc.player == null || mc.gui.screen() != null) {
			return;
		}
		if (create) {
			switch (step) {
				case 1 -> {
					server(mc, this::fill);
					next(60);
				}
				case 2 -> {
					server(mc, p -> {
						if (away == null) {
							Prologue.get(p.level().getServer()).enter(p);
							return;
						}
						ServerLevel level = away(p);
						for (BlockPos at : BlockPos.betweenClosed(38, FLOOR, 38, 42, FLOOR + 3, 42)) {
							level.setBlockAndUpdate(at, at.getY() == FLOOR ? Blocks.OBSIDIAN.defaultBlockState() : Blocks.AIR.defaultBlockState());
						}
						level.setBlockAndUpdate(MARK, Blocks.GOLD_BLOCK.defaultBlockState());
						p.teleportTo(level, 40.5, FLOOR + 1, 40.5, java.util.Set.of(), 0, 0, true);
					});
					next(700);
				}
				default -> finish(mc, away != null ? mc.player.level().dimension().identifier().getPath().equals(away) ? null : "tidak masuk " + away : mc.player.level().dimension() == Prologue.DIMENSION ? null : "tidak masuk dungeon");
			}
			return;
		}
		if (away != null) {
			if (step == 1) {
				shot(mc, "pulang-dari-" + away);
				server(mc, p -> {
					boolean kept = away(p).getBlockState(MARK).is(Blocks.GOLD_BLOCK);
					Mineadd.LOG.info("[naik] disimpan di {}, sekarang di {} {}, nyawa {}, isi dimensi utuh {}, terjepit {}, jenis barang {}", away, p.level().dimension().identifier(), p.blockPosition().toShortString(), p.getHealth(), kept, p.isInWall(), p.getInventory().getNonEquipmentItems().stream().filter(i -> !i.isEmpty()).count());
					if (p.level() != p.level().getServer().overworld() || p.isInWall() || !p.isAlive() || !kept || p.getInventory().isEmpty()) {
						failure = "tidak pulang dengan selamat dari " + away;
					}
				});
				next(40);
			} else {
				finish(mc, null);
			}
			return;
		}
		switch (step) {
			case 1 -> {
				shot(mc, "1-dibuka-di-dungeon");
				server(mc, p -> {
					int friends = p.level().getEntitiesOfClass(CompanionEntity.class, p.getBoundingBox().inflate(60)).size();
					Mineadd.LOG.info("[naik] dibuka di {} {}, nyawa {}, pendamping {}, item di tangan {}", p.level().dimension().identifier(), p.blockPosition().toShortString(), p.getHealth(), friends, p.getMainHandItem());
					if (p.level().dimension() != Prologue.DIMENSION || friends < 10 || p.isInWall()) {
						failure = "dungeon lama: " + p.level().dimension().identifier() + ", pendamping " + friends + ", terjepit " + p.isInWall();
					}
				});
				next(60);
			}
			case 2 -> {
				server(mc, p -> {
					Prologue.get(p.level().getServer()).leave(p);
					p.teleportTo(p.level().getServer().overworld(), 0.5, FLOOR + 3, 0.5, java.util.Set.of(), 0, 40, true);
				});
				next(100);
			}
			case 3 -> {
				shot(mc, "2-blok-lama");
				server(mc, this::compare);
				next(40);
			}
			case 4 -> {
				server(mc, p -> Prologue.get(p.level().getServer()).enter(p));
				next(300);
			}
			case 5 -> {
				shot(mc, "3-dungeon-baru");
				server(mc, p -> {
					if (p.level().dimension() != Prologue.DIMENSION || p.isInWall() || p.getY() < 1) {
						failure = "tidak bisa masuk dungeon baru: " + p.position();
					}
				});
				next(20);
			}
			default -> finish(mc, done ? null : "isi world belum dicocokkan");
		}
	}

	private ServerLevel away(ServerPlayer p) {
		return p.level().getServer().getLevel(net.minecraft.resources.ResourceKey.create(Registries.DIMENSION, net.minecraft.resources.Identifier.withDefaultNamespace(away)));
	}

	private static BlockPos spot(int i) {
		return new BlockPos(i % 8 * 2 - 7, FLOOR + 1, i / 8 * 2 + 3);
	}

	/** Semua blok Mineadd berjajar di lantai batu, semua itemnya di peti. */
	private void fill(ServerPlayer p) {
		ServerLevel level = p.level();
		List<String> out = new ArrayList<>();
		for (BlockPos at : BlockPos.betweenClosed(-10, FLOOR, -10, 10, FLOOR, 24)) {
			level.setBlockAndUpdate(at, Blocks.STONE.defaultBlockState());
		}
		p.teleportTo(level, 0.5, FLOOR + 1, 0.5, java.util.Set.of(), 0, 0, true);
		int i = 0;
		for (Block block : BuiltInRegistries.BLOCK) {
			if (BuiltInRegistries.BLOCK.getKey(block).getNamespace().equals(Mineadd.ID)) {
				level.setBlock(spot(i), block.defaultBlockState(), 2 | 16);
				out.add("blok " + i++ + " " + level.getBlockState(spot(i - 1)));
			}
		}
		int n = 0;
		for (var item : BuiltInRegistries.ITEM) {
			if (BuiltInRegistries.ITEM.getKey(item).getNamespace().equals(Mineadd.ID)) {
				BlockPos at = new BlockPos(-8 + n / 27 * 3, FLOOR + 1, -6);
				if (n % 27 == 0) {
					level.setBlockAndUpdate(at, Blocks.CHEST.defaultBlockState());
				}
				((ChestBlockEntity) level.getBlockEntity(at)).setItem(n % 27, new ItemStack(item, 1));
				out.add("item " + n++ + " " + BuiltInRegistries.ITEM.getKey(item));
			}
		}
		p.getInventory().add(new ItemStack(BuiltInRegistries.ITEM.getValue(Mineadd.id("wand_beginner"))));
		try {
			Files.write(LIST, out);
		} catch (java.io.IOException e) {
			failure = e.toString();
		}
	}

	private void compare(ServerPlayer p) {
		ServerLevel level = p.level();
		List<String> wrong = new ArrayList<>();
		int blocks = 0, items = 0;
		try {
			for (String line : Files.readAllLines(LIST)) {
				String[] w = line.split(" ", 3);
				int i = Integer.parseInt(w[1]);
				String now;
				if (w[0].equals("blok")) {
					blocks++;
					now = level.getBlockState(spot(i)).toString();
				} else {
					items++;
					now = level.getBlockEntity(new BlockPos(-8 + i / 27 * 3, FLOOR + 1, -6)) instanceof ChestBlockEntity chest
							? BuiltInRegistries.ITEM.getKey(chest.getItem(i % 27).getItem()).toString() : "peti hilang";
				}
				if (!now.equals(w[2])) {
					wrong.add(w[2] + " jadi " + now);
				}
			}
		} catch (java.io.IOException e) {
			wrong.add(e.toString());
		}
		Mineadd.LOG.info("[naik] {} blok dan {} item dicocokkan, berbeda: {}", blocks, items, wrong);
		if (!wrong.isEmpty() || blocks == 0 || items == 0) {
			failure = "isi world berubah: " + wrong;
		}
		done = true;
	}

	private void next(int delay) {
		step++;
		wait = delay;
	}

	private static void server(Minecraft mc, java.util.function.Consumer<ServerPlayer> action) {
		var server = mc.getSingleplayerServer();
		server.execute(() -> action.accept(server.getPlayerList().getPlayers().get(0)));
	}

	private static void shot(Minecraft mc, String name) {
		Screenshot.grab(mc.gameDirectory, name + ".png", mc.gameRenderer.mainRenderTarget(), 1, m -> {});
	}

	private void finish(Minecraft mc, String error) {
		if (error != null) {
			Mineadd.LOG.error("[naik] GAGAL: {}", error);
			Runtime.getRuntime().halt(1);
		}
		Mineadd.LOG.info("[naik] LULUS");
		mc.stop();
		wait = Integer.MAX_VALUE;
	}
}
