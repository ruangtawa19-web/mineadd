package com.mineadd.client.vista;

import com.mineadd.Mineadd;
import com.mineadd.client.cutscene.CutsceneCamera;
import com.mineadd.net.VistaReadyPayload;
import com.mineadd.vista.Places;
import com.mineadd.vista.Relief;
import com.mineadd.vista.Vista;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexBuffer;
import java.util.ArrayList;
import java.util.List;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.CoreShaderRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.DimensionRenderingRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.util.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;

/**
 * Cakrawala dunia desa dan kerajaan, sampai belasan ribu blok. Bentuknya dihitung sekali di latar belakang dari rumus yang sama dengan
 * yang dipakai server, disimpan di kartu grafis, lalu digambar sebelum dunia sungguhan. Jarak pandang pemain tidak perlu dinaikkan.
 */
public final class Horizon {
	/** Kabut tipis dari jarak ini sampai jarak ini, untuk tanah sungguhan maupun yang jauh, supaya sambungannya tidak terlihat. */
	public static final float HAZE_START = 250, HAZE_END = 9500;
	private static final float CLOUDS = 352;
	/** Alas di bawah dunia sungguhan diturunkan sejauh ini. */
	private static final float UNDER = 3;
	private static final float NEAR = 0.5f, FAR = 24000;
	/** Unggahan ke kartu grafis tiap frame, supaya tidak tersendat. */
	private static final int UPLOADS = 6;

	private record Tile(VertexBuffer buffer, AABB bounds) {}

	private static ShaderInstance shader;
	private static final List<Tile> TILES = new ArrayList<>();
	private static final Queue<HorizonMesh.Part> INCOMING = new ConcurrentLinkedQueue<>();
	private static AtomicBoolean stop = new AtomicBoolean();
	private static final AtomicInteger PENDING = new AtomicInteger();
	/** Titik nol koordinat yang disimpan di kartu grafis. null = belum ada cakrawala. */
	private static BlockPos anchor;
	/** Satu titik per potongan dunia, 255 = sudah digambar Minecraft sendiri, jadi cakrawala di situ dilewati. */
	private static final int MASK = 64;
	private static DynamicTexture mask;
	private static ChunkPos maskCorner = ChunkPos.ZERO;
	private static int calm;
	public static int quads, drawn, drawnChunks;

	private Horizon() {}

	public static void register() {
		CoreShaderRegistrationCallback.EVENT.register(context -> context.register(Mineadd.id("horizon"), DefaultVertexFormat.POSITION_COLOR, s -> shader = s));
		WorldRenderEvents.AFTER_SETUP.register(Horizon::render);
		// Langit Overworld dengan awan di atas menara dan kamera penutup
		DimensionRenderingRegistry.registerDimensionEffects(Mineadd.id("horizon"), new DimensionSpecialEffects(CLOUDS, true, DimensionSpecialEffects.SkyType.NORMAL, false, false) {
			@Override
			public Vec3 getBrightnessDependentFogColor(Vec3 color, float light) {
				return color.multiply(light * 0.94f + 0.06f, light * 0.94f + 0.06f, light * 0.91f + 0.09f);
			}

			@Override
			public boolean isFoggyAt(int x, int z) {
				return false;
			}
		});
	}

	private static boolean isHere(Minecraft mc) {
		return mc.level != null && mc.player != null && Vista.isInside(mc.level);
	}

	/** Kamera ada di dunia ini, jadi kabut dan langitnya diatur di sini. */
	public static boolean isActive() {
		return isHere(Minecraft.getInstance());
	}

	/** Seluruh cakrawala sudah ada di kartu grafis. */
	public static boolean isBuilt() {
		return anchor != null && PENDING.get() == 0 && INCOMING.isEmpty();
	}

