package com.mineadd.client.anim;

import com.mineadd.client.anim.Clip.Part;
import com.mineadd.client.ui.Skin;
import com.mineadd.magic.Weapon;
import com.mineadd.registry.ModItems;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.HitResult;

/** Memainkan gerakan pemain di atas pose bawaan Minecraft: serangan beruntun per senjata, skill, menghindar, dan sikap memegang senjata. */
public final class PlayerMoves {
	private static final int BLEND_IN = 2, BLEND_OUT = 4, FORGET = 14;
	private static final float RAD = Mth.DEG_TO_RAD;

	private static final class State {
		Clip clip;
		int start, chain;
		String family = "";
		/** Sikap memudar masuk dan keluar, supaya berganti senjata atau berhenti berlari tidak meloncat. */
		String stance;
		Clip held;
		float weight;
		int seen;
	}

	private static final Map<AbstractClientPlayer, State> STATES = new WeakHashMap<>();

	private PlayerMoves() {}

	private static State state(AbstractClientPlayer player) {
		return STATES.computeIfAbsent(player, p -> new State());
	}

	/** Dimulai server, untuk skill. Nama yang tidak dikenal diabaikan. */
	public static void play(AbstractClientPlayer player, String id) {
		Clip clip = Moves.ALL.get(id);
		if (clip != null) {
			State s = state(player);
			s.clip = clip;
			s.start = player.tickCount;
			player.setYBodyRot(player.getYHeadRot());
		}
	}

	public static Set<String> names() {
		return Moves.ALL.keySet();
	}

	public static int length(String id) {
		return Moves.ALL.get(id).length;
	}

	/** Pemain mengayunkan tangan: mainkan serangan berikutnya untuk senjata yang dipegang. */
	public static void swing(AbstractClientPlayer player, InteractionHand hand) {
		if (hand != InteractionHand.MAIN_HAND || player.isUsingItem()) {
			return;
		}
		Minecraft mc = Minecraft.getInstance();
		ItemStack stack = player.getMainHandItem();
		Weapon weapon = Weapon.of(stack);
		boolean mine = player == mc.player;
		if (weapon == null && !stack.isEmpty() || mine && stack.is(ModItems.WAND_BEGINNER) && mc.options.keyUse.isDown()) {
			return; // menaruh blok atau makan bukan serangan; pukulan Tongkat Pemula dimulai server
		}
		if ((weapon == null || weapon == Weapon.AXE) && !Skin.inDungeon()) {
			HitResult aim = mine ? mc.hitResult : player.pick(4.5, 1, false);
			if (aim != null && aim.getType() == HitResult.Type.BLOCK) {
				return; // menambang tetap memakai ayunan bawaan
			}
		}
		State s = state(player);
		int age = player.tickCount - s.start;
		if (s.clip != null && age >= 0 && age < s.clip.length * 0.55f) {
			return; // pukulan sebelumnya belum selesai mengenai
		}
		String family = weapon == null ? "fist" : weapon.id();
		s.chain = family.equals(s.family) && s.clip != null && age < s.clip.length + FORGET && Moves.ALL.containsKey(family + (s.chain + 1)) ? s.chain + 1 : 1;
		s.family = family;
		play(player, family + s.chain);
	}

	/** Busur dilepas. */
	public static void released(AbstractClientPlayer player, ItemStack stack) {
		Weapon weapon = Weapon.of(stack);
		if (weapon == Weapon.BOW || weapon == Weapon.CROSSBOW) {
			play(player, weapon.id() + 1);
		}
	}

	private static float time(State s, AbstractClientPlayer player, float partial) {
		return player.tickCount - s.start + partial;
	}

	private static float weight(State s, float time) {
		if (s.clip == null || time < 0 || time > s.clip.length + BLEND_OUT) {
			return 0;
		}
		return Math.min(Math.clamp(time / BLEND_IN, 0, 1), Math.clamp((s.clip.length + BLEND_OUT - time) / BLEND_OUT, 0, 1));
	}

	public static boolean playing(AbstractClientPlayer player, float partial) {
		State s = STATES.get(player);
		return s != null && weight(s, time(s, player, partial)) > 0;
	}

