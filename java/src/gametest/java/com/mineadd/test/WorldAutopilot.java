package com.mineadd.test;

import com.mineadd.Mineadd;
import com.mineadd.studio.StudioContent;
import com.mineadd.studio.skill.SkillCast;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Consumer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

/**
 * Terbang keliling dunia biasa untuk memotret bioma, struktur, ore, dan skill dari paket contoh halaman Buat.
 * Aktif hanya dengan -Dmineadd.autopilot=dunia. DUNIA=skill (atau bioma, struktur, ore) memotret bagian itu saja. Yang tidak ditemukan membuat game keluar dengan kode 1.
 */
public class WorldAutopilot implements ClientModInitializer {
	private static final String NS = "contoh";
	private static final BlockPos FLOOR = new BlockPos(0, 200, 0);

	private record Stop(String name, int ticks, Consumer<ServerPlayer> go) {
	}

	private final List<Stop> stops = new ArrayList<>();
	private final List<String> missing = new ArrayList<>();
	private int step = -2;
	private int wait = 40;
	private int total;
	private int drawnFor;
	private volatile boolean busy;
	private volatile Runnable cast;
	private volatile int castIn;

	@Override
	public void onInitializeClient() {
		if ("dunia".equals(System.getProperty("mineadd.autopilot"))) {
			ClientTickEvents.END_CLIENT_TICK.register(this::tick);
		}
	}

