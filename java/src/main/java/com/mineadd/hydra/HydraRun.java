package com.mineadd.hydra;

import com.mineadd.dungeon.DungeonEvents;
import com.mineadd.dungeon.Prologue;
import com.mineadd.level.Levels;
import com.mineadd.magic.Vitals;
import com.mineadd.Balance;
import com.mineadd.net.BannerPayload;
import com.mineadd.registry.ModBlocks;
import com.mineadd.registry.ModEffects;
import com.mineadd.registry.ModParticles;
import com.mineadd.showcase.Fx;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.commands.Commands;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;

/** Perjalanan pemain di dungeon Hydra: masuk, terjun ke lantai berikutnya, bangkit, dan kemajuan tiap pemain. Disimpan bersama world. */
public final class HydraRun extends SavedData {
	/** Sedalam ini di lubang turun, pemain pindah ke lantai berikutnya. */
	private static final int DROP = 14;
	/** Sejauh ini dari lubang turun, lantai berikutnya mulai dibentuk. */
	private static final int PREPARE = 70;

	private static final String GUARDS = "guards", LAIR = "lair", MAPS = "maps";

	/** Tenang sebentar sesudah tiba di lantai baru. */
	private static final int FIRST_BIRTH = 160;

	private static final class Visit {
		ResourceKey<Level> level = Level.OVERWORLD;
		Vec3 pos = Vec3.ZERO;
		/** Lantai mulai terdalam yang sudah dicapai. */
		int checkpoint;
		/** Lantai yang judulnya terakhir ditampilkan. Tidak disimpan. */
		int shown = -1;
		/** Tick sampai dinding berikutnya retak. Tidak disimpan. */
		int birth;
	}

	private final Map<UUID, Visit> visits = new HashMap<>();
	final HydraBirths births = new HydraBirths();
	final HydraHazards hazards = new HydraHazards();
	final HydraGuards guards = new HydraGuards(this::setDirty);
	final HydraMaps maps = new HydraMaps(this::setDirty);
	final HydraGates gates = new HydraGates();
	final HydraLair lair = new HydraLair(this::setDirty);

	public static HydraRun get(MinecraftServer server) {
		return server.overworld().getDataStorage().computeIfAbsent(new Factory<>(HydraRun::new, HydraRun::load, null), "mineadd_hydra");
	}

