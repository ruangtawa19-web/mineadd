package com.mineadd.magic;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.server.level.ServerLevel;

/** Bagian skill yang terjadi beberapa tick kemudian. Tidak disimpan: yang belum terjadi hilang saat dunia ditutup. */
public final class Later {
	private record Job(long at, Runnable action) {}

	private static final Map<ServerLevel, List<Job>> JOBS = new WeakHashMap<>();

	private Later() {}

	public static void run(ServerLevel level, int delay, Runnable action) {
		if (delay <= 0) {
			action.run();
		} else {
			JOBS.computeIfAbsent(level, l -> new ArrayList<>()).add(new Job(level.getGameTime() + delay, action));
		}
	}

	public static void tick(ServerLevel level) {
		List<Job> jobs = JOBS.get(level);
		if (jobs == null || jobs.isEmpty()) {
			return;
		}
		List<Job> due = jobs.stream().filter(j -> j.at <= level.getGameTime()).toList();
		jobs.removeAll(due); // dulu, karena yang dijalankan boleh menambah pekerjaan baru
		due.forEach(j -> j.action.run());
	}

	public static void clearAll() {
		JOBS.clear();
	}
}
