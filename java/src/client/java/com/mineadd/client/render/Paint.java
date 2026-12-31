package com.mineadd.client.render;

import net.minecraft.client.Minecraft;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.function.BiConsumer;
import net.minecraft.client.renderer.OrderedSubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;

/** Minecraft menggambar belakangan, jadi gambar bebas dititipkan bersama posisinya saat ini. */
final class Paint {
	private Paint() {}

	static void later(OrderedSubmitNodeCollector out, PoseStack pose, RenderType type, BiConsumer<PoseStack, VertexConsumer> paint) {
		out.submitCustomGeometry(pose, type, (at, buffer) -> {
			PoseStack own = new PoseStack();
			own.last().set(at);
			paint.accept(own, buffer);
		});
	}
}
