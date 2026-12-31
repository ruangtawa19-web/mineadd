package com.mineadd.client.vista;

import com.mineadd.Mineadd;
import com.mineadd.client.cutscene.CutsceneCamera;
import com.mineadd.net.VistaReadyPayload;
import com.mineadd.vista.Places;
import com.mineadd.vista.Relief;
import com.mineadd.vista.Vista;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mineadd.client.render.LiveTexture;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.pipeline.BindGroupLayout;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.pipeline.UniformType;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderPassRenderContext;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.attribute.EnvironmentAttributes;
import java.util.ArrayList;
import java.util.List;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.util.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

/**
 * Cakrawala dunia desa dan kerajaan, sampai belasan ribu blok. Bentuknya dihitung sekali di latar belakang dari rumus yang sama dengan
 * yang dipakai server, disimpan di kartu grafis, lalu digambar di belakang dunia sungguhan. Jarak pandang pemain tidak perlu dinaikkan.
 */
public final class Horizon {
	/** Kabut tipis dari jarak ini sampai jarak ini, untuk tanah sungguhan maupun yang jauh, supaya sambungannya tidak terlihat. */
	public static final float HAZE_START = 250, HAZE_END = 9500;
	/** Alas di bawah dunia sungguhan diturunkan sejauh ini. */
	private static final float UNDER = 3;
	private static final float NEAR = 0.5f, FAR = 24000;
	/** Unggahan ke kartu grafis tiap frame, supaya tidak tersendat. */
	private static final int UPLOADS = 6;

	private record Tile(GpuBuffer buffer, int indices, AABB bounds) {}

