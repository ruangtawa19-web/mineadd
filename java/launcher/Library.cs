using System;
using System.Collections.Generic;
using System.IO;
using System.IO.Compression;
using System.Linq;
using System.Runtime.CompilerServices;
using System.Security.Cryptography;
using System.Text;
using System.Text.RegularExpressions;
using System.Web.Script.Serialization;

namespace Mineadd {
	/// <summary>Satu mod, paket tekstur, atau shader di folder game.</summary>
	public class Entry {
		public string File, Kind, Id, Name, Version, Description, Icon, Sha512;
		public bool Enabled, Required;
	}

	public class World {
		public string Folder, Name, Mode;
		public DateTime LastPlayed;
		public long Size, PlaySeconds;
		public bool Hardcore, HasIcon;
	}

	/// <summary>Isi folder game selain paket Studio: mod lain, tekstur, shader, world, cadangan, dan laporan crash.</summary>
	public class Library {
		public static readonly Dictionary<string, string> Folders = new Dictionary<string, string> {
			{ "mod", "mods" }, { "resourcepack", "resourcepacks" }, { "shader", "shaderpacks" },
		};
		const string Off = ".disabled"; // akhiran yang juga dipakai launcher lain
		const int DataVersion = 5141; // Minecraft 26.4.1

		readonly string game;
		readonly Dictionary<string, object> known = new Dictionary<string, object>();

		public Library(string game) {
			this.game = game;
		}

		public string Saves { get { return Path.Combine(game, "saves"); } }
		public string Backups { get { return Path.Combine(game, "backups"); } }
		string Options { get { return Path.Combine(game, "options.txt"); } }
		string Iris { get { return Path.Combine(game, "config", "iris.properties"); } }

		public string FolderOf(string kind) {
			return Path.Combine(game, Folders[kind]);
		}

		/// <summary>Hasil yang mahal dihitung (hash, ukuran) disimpan selama filenya tidak berubah.</summary>
		T Remember<T>(string path, DateTime time, long size, Func<T> make) {
			string key = typeof(T).Name + "|" + path + "|" + time.Ticks + "|" + size;
			lock (known) {
				object value;
				if (known.TryGetValue(key, out value)) {
					return (T) value;
				}
			}
			T made = make();
			lock (known) {
				known[key] = made;
			}
			return made;
		}

		// ---------- mod, tekstur, shader ----------

		public List<Entry> Entries(string kind) {
			string folder = FolderOf(kind);
			if (!Directory.Exists(folder)) {
				return new List<Entry>();
			}
			string end = kind == "mod" ? ".jar" : ".zip";
			var active = kind == "resourcepack" ? ActiveResourcePacks() : null;
			string shader = kind == "shader" ? ActiveShader() : null;
			var list = new List<Entry>();
			foreach (var file in new DirectoryInfo(folder).GetFiles().Where(f => f.Name.EndsWith(end) || (kind == "mod" && f.Name.EndsWith(end + Off)))) {
				Entry e = Remember(file.FullName, file.LastWriteTimeUtc, file.Length, () => Read(file.FullName, kind));
				e.Enabled = kind == "mod" ? file.Name.EndsWith(end) : kind == "shader" ? shader == file.Name : active.Contains("file/" + file.Name);
				e.Required = kind == "mod" && (e.Id == "mineadd" || e.Id == "fabric-api");
				list.Add(e);
			}
			return list.OrderBy(e => !e.Required).ThenBy(e => e.Name, StringComparer.OrdinalIgnoreCase).ToList();
		}

