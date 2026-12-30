package com.mineadd.client.vista;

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
		var model = Minecraft.getInstance().getBlockRenderer().getBlockModel(state);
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
			List<BakedQuad> quads = model.getQuads(state, side, RandomSource.create(42));
			TextureAtlasSprite sprite = quads.isEmpty() ? model.getParticleIcon() : quads.getFirst().getSprite();
			int color = average(((SpriteContentsAccessor) sprite.contents()).mineadd$image());
			if (!quads.isEmpty() && quads.getFirst().isTinted()) {
				color = multiply(color, tint(state, quads.getFirst().getTintIndex()));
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
		return state.is(Blocks.OAK_LEAVES) ? biome.getFoliageColor() : Minecraft.getInstance().getBlockColors().getColor(state, null, null, index);
	}

	private static int average(NativeImage image) {
		long r = 0, g = 0, b = 0, count = 0;
		int size = Math.min(image.getWidth(), image.getHeight());
		for (int x = 0; x < size; x++) {
			for (int y = 0; y < size; y++) {
				int abgr = image.getPixelRGBA(x, y);
				if (abgr >>> 24 > 100) {
					r += abgr & 255;
					g += abgr >> 8 & 255;
					b += abgr >> 16 & 255;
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
