package com.mineadd.story;

import com.mineadd.Balance;
import com.mineadd.Mineadd;
import com.mineadd.dungeon.DungeonRun;
import com.mineadd.entity.CompanionEntity;
import com.mineadd.entity.GravewardenEntity;
import com.mineadd.entity.boss.HydraBoss;
import com.mineadd.entity.monster.CaveMob;
import com.mineadd.magic.Vitals;
import com.mineadd.net.BannerPayload;
import com.mineadd.net.CutscenePayload;
import com.mineadd.net.CutscenePayload.Fade;
import com.mineadd.net.CutscenePayload.Shot;
import com.mineadd.net.HudPayload;
import com.mineadd.net.TalkPayload;
import com.mineadd.registry.ModBlocks;
import com.mineadd.registry.ModEntities;
import com.mineadd.registry.ModMonsters;
import com.mineadd.registry.ModParticles;
import com.mineadd.registry.ModParticles.Element;
import com.mineadd.registry.ModSounds;
import com.mineadd.showcase.Fx;
import com.mineadd.showcase.Showcase;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.Holder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Bagian kedua prolog, sesudah jebakan teleport: kedatangan, pelarian, lorong yang terlalu sepi, dan ruang gelap.
 * Makhluk di ruang gelap tidak pernah diperlihatkan atau disebut namanya, di kode ini pun tidak ada wujudnya.
 */
public final class Descent {
	public enum Stage { OFF, ARRIVE, FLEE, QUIET, DARK, BLACK }

	/** Semua mob milik bagian ini. */
	public static final String TAG = "mineadd_story";
	private static final int ARRIVAL_X = 44, ARRIVAL_LENGTH = 176, STRIKE = 131;
	/** Tempat bangkit selama pelarian. */
	private static final int[] CHECKPOINTS = {ARRIVAL_X, 92, 140, DeepPlace.EDGE + 6, DeepPlace.BRIDGE_END + 5};

	/** Pengejar: ukuran modelnya, dan tempat munculnya di belakang rombongan. */
	private record Hunter(EntityType<? extends Mob> type, double scale, double x, double z) {}

	private static final List<Hunter> HUNTERS = List.of(
			new Hunter(ModMonsters.CRACKED_GOLEM, 2.3, 16, 0),
			new Hunter(ModMonsters.EMBER_KING, 2.4, 12, -13),
			new Hunter(ModMonsters.FROST_KNIGHT, 2.6, 13, 13),
			new Hunter(ModMonsters.GARGOYLE, 3.2, 22, -19),
			new Hunter(ModMonsters.EMBER_HOUND, 3, 23, 18));

	/** Kalimat di lorong sepi, menurut sejauh apa pemain sudah berjalan. */
	private record Line(int x, EntityType<? extends CompanionEntity> who, String key) {}

	private static final List<Line> QUIET_LINES = List.of(
			new Line(272, ModEntities.MIRA, "silence"), new Line(292, ModEntities.LIO, "bones"),
			new Line(318, ModEntities.NESHA, "claws"), new Line(344, ModEntities.RHODAN, "empty"),
			new Line(368, ModEntities.KAEL, "door"));

	private final DeepBuilder builder = new DeepBuilder();
	private int built;
	private Stage stage = Stage.OFF;
	/** Tick sejak tahap ini dimulai. */
	private int age;
	/** Mob tahap ini sudah dimunculkan sejak world dibuka. */
	private boolean staged;
	private int reached, lines, collapse = -1;
	private final List<CompanionEntity> party = new ArrayList<>();
	private final List<Mob> hunters = new ArrayList<>();
	private GravewardenEntity victim;

	public Stage stage() {
		return stage;
	}

	public boolean isActive() {
		return stage != Stage.OFF;
	}

	/** Pasang dungeonnya di latar. @return sudah siap didatangi */
	public boolean prepare(ServerLevel level, long millis) {
		if (built != DeepBuilder.VERSION && builder.build(level, millis)) {
			built = DeepBuilder.VERSION;
		}
		return built == DeepBuilder.VERSION;
	}