		static Entry Read(string path, string kind) {
			string name = Path.GetFileName(path);
			var entry = new Entry { File = name, Kind = kind, Name = Regex.Replace(name, @"(\.jar|\.zip)(\.disabled)?$", ""), Version = "", Description = "" };
			try {
				using (var sha = SHA512.Create())
				using (Stream s = File.OpenRead(path)) {
					entry.Sha512 = Hex(sha.ComputeHash(s));
				}
				using (ZipArchive zip = ZipFile.OpenRead(path)) {
					if (kind == "mod") {
						var meta = Json(zip.GetEntry("fabric.mod.json"));
						entry.Id = Text(meta, "id") ?? "";
						entry.Name = Text(meta, "name") ?? entry.Name;
						entry.Version = Text(meta, "version") ?? "";
						entry.Description = Text(meta, "description") ?? "";
						object icon;
						if (meta.TryGetValue("icon", out icon)) {
							var sizes = icon as Dictionary<string, object>;
							entry.Icon = sizes == null ? icon as string : sizes.Values.LastOrDefault() as string;
						}
					} else if (kind == "resourcepack") {
						object pack;
						if (Json(zip.GetEntry("pack.mcmeta")).TryGetValue("pack", out pack)) {
							entry.Description = Regex.Replace(Text(pack as Dictionary<string, object>, "description") ?? "", "§.", "");
						}
						entry.Icon = "pack.png";
					}
					if (entry.Icon != null && zip.GetEntry(entry.Icon) == null) {
						entry.Icon = null;
					}
				}
			} catch (Exception e) {
				if (!(e is InvalidDataException || e is ArgumentException || e is InvalidOperationException || e is NullReferenceException)) {
					throw;
				}
				entry.Description = "File ini tidak terbaca. Mungkin rusak atau bukan untuk Fabric.";
			}
			return entry;
		}

		static Dictionary<string, object> Json(ZipArchiveEntry entry) {
			using (var reader = new StreamReader(entry.Open(), Encoding.UTF8)) {
				return (Dictionary<string, object>) new JavaScriptSerializer().DeserializeObject(reader.ReadToEnd());
			}
		}

		static string Text(Dictionary<string, object> from, string key) {
			object value;
			return from != null && from.TryGetValue(key, out value) ? value as string : null;
		}

		public static string Hex(byte[] bytes) {
			return BitConverter.ToString(bytes).Replace("-", "").ToLowerInvariant();
		}

		/// <summary>File dari halaman hanya dipakai kalau memang ada di daftar, jadi tidak bisa keluar dari foldernya.</summary>
		Entry Pick(string kind, string file) {
			Entry entry = Folders.ContainsKey(kind) ? Entries(kind).FirstOrDefault(e => e.File == file) : null;
			if (entry == null) {
				throw new UserException("File itu sudah tidak ada.");
			}
			return entry;
		}

		public byte[] IconOf(string kind, string file) {
			Entry entry = Pick(kind, file);
			if (entry.Icon == null) {
				return null;
			}
			using (ZipArchive zip = ZipFile.OpenRead(Path.Combine(FolderOf(kind), file)))
			using (Stream s = zip.GetEntry(entry.Icon).Open())
			using (var m = new MemoryStream()) {
				s.CopyTo(m);
				return m.ToArray();
			}
		}

		public void SetEnabled(string kind, string file, bool enabled) {
			Entry entry = Pick(kind, file);
			if (entry.Enabled == enabled) {
				return;
			}
			if (entry.Required) {
				throw new UserException(entry.Name + " wajib ada supaya Mineadd jalan.");
			}
			RequireStopped();
			if (kind == "mod") {
				string path = Path.Combine(FolderOf(kind), file), target = enabled ? path.Substring(0, path.Length - Off.Length) : path + Off;
				if (File.Exists(target)) {
					throw new UserException("Ada dua file untuk mod ini. Hapus salah satunya dulu.");
				}
				File.Move(path, target);
			} else if (kind == "resourcepack") {
				var active = ActiveResourcePacks();
				active.Remove("file/" + file);
				if (enabled) {
					active.Add("file/" + file); // yang terakhir berada paling atas
				}
				SetLine(Options, "resourcePacks:", new JavaScriptSerializer().Serialize(active), "version:" + DataVersion);
			} else {
				if (enabled) {
					SetLine(Iris, "shaderPack=", Escape(file), null);
				}
				SetLine(Iris, "enableShaders=", enabled ? "true" : "false", null);
			}
		}

