package com.mineadd.client.sound;

import com.mineadd.client.mixin.ClientLevelAccessor;
import com.mineadd.client.mixin.LevelEventHandlerAccessor;
import net.minecraft.sounds.Music;
import com.mineadd.Mineadd;
import com.mineadd.client.mixin.BossHealthOverlayAccessor;
import com.mineadd.client.cutscene.CutsceneCamera;
import com.mineadd.client.ui.Skin;
import com.mineadd.dungeon.CaveMood;
import com.mineadd.entity.BossBars;
import com.mineadd.hydra.HydraFloors;
import com.mineadd.hydra.HydraRun;
import com.mineadd.story.DeepPlace;
import com.mineadd.vista.Vista;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.sounds.Musics;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BiomeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;

/** Musik latar sesuai tempat, menggantikan musik bawaan. Di alam terbuka lagu medieval berselang-seling dengan lagu tenang dan musik bawaan. Nether, End, dan dimensi mod lain tetap memakai musiknya sendiri. Lagunya: models/musik.py. */
public final class Backsound {
	/** loop = menyambung tanpa jeda. Yang lain selesai dulu, lalu hening antara rest dan dua kali rest (tick) sebelum lagu berikutnya. */
	public enum Place {
		TITLE(true, 0, "menu"),
		VILLAGE(false, 100, "desa_1", "desa_2", "desa_4"),
		VILLAGE_NIGHT(false, 100, "desa_3", "desa_2"),
		DAY(false, 300, "alam_1", "alam_2", "alam_3", "alam_4", "alami_padang", "alami_awan", "alami_sungai", "alami_pulang", "alami_fajar", Backsound.VANILLA),
		FOREST(false, 300, "hutan", "alam_1", "alam_3", "alami_daun", "alami_sungai", "alami_awan", Backsound.VANILLA),
		DESERT(false, 300, "gurun", "alam_4", "alami_pasir", "alami_pulang", Backsound.VANILLA),
		SNOW(false, 300, "salju", "alam_3", "alami_putih", "alami_embun", Backsound.VANILLA),
		SEA(false, 300, "laut", "alam_2", "alami_ombak", "alami_awan", Backsound.VANILLA),
		RAIN(false, 300, "hujan", "hutan", "alami_rintik", "alami_daun", Backsound.VANILLA),
		NIGHT(false, 300, "malam", "malam_2", "malam_3", "alami_bintang", "alami_embun", "alami_ombak", Backsound.VANILLA),
		/** Penutup prolog. */
		FAREWELL(true, 0, "menu"),
		CAVE(false, 200, "gua_1", "gua_3", "gua_4"),
		DEEP_CAVE(false, 200, "gua_2", "gua_3", "gelap"),
		CALM(false, 200, "aman", "aman_2"),
		/** Sepuluh berikut ini urut seperti HydraZone: satu untuk tiap sepuluh lantai. */
		ROOTS(false, 200, "dalam_1", "gua_1"),
		MOSS(false, 200, "lumut", "gua_4"),
		TERRA(false, 200, "tanah", "gua_2"),
		TIDE(false, 200, "pasang", "gua_3"),
		VENOM(false, 200, "racun", "lumut"),
		FROST(false, 200, "dalam_2", "pasang"),
		STORM(false, 200, "badai", "dalam_1"),
		EMBER(false, 200, "bara", "tanah"),
		UMBRA(false, 200, "gelap", "gua_2"),
		SCALES(false, 200, "dalam_3", "bara"),
		BOSS(true, 0, "bos_1", "bos_4"),
		DEEP_BOSS(true, 0, "bos_2", "bos_5"),
		LAST(true, 0, "bos_3", "bos_6"),
		/** Sengaja hening: ada piringan hitam yang sedang diputar di dekat pemain. */
		JUKEBOX(false, 0),
		/** Sengaja hening: lorong tulang dan ruang gelap di prolog. */
		HUSH(false, 0);

		final boolean loop;
		final int rest;
		public final List<String> songs;

		Place(boolean loop, int rest, String... songs) {
			this.loop = loop;
			this.rest = rest;
			this.songs = List.of(songs);
		}

		static Place ofFloor(int floor) {
			return values()[ROOTS.ordinal() + Math.max(0, floor) / 10];
		}

		boolean isFight() {
			return this == BOSS || this == DEEP_BOSS || this == LAST;
		}
	}

