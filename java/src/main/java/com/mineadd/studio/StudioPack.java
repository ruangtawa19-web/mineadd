package com.mineadd.studio;

import net.minecraft.server.packs.PackMetadataResources;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.ByteArrayInputStream;
import java.io.Closeable;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipException;
import java.util.zip.ZipFile;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackSelectionConfig;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.metadata.MetadataSectionType;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackCompatibility;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.resources.IoSupplier;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.flag.FeatureFlagSet;

/**
 * Satu paket dari Mineadd Studio (.zip atau folder). Hanya file di dalam namespace paket itu sendiri
 * yang dibaca, jadi paket tidak bisa menimpa isi Minecraft atau mod lain.
 */
public final class StudioPack implements PackResources {
	private static final Pattern CONTENT = Pattern.compile("(.*?)data/([^/]+)/mineadd/content\\.json");
	private static final int FORMAT = 1;
	private static final long MAX_JSON = 32L * 1024 * 1024;

	private final PackLocationInfo info;
	private final String namespace;
	/** Kunci: path mulai dari "assets/" atau "data/". Isinya baru dibuka saat dibutuhkan. */
	private final TreeMap<String, IoSupplier<InputStream>> files = new TreeMap<>();
	private final Map<String, Set<String>> tags = new HashMap<>();

	private StudioPack(String fileName, String namespace) {
		this.namespace = namespace;
		this.info = new PackLocationInfo("mineadd-studio/" + fileName, Component.literal("Mineadd Studio: " + fileName),
				PackSource.BUILT_IN, Optional.empty());
	}

	/** Paket beserta file .zip-nya. Menutupnya membuat isi paket tidak bisa dibaca lagi. */
	public record Opened(StudioPack pack, Closeable source) implements Closeable {
		@Override
		public void close() throws IOException {
			source.close();
		}
	}

	/** @throws IOException kalau bukan paket Studio atau tidak terbaca; pesannya untuk pemain. */
	public static Opened open(Path path) throws IOException {
		String name = path.getFileName().toString();
		if (Files.isDirectory(path)) {
			return new Opened(index(name, readFolder(path)), () -> { });
		}
		ZipFile zip;
		try {
			zip = new ZipFile(path.toFile());
		} catch (ZipException e) {
			throw new IOException("bukan file .zip yang utuh, coba unduh ulang dari Studio", e);
		}
		try {
			return new Opened(index(name, readZip(zip)), zip);
		} catch (IOException | RuntimeException e) {
			zip.close();
			throw e;
		}
	}

	private static StudioPack index(String fileName, Map<String, IoSupplier<InputStream>> raw) throws IOException {
		String prefix = null;
		String namespace = null;
		for (String name : raw.keySet()) {
			Matcher m = CONTENT.matcher(name);
			// Boleh terbungkus satu folder, misalnya hasil "Extract All" di Windows.
			if (m.matches() && m.group(1).chars().filter(c -> c == '/').count() <= 1) {
				if (namespace != null) {
					throw new IOException("ada lebih dari satu content.json");
				}
				prefix = m.group(1);
				namespace = m.group(2);
			}
		}
		if (namespace == null) {
			throw new IOException("content.json tidak ada. Pakai file dari tombol \"Unduh paket Java\" di Studio");
		}
		if (!Identifier.isValidNamespace(namespace) || namespace.equals(Identifier.DEFAULT_NAMESPACE)) {
			throw new IOException("namespace \"" + namespace + "\" tidak boleh dipakai");
		}
		StudioPack pack = new StudioPack(fileName, namespace);
		for (var e : raw.entrySet()) {
			if (e.getKey().startsWith(prefix)) {
				String name = e.getKey().substring(prefix.length());
				// World generation selalu dibuat mod dari content.json: satu file yang salah membuat dunia gagal dibuka.
				if (!name.startsWith("data/" + namespace + "/worldgen/") && !name.startsWith("data/" + namespace + "/dimension")
						&& (name.startsWith("assets/" + namespace + "/") || name.startsWith("data/" + namespace + "/"))) {
					pack.files.put(name, StudioUpgrade.wrap(name, e.getValue()));
				}
			}
		}
		StudioUpgrade.items(pack, namespace);
		return pack;
	}

	private static Map<String, IoSupplier<InputStream>> readFolder(Path root) throws IOException {
		Map<String, IoSupplier<InputStream>> out = new TreeMap<>();
		try (Stream<Path> walk = Files.walk(root)) {
			walk.filter(Files::isRegularFile).forEach(file ->
					out.put(root.relativize(file).toString().replace('\\', '/'), IoSupplier.create(file)));
		}
		return out;
	}