	public static void tick(Minecraft mc) {
		if (!isHere(mc)) {
			clear();
			return;
		}
		// Cuaca ikut Overworld; di sini selalu cerah
		mc.level.setRainLevel(0);
		mc.level.setThunderLevel(0);
		BlockPos near = mc.player.blockPosition().distSqr(Relief.HAMLET) < mc.player.blockPosition().distSqr(Relief.VILLAGE) ? Relief.HAMLET : Relief.VILLAGE;
		if (!near.equals(anchor)) {
			clear();
			anchor = near;
			build(mc);
		}
		if (mc.level.getGameTime() % 4 == 0) {
			markDrawn(mc);
		}
		boolean settled = isBuilt() && mc.gui.screen() == null && mc.levelRenderer.hasRenderedAllSections() && mc.levelRenderer.countRenderedSections() > 40;
		calm = settled ? calm + 1 : 0;
		if (calm >= 10 && calm % 10 == 0 && CutsceneCamera.isCovered() && ClientPlayNetworking.canSend(VistaReadyPayload.TYPE)) {
			ClientPlayNetworking.send(new VistaReadyPayload());
		}
	}

	/** Catat potongan dunia yang permukaannya sudah digambar, supaya cakrawala menutup sisanya tanpa lubang dan tanpa tumpang tindih. */
	private static void markDrawn(Minecraft mc) {
		if (mask == null) {
			mask = new DynamicTexture(MASK, MASK, false);
		}
		ChunkPos at = new ChunkPos(mc.gameRenderer.mainCamera().blockPosition());
		int reach = Math.min(mc.options.getEffectiveRenderDistance(), MASK / 2 - 1);
		drawnChunks = 0;
		maskCorner = new ChunkPos(at.x - MASK / 2, at.z - MASK / 2);
		for (int x = 0; x < MASK; x++) {
			for (int z = 0; z < MASK; z++) {
				boolean near = Math.max(Math.abs(x - MASK / 2), Math.abs(z - MASK / 2)) <= reach;
				boolean done = near && isDrawn(mc, maskCorner.x + x, maskCorner.z + z);
				mask.getPixels().setPixelRGBA(x, z, done ? -1 : 0);
				drawnChunks += done ? 1 : 0;
			}
		}
		mask.upload();
	}

	/** Permukaan di tengah dan keempat sudut potongan ini sudah jadi. */
	private static boolean isDrawn(Minecraft mc, int cx, int cz) {
		if (!mc.level.getChunkSource().hasChunk(cx, cz)) {
			return false;
		}
		for (int i = 0; i < 5; i++) {
			int x = cx * 16 + (i == 4 ? 8 : i % 2 * 15), z = cz * 16 + (i == 4 ? 8 : i / 2 * 15);
			if (!mc.levelRenderer.isSectionCompiled(new BlockPos(x, mc.level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1, z))) {
				return false;
			}
		}
		return true;
	}

	private static void build(Minecraft mc) {
		AtomicBoolean cancelled = stop;
		BlockTint tint = new BlockTint(mc.level.getBiome(anchor).value());
		BlockPos origin = anchor;
		List<Runnable> jobs = new ArrayList<>();
		HorizonMesh mesh = new HorizonMesh(tint, origin, part -> {
			if (cancelled.get()) {
				part.close();
			} else {
				INCOMING.add(part);
			}
		});
		mesh.land(origin == Relief.HAMLET ? List.of(Relief.HAMLET) : List.of(Relief.VILLAGE, Relief.KINGDOM), jobs);
		for (Places place : Places.values()) {
			if (origin == Relief.HAMLET == (place == Places.HAMLET)) {
				jobs.add(() -> mesh.buildings(place));
			}
		}
		PENDING.set(jobs.size());
		for (Runnable job : jobs) {
			Util.backgroundExecutor().execute(() -> {
				try {
					if (!cancelled.get()) {
						job.run();
					}
				} catch (RuntimeException e) {
					Mineadd.LOG.error("Cakrawala gagal dibuat sebagian", e);
				} finally {
					if (!cancelled.get()) {
						PENDING.decrementAndGet();
					}
				}
			});
		}
	}

	public static void clear() {
		if (anchor == null) {
			return;
		}
		stop.set(true);
		stop = new AtomicBoolean();
		PENDING.set(0);
		for (HorizonMesh.Part part; (part = INCOMING.poll()) != null; ) {
			part.close();
		}
		TILES.forEach(t -> t.buffer.close());
		TILES.clear();
		anchor = null;
		quads = 0;
		calm = 0;
	}

