package com.mineadd.client.vista;

import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.color.block.BlockTintSource;
import java.util.ArrayList;
import com.mineadd.client.mixin.SpriteContentsAccessor;
import com.mojang.blaze3d.platform.NativeImage;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Warna rata-rata tiap sisi blok, diambil dari tekstur yang sedang dipakai. Jadi cakrawala cocok dengan resource pack apa pun. */
final class BlockTint {
	private final Map<BlockState, int[]> known = new ConcurrentHashMap<>();
	private final Biome biome;

	BlockTint(Biome biome) {
		this.biome = biome;
	}

	/** Warna 0xRRGGBB sesudah dikali terang sisinya, sama seperti blok sungguhan. */
	int of(BlockState state, Direction side) {
		return known.computeIfAbsent(state, this::measure)[side.ordinal()];
	}

	private int[] measure(BlockState state) {
		int[] out = new int[6];
		var model = Minecraft.getInstance().getModelManager().getBlockStateModelSet().get(state);
		List<BlockStateModelPart> parts = new ArrayList<>();
		model.collectParts(RandomSource.create(42), parts);
		for (Direction side : Direction.values()) {
			float shade = switch (side) {
				case UP -> 1;
				case DOWN -> 0.5f;
				case NORTH, SOUTH -> 0.8f;
				default -> 0.6f;
			};
			if (state.is(Blocks.WATER)) {
				// Air sungguhan tembus pandang di atas dasar yang gelap
				out[side.ordinal()] = scale(biome.getWaterColor(), 0.62f * shade);
				continue;
			}
			List<BakedQuad> quads = parts.stream().flatMap(part -> part.getQuads(side).stream()).toList();
			TextureAtlasSprite sprite = quads.isEmpty() ? model.particleMaterial().sprite() : quads.getFirst().materialInfo().sprite();
			int color = average(((SpriteContentsAccessor) sprite.contents()).mineadd$image());
			if (!quads.isEmpty() && quads.getFirst().materialInfo().tintIndex() >= 0) {
				color = multiply(color, tint(state, quads.getFirst().materialInfo().tintIndex()));
			}
			// Sela-sela daun memperlihatkan bagian dalam yang lebih gelap
			out[side.ordinal()] = scale(color, shade * (state.getBlock() instanceof LeavesBlock ? 0.86f : 1));
		}
		return out;
	}

	private int tint(BlockState state, int index) {
		if (state.is(Blocks.GRASS_BLOCK)) {
			return biome.getGrassColor(0, 0);
		}
		if (state.is(Blocks.OAK_LEAVES)) {
			return biome.getFoliageColor();
		}
		BlockTintSource source = Minecraft.getInstance().getBlockColors().getTintSource(state, index);
		return source == null ? 0xFFFFFF : source.color(state);
	}

	private static int average(NativeImage image) {
		long r = 0, g = 0, b = 0, count = 0;
		int size = Math.min(image.getWidth(), image.getHeight());
		for (int x = 0; x < size; x++) {
			for (int y = 0; y < size; y++) {
				int argb = image.getPixel(x, y);
				if (argb >>> 24 > 100) {
					r += argb >> 16 & 255;
					g += argb >> 8 & 255;
					b += argb & 255;
					count++;
				}
			}
		}
		return count == 0 ? 0x808080 : (int) (r / count) << 16 | (int) (g / count) << 8 | (int) (b / count);
	}

	static int scale(int rgb, float by) {
		return Math.min(255, Math.round((rgb >> 16 & 255) * by)) << 16 | Math.min(255, Math.round((rgb >> 8 & 255) * by)) << 8 | Math.min(255, Math.round((rgb & 255) * by));
	}

	private static int multiply(int a, int b) {
		return (a >> 16 & 255) * (b >> 16 & 255) / 255 << 16 | (a >> 8 & 255) * (b >> 8 & 255) / 255 << 8 | (a & 255) * (b & 255) / 255;
	}
}
