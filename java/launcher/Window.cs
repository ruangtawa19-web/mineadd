using System;
using System.Collections.Generic;
using System.Diagnostics;
using System.Drawing;
using System.IO;
using System.IO.Compression;
using System.Linq;
using System.Reflection;
using System.Runtime.CompilerServices;
using System.Runtime.InteropServices;
using System.Threading.Tasks;
using System.Web.Script.Serialization;
using System.Windows.Forms;
using Microsoft.Web.WebView2.Core;
using Microsoft.Web.WebView2.WinForms;

[assembly: AssemblyTitle("Mineadd")]
[assembly: AssemblyProduct("Mineadd")]
[assembly: AssemblyVersion("3.7.10.0")]
[assembly: System.Runtime.Versioning.TargetFramework(".NETFramework,Version=v4.8")]

namespace Mineadd {
	/// <summary>
	/// Jendela berisi satu halaman web (folder ui) yang ditampilkan WebView2, mesin Edge bawaan Windows.
	/// Halaman meminta tindakan lewat postMessage dan selalu dibalas keadaan terbaru.
	/// </summary>
	public class Window : Form {
		const string Host = "https://app.mineadd.example/";
		static readonly Color Back = Color.FromArgb(16, 14, 21);

		const string UpdateFeed = "https://api.github.com/repos/ruangtawa19-web/mineadd/releases/latest";

		readonly Core core;
		readonly Library library;
		Net.Release update;
		readonly WebView2 view = new WebView2();
		readonly object working = new object();
		readonly ZipArchive studio = new ZipArchive(new MemoryStream(Core.Resource("studio.zip")));
		/// <summary>Paket yang sedang ditampilkan, supaya halaman hanya bisa meminta file dari daftar ini.</summary>
		volatile Dictionary<string, Pack> shown = new Dictionary<string, Pack>();

		public Window(Core core) {
			this.core = core;
			library = new Library(core.Game);
			Text = Core.Name;
			AutoScaleDimensions = new SizeF(96, 96);
			AutoScaleMode = AutoScaleMode.Dpi;
			ClientSize = new Size(1200, 760);
			MinimumSize = new Size(960, 620);
			StartPosition = FormStartPosition.CenterScreen;
			BackColor = Back;
			Icon = Icon.ExtractAssociatedIcon(Application.ExecutablePath);
			view.Dock = DockStyle.Fill;
			view.DefaultBackgroundColor = Back;
			Controls.Add(view);
			Activated += (s, e) => Push();
			Load += (s, e) => Start();
		}

		async void Start() {
			try {
				var environment = await CoreWebView2Environment.CreateAsync(null, Path.Combine(Program.Data, "WebView2"));
				await view.EnsureCoreWebView2Async(environment);
				CoreWebView2 web = view.CoreWebView2;
				web.Settings.AreDefaultContextMenusEnabled = false;
				web.Settings.AreBrowserAcceleratorKeysEnabled = false;
				web.Settings.IsStatusBarEnabled = false;
				web.Settings.IsZoomControlEnabled = false;
				web.AddWebResourceRequestedFilter(Host + "*", CoreWebView2WebResourceContext.All);
				web.WebResourceRequested += (s, e) => {
					try {
						Serve(environment, e);
					} catch (Exception error) {
						Program.Log(error);
					}
				};
				web.NavigationCompleted += (s, e) => {
					if (!e.IsSuccess) {
						Program.Log("Halaman gagal dibuka: " + e.WebErrorStatus);
					}
				};
				web.NavigationStarting += (s, e) => e.Cancel = !e.Uri.StartsWith(Host, StringComparison.Ordinal);
				web.NewWindowRequested += (s, e) => e.Handled = true;
				web.WebMessageReceived += (s, e) => Receive(e);
				web.Navigate(Host + "index.html");
			} catch (Exception e) {
				Program.Log(e);
				MessageBox.Show(this, "Tampilan Mineadd gagal dibuka. Kirim tulisan ini ke Claude:\n\n" + e, Text, MessageBoxButtons.OK, MessageBoxIcon.Error);
				Close();
			}
		}

		// ---------- file untuk halaman ----------

