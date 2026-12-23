using System;
using System.Collections;
using System.Collections.Generic;
using System.Diagnostics;
using System.IO;
using System.IO.Compression;
using System.Linq;
using System.Reflection;
using System.Text;
using System.Text.RegularExpressions;
using System.Web.Script.Serialization;

namespace Mineadd {
	/// <summary>Kesalahan yang pesannya ditampilkan ke pemain apa adanya.</summary>
	public class UserException : Exception {
		public UserException(string message, Exception cause = null) : base(message, cause) {}
	}

	public class Pack {
		public string File;
		public string Namespace;
		public int Items;
		public int Mobs;
		/// <summary>Baru dipasang saat Minecraft masih terbuka, aktif setelah game dibuka lagi.</summary>
		public bool Waiting;

		public string Summary { get { return Items + " item, " + Mobs + " mob"; } }
	}

	/// <summary>
	/// Semua yang dikerjakan aplikasi terhadap file. Mineadd memakai folder game sendiri (.mineadd),
	/// jadi mod, world, dan setelan di .minecraft tidak tersentuh. Akun dan unduhan game tetap diurus
	/// Minecraft Launcher resmi; aplikasi ini hanya menambah satu profil di sana.
	/// </summary>
	public class Core {
		const string ProfileId = "mineadd";
		static readonly string[] ProfileFiles = { "launcher_profiles.json", "launcher_profiles_microsoft_store.json" };
		static readonly Regex Content = new Regex(@"^(?:[^/]+/)?data/([a-z0-9_.-]+)/mineadd/content\.json$");
		const int MaxContent = 32 * 1024 * 1024;

		readonly string minecraft;
		public readonly string Game;
		readonly string downloads;

		public Core(string appData, string downloads) {
			minecraft = Path.Combine(appData, ".minecraft");
			Game = Path.Combine(appData, ".mineadd");
			this.downloads = downloads;
		}

		string Mods { get { return Path.Combine(Game, "mods"); } }
		string Packs { get { return Path.Combine(Game, "mineadd-studio"); } }
		string Waiting { get { return Path.Combine(Packs, ".baru"); } }

		// ---------- mod ----------

		static IEnumerable<string> BundledMods {
			get { return Assembly.GetExecutingAssembly().GetManifestResourceNames().Where(n => n.EndsWith(".jar")); }
		}

		static byte[] Resource(string name) {
			using (Stream s = Assembly.GetExecutingAssembly().GetManifestResourceStream(name))
			using (var m = new MemoryStream()) {
				s.CopyTo(m);
				return m.ToArray();
			}
		}

		public static string ModVersion {
			get { return Regex.Match(BundledMods.First(n => n.StartsWith("mineadd-")), @"-([0-9.]+)\.jar$").Groups[1].Value; }
		}

		public bool HasMinecraft {
			get { return ProfileFiles.Any(f => File.Exists(Path.Combine(minecraft, f))); }
		}

		public bool HasAnyVersion { get { return Directory.Exists(Mods) && Directory.GetFiles(Mods, "mineadd-fabric-*.jar").Length > 0; } }

		public bool IsInstalled {
			get {
				return BundledMods.All(n => {
					var file = new FileInfo(Path.Combine(Mods, n));
					return file.Exists && file.Length == Resource(n).Length;
				}) && File.Exists(VersionFile(VersionId)) && ExistingProfiles().All(HasProfile);
			}
		}

		static string VersionId { get { return (string) Parse(Encoding.UTF8.GetString(Resource("fabric.json")))["id"]; } }

		string VersionFile(string id) {
			return Path.Combine(minecraft, "versions", id, id + ".json");
		}

		IEnumerable<string> ExistingProfiles() {
			return ProfileFiles.Select(f => Path.Combine(minecraft, f)).Where(File.Exists);
		}

		public void Install() {
			if (!HasMinecraft) {
				throw new UserException("Minecraft Java belum ditemukan. Pasang Minecraft Launcher, masuk dengan akunmu, buka sekali, lalu coba lagi.");
			}
			// Profil dibaca dulu: kalau rusak, berhenti sebelum mengubah apa pun.
			var profiles = ExistingProfiles().ToDictionary(p => p, ReadProfiles);

			Directory.CreateDirectory(Mods);
			Directory.CreateDirectory(Packs);
			try {
				foreach (string old in Directory.GetFiles(Mods, "mineadd-fabric-*.jar").Concat(Directory.GetFiles(Mods, "fabric-api-*.jar"))) {
					File.Delete(old);
				}
				foreach (string name in BundledMods) {
					File.WriteAllBytes(Path.Combine(Mods, name), Resource(name));
				}
			} catch (Exception e) {
				if (e is IOException || e is UnauthorizedAccessException) {
					throw new UserException("File mod sedang dipakai. Tutup Minecraft dulu, lalu coba lagi.");
				}
				throw;
			}

			string id = VersionId;
			Directory.CreateDirectory(Path.GetDirectoryName(VersionFile(id)));
			File.WriteAllBytes(VersionFile(id), Resource("fabric.json"));
			foreach (var p in profiles) {
				WriteProfile(p.Key, p.Value, id);
			}
		}

