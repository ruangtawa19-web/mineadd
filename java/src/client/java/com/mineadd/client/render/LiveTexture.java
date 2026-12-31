package com.mineadd.client.render;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.device.GpuDevice;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.ExternalTextureProvider;
import net.minecraft.client.renderer.texture.TextureResources;
import net.minecraft.resources.Identifier;

/** Tekstur yang isinya dibuat atau diubah saat main. Gambarnya ikut dimiliki dan ditutup di sini. */
public final class LiveTexture implements AutoCloseable {
	private final Identifier id;
	private final NativeImage pixels;
	private final TextureResources gpu;

	public LiveTexture(Identifier id, NativeImage pixels) {
		this.id = id;
		this.pixels = pixels;
		GpuDevice device = RenderSystem.getDevice();
		GpuTexture texture = device.createTexture(id::toString, GpuTexture.USAGE_COPY_DST | GpuTexture.USAGE_TEXTURE_BINDING, GpuFormat.RGBA8_UNORM, pixels.getWidth(), pixels.getHeight(), 1, 1);
		gpu = new TextureResources(texture, device.createTextureView(texture), RenderSystem.getSamplerCache().getRepeat(FilterMode.NEAREST));
		Minecraft.getInstance().getTextureManager().registerProvider(id, new ExternalTextureProvider(gpu));
		upload();
	}

	public NativeImage pixels() {
		return pixels;
	}

	public GpuTextureView view() {
		return gpu.textureView();
	}

	public GpuSampler sampler() {
		return gpu.sampler();
	}

	public void upload() {
		pixels.writeToGpuTexture(RenderSystem.getDevice().createCommandEncoder(), gpu.texture());
	}

	@Override
	public void close() {
		Minecraft.getInstance().getTextureManager().release(id);
		gpu.close();
		pixels.close();
	}
}
