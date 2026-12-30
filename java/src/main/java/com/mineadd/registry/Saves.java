package com.mineadd.registry;

import com.mineadd.Mineadd;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.level.storage.LevelResource;

/**
 * Catatan milik mod di folder dunia. Isinya tetap sama dengan sejak Minecraft 1.21.1, tapi Minecraft memindahkan berkasnya:
 * dulu data/mineadd_nama.dat, sekarang data/mineadd/nama.dat. Berkas lama dibaca sekali, lalu dibiarkan di tempatnya.
 */
public final class Saves {
	/** Satu catatan: jenisnya, dan nama berkas lamanya. */
	public record Kind<T extends SavedData>(SavedDataType<T> type, String old, Function<CompoundTag, T> load) {
		public T of(MinecraftServer server) {
			var storage = server.overworld().getDataStorage();
			T found = storage.get(type);
			if (found == null) {
				T legacy = legacy(server);
				if (legacy != null) {
					storage.set(type, legacy);
				}
				found = storage.computeIfAbsent(type);
			}
			return found;
		}

		private T legacy(MinecraftServer server) {
			Path file = server.getWorldPath(LevelResource.ROOT).resolve("data").resolve(old + ".dat");
			if (!Files.exists(file)) {
				return null;
			}
			try {
				T read = load.apply(NbtIo.readCompressed(file, NbtAccounter.unlimitedHeap()).getCompoundOrEmpty("data"));
				Mineadd.LOGGER.info("Catatan lama {} dibaca", file.getFileName());
				return read;
			} catch (java.io.IOException | RuntimeException e) {
				// Jangan diam-diam mulai dari kosong: catatan kosong akan menimpa kemajuan pemain
				throw new IllegalStateException("Catatan dunia " + file + " tidak bisa dibaca", e);
			}
		}
	}

	private Saves() {}

	public static <T extends SavedData> Kind<T> kind(String name, Supplier<T> make, Function<CompoundTag, T> load, Function<T, CompoundTag> save) {
		return new Kind<>(new SavedDataType<>(Mineadd.id(name), make, CompoundTag.CODEC.xmap(load, save), null), Mineadd.ID + "_" + name, load);
	}
}
