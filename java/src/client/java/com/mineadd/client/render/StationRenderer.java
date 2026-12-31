package com.mineadd.client.render;

import com.mineadd.Mineadd;
import com.mineadd.client.anim.PlayerMoves;
import com.mineadd.client.cutscene.BlockCamera;
import com.mineadd.cooking.CookingStationBlock;
import com.mineadd.cooking.CookingStationBlockEntity;
import com.mineadd.cooking.Kitchen;
import com.mineadd.cooking.Method;
import com.mineadd.cooking.Tool;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.entity.state.ArmedEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * Isi stasiun masak dan jalannya masakan: bahan yang benar-benar ada di slotnya dipotong, dimasukkan satu per satu, dimasak, lalu disajikan.
 * Tahapnya dihitung dari kemajuan memasak, jadi selalu selesai tepat bersama masakannya. Pemain yang memasak ikut bergerak selama masih di dekatnya.
 * Semua letak dalam piksel model yang menghadap utara.
 */
public class StationRenderer implements BlockEntityRenderer<CookingStationBlockEntity, StationRenderer.State> {
	private static final ExtraBlock KNIFE = extra("knife"), POT = extra("pot"), WOK = extra("wok"), WOK_ON = extra("wok_on"), STEAMER = extra("steamer"), LID = extra("lid"), LADLE = new ExtraBlock(Mineadd.id("block/cooking_pot_ladle"));
	/** Akhir tiap tahap dalam kemajuan memasak. Memotong saja tidak punya tahap memasukkan dan memasak. */
	private static final float CHOPPED = 0.3f, IN = 0.45f, COOKED = 0.85f;
	private static final double REACH = 4.5;
	private static final float STOVE_X = 12, STOVE_Z = 6.8f, BOARD_X = 4, BOARD_Z = 5;
	/** Lamanya alat berpindah dari gantungannya ke api, dalam milidetik. */
	private static final float MOVE = 500;

	private enum Stage {
		IDLE(null), WAIT("cook_wait"), CHOP("cook_chop"), PUT("cook_put"), WORK("cook_stir"), PLATE("cook_plate");

		final String move;

		Stage(String move) {
			this.move = move;
		}
	}

	/** Alat yang sedang di atas api, dan sejauh mana perpindahannya. */
	private static final class Shift {
		Method method = Method.BOIL;
		float at;
		long seen;
	}

	private static final Map<CookingStationBlockEntity, Shift> SHIFTS = new WeakHashMap<>();
	/** Pemain yang sedang memasak: tangannya memegang pisau, atau kosong kalau null. */
	private static final Map<AbstractClientPlayer, Hands> HANDS = new WeakHashMap<>();

	private record Hands(ItemStack held, int until) {}

	private final ItemModelResolver items;

	static final class State extends BlockEntityRenderState {
		final List<ItemStackRenderState> parts = new ArrayList<>();
		final ItemStackRenderState result = new ItemStackRenderState();
		Stage stage = Stage.IDLE;
		Method method = Method.BOIL, moved = Method.BOIL;
		float turn, progress, time, shift;
		boolean knife, board, pot, wok, steamer, grill;
	}

	private StationRenderer(BlockEntityRendererProvider.Context context) {
		items = context.itemModelResolver();
	}

	private static ExtraBlock extra(String name) {
		return new ExtraBlock(Mineadd.id("block/cooking_station_" + name));
	}

