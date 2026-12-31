package com.mineadd.client.render;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.Registry;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import com.mineadd.Mineadd;
import com.mineadd.lab.Lab;
import com.mineadd.lab.MatrixBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.phys.Vec3;

/** Kristal yang melayang dan berputar di atas meja racik. */
public class MatrixRenderer implements BlockEntityRenderer<MatrixBlockEntity, MatrixRenderer.State> {
	private static final ExtraBlock MEGA = new ExtraBlock(Mineadd.id("block/mega_matrix_crystal")), MASTER = new ExtraBlock(Mineadd.id("block/master_matrix_crystal"));

	static final class State extends BlockEntityRenderState {
		float time;
		boolean mega;
	}

	private MatrixRenderer(BlockEntityRendererProvider.Context context) {}

	public static void register() {
		Registry.register(BuiltInClientRegistries.BLOCK_ENTITY_RENDERER, BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(Lab.MATRIX_ENTITY), (BlockEntityRendererProvider<MatrixBlockEntity, MatrixRenderer.State>) MatrixRenderer::new);
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(MatrixBlockEntity matrix, State state, float partial, Vec3 camera, ModelFeatureRenderer.CrumblingOverlay breaking) {
		BlockEntityRenderer.super.extractRenderState(matrix, state, partial, camera, breaking);
		state.time = matrix.getLevel().getGameTime() % 24000 + partial;
		state.mega = matrix.side == 5;
	}

	@Override
	public void submit(State state, PoseStack pose, SubmitNodeCollector out, CameraRenderState camera) {
		pose.pushPose();
		pose.translate(0.5, 0.06 * Math.sin(state.time * 0.06), 0.5);
		pose.rotateDegrees(Axis.YP, state.time * 1.5f);
		pose.translate(-0.5, 0, -0.5);
		(state.mega ? MEGA : MASTER).submit(pose, out, LightCoordsUtil.FULL_BRIGHT);
		pose.popPose();
	}
}
