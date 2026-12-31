package com.mineadd.magic;

import com.mineadd.item.BeginnerWandItem;
import com.mineadd.item.gear.Gear;
import com.mineadd.magic.fuse.Atom;
import com.mineadd.magic.fuse.Cast;
import com.mineadd.registry.ModItems;
import com.mineadd.registry.ModParticles.Element;
import com.mineadd.test.Cases;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.zombie.Husk;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** Serangan biasa tongkat: enam elemen dasar, damage sama, dan pilihannya tersimpan. */
public class BasicMagicTests {
	private static ServerPlayer player(GameTestHelper helper, int high) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		Vec3 at = helper.absoluteVec(new Vec3(0, high, 0));
		player.snapTo(at.x, at.y, at.z, -90, 0);
		player.getAbilities().instabuild = false;
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.WAND_BEGINNER));
		return player;
	}

	@GameTest(environment = Cases.BATCH + "basic_even", maxTicks = 100)
	public void everyElementHitsTheSame(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		ServerPlayer player = player(helper, 60);
		List<Float> dealt = new ArrayList<>();
		Set<Element> looks = EnumSet.noneOf(Element.class);
		boolean burning = false;
		for (Atom atom : Atom.ELEMENTS) {
			BasicMagic.choose(player, atom);
			looks.add(BasicMagic.of(player, player.getMainHandItem()));
			Husk husk = EntityTypes.HUSK.create(level, EntitySpawnReason.EVENT);
			husk.getAttribute(Attributes.MAX_HEALTH).setBaseValue(200);
			husk.setHealth(200);
			husk.setNoAi(true);
			husk.setNoGravity(true);
			husk.snapTo(player.position().add(5, 0, 0));
			level.addFreshEntity(husk);
			Streak.clearAll();
			for (int i = 0; i < Streak.LENGTH; i++) {
				husk.damageCooldownTime = 0;
				Streak.of(player).lose();
				BeginnerWandItem.strike(level, player);
			}
			dealt.add(200 - husk.getHealth());
			burning |= atom == Atom.FIRE && husk.isOnFire();
			husk.discard();
		}
		player.discard();
		helper.assertTrue(dealt.getFirst() > 0 && dealt.stream().allMatch(d -> Math.abs(d - dealt.getFirst()) < 0.01f), "damage enam elemen: " + dealt);
		helper.assertTrue(looks.size() == 6 && !looks.contains(Element.ARCANE) && burning, "tampilan " + looks + ", api membakar " + burning);
		helper.succeed();
	}

	@GameTest(environment = Cases.BATCH + "basic_choice", maxTicks = 100)
	public void choiceCyclesAndStays(GameTestHelper helper) {
		ServerPlayer player = player(helper, 80);
		List<Atom> seen = new ArrayList<>(List.of(BasicMagic.chosen(player)));
		for (int i = 0; i < 6; i++) {
			BasicMagic.next(player);
			seen.add(BasicMagic.chosen(player));
		}
		BasicMagic.choose(player, Atom.WIND);
		ServerPlayer again = helper.makeMockServerPlayerInLevel();
		Cases.load(again, Cases.save(player));
		boolean kept = BasicMagic.chosen(again) == Atom.WIND;
		List<String> wrong = new ArrayList<>();
		for (Item wand : Gear.WANDS) {
			ItemStack stack = new ItemStack(wand);
			if (BasicMagic.of(player, stack) != Wands.of(stack).element()) {
				wrong.add(stack.toString());
			}
		}
		boolean beginner = BasicMagic.of(player, new ItemStack(ModItems.WAND_BEGINNER)) == Cast.look(Atom.WIND);
		again.discard();
		player.discard();
		helper.assertTrue(seen.getFirst() == Atom.FIRE && seen.getLast() == Atom.FIRE && EnumSet.copyOf(seen).size() == 6, "urutan " + seen);
		helper.assertTrue(kept && beginner, "tersimpan " + kept + ", tongkat pemula " + beginner);
		helper.assertTrue(wrong.isEmpty(), "bukan elemennya sendiri: " + wrong);
		helper.succeed();
	}
}