		/// <summary>Shader dari halaman Buat. Boleh saat Minecraft terbuka: Iris membacanya lagi waktu pemain menekan R.</summary>
		/// <returns>false kalau pemain masih harus memilihnya sendiri di dalam game</returns>
		public bool AddShader(string name, byte[] zip) {
			if (!Regex.IsMatch(name, @"^[a-z0-9_]{1,64}\.zip$")) {
				throw new UserException("ID shader hanya boleh huruf kecil, angka, dan _.");
			}
			string folder = FolderOf("shader"), target = Path.Combine(folder, name), fresh = target + ".baru", old = target + ".lama";
			Directory.CreateDirectory(folder);
			try {
				File.WriteAllBytes(fresh, zip);
				using (ZipArchive content = ZipFile.OpenRead(fresh)) {
					if (!content.Entries.Any(e => e.FullName.StartsWith("shaders/", StringComparison.Ordinal))) {
						throw new UserException("File ini bukan shader.");
					}
				}
				// Iris masih memegang file lama. Windows membolehkannya diganti nama, tapi tidak ditimpa.
				File.Delete(old);
				if (File.Exists(target)) {
					File.Move(target, old);
				}
				File.Move(fresh, target);
				File.Delete(old);
			} catch (InvalidDataException e) {
				throw new UserException("File shader ini rusak.", e);
			} catch (IOException e) {
				if (!File.Exists(target) && File.Exists(old)) {
					File.Move(old, target);
				}
				throw new UserException("Shader lama sedang dipakai. Tutup Minecraft dulu, lalu coba lagi.", e);
			} finally {
				File.Delete(fresh);
			}
			if (Playing) {
				return ActiveShader() == name; // setelan Iris ditulis ulang oleh game yang sedang jalan
			}
			SetEnabled("shader", name, true);
			return true;
		}

		public void Delete(string kind, string file) {
			Entry entry = Pick(kind, file);
			if (entry.Required) {
				throw new UserException(entry.Name + " wajib ada supaya Mineadd jalan.");
			}
			RequireStopped();
			if (kind != "mod" && entry.Enabled) {
				SetEnabled(kind, file, false);
			}
			Recycle(Path.Combine(FolderOf(kind), file));
		}

		List<string> ActiveResourcePacks() {
			string line = File.Exists(Options) ? File.ReadAllLines(Options).FirstOrDefault(l => l.StartsWith("resourcePacks:")) : null;
			try {
				var list = line == null ? new List<string>() : new JavaScriptSerializer().Deserialize<List<string>>(line.Substring("resourcePacks:".Length));
				return list.Count == 0 ? new List<string> { "vanilla", "fabric" } : list;
			} catch (Exception) {
				return new List<string> { "vanilla", "fabric" };
			}
		}

		string ActiveShader() {
			if (!File.Exists(Iris)) {
				return null;
			}
			string[] lines = File.ReadAllLines(Iris);
			string pack = lines.FirstOrDefault(l => l.StartsWith("shaderPack="));
			return pack == null || lines.Contains("enableShaders=false") ? null
				: Regex.Unescape(pack.Substring("shaderPack=".Length));
		}

		/// <summary>Format .properties Java: hanya ASCII, sisanya \uXXXX.</summary>
		static string Escape(string text) {
			return string.Concat(text.Select(c => c == '\\' ? @"\\" : c < 32 || c > 126 ? @"\u" + ((int) c).ToString("x4") : c.ToString()));
		}

		static void SetLine(string file, string start, string value, string first) {
			Directory.CreateDirectory(Path.GetDirectoryName(file));
			var lines = File.Exists(file) ? File.ReadAllLines(file).ToList() : first == null ? new List<string>() : new List<string> { first };
			int at = lines.FindIndex(l => l.StartsWith(start));
			if (at < 0) {
				lines.Add(start + value);
			} else {
				lines[at] = start + value;
			}
			File.WriteAllLines(file, lines, new UTF8Encoding(false));
		}