	public static void register() {
		Registry.register(BuiltInClientRegistries.BLOCK_ENTITY_RENDERER, BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(Kitchen.STATION_ENTITY), (BlockEntityRendererProvider<CookingStationBlockEntity, StationRenderer.State>) StationRenderer::new);
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	private static Stage stage(CookingStationBlockEntity station, float progress) {
		if (!station.cooking()) {
			return Stage.IDLE;
		}
		if (station.state() == CookingStationBlockEntity.State.HEATING) {
			return Stage.WAIT;
		}
		if (station.method() == Method.CUT) {
			return progress < COOKED ? Stage.CHOP : Stage.PLATE;
		}
		return progress < CHOPPED ? Stage.CHOP : progress < IN ? Stage.PUT : progress < COOKED ? Stage.WORK : Stage.PLATE;
	}

	@Override
	public void extractRenderState(CookingStationBlockEntity station, State state, float partial, Vec3 camera, ModelFeatureRenderer.CrumblingOverlay breaking) {
		BlockEntityRenderer.super.extractRenderState(station, state, partial, camera, breaking);
		var block = station.getBlockState();
		state.turn = -(block.getValue(CookingStationBlock.FACING).toYRot() + 180);
		state.knife = block.getValue(Tool.KNIFE.placed);
		state.board = block.getValue(Tool.BOARD.placed);
		state.pot = block.getValue(Tool.POT.placed);
		state.wok = block.getValue(Tool.WOK.placed);
		state.steamer = block.getValue(Tool.STEAMER.placed);
		state.grill = block.getValue(Tool.GRILL.placed);
		state.method = station.method();
		state.progress = station.cooking() ? station.shownProgress(partial) : 0;
		state.stage = stage(station, state.progress);
		state.time = (station.getLevel().getGameTime() % 24000) + partial;
		shift(station, state);
		state.parts.clear();
		for (ItemStack stack : station.grid()) {
			if (!stack.isEmpty()) {
				ItemStackRenderState item = new ItemStackRenderState();
				items.updateForTopItem(item, stack, ItemDisplayContext.FIXED, station.getLevel(), null, state.parts.size());
				state.parts.add(item);
			}
		}
		ItemStack result = station.result();
		if (result.isEmpty() && state.stage == Stage.PLATE && station.plan() != null) {
			result = station.plan().dish();
		}
		state.result.clear();
		if (!result.isEmpty()) {
			items.updateForTopItem(state.result, result, ItemDisplayContext.FIXED, station.getLevel(), null, 0);
		}
		cook(station, state);
	}

	private static void shift(CookingStationBlockEntity station, State state) {
		Shift shift = SHIFTS.computeIfAbsent(station, s -> new Shift());
		long now = Util.getMillis();
		float step = Math.min(100, now - shift.seen) / MOVE;
		shift.seen = now;
		boolean on = station.cooking() && state.method.hot();
		if (shift.at == 0 && on) {
			shift.method = state.method;
		}
		shift.at = Math.clamp(shift.at + (on && shift.method == state.method ? step : -step), 0, 1);
		state.moved = shift.method;
		state.shift = shift.at * shift.at * (3 - 2 * shift.at);
	}

	/** Gerakan pemain yang membuka stasiunnya. Kalau sudah jauh, gerakannya berhenti sendiri dan masakannya tetap jalan. */
	private static void cook(CookingStationBlockEntity station, State state) {
		if (state.stage == Stage.IDLE || station.cook() == 0 || !(station.getLevel().getEntity(station.cook()) instanceof AbstractClientPlayer player)) {
			return;
		}
		Vec3 to = Vec3.atCenterOf(station.getBlockPos()).subtract(player.position());
		if (to.horizontalDistance() > REACH) {
			return;
		}
		PlayerMoves.loop(player, state.stage == Stage.WORK && (state.method == Method.FRY || state.method == Method.GRILL) ? "cook_flip" : state.stage.move, BlockCamera.step(to));
		player.setYBodyRot((float) Math.toDegrees(Math.atan2(-to.x, to.z)));
		HANDS.put(player, new Hands(state.stage == Stage.CHOP && state.knife ? new ItemStack(Kitchen.tools().get(Tool.KNIFE.ordinal())) : ItemStack.EMPTY, player.tickCount + 2));
	}

	/** Selama memasak, senjata di tangan tidak ikut digambar; yang dipegang pisaunya. */
	public static void hands(AbstractClientPlayer player, ArmedEntityRenderState state, ItemModelResolver models) {
		Hands hands = HANDS.get(player);
		if (hands == null || player.tickCount > hands.until() || hands.until() - player.tickCount > 2) {
			return;
		}
		state.leftHandItemState.clear();
		state.rightHandItemState.clear();
		if (!hands.held().isEmpty()) {
			models.updateForLiving(state.rightHandItemState, hands.held(), ItemDisplayContext.THIRD_PERSON_RIGHT_HAND, player);
		}
	}

	@Override
	public void submit(State state, PoseStack pose, SubmitNodeCollector out, CameraRenderState camera) {
		pose.pushPose();
		pose.translate(0.5, 0, 0.5);
		pose.rotateDegrees(Axis.YP, state.turn);
		pose.translate(-0.5, 0, -0.5);
		tools(state, pose, out);
		parts(state, pose, out);
		pose.popPose();
	}

	private static void at(ExtraBlock model, State state, PoseStack pose, SubmitNodeCollector out, float x, float y, float z) {
		pose.pushPose();
		pose.translate(x / 16, y / 16, z / 16);
		model.submit(pose, out, state.lightCoords);
		pose.popPose();
	}

	/** Goyangan wajan: maju mundur seirama gerakan membalik. */
	private static float shake(State state) {
		return state.stage == Stage.WORK && state.method == Method.FRY ? 0.7f * Mth.sin(state.time * Mth.TWO_PI / 20) : 0;
	}

	private void tools(State state, PoseStack pose, SubmitNodeCollector out) {
		float k = state.shift, drop = state.grill ? 0 : -0.7f, hop = 4 * Mth.sin(Mth.PI * k);
		Method used = state.moved;
		if (state.knife && state.stage != Stage.CHOP) {
			at(KNIFE, state, pose, out, 0, 0, 0);
		}
		if (state.pot) { // minggir ke rak kalau apinya dipakai alat lain
			boolean shelf = used == Method.STEAM || !state.steamer;
			if (k == 0 || used == Method.BOIL) {
				at(POT, state, pose, out, 0, 0, 0);
			} else if (shelf) {
				at(POT, state, pose, out, -7.6f * k, -10.4f * k + hop, 0);
			} // raknya sudah dipakai kukusan: tidak ada tempat lain, jadi pancinya disimpan dulu
		}
		if (state.wok) {
			if (used == Method.FRY && k > 0.5f) {
				at(WOK_ON, state, pose, out, 0, 6 * (1 - k) + drop, 4 * (1 - k) + shake(state));
			} else {
				at(WOK, state, pose, out, 0, used == Method.FRY ? -4 * k : 0, used == Method.FRY ? -5 * k : 0);
			}
		}
		if (state.steamer) {
			float on = used == Method.STEAM ? k : 0, y = (11.1f + drop) * on + (on > 0 ? hop : 0);
			at(STEAMER, state, pose, out, 7.5f * on, y, 0.4f * on);
			// Tutupnya terbuka selama bahannya masuk dan saat disajikan
			boolean open = state.method == Method.STEAM && (state.stage == Stage.PUT || state.stage == Stage.PLATE);
			float puff = state.stage == Stage.WORK && on > 0 ? 0.25f * Math.abs(Mth.sin(state.time * 0.9f)) : 0;
			at(LID, state, pose, out, 7.5f * on, y + puff + (open ? 3 : 0), 0.4f * on + (open ? 5 : 0));
		}
		if (state.method == Method.BOIL && state.stage == Stage.WORK) {
			pose.pushPose();
			pose.translate(STOVE_X / 16, 15f / 16, STOVE_Z / 16);
			pose.rotateDegrees(Axis.YP, -state.time * 18);
			pose.scale(0.55f, 0.55f, 0.55f);
			pose.translate(-0.5, -5f / 16, -0.5);
			LADLE.submit(pose, out, state.lightCoords);
			pose.popPose();
		}
	}

	private static float surface(State state) {
		float drop = state.grill ? 0 : -0.7f;
		return switch (state.method) {
			case BOIL -> 17.95f;
			case FRY -> 14.9f + drop;
			case GRILL -> 14.3f;
			case STEAM -> 19.3f + drop;
			case CUT -> 13.9f;
		};
	}

	private static void item(ItemStackRenderState item, State state, PoseStack pose, SubmitNodeCollector out, Vec3 at, float spin, float flip, float scale) {
		if (scale <= 0) {
			return;
		}
		pose.pushPose();
		pose.translate(at.x / 16, at.y / 16, at.z / 16);
		pose.rotateDegrees(Axis.YP, spin);
		pose.rotateDegrees(Axis.XP, 90 + flip);
		pose.scale(scale, scale, scale);
		item.submit(pose, out, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
		pose.popPose();
	}

	/** Tiga potong dari satu bahan. */
	private static void pieces(ItemStackRenderState item, State state, PoseStack pose, SubmitNodeCollector out, Vec3 at, int shown, float spread, float flip, float scale) {
		for (int i = 0; i < shown; i++) {
			float angle = i * 120;
			item(item, state, pose, out, at.add(spread * Mth.cos(angle * Mth.DEG_TO_RAD), i * 0.12, spread * Mth.sin(angle * Mth.DEG_TO_RAD)), angle, flip, scale);
		}
	}

	private void parts(State state, PoseStack pose, SubmitNodeCollector out) {
		int count = state.parts.size();
		float table = state.board ? 13.85f : 13.15f, p = state.progress;
		boolean cut = state.method == Method.CUT;
		float chop = Math.clamp(p / (cut ? COOKED : CHOPPED), 0, 1) * count, put = Math.clamp((p - CHOPPED) / (IN - CHOPPED), 0, 1) * count, plate = Math.clamp((p - COOKED) / (1 - COOKED), 0, 1);
		for (int i = 0; i < count; i++) {
			ItemStackRenderState item = state.parts.get(i);
			Vec3 wait = new Vec3(1.8 + i * 1.5, table + 0.1 * i, 3), pile = new Vec3(1.8 + i * 1.5, table, 7);
			float done = Math.clamp(chop - i, 0, 1), left = 1 - Math.clamp(plate * 2, 0, 1);
			if (done <= 0) {
				item(item, state, pose, out, wait, 0, 0, 0.2f);
			} else if (done < 1) { // di tengah papan: mengecil sepotong demi sepotong
				int off = (int) (done * 3);
				item(item, state, pose, out, new Vec3(BOARD_X, table + 0.05, BOARD_Z), 0, 0, 0.3f - 0.06f * off);
				pieces(item, state, pose, out, pile, off, 0.6f, 0, 0.12f);
			} else if (cut) {
				pieces(item, state, pose, out, pile, 3, 0.6f, 0, 0.12f * left);
			} else {
				float in = Math.clamp(put - i, 0, 1);
				pan(item, state, pose, out, pile, in, i, count, left);
			}
		}
		if (state.stage == Stage.PLATE) {
			Vec3 from = cut ? new Vec3(BOARD_X, table, BOARD_Z) : new Vec3(STOVE_X, surface(state), STOVE_Z);
			float t = Math.clamp(plate * 1.6f - 0.4f, 0, 1);
			dish(state, pose, out, from.lerp(new Vec3(BOARD_X, table, BOARD_Z), t).add(0, 5 * Mth.sin(Mth.PI * t), 0), Math.clamp(plate * 2.5f, 0, 1));
		} else if (state.stage == Stage.IDLE && !state.result.isEmpty()) {
			dish(state, pose, out, new Vec3(BOARD_X, table, BOARD_Z), 1);
		}
	}

	/** Hidangannya berdiri sedikit miring, supaya gambarnya terbaca dari depan. */
	private static void dish(State state, PoseStack pose, SubmitNodeCollector out, Vec3 at, float size) {
		pose.pushPose();
		pose.translate(at.x / 16, at.y / 16 + 0.15 * size, at.z / 16);
		pose.rotateDegrees(Axis.XP, 35);
		pose.scale(0.42f * size, 0.42f * size, 0.42f * size);
		state.result.submit(pose, out, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
		pose.popPose();
	}

	/** in = sejauh mana bahan ini sudah pindah dari papan ke alatnya. */
	private static void pan(ItemStackRenderState item, State state, PoseStack pose, SubmitNodeCollector out, Vec3 pile, float in, int i, int count, float left) {
		float angle = i * 360f / count, wide = count == 1 ? 0 : 1.3f, lift = 0, flip = 0;
		boolean working = state.stage == Stage.WORK;
		if (working) {
			float beat = state.time % 20 / 20;
			switch (state.method) {
				case BOIL -> {
					angle -= state.time * 9;
					lift = 0.2f * Mth.sin(state.time * 0.35f + i * 2);
				}
				case FRY, GRILL -> { // melambung dan berbalik bersama gerakan tangannya
					float up = Math.clamp((beat - 0.35f) / 0.4f, 0, 1);
					lift = (state.method == Method.FRY ? 5 : 2.5f) * Mth.sin(Mth.PI * up);
					flip = 180 * up;
				}
				default -> { }
			}
		}
		Vec3 home = new Vec3(STOVE_X + wide * Mth.cos(angle * Mth.DEG_TO_RAD), surface(state) + lift + i * 0.05, STOVE_Z + wide * Mth.sin(angle * Mth.DEG_TO_RAD) + shake(state));
		pieces(item, state, pose, out, pile.lerp(home, in).add(0, 5 * Mth.sin(Mth.PI * in), 0), 3, 0.7f, flip, 0.13f * left);
	}
}
