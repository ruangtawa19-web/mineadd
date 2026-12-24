package com.mineadd.client.render;

import com.mineadd.Mineadd;
import com.mineadd.cooking.Cooking;
import com.mineadd.cooking.CookingPotBlock;
import com.mineadd.cooking.CookingPotBlock.Soup;
import com.mineadd.cooking.CookingPotBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.List;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** Bahan yang mengapung di kuah, dan sendok kayu yang mengaduk selama mendidih. */
public class CookingPotRenderer implements BlockEntityRenderer<CookingPotBlockEntity> {
	private static final ResourceLocation LADLE = Mineadd.id("block/cooking_pot_ladle");

	private CookingPotRenderer(BlockEntityRendererProvider.Context context) {}

	public static void register() {
		BlockEntityRenderers.register(Cooking.POT_ENTITY, CookingPotRenderer::new);
		ModelLoadingPlugin.register(plugin -> plugin.addModels(LADLE));
	}

	@Override
	public void render(CookingPotBlockEntity pot, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
		Minecraft mc = Minecraft.getInstance();
		Soup soup = pot.getBlockState().getValue(CookingPotBlock.SOUP);
		float time = (pot.getLevel().getGameTime() % 24000) + partial, speed = soup == Soup.BOILING ? 4 : 0.6f;
		List<ItemStack> floating = pot.contents().stream().filter(s -> !s.isEmpty()).toList();
		for (int i = 0; i < floating.size(); i++) {
			pose.pushPose();
			pose.translate(0.5, 0.51 + 0.012 * Math.sin(time * 0.12 * (soup == Soup.BOILING ? 3 : 1) + i * 2), 0.5);
			pose.mulPose(Axis.YP.rotationDegrees(i * 360f / floating.size() + time * speed));
			pose.translate(floating.size() == 1 ? 0 : 0.14, 0, 0);
			pose.mulPose(Axis.XP.rotationDegrees(82));
			pose.scale(0.26f, 0.26f, 0.26f);
			mc.getItemRenderer().renderStatic(floating.get(i), ItemDisplayContext.FIXED, light, overlay, pose, buffers, pot.getLevel(), i);
			pose.popPose();
		}
		if (soup != Soup.EMPTY) {
			pose.pushPose();
			pose.translate(0.5, 0, 0.5);
			pose.mulPose(Axis.YP.rotationDegrees(soup == Soup.BOILING ? -time * 7 : 40));
			pose.translate(-0.5, 0, -0.5);
			mc.getBlockRenderer().getModelRenderer().renderModel(pose.last(), buffers.getBuffer(RenderType.solid()), null, mc.getModelManager().getModel(LADLE), 1, 1, 1, light, overlay);
			pose.popPose();
		}
	}
}
