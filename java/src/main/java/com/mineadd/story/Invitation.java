package com.mineadd.story;

import com.mineadd.dungeon.DungeonRun;
import com.mineadd.entity.CompanionEntity;
import com.mineadd.magic.Vitals;
import com.mineadd.net.BannerPayload;
import com.mineadd.net.HudPayload;
import com.mineadd.net.TalkPayload;
import com.mineadd.registry.ModEntities;
import com.mineadd.vista.Vista;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Awal prolog: di desa, sepuluh pendamping mengajak pemain, lalu semuanya berjalan ke gapura timur dan berangkat ke dungeon. */
public final class Invitation {
	/** Semua pendamping di desa, untuk membersihkan sisa dari sebelum world ditutup. */
	public static final String TAG = "mineadd_invitation";

	private record Line(EntityType<? extends CompanionEntity> who, String key) {}

	/** Tiap pendamping memperkenalkan kekuatannya sendiri. */
	private static final List<Line> LINES = List.of(new Line(ModEntities.GARRAN, "garran"), new Line(ModEntities.ARIA, "aria"), new Line(ModEntities.KAEL, "kael"),
			new Line(ModEntities.TOREN, "toren"), new Line(ModEntities.SELIN, "selin"), new Line(ModEntities.MIRA, "mira"), new Line(ModEntities.NESHA, "nesha"),
			new Line(ModEntities.RHODAN, "rhodan"), new Line(ModEntities.LIO, "lio"), new Line(ModEntities.ELDWYN, "eldwyn"), new Line(ModEntities.GARRAN, "go"));
	private static final int FIRST_LINE = 50, LINE = 74;
	/** Sejauh ini dari titik muncul berarti pemain sudah tidak mau menunggu ceritanya. */
	private static final int IMPATIENT = 18;

	private final List<CompanionEntity> party = new ArrayList<>();
	private int age;
	private boolean walking;

	public boolean isStaged() {
		return !party.isEmpty();
	}

	/** Dipanggil tiap tick selama ada tamu di desa. @return seseorang sudah sampai di gapura, waktunya berangkat */
	public boolean tick(ServerLevel level, List<ServerPlayer> guests) {
		if (party.isEmpty()) {
			setUp(level);
			title(guests);
		}
		age++;
		if (level.getGameTime() % 20 == 0) {
			sweep(level);
		}
		int line = age - FIRST_LINE;
		if (!walking && line >= 0 && line % LINE == 0 && line / LINE < LINES.size()) {
			talk(guests, LINES.get(line / LINE));
		}
		double front = guests.stream().mapToDouble(Entity::getX).max().orElseThrow();
		if (!walking && (line >= (LINES.size() - 1) * LINE || front > Vista.arrival().pos().x + IMPATIENT)) {
			walking = true;
			if (line < (LINES.size() - 1) * LINE) {
				talk(guests, LINES.getLast());
			}
		}
		if (level.getGameTime() % 10 == 0) {
			move(level, guests, front);
			hud(guests);
		}
		Vec3 gate = Vista.exit().pos();
		return guests.stream().anyMatch(p -> p.getX() > gate.x - 1 && p.getX() < gate.x + 12 && Math.abs(p.getZ() - gate.z) < 7);
	}

	/** Pemain baru tiba di tengah cerita. */
	public void title(List<ServerPlayer> guests) {
		BannerPayload banner = new BannerPayload(Component.translatable("mineadd.title.invite"), Component.translatable("mineadd.title.invite.sub"), 0xF7DC84);
		guests.forEach(p -> ServerPlayNetworking.send(p, banner));
	}

	private void setUp(ServerLevel level) {
		age = 0;
		walking = false;
		List<Vista.Spot> spots = Vista.companions();
		for (EntityType<? extends CompanionEntity> type : DungeonRun.party()) {
			Vista.Spot spot = spots.get(party.size());
			CompanionEntity c = type.create(level, net.minecraft.world.entity.EntitySpawnReason.EVENT);
			c.snapTo(spot.pos().x, spot.pos().y, spot.pos().z, spot.yaw(), 0);
			c.setYBodyRot(spot.yaw());
			c.setYHeadRot(spot.yaw());
			c.finalizeSpawn(level, level.getCurrentDifficultyAt(c.blockPosition()), EntitySpawnReason.EVENT, null);
			c.setPermanentlyInvulnerable(true);
			c.addTag(TAG);
			level.addFreshEntity(c);
			party.add(c);
		}
		sweep(level);
	}

	/** Selama mengobrol tetap di tempatnya; sesudahnya berjalan dua baris sedikit di depan pemain, dan menunggu yang lambat. */
	private void move(ServerLevel level, List<ServerPlayer> guests, double front) {
		List<Vista.Spot> spots = Vista.companions();
		Vec3 gate = Vista.exit().pos();
		for (int i = 0; i < party.size(); i++) {
			CompanionEntity c = party.get(i);
			if (!walking) {
				Vec3 home = spots.get(i).pos();
				if (c.position().subtract(home).horizontalDistanceSqr() > 1) {
					c.flee(home, 1);
				} else {
					c.stand();
				}
				continue;
			}
			double goal = Math.min(gate.x + 1 - i / 2 * 1.4, front + 9 - i / 2 * 1.6), z = gate.z + (i % 2 == 0 ? -1.4 : 1.4);
			// Jalur sejauh gapura terlalu panjang untuk dicari sekaligus
			double x = Math.clamp(goal, c.getX() - 12, c.getX() + 12);
			if (Math.abs(c.getX() - goal) < 1 && Math.abs(c.getZ() - z) < 1.2) {
				c.stand();
			} else {
				c.flee(new Vec3(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(x), Mth.floor(z)), z), Math.abs(goal - c.getX()) > 7 ? 1.4 : 1.05);
			}
		}
	}

	private void hud(List<ServerPlayer> guests) {
		List<HudPayload.Member> members = party.stream().map(c -> new HudPayload.Member(EntityType.getKey(c.getType()).getPath(), c.getType().getDescription(), 1, c.mana(), c.energy(), 0)).toList();
		HudPayload hud = new HudPayload(walking ? "depart" : "invite", -1, 0, 1, members);
		guests.forEach(p -> {
			ServerPlayNetworking.send(p, hud);
			Vitals.of(p).protect(20); // tidak ada bahaya di desa ini
		});
	}

	private static void talk(List<ServerPlayer> guests, Line line) {
		TalkPayload talk = new TalkPayload(EntityType.getKey(line.who).getPath(), line.who.getDescription(), Component.translatable("mineadd.talk.invite." + line.key));
		guests.forEach(p -> ServerPlayNetworking.send(p, talk));
	}

	/** Pendamping dari kunjungan sebelumnya yang baru terlihat saat chunk-nya dimuat. */
	private void sweep(ServerLevel level) {
		level.getEntitiesOfClass(CompanionEntity.class, AABB.ofSize(Vista.arrival().pos(), 160, 60, 160), c -> c.entityTags().contains(TAG) && !party.contains(c)).forEach(Entity::discard);
	}

	public void end() {
		party.forEach(Entity::discard);
		party.clear();
	}
}
