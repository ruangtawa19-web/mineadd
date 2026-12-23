using System;
using System.Collections.Generic;
using System.Diagnostics;
using System.Drawing;
using System.IO;
using System.Linq;
using System.Runtime.InteropServices;
using System.Windows.Forms;

[assembly: System.Reflection.AssemblyTitle("Mineadd")]
[assembly: System.Reflection.AssemblyProduct("Mineadd")]
[assembly: System.Reflection.AssemblyVersion("1.0.0.0")]

namespace Mineadd {
	public class Window : Form {
		const string StudioUrl = "https://claude.ai/artifact/Fq2Diuq6bPJpWzHGYYUDXY";
		static readonly Color Back = Color.FromArgb(24, 22, 32);
		static readonly Color Card = Color.FromArgb(38, 35, 50);
		static readonly Color Accent = Color.FromArgb(124, 77, 219);
		static readonly Color Muted = Color.FromArgb(172, 166, 190);

		readonly Core core;
		readonly Label status = new Label();
		readonly Button play = new Button();
		readonly FlowLayoutPanel list = new FlowLayoutPanel();
		string shown = "";

		public Window(Core core) {
			this.core = core;
			Text = "Mineadd";
			AutoScaleDimensions = new SizeF(96, 96);
			AutoScaleMode = AutoScaleMode.Dpi;
			ClientSize = new Size(720, 540);
			MinimumSize = new Size(620, 420);
			StartPosition = FormStartPosition.CenterScreen;
			BackColor = Back;
			ForeColor = Color.White;
			Font = new Font("Segoe UI", 10);
			AllowDrop = true;
			try {
				Icon = Icon.ExtractAssociatedIcon(Application.ExecutablePath);
			} catch (Exception) {
				// Tanpa ikon pun tetap jalan.
			}

			var header = new Panel { Dock = DockStyle.Top, Height = 96 };
			header.Controls.Add(new Label { Text = "Mineadd", Font = new Font("Segoe UI", 20, FontStyle.Bold), AutoSize = true, Location = new Point(20, 14) });
			status.AutoSize = true;
			status.ForeColor = Muted;
			status.Location = new Point(24, 58);
			header.Controls.Add(status);
			Style(play, Accent);
			play.Font = new Font("Segoe UI", 13, FontStyle.Bold);
			play.Size = new Size(170, 52);
			play.Location = new Point(header.Width - 190, 22);
			play.Anchor = AnchorStyles.Top | AnchorStyles.Right;
			play.Click += (s, e) => Try(Play);
			header.Controls.Add(play);

			var footer = new FlowLayoutPanel { Dock = DockStyle.Bottom, Height = 54, Padding = new Padding(14, 8, 14, 8) };
			footer.Controls.Add(Small("Buka Mineadd Studio", () => Process.Start(StudioUrl)));
			footer.Controls.Add(Small("Pilih file paket...", Browse));
			footer.Controls.Add(Small("Buka folder game", () => {
				Directory.CreateDirectory(core.Game);
				Process.Start(core.Game);
			}));

			list.Dock = DockStyle.Fill;
			list.AutoScroll = true;
			list.FlowDirection = FlowDirection.TopDown;
			list.WrapContents = false;
			list.Padding = new Padding(20, 4, 20, 4);
			list.SizeChanged += (s, e) => FitRows();

			Controls.Add(list);
			Controls.Add(footer);
			Controls.Add(header);

			DragEnter += (s, e) => e.Effect = e.Data.GetDataPresent(DataFormats.FileDrop) ? DragDropEffects.Copy : DragDropEffects.None;
			DragDrop += (s, e) => Try(() => {
				foreach (string file in (string[]) e.Data.GetData(DataFormats.FileDrop)) {
					AddPack(file);
				}
			});
			// Kembali dari browser setelah mengunduh paket: daftar langsung diperbarui.
			Activated += (s, e) => Try(Reload);
			Try(Reload);
		}

		// ---------- tindakan ----------

		void Play() {
			if (!core.IsInstalled) {
				if (Core.LauncherRunning) {
					// Launcher menulis ulang daftar profilnya saat ditutup, jadi profil Mineadd bisa hilang.
					throw new UserException("Tutup Minecraft Launcher dulu, lalu klik tombol ini lagi.");
				}
				core.Install();
				Reload();
				MessageBox.Show(this, "Mineadd " + Core.ModVersion + " sudah terpasang. Klik Main untuk membuka Minecraft Launcher.", Text);
				return;
			}
			if (!Core.OpenLauncher()) {
				throw new UserException("Minecraft Launcher tidak ketemu otomatis. Buka sendiri dari menu Start, lalu pilih profil \"Mineadd\".");
			}
			status.Text = "Di Minecraft Launcher, pilih profil \"Mineadd\" lalu klik Play.";
		}

		void Browse() {
			using (var dialog = new OpenFileDialog { Filter = "Paket Mineadd Studio (*.zip)|*.zip" }) {
				if (dialog.ShowDialog(this) == DialogResult.OK) {
					AddPack(dialog.FileName);
				}
			}
		}

		void AddPack(string file) {
			bool waiting = core.Add(file);
			Reload();
			if (waiting) {
				MessageBox.Show(this, "Paket siap. Tutup lalu buka lagi Minecraft supaya isinya muncul.", Text);
			}
		}

