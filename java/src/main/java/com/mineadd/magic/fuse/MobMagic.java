package com.mineadd.magic.fuse;

import com.mineadd.Mineadd;
import com.mineadd.cooking.Body;
import com.mineadd.cooking.CookRules;
import com.mineadd.cooking.Part;
import com.mineadd.dungeon.Prologue;
import com.mineadd.furnace.Furnaces;
import com.mineadd.level.Levels;
import com.mineadd.magic.art.Rank;
import com.mineadd.mixin.MobAccessor;
import com.mineadd.registry.ModSounds;
import com.mineadd.showcase.Fx;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.io.Reader;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.gamerule.v1.GameRuleBuilder;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.minecraft.commands.CommandPermissionLevels;
import net.minecraft.commands.Commands;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.util.StrictJsonParser;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.gamerules.GameRule;
import net.minecraft.world.level.gamerules.GameRuleCategory;

/**
 * Mob mana yang bisa memakai sihir dan skill, dan yang langka: anomali. Daftarnya di data/mineadd/fuse/mob.json, jadi mob baru cukup ditambah di sana.
 * Nasibnya ditentukan sekali saat lahir dan tersimpan; cara memakainya di {@link MobCastGoal}.
 */
public final class MobMagic {
	/** Yang bisa dibawa mob saja, di luar gabungan pemain. */
	enum Own {
		/** Tangan dari tanah menahan kaki sasarannya. */
		GRASP;

		static final String PREFIX = "m_";

		String id() {
			return PREFIX + name().toLowerCase(Locale.ROOT);
		}

		static Own byId(String id) {
			for (Own own : values()) {
				if (own.id().equals(id)) {
					return own;
				}
			}
			return null;
		}
	}

