package com.mineadd.client.render;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.Registry;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import com.mineadd.Mineadd;
import com.mineadd.cooking.Cooking;
import com.mineadd.cooking.CookingPotBlock;
import com.mineadd.cooking.CookingPotBlock.Soup;
import com.mineadd.cooking.CookingPotBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** Bahan yang mengapung di kuah, dan sendok kayu yang mengaduk selama mendidih. */
public class CookingPotRenderer implements BlockEntityRenderer<CookingPotBlockEntity, CookingPotRenderer.State> {
	private static final ExtraBlock LADLE = new ExtraBlock(Mineadd.id("block/cooking_pot_ladle"));
	private final ItemModelResolver items;

	static final class State extends BlockEntityRenderState {
		final List<ItemStackRenderState> floating = new ArrayList<>();
		Soup soup;
		float time;
	}

	private CookingPotRenderer(BlockEntityRendererProvider.Context context) {
		items = context.itemModelResolver();
	}

	public static void register() {
		Registry.register(BuiltInClientRegistries.BLOCK_ENTITY_RENDERER, BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(Cooking.POT_ENTITY), (BlockEntityRendererProvider<CookingPotBlockEntity, CookingPotRenderer.State>) CookingPotRenderer::new);
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(CookingPotBlockEntity pot, State state, float partial, Vec3 camera, ModelFeatureRenderer.CrumblingOverlay breaking) {
		BlockEntityRenderer.super.extractRenderState(pot, state, partial, camera, breaking);
		state.soup = pot.getBlockState().getValue(CookingPotBlock.SOUP);
		state.time = (pot.getLevel().getGameTime() % 24000) + partial;
		state.floating.clear();
		for (ItemStack stack : pot.contents()) {
			if (!stack.isEmpty()) {
				ItemStackRenderState item = new ItemStackRenderState();
				items.updateForTopItem(item, stack, ItemDisplayContext.FIXED, pot.getLevel(), null, state.floating.size());
				state.floating.add(item);
			}
		}
	}

	@Override
	public void submit(State state, PoseStack pose, SubmitNodeCollector out, CameraRenderState camera) {
		boolean boiling = state.soup == Soup.BOILING;
		float time = state.time, speed = boiling ? 4 : 0.6f;
		int count = state.floating.size();
		for (int i = 0; i < count; i++) {
			pose.pushPose();
			pose.translate(0.5, 0.51 + 0.012 * Math.sin(time * 0.12 * (boiling ? 3 : 1) + i * 2), 0.5);
			pose.rotateDegrees(Axis.YP, i * 360f / count + time * speed);
			pose.translate(count == 1 ? 0 : 0.14, 0, 0);
			pose.rotateDegrees(Axis.XP, 82);
			pose.scale(0.26f, 0.26f, 0.26f);
			state.floating.get(i).submit(pose, out, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
			pose.popPose();
		}
		if (state.soup != Soup.EMPTY) {
			pose.pushPose();
			pose.translate(0.5, 0, 0.5);
			pose.rotateDegrees(Axis.YP, boiling ? -time * 7 : 40);
			pose.translate(-0.5, 0, -0.5);
			LADLE.submit(pose, out, state.lightCoords);
			pose.popPose();
		}
	}
}
