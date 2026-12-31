package com.mineadd;

import com.mineadd.cooking.Cooking;
import com.mineadd.dungeon.DungeonDrops;
import com.mineadd.dungeon.DungeonEvents;
import com.mineadd.hydra.HydraRun;
import com.mineadd.item.gear.Gear;
import com.mineadd.lab.Lab;
import com.mineadd.level.Levels;
import com.mineadd.magic.Parry;
import com.mineadd.magic.BasicMagic;
import com.mineadd.magic.art.ArtBook;
import com.mineadd.magic.fuse.Grimoire;
import com.mineadd.magic.craft.CraftContent;
import com.mineadd.furnace.Furnaces;
import com.mineadd.rune.Runes;
import com.mineadd.metal.Metals;
import com.mineadd.net.ModPayloads;
import com.mineadd.quick.QuickItem;
import com.mineadd.realm.SealedRealms;
import com.mineadd.registry.Fuels;
import com.mineadd.registry.ModBlocks;
import com.mineadd.registry.ModEffects;
import com.mineadd.registry.ModEntities;
import com.mineadd.registry.ModItems;
import com.mineadd.registry.ModParticles;
import com.mineadd.registry.ModSounds;
import com.mineadd.studio.StudioContent;
import com.mineadd.studio.skill.SkillCast;
import com.mineadd.vista.Vista;
import net.fabricmc.api.ModInitializer;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class Mineadd implements ModInitializer {
	public static final String ID = "mineadd";
	public static final Logger LOG = LoggerFactory.getLogger(ID);

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(ID, path);
	}

	@Override
	public void onInitialize() {
		ModParticles.register();
		ModSounds.register();
		ModBlocks.register();
		ModEffects.register();
		ModEntities.register();
		ModItems.register();
		Gear.register();
		Cooking.register();
		CraftContent.register();
		ArtBook.register();
		BasicMagic.register();
		Grimoire.register();
		Parry.register();
		Metals.register();
		Furnaces.register();
		Runes.register();
		Lab.register();
		Fuels.register();
		ModPayloads.register();
		QuickItem.register();
		DungeonEvents.register();
		HydraRun.register();
		Vista.register();
		Levels.register();
		DungeonDrops.register();
		SealedRealms.register();
		SkillCast.register();
		StudioContent.register();
	}
}