		static Dictionary<string, object> ReadProfiles(string file) {
			try {
				return Parse(File.ReadAllText(file));
			} catch (Exception) {
				throw new UserException("File " + Path.GetFileName(file) + " milik Minecraft Launcher tidak terbaca. Buka Minecraft Launcher sekali, tutup, lalu coba lagi.");
			}
		}

		bool HasProfile(string file) {
			try {
				var profile = Child(Child(Parse(File.ReadAllText(file)), "profiles"), ProfileId);
				return profile.ContainsKey("lastVersionId") && VersionId.Equals(profile["lastVersionId"]);
			} catch (Exception) {
				return false;
			}
		}

		void WriteProfile(string file, Dictionary<string, object> root, string version) {
			string now = DateTime.UtcNow.ToString("yyyy-MM-dd'T'HH:mm:ss.fff'Z'");
			var profile = Child(Child(root, "profiles"), ProfileId);
			if (!profile.ContainsKey("created")) {
				profile["created"] = now;
			}
			profile["name"] = "Mineadd";
			profile["type"] = "custom";
			profile["icon"] = "data:image/png;base64," + Convert.ToBase64String(Resource("icon.png"));
			profile["gameDir"] = Game;
			profile["lastUsed"] = now; // supaya langsung terpilih di launcher
			profile["lastVersionId"] = version;

			string temp = file + ".mineadd-baru";
			File.WriteAllText(temp, Json().Serialize(root), new UTF8Encoding(false));
			File.Copy(file, file + ".mineadd-cadangan", true);
			File.Copy(temp, file, true);
			File.Delete(temp);
		}

		/// <summary>Membuat objeknya kalau belum ada.</summary>
		static Dictionary<string, object> Child(Dictionary<string, object> parent, string key) {
			object value;
			if (parent.TryGetValue(key, out value) && value is Dictionary<string, object>) {
				return (Dictionary<string, object>) value;
			}
			var made = new Dictionary<string, object>();
			parent[key] = made;
			return made;
		}

		static JavaScriptSerializer Json() {
			return new JavaScriptSerializer { MaxJsonLength = int.MaxValue, RecursionLimit = 200 };
		}

		static Dictionary<string, object> Parse(string json) {
			return (Dictionary<string, object>) Json().DeserializeObject(json);
		}

		// ---------- paket Studio ----------

		public static Pack Inspect(string file) {
			try {
				using (ZipArchive zip = ZipFile.OpenRead(file)) {
					var found = zip.Entries.Select(e => new { Entry = e, Match = Content.Match(e.FullName.Replace('\\', '/')) })
						.Where(x => x.Match.Success).ToList();
					if (found.Count != 1 || found[0].Match.Groups[1].Value == "minecraft") {
						throw new UserException("Ini bukan paket Mineadd Studio. Pakai file dari tombol \"Unduh paket Java\" di Studio.");
					}
					if (found[0].Entry.Length > MaxContent) {
						throw new UserException("Isi paket ini terlalu besar.");
					}
					using (var reader = new StreamReader(found[0].Entry.Open(), Encoding.UTF8)) {
						var content = Parse(reader.ReadToEnd());
						return new Pack { File = file, Namespace = found[0].Match.Groups[1].Value, Items = Count(content, "items"), Mobs = Count(content, "mobs") };
					}
				}
			} catch (InvalidDataException) {
				throw new UserException("File .zip ini rusak. Coba unduh ulang dari Studio.");
			} catch (Exception e) {
				if (e is ArgumentException || e is InvalidOperationException || e is InvalidCastException) {
					throw new UserException("Isi paket ini rusak. Coba unduh ulang dari Studio.");
				}
				throw;
			}
		}

		static int Count(Dictionary<string, object> content, string key) {
			object list;
			return content.TryGetValue(key, out list) && list is ICollection ? ((ICollection) list).Count : 0;
		}

