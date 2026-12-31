package com.mineadd.level;

import com.mineadd.Mineadd;
import com.mineadd.magic.fuse.MobMagic;
import com.mineadd.entity.CompanionEntity;
import com.mineadd.entity.boss.HydraPart;
import com.mineadd.net.BannerPayload;
import com.mineadd.net.LevelPayload;
import com.mineadd.registry.ModSounds;
import com.mineadd.showcase.Fx;
import net.minecraft.commands.arguments.IntegerArgument;
import com.mojang.serialization.Codec;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.commands.Commands;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.commands.CommandPermissionLevels;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;

/** Level pemain Mineadd, terpisah dari XP Minecraft yang dipakai enchant. Tersimpan bersama pemain dan tetap ada sesudah mati. */
public final class Levels {
	public static final Identifier SPEED = Mineadd.id("level_speed"), HEALTH = Mineadd.id("level_health");
	/** Lahir sendiri di dunia atau dari dinding dungeon. Spawner, telur, perintah, dan yang dipanggil mob lain tidak termasuk. */
	private static final Set<EntitySpawnReason> WILD = Set.of(EntitySpawnReason.NATURAL, EntitySpawnReason.CHUNK_GENERATION, EntitySpawnReason.STRUCTURE,
			EntitySpawnReason.PATROL, EntitySpawnReason.EVENT, EntitySpawnReason.TRIGGERED, EntitySpawnReason.JOCKEY);

	private static final AttachmentType<Growth> SAVED = AttachmentRegistry.<Growth>builder().persistent(Growth.CODEC).copyOnDeath().buildAndRegister(Mineadd.id("level"));
	/** Tidak ada = tidak lewat jalur lahir yang biasa, misalnya pecahan slime dan pengikut bos. */
	private static final AttachmentType<Boolean> BORN_WILD = AttachmentRegistry.<Boolean>builder().persistent(Codec.BOOL).buildAndRegister(Mineadd.id("born_wild"));
	private static final AttachmentType<Toll> TOLL = AttachmentRegistry.create(Mineadd.id("toll"));

	/** Siapa yang menghabiskan nyawa satu monster. */
	private static final class Toll {
		final Map<UUID, Float> players = new HashMap<>();
		float friends, total;
		/** Sudah dibagi. Pukulan terakhir ke raja Hydra tercatat sesudah Hydra-nya mati. */
		boolean paid;
	}

	private Levels() {}