	/** Pemain harus berada di tempat baru selama ini sebelum lagunya berganti, supaya tidak bolak-balik di perbatasan. Bos dan piringan hitam tidak menunggu. */
	private static final int SETTLE = 80;
	/** Warga sebanyak ini di sekitar pemain = desa. Keluarnya lebih jauh daripada masuknya. */
	private static final int VILLAGERS = 2, VILLAGE_IN = 40, VILLAGE_OUT = 64;
	/** Sekian blok di bawah permukaan laut tanpa langit = gua. */
	private static final int CAVE_DEPTH = 13;
	private static final int JUKEBOX_RANGE = 48;
	/** Lagu yang menyambung diganti sesudah selama ini kalau tempatnya punya lagu lain: pertarungan panjang tidak mengulang satu lagu terus. */
	private static final int LOOP_LIMIT = 20 * 270;

	/** Bukan lagu sendiri: musik bawaan Minecraft untuk bioma tempat pemain berdiri. */
	private static final String VANILLA = "bawaan";

	private static final RandomSource RANDOM = RandomSource.create();

	public static boolean enabled = true;
	/** null = musik bawaan. */
	private static Place place, next;
	private static int nextAge, wait;
	private static Song song;
	/** Lagu yang pernah diputar, yang terbaru di depan. */
	private static final List<String> HISTORY = new ArrayList<>();

	private Backsound() {}

	/** Musik bawaan harus diam. */
	public static boolean takesOver() {
		return enabled && place != null;
	}

	/** Untuk tes. */
	public static String playing() {
		return song == null ? "-" : song.name;
	}

	public static Place place() {
		return place;
	}

	public static void tick(Minecraft mc) {
		Place now = enabled ? find(mc) : null;
		if (now != next) {
			next = now;
			nextAge = 0;
		}
		boolean moved = place != null && place != Place.TITLE && next != null && next != Place.TITLE;
		if (next != place && (!moved || next.isFight() || next == Place.FAREWELL || next == Place.JUKEBOX || ++nextAge > SETTLE)) {
			place = next;
			wait = 20;
		}
		if (song != null && !mc.getSoundManager().isActive(song) && ++song.lost > 20) {
			// Selesai, memudar karena pindah tempat, atau semua suara dihentikan game saat pindah dunia. Hanya yang pertama diikuti hening panjang.
			wait = place == null || place.loop || !place.songs.contains(song.name) || song.fade > 0 ? 0 : place.rest + RANDOM.nextInt(place.rest + 1);
			song = null;
		}
		if (song != null) {
			if (place == null || !place.songs.contains(song.name)) {
				song.leave(place != null && place.isFight() ? 14 : 50);
			} else if (place.loop && place.songs.size() > 1 && song.age > LOOP_LIMIT) {
				song.leave(60);
			}
			return;
		}
		if (place == null || place.songs.isEmpty() || --wait > 0 || mc.options.getSoundSourceVolume(SoundSource.MUSIC) <= 0) {
			return;
		}
		song = new Song(pick(place.songs), place.loop, mc);
		mc.getSoundManager().play(song);
	}

	/** Lagu tenang yang tidak medieval. Hanya ada di alam terbuka. */
	public static boolean isPlain(String song) {
		return song.startsWith("alami_") || song.equals(VANILLA);
	}

	/** Lagu medieval dan lagu tenang berselang-seling, mulai dari yang tenang. Di dalam jenisnya acak, tetapi separuh yang paling baru diputar tidak ikut diundi. */
	private static String pick(List<String> all) {
		boolean plain = all.stream().anyMatch(Backsound::isPlain) && (HISTORY.isEmpty() || !isPlain(HISTORY.getFirst()));
		List<String> songs = all.stream().filter(song -> isPlain(song) == plain).toList(), fresh = new ArrayList<>(songs);
		HISTORY.stream().filter(songs::contains).limit(songs.size() / 2).forEach(fresh::remove);
		String name = fresh.get(RANDOM.nextInt(fresh.size()));
		HISTORY.remove(name);
		HISTORY.addFirst(name);
		return name;
	}

