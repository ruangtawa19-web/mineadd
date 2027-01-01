package com.mineadd.client.mixin;

import java.util.Map;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(LevelRenderer.class)
public interface LevelRendererAccessor {
	/** Piringan hitam yang sedang diputar. */
	@Accessor("playingJukeboxSongs")
	Map<BlockPos, SoundInstance> mineadd$records();
}
