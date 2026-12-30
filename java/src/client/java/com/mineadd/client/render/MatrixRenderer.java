package com.mineadd.client.render;

import com.mineadd.Mineadd;
import com.mineadd.lab.Lab;
import com.mineadd.lab.MatrixBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.resources.ResourceLocation;

/** Kristal yang melayang dan berputar di atas meja racik. */
public class MatrixRenderer implements BlockEntityRenderer<MatrixBlockEntity> {
	private static final ResourceLocation MEGA = Mineadd.id("block/mega_matrix_crystal"), MASTER = Mineadd.id("block/master_matrix_crystal");

	private MatrixRenderer(BlockEntityRendererProvider.Context context) {}

	public static void register() {
		BlockEntityRenderers.register(Lab.MATRIX_ENTITY, MatrixRenderer::new);
		ModelLoadingPlugin.register(plugin -> plugin.addModels(MEGA, MASTER));
	}

	@Override
	public void render(MatrixBlockEntity matrix, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
		Minecraft mc = Minecraft.getInstance();
		float time = matrix.getLevel().getGameTime() % 24000 + partial;
		pose.pushPose();
		pose.translate(0.5, 0.06 * Math.sin(time * 0.06), 0.5);
		pose.mulPose(Axis.YP.rotationDegrees(time * 1.5f));
		pose.translate(-0.5, 0, -0.5);
		mc.getBlockRenderer().getModelRenderer().renderModel(pose.last(), buffers.getBuffer(RenderType.cutout()), null,
				mc.getModelManager().getModel(matrix.side == 5 ? MEGA : MASTER), 1, 1, 1, LightTexture.FULL_BRIGHT, overlay);
		pose.popPose();
	}
}
