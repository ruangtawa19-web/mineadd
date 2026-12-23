package com.mineadd.test;

import com.mineadd.client.cutscene.CutsceneCamera;
import com.mineadd.client.cutscene.ShoulderCamera;
import com.mineadd.dungeon.Prologue;
import com.mineadd.entity.ArcaneFxEntity;
import com.mineadd.entity.ArcaneFxEntity.Kind;
import com.mineadd.net.CutscenePayload;
import com.mineadd.registry.ModItems;
import com.mineadd.showcase.Fx;
import java.util.List;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Foto pilihan kamera menyerang: tiap senjata dari empat sudut. Hanya jalan dengan MINEADD_KATALOG=1. */
final class CameraCatalog {
	private enum Weapon {
		SIHIR(true), PANAH(true), PEDANG(false), TOMBAK(false), PISAU(false), PALU(false);

		final boolean ranged;

		Weapon(boolean ranged) {
			this.ranged = ranged;
		}

		Item item() {
			return switch (this) {
				case SIHIR -> ModItems.WAND_BEGINNER;
				case PANAH -> Items.BOW;
				case PEDANG -> Items.DIAMOND_SWORD;
				case TOMBAK -> Items.TRIDENT;
				case PISAU -> Items.IRON_SWORD;
				case PALU -> Items.MACE;
			};
		}
	}

	private static final Vec3 START = new Vec3(9.5, 64, 0.5), FRONT = new Vec3(1, 0, 0), RIGHT = new Vec3(0, 0, 1);
	private static int index, age = -1;

	private CameraCatalog() {}

	static boolean done(Minecraft mc) {
		Weapon[] all = Weapon.values();
		if (index >= all.length * 4) {
			CutsceneCamera.stop();
			mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
			return true;
		}
		Weapon w = all[index / 4];
		char view = (char) ('A' + index % 4);
		double range = w.ranged ? 9 : w == Weapon.TOMBAK ? 3.6 : 2.7;
		age++;
		if (age == 0) {
			CutsceneCamera.stop();
			mc.options.setCameraType(view == 'B' ? CameraType.FIRST_PERSON : CameraType.THIRD_PERSON_BACK);
			ServerPlayer p = mc.getSingleplayerServer().getPlayerList().getPlayers().getFirst();
			mc.getSingleplayerServer().execute(() -> setup(p, w, range));
		}
		int attack = 16;
		if (age == 6 && w == Weapon.PANAH) {
			mc.options.keyUse.setDown(true);
		}
		mc.getToasts().clear();
		if (age == attack - 1 && w != Weapon.PANAH) {
			mc.player.swing(InteractionHand.MAIN_HAND);
		}
		if (age == attack) {
			if (view >= 'C') {
				mc.execute(() -> CutsceneCamera.play(still(w, view, range)));
			}
			ServerPlayer p = mc.getSingleplayerServer().getPlayerList().getPlayers().getFirst();
			mc.getSingleplayerServer().execute(() -> effects(p.serverLevel(), w, range));
			ShoulderCamera.punch(false);
		}
		if (age == attack + 3) {
			Screenshot.grab(mc.gameDirectory, "katalog-" + w.name().toLowerCase() + "-" + view + ".png", mc.getMainRenderTarget(), m -> {});
		}
		if (age == attack + 5) {
			mc.options.keyUse.setDown(false);
			age = -1;
			index++;
		}
		return false;
	}

