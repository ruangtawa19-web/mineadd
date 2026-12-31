using System;
using System.Collections.Generic;
using System.IO;
using System.IO.Compression;
using System.Linq;
using System.Security.Cryptography;
using System.Text;
using System.Web.Script.Serialization;

namespace Mineadd {
	/// <summary>Dijalankan build.sh. Argumen: paket contoh dari Studio.</summary>
	static class Tests {
		static void Check(bool ok, string what) {
			if (!ok) {
				throw new Exception("GAGAL: " + what);
			}
			Console.WriteLine("lulus: " + what);
		}

		static bool Refused(Action action) {
			try {
				action();
				return false;
			} catch (UserException) {
				return true;
			}
		}

		static void Main(string[] args) {
			string root = Path.Combine(Path.GetTempPath(), "mineadd-" + Guid.NewGuid());
			string minecraft = Path.Combine(root, ".minecraft");
			string downloads = Path.Combine(root, "Downloads");
			Directory.CreateDirectory(minecraft);
			Directory.CreateDirectory(downloads);
			var core = new Core(root, downloads);
			try {
				Check(Refused(core.Install) && !Directory.Exists(core.Game), "tanpa Minecraft: ditolak, tidak ada yang ditulis");

				string profiles = Path.Combine(minecraft, "launcher_profiles.json");
				File.WriteAllText(profiles, "rusak");
				Check(Refused(core.Install) && File.ReadAllText(profiles) == "rusak" && !Directory.Exists(core.Game), "profil launcher rusak: tidak disentuh");

				File.WriteAllText(profiles, "{\"profiles\":{\"abc\":{\"name\":\"Punya Zero é\",\"lastUsed\":\"2026-01-02T03:04:05.678Z\",\"javaArgs\":\"-Xmx4G\"}},\"settings\":{\"keepLauncherOpen\":true},\"version\":3}");
				Directory.CreateDirectory(Path.Combine(core.Game, "mods"));
				File.WriteAllText(Path.Combine(core.Game, "mods", "mineadd-fabric-1.21.1-0.1.0.jar"), "lama");
				File.WriteAllText(Path.Combine(core.Game, "mods", "mod-lain.jar"), "lain");
				Check(!core.IsInstalled && core.HasAnyVersion, "versi lama terdeteksi");
				core.Install();
				Check(core.IsInstalled, "terpasang");
				string[] mods = Directory.GetFiles(Path.Combine(core.Game, "mods")).Select(Path.GetFileName).ToArray();
				Check(mods.Length == 3 && mods.Contains("mod-lain.jar") && !mods.Contains("mineadd-fabric-1.21.1-0.1.0.jar"), "jar lama diganti, mod lain dibiarkan");
				var json = (Dictionary<string, object>) new JavaScriptSerializer().DeserializeObject(File.ReadAllText(profiles));
				var all = (Dictionary<string, object>) json["profiles"];
				var mine = (Dictionary<string, object>) all["abc"];
				Check((string) mine["name"] == "Punya Zero é" && (string) mine["javaArgs"] == "-Xmx4G" && (string) mine["lastUsed"] == "2026-01-02T03:04:05.678Z"
					&& (int) json["version"] == 3 && (bool) ((Dictionary<string, object>) json["settings"])["keepLauncherOpen"], "profil lain tetap utuh");
				var added = (Dictionary<string, object>) all[Core.ProfileId];
				Check((string) added["gameDir"] == core.Game && File.Exists(Path.Combine(minecraft, "versions", (string) added["lastVersionId"], added["lastVersionId"] + ".json")), "profil Mineadd benar");
				Check(core.Memory == Core.SuggestedMemory, "RAM awal sesuai komputer");
				core.SetMemory(2);
				Check(core.Memory == 2 && core.IsInstalled && File.ReadAllText(profiles).Contains("-Xmx4G") && File.ReadAllText(profiles).Contains("G1GC"), "RAM bisa diubah, argumen lain dan profil lain tetap");
				Check(Refused(() => core.SetMemory(500)), "RAM di luar batas ditolak");
				core.Install();
				Check(core.Memory == 2, "memasang ulang tidak mengembalikan RAM");

				File.Copy(args[0], Path.Combine(downloads, "paket (1).zip"));
				File.WriteAllText(Path.Combine(downloads, "bukan.zip"), "bukan zip");
				Check(core.Downloaded().Count == 1 && core.Downloaded()[0].Mobs == 3, "paket di Unduhan ketemu, file lain diabaikan");
				Check(!core.Add(core.Downloaded()[0].File) && core.Installed().Count == 1 && core.Downloaded().Count == 0, "paket terpasang");
				core.Add(args[0]);
				Check(core.Installed().Count == 1, "memasang ulang mengganti, tidak menumpuk");
				Check(Refused(() => core.Add(Path.Combine(downloads, "bukan.zip"))), "file rusak ditolak");
				Check(Core.ReadEntry(core.Installed()[0], "data/tesstudio/mineadd/content.json") != null && Core.ReadEntry(core.Installed()[0], "tidak/ada") == null, "isi paket bisa dibaca");

				core.SetEnabled(core.Installed()[0], false);
				Check(!core.Installed().Single().Enabled && Directory.GetFiles(Path.Combine(core.Game, "mineadd-studio"), "*.zip").Length == 0 && core.Downloaded().Count == 0, "paket dimatikan");
				core.SetEnabled(core.Installed()[0], true);
				Check(core.Installed().Single().Enabled, "paket dinyalakan lagi");

				core.Remove(core.Installed()[0]);
				Check(core.Installed().Count == 0 && Directory.GetFiles(Path.Combine(core.Game, "mineadd-studio", ".lama")).Length == 2, "paket dihapus masih ada di .lama");

				for (int i = 0; i < 20; i++) {
					core.Add(args[0]);
					core.Remove(core.Installed()[0]);
				}
				Check(core.Installed().Count == 0 && Directory.GetFiles(Path.Combine(core.Game, "mineadd-studio", ".lama")).Length == 22, "pasang dan hapus beruntun tidak bertabrakan");

				core.Add(args[0]);
				core.SetEnabled(core.Installed()[0], false);
				core.Add(args[0]);
				Check(core.Installed().Single().Enabled, "memasang paket yang dimatikan menyalakannya, tidak ganda");
				core.Remove(core.Installed()[0]);

				core.Add(args[0]);
				Pack used = core.Installed()[0];
				using (File.Open(used.File, FileMode.Open, FileAccess.Read, FileShare.Read)) { // seperti Minecraft yang sedang terbuka
					if (Environment.OSVersion.Platform == PlatformID.Win32NT) { // Linux tidak mengunci file
						Check(Refused(() => core.Remove(used)), "paket yang sedang dipakai tidak bisa dihapus");
						Check(core.Add(args[0]) && core.Installed().Count == 1 && core.Installed()[0].Waiting, "paket yang sedang dipakai diganti nanti");
					}
				}
				Check(!core.Add(args[0]) && core.Installed().Count == 1 && !core.Installed()[0].Waiting, "setelah Minecraft ditutup langsung terpasang");

				Others(core.Game);
				Updates(root);
			} finally {
				Directory.Delete(root, true);
			}
		}