	/** Hanya berdiri dan jongkok yang boleh diubah; tidur, berenang, dan terbang tetap bawaan. */
	private static boolean upright(AbstractClientPlayer player) {
		return (player.getPose() == Pose.STANDING || player.getPose() == Pose.CROUCHING) && !player.isSpectator();
	}

	private static String wanted(AbstractClientPlayer player) {
		Weapon weapon = Weapon.of(player.getMainHandItem());
		if (weapon == null || weapon == Weapon.BOW || weapon == Weapon.CROSSBOW || !upright(player) || player.isPassenger() || player.swinging) {
			return null;
		}
		if (player.isUsingItem()) {
			return weapon == Weapon.STAFF && player.getUsedItemHand() == InteractionHand.MAIN_HAND && player.getTicksUsingItem() > 4 ? "staff_charge" : null;
		}
		return player.isSprinting() ? weapon.id() + "_run" : weapon.id();
	}

	private static void updateStance(State s, AbstractClientPlayer player) {
		int passed = Math.min(8, player.tickCount - s.seen);
		s.seen = player.tickCount;
		String want = wanted(player);
		for (int i = 0; i < passed; i++) {
			if (want != null && want.equals(s.stance)) {
				s.weight = Math.min(1, s.weight + 0.2f);
			} else if (s.weight > 0) {
				s.weight = Math.max(0, s.weight - 0.34f);
			}
			if (s.weight == 0) {
				s.stance = want;
				s.held = want == null ? null : Moves.STANCES.get(want);
			}
		}
	}

	/** Nilai satu bagian: sikap dulu, lalu gerakan di atasnya. base = pose bawaan Minecraft. */
	private static float[] blend(State s, Part part, float time, float moving, float x, float y, float z) {
		float[] out = {x, y, z};
		float[] held = s.held == null ? null : s.held.at(part, 0);
		if (held != null) {
			mix(out, held, s.weight);
		}
		float[] clip = moving <= 0 ? null : s.clip.at(part, Math.min(time, s.clip.length));
		if (clip != null) {
			mix(out, clip, moving);
		}
		return out;
	}

	private static void mix(float[] out, float[] to, float weight) {
		for (int i = 0; i < 3; i++) {
			out[i] = Mth.lerp(weight, out[i], to[i]);
		}
	}

	/** Dipanggil sesudah pose bawaan selesai dihitung. */
	public static void pose(AbstractClientPlayer player, PlayerModel<?> model, float walking, float age) {
		State s = state(player);
		updateStance(s, player);
		if (!upright(player)) {
			return;
		}
		float partial = age - player.tickCount, time = time(s, player, partial), moving = weight(s, time);
		if (moving <= 0 && s.weight <= 0) {
			return;
		}
		float breathe = Mth.sin(age * 0.09f) * 2 * s.weight * (1 - moving);
		float[] twist = blend(s, Part.TWIST, time, moving, 0, model.body.yRot / RAD, 0);
		model.body.yRot = twist[1] * RAD;
		float sin = Mth.sin(model.body.yRot), cos = Mth.cos(model.body.yRot);
		model.rightArm.x = -5 * cos;
		model.rightArm.z = 5 * sin;
		model.leftArm.x = 5 * cos;
		model.leftArm.z = -5 * sin;
		// Lengan ditulis terhadap badan, jadi putaran badannya ikut ditambahkan
		arm(s, Part.RIGHT_ARM, model.rightArm, time, moving, twist[1], breathe);
		arm(s, Part.LEFT_ARM, model.leftArm, time, moving, twist[1], breathe);
		float legs = 1 - Math.clamp(walking * 1.6f, 0, 1); // sambil berjalan, kakinya tetap melangkah
		limb(s, Part.RIGHT_LEG, model.rightLeg, time, moving * legs);
		limb(s, Part.LEFT_LEG, model.leftLeg, time, moving * legs);
		float[] nod = moving <= 0 ? null : s.clip.at(Part.HEAD, Math.min(time, s.clip.length));
		if (nod != null) {
			model.head.xRot += nod[0] * moving * RAD;
			model.head.yRot += nod[1] * moving * RAD;
		}
		model.hat.copyFrom(model.head);
		model.jacket.copyFrom(model.body);
		model.rightSleeve.copyFrom(model.rightArm);
		model.leftSleeve.copyFrom(model.leftArm);
		model.rightPants.copyFrom(model.rightLeg);
		model.leftPants.copyFrom(model.leftLeg);
	}