	public static void register() {
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
			apply(handler.player);
			send(handler.player, 0, LevelPayload.NONE);
		});
		// Fabric memindahkan data pemain di event yang sama, jadi ini harus sesudahnya
		ServerPlayerEvents.AFTER_RESPAWN.addPhaseOrdering(Event.DEFAULT_PHASE, SPEED);
		ServerPlayerEvents.AFTER_RESPAWN.register(SPEED, (old, player, alive) -> {
			apply(player);
			if (!alive) {
				player.setHealth(player.getMaxHealth());
			}
			send(player, 0, LevelPayload.NONE);
		});
		CommandRegistrationCallback.EVENT.register((dispatcher, access, environment) -> dispatcher.register(Commands.literal("level")
				.executes(c -> {
					ServerPlayer player = c.getSource().getPlayerOrException();
					Growth g = of(player);
					c.getSource().sendSuccess(() -> Component.translatable("mineadd.level.info", g.level(), g.xp(), need(g), stats(g.level())), false);
					return g.level();
				})
				.then(Commands.literal("atur").requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS)).then(Commands.argument("level", IntegerArgument.integer(1, LevelRules.MAX))
						.executes(c -> {
							ServerPlayer player = c.getSource().getPlayerOrException();
							set(player, of(player).at(IntegerArgument.getInteger(c, "level")), 0, LevelPayload.NONE);
							return 1;
						})))));
	}

	public static Growth of(Player player) {
		return player.getAttachedOrElse(SAVED, Growth.NEW);
	}

	/** Damage yang dibawa pemain dikali menurut levelnya; ke pemain lain dan pendamping tidak. */
	public static float boost(LivingEntity victim, DamageSource source, float amount) {
		return source.getEntity() instanceof ServerPlayer player && !(victim instanceof Player) && !(victim instanceof CompanionEntity)
				? amount * LevelRules.damage(of(player).level()) : amount;
	}

	public static void born(Mob mob, ServerLevel level, EntitySpawnReason reason) {
		boolean wild = WILD.contains(reason);
		mob.setAttached(BORN_WILD, wild);
		if (wild) {
			MobMagic.born(mob, level);
		}
	}

	/** Nyawa yang baru saja hilang. Kalau ini yang terakhir, XP langsung dibagi. */
	public static void wounded(LivingEntity victim, DamageSource source, float lost) {
		// Nyawa Hydra ada di bagian tubuhnya
		LivingEntity mob = victim instanceof HydraPart part && part.owner() != null ? part.owner() : victim;
		if (!(mob instanceof Enemy)) {
			return;
		}
		if (lost > 0) {
			Toll toll = mob.getAttachedOrCreate(TOLL, Toll::new);
			Entity by = source.getEntity();
			// Terbakar, membeku, dan racun tidak membawa nama, jadi dihitung milik yang terakhir memukulnya
			if (by == null && (source.is(DamageTypes.ON_FIRE) || source.is(DamageTypes.FREEZE) || source.is(DamageTypes.MAGIC) || source.is(DamageTypes.WITHER))) {
				by = mob.getKillCredit();
			}
			toll.total += lost;
			if (by instanceof ServerPlayer player) {
				toll.players.merge(player.getUUID(), lost, Float::sum);
			} else if (by instanceof CompanionEntity) {
				toll.friends += lost;
			}
		}
		if (mob.isDeadOrDying()) {
			Toll toll = mob.getAttached(TOLL);
			if (toll != null && !toll.paid) {
				toll.paid = true;
				slain(mob, toll);
			}
		}
	}

	/** Lahir sendiri di dunia. Bos ditaruh langsung oleh dungeon atau dirakit pemain, jadi cukup bukan dari telur, spawner, atau perintah. */
	private static boolean wild(LivingEntity mob) {
		Boolean wild = mob.getAttached(BORN_WILD);
		return isBoss(mob) ? wild != Boolean.FALSE : wild == Boolean.TRUE;
	}

	public static boolean isBoss(LivingEntity mob) {
		return LevelRules.isBoss(mob.getType(), mob);
	}

	/** Setara level berapa monster ini, dari mana pun asalnya. */
	public static int strength(LivingEntity mob) {
		return LevelRules.rank(mob);
	}

	/** Setara level berapa monster ini, 0 = tidak bernilai sebagai lawan. */
	public static int prey(LivingEntity mob) {
		return mob instanceof Enemy && wild(mob) ? LevelRules.rank(mob) : 0;
	}

	/** Seberapa segar tempat berburu ini untuk pemain itu: 1 = penuh, 0 = jenuh. Bos tidak terpengaruh. */
	public static double freshness(ServerPlayer player, LivingEntity mob) {
		return isBoss(mob) ? 1 : LevelRules.freshness(of(player).tired(place(mob), player.level().getServer().overworld().getGameTime()));
	}

	private static String place(LivingEntity mob) {
		return mob.level().dimension().identifier() + " " + (mob.getBlockX() >> 6) + " " + (mob.getBlockZ() >> 6);
	}

	private static void slain(LivingEntity mob, Toll toll) {
		boolean boss = isBoss(mob);
		if (!wild(mob)) {
			return;
		}
		// Yang sudah sekarat karena jatuh atau lava hanya bernilai sebesar sisa nyawanya
		float total = boss ? toll.total : Math.max(toll.total, mob.getMaxHealth());
		toll.players.forEach((id, own) -> {
			if (mob.level().getServer().getPlayerList().getPlayer(id) instanceof ServerPlayer player && !player.getAbilities().instabuild && !player.isSpectator()) {
				reward(player, mob, boss, Math.min(1, (own + toll.friends / 2) / total));
			}
		});
	}

	private static void reward(ServerPlayer player, LivingEntity mob, boolean boss, float share) {
		Growth g = of(player);
		if (g.level() >= LevelRules.MAX) {
			return;
		}
		int rank = LevelRules.rank(mob);
		if (boss) {
			String id = BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType()).toString();
			gain(player, g.beat(id), LevelRules.boss(g.level(), rank, share, g.bosses().contains(id)), LevelPayload.WEAK);
			return;
		}
		String place = place(mob);
		long now = player.level().getServer().overworld().getGameTime();
		int amount = LevelRules.mob(g.level(), rank, share, g.tired(place, now));
		gain(player, g.hunted(place, now), amount, LevelRules.gap(g.level(), rank) <= 0 ? LevelPayload.WEAK : LevelPayload.DRAINED);
	}

	/** Pemain berdiri di lantai ini, dihitung dari 0. Hanya yang pertama kali yang bernilai. */
	public static void reached(ServerPlayer player, int floor) {
		Growth g = of(player);
		if (floor > g.deepest() && !player.getAbilities().instabuild && !player.isSpectator()) {
			gain(player, g.reached(floor), g.level() >= LevelRules.MAX ? 0 : LevelRules.floor(g.level(), floor), LevelPayload.NONE);
		}
	}

	/** why = alasan yang ditampilkan kalau tidak dapat apa-apa. */
	private static void gain(ServerPlayer player, Growth next, int amount, int why) {
		set(player, next.gain(amount), amount, amount > 0 ? LevelPayload.NONE : why);
	}

	private static void set(ServerPlayer player, Growth next, int amount, int why) {
		int before = of(player).level();
		player.setAttached(SAVED, next);
		if (next.level() != before) {
			float hearts = player.getMaxHealth();
			apply(player);
			player.heal(Math.max(0, player.getMaxHealth() - hearts));
		}
		boolean up = next.level() > before;
		send(player, amount, up ? LevelPayload.UP : why);
		if (up) {
			Fx.sound(player.level(), player.position(), ModSounds.READY, 1, 0.8f);
			// Judul besar menutupi layar, jadi hanya untuk kelipatan sepuluh
			if (next.level() / 10 > before / 10 && ServerPlayNetworking.canSend(player, BannerPayload.TYPE)) {
				ServerPlayNetworking.send(player, new BannerPayload(Component.translatable("mineadd.level.title", next.level()), stats(next.level()), 0xF7DC84));
			}
		}
	}

	private static int need(Growth g) {
		return g.level() >= LevelRules.MAX ? 0 : LevelRules.need(g.level());
	}

	private static Component stats(int level) {
		return Component.translatable("mineadd.level.stats", Math.round((LevelRules.damage(level) - 1) * 100), LevelRules.health(level) / 2, Math.round(LevelRules.speed(level) * 100));
	}

	private static void send(ServerPlayer player, int amount, int why) {
		if (ServerPlayNetworking.canSend(player, LevelPayload.TYPE)) {
			Growth g = of(player);
			ServerPlayNetworking.send(player, new LevelPayload(g.level(), g.xp(), need(g), amount, why));
		}
	}

	/** Ikut tersimpan bersama pemain: kalau tidak, nyawa di atas 20 terpotong tiap kali world dibuka. */
	private static void apply(ServerPlayer player) {
		int level = of(player).level();
		modify(player, Attributes.MAX_HEALTH, HEALTH, LevelRules.health(level), AttributeModifier.Operation.ADD_VALUE);
		modify(player, Attributes.MOVEMENT_SPEED, SPEED, LevelRules.speed(level), AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
	}

	private static void modify(ServerPlayer player, Holder<Attribute> attribute, Identifier id, double amount, AttributeModifier.Operation how) {
		AttributeInstance value = player.getAttribute(attribute);
		value.removeModifier(id);
		if (amount > 0) {
			value.addPermanentModifier(new AttributeModifier(id, amount, how));
		}
	}
}