		// ---------- game ----------

		static bool IsLocked(string file) {
			if (!File.Exists(file)) {
				return false;
			}
			try {
				using (File.Open(file, FileMode.Open, FileAccess.ReadWrite, FileShare.None)) {
					return false;
				}
			} catch (IOException) {
				return true;
			}
		}

		/// <summary>Minecraft menahan latest.log selama berjalan.</summary>
		public bool Playing { get { return IsLocked(Path.Combine(game, "logs", "latest.log")); } }

		void RequireStopped() {
			if (Playing) {
				throw new UserException("Minecraft sedang terbuka. Tutup dulu, lalu coba lagi.");
			}
		}

		public string LastCrash {
			get {
				string folder = Path.Combine(game, "crash-reports");
				return Directory.Exists(folder) ? Directory.GetFiles(folder, "*.txt").OrderByDescending(File.GetLastWriteTimeUtc).FirstOrDefault() : null;
			}
		}

		/// <summary>Apakah game terakhir berakhir dengan crash, bukan ditutup biasa.</summary>
		public bool Crashed {
			get {
				string report = LastCrash, log = Path.Combine(game, "logs", "latest.log");
				return report != null && File.Exists(log) && !Playing && File.GetLastWriteTimeUtc(report) > File.GetLastWriteTimeUtc(log).AddMinutes(-2);
			}
		}

		public string ReadReport(bool crash) {
			const int limit = 200000;
			string file = crash ? LastCrash : Path.Combine(game, "logs", "latest.log");
			if (file == null || !File.Exists(file)) {
				throw new UserException(crash ? "Belum ada laporan crash." : "Belum ada catatan. Buka game-nya dulu sekali.");
			}
			using (var s = new FileStream(file, FileMode.Open, FileAccess.Read, FileShare.ReadWrite | FileShare.Delete)) {
				if (!crash && s.Length > limit) {
					s.Seek(-limit, SeekOrigin.End);
				}
				var buffer = new byte[limit];
				int read = 0, n;
				while (read < limit && (n = s.Read(buffer, read, limit - read)) > 0) {
					read += n;
				}
				return Encoding.UTF8.GetString(buffer, 0, read);
			}
		}

		// ---------- world ----------

		public List<World> Worlds() {
			if (!Directory.Exists(Saves)) {
				return new List<World>();
			}
			return new DirectoryInfo(Saves).GetDirectories().Where(d => !d.Name.StartsWith(".")).Select(d => new { Folder = d, Level = new FileInfo(Path.Combine(d.FullName, "level.dat")) })
				.Where(w => w.Level.Exists).Select(w => Remember(w.Folder.FullName, w.Level.LastWriteTimeUtc, w.Level.Length, () => ReadWorld(w.Folder, w.Level)))
				.OrderByDescending(w => w.LastPlayed).ToList();
		}