	private static Place find(Minecraft mc) {
		if (mc.level == null || mc.player == null) {
			return Place.TITLE;
		}
		BlockPos at = mc.player.blockPosition();
		int floor = HydraRun.isInside(mc.level) ? HydraFloors.floorAt(at.getX()) : -1;
		if (((BossHealthOverlayAccessor) mc.gui.hud.getBossOverlay()).mineadd$events().values().stream().anyMatch(bar -> BossBars.isOurs(bar.getName()))) {
			return floor == HydraFloors.LAIR ? Place.LAST : floor >= 50 ? Place.DEEP_BOSS : Place.BOSS;
		}
		if (jukebox(mc, at)) {
			return Place.JUKEBOX;
		}
		if (HydraRun.isInside(mc.level)) {
			return HydraFloors.isSafe(floor) ? Place.CALM : Place.ofFloor(floor);
		}
		if (Skin.inDungeon()) {
			DeepPlace.Zone deep = DeepPlace.zone(mc.player.position());
			if (deep != null) {
				return deep == DeepPlace.Zone.HALL || deep == DeepPlace.Zone.GORGE ? Place.DEEP_BOSS : Place.HUSH;
			}
			int cave = CaveMood.floorAt(mc.player.position());
			return cave == CaveMood.SAFE ? Place.CALM : cave >= 0 && cave < CaveMood.SAFE ? Place.CAVE : Place.DEEP_CAVE;
		}
		if (Vista.isInside(mc.level)) {
			return CutsceneCamera.isActive() ? Place.FAREWELL : Place.VILLAGE;
		}
		if (mc.level.dimension() != Level.OVERWORLD) {
			return null;
		}
		long time = Math.floorMod(mc.level.getOverworldClockTime(), 24000L);
		boolean night = time > 12800 && time < 23200;
		if (village(mc)) {
			return night ? Place.VILLAGE_NIGHT : Place.VILLAGE;
		}
		if (at.getY() < mc.level.getSeaLevel() - CAVE_DEPTH && !mc.level.canSeeSky(at)) {
			return at.getY() < 0 ? Place.DEEP_CAVE : Place.CAVE;
		}
		Holder<Biome> biome = mc.level.getBiome(at);
		if (mc.level.isRaining() && mc.level.precipitationAt(at) == Biome.Precipitation.RAIN) {
			return Place.RAIN;
		}
		if (night) {
			return Place.NIGHT;
		}
		return biome.is(BiomeTags.IS_OCEAN) || biome.is(BiomeTags.IS_BEACH) ? Place.SEA
				: biome.value().coldEnoughToSnow(at, mc.level.getSeaLevel()) ? Place.SNOW
				: biome.is(Biomes.DESERT) || biome.is(BiomeTags.IS_BADLANDS) || biome.is(BiomeTags.IS_SAVANNA) ? Place.DESERT
				: biome.is(BiomeTags.IS_FOREST) || biome.is(BiomeTags.IS_TAIGA) || biome.is(BiomeTags.IS_JUNGLE) ? Place.FOREST
				: Place.DAY;
	}

	private static boolean village(Minecraft mc) {
		if (mc.level.getGameTime() % 20 != 0 && next != null) {
			return isVillage(next); // cukup dihitung sekali per detik
		}
		int reach = isVillage(place) ? VILLAGE_OUT : VILLAGE_IN;
		return mc.level.getEntitiesOfClass(Villager.class, mc.player.getBoundingBox().inflate(reach, 24, reach)).size() >= VILLAGERS;
	}

	private static boolean isVillage(Place place) {
		return place == Place.VILLAGE || place == Place.VILLAGE_NIGHT;
	}

	private static boolean jukebox(Minecraft mc, BlockPos at) {
		for (var record : ((LevelEventHandlerAccessor) ((ClientLevelAccessor) mc.level).mineadd$events()).mineadd$records().entrySet()) {
			if (record.getKey().closerThan(at, JUKEBOX_RANGE) && mc.getSoundManager().isActive(record.getValue())) {
				return true;
			}
		}
		return false;
	}

	/** Satu lagu yang sedang diputar: masuk pelan, dan memudar kalau ditinggalkan. */
	private static final class Song extends AbstractTickableSoundInstance {
		private static final int RISE = 30;
		final String name;
		/** Tick sejak suaranya tidak lagi terdengar. Sesudah play() butuh beberapa tick sampai benar-benar mulai. */
		int lost;
		private int fade, age;

		Song(String name, boolean loop, Minecraft mc) {
			super(name.equals(VANILLA) ? vanilla(mc)
					: SoundEvent.createVariableRangeEvent(Mineadd.id("music." + name)), SoundSource.MUSIC, SoundInstance.createUnseededRandom());
			this.name = name;
			looping = loop;
			attenuation = Attenuation.NONE;
			relative = true;
			volume = 0;
		}

		/** Lagu Minecraft untuk tempat ini, sama dengan yang akan dipilih Minecraft sendiri. */
		private static SoundEvent vanilla(Minecraft mc) {
			Music music = mc.getSituationalMusic();
			return (music == null ? Musics.GAME : music).sound().value();
		}

		void leave(int ticks) {
			fade = fade == 0 ? ticks : Math.min(fade, ticks);
		}

		@Override
		public boolean canStartSilent() {
			return true;
		}

		@Override
		public void tick() {
			age++;
			volume = fade > 0 ? volume - 1f / fade : Math.min(1, volume + 1f / RISE);
			if (volume <= 0) {
				volume = 0;
				stop();
			}
		}
	}
}
