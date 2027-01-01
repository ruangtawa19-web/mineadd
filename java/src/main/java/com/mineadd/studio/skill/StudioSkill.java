package com.mineadd.studio.skill;

import com.google.gson.JsonObject;
import com.mineadd.registry.SkillParticleOptions;
import com.mineadd.studio.StudioJson;
import java.util.Locale;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;

/**
 * Satu skill dari content.json. Semua angka sudah dibatasi ke rentang yang aman.
 *
 * @param damage   per kena; untuk {@link Kind#AREA} dan {@link Kind#WALL} per detik
 * @param count    jumlah peluru, meteor, lompatan rantai, atau makhluk yang dipanggil
 * @param seconds  lama area, dinding, dan jebakan bertahan
 * @param knockback negatif = menarik
 * @param effect   null = tanpa efek
 * @param summon   null kecuali untuk {@link Kind#SUMMON}; dicari saat dipakai karena mob-nya didaftarkan belakangan
 */
public record StudioSkill(ResourceLocation id, Kind kind, int color, int color2, float damage, double range, double radius,
		int castTicks, int cooldown, int count, double seconds, double knockback, float heal, int fireSeconds,
		Holder<MobEffect> effect, int effectTicks, int effectLevel, ResourceLocation summon) {

	public enum Kind {
		PROJECTILE, BEAM, CONE, NOVA, AREA, RAIN, WALL, CHAIN, TRAP, DASH, BUFF, SUMMON;

		/** Sasarannya titik di tanah yang dikunci saat mulai merapal, jadi lawan bisa menghindar. */
		public boolean aimsAtGround() {
			return this == AREA || this == RAIN || this == TRAP || this == WALL;
		}

		/** Dipakai tanpa perlu lawan di depan. */
		public boolean onSelf() {
			return this == BUFF || this == SUMMON;
		}
	}

	/** @throws RuntimeException kalau jenis atau efeknya tidak dikenal; pesannya untuk pemain */
	public static StudioSkill parse(ResourceLocation id, JsonObject o) {
		String kindName = GsonHelper.getAsString(o, "kind");
		Kind kind;
		try {
			kind = Kind.valueOf(kindName.toUpperCase(Locale.ROOT));
		} catch (IllegalArgumentException e) {
			throw new IllegalArgumentException("jenis skill \"" + kindName + "\" tidak dikenal");
		}
		Holder<MobEffect> effect = null;
		int ticks = 0;
		int level = 0;
		if (o.get("effect") instanceof JsonObject e) {
			String name = GsonHelper.getAsString(e, "id");
			effect = BuiltInRegistries.MOB_EFFECT.getHolder(ResourceLocation.parse(name))
					.orElseThrow(() -> new IllegalArgumentException("efek \"" + name + "\" tidak ada di Minecraft Java"));
			ticks = (int) (StudioJson.number(e, "seconds", 4, 0.5, 120) * 20);
			level = (int) StudioJson.number(e, "level", 1, 1, 10) - 1;
		}
		ResourceLocation summon = null;
		if (kind == Kind.SUMMON) {
			summon = ResourceLocation.parse(GsonHelper.getAsString(o, "summon"));
		}
		int color = StudioJson.color(o, "color", 0xb366ff);
		return new StudioSkill(id, kind, color, StudioJson.color(o, "color2", color),
				(float) StudioJson.number(o, "damage", 5, 0, 1000), StudioJson.number(o, "range", 16, 1, 48),
				StudioJson.number(o, "radius", 2, 0.3, 16), (int) StudioJson.number(o, "castTicks", 12, 0, 100),
				(int) StudioJson.number(o, "cooldown", 60, 5, 12_000), (int) StudioJson.number(o, "count", 1, 1, 24),
				StudioJson.number(o, "seconds", 4, 0.5, 30), StudioJson.number(o, "knockback", 0.4, -3, 5),
				(float) StudioJson.number(o, "heal", 0, 0, 1000), (int) StudioJson.number(o, "fire", 0, 0, 60),
				effect, ticks, level, summon);
	}

	public MutableComponent name() {
		return Component.translatable("skill." + id.getNamespace() + "." + id.getPath());
	}

	public MobEffectInstance newEffect() {
		return new MobEffectInstance(effect, effectTicks, effectLevel);
	}

	public SkillParticleOptions particle(float scale, float gravity) {
		return new SkillParticleOptions(color, scale, gravity);
	}

	public SkillParticleOptions particle2(float scale, float gravity) {
		return new SkillParticleOptions(color2, scale, gravity);
	}

	/** null kalau mob-nya tidak ada. */
	public EntityType<?> summonType() {
		return summon == null ? null : BuiltInRegistries.ENTITY_TYPE.getOptional(summon).orElse(null);
	}
}
