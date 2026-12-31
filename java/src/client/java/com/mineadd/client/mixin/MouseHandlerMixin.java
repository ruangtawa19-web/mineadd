package com.mineadd.client.mixin;

import java.util.ArrayList;
import java.nio.file.InvalidPathException;
import net.minecraft.client.Minecraft;
import com.mineadd.client.studio.StudioScreen;
import java.nio.file.Path;
import java.util.List;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Paket Studio boleh diseret ke jendela game di layar mana pun. File lain tetap ditangani Minecraft. */
@Mixin(MouseHandler.class)
public class MouseHandlerMixin {
	@Inject(method = "onDrop", at = @At("HEAD"), cancellable = true)
	private void mineadd$installStudioPack(List<String> names, CallbackInfo ci) {
		List<Path> paths = new ArrayList<>();
		for (String name : names) {
			try {
				paths.add(Path.of(name));
			} catch (InvalidPathException e) {
				return; // Minecraft yang memberi tahu pemain
			}
		}
		if (StudioScreen.onDrop(paths)) {
			ci.cancel();
		}
	}
}