	private static final RenderPipeline PIPELINE = RenderPipeline.builder()
			.withLocation(Mineadd.id("pipeline/horizon"))
			.withVertexShader(Mineadd.id("core/horizon"))
			.withFragmentShader(Mineadd.id("core/horizon"))
			.withBindGroupLayout(BindGroupLayouts.PROJECTION)
			.withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
			.withBindGroupLayout(BindGroupLayouts.FOG)
			.withBindGroupLayout(BindGroupLayout.builder().withUniform("Drawn", UniformType.COMBINED_IMAGE_SAMPLER).build())
			.withVertexBinding(0, DefaultVertexFormat.POSITION_COLOR)
			.withPrimitiveTopology(PrimitiveTopology.QUADS)
			.withColorTargetState(ColorTargetState.DEFAULT)
			.withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, true))
			.build();
	private static final List<Tile> TILES = new ArrayList<>();
	private static final Queue<HorizonMesh.Part> INCOMING = new ConcurrentLinkedQueue<>();
	private static AtomicBoolean stop = new AtomicBoolean();
	private static final AtomicInteger PENDING = new AtomicInteger();
	/** Titik nol koordinat yang disimpan di kartu grafis. null = belum ada cakrawala. */
	private static BlockPos anchor;
	/** Satu titik per potongan dunia, 255 = sudah digambar Minecraft sendiri, jadi cakrawala di situ dilewati. */
	private static final int MASK = 64;
	private static LiveTexture mask;
	private static ChunkPos maskCorner = ChunkPos.ZERO;
	private static int calm;
	public static int quads, drawn, drawnChunks;

	private Horizon() {}

	public static void register() {
		LevelRenderEvents.BEFORE_RENDER_PASS.register(context -> {
			if (anchor != null && isActive()) {
				upload();
			}
		});
		// Sesudah tanah sungguhan, supaya yang tertutup tidak ikut dihitung; sebelum langit ditempel di bagian yang kosong
		LevelRenderEvents.AFTER_OPAQUE_TERRAIN.register(Horizon::render);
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
		boolean settled = isBuilt() && mc.gui.screen() == null && mc.levelRenderer.hasRenderedAllSections() && mc.levelRenderer.visibleSections().size() > 40;
		calm = settled ? calm + 1 : 0;
		if (calm >= 10 && calm % 10 == 0 && CutsceneCamera.isCovered() && ClientPlayNetworking.canSend(VistaReadyPayload.TYPE)) {
			ClientPlayNetworking.send(new VistaReadyPayload());
		}
	}

	/** Catat potongan dunia yang permukaannya sudah digambar, supaya cakrawala menutup sisanya tanpa lubang dan tanpa tumpang tindih. */
	private static void markDrawn(Minecraft mc) {
		if (mask == null) {
			mask = new LiveTexture(Mineadd.id("horizon_drawn"), new NativeImage(MASK, MASK, true));
		}
		ChunkPos at = ChunkPos.containing(mc.gameRenderer.mainCamera().blockPosition());
		int reach = Math.min(mc.options.getEffectiveRenderDistance(), MASK / 2 - 1);
		drawnChunks = 0;
		maskCorner = new ChunkPos(at.x() - MASK / 2, at.z() - MASK / 2);
		for (int x = 0; x < MASK; x++) {
			for (int z = 0; z < MASK; z++) {
				boolean near = Math.max(Math.abs(x - MASK / 2), Math.abs(z - MASK / 2)) <= reach;
				boolean done = near && isDrawn(mc, maskCorner.x() + x, maskCorner.z() + z);
				mask.pixels().setPixel(x, z, done ? -1 : 0);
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
		long fade = Util.toMillis(mc.options.chunkSectionFadeInTime().get());
		for (int i = 0; i < 5; i++) {
			int x = cx * 16 + (i == 4 ? 8 : i % 2 * 15), z = cz * 16 + (i == 4 ? 8 : i / 2 * 15);
			if (!mc.levelRenderer.isSectionCompiledAndVisible(new BlockPos(x, mc.level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1, z), fade)) {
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
			int points = part.mesh().drawState().vertexCount(), indices = part.mesh().drawState().indexCount();
			quads += points / 4;
			GpuBuffer buffer = RenderSystem.getDevice().createBuffer(() -> "Cakrawala", GpuBuffer.USAGE_VERTEX, part.mesh().vertexBuffer());
			part.close();
			RenderSystem.getSequentialBuffer(PrimitiveTopology.QUADS).getBuffer(indices); // dibesarkan sekarang, tidak boleh di tengah menggambar
			TILES.add(new Tile(buffer, indices, part.bounds()));
		}
	}

	private static void render(LevelRenderPassRenderContext context) {
		if (anchor == null || !isActive() || TILES.isEmpty() || mask == null || shaderPackInUse()) {
			return;
		}
		Minecraft mc = Minecraft.getInstance();
		CameraRenderState camera = context.levelState().cameraRenderState;
		Vec3 eye = camera.pos;
		// Sedikit lebih lebar dari layar, karena goyangan langkah tidak ikut dihitung di sini
		Matrix4f wide = new Matrix4f().perspective((float) Math.toRadians(Math.min(mc.gameRenderer.mainCamera().getFov() + 8, 150)),
				(float) mc.getWindow().getWidth() / Math.max(1, mc.getWindow().getHeight()), NEAR, FAR, false);
		Frustum frustum = new Frustum(camera.viewRotationMatrix, wide);
		frustum.prepare(eye.x, eye.y, eye.z);
		float daylight = mc.gameRenderer.mainCamera().attributeProbe().getValue(EnvironmentAttributes.SKY_LIGHT_FACTOR, 1) * 0.95f + 0.05f;
		GpuBufferSlice land = place(eye, daylight, 0), under = place(eye, daylight, UNDER);
		RenderPass pass = context.renderPass();
		pass.pushDebugGroup(() -> "Cakrawala");
		pass.setPipeline(RenderSystem.getCompiledPipeline(PIPELINE, pass.activeSubpass()));
		RenderSystem.bindDefaultUniforms(pass);
		pass.setUniform("Drawn", mask.view(), mask.sampler());
		RenderSystem.AutoStorageIndexBuffer order = RenderSystem.getSequentialBuffer(PrimitiveTopology.QUADS);
		pass.setIndexBuffer(order.getBuffer(), order.type());
		drawn = 0;
		// Minecraft kadang melewatkan bagian yang sebenarnya terlihat. Alas yang sedikit lebih rendah menutup lubangnya dan tidak pernah
		// menonjol di atas dunia sungguhan.
		double reach = mc.options.getEffectiveRenderDistance() * 16 + 16;
		AABB close = new AABB(eye.x - reach, -64, eye.z - reach, eye.x + reach, 400, eye.z + reach);
		draw(pass, land, frustum, null);
		draw(pass, under, frustum, close);
		pass.popDebugGroup();
	}

	private static void draw(RenderPass pass, GpuBufferSlice where, Frustum frustum, AABB only) {
		pass.setUniform("DynamicTransforms", where);
		for (Tile tile : TILES) {
			if ((only == null || tile.bounds.intersects(only)) && frustum.isVisible(tile.bounds)) {
				pass.setVertexBuffer(0, tile.buffer.slice());
				pass.drawIndexed(tile.indices, 1, 0, 0, 0);
				drawn++;
			}
		}
	}

	/** Warna pengali bawaan dipinjam untuk: terang siang, tanda alas, dan sudut peta potongan dunia. */
	private static GpuBufferSlice place(Vec3 eye, float daylight, float under) {
		return RenderSystem.getDynamicUniforms().writeTransform(RenderSystem.getModelViewMatrixCopy(),
				new Vector4f(daylight, under > 0 ? 1 : 0, (float) (eye.x - maskCorner.getMinBlockX()), (float) (eye.z - maskCorner.getMinBlockZ())),
				new Vector3f((float) (anchor.getX() - eye.x), (float) (anchor.getY() - eye.y - under), (float) (anchor.getZ() - eye.z)), new Matrix4f());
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
