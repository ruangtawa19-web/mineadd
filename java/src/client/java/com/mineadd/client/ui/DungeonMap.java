package com.mineadd.client.ui;

import com.mineadd.Mineadd;
import com.mineadd.hydra.HydraFloors;
import com.mineadd.dungeon.Prologue;
import com.mineadd.hydra.MapGrid;
import com.mineadd.net.MapPayload;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.List;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.glfw.GLFW;

/** Peta kecil dungeon seratus lantai (kiri atas) dan gua delapan lantai (kanan atas), dengan panah yang mengikuti lorong ke tujuannya. */
public final class DungeonMap {
	public static final KeyMapping OPEN = new KeyMapping("key.mineadd.map", GLFW.GLFW_KEY_M, VitalsHud.CATEGORY);
	private static final Identifier TEXTURE = Mineadd.id("dungeon_map"), PANEL = Mineadd.id("panel"), POINTER = Mineadd.id("map/pointer"),
			PLAYER = Mineadd.id("map/player"), MATE = Mineadd.id("map/mate"), BOSS = Mineadd.id("map/boss"), EXIT = Mineadd.id("map/exit"), START = Mineadd.id("map/start");
	private static final int SIZE = 74, EDGE = 6, WIDTH = SIZE + EDGE * 2, GOLD = 0xFFE9C46A, TEXT = 0xFFE6E8F0;
	/** Panahnya menunjuk titik sejauh ini di jalannya, supaya tidak menembus tikungan. */
	private static final int AHEAD = 20;
	private static final float ZOOM = 0.42f;

	private static MapPayload map;
	private static MapGrid grid;
	private static BitSet explored;
	private static DynamicTexture texture;
	private static int[] far;
	/** Titik-titik jalan dari pemain ke tujuan, koordinat dunia. */
	private static final List<Vec3> path = new ArrayList<>();
	private static int length;

	private DungeonMap() {}

	public static void update(MapPayload payload) {
		clear();
		map = payload;
		grid = new MapGrid(payload.size(), payload.cells());
		explored = BitSet.valueOf(payload.explored());
		far = grid.distances(payload.goal().getX() - payload.centerX(), payload.goal().getZ());
		texture = new DynamicTexture(grid.width, grid.width, true);
		Minecraft.getInstance().getTextureManager().register(TEXTURE, texture);
		paint();
	}

	public static void clear() {
		if (texture != null) {
			Minecraft.getInstance().getTextureManager().release(TEXTURE);
		}
		texture = null;
		map = null;
		grid = null;
		path.clear();
	}

	/** Peta lantai tempat pemain berada, false kalau belum ada. */
	static boolean isReady(LocalPlayer player) {
		return map != null && player != null && player.level().dimension() == (map.cave() ? Prologue.DIMENSION : HydraFloors.DIMENSION)
				&& Math.abs(player.getX() - map.centerX()) < map.size() / 2.0 + (map.cave() ? 0 : 64);
	}

	static MapPayload map() {
		return map;
	}

	static int length() {
		return length;
	}

	public static void tick(Minecraft mc) {
		while (OPEN.consumeClick()) {
			if (isReady(mc.player) && mc.screen == null) {
				mc.setScreen(new MapScreen());
			}
		}
		if (!isReady(mc.player) || mc.player.tickCount % 5 != 0) {
			return;
		}
		double x = mc.player.getX() - map.centerX(), z = mc.player.getZ();
		if (grid.explore(explored, x, z)) {
			paint();
		}
		path.clear();
		length = 0;
		if (isWithBoss() && map.floor() == HydraFloors.LAIR) {
			return;
		}
		int at = grid.nearest(x, z);
		if (at < 0 || far[at] < 0) {
			return;
		}
		for (int step = 0; step < 8000; step++) {
			path.add(new Vec3(map.centerX() + grid.local(at % grid.width), 0, grid.local(at / grid.width)));
			int next = grid.next(far, at);
			if (next == at) {
				break;
			}
			length += Math.round(grid.cell * (next % grid.width != at % grid.width && next / grid.width != at / grid.width ? 1.41f : 1));
			at = next;
		}
	}

	/** Warna tiap petak: lantai memakai warna zona, tepi dinding terang, yang belum dijelajahi kosong. */
	private static void paint() {
		int rgb = map.color();
		for (int z = 0; z < grid.width; z++) {
			for (int x = 0; x < grid.width; x++) {
				int color = 0;
				if (grid.isExplored(explored, x, z)) {
					boolean open = grid.isOpen(x, z);
					if (open) {
						color = grid.cells[z * grid.width + x] == MapGrid.POOL ? 0xFF2E7FA8 : shade(rgb, 0.36f);
					} else if (grid.isOpen(x + 1, z) || grid.isOpen(x - 1, z) || grid.isOpen(x, z + 1) || grid.isOpen(x, z - 1)) {
						color = shade(rgb, 0.92f);
					} else {
						color = 0xFF14161F;
					}
				}
				// Gambar Minecraft menyimpan warnanya terbalik: alfa, biru, hijau, merah
				texture.getPixels().setPixelRGBA(x, z, color & 0xFF00FF00 | (color & 0xFF) << 16 | color >> 16 & 0xFF);
			}
		}
		texture.upload();
	}

	private static int shade(int rgb, float by) {
		return 0xFF000000 | (int) ((rgb >> 16 & 255) * by) << 16 | (int) ((rgb >> 8 & 255) * by) << 8 | (int) ((rgb & 255) * by);
	}

	/** Pemain sudah melewati gerbang ruang bos. */
	private static boolean isWithBoss() {
		Player player = Minecraft.getInstance().player;
		return map.boss() && map.gates().stream().allMatch(gate -> flat(gate, player.getX(), player.getZ()) > 6
				&& flat(map.goal(), player.getX(), player.getZ()) < flat(map.goal(), gate.getX(), gate.getZ()));
	}