		static void Zip(string file, string entry, string text) {
			Directory.CreateDirectory(Path.GetDirectoryName(file));
			using (ZipArchive zip = ZipFile.Open(file, ZipArchiveMode.Create))
			using (var w = new StreamWriter(zip.CreateEntry(entry).Open())) {
				w.Write(text);
			}
		}

		static void Others(string game) {
			var library = new Library(game);
			var mods = library.Entries("mod");
			Check(mods.Count(m => m.Required) == 2 && mods.Any(m => m.Id == "mineadd" && m.Sha512.Length == 128 && m.Icon != null) && library.IconOf("mod", mods.First(m => m.Id == "mineadd").File) != null, "mod wajib dikenali");
			Check(Refused(() => library.Delete("mod", mods.First(m => m.Required).File)) && Refused(() => library.Delete("mod", "../options.txt")), "mod wajib dan file di luar folder tidak bisa dihapus");
			Zip(Path.Combine(game, "mods", "contoh.jar"), "fabric.mod.json", "{\"id\":\"contoh\",\"name\":\"Mod Contoh\",\"version\":\"1.0\"}");
			library.SetEnabled("mod", "contoh.jar", false);
			Check(File.Exists(Path.Combine(game, "mods", "contoh.jar.disabled")) && library.Entries("mod").Single(m => m.Id == "contoh").Enabled == false, "mod dimatikan");
			library.SetEnabled("mod", "contoh.jar.disabled", true);
			library.Delete("mod", "contoh.jar");
			Check(library.Entries("mod").All(m => m.Id != "contoh"), "mod dihapus");

			string options = Path.Combine(game, "options.txt");
			File.WriteAllText(options, "version:3955\nfov:0.5\nresourcePacks:[\"vanilla\",\"fabric\"]\nlang:id_id\n");
			Zip(Path.Combine(game, "resourcepacks", "Batu Ungu.zip"), "pack.mcmeta", "{\"pack\":{\"pack_format\":34,\"description\":\"§5Ungu\"}}");
			library.SetEnabled("resourcepack", "Batu Ungu.zip", true);
			Check(File.ReadAllLines(options).SequenceEqual(new[] { "version:3955", "fov:0.5", "resourcePacks:[\"vanilla\",\"fabric\",\"file/Batu Ungu.zip\"]", "lang:id_id" })
				&& library.Entries("resourcepack").Single().Enabled && library.Entries("resourcepack").Single().Description == "Ungu", "tekstur dinyalakan, setelan lain tetap");
			library.Delete("resourcepack", "Batu Ungu.zip");
			Check(!File.ReadAllText(options).Contains("Batu Ungu"), "tekstur dihapus dari setelan juga");
			Zip(Path.Combine(game, "shaderpacks", "Senja é.zip"), "shaders/final.fsh", "");
			library.SetEnabled("shader", "Senja é.zip", true);
			Check(library.Entries("shader").Single().Enabled && File.ReadAllText(Path.Combine(game, "config", "iris.properties")).Contains(@"shaderPack=Senja \u00e9.zip"), "shader dinyalakan");

			string made = Path.Combine(game, "contoh.zip"), installed = Path.Combine(game, "shaderpacks", "buatan.zip");
			Zip(made, "shaders/final.fsh", "satu");
			Check(library.AddShader("buatan.zip", File.ReadAllBytes(made)) && library.Entries("shader").Single(e => e.Enabled).File == "buatan.zip", "shader buatan sendiri dipasang dan dinyalakan");
			File.Delete(made);
			Zip(made, "shaders/final.fsh", "versi kedua");
			byte[] second = File.ReadAllBytes(made);
			using (File.Open(installed, FileMode.Open, FileAccess.Read, FileShare.ReadWrite | FileShare.Delete)) { // begitu Java membuka shader yang sedang dipakai
				Check(library.AddShader("buatan.zip", second) && File.ReadAllBytes(installed).SequenceEqual(second), "shader yang sedang dipakai bisa diganti");
			}
			Zip(Path.Combine(game, "salah.zip"), "pack.mcmeta", "{}");
			Check(Refused(() => library.AddShader("../jahat.zip", second)) && Refused(() => library.AddShader("a.zip", new byte[] { 1, 2 })) && Refused(() => library.AddShader("buatan.zip", File.ReadAllBytes(Path.Combine(game, "salah.zip"))))
				&& File.ReadAllBytes(installed).SequenceEqual(second) && Directory.GetFiles(Path.Combine(game, "shaderpacks")).Length == 2, "shader yang salah ditolak tanpa merusak yang lama");
			library.SetEnabled("shader", "Senja é.zip", true); // dipakai lagi di bawah

			string world = Path.Combine(library.Saves, "Dunia Baru");
			Directory.CreateDirectory(Path.Combine(world, "stats"));
			File.WriteAllText(Path.Combine(world, "stats", "a.json"), "{\"stats\":{\"minecraft:custom\":{\"minecraft:play_time\":72000}}}");
			using (var gzip = new GZipStream(File.Create(Path.Combine(world, "level.dat")), CompressionMode.Compress)) {
				var nbt = new List<byte> { 10, 0, 0, 10, 0, 4 };
				nbt.AddRange(Encoding.ASCII.GetBytes("Data"));
				nbt.AddRange(new byte[] { 12, 0, 1, 65, 0, 0, 0, 1, 0, 0, 0, 0, 0, 0, 0, 0, 3, 0, 8 });
				nbt.AddRange(Encoding.ASCII.GetBytes("GameType"));
				nbt.AddRange(new byte[] { 0, 0, 0, 1, 8, 0, 9 });
				nbt.AddRange(Encoding.ASCII.GetBytes("LevelName"));
				nbt.AddRange(new byte[] { 0, 5 });
				nbt.AddRange(Encoding.ASCII.GetBytes("Istan"));
				nbt.AddRange(new byte[] { 10, 0, 19 });
				nbt.AddRange(Encoding.ASCII.GetBytes("difficulty_settings"));
				nbt.AddRange(new byte[] { 1, 0, 8 });
				nbt.AddRange(Encoding.ASCII.GetBytes("hardcore"));
				nbt.AddRange(new byte[] { 1, 0 });
				nbt.AddRange(new byte[] { 0, 0 });
				gzip.Write(nbt.ToArray(), 0, nbt.Count);
			}
			World found = library.Worlds().Single();
			Check(found.Name == "Istan" && found.Mode == "Creative" && found.PlaySeconds == 3600 && found.Size > 0 && found.Hardcore, "world terbaca");
			Directory.CreateDirectory(Path.Combine(world, "players"));
			Directory.Move(Path.Combine(world, "stats"), Path.Combine(world, "players", "stats"));
			Check(new Library(game).Worlds().Single().PlaySeconds == 3600, "waktu main terbaca di susunan world 26.4.1");
			string backup = library.Backup("Dunia Baru");
			Check(library.BackupFiles().Single().Name == backup, "world dicadangkan");
			Check(library.Restore(backup) == "Dunia Baru (2)" && library.Worlds().Count == 2 && Directory.GetDirectories(library.Saves).Length == 2, "cadangan jadi world baru, yang lama tidak tertimpa");
			library.DeleteWorld("Dunia Baru (2)");
			Check(library.Worlds().Count == 1 && Refused(() => library.DeleteWorld("..")), "world dihapus");
			if (Environment.OSVersion.Platform == PlatformID.Win32NT) {
				using (File.Open(Path.Combine(world, "session.lock"), FileMode.Create, FileAccess.ReadWrite, FileShare.Read)) {
					Check(Refused(() => library.Backup("Dunia Baru")), "world yang sedang dimainkan tidak disentuh");
				}
				Directory.CreateDirectory(Path.Combine(game, "logs"));
				using (File.Open(Path.Combine(game, "logs", "latest.log"), FileMode.Create, FileAccess.Write, FileShare.ReadWrite | FileShare.Delete)) {
					Check(library.Playing && Refused(() => library.SetEnabled("shader", "Senja é.zip", false)), "game yang sedang jalan dikenali");
				}
				Check(!library.Playing, "game yang sudah ditutup dikenali");
			}
			Check(Refused(() => Net.DownloadContent(library, "mod", "https://contoh.test/a.jar", "a.jar", new string('0', 128), null, (a, b) => {}))
				&& Refused(() => Net.DownloadContent(library, "mod", "https://cdn.modrinth.com/a.jar", "../a.jar", new string('0', 128), null, (a, b) => {})), "unduhan dari tempat lain atau ke luar folder ditolak");
		}

