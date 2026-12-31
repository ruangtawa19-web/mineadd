package com.mineadd.magic.fuse;

import com.mineadd.Mineadd;
import com.mineadd.magic.Skills;
import com.mineadd.magic.trace.Mark;
import com.mineadd.magic.trace.Traces;
import com.mineadd.vista.Vista;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.io.Reader;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.fabricmc.fabric.api.gamerule.v1.GameRuleBuilder;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StrictJsonParser;
import net.minecraft.world.level.gamerules.GameRule;
import net.minecraft.world.level.gamerules.GameRuleCategory;
import net.minecraft.world.phys.Vec3;

/**
 * Bekas apa yang ditinggalkan sebuah jurus temuan, dan berapa lama. Angkanya di data/mineadd/fuse/bekas.json dan bisa dicoba ulang dengan /reload;
 * barisnya diwariskan menurut porsinya seperti {@link Trait}. Yang memasang dan menghilangkannya {@link Traces}.
 */
enum Residue {
	/** Peluang tiap petak. */
	FLAME, FROST, SCORCH, SHADE, LITTER, CRACK, MUD,
	/** Lebar kawahnya, bagian dari ukuran jurusnya. */
	PIT,
	/** Banyaknya pohon. */
	TREE;

	/** cast, ultimate, chunk = paling banyak blok bekas. dungeon = paling lama di dungeon, detik. seconds = lamanya, dari dan sampai. permanent = jurus yang kawahnya tidak kembali. */
	private record Rules(int cast, int ultimate, int chunk, int dungeon, Map<Residue, List<Integer>> seconds, Map<String, Map<Residue, Float>> marks, List<String> permanent) {
		static final Codec<Rules> CODEC = RecordCodecBuilder.create(i -> i.group(
				Codec.INT.fieldOf("cast").forGetter(Rules::cast),
				Codec.INT.fieldOf("ultimate").forGetter(Rules::ultimate),
				Codec.INT.fieldOf("chunk").forGetter(Rules::chunk),
				Codec.INT.fieldOf("dungeon").forGetter(Rules::dungeon),
				Codec.unboundedMap(NAME, Codec.intRange(1, 86400).listOf(2, 2)).fieldOf("seconds").forGetter(Rules::seconds),
				Codec.unboundedMap(Codec.STRING, Codec.unboundedMap(NAME, Codec.FLOAT)).fieldOf("marks").forGetter(Rules::marks),
				Codec.STRING.listOf().fieldOf("permanent").forGetter(Rules::permanent)).apply(i, Rules::new));
	}

	private static final Codec<Residue> NAME = Codec.STRING.xmap(s -> valueOf(s.toUpperCase(Locale.ROOT)), t -> t.name().toLowerCase(Locale.ROOT));
	private static final Identifier FILE = Mineadd.id("fuse/bekas.json");
	/** Mati: kawah permanen ikut kembali seperti kawah biasa. */
	static final GameRule<Boolean> PERMANENT = GameRuleBuilder.forBoolean(true).category(GameRuleCategory.PLAYER).buildAndRegister(Mineadd.id("permanent_marks"));
	private static final int SECOND = 20;
	private static final float SPREAD = 0.5f;
	private static Rules rules;

	static void register() {
		Traces.register();
		ResourceLoader.get(PackType.SERVER_DATA).registerReloadListener(Mineadd.id("fuse_residue"), (ResourceManagerReloadListener) Residue::load);
	}

	/** Berkas yang rusak membiarkan aturan yang lama tetap dipakai. */
	private static void load(ResourceManager manager) {
		try (Reader reader = manager.openAsReader(FILE)) {
			Rules next = Rules.CODEC.parse(JsonOps.INSTANCE, StrictJsonParser.parse(reader)).getOrThrow();
			next.marks.keySet().stream().filter(id -> Thing.byId(id) == null).findFirst().ifPresent(id -> {
				throw new IllegalArgumentException("benda tidak dikenal: " + id);
			});
			next.permanent.stream().filter(id -> Cast.byId(id) == null).findFirst().ifPresent(id -> {
				throw new IllegalArgumentException("jurus tidak dikenal: " + id);
			});
			if (next.seconds.size() < values().length) {
				throw new IllegalArgumentException("lamanya belum lengkap");
			}
			rules = next;
		} catch (Exception e) {
			Mineadd.LOG.error("{} tidak bisa dibaca", FILE, e);
		}
	}

