package com.mineadd.client.sound;

import com.mineadd.Mineadd;
import com.mineadd.client.mixin.BossHealthOverlayAccessor;
import com.mineadd.client.mixin.LevelRendererAccessor;
import com.mineadd.client.ui.Skin;
import com.mineadd.dungeon.CaveMood;
import com.mineadd.entity.BossBars;
import com.mineadd.hydra.HydraFloors;
import com.mineadd.hydra.HydraRun;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.level.Level;

/** Musik latar sesuai tempat, menggantikan musik bawaan. Nether, End, dan dimensi mod lain tetap memakai musiknya sendiri. Lagunya: models/lagu.py. */
public final class Backsound {
	/** loop = menyambung tanpa jeda. Yang lain selesai dulu, lalu hening antara rest dan dua kali rest (tick) sebelum lagu berikutnya. */
	public enum Place {
		TITLE(true, 0, "menu"),
		VILLAGE(false, 400, "desa_1", "desa_2"),
		DAY(false, 1000, "alam_1", "alam_2"),
		NIGHT(false, 900, "malam"),
		CAVE(false, 600, "gua_1"),
		DEEP_CAVE(false, 500, "gua_2"),
		CALM(false, 400, "aman"),
		UPPER(false, 500, "dalam_1", "gua_1"),
		MIDDLE(false, 500, "dalam_2", "gua_2"),
		LOWER(false, 500, "dalam_3"),
		BOSS(true, 0, "bos_1"),
		DEEP_BOSS(true, 0, "bos_2"),
		LAST(true, 0, "bos_3"),
		/** Sengaja hening: ada piringan hitam yang sedang diputar di dekat pemain. */
		JUKEBOX(false, 0);

		final boolean loop;
		final int rest;
		final List<String> songs;
		private int turn;

		Place(boolean loop, int rest, String... songs) {
			this.loop = loop;
			this.rest = rest;
			this.songs = List.of(songs);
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

	private static final RandomSource RANDOM = RandomSource.create();

	public static boolean enabled = true;
	/** null = musik bawaan. */
	private static Place place, next;
	private static int nextAge, wait;
	private static Song song;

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
		if (next != place && (!moved || next.isFight() || next == Place.JUKEBOX || ++nextAge > SETTLE)) {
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
			}
			return;
		}
		if (place == null || place.songs.isEmpty() || --wait > 0 || mc.options.getSoundSourceVolume(SoundSource.MUSIC) <= 0) {
			return;
		}
		song = new Song(place.songs.get(place.turn++ % place.songs.size()), place.loop);
		mc.getSoundManager().play(song);
	}

	private static Place find(Minecraft mc) {
		if (mc.level == null || mc.player == null) {
			return Place.TITLE;
		}
		BlockPos at = mc.player.blockPosition();
		int floor = HydraRun.isInside(mc.level) ? HydraFloors.floorAt(at.getX()) : -1;
		if (((BossHealthOverlayAccessor) mc.gui.getBossOverlay()).mineadd$events().values().stream().anyMatch(bar -> BossBars.isOurs(bar.getName()))) {
			return floor == HydraFloors.LAIR ? Place.LAST : floor >= 50 ? Place.DEEP_BOSS : Place.BOSS;
		}
		if (jukebox(mc, at)) {
			return Place.JUKEBOX;
		}
		if (HydraRun.isInside(mc.level)) {
			return HydraFloors.isSafe(floor) ? Place.CALM : floor < 30 ? Place.UPPER : floor < 70 ? Place.MIDDLE : Place.LOWER;
		}
		if (Skin.inDungeon()) {
			int cave = CaveMood.floorAt(mc.player.position());
			return cave == CaveMood.SAFE ? Place.CALM : cave >= 0 && cave < CaveMood.SAFE ? Place.CAVE : Place.DEEP_CAVE;
		}
		if (mc.level.dimension() != Level.OVERWORLD) {
			return null;
		}
		if (village(mc)) {
			return Place.VILLAGE;
		}
		if (at.getY() < mc.level.getSeaLevel() - CAVE_DEPTH && !mc.level.canSeeSky(at)) {
			return at.getY() < 0 ? Place.DEEP_CAVE : Place.CAVE;
		}
		long time = Math.floorMod(mc.level.getDayTime(), 24000L);
		return time > 12800 && time < 23200 ? Place.NIGHT : Place.DAY;
	}

	private static boolean village(Minecraft mc) {
		if (mc.level.getGameTime() % 20 != 0 && next != null) {
			return next == Place.VILLAGE; // cukup dihitung sekali per detik
		}
		int reach = place == Place.VILLAGE ? VILLAGE_OUT : VILLAGE_IN;
		return mc.level.getEntitiesOfClass(Villager.class, mc.player.getBoundingBox().inflate(reach, 24, reach)).size() >= VILLAGERS;
	}

	private static boolean jukebox(Minecraft mc, BlockPos at) {
		for (var record : ((LevelRendererAccessor) mc.levelRenderer).mineadd$records().entrySet()) {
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
		private int fade;

		Song(String name, boolean loop) {
			super(SoundEvent.createVariableRangeEvent(Mineadd.id("music." + name)), SoundSource.MUSIC, SoundInstance.createUnseededRandom());
			this.name = name;
			looping = loop;
			attenuation = Attenuation.NONE;
			relative = true;
			volume = 0;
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
			volume = fade > 0 ? volume - 1f / fade : Math.min(1, volume + 1f / RISE);
			if (volume <= 0) {
				volume = 0;
				stop();
			}
		}
	}
}