		void Serve(CoreWebView2Environment environment, CoreWebView2WebResourceRequestedEventArgs e) {
			byte[] body = null;
			string path = "";
			try {
				var uri = new Uri(e.Request.Uri);
				path = Uri.UnescapeDataString(uri.AbsolutePath).TrimStart('/');
				if (e.Request.Uri.StartsWith(Host, StringComparison.Ordinal)) {
					body = Find(path);
				}
			} catch (Exception) {
				// Dijawab 404 di bawah.
			}
			string type = path.EndsWith(".html") ? "text/html; charset=utf-8" : path.EndsWith(".css") ? "text/css; charset=utf-8"
				: path.EndsWith(".js") ? "text/javascript; charset=utf-8" : path.EndsWith(".json") ? "application/json"
				: path.EndsWith(".txt") ? "text/plain; charset=utf-8" : path.EndsWith(".jpg") ? "image/jpeg" : "image/png";
			e.Response = body == null
				? environment.CreateWebResourceResponse(null, 404, "Not Found", "")
				: environment.CreateWebResourceResponse(new MemoryStream(body), 200, "OK", "Content-Type: " + type + "\nX-Content-Type-Options: nosniff\nCache-Control: max-age=3600");
		}

		byte[] Find(string path) {
			string[] parts = path.Split(new[] { '/' }, 3);
			if (parts[0] == "paket" && parts.Length == 3) {
				Pack pack;
				// Hanya gambar dan data, supaya paket tidak bisa menyelipkan halaman atau skrip.
				bool safe = parts[2].EndsWith(".png") || parts[2].EndsWith(".json");
				return safe && shown.TryGetValue(parts[1], out pack) ? Core.ReadEntry(pack, parts[2]) : null;
			}
			if (parts[0] == "layar" && parts.Length == 2) {
				string file = Shots().FirstOrDefault(f => Path.GetFileName(f) == parts[1]);
				return file == null ? null : File.ReadAllBytes(file);
			}
			if (parts[0] == "ikon" && parts.Length == 3) {
				return library.IconOf(parts[1], parts[2]);
			}
			if (parts[0] == "dunia" && parts.Length == 2) {
				return library.WorldIcon(parts[1]);
			}
			if (parts[0] == "studio") {
				ZipArchiveEntry entry = studio.GetEntry(path.Substring("studio/".Length));
				return entry == null ? null : Core.ReadAll(entry);
			}
			return Core.Resource(path);
		}

		string[] Shots() {
			return Directory.Exists(core.Screenshots)
				? Directory.GetFiles(core.Screenshots, "*.png").OrderByDescending(File.GetLastWriteTimeUtc).Take(60).ToArray() : new string[0];
		}

		// ---------- pesan ----------

		async void Receive(CoreWebView2WebMessageReceivedEventArgs e) {
			if (!e.Source.StartsWith(Host, StringComparison.Ordinal)) {
				return;
			}
			var message = (Dictionary<string, object>) new JavaScriptSerializer { MaxJsonLength = int.MaxValue }.DeserializeObject(e.WebMessageAsJson);
			object value;
			message.TryGetValue("value", out value);
			// null kalau pesannya tanpa file.
			var objects = e.AdditionalObjects;
			List<string> dropped = objects == null ? new List<string>() : objects.OfType<CoreWebView2File>().Select(f => f.Path).ToList();
			var reply = new Dictionary<string, object> { { "id", message["id"] } };
			try {
				string action = (string) message["action"];
				if (action == "browse") {
					using (var dialog = new OpenFileDialog { Filter = "Paket Mineadd Studio (*.zip)|*.zip", Multiselect = true }) {
						if (dialog.ShowDialog(this) == DialogResult.OK) {
							dropped = dialog.FileNames.ToList();
						}
					}
					action = "add";
				}
				reply["result"] = await Task.Run(() => {
					// Unduhan bisa lama dan tidak menyentuh paket Studio, jadi tidak ikut mengantre.
					if (action == "download" || action == "check-update" || action == "report") {
						return Slow(action, value, message["id"]);
					}
					lock (working) {
						return Run(action, value, dropped);
					}
				});
			} catch (UserException error) {
				reply["error"] = error.Message;
			} catch (Exception error) {
				reply["error"] = "Ada yang gagal. Kirim tulisan ini ke Claude:\n" + error;
			}
			try {
				reply["state"] = await Task.Run(() => State());
			} catch (Exception error) {
				Program.Log(error);
				if (!reply.ContainsKey("error")) {
					reply["error"] = "Isi folder Mineadd tidak terbaca: " + error.Message;
				}
			}
			Post(reply);
		}