	static Map<Residue, Float> of(Thing thing) {
		Map<Residue, Float> out = new EnumMap<>(Residue.class);
		if (rules != null) {
			rules.marks.forEach((id, marks) -> {
				float share = thing.share(Thing.byId(id));
				if (share > 0) {
					marks.forEach((mark, weight) -> out.merge(mark, weight * share, Float::sum));
				}
			});
		}
		out.values().removeIf(weight -> weight <= 0.01f);
		return out;
	}

	/** Paling banyak blok bekas dari sekali pakai. */
	static int most(Cast cast) {
		return rules == null ? 0 : cast.isUltimate() ? rules.ultimate : rules.cast;
	}

	private int ticks(RandomSource random, boolean dungeon) {
		List<Integer> range = rules.seconds.get(this);
		int ticks = random.nextIntBetweenInclusive(range.getFirst() * SECOND, Math.max(range.getFirst(), range.getLast()) * SECOND);
		return dungeon ? Math.min(ticks, rules.dungeon * SECOND) : ticks;
	}

	/**
	 * Tinggalkan bekas benda itu di sekitar titik itu. depth = dalamnya kawah di tengah, 0 = tidak mengubah medan. Di dungeon medannya tidak pernah
	 * berubah, supaya lantainya tidak bolong dan jalannya tidak tertutup pohon.
	 * @return banyaknya blok yang dipakai, tidak lebih dari left
	 */
	static int leave(ServerPlayer player, Cast cast, Thing thing, Vec3 at, double radius, int depth, int left) {
		return leave(player, cast, thing, at, radius, depth, left, Skills.inDungeon(player.level()));
	}

	static int leave(ServerPlayer player, Cast cast, Thing thing, Vec3 at, double radius, int depth, int left, boolean dungeon) {
		ServerLevel level = player.level();
		Map<Residue, Float> marks = of(thing);
		if (marks.isEmpty() || left <= 0 || Vista.isInside(level)) {
			return 0;
		}
		RandomSource random = level.getRandom();
		int used = 0;
		if (depth > 0 && !dungeon) {
			used += pit(player, cast, at, radius * Math.min(1, marks.getOrDefault(PIT, 0f)), depth, left);
			float trees = marks.getOrDefault(TREE, 0f) * (depth > 1 ? 2 : 1);
			for (int i = 0; i < 6 && random.nextFloat() < trees - i; i++) {
				BlockPos feet = spot(level, at, radius, random);
				used += feet == null || left - used < 40 ? 0 : Traces.grow(player, feet, TREE.ticks(random, false), rules.chunk);
			}
		}
		for (int i = (int) Math.ceil(Math.PI * radius * radius * SPREAD); i > 0 && used < left; i--) {
			Residue pick = pick(marks, random.nextFloat());
			BlockPos feet = pick == null ? null : spot(level, at, radius, random);
			if (feet != null && Traces.lay(player, feet, Mark.valueOf(pick.name()), pick.ticks(random, dungeon), rules.chunk)) {
				used++;
			}
		}
		return used;
	}

	/** Cekungan yang makin dalam ke tengah. */
	private static int pit(ServerPlayer player, Cast cast, Vec3 at, double radius, int depth, int left) {
		ServerLevel level = player.level();
		boolean stays = rules.permanent.contains(cast.id()) && level.getGameRules().get(PERMANENT);
		int used = 0, ticks = stays ? 0 : PIT.ticks(level.getRandom(), false), reach = (int) Math.ceil(radius);
		for (int x = -reach; x <= reach; x++) {
			for (int z = -reach; z <= reach; z++) {
				double far = Math.sqrt(x * x + z * z) / Math.max(0.1, radius);
				if (far >= 1 || used + depth + 1 > left) {
					continue;
				}
				BlockPos feet = Traces.ground(level, at.x + x, at.y, at.z + z);
				if (feet != null) {
					// Pinggirnya terisi duluan
					used += Traces.dig(player, feet, (int) Math.ceil(depth * (1 - far * far)), (int) (ticks * (1 - far * 0.3)), rules.chunk);
				}
			}
		}
		return used;
	}

	private static BlockPos spot(ServerLevel level, Vec3 at, double radius, RandomSource random) {
		double angle = random.nextDouble() * Math.PI * 2, far = radius * Math.sqrt(random.nextDouble());
		return Traces.ground(level, at.x + Math.cos(angle) * far, at.y, at.z + Math.sin(angle) * far);
	}

	private static Residue pick(Map<Residue, Float> marks, float roll) {
		for (Map.Entry<Residue, Float> entry : marks.entrySet()) {
			if (entry.getKey().ordinal() < PIT.ordinal() && (roll -= entry.getValue()) < 0) {
				return entry.getKey();
			}
		}
		return null;
	}
}