	public void begin(ServerLevel level, List<ServerPlayer> players) {
		DeepBuilder.restore(level);
		enter(Stage.ARRIVE);
		reached = ARRIVAL_X;
		collapse = -1;
		lines = 0;
		setUp(level);
		players.forEach(p -> move(level, p, spot(p, players, ARRIVAL_X)));
		if (!Showcase.start(level, DeepPlace.at(ARRIVAL_X, 0, 0), arrival(level), null, null)) {
			enter(Stage.FLEE);
		}
	}

	public void cancel(ServerLevel level) {
		if (stage == Stage.OFF) {
			return;
		}
		Showcase.cancel(level);
		clear(level);
		stage = Stage.OFF;
	}

	private void enter(Stage next) {
		stage = next;
		age = 0;
		Mineadd.LOG.info("Prolog bagian dua: {}", next);
	}

	/** Dipanggil tiap tick selama ada pemain di dalam. */
	public void tick(ServerLevel level, List<ServerPlayer> players) {
		if (stage == Stage.OFF) {
			return;
		}
		if (!staged) {
			resume(level, players);
		}
		age++;
		for (ServerPlayer p : players) {
			if (p.getY() < DeepPlace.ORIGIN.getY() + DeepPlace.LOST) {
				fall(level, p);
			}
		}
		int first = players.stream().mapToInt(Descent::x).max().orElse(0), last = players.stream().mapToInt(Descent::x).min().orElse(0);
		switch (stage) {
			case ARRIVE -> {
				if (!Showcase.isRunning(level)) {
					enter(Stage.FLEE);
					discardVictim();
					title(players, "run", 0xF4715C);
					talk(players, ModEntities.GARRAN, "run");
				}
			}
			case FLEE -> flee(level, players, first, last);
			case QUIET -> quiet(level, players, first, last);
			case DARK -> dark(level, players);
			case BLACK -> { }
			default -> { }
		}
		if (stage != Stage.BLACK) {
			if (level.getGameTime() % 10 == 0) {
				sendHud(players, false);
			}
			gather(level, players, first);
		}
		if (level.getGameTime() % 20 == 0) {
			sweep(level);
		}
	}

	// ---------- kedatangan ----------

	private Showcase.Script arrival(ServerLevel level) {
		Vec3 golemAt = DeepPlace.at(HUNTERS.getFirst().x, 0, 0.5), wardenAt = DeepPlace.at(27, 0, 0.5);
		List<Showcase.Step> steps = new ArrayList<>();
		steps.add(new Showcase.Step(1, () -> {
			victim = add(level, ModEntities.GRAVEWARDEN, wardenAt, 90);
			victim.setNoAi(true);
			victim.setCustomNameVisible(false);
			sound(level, wardenAt, ModSounds.BEAST_BREATH, 3, 0.8f);
		}));
		steps.add(new Showcase.Step(58, () -> {
			Mob golem = hunt(level, HUNTERS.getFirst());
			if (golem instanceof HydraBoss boss) {
				boss.awaken(golemAt, 9999, 1);
			}
		}));
		steps.add(new Showcase.Step(112, () -> {
			if (!hunters.isEmpty() && hunters.getFirst() instanceof CaveMob golem && victim != null) {
				golem.setTarget(victim);
				golem.startAttack();
			}
		}));
		steps.add(new Showcase.Step(STRIKE, () -> {
			Vec3 body = wardenAt.add(0, 1.8, 0);
			discardVictim();
			Fx.hit(level, body, Element.STONE, 3.4);
			Fx.burst(level, body, ModParticles.BONE, 90, 1.1, 0.45);
			Fx.debris(level, wardenAt, 120, 2.2);
			Fx.shock(level, wardenAt, Element.STONE, 10);
			Fx.boom(level, wardenAt, 2);
		}));
		steps.add(new Showcase.Step(STRIKE + 6, () -> {
			HUNTERS.stream().skip(1).forEach(h -> {
				Mob mob = hunt(level, h);
				Fx.burst(level, mob.position().add(0, 2, 0), ModParticles.SMOKE, 40, 2, 0.05);
			});
			sound(level, golemAt, ModSounds.BEAST_GROWL, 4, 0.9f);
		}));
		List<Shot> shots = List.of(
				new Shot(0, 0, DeepPlace.at(92, 34, -24), DeepPlace.at(44, 6, 0)),
				new Shot(1, 54, DeepPlace.at(66, 9, -9), DeepPlace.at(38, 4, 0)),
				new Shot(56, 0, DeepPlace.at(36, 1.4, 5), DeepPlace.at(24, 4, 0)),
				new Shot(57, 60, DeepPlace.at(39, 2.4, 6), DeepPlace.at(18, 7, 0)),
				new Shot(118, 0, DeepPlace.at(34, 1.2, -5), DeepPlace.at(24, 5, 0)),
				new Shot(STRIKE + 4, 0, DeepPlace.at(40, 3, 0), DeepPlace.at(16, 7, 0)),
				new Shot(STRIKE + 5, 36, DeepPlace.at(47, 5, 0), DeepPlace.at(14, 6, 0)));
		CutscenePayload camera = new CutscenePayload(ARRIVAL_LENGTH, Component.empty(), Component.empty(), new CutscenePayload.Caption(9999, true), shots,
				List.of(new Fade(0, 0xFFFFFF, 0, 16, 14), new Fade(ARRIVAL_LENGTH - 8, 0, 6, 3, 8)));
		return new Showcase.Script(camera, steps);
	}