		static IEnumerable<Pack> Scan(string folder) {
			if (!Directory.Exists(folder)) {
				yield break;
			}
			foreach (string file in Directory.GetFiles(folder, "*.zip").OrderByDescending(File.GetLastWriteTimeUtc)) {
				Pack pack = null;
				try {
					pack = Inspect(file);
				} catch (Exception) {
					// Bukan paket Studio, atau sedang diunduh. Tidak ditampilkan.
				}
				if (pack != null) {
					yield return pack;
				}
			}
		}

		public List<Pack> Installed() {
			var waiting = Scan(Waiting).ToList();
			waiting.ForEach(p => p.Waiting = true);
			return waiting.Concat(Scan(Packs).Where(p => waiting.All(w => w.Namespace != p.Namespace))).ToList();
		}

		/// <summary>Paket di folder Unduhan yang belum dipasang. Untuk tiap proyek hanya yang terbaru.</summary>
		public List<Pack> Downloaded() {
			var installed = Installed();
			return Scan(downloads).GroupBy(p => p.Namespace).Select(g => g.First())
				.Where(p => !installed.Any(i => i.Namespace == p.Namespace && Same(i.File, p.File))).ToList();
		}

		static bool Same(string a, string b) {
			return new FileInfo(a).Length == new FileInfo(b).Length && File.ReadAllBytes(a).SequenceEqual(File.ReadAllBytes(b));
		}

		/// <returns>true kalau baru aktif setelah Minecraft dibuka lagi</returns>
		public bool Add(string file) {
			Pack pack = Inspect(file);
			string name = "studio-" + pack.Namespace + ".zip";
			Directory.CreateDirectory(Packs);
			string temp = Path.Combine(Packs, ".menyalin");
			File.Copy(file, temp, true);
			try {
				foreach (Pack old in Scan(Packs).Where(p => p.Namespace == pack.Namespace).ToList()) {
					Retire(old.File);
				}
				File.Move(temp, Path.Combine(Packs, name));
				if (File.Exists(Path.Combine(Waiting, name))) {
					File.Delete(Path.Combine(Waiting, name));
				}
				return false;
			} catch (IOException) {
				// Minecraft sedang terbuka dan mengunci paket lama. Mod memindahkannya saat dibuka lagi.
				Directory.CreateDirectory(Waiting);
				File.Copy(temp, Path.Combine(Waiting, name), true);
				File.Delete(temp);
				return true;
			}
		}

		public void Remove(Pack pack) {
			try {
				foreach (Pack p in Scan(Waiting).Concat(Scan(Packs)).Where(p => p.Namespace == pack.Namespace).ToList()) {
					Retire(p.File);
				}
			} catch (IOException e) {
				throw new UserException("Paket sedang dipakai. Tutup Minecraft dulu, lalu coba lagi.", e);
			}
		}

		/// <summary>Dipindah ke ".lama", bukan dihapus, supaya masih bisa dikembalikan.</summary>
		void Retire(string file) {
			string folder = Path.Combine(Packs, ".lama");
			Directory.CreateDirectory(folder);
			// Jam Windows hanya maju tiap ~15 ms, jadi waktu saja tidak cukup untuk nama yang unik.
			string stamp = DateTime.Now.ToString("yyyyMMdd-HHmmss-fff");
			string target = Path.Combine(folder, stamp + "-" + Path.GetFileName(file));
			for (int i = 2; File.Exists(target); i++) {
				target = Path.Combine(folder, stamp + "-" + i + "-" + Path.GetFileName(file));
			}
			File.Move(file, target);
		}

		// ---------- launcher ----------

		public static bool LauncherRunning {
			get { return Process.GetProcessesByName("MinecraftLauncher").Length > 0 || Process.GetProcessesByName("Minecraft").Length > 0; }
		}

		/// <returns>false kalau launcher tidak ketemu dan pemain harus membukanya sendiri</returns>
		public static bool OpenLauncher() {
			foreach (var root in new[] { Environment.SpecialFolder.ProgramFilesX86, Environment.SpecialFolder.ProgramFiles }) {
				string exe = Path.Combine(Environment.GetFolderPath(root), "Minecraft Launcher", "MinecraftLauncher.exe");
				if (File.Exists(exe)) {
					Process.Start(exe);
					return true;
				}
			}
			try {
				// Versi Microsoft Store tidak punya .exe yang bisa dibuka langsung, jadi dicari di daftar aplikasi Windows.
				dynamic shell = Activator.CreateInstance(Type.GetTypeFromProgID("Shell.Application"));
				foreach (dynamic app in shell.NameSpace("shell:AppsFolder").Items()) {
					if ((string) app.Name == "Minecraft Launcher") {
						app.InvokeVerb();
						return true;
					}
				}
			} catch (Exception) {
				// Dilaporkan lewat nilai balik.
			}
			return false;
		}
	}
}
