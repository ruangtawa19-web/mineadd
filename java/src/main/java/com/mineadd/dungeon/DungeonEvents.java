package com.mineadd.dungeon;

import com.mineadd.Mineadd;
import com.mineadd.cooking.Cooking;
import com.mineadd.magic.Later;
import com.mineadd.magic.Skills;
import com.mineadd.magic.Streak;
import com.mineadd.magic.Vitals;
import com.mineadd.net.HitPayload;
import com.mineadd.net.SkillPayload;
import com.mineadd.showcase.Showcase;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;

public final class DungeonEvents {
	/** Bijih yang boleh ditambang di dalam dungeon; blok lainnya di sana tidak bisa dihancurkan. */
	public static final TagKey<Block> MINEABLE = TagKey.create(Registries.BLOCK, Mineadd.id("dungeon_mineable"));

	private DungeonEvents() {}

	public static void register() {
		ServerTickEvents.END_LEVEL_TICK.register(Showcase::tick);
		ServerTickEvents.END_LEVEL_TICK.register(Later::tick);
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			Prologue.get(server).tick(server);
			Vitals.tickAll(server);
			Streak.tickAll(server);
		});
		ServerPlayNetworking.registerGlobalReceiver(SkillPayload.TYPE, (payload, context) ->
				Skills.use(context.player(), payload.skill(), new Vec3(payload.x(), 0, payload.z())));
		ServerLifecycleEvents.SERVER_STARTED.register(server -> Prologue.get(server).open(server));
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> Prologue.get(server).join(handler.player));
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			Showcase.clearAll();
			Later.clearAll();
			Streak.clearAll();
			Vitals.clearAll();
			com.mineadd.magic.fuse.CastBook.clearAll();
		});
		ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, base, taken, blocked) -> {
			if (source.getEntity() instanceof ServerPlayer player && player != entity && player.level().dimension() == Prologue.DIMENSION) {
				HitPayload.send(player, HitPayload.HIT);
			}
		});
		ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) ->
				!(entity instanceof ServerPlayer player) || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || !Vitals.of(player).isSafe());
		// Kalah dari bos tidak boleh menghilangkan barang di dimensi yang sulit didatangi lagi
		ServerLivingEntityEvents.ALLOW_DEATH.register((entity, source, amount) -> {
			if (!(entity instanceof ServerPlayer player) || player.level().dimension() != Prologue.DIMENSION
					|| source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
				return true;
			}
			Prologue.get(player.level().getServer()).fall(player);
			return false;
		});
		// Dinding dungeon tidak bisa dibongkar, supaya pintu harta tidak bisa dilewati.
		// Api unggun dan panci boleh, supaya pemain bisa berkemah lalu membawa pancinya lagi.
		PlayerBlockBreakEvents.BEFORE.register((level, player, pos, state, blockEntity) ->
				level.dimension() != Prologue.DIMENSION || player.isCreative() || state.is(BlockTags.CAMPFIRES) || state.is(Cooking.POT) || state.is(MINEABLE));
	}
}
