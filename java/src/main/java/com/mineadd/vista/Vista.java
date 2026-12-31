package com.mineadd.vista;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.Registry;
import com.mineadd.Mineadd;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.commands.CommandPermissionLevels;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Dunia desa dan kerajaan, di dimensinya sendiri. Untuk alur prolog: {@link #build}, {@link #isReady}, {@link #arrival},
 * {@link #companions}, dan {@link #exit} untuk desa awal, lalu {@link Ending#play} untuk penutupnya.
 */
public final class Vista {
	public static final ResourceKey<Level> DIMENSION = ResourceKey.create(Registries.DIMENSION, Mineadd.id("horizon"));
	/** Dilepas sendiri kalau tidak diperbarui selama 30 detik. */
	private static final TicketType TICKET = Registry.register(BuiltInRegistries.TICKET_TYPE, Mineadd.id("horizon"),
			new TicketType(600, TicketType.FLAG_LOADING | TicketType.FLAG_SIMULATION | TicketType.FLAG_KEEP_DIMENSION_ACTIVE));
	private static final int HAMLET_CHUNKS = 4;

	/** Tempat berdiri dan arah hadapnya. */
	public record Spot(Vec3 pos, float yaw) {}

	private Vista() {}

	public static void register() {
		VistaGenerator.register();
		Ending.register();
		PlayerBlockBreakEvents.BEFORE.register((level, player, pos, state, blockEntity) -> mayChange(level, player));
		AttackBlockCallback.EVENT.register((player, level, hand, pos, direction) -> mayChange(level, player) ? InteractionResult.PASS : InteractionResult.FAIL);
		UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
			BlockState state = level.getBlockState(hit.getBlockPos());
			boolean opens = state.getBlock() instanceof DoorBlock || state.hasBlockEntity();
			return mayChange(level, player) || opens && !player.isSecondaryUseActive() || !(player.getItemInHand(hand).getItem() instanceof BlockItem) ? InteractionResult.PASS : InteractionResult.FAIL;
		});
		UseItemCallback.EVENT.register((player, level, hand) -> mayChange(level, player) || !(player.getItemInHand(hand).getItem() instanceof BucketItem)
				? InteractionResult.PASS : InteractionResult.FAIL);
		// Untuk mencoba tanpa memainkan prolog
		CommandRegistrationCallback.EVENT.register((dispatcher, access, environment) -> dispatcher.register(Commands.literal("desa")
				.requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
				.then(Commands.literal("awal").executes(c -> visit(c, arrival())))
				.then(Commands.literal("pertama").executes(c -> visit(c, ground(Relief.VILLAGE.getX() - 50, Relief.VILLAGE.getZ(), -90))))
				.then(Commands.literal("kerajaan").executes(c -> visit(c, ground(-215, 0, -90))))
				.then(Commands.literal("penutup").executes(c -> Ending.play(c.getSource().getServer(), List.of(c.getSource().getPlayerOrException()), () -> {}) ? 1 : 0))
				.then(Commands.literal("keluar").executes(c -> Ending.leave(c.getSource().getPlayerOrException()) ? 1 : 0))));
	}

	public static boolean isInside(Level level) {
		return level.dimension() == DIMENSION;
	}

	public static ServerLevel level(MinecraftServer server) {
		return server.getLevel(DIMENSION);
	}

	private static boolean mayChange(Level level, Player player) {
		return !isInside(level) || player.isCreative();
	}

	private static int visit(CommandContext<CommandSourceStack> context, Spot spot) throws CommandSyntaxException {
		ServerPlayer player = context.getSource().getPlayerOrException();
		ServerLevel level = level(player.level().getServer());
		if (level == null) {
			return 0;
		}
		Ending.remember(player);
		player.teleportTo(level, spot.pos.x, spot.pos.y, spot.pos.z, java.util.Set.of(), spot.yaw, 0, true);
		return 1;
	}

	/** Mulai membentuk desa awal di latar belakang. Panggil lagi, atau tanya {@link #isReady}, supaya tetap dimuat sampai pemain tiba. */
	public static void build(ServerLevel level) {
		hold(level, Relief.HAMLET, HAMLET_CHUNKS);
	}

	/** Seluruh desa awal sudah terbentuk. */
	public static boolean isReady(ServerLevel level) {
		build(level);
		return isLoaded(level, Relief.HAMLET, HAMLET_CHUNKS);
	}

	static void hold(ServerLevel level, BlockPos at, int chunks) {
		ChunkPos c = ChunkPos.containing(at);
		level.getChunkSource().addTicketWithRadius(TICKET, c, chunks);
	}

	static boolean isLoaded(ServerLevel level, BlockPos at, int chunks) {
		return ChunkPos.rangeClosed(ChunkPos.containing(at), chunks - 1).allMatch(c -> level.getChunkSource().getChunkNow(c.x(), c.z()) != null);
	}

	/** Titik muncul pemain di desa awal: di sisi barat api unggun, menghadap ke arah teman-temannya dan pintu keluar. */
	public static Spot arrival() {
		return ground(Relief.HAMLET.getX() - 7, Relief.HAMLET.getZ(), -90);
	}

	/** Sepuluh titik pendamping, setengah lingkaran di seberang api unggun, menghadap pemain. */
	public static List<Spot> companions() {
		List<Spot> spots = new ArrayList<>();
		for (int i = 0; i < 10; i++) {
			// Dua baris berselang, supaya semua wajah terlihat
			double a = Math.toRadians(-72 + i * 16), far = i % 2 == 0 ? 5 : 7.6;
			Vec3 pos = new Vec3(Relief.HAMLET.getX() + 0.5 + Math.cos(a) * far, Relief.HAMLET.getY() + 1, Relief.HAMLET.getZ() + 0.5 + Math.sin(a) * far);
			Vec3 to = arrival().pos.subtract(pos);
			spots.add(new Spot(pos, (float) Math.toDegrees(Math.atan2(-to.x, to.z))));
		}
		return List.copyOf(spots);
	}

	/** Tengah gapura timur desa awal, tempat rombongan berangkat ke dungeon. Lebar jalannya sekitar 5 blok. */
	public static Spot exit() {
		return ground(Relief.HAMLET.getX() + 57, Relief.HAMLET.getZ(), -90);
	}

	private static Spot ground(int x, int z, float yaw) {
		return new Spot(new Vec3(x + 0.5, Relief.height(x, z) + 1, z + 0.5), yaw);
	}

	static Stream<BlockPos> along(List<Vec3> path, double step) {
		List<BlockPos> out = new ArrayList<>();
		Vec3 last = null;
		for (Vec3 p : path) {
			if (last == null || last.distanceTo(p) >= step) {
				out.add(BlockPos.containing(p));
				last = p;
			}
		}
		return out.stream();
	}
}
