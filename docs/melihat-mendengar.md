# Alat "melihat & mendengar" untuk Claude

Didaftarkan di `.mcp.json` (versi dikunci):

| Alat | Versi | Lisensi | Fungsi |
|---|---|---|---|
| [claude-video-vision](https://github.com/jordanrendric/claude-video-vision) | 1.4.0 | MIT | Ambil frame video (file atau link YouTube) + proses audio. Backend `gemini-api` juga menjelaskan suara non-ucapan. |
| [claudio](https://pypi.org/project/claudio/) | 0.2.3 | tidak dicantumkan | Tanya-jawab tentang file audio lewat Gemini (163 baris, hanya memakai google-genai + mcp). |

Keduanya butuh `GEMINI_API_KEY` (gratis dari https://aistudio.google.com/apikey) yang disimpan sebagai
environment variable di cloud environment proyek, plus host `generativelanguage.googleapis.com` di daftar
allowed hosts. Kunci JANGAN ditulis di repo atau chat.

Pertama kali dipakai, pilih backend: panggil tool `video_configure` dengan `backend: "gemini-api"`.
Tanpa kunci, claude-video-vision tetap bisa mengambil frame (backend `local`, transkrip saja kalau Whisper terpasang).

Catatan: file yang dianalisis dikirim ke Google. claude-video-vision meminta Node 24, tapi sudah dicoba
jalan di Node 22 (2026-12-10).