	/** Satu jurus yang dibawa: jarak pakainya, jedanya, nyawa pemakainya harus di bawah bagian ini, dan damage sekali kena dikali damage biasa mobnya. */
	record Move(String id, double min, double max, int rest, float below, float damage) {
		static final Codec<Move> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.STRING.fieldOf("id").forGetter(Move::id),
				Codec.doubleRange(0, 32).optionalFieldOf("min", 0d).forGetter(Move::min), Codec.doubleRange(1, 32).optionalFieldOf("max", 14d).forGetter(Move::max),
				Codec.intRange(0, 24000).optionalFieldOf("rest", 160).forGetter(Move::rest), Codec.floatRange(0, 1).optionalFieldOf("below", 1f).forGetter(Move::below),
				Codec.floatRange(0, 10).optionalFieldOf("damage", 1f).forGetter(Move::damage)).apply(i, Move::new));

		Cast cast() {
			return Cast.byId(id);
		}

		Own own() {
			return Own.byId(id);
		}
	}

	/** parts = bagian tubuh yang bisa dimasak, toxic = beracun tanpa penawar, color = warna gambar bagiannya. Mob bawaan tidak punya bagian. */
	record Kit(float chance, List<Move> moves, Move ultimate, List<Part.Kind> parts, boolean toxic, int color) {
		static final Codec<Kit> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.floatRange(0, 1).optionalFieldOf("chance", 0.2f).forGetter(Kit::chance),
				Move.CODEC.listOf(1, 8).fieldOf("moves").forGetter(Kit::moves), Move.CODEC.fieldOf("ultimate").forGetter(Kit::ultimate),
				Part.Kind.CODEC.listOf().optionalFieldOf("parts", List.of()).forGetter(Kit::parts), Codec.BOOL.optionalFieldOf("toxic", false).forGetter(Kit::toxic),
				Codec.STRING.xmap(s -> Integer.parseInt(s, 16), Integer::toHexString).optionalFieldOf("color", 0xB06A5A).forGetter(Kit::color)).apply(i, Kit::new));

		Atom element() {
			return ultimate.cast().thing().atoms().getFirst();
		}
	}

	/** chance = peluang lahir, alone = jarak ke anomali lain, sisanya pengali atributnya. */
	record Anomaly(float chance, double alone, float health, float damage, float scale, Rank rank) {
		static final Codec<Anomaly> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.floatRange(0, 1).fieldOf("chance").forGetter(Anomaly::chance),
				Codec.doubleRange(0, 128).fieldOf("alone").forGetter(Anomaly::alone), Codec.floatRange(1, 100).fieldOf("health").forGetter(Anomaly::health),
				Codec.floatRange(1, 20).fieldOf("damage").forGetter(Anomaly::damage), Codec.floatRange(1, 3).fieldOf("scale").forGetter(Anomaly::scale),
				Codec.STRING.xmap(Rank::valueOf, Rank::name).fieldOf("rank").forGetter(Anomaly::rank)).apply(i, Anomaly::new));
	}

	/** Esensi yang jatuh kalau dibunuh pemain: peluang mob biasa, peluang yang memakai sihir, dan jumlah pasti dari anomali. */
	record Essence(float plain, float caster, int anomaly) {
		static final Codec<Essence> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.floatRange(0, 1).fieldOf("plain").forGetter(Essence::plain),
				Codec.floatRange(0, 1).fieldOf("caster").forGetter(Essence::caster), Codec.intRange(0, 64).fieldOf("anomaly").forGetter(Essence::anomaly)).apply(i, Essence::new));
	}

	/** near = hanya memakai sihir kalau ada pemain sedekat ini; crowd = paling banyak sekian mob mengucapkan sihir bersamaan di satu area. */
	record Rules(double near, int crowd, Anomaly anomaly, Essence essence, Map<Identifier, Kit> mobs) {
		static final Codec<Rules> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.doubleRange(4, 64).fieldOf("near").forGetter(Rules::near),
				Codec.intRange(1, 32).fieldOf("crowd").forGetter(Rules::crowd), Anomaly.CODEC.fieldOf("anomaly").forGetter(Rules::anomaly),
				Essence.CODEC.fieldOf("essence").forGetter(Rules::essence),
				Codec.unboundedMap(Identifier.CODEC, Kit.CODEC).fieldOf("mobs").forGetter(Rules::mobs)).apply(i, Rules::new));
	}

	/** RARE = terpilih jadi anomali tapi belum masuk dunia. */
	enum Role {
		CASTER, RARE, ANOMALY;

		static final Codec<Role> CODEC = Codec.STRING.xmap(Role::valueOf, Role::name);
	}

	/** Tanpa ini semua mob kembali seperti biasa. Yang sudah jadi anomali tetap besar, tapi tidak memakai sihir. */
	public static final GameRule<Boolean> ON = GameRuleBuilder.forBoolean(true).category(GameRuleCategory.MOBS).buildAndRegister(Mineadd.id("mob_magic"));
	private static final AttachmentType<Role> ROLE = AttachmentRegistry.<Role>builder().persistent(Role.CODEC).buildAndRegister(Mineadd.id("mob_magic"));
	private static final Identifier FILE = Mineadd.id("fuse/mob.json"), BOOST = Mineadd.id("anomaly");
	private static final String TITLE = "mineadd.anomaly";
	private static Rules rules = new Rules(32, 3, new Anomaly(0, 64, 1, 1, 1, Rank.D), new Essence(0, 0, 0), Map.of());

	private MobMagic() {}

	static void register() {
		ResourceLoader.get(PackType.SERVER_DATA).registerReloadListener(Mineadd.id("fuse_mobs"), (ResourceManagerReloadListener) MobMagic::load);
		ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
			if (entity instanceof Mob mob) {
				arrive(mob, level);
			}
		});
		ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
			if (entity instanceof Mob mob && source.getEntity() instanceof ServerPlayer) {
				essence(mob);
			}
		});
		// Untuk mencoba tanpa menunggu: /mineadd anomali mengubah mob terdekat
		CommandRegistrationCallback.EVENT.register((dispatcher, access, environment) -> dispatcher.register(Commands.literal("mineadd")
				.then(Commands.literal("anomali").requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS)).executes(c -> {
					ServerLevel level = c.getSource().getLevel();
					Mob mob = level.getNearestEntity(level.getEntitiesOfClass(Mob.class, net.minecraft.world.phys.AABB.ofSize(c.getSource().getPosition(), 32, 32, 32), e -> kit(e) != null && role(e) != Role.ANOMALY),
							net.minecraft.world.entity.ai.targeting.TargetingConditions.forNonCombat().ignoreLineOfSight().ignoreInvisibilityTesting(), null, c.getSource().getPosition().x, c.getSource().getPosition().y, c.getSource().getPosition().z);
					if (mob == null) {
						c.getSource().sendFailure(Component.translatable("mineadd.anomaly.none"));
						return 0;
					}
					transform(mob);
					c.getSource().sendSuccess(mob::getDisplayName, false);
					return 1;
				}))));
	}

	/** Berkas yang rusak membiarkan daftar yang lama tetap dipakai. */
	private static void load(ResourceManager manager) {
		try (Reader reader = manager.openAsReader(FILE)) {
			Rules next = Rules.CODEC.parse(JsonOps.INSTANCE, StrictJsonParser.parse(reader)).getOrThrow();
			next.mobs.forEach((id, kit) -> {
				if (!BuiltInRegistries.ENTITY_TYPE.containsKey(id)) {
					throw new IllegalArgumentException("mob tidak dikenal: " + id);
				}
				kit.moves.forEach(move -> check(id, move, false));
				check(id, kit.ultimate, true);
			});
			rules = next;
			CookRules.bodies(next.mobs.entrySet().stream().filter(e -> !e.getValue().parts.isEmpty())
					.collect(Collectors.toMap(Map.Entry::getKey, e -> new Body(e.getValue().parts, e.getValue().toxic, e.getValue().color, e.getValue().element()))));
		} catch (Exception e) {
			Mineadd.LOG.error("{} tidak bisa dibaca", FILE, e);
		}
	}

	private static void check(Identifier mob, Move move, boolean ultimate) {
		Cast cast = move.cast();
		boolean usable = cast == null ? move.own() != null && !ultimate : cast.isUltimate() == ultimate && MobCastGoal.usable(cast);
		if (!usable || move.min >= move.max) {
			throw new IllegalArgumentException(mob + " tidak bisa membawa " + move);
		}
	}

	static Rules rules() {
		return rules;
	}

	static Kit kit(Mob mob) {
		return rules.mobs.get(BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType()));
	}

	static Role role(Mob mob) {
		return mob.getAttached(ROLE);
	}

	public static boolean isAnomaly(Mob mob) {
		return role(mob) == Role.ANOMALY;
	}

	static void role(Mob mob, Role role) {
		mob.setAttached(ROLE, role);
	}

	/** Dipanggil saat mob lahir, sebelum masuk dunia. Dungeon prolog tidak ikut: pertarungannya sudah diatur untuk ceritanya. */
	public static void born(Mob mob, ServerLevel level) {
		Kit kit = kit(mob);
		if (kit == null || !level.getGameRules().get(ON) || level.dimension() == Prologue.DIMENSION) {
			return;
		}
		if (mob.getRandom().nextFloat() < rules.anomaly.chance) {
			role(mob, Role.RARE);
		} else if (mob.getRandom().nextFloat() < kit.chance) {
			role(mob, Role.CASTER);
		}
	}

	private static void arrive(Mob mob, ServerLevel level) {
		Role role = role(mob);
		if (role == Role.RARE) {
			boolean crowded = !level.getEntitiesOfClass(Mob.class, mob.getBoundingBox().inflate(rules.anomaly.alone), e -> e != mob && isAnomaly(e)).isEmpty();
			role(mob, Role.CASTER);
			if (!crowded) {
				transform(mob);
				return;
			}
		} else if (role == null && titled(mob)) { // anak slime mewarisi nama induknya
			mob.setCustomName(null);
			mob.setCustomNameVisible(false);
		}
		equip(mob);
	}

	/** Elemennya diambil dari ultimate mobnya, jadi mob api memberi esensi api. Bos punya hadiahnya sendiri. */
	static void essence(Mob mob) {
		Kit kit = kit(mob);
		if (kit == null || Levels.isBoss(mob) || !(mob.level() instanceof ServerLevel level) || !level.getGameRules().get(GameRules.MOB_DROPS)) {
			return;
		}
		List<Atom> atoms = kit.ultimate.cast().thing().atoms();
		int count = isAnomaly(mob) ? rules.essence.anomaly : mob.getRandom().nextFloat() < (role(mob) == null ? rules.essence.plain : rules.essence.caster) ? 1 : 0;
		for (int i = 0; i < count; i++) {
			mob.spawnAtLocation(level, new ItemStack(Furnaces.ESSENCES.get(atoms.get(mob.getRandom().nextInt(atoms.size())))));
		}
	}

	private static boolean titled(Mob mob) {
		return mob.getCustomName() != null && mob.getCustomName().getContents() instanceof TranslatableContents text && text.getKey().equals(TITLE);
	}

	/** Mob yang tidak ada di daftar tidak menjalankan apa pun. */
	static void equip(Mob mob) {
		if (role(mob) != null && kit(mob) != null && ((MobAccessor) mob).getGoalSelector().getAvailableGoals().stream().noneMatch(g -> g.getGoal() instanceof MobCastGoal)) {
			((MobAccessor) mob).getGoalSelector().addGoal(1, new MobCastGoal(mob));
			((MobAccessor) mob).getGoalSelector().addGoal(0, new MobCastGoal.Aura(mob));
		}
	}

	/** Jadikan anomali sekarang juga. */
	static void transform(Mob mob) {
		Anomaly how = rules.anomaly;
		role(mob, Role.ANOMALY);
		boost(mob, Attributes.MAX_HEALTH, how.health);
		boost(mob, Attributes.ATTACK_DAMAGE, how.damage);
		boost(mob, Attributes.SCALE, how.scale);
		mob.setHealth(mob.getMaxHealth());
		mob.setCustomName(Component.translatable(TITLE, mob.getType().getDescription()).withColor(0xFFFF6BD6));
		mob.setCustomNameVisible(true);
		equip(mob);
		Fx.sound((ServerLevel) mob.level(), mob.position(), ModSounds.BEAST_ROAR, 1.4f, 0.7f);
	}

	private static void boost(Mob mob, Holder<Attribute> attribute, float times) {
		AttributeInstance own = mob.getAttribute(attribute);
		if (own != null) {
			own.addOrReplacePermanentModifier(new AttributeModifier(BOOST, times - 1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
		}
	}

	/** Bos punya jurusnya sendiri. */
	static boolean may(Mob mob) {
		return role(mob) != null && !Levels.isBoss(mob) && ((ServerLevel) mob.level()).getGameRules().get(ON);
	}
}
