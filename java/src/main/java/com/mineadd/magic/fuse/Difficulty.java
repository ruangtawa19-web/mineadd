package com.mineadd.magic.fuse;

import com.mineadd.Mineadd;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.io.Reader;
import java.util.Locale;
import java.util.Map;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.util.StrictJsonParser;

/**
 * Seberapa susah sebuah jurus dimainkan; tetap, tidak naik seperti rank. Makin susah, makin besar damage terbaiknya dan makin kecil kalau gagal.
 * Angkanya di data/mineadd/fuse/sulit.json dan bisa dicoba ulang dengan /reload.
 */
public enum Difficulty {
	EASY(0xFF9AD48A), MEDIUM(0xFFF2D27A), HARD(0xFFFF9A3C), EXPERT(0xFFFF5A5A);

	/** Yang diuji dari pemainnya. */
	public enum Test {
		NONE,
		/** Lepas sihirnya saat penandanya di bagian hijau. */
		TIMING,
		/** Lesatan sambungan sesudah yang mengenai musuh. */
		CHAIN,
		/** Mengarahkan pantulan berikutnya selagi menempel di tembok. */
		STEER
	}

	/** Bantuan yang dipilih pemain di layar kombo. OFF = tanpa penanda waktu, damagenya selalu biasa. */
	public enum Ease { NORMAL, WIDE, OFF }

	/** ticks = lama penandanya berjalan, at = titik tepatnya, window = selisih yang masih tepat. points = pengali poin latihan. */
	record Rule(float worst, float best, int ticks, int at, int window, float points) {
		static final Codec<Rule> CODEC = RecordCodecBuilder.create(i -> i.group(
				Codec.floatRange(0, 10).fieldOf("worst").forGetter(Rule::worst), Codec.floatRange(0, 10).fieldOf("best").forGetter(Rule::best),
				Codec.intRange(0, 200).fieldOf("ticks").forGetter(Rule::ticks), Codec.intRange(0, 200).fieldOf("at").forGetter(Rule::at),
				Codec.intRange(0, 100).fieldOf("window").forGetter(Rule::window), Codec.floatRange(0, 10).fieldOf("points").forGetter(Rule::points)).apply(i, Rule::new));
	}

	/** Bonus sihir yang langsung menyusul skill, atau sebaliknya. */
	record Follow(int ticks, float damage, float size) {
		static final Codec<Follow> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.intRange(0, 200).fieldOf("ticks").forGetter(Follow::ticks),
				Codec.floatRange(1, 10).fieldOf("damage").forGetter(Follow::damage), Codec.floatRange(1, 3).fieldOf("size").forGetter(Follow::size)).apply(i, Follow::new));
	}

	private record Rules(Map<Difficulty, Rule> levels, Map<String, Difficulty> casts, Follow link) {
		static final Codec<Rules> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.unboundedMap(NAME, Rule.CODEC).fieldOf("levels").forGetter(Rules::levels),
				Codec.unboundedMap(Codec.STRING, NAME).fieldOf("casts").forGetter(Rules::casts), Follow.CODEC.fieldOf("link").forGetter(Rules::link)).apply(i, Rules::new));
	}

	private static final Codec<Difficulty> NAME = Codec.STRING.xmap(s -> valueOf(s.toUpperCase(Locale.ROOT)), d -> d.name().toLowerCase(Locale.ROOT));
	private static final Identifier FILE = Mineadd.id("fuse/sulit.json");
	private static Rules rules = new Rules(Map.of(), Map.of(), new Follow(0, 1, 1));

	public final int color;

	Difficulty(int color) {
		this.color = color;
	}

	static void register() {
		ResourceLoader.get(PackType.SERVER_DATA).registerReloadListener(Mineadd.id("fuse_difficulty"), (ResourceManagerReloadListener) Difficulty::load);
	}

	/** Berkas yang rusak membiarkan angka yang lama tetap dipakai. */
	private static void load(ResourceManager manager) {
		try (Reader reader = manager.openAsReader(FILE)) {
			Rules next = Rules.CODEC.parse(JsonOps.INSTANCE, StrictJsonParser.parse(reader)).getOrThrow();
			next.casts.keySet().stream().filter(id -> Cast.byId(id) == null).findFirst().ifPresent(id -> {
				throw new IllegalArgumentException("jurus tidak dikenal: " + id);
			});
			if (next.levels.size() < values().length) {
				throw new IllegalArgumentException("tingkatnya belum lengkap");
			}
			rules = next;
		} catch (Exception e) {
			Mineadd.LOG.error("{} tidak bisa dibaca", FILE, e);
		}
	}

	/** Yang menolong, melindungi, atau bertahan lama tidak punya gagal. */
	private static boolean attacks(Kind kind) {
		return switch (kind) {
			case DAMAGE, AOE, STUN, ULTIMATE, STRIKE, CONTROL, MASTER, TRAIL, TIP, TOUCH, CLOAK, CALAMITY -> true;
			default -> false;
		};
	}

	public static Difficulty of(Cast cast) {
		Difficulty set = rules.casts.get(cast.id());
		if (set != null || !attacks(cast.kind())) {
			return set == null ? EASY : set;
		}
		int level = Math.clamp(cast.thing().atoms().size() - 2, 0, 3);
		return values()[steers(cast) ? Math.max(level, HARD.ordinal()) : chains(cast) ? Math.max(level, MEDIUM.ordinal()) : level];
	}

	static Test test(Cast cast) {
		return of(cast) == EASY ? Test.NONE : steers(cast) ? Test.STEER : chains(cast) ? Test.CHAIN : Test.TIMING;
	}

	/** Lesat Pantul: arah tiap pantulan dari pandangan pemainnya. Ultimate berputar sendiri. */
	static boolean steers(Cast cast) {
		return attacks(cast.kind()) && !cast.isUltimate() && cast.thing().atoms().contains(Atom.DASH) && cast.thing().atoms().contains(Atom.LEAP);
	}

	private static boolean chains(Cast cast) {
		return attacks(cast.kind()) && !cast.isUltimate() && cast.thing().atoms().stream().allMatch(a -> a == Atom.DASH);
	}

	Rule rule() {
		return rules.levels.getOrDefault(this, new Rule(1, 1, 0, 0, 0, 1));
	}

	static Follow follow() {
		return rules.link;
	}

	public Component title() {
		return Component.translatable("mineadd.fuse.hard." + name().toLowerCase(Locale.ROOT)).withColor(color);
	}

	/** Cara menguasainya. @return null kalau tidak ada yang diuji */
	public static Component hint(Cast cast) {
		Test test = test(cast);
		return test == Test.NONE ? null : Component.translatable("mineadd.fuse.test." + test.name().toLowerCase(Locale.ROOT));
	}
}
