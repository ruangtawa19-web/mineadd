package com.mineadd.magic;

import com.mineadd.Mineadd;
import com.mineadd.item.BeginnerWandItem;
import com.mineadd.magic.fuse.Atom;
import com.mineadd.magic.fuse.Cast;
import com.mineadd.magic.fuse.Thing;
import com.mineadd.registry.ModParticles.Element;
import com.mineadd.registry.ModSounds;
import com.mineadd.showcase.Fx;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import com.mojang.serialization.Codec;

/** Serangan biasa tongkat: sihir dasar dari satu elemen. Tongkat Pemula memakai elemen pilihan pemain, tongkat elemen memakai elemennya sendiri. */
public final class BasicMagic {
	/** Dari client: ganti ke elemen dasar berikutnya. */
	public record Next() implements CustomPacketPayload {
		public static final Type<Next> TYPE = new Type<>(Mineadd.id("basic_next"));
		static final StreamCodec<RegistryFriendlyByteBuf, Next> CODEC = StreamCodec.unit(new Next());

		@Override
		public Type<Next> type() {
			return TYPE;
		}
	}

	/** Id elemennya. Yang tidak dikenal dianggap api. */
	private static final AttachmentType<String> CHOSEN = AttachmentRegistry.<String>builder().persistent(Codec.STRING).copyOnDeath()
			.syncWith(ByteBufCodecs.STRING_UTF8, AttachmentSyncPredicate.targetOnly()).buildAndRegister(Mineadd.id("elemen_dasar"));
	/** Lama efek penutupnya. Sengaja pendek: damage semua elemen sama, efeknya hanya pembeda. */
	private static final int LINGER = 40;

	private BasicMagic() {}

	public static void register() {
		PayloadTypeRegistry.serverboundPlay().register(Next.TYPE, Next.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Next.TYPE, (payload, context) -> next(context.player()));
	}

	/** Elemen pilihan pemain. Dipakai server dan client. */
	public static Atom chosen(Player player) {
		Atom atom = Atom.of(player.getAttachedOrElse(CHOSEN, Atom.FIRE.id()));
		return atom == null || !atom.spell ? Atom.FIRE : atom;
	}

	public static void choose(ServerPlayer player, Atom element) {
		player.setAttached(CHOSEN, element.id());
	}

	static void next(ServerPlayer player) {
		if (!player.isAlive() || player.isSpectator()) {
			return;
		}
		Atom to = Atom.ELEMENTS.get((Atom.ELEMENTS.indexOf(chosen(player)) + 1) % Atom.ELEMENTS.size());
		choose(player, to);
		player.sendOverlayMessage(Component.translatable("mineadd.basic.now", Thing.of(to).name()).withColor(to.color()));
		Fx.hit(player.level(), BeginnerWandItem.tip(player), Cast.look(to), 0.3);
		Fx.sound(player.level(), player.position(), ModSounds.cast(Cast.look(to)), 0.6f, 1.3f);
	}

	/** Elemen serangan biasa tongkat ini di tangan pemain itu. */
	public static Element of(Player player, ItemStack wand) {
		Wands.Wand own = Wands.of(wand);
		return own == null ? Cast.look(chosen(player)) : own.element();
	}

	/** Efek kecil dari pukulan penutup, supaya elemennya terasa. */
	public static void touch(ServerPlayer player, LivingEntity foe, Element element) {
		switch (element) {
			case FIRE -> foe.igniteForTicks(LINGER);
			case WATER, FROST -> foe.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, LINGER, 1), player);
			case STONE -> Spells.toss(foe, 0.3);
			case WIND, STORM -> {
				Vec3 away = foe.position().subtract(player.position());
				foe.knockback(0.6, -away.x, -away.z, foe.damageSources().generic(), 0);
			}
			case HOLY, SOUL, SHADOW, SPIRIT -> player.heal(1);
			case RAGE -> foe.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, LINGER, 0), player);
			default -> {}
		}
	}
}