		object Slow(string action, object value, object id) {
			if (action == "check-update") {
#if UJI
				return null;
#else
				update = Net.FindUpdate(UpdateFeed, Assembly.GetExecutingAssembly().GetName().Version);
				return update == null ? null : new { version = update.Version, notes = update.Notes };
#endif
			}
			if (action == "report") {
				return library.ReadReport("crash".Equals(value));
			}
			var file = (Dictionary<string, object>) value;
			Net.DownloadContent(library, (string) file["kind"], (string) file["url"], (string) file["name"], (string) file["sha512"], (string) file["replaces"], Reporter(id));
			if ((bool) file["enable"]) {
				library.SetEnabled((string) file["kind"], (string) file["name"], true);
			}
			return null;
		}

		/// <summary>Kemajuan dikirim paling sering sepuluh kali per detik, supaya halamannya tidak kebanjiran.</summary>
		Action<long, long> Reporter(object id) {
			var clock = Stopwatch.StartNew();
			long last = -1000;
			return (done, total) => {
				if (clock.ElapsedMilliseconds - last < 100) {
					return;
				}
				last = clock.ElapsedMilliseconds;
				BeginInvoke(new Action(() => Post(new { progress = id, done, total })));
			};
		}

		object Run(string action, object value, List<string> files) {
			switch (action) {
				case "state":
					return null;
				case "install":
					RequireClosedLauncher();
					core.Install();
					return null;
				case "play":
					if (!Core.OpenLauncher()) {
						throw new UserException("Minecraft Launcher tidak ketemu otomatis. Buka sendiri dari menu Start, lalu pilih profil \"Mineadd\".");
					}
					return null;
				case "add":
					return files.Select(f => new { ns = Core.Inspect(f).Namespace, waiting = core.Add(f) }).ToList();
				case "install-pack":
					return new[] { new { ns = shown[(string) value].Namespace, waiting = core.Add(shown[(string) value].File) } };
				case "enable":
					core.SetEnabled(shown[(string) value], true);
					return null;
				case "disable":
					core.SetEnabled(shown[(string) value], false);
					return null;
				case "remove":
					core.Remove(shown[(string) value]);
					return null;
				case "memory":
					RequireClosedLauncher();
					core.SetMemory(Convert.ToInt32(value));
					return null;
				case "shortcut":
					Program.CreateShortcut();
					return null;
				case "make":
					// Paket dari halaman Buat, dikirim sebagai isi .zip.
					string made = Path.GetTempFileName();
					try {
						File.WriteAllBytes(made, Convert.FromBase64String((string) value));
						return new[] { new { ns = Core.Inspect(made).Namespace, waiting = core.Add(made) } };
					} finally {
						File.Delete(made);
					}
				case "make-shader":
					var shader = (Dictionary<string, object>) value;
					return library.AddShader((string) shader["file"], Convert.FromBase64String((string) shader["zip"]));
				case "link":
					var link = new Uri((string) value);
					if (link.Scheme != "https" && link.Scheme != "http") {
						throw new UserException("Tautan ini tidak bisa dibuka.");
					}
					Process.Start(link.AbsoluteUri);
					return null;
				case "entry-on":
				case "entry-off":
				case "entry-delete":
					var entry = (Dictionary<string, object>) value;
					if (action == "entry-delete") {
						library.Delete((string) entry["kind"], (string) entry["file"]);
					} else {
						library.SetEnabled((string) entry["kind"], (string) entry["file"], action == "entry-on");
					}
					return null;
				case "world-backup":
					return library.Backup((string) value);
				case "world-delete":
					library.DeleteWorld((string) value);
					return null;
				case "backup-restore":
					return library.Restore((string) value);
				case "backup-delete":
					library.DeleteBackup((string) value);
					return null;
				case "update":
					if (update == null) {
						throw new UserException("Aplikasi sudah versi terbaru.");
					}
					Net.Replace(update, Application.ExecutablePath, (done, total) => {});
					Process.Start(Application.ExecutablePath);
					BeginInvoke(new Action(Close));
					return null;
				case "folder":
					string folder = value == null ? core.Game : Path.Combine(core.Game, new[] { "mineadd-studio", "mods", "saves", "screenshots", "resourcepacks", "shaderpacks", "backups" }.First(value.Equals));
					Directory.CreateDirectory(folder);
					Process.Start(folder);
					return null;
				default:
					throw new ArgumentException(action);
			}
		}

