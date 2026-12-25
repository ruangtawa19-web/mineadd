using System;
using System.Collections.Generic;
using System.IO;
using System.Linq;
using System.Net;
using System.Security.Cryptography;
using System.Text;
using System.Text.RegularExpressions;
using System.Web.Script.Serialization;

namespace Mineadd {
	/// <summary>Unduhan mod dari Modrinth dan pembaruan aplikasi dari GitHub. Semua file dicocokkan dengan hash-nya.</summary>
	public static class Net {
		const string Agent = "mod-launcher/3.0";

		static Net() {
			// Program .NET Framework lama bisa memilih TLS 1.0, yang ditolak hampir semua server.
			ServicePointManager.SecurityProtocol = SecurityProtocolType.Tls12;
		}

		public static WebResponse Open(string url) {
			WebRequest request = WebRequest.Create(url);
			request.Timeout = 20000;
			var http = request as HttpWebRequest;
			if (http != null) {
				http.UserAgent = Agent;
				http.ReadWriteTimeout = 30000;
			}
			return request.GetResponse();
		}

		/// <summary>Mengunduh ke file sementara, mencocokkan hash, baru memberinya nama asli.</summary>
		public static void Download(string url, string target, HashAlgorithm algorithm, string hash, Action<long, long> progress) {
			string temp = target + ".mengunduh";
			try {
				using (algorithm)
				using (WebResponse response = Open(url)) {
					using (Stream from = response.GetResponseStream())
					using (Stream to = File.Create(temp)) {
						var buffer = new byte[81920];
						long done = 0;
						for (int n; (n = from.Read(buffer, 0, buffer.Length)) > 0;) {
							to.Write(buffer, 0, n);
							algorithm.TransformBlock(buffer, 0, n, null, 0);
							progress(done += n, response.ContentLength);
						}
						algorithm.TransformFinalBlock(buffer, 0, 0);
					}
					if (!string.Equals(Library.Hex(algorithm.Hash), hash, StringComparison.OrdinalIgnoreCase)) {
						throw new UserException("Unduhan " + Path.GetFileName(target) + " tidak utuh. Coba lagi.");
					}
				}
				if (File.Exists(target)) {
					File.Delete(target);
				}
				File.Move(temp, target);
			} catch (WebException e) {
				throw new UserException("Unduhan terputus. Periksa internet, lalu coba lagi.", e);
			} catch (IOException e) {
				throw new UserException("Unduhan gagal disimpan. Periksa internet dan pastikan Minecraft tertutup, lalu coba lagi.", e);
			} finally {
				File.Delete(temp);
			}
		}

		/// <param name="replaces">nama file versi lama yang diganti, atau null</param>
		public static void DownloadContent(Library library, string kind, string url, string name, string sha512, string replaces, Action<long, long> progress) {
			string end = kind == "mod" ? ".jar" : ".zip";
			if (!Library.Folders.ContainsKey(kind) || !url.StartsWith("https://cdn.modrinth.com/", StringComparison.Ordinal)
				|| !name.EndsWith(end) || name.StartsWith(".") || name.IndexOfAny(Path.GetInvalidFileNameChars()) >= 0 || !Regex.IsMatch(sha512, "^[0-9a-fA-F]{128}$")) {
				throw new UserException("File ini tidak bisa dipasang: " + name);
			}
			if (library.Playing) {
				throw new UserException("Minecraft sedang terbuka. Tutup dulu, lalu coba lagi.");
			}
			string folder = library.FolderOf(kind);
			Directory.CreateDirectory(folder);
			Download(url, Path.Combine(folder, name), SHA512.Create(), sha512, progress);
			if (replaces != null && replaces != name) {
				library.Delete(kind, replaces);
			}
		}

		// ---------- pembaruan aplikasi ----------

		public class Release {
			public string Version, Notes, Url, Sha256;
		}

		/// <returns>null kalau tidak ada yang lebih baru</returns>
		public static Release FindUpdate(string feed, Version current) {
			string json;
			try {
				using (WebResponse response = Open(feed))
				using (var reader = new StreamReader(response.GetResponseStream(), Encoding.UTF8)) {
					json = reader.ReadToEnd();
				}
			} catch (WebException) {
				return null; // offline, atau belum ada rilis
			}
			var release = (Dictionary<string, object>) new JavaScriptSerializer().DeserializeObject(json);
			Match tag = Regex.Match((string) release["tag_name"], @"^aplikasi-(\d+\.\d+)$");
			if (!tag.Success || new Version(tag.Groups[1].Value) <= new Version(current.Major, current.Minor)) {
				return null;
			}
			var asset = ((object[]) release["assets"]).Cast<Dictionary<string, object>>().FirstOrDefault(a => (string) a["name"] == "Mineadd.exe");
			object digest = null;
			if (asset == null || !asset.TryGetValue("digest", out digest) || !(digest is string) || !((string) digest).StartsWith("sha256:")) {
				return null; // tanpa hash tidak ada cara memastikan filenya utuh
			}
			return new Release { Version = tag.Groups[1].Value, Notes = release["body"] as string ?? "", Url = (string) asset["browser_download_url"], Sha256 = ((string) digest).Substring(7) };
		}

		/// <summary>Windows membolehkan .exe yang sedang berjalan diganti namanya, tapi tidak ditimpa.</summary>
		public static void Replace(Release release, string exe, Action<long, long> progress) {
			string fresh = exe + ".baru", old = exe + ".lama";
			Download(release.Url, fresh, SHA256.Create(), release.Sha256, progress);
			File.Delete(old);
			File.Move(exe, old);
			try {
				File.Move(fresh, exe);
			} catch (IOException) {
				File.Move(old, exe);
				throw;
			}
		}
	}
}