	private static double flat(BlockPos at, double x, double z) {
		return Math.hypot(at.getX() - x, at.getZ() - z);
	}

	/** Lebar di kanan atas yang dipakai peta kecil, supaya ikon efek bergeser. */
	public static int rightSide() {
		return isReady(Minecraft.getInstance().player) && map.cave() ? WIDTH + 5 : 0;
	}

	static Component goal() {
		return Component.translatable(map.boss() && !isWithBoss() ? "mineadd.map.boss" : map.goalName());
	}

	public static void render(GuiGraphicsExtractor g, float partial) {
		Minecraft mc = Minecraft.getInstance();
		if (!isReady(mc.player) || mc.options.hideGui || mc.getDebugOverlay().showDebugScreen() || mc.screen instanceof MapScreen) {
			return;
		}
		// Di gua, sudut kiri sudah dipakai daftar rombongan
		int x = map.cave() ? g.guiWidth() - WIDTH - 5 : 5, y = map.cave() ? DungeonHud.objectiveBottom() + 2 : 5;
		g.blitSprite(PANEL, x, y, WIDTH, WIDTH);
		double px = Mth.lerp(partial, mc.player.xo, mc.player.getX()), pz = Mth.lerp(partial, mc.player.zo, mc.player.getZ());
		draw(g, x + EDGE, y + EDGE, SIZE, SIZE, px, pz, ZOOM, partial);

		if (isWithBoss() && map.floor() == HydraFloors.LAIR) {
			return;
		}
		int row = y + WIDTH + 2;
		Font font = mc.font;
		Component far = Component.translatable("mineadd.map.far", length);
		int left = Math.min(x + 24, g.guiWidth() - 7 - Math.max(font.width(Fonts.name(goal())), font.width(far)));
		if (!path.isEmpty()) {
			Vec3 to = path.get(Math.min(path.size() - 1, Math.max(1, AHEAD / grid.cell)));
			if (length < AHEAD) {
				to = Vec3.atCenterOf(map.goal());
			}
			float turn = (float) Math.toDegrees(Math.atan2(-(to.x - px), to.z - pz)) - mc.player.getViewYRot(partial);
			icon(g, POINTER, left - 13, row + 10, 18, turn);
		}
		Fonts.outlined(g, font, Fonts.name(goal()), left, row + 9, GOLD);
		g.drawString(font, far, left, row + 12, TEXT, true);
	}

	/** Petanya, jalan, dan semua tanda. centerX dan centerZ = titik dunia di tengah kotak, zoom = piksel layar tiap blok. */
	static void draw(GuiGraphicsExtractor g, int x, int y, int w, int h, double centerX, double centerZ, float zoom, float partial) {
		Minecraft mc = Minecraft.getInstance();
		g.enableScissor(x, y, x + w, y + h);
		g.fill(x, y, x + w, y + h, 0xFF0C0D13);
		float midX = x + w / 2f, midY = y + h / 2f, scale = zoom * grid.cell;
		g.pose().pushPose();
		g.pose().translate(midX + (map.centerX() + grid.local(0) - grid.cell / 2.0 - centerX) * zoom, midY + (grid.local(0) - grid.cell / 2.0 - centerZ) * zoom, 0);
		g.pose().scale(scale, scale, 1);
		g.blit(TEXTURE, 0, 0, 0, 0, grid.width, grid.width, grid.width, grid.width);
		g.pose().popPose();

		int gap = Math.max(1, Math.round(5 / scale));
		for (int i = gap; i < path.size(); i += gap) {
			int dx = Math.round(midX + (float) (path.get(i).x - centerX) * zoom), dy = Math.round(midY + (float) (path.get(i).z - centerZ) * zoom);
			g.fill(dx - 1, dy - 1, dx + 1, dy + 1, 0xFFFFF0B0);
		}
		mark(g, START, map.start(), midX, midY, centerX, centerZ, zoom);
		if (map.floor() != HydraFloors.LAIR) {
			mark(g, EXIT, map.goal(), midX, midY, centerX, centerZ, zoom);
		}
		map.gates().forEach(p -> mark(g, BOSS, p, midX, midY, centerX, centerZ, zoom));
		for (Player p : mc.level.players()) {
			boolean self = p == mc.player;
			boolean here = !map.cave() || Math.abs(p.getY() - mc.player.getY()) < 60; // lantainya bertumpuk
			if (self || here && !p.isSpectator() && !p.isInvisible()) {
				icon(g, self ? PLAYER : MATE, midX + (float) (Mth.lerp(partial, p.xo, p.getX()) - centerX) * zoom, midY + (float) (Mth.lerp(partial, p.zo, p.getZ()) - centerZ) * zoom, 9, p.getViewYRot(partial) + 180);
			}
		}
		g.disableScissor();
	}

	private static void mark(GuiGraphicsExtractor g, Identifier sprite, BlockPos at, float midX, float midY, double centerX, double centerZ, float zoom) {
		icon(g, sprite, midX + (float) (at.getX() + 0.5 - centerX) * zoom, midY + (float) (at.getZ() + 0.5 - centerZ) * zoom, 9, 0);
	}

	/** Gambar persegi berpusat di titik ini, diputar searah jarum jam. */
	private static void icon(GuiGraphicsExtractor g, Identifier sprite, float x, float y, int size, float degrees) {
		g.pose().pushPose();
		g.pose().translate(x, y, 0);
		g.pose().mulPose(Axis.ZP.rotationDegrees(degrees));
		g.pose().translate(-size / 2f, -size / 2f, 0);
		g.blitSprite(sprite, 0, 0, size, size);
		g.pose().popPose();
	}
}