	private void tick(Minecraft mc) {
		if (++total > 20 * 540) {
			finish(mc, "waktu habis di langkah " + step);
		}
		if (cast != null && castIn-- <= 0) {
			mc.getSingleplayerServer().execute(cast);
			cast = null;
		}
		if (busy || wait-- > 0) {
			return;
		}
		if (step == -2) {
			if (mc.screen instanceof TitleScreen) {
				mc.options.pauseOnLostFocus = false;
				mc.options.renderDistance().set(7);
				mc.createWorldOpenFlows().createFreshLevel("dunia",
						new LevelSettings("dunia", GameType.CREATIVE, false, Difficulty.NORMAL, true, new GameRules(), WorldDataConfiguration.DEFAULT),
						new WorldOptions(20261223, true, false),
						access -> access.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.NORMAL).value().createWorldDimensions(),
						mc.screen);
				step++;
			}
			return;
		}
		if (mc.player == null || mc.level == null || mc.screen != null) {
			return;
		}
		// Tunggu sampai semua potongan dunia tergambar, paling lama 20 detik.
		if (step >= 0 && !stops.get(step).name().startsWith("skill") && !drawn(mc) && wait > -400) {
			return;
		}
		if (step == -1) {
			for (String p : StudioContent.problems()) {
				Mineadd.LOG.error("[dunia] masalah paket: {}", p);
				missing.add(p);
			}
			StudioContent.loaded().forEach(l -> Mineadd.LOG.info("[dunia] {}", l));
			plan(mc);
		} else if (!stops.get(step).name().isEmpty()) {
			String name = stops.get(step).name();
			Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(), t -> Mineadd.LOG.info("[dunia] foto {}", name));
		}
		if (++step == stops.size()) {
			finish(mc, missing.isEmpty() ? null : String.join("; ", missing));
			return;
		}
		Stop next = stops.get(step);
		wait = next.ticks();
		busy = true;
		var server = mc.getSingleplayerServer();
		server.execute(() -> {
			try {
				next.go().accept(server.getPlayerList().getPlayer(mc.player.getUUID()));
			} catch (Exception e) {
				Mineadd.LOG.error("[dunia] {}", next.name(), e);
				missing.add(next.name() + ": " + e.getMessage());
			}
			busy = false;
		});
	}

	private boolean drawn(Minecraft mc) {
		var at = mc.player.chunkPosition();
		for (int x = -5; x <= 5; x++) {
			for (int z = -1; z <= 5; z++) {
				if (!mc.level.getChunkSource().hasChunk(at.x + x, at.z + z)) {
					drawnFor = 0;
					return false;
				}
			}
		}
		// Potongan yang baru datang butuh sebentar untuk masuk antrean gambar.
		return ++drawnFor > 30 && mc.levelRenderer.hasRenderedAllSections();
	}

	private void plan(Minecraft mc) {
		var access = mc.getSingleplayerServer().registryAccess();
		for (ResourceLocation id : access.registryOrThrow(Registries.BIOME).keySet()) {
			if (id.getNamespace().equals(NS)) {
				stops.add(new Stop("bioma-" + id.getPath(), 20, p -> biome(p, id)));
			}
		}
		for (ResourceLocation id : access.registryOrThrow(Registries.STRUCTURE).keySet()) {
			if (id.getNamespace().equals(NS)) {
				stops.add(new Stop("struktur-" + id.getPath(), 20, p -> structure(p, id)));
			}
		}
		stops.add(new Stop("ore-overworld", 100, p -> ore(p, Level.OVERWORLD)));
		stops.add(new Stop("ore-nether", 160, p -> ore(p, Level.NETHER)));
		stops.add(new Stop("ore-end", 160, p -> ore(p, Level.END)));
		stops.add(new Stop("", 80, p -> p.teleportTo(p.server.overworld(), 0, 206, 0, 0, 0)));
		stops.add(new Stop("", 40, p -> floor(p.server.overworld())));
		for (String id : List.of("bola_api", "sinar_es", "napas_racun", "hentakan_bumi", "pusaran_gelap", "hujan_meteor", "dinding_duri", "petir_berantai", "jebakan_rune", "tebasan_kilat", "doa_penyembuh", "panggil_prajurit")) {
			var skill = StudioContent.skill(ResourceLocation.fromNamespaceAndPath(NS, id));
			if (skill == null) {
				missing.add("skill " + id + " tidak ada");
				continue;
			}
			int after = switch (skill.kind()) {
				case BEAM, NOVA, CHAIN, DASH -> 3;
				case PROJECTILE, CONE -> 6;
				default -> 22;
			};
			stops.add(new Stop("skill-" + id, 45 + skill.castTicks() + after, p -> skill(p, id)));
		}
		String only = System.getenv("DUNIA");
		if (only != null) {
			stops.removeIf(s -> !s.name().startsWith(only) && !(s.name().isEmpty() && only.equals("skill")));
		}
	}

	private static void look(ServerPlayer p, ServerLevel level, BlockPos at, int back, int up) {
		p.setGameMode(GameType.SPECTATOR);
		level.setDayTime(6000);
		level.setWeatherParameters(6000, 0, false, false);
		float pitch = (float) Math.toDegrees(Math.atan2(up, back));
		p.teleportTo(level, at.getX() + 0.5, at.getY() + up, at.getZ() + 0.5 - back, 0, pitch);
	}

	private void biome(ServerPlayer p, ResourceLocation id) {
		ServerLevel level = p.server.overworld();
		var found = level.findClosestBiome3d(b -> b.is(id), new BlockPos(0, 80, 0), 6400, 32, 64);
		if (found == null) {
			missing.add("bioma " + id + " tidak ditemukan");
			return;
		}
		// Tepi bioma sering campur, jadi cari titik yang dikelilingi bioma yang sama.
		BlockPos best = found.getFirst();
		int most = -1;
		for (int x = -96; x <= 96; x += 16) {
			for (int z = -96; z <= 96; z += 16) {
				BlockPos at = found.getFirst().offset(x, 0, z).atY(70);
				int same = 0;
				for (int a = -32; a <= 32; a += 16) {
					for (int b = -32; b <= 32; b += 16) {
						same += level.getNoiseBiome((at.getX() + a) >> 2, 70 >> 2, (at.getZ() + b) >> 2).is(id) ? 1 : 0;
					}
				}
				if (same >= 20 && level.getChunkSource().getGenerator().getBaseHeight(at.getX(), at.getZ(),
						Heightmap.Types.WORLD_SURFACE_WG, level, level.getChunkSource().randomState()) <= level.getSeaLevel() + 1) {
					same = 0; // kolam: tidak memperlihatkan apa-apa
				}
				if (same > most) {
					most = same;
					best = at;
				}
			}
		}
		level.getChunk(best);
		BlockPos top = level.getHeightmapPos(Heightmap.Types.WORLD_SURFACE, best);
		Mineadd.LOG.info("[dunia] bioma {} di {}, {} dari 25 titik di sekitarnya sama", id, top.toShortString(), most);
		look(p, level, top, 30, 20);
	}

	private void structure(ServerPlayer p, ResourceLocation id) {
		ServerLevel level = p.server.overworld();
		var holder = level.registryAccess().registryOrThrow(Registries.STRUCTURE).getHolderOrThrow(ResourceKey.create(Registries.STRUCTURE, id));
		var found = level.getChunkSource().getGenerator().findNearestMapStructure(level, HolderSet.direct(holder), new BlockPos(0, 64, 0), 60, false);
		if (found == null) {
			missing.add("struktur " + id + " tidak ditemukan");
			return;
		}
		BlockPos at = found.getFirst();
		var start = level.structureManager().getStructureAt(level.getChunk(at).getPos().getWorldPosition().atY(at.getY()), holder.value());
		for (var s : level.getChunk(at).getAllStarts().values()) {
			if (s.isValid() && s.getStructure() == holder.value()) {
				start = s;
			}
		}
		if (!start.isValid()) {
			missing.add("struktur " + id + " tidak punya bangunan di " + at.toShortString());
			return;
		}
		var box = start.getBoundingBox();
		int size = Math.max(box.getXSpan(), Math.max(box.getYSpan(), box.getZSpan()));
		Mineadd.LOG.info("[dunia] struktur {} di {}, kotak {}", id, at.toShortString(), box);
		look(p, level, box.getCenter(), size / 2 + 4, size / 2 + 12);
	}

	/** Menghitung ore di 9 chunk, lalu melubangi batu di depan salah satunya supaya terlihat. */
	private void ore(ServerPlayer p, ResourceKey<Level> dimension) {
		ServerLevel level = p.server.getLevel(dimension);
		BlockPos base = dimension == Level.END ? new BlockPos(0, 0, 0) : new BlockPos(200, 0, 200);
		Map<String, Integer> counts = new TreeMap<>();
		BlockPos one = null;
		for (BlockPos at : BlockPos.betweenClosed(base.offset(-24, level.getMinBuildHeight(), -24), base.offset(23, dimension == Level.OVERWORLD ? 120 : 127, 23))) {
			ResourceLocation id = BuiltInRegistries.BLOCK.getKey(level.getBlockState(at).getBlock());
			if (id.getNamespace().equals(NS) && (id.getPath().contains("bijih"))) {
				counts.merge(id.getPath(), 1, Integer::sum);
				if (one == null || at.getY() > one.getY() && at.getY() < 40) {
					one = at.immutable();
				}
			}
		}
		Mineadd.LOG.info("[dunia] ore {} di 9 chunk: {}", dimension.location(), counts);
		if (one == null) {
			missing.add("tidak ada ore di " + dimension.location());
			return;
		}
		for (BlockPos at : BlockPos.betweenClosed(one.offset(-3, -2, -6), one.offset(3, 3, 1))) {
			ResourceLocation id = BuiltInRegistries.BLOCK.getKey(level.getBlockState(at).getBlock());
			if (!id.getNamespace().equals(NS)) {
				level.setBlock(at, Blocks.AIR.defaultBlockState(), 2);
			}
		}
		p.setGameMode(GameType.SPECTATOR);
		p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 4000, 0, false, false));
		p.teleportTo(level, one.getX() + 0.5, one.getY() - 0.8, one.getZ() - 4.5, 0, 0);
	}

	private static void floor(ServerLevel level) {
		for (BlockPos at : BlockPos.betweenClosed(FLOOR.offset(-14, 0, -8), FLOOR.offset(14, 0, 22))) {
			level.setBlockAndUpdate(at, Blocks.SMOOTH_STONE.defaultBlockState());
		}
	}

	private void skill(ServerPlayer p, String id) {
		ServerLevel level = p.server.overworld();
		p.removeAllEffects();
		level.setDayTime(6000);
		BlockPos floor = FLOOR;
		level.getEntities(p, p.getBoundingBox().inflate(64), e -> true).forEach(net.minecraft.world.entity.Entity::discard);
		p.setGameMode(GameType.SPECTATOR);
		p.teleportTo(level, floor.getX() + 11.5, floor.getY() + 6, floor.getZ() - 3.5, 45, 24);
		var caster = BuiltInRegistries.ENTITY_TYPE.get(ResourceLocation.fromNamespaceAndPath(NS, "raja")).spawn(level, floor.above(), MobSpawnType.COMMAND);
		var target = EntityType.IRON_GOLEM.spawn(level, floor.offset(0, 1, 8), MobSpawnType.COMMAND);
		if (!(caster instanceof net.minecraft.world.entity.Mob mob) || target == null) {
			missing.add("skill " + id + ": mob uji tidak muncul");
			return;
		}
		boolean moves = id.equals("tebasan_kilat");
		mob.removeAllGoals(g -> true);
		mob.setNoAi(!moves);
		target.setNoAi(true);
		mob.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, target.getEyePosition());
		mob.setYBodyRot(mob.getYRot());
		mob.setYHeadRot(mob.getYRot());
		// Beri waktu client memuat lantai dan mob sebelum merapal.
		castIn = 45;
		cast = () -> SkillCast.start(level, mob, StudioContent.skill(ResourceLocation.fromNamespaceAndPath(NS, id)), target);
	}

	private void finish(Minecraft mc, String error) {
		if (error != null) {
			Mineadd.LOG.error("[dunia] GAGAL: {}", error);
			Runtime.getRuntime().halt(1);
		}
		Mineadd.LOG.info("[dunia] SEMUA LANGKAH LULUS");
		mc.stop();
		wait = Integer.MAX_VALUE;
	}
}