	public static void register() {
		HydraGenerator.register();
		HydraGate.register();
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			ServerLevel level = server.getLevel(HydraFloors.DIMENSION);
			if (level != null) {
				get(server).births.tick(level);
				get(server).hazards.tick(level);
				get(server).guards.tick(level);
				get(server).lair.tick(level);
				get(server).gates.tick(level);
				get(server).maps.tick(level);
				List.copyOf(level.players()).forEach(p -> get(server).tick(level, p));
			}
		});
		ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
			ServerLevel level = server.getLevel(HydraFloors.DIMENSION);
			if (level != null) {
				get(server).births.healAll(level);
				get(server).hazards.healAll(level);
			}
		});
		// Tumbang di sini mengembalikan pemain ke awal lantai, bukan menghilangkan barangnya
		ServerLivingEntityEvents.ALLOW_DEATH.register((entity, source, amount) -> {
			if (!(entity instanceof ServerPlayer player) || !isInside(player.level()) || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
				return true;
			}
			get(player.level().getServer()).fall(player);
			return false;
		});
		PlayerBlockBreakEvents.BEFORE.register((level, player, pos, state, blockEntity) -> mayBreak(level, player, state));
		// Ditolak sebelum mulai menambang, jadi bloknya tidak retak lalu muncul lagi
		AttackBlockCallback.EVENT.register((player, level, hand, pos, direction) -> mayBreak(level, player, level.getBlockState(pos)) ? InteractionResult.PASS : InteractionResult.FAIL);
		// Untuk mencoba tanpa mencari gerbangnya
		CommandRegistrationCallback.EVENT.register((dispatcher, access, environment) -> dispatcher.register(Commands.literal("jurang")
				.requires(s -> s.permissions().hasPermission(net.minecraft.server.permissions.Permissions.COMMANDS_GAMEMASTER))
				.executes(c -> get(c.getSource().getServer()).enter(c.getSource().getPlayerOrException(), -1))
				.then(Commands.literal("keluar").executes(c -> get(c.getSource().getServer()).leave(c.getSource().getPlayerOrException())))
				.then(Commands.argument("lantai", IntegerArgumentType.integer(1, HydraFloors.COUNT))
						.executes(c -> get(c.getSource().getServer()).enter(c.getSource().getPlayerOrException(), IntegerArgumentType.getInteger(c, "lantai") - 1)))));
	}

	public static boolean isInside(Level level) {
		return level.dimension() == HydraFloors.DIMENSION;
	}

	private static boolean mayBreak(Level level, Player player, BlockState state) {
		return !isInside(level) || player.isCreative() || state.is(DungeonEvents.MINEABLE);
	}

	/** @param floor -1 = lanjut dari lantai mulai terdalam yang sudah dicapai */
	int enter(ServerPlayer player, int floor) {
		ServerLevel level = player.level().getServer().getLevel(HydraFloors.DIMENSION);
		if (level == null) {
			player.sendSystemMessage(Component.translatable("mineadd.error.no_dimension"));
			return 0;
		}
		Visit v = visits.computeIfAbsent(player.getUUID(), id -> new Visit());
		// Dari dalam dungeon lain jalan pulangnya bukan ke sana, karena dungeon itu bisa sudah ditutup
		if (!isInside(player.level()) && player.level().dimension() != Prologue.DIMENSION) {
			v.level = player.level().dimension();
			v.pos = player.position();
			setDirty();
		}
		arrive(level, player, floor < 0 ? v.checkpoint : floor);
		return 1;
	}

	/** Masuk lewat lubang gerbang. Pulangnya ke tanah di samping gerbang, bukan kembali ke dalam lubangnya. */
	public void enterGate(ServerPlayer player, BlockPos portal) {
		ServerLevel from = player.level();
		enter(player, -1);
		if (!isInside(player.level())) {
			return;
		}
		Visit v = visits.get(player.getUUID());
		int reach = (int) HydraGate.HOLE * 2;
		List<BlockPos> hole = BlockPos.betweenClosedStream(portal.offset(-reach, 0, -reach), portal.offset(reach, 0, reach)).filter(p -> from.getBlockState(p).is(ModBlocks.HYDRA_PORTAL)).map(BlockPos::immutable).toList();
		// Di antara dua cakar, bukan di atasnya
		BlockPos side = new BlockPos((int) hole.stream().mapToInt(BlockPos::getX).average().orElse(portal.getX()) + 12, portal.getY(), (int) hole.stream().mapToInt(BlockPos::getZ).average().orElse(portal.getZ()) + 6);
		v.pos = Vec3.atBottomCenterOf(from.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, side));
	}

	public int leave(ServerPlayer player) {
		if (!isInside(player.level())) {
			return 0;
		}
		Visit v = visits.computeIfAbsent(player.getUUID(), id -> new Visit());
		ServerLevel back = player.level().getServer().getLevel(v.level);
		Vec3 at = v.pos;
		if (back == null || at.equals(Vec3.ZERO)) {
			back = player.level().getServer().overworld();
			at = Vec3.atBottomCenterOf(back.getSharedSpawnPos());
		}
		v.shown = -1;
		player.resetFallDistance();
		player.teleportTo(back, at.x, at.y, at.z, java.util.Set.of(), player.getYRot(), 0, true);
		return 1;
	}

	private void tick(ServerLevel level, ServerPlayer player) {
		int floor = HydraFloors.floorAt(player.getBlockX());
		if (floor < 0) {
			return;
		}
		Visit v = visits.computeIfAbsent(player.getUUID(), id -> new Visit());
		if (v.shown != floor) {
			v.shown = floor;
			v.birth = FIRST_BIRTH;
			hazards.reset(player);
			if (HydraFloors.isCheckpoint(floor) && floor > v.checkpoint) {
				v.checkpoint = floor;
				setDirty();
			}
			announce(player, floor);
			Levels.reached(player, floor);
		}
		// Lantai aman dan sarang tidak melahirkan monster dan tidak berbahaya
		if (!HydraFloors.isSafe(floor) && floor != HydraFloors.LAIR && !guards.isFighting(level, player, floor)) {
			hazards.threaten(level, player, floor);
			if (--v.birth <= 0) {
				v.birth = Balance.hydraInterval(floor);
				births.hunt(level, player, floor);
			}
		}
		if (level.getGameTime() % 10 == 0 && HydraFloors.shape(level, floor).isSea(player.getBlockX() - HydraFloors.centerX(floor), player.getBlockY(), player.getBlockZ())) {
			if (!player.hasEffect(ModEffects.SEA_BREATH)) {
				player.sendOverlayMessage(Component.translatable("mineadd.hydra.sea").withStyle(ChatFormatting.AQUA));
			}
			player.addEffect(new MobEffectInstance(ModEffects.SEA_BREATH, 60, 0, true, false, true));
		}
		BlockPos exit = HydraFloors.shape(level, floor).exit;
		if (exit == null) {
			return;
		}
		double far = Math.hypot(player.getX() - HydraFloors.centerX(floor) - exit.getX(), player.getZ() - exit.getZ());
		if (far < PREPARE && level.getGameTime() % 20 == 0) {
			BlockPos next = HydraFloors.world(floor + 1, HydraFloors.shape(level, floor + 1).start);
			level.getChunkSource().addRegionTicket(TicketType.PORTAL, ChunkPos.containing(next), 4, next); // lepas sendiri sesudah 15 detik
		}
		if (far < HydraShape.HOLE + 2 && player.getY() < exit.getY() - DROP) {
			arrive(level, player, floor + 1);
		}
	}

	private void arrive(ServerLevel level, ServerPlayer player, int floor) {
		land(level, player, floor, HydraGenerator.arrival(HydraFloors.shape(level, floor)));
	}

	private void land(ServerLevel level, ServerPlayer player, int floor, BlockPos local) {
		Vec3 at = Vec3.atBottomCenterOf(HydraFloors.world(floor, local));
		player.stopRiding();
		player.setDeltaMovement(Vec3.ZERO);
		player.resetFallDistance();
		player.teleportTo(level, at.x, at.y, at.z, java.util.Set.of(), -90, 0, true);
		Fx.sound(level, at, SoundEvents.DEEPSLATE.breakSound().orElseThrow().value(), 1.5f, 0.6f);
		Fx.debris(level, at.add(0, 0.3, 0), 30, 0.8);
	}

	private static void announce(ServerPlayer player, int floor) {
		HydraZone zone = HydraFloors.zone(floor);
		Component name = Component.translatable(floor == HydraFloors.LAIR ? "mineadd.hydra.lair" : zone.key());
		if (HydraFloors.isSafe(floor)) {
			name = Component.empty().append(name).append(" · ").append(Component.translatable("mineadd.hydra.safe"));
		}
		ServerPlayNetworking.send(player, new BannerPayload(Component.translatable("mineadd.floor.title", floor + 1), name, zone.color));
		if (HydraFloors.isCheckpoint(floor)) {
			player.sendOverlayMessage(Component.translatable("mineadd.hydra.start"));
		}
	}

	private void fall(ServerPlayer player) {
		ServerLevel level = player.level();
		Fx.burst(level, player.position().add(0, 1, 0), ModParticles.WISP, 24, 0.4, 0.08);
		player.setHealth(player.getMaxHealth());
		player.clearFire();
		player.removeAllEffects();
		Vitals.of(player).protect(Balance.FALL_SAFE);
		int floor = Math.max(0, HydraFloors.floorAt(player.getBlockX()));
		if (guards.isFighting(level, player, floor)) {
			land(level, player, floor, HydraGuards.mouth(HydraFloors.shape(level, floor)));
		} else if (lair.isFighting(player)) {
			land(level, player, floor, HydraLair.mouth(HydraFloors.shape(level, floor)));
		} else {
			arrive(level, player, floor);
		}
		ServerPlayNetworking.send(player, new BannerPayload(Component.translatable("mineadd.title.fallen"), Component.translatable("mineadd.title.fallen.floor"), 0xF4715C));
	}

	@Override
	public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
		tag.put(GUARDS, guards.save());
		tag.putLong(LAIR, lair.returns);
		tag.put(MAPS, maps.save());
		visits.forEach((id, v) -> {
			CompoundTag t = new CompoundTag();
			t.putString("level", v.level.identifier().toString());
			t.putDouble("x", v.pos.x);
			t.putDouble("y", v.pos.y);
			t.putDouble("z", v.pos.z);
			t.putInt("checkpoint", v.checkpoint);
			tag.put(id.toString(), t);
		});
		return tag;
	}

	static HydraRun load(CompoundTag tag, HolderLookup.Provider registries) {
		HydraRun run = new HydraRun();
		run.guards.load(tag.getCompoundOrEmpty(GUARDS));
		run.lair.returns = tag.getLongOr(LAIR, 0);
		run.maps.load(tag.getCompoundOrEmpty(MAPS));
		for (String id : tag.keySet()) {
			if (id.equals(GUARDS) || id.equals(LAIR) || id.equals(MAPS)) {
				continue;
			}
			CompoundTag t = tag.getCompoundOrEmpty(id);
			Visit v = new Visit();
			v.level = ResourceKey.create(Registries.DIMENSION, Identifier.parse(t.getStringOr("level", "")));
			v.pos = new Vec3(t.getDoubleOr("x", 0), t.getDoubleOr("y", 0), t.getDoubleOr("z", 0));
			v.checkpoint = Math.clamp(t.getIntOr("checkpoint", 0), 0, HydraFloors.LAIR);
			run.visits.put(UUID.fromString(id), v);
		}
		return run;
	}
}
