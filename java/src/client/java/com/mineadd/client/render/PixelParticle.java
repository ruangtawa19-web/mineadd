package com.mineadd.client.render;

import com.mineadd.registry.ModParticles;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.client.particle.v1.FabricSpriteProvider;
import net.fabricmc.fabric.api.client.particle.v1.ParticleFactoryRegistry;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** Satu kelas untuk semua partikel Mineadd. Yang membedakan hanya gambar dan Look-nya. */
public final class PixelParticle extends TextureSheetParticle {
	/** AGE: bingkai berurutan sampai habis. LOOP: berputar terus, untuk benda yang terguling di udara. PICK: satu gambar acak. */
	private enum Frames { AGE, LOOP, PICK }

	/** HIT, SHOCK, CUT, dan SCAR menerima ukuran lewat kecepatan, lihat Fx.big. STREAK memanjang searah terbangnya. */
	private enum Shape { GRAIN, HIT, SHOCK, CUT, STREAK, SCAR }

	/**
	 * size = setengah lebar dalam blok, life dalam tick, gravity 1 = jatuh seperti pecahan blok (negatif = naik).
	 * drag = sisa kecepatan tiap tick, sway = goyangan ke samping, kick = lompatan awal, lit = menyala di tempat gelap.
	 */
	private record Look(Shape shape, Frames frames, float size, int life, float gravity, float drag, float sway, float kick, boolean spin, boolean lit) {
		static Look grain(Frames frames, float size, int life, float gravity, float drag) {
			return new Look(Shape.GRAIN, frames, size, life, gravity, drag, 0, 0, false, true);
		}

		static Look big(Shape shape, int life, boolean lit) {
			return new Look(shape, Frames.AGE, 1, life, 0, 1, 0, 0, false, lit);
		}

		Look sways(float amount) {
			return new Look(shape, frames, size, life, gravity, drag, amount, kick, spin, lit);
		}

		/** Terlempar lalu memantul di lantai. */
		Look thrown(float amount) {
			return new Look(shape, frames, size, life, gravity, drag, sway, amount, true, lit);
		}

		Look unlit() {
			return new Look(shape, frames, size, life, gravity, drag, sway, kick, spin, false);
		}
	}

	private static final Map<String, Look> LOOKS = Map.ofEntries(
			Map.entry("arcane", Look.grain(Frames.AGE, 0.17f, 16, 0, 0.86f)),
			Map.entry("rune", Look.grain(Frames.PICK, 0.17f, 28, -0.04f, 0.88f)),
			Map.entry("ember", Look.grain(Frames.AGE, 0.2f, 16, -0.1f, 0.88f)),
			Map.entry("cinder", Look.grain(Frames.AGE, 0.12f, 30, 0.8f, 0.97f).thrown(0.3f)),
			Map.entry("wisp", Look.grain(Frames.AGE, 0.24f, 24, -0.08f, 0.9f).sways(0.012f)),
			Map.entry("grave_hand", Look.grain(Frames.AGE, 0.6f, 26, 0, 0)),
			Map.entry("bone", Look.grain(Frames.PICK, 0.17f, 34, 0.9f, 0.97f).thrown(0.26f).unlit()),
			Map.entry("rubble", Look.grain(Frames.PICK, 0.15f, 32, 1, 0.97f).thrown(0.24f).unlit()),
			Map.entry("dust", Look.grain(Frames.AGE, 0.36f, 16, -0.03f, 0.84f).unlit()),
			Map.entry("smoke", Look.grain(Frames.AGE, 0.36f, 22, -0.06f, 0.88f)),
			Map.entry("petal", Look.grain(Frames.LOOP, 0.14f, 52, 0.06f, 0.92f).sways(0.012f)),
			Map.entry("mote", Look.grain(Frames.AGE, 0.17f, 22, -0.02f, 0.9f)),
			Map.entry("heart", Look.grain(Frames.AGE, 0.24f, 24, -0.08f, 0.88f)),
			Map.entry("spark", Look.grain(Frames.AGE, 0.2f, 8, 0, 0.8f)),
			Map.entry("feather", Look.grain(Frames.LOOP, 0.18f, 38, 0.1f, 0.9f).sways(0.015f)),
			Map.entry("flake", Look.grain(Frames.PICK, 0.14f, 38, 0.06f, 0.9f).sways(0.008f)),
			Map.entry("shard", Look.grain(Frames.PICK, 0.16f, 26, 0.8f, 0.97f).thrown(0.2f)),
			Map.entry("leaf", Look.grain(Frames.LOOP, 0.15f, 40, 0.07f, 0.92f).sways(0.014f)),
			Map.entry("spirit", Look.grain(Frames.AGE, 0.14f, 20, -0.02f, 0.88f)),
			Map.entry("fury", Look.grain(Frames.AGE, 0.2f, 15, -0.12f, 0.88f)),
			Map.entry("drop", Look.grain(Frames.PICK, 0.13f, 24, 0.9f, 0.97f).thrown(0.22f)),
			Map.entry("bubble", Look.grain(Frames.AGE, 0.16f, 22, -0.05f, 0.88f).sways(0.01f)),
			Map.entry("eye", Look.grain(Frames.AGE, 0.34f, 22, 0, 0.7f)));

	private final Look look;
	private final List<TextureAtlasSprite> sprites;
	private final float fullSize, phase;
	private float turn;