	private static Map<String, IoSupplier<InputStream>> readZip(ZipFile zip) {
		Map<String, IoSupplier<InputStream>> out = new TreeMap<>();
		zip.stream().filter(e -> !e.isDirectory()).forEach((ZipEntry e) ->
				out.put(e.getName().replace('\\', '/'), () -> zip.getInputStream(e)));
		return out;
	}

	/** Isi content.json. @throws IOException kalau formatnya lebih baru dari mod ini */
	public JsonObject content() throws IOException {
		JsonObject content = json("data/" + namespace + "/mineadd/content.json");
		int format = GsonHelper.getAsInt(content, "format", 0);
		if (format != FORMAT) {
			throw new IOException("format paket " + format + " belum didukung, perbarui mod Mineadd");
		}
		return content;
	}

	public String namespace() {
		return namespace;
	}

	Set<String> names() {
		return Set.copyOf(files.keySet());
	}

	public boolean has(String path) {
		return files.containsKey(path);
	}

	public JsonObject json(String path) throws IOException {
		IoSupplier<InputStream> file = files.get(path);
		if (file == null) {
			throw new IOException("file " + path + " tidak ada");
		}
		try (InputStream in = file.get()) {
			byte[] bytes = in.readNBytes((int) MAX_JSON + 1);
			if (bytes.length > MAX_JSON) {
				throw new IOException("file " + path + " terlalu besar");
			}
			return JsonParser.parseReader(new InputStreamReader(new ByteArrayInputStream(bytes), StandardCharsets.UTF_8))
					.getAsJsonObject();
		} catch (RuntimeException e) {
			throw new IOException("file " + path + " rusak: " + e.getMessage(), e);
		}
	}

	public void put(String path, String text) {
		putBytes(path, text.getBytes(StandardCharsets.UTF_8));
	}

	public void putBytes(String path, byte[] bytes) {
		files.put(path, () -> new ByteArrayInputStream(bytes));
	}

	public void putIfAbsent(String path, String text) {
		if (!has(path)) {
			put(path, text);
		}
	}

	/** Menambah isi tag Minecraft, misalnya "block/mineable/pickaxe". Tag selalu digabung, jadi isi aslinya tetap ada. */
	public void tag(String tag, String value) {
		tag(Identifier.DEFAULT_NAMESPACE, tag, value);
	}

	public void tag(String namespace, String tag, String value) {
		String path = "data/" + namespace + "/tags/" + tag + ".json";
		Set<String> values = tags.computeIfAbsent(path, k -> new LinkedHashSet<>());
		values.add("{\"id\":\"" + value + "\",\"required\":false}");
		put(path, "{\"values\":[" + String.join(",", values) + "]}");
	}

	Pack asPack() {
		Pack.ResourcesSupplier supplier = new Pack.ResourcesSupplier() {
			@Override
			public PackMetadataResources openMetadata(PackLocationInfo location) {
				return StudioPack.this;
			}

			@Override
			public Stream<PackResources> openResources(PackLocationInfo location, Pack.Metadata metadata) {
				return Stream.of(StudioPack.this);
			}
		};
		return new Pack(info, supplier,
				new Pack.Metadata(Component.literal("Isi dari Mineadd Studio"), PackCompatibility.COMPATIBLE,
						FeatureFlagSet.of(), List.of()),
				new PackSelectionConfig(true, Pack.Position.TOP, false));
	}

	@Override
	public IoSupplier<InputStream> getRootResource(String... path) {
		return null;
	}

	@Override
	public IoSupplier<InputStream> getResource(PackType type, Identifier id) {
		return files.get(type.getDirectory() + "/" + id.getNamespace() + "/" + id.getPath());
	}

	@Override
	public void listResources(PackType type, String namespace, String path, ResourceOutput output) {
		String root = type.getDirectory() + "/" + namespace + "/";
		String prefix = root + path + "/";
		for (var e : files.tailMap(prefix).entrySet()) {
			if (!e.getKey().startsWith(prefix)) {
				break;
			}
			Identifier id = Identifier.tryBuild(namespace, e.getKey().substring(root.length()));
			if (id != null) {
				output.accept(id, e.getValue());
			}
		}
	}

	@Override
	public Set<String> getNamespaces(PackType type) {
		String root = type.getDirectory() + "/";
		Set<String> out = new HashSet<>();
		for (String name : files.tailMap(root).keySet()) {
			if (!name.startsWith(root)) {
				break;
			}
			out.add(name.substring(root.length(), name.indexOf('/', root.length())));
		}
		return out;
	}

	@Override
	public <T> T getMetadataSection(MetadataSectionType<T> section) {
		return null;
	}

	@Override
	public PackLocationInfo location() {
		return info;
	}

	@Override
	public void close() {
		// Dipakai lagi pada pemuatan resource berikutnya.
	}
}