	private static void setup(ServerPlayer p, Weapon w, double range) {
		ServerLevel level = p.serverLevel();
		level.getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(60)).forEach(net.minecraft.world.entity.Entity::discard);
		level.getEntitiesOfClass(Arrow.class, p.getBoundingBox().inflate(60)).forEach(net.minecraft.world.entity.Entity::discard);
		level.getEntitiesOfClass(ArcaneFxEntity.class, p.getBoundingBox().inflate(60)).forEach(net.minecraft.world.entity.Entity::discard);
		p.getInventory().clearContent();
		p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(w.item()));
		p.getInventory().add(new ItemStack(Items.ARROW, 64));
		p.teleportTo(level, START.x, START.y, START.z, -90, w.ranged ? 0 : 4);
		Mob target = EntityType.HUSK.create(level);
		Vec3 at = START.add(FRONT.scale(range));
		target.moveTo(at.x, at.y, at.z, 90, 0);
		target.setYBodyRot(90);
		target.setYHeadRot(90);
		target.setNoAi(true);
		level.addFreshEntity(target);
	}

	private static void effects(ServerLevel level, Weapon w, double range) {
		Vec3 hand = START.add(0, 1.4, 0).add(RIGHT.scale(0.35)), target = START.add(FRONT.scale(range)).add(0, 1.1, 0);
		switch (w) {
			case SIHIR -> {
				ArcaneFxEntity.spawn(level, Kind.CIRCLE, START.add(0, 0.05, 0), 1.6f, 20);
				Fx.line(level, hand.add(FRONT), target);
				Fx.arcane(level, target, 40, 0.4, 0.2);
				ArcaneFxEntity.spawn(level, Kind.BLAST, target.add(0, -0.6, 0), 1.6f, 14);
			}
			case PANAH -> {
				Arrow arrow = new Arrow(level, 0, 0, 0, new ItemStack(Items.ARROW), null);
				Vec3 at = hand.add(FRONT.scale(range * 0.5));
				arrow.moveTo(at.x, at.y, at.z, -90, 0);
				arrow.setNoGravity(true);
				arrow.setDeltaMovement(FRONT.scale(0.12));
				level.addFreshEntity(arrow);
				for (double d = 1; d < range * 0.5; d += 0.5) {
					Fx.burst(level, hand.add(FRONT.scale(d)), ParticleTypes.CRIT, 1, 0.02, 0);
				}
			}
			case PEDANG -> {
				ArcaneFxEntity.spawn(level, Kind.SLASH, target, 2.4f, 12);
				Fx.burst(level, target, ParticleTypes.SWEEP_ATTACK, 2, 0.3, 0);
				Fx.burst(level, target, ParticleTypes.CRIT, 14, 0.3, 0.3);
			}
			case TOMBAK -> {
				for (double d = 1; d < range + 1.5; d += 0.25) {
					Fx.burst(level, hand.add(FRONT.scale(d)).add(0, -0.2, 0), ParticleTypes.SOUL_FIRE_FLAME, 1, 0.03, 0);
				}
				Fx.burst(level, target, ParticleTypes.GUST, 1, 0, 0);
				Fx.burst(level, target, ParticleTypes.CRIT, 20, 0.2, 0.5);
			}
			case PISAU -> {
				for (int i = 0; i < 3; i++) {
					ArcaneFxEntity.spawn(level, Kind.SLASH, target.add(0, i * 0.3 - 0.3, 0), 1.1f, 12);
				}
				Fx.burst(level, target, ParticleTypes.CRIT, 24, 0.3, 0.3);
			}
			case PALU -> {
				Vec3 ground = START.add(FRONT.scale(range));
				ArcaneFxEntity.spawn(level, Kind.SOUL_CIRCLE, ground.add(0, 0.06, 0), 2.6f, 16);
				for (int i = 0; i < 6; i++) {
					double a = Math.PI * i / 3;
					ArcaneFxEntity.spawn(level, Kind.SPIKE, ground.add(Math.cos(a) * 1.5, 0, Math.sin(a) * 1.5), 0.32f, 16);
				}
				Fx.burst(level, ground.add(0, 0.3, 0), new BlockParticleOption(ParticleTypes.BLOCK, Blocks.DEEPSLATE.defaultBlockState()), 60, 0.8, 0.3);
			}
		}
	}

	private static CutscenePayload still(Weapon w, char view, double range) {
		Vec3 target = START.add(FRONT.scale(range)).add(0, 1.1, 0), face = START.add(0, 1.45, 0), pos, look;
		if (view == 'C') {
			if (w.ranged) { // ikut di belakang proyektil
				pos = START.add(FRONT.scale(range * 0.5 - 1.6)).add(RIGHT.scale(-0.55)).add(0, 1.75, 0);
				look = target;
			} else { // dari samping
				look = START.add(FRONT.scale(range * 0.55)).add(0, 1.05, 0);
				pos = look.add(RIGHT.scale(3.6)).add(0, 0.15, 0);
			}
		} else if (w.ranged) { // wajah penyerang
			pos = START.add(FRONT.scale(2.6)).add(RIGHT.scale(-1.1)).add(0, 1.2, 0);
			look = face;
		} else { // dari balik bahu musuh, rendah
			pos = START.add(FRONT.scale(range + 1.5)).add(RIGHT.scale(-1.2)).add(0, 1.9, 0);
			look = face.add(FRONT.scale(0.5)).add(0, -0.2, 0);
		}
		return new CutscenePayload(200, Component.empty(), Component.empty(), new CutscenePayload.Caption(500, false),
				List.of(new CutscenePayload.Shot(0, 0, pos, look)), List.of());
	}
}