		static void RequireClosedLauncher() {
			if (Core.LauncherRunning) {
				// Launcher menulis ulang daftar profilnya saat ditutup, jadi perubahan kita bisa hilang.
				throw new UserException("Tutup Minecraft Launcher dulu, lalu coba lagi.");
			}
		}

		object State() {
			List<Pack> have, found;
			lock (working) {
				have = core.Installed();
				found = core.Downloaded();
			}
			var files = have.ToDictionary(p => p.Namespace);
			found.ForEach(p => files["unduhan-" + p.Namespace] = p);
			shown = files;
			return new {
				version = Core.ModVersion,
				app = Assembly.GetExecutingAssembly().GetName().Version.ToString(2),
				minecraft = core.HasMinecraft,
				installed = core.IsInstalled,
				outdated = !core.IsInstalled && core.HasAnyVersion,
				memory = core.Memory,
				maxMemory = Core.MaxMemory,
				totalMemory = Core.TotalMemory,
				suggestedMemory = Core.SuggestedMemory,
				lastPlayed = core.LastPlayed == null ? null : core.LastPlayed.Value.ToString("o"),
				packs = have.Select(p => Describe(p.Namespace, p)).ToList(),
				downloads = found.Select(p => Describe("unduhan-" + p.Namespace, p)).ToList(),
				playing = library.Playing,
				crashed = library.Crashed,
				hasReport = library.LastCrash != null,
				entries = Library.Folders.Keys.SelectMany(library.Entries).Select(e => new { kind = e.Kind, file = e.File, id = e.Id, name = e.Name, version = e.Version,
					description = e.Description, icon = e.Icon != null, sha512 = e.Sha512, enabled = e.Enabled, required = e.Required }).ToList(),
				worlds = library.Worlds().Select(w => new { folder = w.Folder, name = w.Name, mode = w.Mode, hardcore = w.Hardcore, icon = w.HasIcon, size = w.Size,
					played = w.PlaySeconds, time = w.LastPlayed.ToString("o") }).ToList(),
				backups = library.BackupFiles().Select(f => new { name = f.Name, size = f.Length, time = f.LastWriteTimeUtc.ToString("o") }).ToList(),
				shots = Shots().Select(f => new { name = Path.GetFileName(f), time = File.GetLastWriteTimeUtc(f).ToString("o") }).ToList(),
			};
		}

		static object Describe(string key, Pack p) {
			var file = new FileInfo(p.File);
			return new { key, ns = p.Namespace, items = p.Items, mobs = p.Mobs, skills = p.Skills, world = p.World, enabled = p.Enabled, waiting = p.Waiting,
				file = file.Name, size = file.Length, time = file.LastWriteTimeUtc.ToString("o") };
		}

		/// <summary>Kembali dari browser setelah mengunduh paket: daftar langsung diperbarui.</summary>
		async void Push() {
			if (view.CoreWebView2 == null) {
				return;
			}
			try {
				Post(new Dictionary<string, object> { { "state", await Task.Run(() => State()) } });
			} catch (IOException) {
				// File sedang ditulis browser. Dicoba lagi saat jendela aktif berikutnya.
			}
		}

		void Post(object message) {
			if (!IsDisposed && view.CoreWebView2 != null) {
				view.CoreWebView2.PostWebMessageAsJson(new JavaScriptSerializer { MaxJsonLength = int.MaxValue }.Serialize(message));
			}
		}

		[DllImport("dwmapi.dll")]
		static extern int DwmSetWindowAttribute(IntPtr window, int attribute, ref int value, int size);

		protected override void OnHandleCreated(EventArgs e) {
			base.OnHandleCreated(e);
			// Bilah judul gelap (Windows 10 2004+) dan sewarna halaman (Windows 11). Versi lama mengabaikannya.
			int dark = 1, caption = ColorTranslator.ToWin32(Back);
			DwmSetWindowAttribute(Handle, 20, ref dark, 4);
			DwmSetWindowAttribute(Handle, 35, ref caption, 4);
		}
	}

