package com.mineadd.client.render;

import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.RenderPassInfo;
import com.mineadd.entity.boss.Hydra;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;

/** Leher yang sudah putus tidak digambar; yang tersisa hanya pangkalnya. */
public class HydraRenderer extends CaveMobRenderer<Hydra> {
	private static final DataTicket<Hydra> HYDRA = DataTicket.create("mineadd_hydra", Hydra.class);
	private final HydraMotion motion = new HydraMotion();

	public HydraRenderer(EntityRendererProvider.Context context) {
		super(context, "hydra", 2);
	}

	@Override
	public void addRenderData(Hydra hydra, Void none, LivingEntityRenderState state, float partial) {
		state.addGeckolibData(HYDRA, hydra);
	}

	@Override
	public void adjustModelBonesForRender(RenderPassInfo<LivingEntityRenderState> pass, BoneSnapshots bones) {
		Hydra hydra = pass.renderState().getGeckolibData(HYDRA);
		motion.move(hydra, bones, pass.renderState().getPartialTick());
		for (int i = 0; i < Hydra.NECKS.length; i++) {
			if (hydra.isCut(i)) {
				bones.ifPresent(Hydra.NECKS[i] + "_1", bone -> bone.skipRender(true).skipChildrenRender(true));
			}
		}
	}

	/** Badannya digelapkan supaya siluetnya hitam di sarang yang terang ungu; yang menyala diatur di glowColor. */
	@Override
	public int getRenderColor(Hydra hydra, Void none, float partial) {
		return ARGB.colorFromFloat(1, 0.74f, 0.72f, 0.82f);
	}

	/** Lapisan menyalanya berdenyut seperti jantung, lebih cepat saat ia mengamuk, dan padam saat ia mati. */
	@Override
	protected int glowColor(LivingEntityRenderState state, int body) {
		Hydra hydra = state.getGeckolibData(HYDRA);
		float t = (hydra.tickCount + state.getPartialTick()) / 20 * (hydra.isRaging() ? 2 : 1);
		float beat = 0.87f + 0.13f * Mth.sin(t * 2.6f), life = 1 - Math.clamp((hydra.deathTime - 100) / 50f, 0, 1);
		int glow = Math.round(255 * beat * life);
		return ARGB.color(255, glow, glow, glow);
	}
}