	private static void arm(State s, Part part, ModelPart arm, float time, float moving, float twist, float breathe) {
		float before = arm.yRot / RAD - twist;
		float[] v = blend(s, part, time, moving, arm.xRot / RAD, before, arm.zRot / RAD);
		arm.setRotation((v[0] + breathe) * RAD, (v[1] + twist) * RAD, v[2] * RAD);
	}

	private static void limb(State s, Part part, ModelPart leg, float time, float moving) {
		float[] v = blend(s, part, time, moving, leg.xRot / RAD, leg.yRot / RAD, leg.zRot / RAD);
		leg.setRotation(v[0] * RAD, v[1] * RAD, v[2] * RAD);
	}

	/** Condong, melompat, dan berputar: seluruh badan sekaligus, termasuk armor dan senjatanya. */
	public static void root(AbstractClientPlayer player, PoseStack pose, float partial) {
		State s = STATES.get(player);
		if (s == null || !upright(player)) {
			return;
		}
		float time = time(s, player, partial), moving = weight(s, time);
		if (moving <= 0 && s.weight <= 0) {
			return;
		}
		float[] move = blend(s, Part.MOVE, time, moving, 0, 0, 0), lean = blend(s, Part.LEAN, time, moving, 0, 0, 0);
		pose.translate(move[0] / 100, move[1] / 100, -move[2] / 100);
		pose.mulPose(Axis.YP.rotationDegrees(-lean[1]));
		pose.mulPose(Axis.ZP.rotationDegrees(-lean[2]));
		pose.mulPose(Axis.XP.rotationDegrees(-lean[0]));
		float[] flip = moving <= 0 ? null : s.clip.at(Part.FLIP, Math.min(time, s.clip.length)); // tanpa pembauran: 360 derajat sama dengan 0
		if (flip != null) {
			pose.translate(0, 0.9f, 0);
			pose.mulPose(Axis.YP.rotationDegrees(-flip[1]));
			pose.mulPose(Axis.ZP.rotationDegrees(-flip[2]));
			pose.mulPose(Axis.XP.rotationDegrees(-flip[0]));
			pose.translate(0, -0.9f, 0);
		}
	}

	/** Senjata di genggaman tangan kanan. */
	public static void item(AbstractClientPlayer player, PoseStack pose, float partial) {
		State s = STATES.get(player);
		if (s == null || !upright(player)) {
			return;
		}
		float time = time(s, player, partial);
		float[] turn = blend(s, Part.ITEM, time, weight(s, time), 0, 0, 0);
		if (turn[0] != 0) {
			pose.mulPose(Axis.XP.rotationDegrees(-turn[0]));
		}
	}

	/** Dari mata pemain: tangan mengikuti lengan yang sama, dikecilkan supaya tetap di layar. */
	public static void firstPerson(AbstractClientPlayer player, PoseStack pose, float partial, boolean right) {
		State s = STATES.get(player);
		float time = s == null ? 0 : time(s, player, partial), moving = s == null ? 0 : weight(s, time);
		float[] arm = moving <= 0 ? null : s.clip.at(right ? Part.RIGHT_ARM : Part.LEFT_ARM, Math.min(time, s.clip.length));
		if (arm == null) {
			return;
		}
		float up = Math.clamp((-arm[0] - 60) / 90, -1, 1.3f) * moving, side = Math.clamp(arm[1] / 80, -1, 1) * moving;
		pose.translate(side * 0.38f - (right ? 0.12f : -0.12f) * moving, up * 0.22f, -0.12f * moving);
		pose.mulPose(Axis.YP.rotationDegrees(-side * 38));
		pose.mulPose(Axis.ZP.rotationDegrees(-side * 30));
		pose.mulPose(Axis.XP.rotationDegrees(up * 40));
	}
}