		static World ReadWorld(DirectoryInfo folder, FileInfo level) {
			var world = new World { Folder = folder.Name, Name = folder.Name, Mode = "", LastPlayed = level.LastWriteTimeUtc,
				HasIcon = File.Exists(Path.Combine(folder.FullName, "icon.png")), Size = folder.GetFiles("*", SearchOption.AllDirectories).Sum(f => f.Length) };
			try {
				var data = Nbt.Read(level.FullName, "Data");
				object value;
				if (data.TryGetValue("LevelName", out value)) {
					world.Name = (string) value;
				}
				if (data.TryGetValue("LastPlayed", out value)) {
					world.LastPlayed = new DateTime(1970, 1, 1, 0, 0, 0, DateTimeKind.Utc).AddMilliseconds((long) value);
				}
				if (data.TryGetValue("GameType", out value)) {
					world.Mode = new[] { "Survival", "Creative", "Adventure", "Spectator" }[(int) value];
				}
				// Sejak Minecraft 26, hardcore pindah ke difficulty_settings dan statistik ke folder players
				if (data.TryGetValue("difficulty_settings", out value)) {
					data = (Dictionary<string, object>) value;
				}
				world.Hardcore = data.TryGetValue("hardcore", out value) && (byte) value != 0;
			} catch (Exception) {
				// Nama folder dan tanggal file sudah cukup untuk menampilkannya.
			}
			string stats = Path.Combine(folder.FullName, "players", "stats");
			if (!Directory.Exists(stats)) {
				stats = Path.Combine(folder.FullName, "stats");
			}
			if (Directory.Exists(stats)) {
				world.PlaySeconds = Directory.GetFiles(stats, "*.json").Select(f => {
					Match m = Regex.Match(File.ReadAllText(f), "\"minecraft:play_time\":\\s*(\\d+)");
					return m.Success ? long.Parse(m.Groups[1].Value) / 20 : 0;
				}).DefaultIfEmpty(0).Max();
			}
			return world;
		}

		string PathOf(string folder) {
			if (!Worlds().Any(w => w.Folder == folder)) {
				throw new UserException("World itu sudah tidak ada.");
			}
			string path = Path.Combine(Saves, folder);
			if (IsLocked(Path.Combine(path, "session.lock"))) {
				throw new UserException("World ini sedang dimainkan. Keluar ke menu utama dulu, lalu coba lagi.");
			}
			return path;
		}

		public byte[] WorldIcon(string folder) {
			World world = Worlds().FirstOrDefault(w => w.Folder == folder && w.HasIcon);
			return world == null ? null : File.ReadAllBytes(Path.Combine(Saves, folder, "icon.png"));
		}

		/// <summary>Susunannya sama dengan cadangan buatan Minecraft: satu folder world di dalam .zip.</summary>
		public string Backup(string folder) {
			string path = PathOf(folder);
			Directory.CreateDirectory(Backups);
			string name = DateTime.Now.ToString("yyyy-MM-dd_HH-mm-ss") + "_" + folder + ".zip", temp = Path.Combine(Backups, name + ".menyimpan");
			try {
				ZipFile.CreateFromDirectory(path, temp, CompressionLevel.Fastest, true, Encoding.UTF8);
				File.Move(temp, Path.Combine(Backups, name));
			} finally {
				File.Delete(temp);
			}
			return name;
		}

		public List<FileInfo> BackupFiles() {
			return Directory.Exists(Backups) ? new DirectoryInfo(Backups).GetFiles("*.zip").OrderByDescending(f => f.LastWriteTimeUtc).ToList() : new List<FileInfo>();
		}

		FileInfo PickBackup(string name) {
			FileInfo file = BackupFiles().FirstOrDefault(f => f.Name == name);
			if (file == null) {
				throw new UserException("Cadangan itu sudah tidak ada.");
			}
			return file;
		}

		/// <summary>Selalu jadi world baru, supaya world yang sekarang tidak tertimpa.</summary>
		public string Restore(string name) {
			FileInfo file = PickBackup(name);
			string temp = Path.Combine(Saves, ".memulihkan-" + Guid.NewGuid().ToString("N"));
			Directory.CreateDirectory(temp);
			try {
				ZipFile.ExtractToDirectory(file.FullName, temp);
				string level = Directory.GetFiles(temp, "level.dat", SearchOption.AllDirectories).OrderBy(f => f.Length).FirstOrDefault();
				if (level == null) {
					throw new UserException("Cadangan ini tidak berisi world.");
				}
				string source = Path.GetDirectoryName(level), wanted = source == temp ? Path.GetFileNameWithoutExtension(name) : Path.GetFileName(source), target = wanted;
				for (int i = 2; Directory.Exists(Path.Combine(Saves, target)); i++) {
					target = wanted + " (" + i + ")";
				}
				Directory.Move(source, Path.Combine(Saves, target));
				return target;
			} catch (InvalidDataException) {
				throw new UserException("Cadangan ini rusak.");
			} finally {
				if (Directory.Exists(temp)) {
					Directory.Delete(temp, true);
				}
			}
		}

