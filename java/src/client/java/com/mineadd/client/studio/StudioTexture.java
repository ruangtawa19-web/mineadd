package com.mineadd.client.studio;

import com.mineadd.Mineadd;
import com.mojang.blaze3d.platform.NativeImage;
import java.io.IOException;
import java.io.InputStream;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;

/**
 * Tekstur mob dari Studio. Di Bedrock, piksel dengan alpha kecil berarti "menyala", sedangkan Java
 * menganggapnya transparan. Karena itu teksturnya dipisah: dasar yang padat dan lapisan yang menyala.
 *
 * @param glow null kalau tidak ada bagian yang menyala
 */
record StudioTexture(ResourceLocation base, ResourceLocation glow) {
	private static final int GLOW_ALPHA = 64;

	static StudioTexture load(ResourceLocation id) {
		Minecraft mc = Minecraft.getInstance();
		try (InputStream in = mc.getResourceManager().open(id)) {
			NativeImage base = NativeImage.read(in);
			NativeImage glow = new NativeImage(base.getWidth(), base.getHeight(), true);
			boolean glowing = false;
			for (int y = 0; y < base.getHeight(); y++) {
				for (int x = 0; x < base.getWidth(); x++) {
					int pixel = base.getPixelRGBA(x, y);
					int alpha = pixel >>> 24;
					if (alpha > 0 && alpha <= GLOW_ALPHA) {
						glowing = true;
						base.setPixelRGBA(x, y, pixel | 0xff000000);
						glow.setPixelRGBA(x, y, pixel | 0xff000000);
					}
				}
			}
			if (!glowing) {
				base.close();
				glow.close();
				return new StudioTexture(id, null);
			}
			ResourceLocation baseId = id.withPrefix("studio_base/");
			ResourceLocation glowId = id.withPrefix("studio_glow/");
			mc.getTextureManager().register(baseId, new DynamicTexture(base));
			mc.getTextureManager().register(glowId, new DynamicTexture(glow));
			return new StudioTexture(baseId, glowId);
		} catch (IOException e) {
			Mineadd.LOG.warn("Tekstur {} tidak bisa dibaca", id, e);
			return new StudioTexture(id, null);
		}
	}
}
