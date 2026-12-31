package com.mineadd.client.render;

import net.fabricmc.fabric.api.client.rendering.v1.level.LevelSubmitContext;
import com.mineadd.client.ui.Fonts;
import com.mineadd.magic.Grade;
import com.mineadd.magic.Weapon;
import com.mineadd.magic.art.Rank;
import com.mineadd.net.GradePayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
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
		Camera camera = mc.gameRenderer.mainCamera();
		Vec3 from = camera.position(), way = new Vec3(camera.forwardVector()).scale(REACH);
		Vec3 to = mc.level.clip(new ClipContext(from, from.add(way), ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, mc.player)).getLocation();
		EntityHitResult hit = ProjectileUtil.getEntityHitResult(mc.level, mc.player, from, to, mc.player.getBoundingBox().inflate(REACH + 6), e -> e.isAlive() && !e.isInvisibleTo(mc.player) && GradePayload.shows(e), 0.3f);
		return hit == null ? null : hit.getEntity();
	}

	public static void render(LevelSubmitContext context) {
		Minecraft mc = Minecraft.getInstance();
		if (shown() == null || mc.gui.hud.isHidden() || mc.player == null) {
			return;
		}
		boolean above = rank.compareTo(Grade.of(mc.player.getMainHandItem())) > 0;
		Component text = Fonts.name(Component.literal(rank.name() + (above ? "!" : "")));
		Camera camera = mc.gameRenderer.mainCamera();
		Vec3 at = seen.getPosition(mc.getDeltaTracker().getGameTimeDeltaPartialTick(false)).add(0, seen.getBbHeight() + 0.55, 0).subtract(camera.position());
		WorldText.submit(context, camera, text, at, 1, 255, above ? 0xF4715C : rank.color & 0xFFFFFF);
	}
}