	private static void upload() {
		for (int i = 0; i < (CutsceneCamera.isCovered() ? UPLOADS * 6 : UPLOADS); i++) {
			HorizonMesh.Part part = INCOMING.poll();
			if (part == null) {
				return;
			}
			quads += part.mesh().drawState().vertexCount() / 4;
			VertexBuffer buffer = new VertexBuffer(VertexBuffer.Usage.STATIC);
			buffer.bind();
			buffer.upload(part.mesh()); // sekaligus menutup mesh
			part.memory().close();
			VertexBuffer.unbind();
			TILES.add(new Tile(buffer, part.bounds()));
		}
	}

	private static void render(WorldRenderContext context) {
		if (anchor == null || shader == null || !isActive()) {
			return;
		}
		upload();
		if (TILES.isEmpty() || mask == null || shaderPackInUse()) {
			return;
		}
		Vec3 eye = context.camera().getPosition();
		Matrix4f view = context.positionMatrix(), projection = reach(context.projectionMatrix());
		Frustum frustum = new Frustum(view, projection);
		frustum.prepare(eye.x, eye.y, eye.z);
		RenderSystem.enableDepthTest();
		RenderSystem.depthMask(true);
		RenderSystem.depthFunc(GL11.GL_LEQUAL);
		RenderSystem.disableBlend();
		RenderSystem.enableCull();
		RenderSystem.setShader(() -> shader);
		RenderSystem.setShaderFogStart(HAZE_START);
		RenderSystem.setShaderFogEnd(HAZE_END);
		shader.setSampler("Drawn", mask);
		shader.safeGetUniform("DrawnCorner").set((float) (eye.x - maskCorner.getMinBlockX()), (float) (eye.z - maskCorner.getMinBlockZ()));
		shader.safeGetUniform("Daylight").set(context.world().getSkyDarken(1) * 0.95f + 0.05f);
		drawn = 0;
		// Minecraft kadang melewatkan bagian yang sebenarnya terlihat. Alas yang sedikit lebih rendah menutup lubangnya dan tidak pernah
		// menonjol di atas dunia sungguhan.
		double reach = Minecraft.getInstance().options.getEffectiveRenderDistance() * 16 + 16;
		AABB close = new AABB(eye.x - reach, -64, eye.z - reach, eye.x + reach, 400, eye.z + reach);
		for (Tile tile : TILES) {
			if (frustum.isVisible(tile.bounds)) {
				draw(tile, view, projection, eye, 0);
				if (tile.bounds.intersects(close)) {
					draw(tile, view, projection, eye, UNDER);
				}
			}
		}
		VertexBuffer.unbind();
		// Dunia sungguhan selalu digambar di atasnya
		RenderSystem.clearDepth(1);
		RenderSystem.clear(GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);
	}

	private static void draw(Tile tile, Matrix4f view, Matrix4f projection, Vec3 eye, float under) {
		shader.safeGetUniform("Under").set(under > 0 ? 1f : 0f);
		shader.safeGetUniform("ChunkOffset").set((float) (anchor.getX() - eye.x), (float) (anchor.getY() - eye.y - under), (float) (anchor.getZ() - eye.z));
		tile.buffer.bind();
		tile.buffer.drawWithShader(view, projection, shader);
		drawn++;
	}

	/** Proyeksi yang sama, tapi batas jauhnya cukup untuk seluruh cakrawala. */
	private static Matrix4f reach(Matrix4f from) {
		// Baris z lama: z' = A z + B, w = -z. Pemetaan z' lama ke yang baru: a z' + b w
		float oldFar = Math.max(1, Minecraft.getInstance().gameRenderer.getDepthFar()), oldNear = 0.05f;
		float a0 = -(oldFar + oldNear) / (oldFar - oldNear), b0 = -2 * oldFar * oldNear / (oldFar - oldNear);
		float a1 = -(FAR + NEAR) / (FAR - NEAR), b1 = -2 * FAR * NEAR / (FAR - NEAR);
		float scale = b1 / b0;
		return new Matrix4f().m22(scale).m32(scale * a0 - a1).mul(from);
	}

	private static Boolean iris;

	/** Shader Iris menggambar dengan caranya sendiri; di sana cakrawala dimatikan daripada merusak langitnya. */
	private static boolean shaderPackInUse() {
		if (iris == null) {
			iris = FabricLoader.getInstance().isModLoaded("iris");
		}
		return iris && IrisCheck.isOn();
	}
}
