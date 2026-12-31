package com.mineadd.magic.fuse;

import com.mineadd.registry.Discovered;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;

/** Jurus mob yang pernah mengenai pemain. Hanya untuk dibaca: tidak masuk temuan dan tidak bisa digabung. */
public record Bestiary(EntityType<?> mob, String move) {
	public static final String KIND = "bestiary";

	static void met(LivingEntity hurt, Mob mob, String move) {
		if (hurt instanceof ServerPlayer player) {
			String id = BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType()) + "/" + move;
			if (Discovered.add(player, KIND, id)) {
				player.sendOverlayMessage(Component.translatable("mineadd.bestiary.new", byId(id).name()));
			}
		}
	}

	/** Seperti "minecraft:zombie/fire+earth/damage". @return null kalau mob atau jurusnya tidak dikenal versi ini */
	public static Bestiary byId(String id) {
		int cut = id.indexOf('/');
		Identifier mob = cut < 0 ? null : Identifier.tryParse(id.substring(0, cut));
		if (mob == null || !BuiltInRegistries.ENTITY_TYPE.containsKey(mob)) {
			return null;
		}
		Bestiary entry = new Bestiary(BuiltInRegistries.ENTITY_TYPE.getValue(mob), id.substring(cut + 1));
		return entry.cast() == null && !entry.own() ? null : entry;
	}

	/** Jurus yang hanya dipunyai mob. */
	public boolean own() {
		return MobMagic.Own.byId(move) != null;
	}

	/** @return null untuk jurus khusus mob */
	public Cast cast() {
		return Cast.byId(move);
	}

	public Component name() {
		return own() ? Component.translatable("mineadd.bestiary." + move) : cast().name();
	}

	public Component description() {
		return own() ? Component.translatable("mineadd.bestiary." + move + ".tip") : cast().kind().description();
	}
}
