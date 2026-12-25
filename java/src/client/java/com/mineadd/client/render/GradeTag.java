package com.mineadd.client.render;

import com.mineadd.client.ui.Fonts;
import com.mineadd.magic.Grade;
import com.mineadd.magic.Weapon;
import com.mineadd.magic.art.Rank;
import com.mineadd.net.GradePayload;
import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

/** Huruf rank kecil di atas monster yang dibidik selagi memegang senjata. Merah dengan tanda seru = di atas rank senjata ini, jadi menangkisnya mengikis senjata. */
public final class GradeTag {
	private static final double REACH = 20;
	private static final int ASK = 10, STAY = 20;
	public static boolean enabled = true;
	private static Entity seen;
	private static Rank rank;
	private static int left, wait;

	private GradeTag() {}

	public static void update(GradePayload payload) {
		if (seen != null && seen.getId() == payload.mob()) {
			rank = Rank.values()[Math.clamp(payload.rank(), 0, Rank.values().length - 1)];
		}
	}

	public static void clear() {
		seen = null;
		rank = null;
	}

	/** Rank yang sedang tampil, null = tidak ada. */
	public static Rank shown() {
		return seen == null ? null : rank;
	}

	public static void tick(Minecraft mc) {
		if (!enabled || mc.player == null || mc.level == null || Weapon.of(mc.player.getMainHandItem()) == null) {
			clear();
			return;
		}
		Entity aimed = aimed(mc);
		if (aimed != null) {
			left = STAY;
			if (aimed != seen) {
				seen = aimed;
				rank = null;
				wait = 0;
			}
			if (--wait <= 0 && ClientPlayNetworking.canSend(GradePayload.TYPE)) { // ditanya lagi: senjata atau kekuatannya bisa berubah
				wait = ASK;
				ClientPlayNetworking.send(new GradePayload(seen.getId(), 0));
			}
		} else if (--left <= 0 || seen != null && !seen.isAlive()) {
			clear();
		}
	}

	private static Entity aimed(Minecraft mc) {
		Camera camera = mc.gameRenderer.getMainCamera();
		Vec3 from = camera.getPosition(), way = new Vec3(camera.getLookVector()).scale(REACH);
		Vec3 to = mc.level.clip(new ClipContext(from, from.add(way), ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, mc.player)).getLocation();
		EntityHitResult hit = ProjectileUtil.getEntityHitResult(mc.level, mc.player, from, to, mc.player.getBoundingBox().inflate(REACH + 6), e -> e.isAlive() && !e.isInvisibleTo(mc.player) && GradePayload.shows(e), 0.3f);
		return hit == null ? null : hit.getEntity();
	}

	public static void render(WorldRenderContext context) {
		Minecraft mc = Minecraft.getInstance();
		PoseStack pose = context.matrixStack();
		if (shown() == null || pose == null || mc.options.hideGui || mc.player == null) {
			return;
		}
		boolean above = rank.compareTo(Grade.of(mc.player.getMainHandItem())) > 0;
		Component text = Fonts.name(Component.literal(rank.name() + (above ? "!" : "")));
		Vec3 at = seen.getPosition(context.tickCounter().getGameTimeDeltaPartialTick(false)).add(0, seen.getBbHeight() + 0.55, 0).subtract(context.camera().getPosition());
		float scale = 0.026f * (float) Math.max(1, Math.sqrt(at.length() / 6)), x = -mc.font.width(text) / 2f;
		MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
		pose.pushPose();
		pose.translate(at.x, at.y, at.z);
		pose.mulPose(context.camera().rotation());
		pose.scale(scale, -scale, scale);
		for (int side = 0; side < 5; side++) { // empat tepi gelap, lalu hurufnya
			float dx = side == 0 ? -1 : side == 1 ? 1 : 0, dy = side == 2 ? -1 : side == 3 ? 1 : 0;
			mc.font.drawInBatch(text, x + dx, dy, 0xFF000000 | (side < 4 ? 0x0B0C12 : above ? 0xF4715C : rank.color), false, pose.last().pose(), buffers, Font.DisplayMode.SEE_THROUGH, 0, LightTexture.FULL_BRIGHT);
			if (side >= 3) {
				buffers.endBatch();
			}
		}
		pose.popPose();
	}
}
