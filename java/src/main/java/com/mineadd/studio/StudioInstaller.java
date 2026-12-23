package com.mineadd.studio;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.mineadd.Mineadd;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.util.GsonHelper;

/**
 * Memasang paket yang diseret ke jendela game. File .zip yang sedang dipakai terkunci di Windows, jadi paket baru
 * ditaruh di ruang tunggu dulu, lalu dipindahkan ke tempatnya saat game dibuka lagi.
 */
public final class StudioInstaller {
	private static final String WAITING = ".baru";
	private static final String REPLACED = ".lama";

	private StudioInstaller() {}

	public record Info(Path file, String namespace, int items, int mobs) {}

	/** @throws IOException kalau file itu bukan paket Studio yang bisa dipakai */
	public static Info inspect(Path file) throws IOException {
		try (StudioPack.Opened opened = StudioPack.open(file)) {
			JsonObject content = opened.pack().content();
			return new Info(file, opened.pack().namespace(),
					GsonHelper.getAsJsonArray(content, "items", new JsonArray()).size(),
					GsonHelper.getAsJsonArray(content, "mobs", new JsonArray()).size());
		} catch (RuntimeException e) {
			throw new IOException("isi content.json rusak: " + e.getMessage(), e);
		}
	}

	public static void stage(Path folder, Info info) throws IOException {
		Path waiting = Files.createDirectories(folder.resolve(WAITING));
		Files.copy(info.file(), waiting.resolve("studio-" + info.namespace() + ".zip"), StandardCopyOption.REPLACE_EXISTING);
	}

	/** Dipanggil sebelum paket dibaca. Paket lama dengan namespace yang sama disimpan di folder ".lama". */
	public static void applyStaged(Path folder) throws IOException {
		Path waiting = folder.resolve(WAITING);
		if (!Files.isDirectory(waiting)) {
			return;
		}
		for (Path fresh : list(waiting)) {
			String namespace = inspect(fresh).namespace();
			for (Path old : packs(folder)) {
				if (namespace.equals(namespaceOf(old))) {
					Path backup = Files.createDirectories(folder.resolve(REPLACED));
					Files.move(old, free(backup, old.getFileName().toString()));
				}
			}
			Files.move(fresh, free(folder, fresh.getFileName().toString()));
			Mineadd.LOG.info("Paket Studio baru dipasang: {}", fresh.getFileName());
		}
	}

	/** Semua yang mungkin paket: file .zip dan folder, kecuali yang namanya diawali titik. */
	static List<Path> packs(Path folder) throws IOException {
		return list(folder).stream().filter(p -> !p.getFileName().toString().startsWith("."))
				.filter(p -> Files.isDirectory(p) || isZip(p)).toList();
	}

	public static boolean isZip(Path path) {
		return path.toString().toLowerCase(java.util.Locale.ROOT).endsWith(".zip");
	}

	private static List<Path> list(Path folder) throws IOException {
		try (Stream<Path> files = Files.list(folder)) {
			return files.sorted().toList();
		}
	}

	private static String namespaceOf(Path path) {
		try (StudioPack.Opened opened = StudioPack.open(path)) {
			return opened.pack().namespace();
		} catch (IOException e) {
			return null;
		}
	}

	private static Path free(Path folder, String name) {
		Path path = folder.resolve(name);
		for (int i = 2; Files.exists(path); i++) {
			path = folder.resolve(i + "-" + name);
		}
		return path;
	}
}
