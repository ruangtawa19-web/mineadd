using System;
using System.Collections.Generic;
using System.IO;
using System.Linq;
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
				var added = (Dictionary<string, object>) all["mineadd"];
				Check((string) added["gameDir"] == core.Game && File.Exists(Path.Combine(minecraft, "versions", (string) added["lastVersionId"], added["lastVersionId"] + ".json")), "profil Mineadd benar");

				File.Copy(args[0], Path.Combine(downloads, "paket (1).zip"));
				File.WriteAllText(Path.Combine(downloads, "bukan.zip"), "bukan zip");
				Check(core.Downloaded().Count == 1 && core.Downloaded()[0].Mobs == 3, "paket di Unduhan ketemu, file lain diabaikan");
				Check(!core.Add(core.Downloaded()[0].File) && core.Installed().Count == 1 && core.Downloaded().Count == 0, "paket terpasang");
				core.Add(args[0]);
				Check(core.Installed().Count == 1, "memasang ulang mengganti, tidak menumpuk");
				Check(Refused(() => core.Add(Path.Combine(downloads, "bukan.zip"))), "file rusak ditolak");
				core.Remove(core.Installed()[0]);
				Check(core.Installed().Count == 0 && Directory.GetFiles(Path.Combine(core.Game, "mineadd-studio", ".lama")).Length == 2, "paket dihapus masih ada di .lama");

				for (int i = 0; i < 20; i++) {
					core.Add(args[0]);
					core.Remove(core.Installed()[0]);
				}
				Check(core.Installed().Count == 0 && Directory.GetFiles(Path.Combine(core.Game, "mineadd-studio", ".lama")).Length == 22, "pasang dan hapus beruntun tidak bertabrakan");

				core.Add(args[0]);
				Pack used = core.Installed()[0];
				using (File.Open(used.File, FileMode.Open, FileAccess.Read, FileShare.Read)) { // seperti Minecraft yang sedang terbuka
					if (Environment.OSVersion.Platform == PlatformID.Win32NT) { // Linux tidak mengunci file
						Check(Refused(() => core.Remove(used)), "paket yang sedang dipakai tidak bisa dihapus");
						Check(core.Add(args[0]) && core.Installed().Count == 1 && core.Installed()[0].Waiting, "paket yang sedang dipakai diganti nanti");
					}
				}
				Check(!core.Add(args[0]) && core.Installed().Count == 1 && !core.Installed()[0].Waiting, "setelah Minecraft ditutup langsung terpasang");
			} finally {
				Directory.Delete(root, true);
			}
		}
	}
}