		public void DeleteWorld(string folder) {
			Recycle(PathOf(folder));
		}

		public void DeleteBackup(string name) {
			Recycle(PickBackup(name).FullName);
		}

		// ---------- keranjang sampah ----------

		static void Recycle(string path) {
			try {
				if (Environment.OSVersion.Platform == PlatformID.Win32NT) {
					ToRecycleBin(path);
				} else if (Directory.Exists(path)) {
					Directory.Delete(path, true);
				} else {
					File.Delete(path);
				}
			} catch (IOException e) {
				throw new UserException("Filenya sedang dipakai. Tutup Minecraft dulu, lalu coba lagi.", e);
			}
		}

		[MethodImpl(MethodImplOptions.NoInlining)]
		static void ToRecycleBin(string path) {
			var dialogs = Microsoft.VisualBasic.FileIO.UIOption.OnlyErrorDialogs;
			var bin = Microsoft.VisualBasic.FileIO.RecycleOption.SendToRecycleBin;
			if (Directory.Exists(path)) {
				Microsoft.VisualBasic.FileIO.FileSystem.DeleteDirectory(path, dialogs, bin);
			} else {
				Microsoft.VisualBasic.FileIO.FileSystem.DeleteFile(path, dialogs, bin);
			}
		}
	}

	/// <summary>Pembaca NBT secukupnya: nilai sederhana di satu compound tingkat pertama.</summary>
	static class Nbt {
		public static Dictionary<string, object> Read(string file, string compound) {
			using (var gzip = new GZipStream(File.OpenRead(file), CompressionMode.Decompress))
			using (var r = new BinaryReader(new BufferedStream(gzip))) {
				if (r.ReadByte() != 10) {
					throw new InvalidDataException();
				}
				String(r);
				return (Dictionary<string, object>) ((Dictionary<string, object>) Value(r, 10, 0))[compound];
			}
		}

		static byte[] Big(BinaryReader r, int size) {
			byte[] bytes = r.ReadBytes(size);
			if (bytes.Length < size) {
				throw new EndOfStreamException();
			}
			Array.Reverse(bytes);
			return bytes;
		}

		static int Int(BinaryReader r) {
			return BitConverter.ToInt32(Big(r, 4), 0);
		}

		static string String(BinaryReader r) {
			return Encoding.UTF8.GetString(r.ReadBytes(BitConverter.ToUInt16(Big(r, 2), 0)));
		}

		static object Value(BinaryReader r, int type, int depth) {
			if (depth > 512) {
				throw new InvalidDataException();
			}
			switch (type) {
				case 1: return r.ReadByte();
				case 2: return BitConverter.ToInt16(Big(r, 2), 0);
				case 3: return Int(r);
				case 4: return BitConverter.ToInt64(Big(r, 8), 0);
				case 5: return BitConverter.ToSingle(Big(r, 4), 0);
				case 6: return BitConverter.ToDouble(Big(r, 8), 0);
				case 7: return Skip(r, Int(r));
				case 8: return String(r);
				case 9:
					int of = r.ReadByte(), count = Int(r);
					for (int i = 0; i < count; i++) {
						Value(r, of, depth + 1);
					}
					return null;
				case 10:
					var map = new Dictionary<string, object>();
					for (int t; (t = r.ReadByte()) != 0;) {
						string name = String(r);
						map[name] = Value(r, t, depth + 1);
					}
					return map;
				case 11: return Skip(r, 4L * Int(r));
				case 12: return Skip(r, 8L * Int(r));
				case 0: return null;
				default: throw new InvalidDataException();
			}
		}

		static object Skip(BinaryReader r, long size) {
			for (; size > 0; size--) {
				r.ReadByte();
			}
			return null;
		}
	}
}