		static void Updates(string root) {
			string exe = Path.Combine(root, "Mineadd.exe"), fresh = Path.Combine(root, "baru.bin"), feed = Path.Combine(root, "rilis.json");
			File.WriteAllText(exe, "lama");
			File.WriteAllText(fresh, "baru");
			string hash;
			using (var sha = SHA256.Create()) {
				hash = Library.Hex(sha.ComputeHash(File.ReadAllBytes(fresh)));
			}
			Action<string, string> publish = (tag, digest) => File.WriteAllText(feed, new JavaScriptSerializer().Serialize(new { tag_name = tag, body = "Catatan",
				assets = new[] { new { name = "Mineadd.exe", digest, browser_download_url = new Uri(fresh).AbsoluteUri } } }));
			string url = new Uri(feed).AbsoluteUri;
			publish("aplikasi-3.0", "sha256:" + hash);
			Check(Net.FindUpdate(url, new Version(3, 0, 0, 0)) == null, "versi yang sama bukan pembaruan");
			publish("aplikasi-3.10", null);
			Check(Net.FindUpdate(url, new Version(3, 9, 0, 0)) == null, "pembaruan tanpa hash diabaikan");
			publish("aplikasi-3.10", "sha256:" + new string('0', 64));
			Check(Refused(() => Net.Replace(Net.FindUpdate(url, new Version(3, 9, 0, 0)), exe, (a, b) => {})) && File.ReadAllText(exe) == "lama", "pembaruan yang rusak ditolak, aplikasi lama utuh");
			publish("aplikasi-3.10", "sha256:" + hash);
			Net.Replace(Net.FindUpdate(url, new Version(3, 9, 0, 0)), exe, (a, b) => {});
			Check(File.ReadAllText(exe) == "baru", "aplikasi diperbarui");
		}
	}
}
