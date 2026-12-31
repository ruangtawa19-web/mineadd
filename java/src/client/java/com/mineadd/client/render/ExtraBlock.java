package com.mineadd.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.model.loading.v1.ExtraModelKey;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.client.model.loading.v1.SimpleUnbakedExtraModel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;

/** Model blok yang tidak dipakai blok mana pun, hanya digambar kode. Buat satu kali sebelum game memuat model. */
final class ExtraBlock {
	private final ExtraModelKey<BlockStateModel> key = ExtraModelKey.create();

	ExtraBlock(Identifier model) {
		ModelLoadingPlugin.register(plugin -> plugin.addModel(key, SimpleUnbakedExtraModel.blockStateModel(model)));
	}

	void submit(PoseStack pose, SubmitNodeCollector out, int light) {
		BlockStateModel model = Minecraft.getInstance().getModelManager().getModel(key);
		if (model != null) {
			List<BlockStateModelPart> parts = new ArrayList<>();
			model.collectParts(RandomSource.create(0), parts);
			out.submitBlockModel(pose, Sheets.cutoutBlockItemSheet(), parts, BlockModelRenderState.EMPTY_TINTS, light, OverlayTexture.NO_OVERLAY, 0);
		}
	}
}