	private void discardVictim() {
		if (victim != null) {
			victim.discard();
			victim = null;
		}
	}

	// ---------- pelarian ----------

	private void flee(ServerLevel level, List<ServerPlayer> players, int first, int last) {
		if (hunters.isEmpty() && collapse < 0) {
			HUNTERS.forEach(h -> hunt(level, new Hunter(h.type, h.scale, h.x + reached - ARRIVAL_X, h.z)));
		}
		for (int c : CHECKPOINTS) {
			if (last >= c && c > reached) {
				reached = c;
			}
		}
		if (collapse < 0) {
			drive(players);
			if (level.getGameTime() % 34 == 0 && !hunters.isEmpty()) {
				Mob near = hunters.get(level.getRandom().nextInt(hunters.size()));
				sound(level, near.position(), ModSounds.BEAST_GROWL, 3, 0.9f + level.getRandom().nextFloat() * 0.3f);
				Fx.shake(level, near.position(), 34, 0.3f, 6);
			}
			if (age == 150) {
				talk(players, ModEntities.KAEL, "outmatched");
			}
			if (first > DeepPlace.EDGE - 24 && lines == 0) {
				lines = 1;
				talk(players, ModEntities.ARIA, "bridge");
			}
			if (last >= DeepPlace.BRIDGE_END + 3) {
				collapse = 0;
				// Sudah di seberang: tidak boleh tumbang lagi karena sisa serangan yang terlanjur dilepas
				players.forEach(p -> Vitals.of(p).protect(150));
				talk(players, ModEntities.TOREN, "collapse");
			}
		} else {
			crumble(level);
			hunters.forEach(h -> h.setTarget(null));
			if (++collapse == 130) {
				hunters.forEach(Entity::discard);
				hunters.clear();
				party.forEach(CompanionEntity::stopFleeing);
				lines = 0;
				enter(Stage.QUIET);
				talk(players, ModEntities.ELDWYN, "afraid");
				return;
			}
		}
		if (level.getGameTime() % 8 == 0) {
			run(players, last);
		}
	}

	/** Rombongan berlari sedikit di depan pemain yang paling belakang, menyempit di jembatan. */
	private void run(List<ServerPlayer> players, int last) {
		double lead = players.stream().filter(p -> x(p) == last).mapToDouble(Entity::getZ).findFirst().orElse(0) - DeepPlace.ORIGIN.getZ();
		for (int i = 0; i < party.size(); i++) {
			double x = Math.min(collapse < 0 ? DeepPlace.GORGE_END - 5 - i / 3 : DeepPlace.RIBCAGE, last + 5 + i / 2 * 2.4), side = (i % 2 == 0 ? -1 : 1) * (2 + i % 4);
			boolean narrow = x > DeepPlace.EDGE - 12;
			double z = narrow ? Math.clamp(side, -2.6, 2.6) : Math.clamp(lead, -14, 14) + side;
			CompanionEntity c = party.get(i);
			double behind = last - x(c);
			c.flee(DeepPlace.at(x, 0, z + 0.5), behind > 2 ? 1.75 : behind > -6 ? 1.45 : 1.1);
		}
	}