		void RemovePack(Pack pack) {
			var answer = MessageBox.Show(this, "Hapus paket \"" + pack.Namespace + "\"?\n\nItem dan mob dari paket ini akan hilang dari world yang memakainya.",
				Text, MessageBoxButtons.YesNo, MessageBoxIcon.Warning, MessageBoxDefaultButton.Button2);
			if (answer == DialogResult.Yes) {
				core.Remove(pack);
				Reload();
			}
		}

		void Try(Action action) {
			try {
				action();
			} catch (UserException e) {
				MessageBox.Show(this, e.Message, Text, MessageBoxButtons.OK, MessageBoxIcon.Information);
			} catch (Exception e) {
				MessageBox.Show(this, "Ada yang gagal. Kirim tulisan ini ke Claude:\n\n" + e, Text, MessageBoxButtons.OK, MessageBoxIcon.Error);
			}
		}

		// ---------- tampilan ----------

		void Reload() {
			bool installed = core.IsInstalled;
			play.Text = installed ? "Main" : core.HasAnyVersion ? "Perbarui" : "Pasang";
			status.Text = !core.HasMinecraft ? "Minecraft Java belum ditemukan di komputer ini."
				: installed ? "Mod " + Core.ModVersion + " terpasang, Minecraft 1.21.1"
				: "Klik " + play.Text + " untuk memasang mod " + Core.ModVersion + ". Cukup sekali.";

			List<Pack> have = core.Installed();
			List<Pack> found = core.Downloaded();
			string state = string.Join("|", have.Concat(found).Select(p => p.File + p.Items + "," + p.Mobs + File.GetLastWriteTimeUtc(p.File).Ticks));
			if (state == shown && list.Controls.Count > 0) {
				return;
			}
			shown = state;
			list.SuspendLayout();
			foreach (Control c in list.Controls.Cast<Control>().ToList()) {
				c.Dispose();
			}
			if (found.Count > 0) {
				Heading("Ditemukan di folder Unduhan");
				foreach (Pack p in found) {
					bool update = have.Any(h => h.Namespace == p.Namespace);
					Row(p, p.Summary + "  ·  " + Path.GetFileName(p.File), update ? "Perbarui" : "Pasang", Accent, () => AddPack(p.File));
				}
			}
			Heading("Paket terpasang");
			foreach (Pack p in have) {
				Row(p, p.Summary + (p.Waiting ? "  ·  aktif setelah Minecraft dibuka lagi" : ""), "Hapus", Color.FromArgb(70, 64, 90), () => RemovePack(p));
			}
			if (have.Count == 0) {
				list.Controls.Add(new Label { AutoSize = true, ForeColor = Muted, Margin = new Padding(0, 4, 0, 0),
					Text = "Belum ada. Buat item atau mob di Mineadd Studio, klik \"Unduh paket Java\",\nlalu kembali ke sini. Paketnya muncul sendiri. Bisa juga seret file .zip ke jendela ini." });
			}
			list.ResumeLayout();
			FitRows();
		}

		void Heading(string text) {
			list.Controls.Add(new Label { Text = text, AutoSize = true, Font = new Font("Segoe UI", 11, FontStyle.Bold), Margin = new Padding(0, 10, 0, 6) });
		}

		void Row(Pack pack, string detail, string action, Color color, Action click) {
			var row = new Panel { Height = 62, BackColor = Card, Margin = new Padding(0, 0, 0, 8) };
			row.Controls.Add(new Label { Text = pack.Namespace, AutoSize = true, Font = new Font("Segoe UI", 11, FontStyle.Bold), Location = new Point(14, 9) });
			row.Controls.Add(new Label { Text = detail, AutoSize = true, ForeColor = Muted, Location = new Point(14, 33) });
			var button = new Button { Text = action, Size = new Size(100, 34), Anchor = AnchorStyles.Top | AnchorStyles.Right };
			button.Location = new Point(row.Width - 114, 14);
			Style(button, color);
			button.Click += (s, e) => Try(click);
			row.Controls.Add(button);
			button.BringToFront();
			list.Controls.Add(row);
		}

		void FitRows() {
			foreach (Panel row in list.Controls.OfType<Panel>()) {
				row.Width = list.ClientSize.Width - list.Padding.Horizontal;
			}
		}

		Button Small(string text, Action click) {
			var button = new Button { Text = text, AutoSize = true, Height = 34, Margin = new Padding(6, 2, 6, 2) };
			Style(button, Card);
			button.Click += (s, e) => Try(click);
			return button;
		}

		static void Style(Button button, Color color) {
			button.FlatStyle = FlatStyle.Flat;
			button.FlatAppearance.BorderSize = 0;
			button.BackColor = color;
			button.ForeColor = Color.White;
			button.Cursor = Cursors.Hand;
		}

		[DllImport("user32.dll")]
		static extern bool SetProcessDPIAware();

		[STAThread]
		static void Main() {
			if (Environment.OSVersion.Platform == PlatformID.Win32NT) {
				SetProcessDPIAware();
			}
			Application.EnableVisualStyles();
			Application.SetCompatibleTextRenderingDefault(false);
			Application.Run(new Window(new Core(
				Environment.GetFolderPath(Environment.SpecialFolder.ApplicationData),
				Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.UserProfile), "Downloads"))));
		}
	}
}