	private PixelParticle(ClientLevel level, double x, double y, double z, double dx, double dy, double dz, Look look, List<TextureAtlasSprite> sprites) {
		super(level, x, y, z);
		this.look = look;
		this.sprites = sprites;
		phase = random.nextFloat() * Mth.TWO_PI;
		gravity = look.gravity;
		friction = look.drag;
		if (look.shape == Shape.GRAIN || look.shape == Shape.STREAK) {
			xd = dx;
			yd = dy + look.kick * (0.4f + random.nextFloat() * 0.8f);
			zd = dz;
			if (look.kick > 0) {
				xd += (random.nextFloat() - 0.5f) * look.kick * 0.7f;
				zd += (random.nextFloat() - 0.5f) * look.kick * 0.7f;
			}
			fullSize = look.size * (0.75f + random.nextFloat() * 0.5f);
			lifetime = Math.max(2, (int) (look.life * (0.75f + random.nextFloat() * 0.5f)));
			turn = look.spin ? (random.nextFloat() - 0.5f) * 0.6f : 0;
		} else {
			fullSize = (float) dx;
			lifetime = (int) (look.life + fullSize * 1.6f + (look.shape == Shape.SCAR ? random.nextInt(8) : 0)); // yang besar lebih lama, supaya masih terlihat sesudah kilatan layar
			roll = oRoll = look.shape == Shape.SCAR ? phase : (float) dy;
			xd = yd = zd = 0;
		}
		hasPhysics = look.kick > 0; // hanya pecahan yang memantul; sisanya tanpa cek tabrakan, jauh lebih ringan di HP
		quadSize = fullSize;
		if (look.shape == Shape.HIT || look.shape == Shape.CUT) {
			// Maju ke arah kamera supaya tidak terbenam di badan sasaran.
			Vec3 to = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().subtract(x, y, z);
			double step = Math.min(fullSize * 0.7, to.length() * 0.4);
			to = to.normalize().scale(step);
			setPos(x + to.x, y + to.y, z + to.z);
			xo = this.x;
			yo = this.y;
			zo = this.z;
		}
		setSprite(look.frames == Frames.PICK ? sprites.get(random.nextInt(sprites.size())) : sprites.getFirst());
	}

	@Override
	public void tick() {
		oRoll = roll;
		super.tick();
		if (removed) {
			return;
		}
		if (look.sway > 0) {
			xd += Mth.sin(phase + age * 0.18f) * look.sway;
			zd += Mth.cos(phase + age * 0.14f) * look.sway;
		}
		roll += onGround ? 0 : turn;
		if (look.frames == Frames.AGE) {
			setSprite(sprites.get(Math.min(sprites.size() - 1, age * sprites.size() / lifetime)));
		} else {
			if (look.frames == Frames.LOOP && !onGround) {
				setSprite(sprites.get((age / 3 + (int) (phase * 4)) % sprites.size()));
			}
			// Gambarnya tidak mengecil sendiri, jadi ukurannya yang menyusut di seperempat akhir.
			quadSize = fullSize * Math.min(1, (lifetime - age) / (lifetime * 0.25f));
		}
	}

	/** Diputar supaya memanjang ke arah terbangnya, dilihat dari kamera mana pun. */
	@Override
	public void render(VertexConsumer buffer, Camera camera, float partial) {
		if (look.shape == Shape.STREAK) {
			Vector3f right = camera.getLeftVector().negate(new Vector3f()), up = camera.getUpVector();
			float ahead = (float) (xd * right.x + yd * right.y + zd * right.z), above = (float) (xd * up.x + yd * up.y + zd * up.z);
			roll = oRoll = (float) Mth.atan2(above, ahead);
		}
		super.render(buffer, camera, partial);
	}

	@Override
	public FacingCameraMode getFacingCameraMode() {
		return look.shape == Shape.SHOCK || look.shape == Shape.SCAR ? (rotation, camera, partial) -> rotation.rotationX(-Mth.HALF_PI) : super.getFacingCameraMode();
	}

	@Override
	protected int getLightColor(float partial) {
		return look.lit ? LightTexture.FULL_BRIGHT : super.getLightColor(partial);
	}

	@Override
	public ParticleRenderType getRenderType() {
		return ParticleRenderType.PARTICLE_SHEET_OPAQUE;
	}

	public static void registerAll() {
		ModParticles.ALL.forEach((name, type) -> {
			Look look = name.startsWith("hit_") ? Look.big(Shape.HIT, 9, true)
					: name.startsWith("flash_") ? Look.big(Shape.HIT, 2, true)
					: name.startsWith("bit_") ? Look.grain(Frames.PICK, 0.11f, 22, 0.9f, 0.96f).thrown(0.28f)
					: name.startsWith("shock_") ? Look.big(Shape.SHOCK, 11, !name.endsWith("stone"))
					: name.startsWith("streak_") ? new Look(Shape.STREAK, Frames.AGE, 0.42f, 8, 0.25f, 0.84f, 0, 0, false, true)
					: name.startsWith("scar_") ? Look.big(Shape.SCAR, 30, true)
					: name.startsWith("cut_") ? Look.big(Shape.CUT, 6, true) : LOOKS.get(name);
			ParticleFactoryRegistry.getInstance().register(type, (FabricSpriteProvider sprites) ->
					(options, level, x, y, z, dx, dy, dz) -> new PixelParticle(level, x, y, z, dx, dy, dz, look, sprites.getSprites()));
		});
	}
}