	/** Badan mereka terlalu lebar untuk pencari jalan bawaan, jadi langsung dituntun ke mangsanya: jalannya rata dan kosong. */
	private void drive(List<ServerPlayer> players) {
		if (age < 24) {
			return;
		}
		for (Mob h : hunters) {
			ServerPlayer prey = players.stream().min(Comparator.comparingDouble(h::distanceToSqr)).orElse(null);
			if (prey == null) {
				return;
			}
			h.setTarget(prey);
			if (h instanceof CaveMob mob && mob.isActing()) {
				continue;
			}
			double gap = Math.sqrt(h.distanceToSqr(prey)) - h.getBbWidth() / 2;
			h.getNavigation().stop();
			// Yang tertinggal mempercepat, yang sudah dekat sedikit melambat: selalu terasa di belakang, tapi bisa ditinggal dengan berlari
			h.getMoveControl().setWantedPosition(prey.getX(), h.getY(), x(h) > DeepPlace.EDGE - 10 ? DeepPlace.ORIGIN.getZ() + 0.5 : prey.getZ(), gap > 22 ? 1.7 : gap > 9 ? 1.05 : 0.86);
		}
	}

	/** Jembatan runtuh dari ujung pemain ke arah para pengejar. */
	private void crumble(ServerLevel level) {
		int from = DeepPlace.BRIDGE_END - 4 - collapse;
		if (from < DeepPlace.EDGE + 4) {
			return;
		}
		for (int y = -16; y < 4; y++) {
			for (int z = -DeepPlace.BRIDGE - 1; z <= DeepPlace.BRIDGE + 1; z++) {
				if (DeepPlace.isBridge(from, y, z)) {
					level.setBlock(DeepPlace.ORIGIN.offset(from, y, z), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
				}
			}
		}
		Vec3 at = DeepPlace.at(from, -1, 0.5);
		Fx.debris(level, at, 26, 2);
		if (collapse % 7 == 0) {
			sound(level, at, ModSounds.blast(Element.STONE), 3, 0.7f);
			Fx.shake(level, at, 60, 0.35f, 9);
		}
	}

	// ---------- lorong sepi ----------

	private void quiet(ServerLevel level, List<ServerPlayer> players, int first, int last) {
		if (level.getGameTime() % 8 == 0) {
			walk(players, last);
		}
		reached = Math.max(reached, last >= DeepPlace.DOOR - 40 ? DeepPlace.DOOR - 40 : last >= 300 ? 300 : reached);
		if (lines < QUIET_LINES.size() && first >= QUIET_LINES.get(lines).x) {
			Line line = QUIET_LINES.get(lines++);
			talk(players, line.who, line.key);
		}
		if (first > 300 && age % 150 == 0) {
			Vec3 at = DeepPlace.at(DeepPlace.DARK + 20, 4, 0);
			sound(level, at, SoundEvents.WARDEN_HEARTBEAT, 7, 0.5f);
			Fx.shake(level, at, 130, 0.14f, 12);
			// Debu rontok dari langit-langit
			players.forEach(p -> Fx.burst(level, p.position().add(0, 9, 0), ModParticles.DUST, 14, 5, 0.01));
		}
		if (last > DeepPlace.DARK + 9) {
			enter(Stage.DARK);
			reached = DeepPlace.DARK + 12;
			party.forEach(CompanionEntity::stopFleeing);
			for (int i = 0; i < party.size(); i++) {
				double a = Math.PI * 2 * i / party.size();
				CompanionEntity c = party.get(i);
				if (x(c) < DeepPlace.DARK + 4) {
					Vec3 at = DeepPlace.at(DeepPlace.DARK + 14 + Math.cos(a) * 4, 0, Math.sin(a) * 4);
					c.teleportTo(at.x, at.y, at.z);
				}
			}
			shutDoor(level);
		}
	}

	/** Berjalan pelan di sekeliling pemain, sebagian di depannya, dan satu per satu melewati celah pintu. */
	private void walk(List<ServerPlayer> players, int last) {
		double middle = players.stream().filter(p -> x(p) == last).mapToDouble(Entity::getZ).findFirst().orElse(0) - DeepPlace.ORIGIN.getZ();
		for (int i = 0; i < party.size(); i++) {
			CompanionEntity c = party.get(i);
			double x = Math.min(DeepPlace.LENGTH - 20, last + 7 - i * 1.5), side = (i % 2 == 0 ? -1 : 1) * (2 + i % 3);
			boolean door = Math.max(x, x(c)) > DeepPlace.DOOR - 7 && Math.min(x, x(c)) < DeepPlace.DARK + 1;
			c.flee(DeepPlace.at(x, 0, door ? 0.5 : Math.clamp(middle, -6, 6) + side), Math.abs(x - x(c)) > 6 ? 1.5 : 1);
		}
	}

	private static void shutDoor(ServerLevel level) {
		for (int x = DeepPlace.DOOR; x < DeepPlace.DOOR + 2; x++) {
			for (int z = -1; z <= 1; z++) {
				for (int y = 0; y < 5; y++) {
					level.setBlock(DeepPlace.ORIGIN.offset(x, y, z), DeepPlace.state(ModBlocks.BOSS_DOOR), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
				}
			}
		}
		Vec3 at = DeepPlace.at(DeepPlace.DOOR + 2, 2, 0.5);
		sound(level, at, ModSounds.BOOM, 2, 0.5f);
		sound(level, at, SoundEvents.IRON_DOOR_CLOSE, 3, 0.5f);
		Fx.shake(level, at, 50, 0.4f, 10);
	}

	// ---------- ruang gelap ----------

	private void dark(ServerLevel level, List<ServerPlayer> players) {
		switch (age) {
			case 40 -> talk(players, ModEntities.GARRAN, "everyone");
			case 120 -> talk(players, ModEntities.SELIN, "blind");
			case 200 -> talk(players, ModEntities.ELDWYN, "plan");
			case 285 -> talk(players, ModEntities.TOREN, "wind");
			case 262 -> around(level, players, ModSounds.BEAST_BREATH, 13, 180, 2);
			case 318 -> around(level, players, ModSounds.BEAST_BREATH, 10, 70, 3);
			case 340 -> around(level, players, ModSounds.BEAST_GROWL, 9, -90, 3);
			case 352 -> talk(players, ModEntities.ARIA, "light");
			case 366 -> around(level, players, ModSounds.BEAST_BREATH, 3, 170, 4);
			case 382 -> {
				around(level, players, ModSounds.BEAST_ROAR, 1, 180, 6);
				players.forEach(p -> Fx.shake(level, p.position(), 8, 1.4f, 14));
			}
			case 390 -> {
				// Semua bar nyawa rombongan habis di saat yang sama, sekejap sebelum pemain sendiri
				party.forEach(Entity::discard);
				party.clear();
				sendHud(players, true);
			}
			case 395 -> {
				enter(Stage.BLACK);
				players.forEach(p -> {
					ServerPlayNetworking.send(p, Finale.black(200));
					ServerPlayNetworking.send(p, new HudPayload("deep_none", -1, 0, 1, List.of()));
					p.playNotifySound(ModSounds.CRUSH, SoundSource.HOSTILE, 1, 1);
					Vitals.of(p).protect(400);
				});
			}
			default -> { }
		}
		if (age > 150 && age < 380 && age % (age > 300 ? 14 : 26) == 0) {
			players.forEach(p -> p.playNotifySound(SoundEvents.WARDEN_HEARTBEAT, SoundSource.HOSTILE, age > 300 ? 1.4f : 0.8f, 0.7f));
		}
	}

	/** Suara di sekeliling tiap pemain; angle dari arah pandangnya, 180 = tepat di belakang. */
	private static void around(ServerLevel level, List<ServerPlayer> players, SoundEvent sound, double distance, float angle, float volume) {
		for (ServerPlayer p : players) {
			Vec3 at = p.getEyePosition().add(Vec3.directionFromRotation(0, p.getYRot() + angle).scale(distance));
			p.connection.send(new ClientboundSoundPacket(Holder.direct(sound), SoundSource.HOSTILE, at.x, at.y, at.z, volume, 1, level.getRandom().nextLong()));
		}
	}

	/** Layar sudah hitam cukup lama: penutupnya boleh mulai. */
	public boolean isOver() {
		return stage == Stage.BLACK && age >= 90;
	}

	// ---------- umum ----------

	/** Tumbang atau jatuh: bangkit di titik aman terakhir, dan para pengejar mundur supaya ada kesempatan. */
	public void fall(ServerLevel level, ServerPlayer player) {
		player.setHealth(player.getMaxHealth());
		player.clearFire();
		player.removeAllEffects();
		Vitals.of(player).protect(Balance.FALL_SAFE);
		int back = stage == Stage.FLEE && collapse >= 0 ? DeepPlace.BRIDGE_END + 6 : reached;
		move(level, player, DeepPlace.at(back, 0, 0.5));
		if (stage == Stage.FLEE && collapse < 0) {
			for (int i = 0; i < hunters.size(); i++) {
				Hunter from = HUNTERS.get(i);
				Vec3 at = DeepPlace.at(Math.max(from.x, back - 26 - i), 0.2, back > DeepPlace.EDGE - 8 ? 0 : from.z);
				hunters.get(i).teleportTo(at.x, at.y, at.z);
			}
		}
		ServerPlayNetworking.send(player, new BannerPayload(Component.translatable("mineadd.title.fallen"), Component.translatable("mineadd.title.fallen.deep"), 0xF4715C));
	}

	/** Tempat pemain yang baru bergabung. */
	public Vec3 checkpoint() {
		return DeepPlace.at(reached, 0, 0.5);
	}

	/** World dibuka lagi di tengah cerita: ulangi tahap ini dari titik amannya. */
	private void resume(ServerLevel level, List<ServerPlayer> players) {
		if (stage == Stage.ARRIVE) {
			enter(Stage.FLEE);
		} else if (stage == Stage.BLACK) {
			enter(Stage.DARK);
		}
		age = 0;
		lines = 0;
		collapse = -1;
		if (stage == Stage.FLEE) {
			DeepBuilder.restore(level);
		}
		setUp(level);
		players.forEach(p -> move(level, p, checkpoint()));
	}

	private void setUp(ServerLevel level) {
		clear(level);
		staged = true;
		int i = 0;
		for (EntityType<? extends CompanionEntity> type : DungeonRun.party()) {
			double a = Math.PI * 2 * i++ / 10;
			CompanionEntity c = add(level, type, DeepPlace.at(reached + Math.cos(a) * 3.2, 0, 0.5 + Math.sin(a) * 3.2), -90);
			c.setPermanentlyInvulnerable(true); // tidak ada yang tumbang sebelum waktunya
			party.add(c);
		}
	}

	private void clear(ServerLevel level) {
		discardVictim();
		party.forEach(Entity::discard);
		party.clear();
		hunters.forEach(Entity::discard);
		hunters.clear();
		sweep(level);
	}

	/** Sisa dari sebelum world ditutup, yang baru terlihat saat chunk-nya dimuat. */
	private void sweep(ServerLevel level) {
		level.getEntitiesOfClass(Mob.class, new AABB(DeepPlace.at(-8, DeepPlace.LOW, -DeepPlace.SIDE), DeepPlace.at(DeepPlace.LENGTH, DeepPlace.HIGH, DeepPlace.SIDE)),
				m -> m.entityTags().contains(TAG) && m != victim && !party.contains(m) && !hunters.contains(m)).forEach(Entity::discard);
		hunters.removeIf(h -> {
			if (h.getY() < DeepPlace.ORIGIN.getY() + DeepPlace.LOST) {
				h.discard();
			}
			return h.isRemoved();
		});
	}

	/** Yang tertinggal jauh atau jatuh muncul lagi di dekat pemain. */
	private void gather(ServerLevel level, List<ServerPlayer> players, int first) {
		if (stage == Stage.ARRIVE || level.getGameTime() % 10 != 0) {
			return;
		}
		for (CompanionEntity c : party) {
			ServerPlayer near = players.stream().min(Comparator.comparingDouble(c::distanceToSqr)).orElse(null);
			if (near != null && (near.distanceToSqr(c) > 26 * 26 || c.getY() < DeepPlace.ORIGIN.getY() - 4)) {
				c.getNavigation().stop();
				c.teleportTo(near.getX() - 2, Math.max(near.getY(), DeepPlace.ORIGIN.getY()), near.getZ() + (near.getZ() > DeepPlace.ORIGIN.getZ() ? -1.2 : 1.2));
			}
		}
	}

	private Mob hunt(ServerLevel level, Hunter h) {
		Mob mob = add(level, h.type, DeepPlace.at(h.x, 0, h.z + 0.5), -90);
		mob.getAttribute(Attributes.SCALE).setBaseValue(h.scale);
		mob.getAttribute(Attributes.MAX_HEALTH).setBaseValue(Balance.HUNTER_HEALTH);
		mob.setHealth(mob.getMaxHealth());
		mob.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(Balance.HUNTER_DAMAGE);
		mob.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(Balance.HUNTER_SPEED);
		mob.getAttribute(Attributes.STEP_HEIGHT).setBaseValue(3);
		mob.getAttribute(Attributes.FOLLOW_RANGE).setBaseValue(90);
		mob.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1);
		hunters.add(mob);
		return mob;
	}

	private static <T extends Mob> T add(ServerLevel level, EntityType<T> type, Vec3 at, float yaw) {
		T mob = type.create(level, net.minecraft.world.entity.EntitySpawnReason.EVENT);
		mob.snapTo(at.x, at.y, at.z, yaw, 0);
		mob.setYBodyRot(yaw);
		mob.setYHeadRot(yaw);
		mob.finalizeSpawn(level, level.getCurrentDifficultyAt(mob.blockPosition()), EntitySpawnReason.EVENT, null);
		mob.setPersistenceRequired();
		mob.addTag(TAG);
		level.addFreshEntity(mob);
		return mob;
	}

	private static int x(Entity e) {
		return e.getBlockX() - DeepPlace.ORIGIN.getX();
	}

	private static Vec3 spot(ServerPlayer p, List<ServerPlayer> players, int x) {
		return DeepPlace.at(x, 0, 0.5 + (players.indexOf(p) - (players.size() - 1) / 2.0) * 1.2);
	}

	private static void move(ServerLevel level, ServerPlayer p, Vec3 at) {
		p.stopRiding();
		p.setDeltaMovement(Vec3.ZERO);
		p.resetFallDistance();
		p.teleportTo(level, at.x, at.y, at.z, java.util.Set.of(), -90, 0, true);
	}

	private void sendHud(List<ServerPlayer> players, boolean dead) {
		List<HudPayload.Member> members = DungeonRun.party().stream().map(type -> {
			CompanionEntity c = party.stream().filter(m -> m.getType() == type).findFirst().orElse(null);
			return new HudPayload.Member(EntityType.getKey(type).getPath(), type.getDescription(), dead ? 0 : 1, dead || c == null ? 0 : c.mana(), dead || c == null ? 0 : c.energy(), dead ? -1 : 0);
		}).toList();
		HudPayload hud = new HudPayload("deep_" + stage.name().toLowerCase(Locale.ROOT), -1, 0, 1, members);
		players.forEach(p -> ServerPlayNetworking.send(p, hud));
	}

	private static void talk(List<ServerPlayer> players, EntityType<? extends CompanionEntity> who, String key) {
		TalkPayload line = new TalkPayload(EntityType.getKey(who).getPath(), who.getDescription(), Component.translatable("mineadd.talk.deep." + key));
		players.forEach(p -> ServerPlayNetworking.send(p, line));
	}

	private static void title(List<ServerPlayer> players, String key, int rgb) {
		BannerPayload banner = new BannerPayload(Component.translatable("mineadd.title.deep." + key), Component.translatable("mineadd.title.deep." + key + ".sub"), rgb);
		players.forEach(p -> ServerPlayNetworking.send(p, banner));
	}

	private static void sound(ServerLevel level, Vec3 at, SoundEvent sound, float volume, float pitch) {
		Fx.sound(level, at, sound, volume, pitch);
	}

	public void save(CompoundTag tag) {
		tag.putString("stage", stage.name());
		tag.putInt("reached", reached);
		tag.putInt("built", built);
	}

	public void load(CompoundTag tag) {
		try {
			stage = Stage.valueOf(tag.getStringOr("stage", ""));
		} catch (IllegalArgumentException e) {
			stage = Stage.OFF;
		}
		reached = Math.max(ARRIVAL_X, tag.getIntOr("reached", 0));
		built = tag.getIntOr("built", 0);
	}
}