	static class Program {
		public static readonly string Data = Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.LocalApplicationData), Core.Name);

		[DllImport("user32.dll")]
		static extern bool SetProcessDPIAware();

		[STAThread]
		static void Main() {
			SetProcessDPIAware();
			Application.EnableVisualStyles();
			Application.SetCompatibleTextRenderingDefault(false);
			// Semua pustaka ada di dalam .exe, supaya pemain hanya menerima satu file.
			var loaded = new Dictionary<string, Assembly>();
			AppDomain.CurrentDomain.AssemblyResolve += (s, e) => {
				string name = new AssemblyName(e.Name).Name + ".dll";
				Assembly library;
				if (!loaded.TryGetValue(name, out library) && Assembly.GetExecutingAssembly().GetManifestResourceNames().Contains(name)) {
					// Disimpan: memuat byte yang sama dua kali menghasilkan tipe yang berbeda.
					loaded[name] = library = Assembly.Load(Core.Resource(name));
				}
				return library;
			};
			Open();
		}

		public static void Log(object what) {
			try {
				Directory.CreateDirectory(Data);
				File.AppendAllText(Path.Combine(Data, "error.log"), DateTime.Now.ToString("s") + " " + what + "\r\n");
			} catch (IOException) {
				// Catatan hanya membantu mencari masalah, tidak boleh menambah masalah.
			}
		}

		// Terpisah dari Main: tipe WebView2 baru dicari setelah AssemblyResolve terpasang.
		[MethodImpl(MethodImplOptions.NoInlining)]
		static void Open() {
			string native = Path.Combine(Data, Environment.Is64BitProcess ? "x64" : "x86");
			string loader = Path.Combine(native, "WebView2Loader.dll");
			byte[] bytes = Core.Resource("WebView2Loader." + Path.GetFileName(native) + ".dll");
			if (!File.Exists(loader) || !File.ReadAllBytes(loader).SequenceEqual(bytes)) {
				Directory.CreateDirectory(native);
				File.WriteAllBytes(loader, bytes);
			}
			CoreWebView2Environment.SetLoaderDllFolderPath(native);
			try {
				CoreWebView2Environment.GetAvailableBrowserVersionString();
			} catch (WebView2RuntimeNotFoundException) {
				if (MessageBox.Show("Mineadd butuh Microsoft WebView2, komponen gratis dari Microsoft yang belum ada di komputer ini.\n\nBuka halaman unduhannya? Pilih \"Evergreen Bootstrapper\", pasang, lalu buka Mineadd lagi.",
					"Mineadd", MessageBoxButtons.OKCancel, MessageBoxIcon.Information) == DialogResult.OK) {
					Process.Start("https://developer.microsoft.com/microsoft-edge/webview2");
				}
				return;
			}
			// Sisa pembaruan sebelumnya. Gagal kalau versi lamanya belum benar-benar tertutup; dicoba lagi lain kali.
			try {
				File.Delete(Application.ExecutablePath + ".lama");
			} catch (Exception) {
			}
			Application.Run(new Window(new Core(
				Environment.GetFolderPath(Environment.SpecialFolder.ApplicationData),
				Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.UserProfile), "Downloads"))));
		}

		/// <summary>Aplikasi disalin dari Unduhan ke tempat tetap, supaya pintasannya tidak putus saat Unduhan dibersihkan.</summary>
		public static void CreateShortcut() {
			string home = Path.Combine(Data, Core.Name + ".exe");
			if (!string.Equals(home, Application.ExecutablePath, StringComparison.OrdinalIgnoreCase)) {
				File.Copy(Application.ExecutablePath, home, true);
			}
			dynamic shell = Activator.CreateInstance(Type.GetTypeFromProgID("WScript.Shell"));
			foreach (var place in new[] { Environment.SpecialFolder.DesktopDirectory, Environment.SpecialFolder.Programs }) {
				dynamic link = shell.CreateShortcut(Path.Combine(Environment.GetFolderPath(place), Core.Name + ".lnk"));
				link.TargetPath = home;
				link.WorkingDirectory = Data;
				link.Save();
			}
		}
	}
}
