"""Musik latar Mineadd: lagunya ditulis di lagu.py, lagu_permukaan.py, lagu_dungeon.py, dan lagu_alami.py, dimainkan FluidSynth, lalu diberi gema ruangan dan disamakan kerasnya.
Menulis sounds/music/*.ogg dan baris "music.*" di sounds.json. Kapan tiap lagu diputar diatur client/sound/Backsound.java.
Jalankan: python3 java/models/musik.py [nama lagu ...]
Perlu numpy, ffmpeg, fluidsynth, dan musescore-general-soundfont (lisensi MIT, hasil rekamannya bebas disebarkan)."""
import concurrent.futures, json, pathlib, re, struct, subprocess, sys, tempfile

import numpy as np

OUT = pathlib.Path(__file__).resolve().parent.parent / "src/main/resources/assets/mineadd/sounds/music"
SOUNDS = OUT.parent.parent / "sounds.json"
FONT = "/usr/share/sounds/sf3/MuseScore_General_Full.sf3"
RATE, TICKS = 44100, 480

# nama: (program General MIDI, keras 0-127, kiri 0 - kanan 127, jenis). petik = dibiarkan berdengung, pedal = juga, tapi ditahan sampai akhir birama, tiup = tiap nada membesar lalu mengecil
BAND = {
	"kecapi": (24, 106, 50, "petik"), "harpa": (46, 112, 78, "petik"), "dulcimer": (15, 118, 84, "petik"), "siter": (6, 100, 40, "petik"), "lonceng": (14, 98, 64, "petik"),
	"kaca": (9, 95, 90, "petik"), "pizzicato": (45, 88, 46, "petik"),
	"rekorder": (74, 92, 72, "tiup"), "suling": (73, 92, 58, "tiup"), "biola_desa": (110, 100, 42, "tiup"), "syalmai": (68, 78, 74, "tiup"), "klarinet": (69, 90, 54, "tiup"),
	"fagot": (70, 92, 48, "tiup"), "biola": (40, 96, 44, "tiup"), "selo": (42, 98, 82, "tiup"), "gaita": (109, 84, 70, "tahan"),
	"dawai": (48, 76, 60, "tahan"), "dawai_pelan": (49, 84, 66, "tahan"), "getar": (44, 74, 60, "tahan"), "bas": (43, 100, 70, "tahan"), "paduan": (52, 84, 64, "tahan"),
	"gumam": (53, 98, 60, "tahan"), "orgel": (19, 86, 64, "tahan"), "terompet": (60, 84, 52, "tahan"), "trombon": (57, 80, 78, "tahan"),
	"piano": (0, 104, 60, "pedal"), "elektrik": (4, 90, 72, "pedal"), "selesta": (8, 92, 86, "pedal"), "vibrafon": (11, 94, 48, "pedal"), "gitar": (25, 94, 46, "pedal"),
	"marimba": (12, 98, 42, "petik"), "kabut": (89, 72, 64, "tahan"),
	"timpani": (47, 104, 66, "petik"), "taiko": (116, 110, 62, "petik"), "genderang": (None, 122, 64, "petik"),
}
DRUM = {"o": 41, "t": 45, "k": 36, "x": 54, "s": 82, "r": 37, "c": 49, "T": 81}  # o/t tabor rendah/tinggi, x rebana, s kerincing, c simbal, T segitiga
STEPS = {"c": 0, "d": 2, "e": 4, "f": 5, "g": 7, "a": 9, "b": 11}
CHORDS = {"": (0, 4, 7), "m": (0, 3, 7), "5": (0, 7), "dim": (0, 3, 6), "sus4": (0, 5, 7), "sus2": (0, 2, 7), "7": (0, 4, 7, 10), "m7": (0, 3, 7, 10),
	"M7": (0, 4, 7, 11), "9": (0, 2, 4, 7), "m9": (0, 2, 3, 7)}  # 9 dan m9 tanpa septim


def pitch(name):
	step, sign, octave = re.fullmatch(r"([a-g])([#b]?)(-?\d)", name).groups()
	return 12 * (int(octave) + 1) + STEPS[step] + {"#": 1, "b": -1, "": 0}[sign]


def chord(name):
	"""@return (nada dasar 0-11, jarak nada-nadanya)"""
	root, sign, kind = re.fullmatch(r"([A-G])([#b]?)(.*)", name).groups()
	return (STEPS[root.lower()] + {"#": 1, "b": -1, "": 0}[sign]) % 12, CHORDS[kind]


def voiced(name, low):
	"""Nada akor dari low ke atas, dua oktaf."""
	root, parts = chord(name)
	return [p for p in range(low, low + 25) if (p - root) % 12 in parts]


class Song:
	"""Semua waktu dalam ketukan; tempo = ketukan per menit, bar = ketukan per birama. loop = ujungnya menyambung ke awal."""

	def __init__(self, tempo, bar, loop=False, hall=(2.2, 4200, .22), loud=-21):
		self.bar, self.loop, self.hall, self.loud = bar, loop, hall, loud
		self.tempos, self.notes, self.bars, self.warnings = [(0, tempo)], [], 0, []
		self.rng = np.random.default_rng(11)
		self.harmony, self.key = {}, 0

	def open(self, at, bars):
		"""Sisipkan birama kosong: semua yang mulai di birama at atau sesudahnya bergeser."""
		beat = at * self.bar - .5
		self.notes = [(w, t + bars * self.bar if t >= beat else t, *rest) for w, t, *rest in self.notes]
		self.tempos = [(t + bars * self.bar if t >= beat and t else t, tempo) for t, tempo in self.tempos]
		self.harmony = {n + bars if n >= at else n: name for n, name in self.harmony.items()}
		self.bars += bars

	def end(self, bars):
		self.bars = max(self.bars, bars)

	def slow(self, at, tempo):
		self.tempos.append((at * self.bar, tempo))

	def note(self, who, start, length, p, loud, wobble=.012):
		if BAND[who][0] not in (None, 47, 116):  # gendang dan timpani tidak ikut berpindah nada dasar
			p += self.key
		self.notes.append((who, max(0, start + self.rng.normal() * wobble * (start > 0)), length, p, int(np.clip(loud + self.rng.normal() * 4, 8, 127))))

	def tune(self, who, at, text, loud=84, up=0):
		"""Melodi: 'd5:2 e5 r:1 | ...'. Panjang yang tidak ditulis sama dengan sebelumnya. ~ di depan nada = hiasan nada atasnya. Tiap birama harus pas."""
		for t, length, p, grace in read(text, self.bar):
			start, accent = at * self.bar + t, 8 if t % self.bar == 0 else 3 if t % self.bar * 2 == self.bar else 0
			if grace:
				self.note(who, start, .12, p + up + 2, loud - 14)
				self.note(who, start + .12, length - .12, p + up, loud + accent)
			else:
				self.note(who, start, length, p + up, loud + accent)
		self.end(at + text.count("|") + 1)

	def play(self, at, chords, *parts):
		"""Iringan: satu akor per birama ('Dm C . Am', titik = sama dengan sebelumnya). parts: fungsi dari pluck, pad, bass."""
		names, last = [], None
		for name in chords.split():
			last = last if name == "." else name
			names.append(last)
		for n, name in enumerate(names):
			self.harmony[at + n] = (name, self.key)
			for part in parts:
				part(self, (at + n) * self.bar, name, n)
		self.end(at + len(names))

	def drum(self, at, bars, pattern, loud=80, who="genderang"):
		"""Satu huruf per langkah, dibagi rata sepanjang birama: '.' diam, huruf besar O K X = lebih keras. Beberapa birama dipisah '|'."""
		lines = pattern.split("|")
		for n in range(bars):
			line = lines[n % len(lines)].replace(" ", "")
			for i, c in enumerate(line):
				if c != ".":
					self.note(who, (at + n + i / len(line)) * self.bar, self.bar / len(line), DRUM.get(c, DRUM.get(c.lower())), loud + 10 + (16 if c.isupper() and c != "T" else 0), .006)
		self.end(at + bars)

	def seconds(self, beat):
		total, marks = 0, sorted(self.tempos) + [(float("inf"), 1)]
		for (start, tempo), (stop, _) in zip(marks, marks[1:]):
			total += max(0, min(beat, stop) - start) * 60 / tempo
		return total


def pluck(who, low, order, step, loud=70, ring=2.5):
	"""Petikan berurutan: order = nomor nada akor dari bawah, None = diam, tuple = dipetik bersama."""
	def part(song, start, name, n):
		notes = voiced(name, low)
		for i, which in enumerate(order):
			for k, w in enumerate(which if isinstance(which, tuple) else (which,)):
				if w is not None:
					song.note(who, start + i * step + k * .025, step * ring, notes[min(w, len(notes) - 1)], loud + (10 if i == 0 else 0) - 3 * k)
	return part


def pad(who, low, loud=60, size=3):
	"""Akor panjang; nada yang paling dekat dengan akor sebelumnya dipilih supaya tidak meloncat."""
	before = []

	def part(song, start, name, n):
		notes = voiced(name, low)
		options = [notes[i:i + size] for i in range(len(notes) - size + 1)]
		best = min(options, key=lambda o: sum(abs(a - b) for a, b in zip(o, before)) if before else o[0])
		before[:] = best
		for p in best:
			song.note(who, start, song.bar * 1.02, p, loud, .02)
	return part


def bass(who, low, hits=((0, None),), loud=78, fifth=()):
	"""hits: (mulai, panjang; None = sampai akhir birama). fifth = nomor pukulan yang memakai kuin."""
	def part(song, start, name, n):
		root = low + (chord(name)[0] - low) % 12
		for i, (t, length) in enumerate(hits):
			song.note(who, start + t, length or song.bar - t, root + (7 if i in fifth else 0), loud)
	return part


def read(text, bar):
	"""Melodi jadi daftar (mulai, panjang, nada, hiasan). Tiap birama harus pas."""
	out, length = [], 1
	for n, line in enumerate(text.split("|") if text else ()):
		t = n * bar
		for token in line.split():
			name, _, given = token.partition(":")
			length = float(given) if given else length
			if name != "r":
				out.append((t, length, pitch(name.lstrip("~")), name[0] == "~"))
			t += length
		if abs(t - (n + 1) * bar) > 1e-6:
			raise ValueError(f"birama {n}: {t - n * bar} ketukan, seharusnya {bar}: {line}")
	return out


def divide(notes, scale):
	"""Hiasan cara lama ('division'): paruh kedua nada panjang melangkah ke nada berikutnya."""
	out = []
	for i, (t, length, p, _) in enumerate(notes):
		ahead = notes[i + 1][2] if i + 1 < len(notes) else p
		if length < 1 or length > 3 or abs(ahead - p) > 9:
			out.append((t, length, p, False))
			continue
		way = 1 if ahead > p else -1
		step = next(q for q in range(p + way, p + way * 13, way) if q % 12 in scale)
		if step == ahead:  # sudah bertetangga: lewat sisi seberangnya
			step = next(q for q in range(p - way, p - way * 13, -way) if q % 12 in scale)
		parts = ((0, .5, p), (.5, .25, step), (.75, .25, p)) if length >= 2 else ((0, .5, p), (.5, .5, step))
		out += [(t + length * a, length * b, q, False) for a, b, q in parts]
	return out


def under(notes, chords, bar, gap=3):
	"""Suara kedua: nada akor terdekat di bawah melodi."""
	out = []
	for t, length, p, _ in notes:
		root, parts = chord(chords[int(t // bar)])
		out.append((t, length, next(q for q in range(p - gap, p - gap - 13, -1) if (q - root) % 12 in parts), False))
	return out


def perform(s, at, themes, beds, drums, form):
	"""Susun lagu dari tema. themes: huruf -> (akor, melodi). melodi "" = iringan saja. beds: nama -> fungsi yang membuat iringannya. drums: nama -> (pola, keras, alat).
	Tiap baris form: 'A rekorder,biola- bed=penuh drum=jalan alto=klarinet div key=5 loud=80'. '-' tanpa melodi; + atau - di belakang alat = satu oktaf
	naik atau turun; div = melodi dihias; alto = suara kedua di bawah melodi. @return birama sesudahnya"""
	for line in form:
		letter, leads, *flags = line.split()
		flags = dict(f.partition("=")[::2] for f in flags)
		chords, tune = themes[letter]
		names, notes = [], read(tune, s.bar)
		if tune and tune.count("|") + 1 != len(chords.split()):
			raise ValueError(f"tema {letter}: jumlah birama melodi dan akor berbeda")
		for name in chords.split():
			names.append(names[-1] if name == "." else name)
		scale = {p % 12 for _, _, p, _ in notes} | {(chord(n)[0] + k) % 12 for n in names for k in chord(n)[1]}
		s.key, loud = int(flags.get("key", 0)), int(flags.get("loud", 80))
		s.play(at, chords, *beds[flags["bed"]]())
		if "div" in flags:
			notes = divide(notes, scale)
		lines = [] if leads == "-" else [(lead, notes, loud - 8 * i) for i, lead in enumerate(leads.split(","))]
		if "alto" in flags:
			lines.append((flags["alto"], under(read(tune, s.bar), names, s.bar), loud - 14))
		for who, part, volume in lines:
			up = {"+": 12, "-": -12}.get(who[-1], 0)
			for t, length, p, _ in part:
				s.note(who.rstrip("+-"), at * s.bar + t, length, p + up, volume + (8 if t % s.bar == 0 else 0))
		if "drum" in flags:
			pattern, volume, who = drums[flags["drum"]]
			s.drum(at, len(names), pattern, volume, who)
			if "c" in flags:
				s.drum(at, 1, "c" + "." * (len(pattern.split("|")[0].replace(" ", "")) - 1), 66)
		at += len(names)
	s.key = 0
	return at


def compose(tempo, bar, themes, beds, drums, form, end=None, **options):
	"""Lagu utuh dari tema. end = (akor, alat petik, nada terendah): melambat lalu ditutup satu akor. Tanpa end = menyambung ke awal."""
	s = Song(tempo, bar, loop=end is None, **options)
	at = perform(s, 0, themes, beds, drums, form)
	if end:
		s.slow(at - 2, tempo * .88)
		s.slow(at - 1, tempo * .74)
		s.play(at, end[0], pluck(end[1], end[2], ((0, 1, 2, 3),), 1, 62, bar))
	return s


def grow(s, at, themes, beds, drums, form):
	"""Sisipkan bagian baru di birama at lagu yang sudah jadi."""
	bars = sum(len(themes[line.split()[0]][0].split()) for line in form)
	s.open(at, bars)
	perform(s, at, themes, beds, drums, form)
	return s


def var(n):
	out = [n & 127]
	while n := n >> 7:
		out.insert(0, n & 127 | 128)
	return bytes(out)


def midi(song):
	def track(events):
		data, last = b"", 0
		for t, _, e in sorted(events, key=lambda e: e[:2]):
			data += var(t - last) + e
			last = t
		return b"MTrk" + struct.pack(">I", len(data) + 4) + data + b"\0\xff\x2f\0"

	tracks = [track([(int(t * TICKS), 0, b"\xff\x51\x03" + struct.pack(">I", int(6e7 / tempo))[1:]) for t, tempo in song.tempos])]
	channels = [c for c in range(16) if c != 9]
	for who in dict.fromkeys(n[0] for n in song.notes):
		program, volume, pan, kind = BAND[who]
		c = 9 if program is None else channels.pop(0)
		events = [(0, 0, bytes((0xB0 | c, 7, volume))), (0, 0, bytes((0xB0 | c, 10, pan)))]
		if program is not None:
			events.append((0, 0, bytes((0xC0 | c, program))))
		notes = sorted((n for n in song.notes if n[0] == who), key=lambda n: n[1])
		ends = {}
		for _, start, length, p, loud in notes:
			if kind == "pedal":
				length = max(length, (int((start + .1) // song.bar) + 1) * song.bar - start)
			a, b = round(start * TICKS), round((start + length * (.97 if kind == "tiup" else 1)) * TICKS)
			ends.setdefault(p, []).append((a, b, loud))
			if kind == "tiup":
				for i in range(7):  # napas: masuk halus, penuh di tengah, melemah di ujung
					x = i / 6
					events.append((int(a + (b - a) * x * .95), 1, bytes((0xB0 | c, 11, int(127 * (.74 + .26 * np.sin(np.pi * min(1, x * .8 + .15))))))))
		for p, list_ in ends.items():
			for i, (a, b, loud) in enumerate(list_):
				if i + 1 < len(list_):
					b = min(b, list_[i + 1][0] - 2)  # nada sama yang diulang harus lepas dulu
				if b > a:
					events += [(a, 3, bytes((0x90 | c, p, loud))), (b, 2, bytes((0x80 | c, p, 0)))]
		tracks.append(track(events))
	return b"MThd" + struct.pack(">IHHH", 6, 1, len(tracks), TICKS) + b"".join(tracks)


def room(dry, seconds, cut, wet):
	"""Gema: desis yang meluruh, kiri dan kanan berbeda, nada tinggi hilang lebih dulu."""
	rng, n = np.random.default_rng(3), int(RATE * seconds * 1.3)
	t = np.arange(n) / RATE
	f = np.fft.rfftfreq(n, 1 / RATE)
	size = 1 << int(np.ceil(np.log2(len(dry) + n)))
	out = np.empty((len(dry) + n, 2), np.float32)
	for side in range(2):
		tail = np.fft.irfft(np.fft.rfft(rng.normal(size=n)) / (1 + (f / cut) ** 2) / (1 + (120 / np.maximum(f, 1)) ** 4), n)
		tail *= np.exp(-6.9 * t / seconds) * np.minimum(1, t / .018)
		tail /= np.sqrt((tail ** 2).sum())
		out[:, side] = np.fft.irfft(np.fft.rfft(dry[:, side], size) * np.fft.rfft(tail, size), size)[:len(out)] * wet
	out[:len(dry)] += dry
	return out


def loudness(path):
	text = subprocess.run(["ffmpeg", "-hide_banner", "-nostats", "-i", path, "-af", "ebur128", "-f", "null", "-"], capture_output=True, text=True).stderr
	return float(re.findall(r"I:\s+(-?[\d.]+) LUFS", text)[-1])


def write(path, sound, *options):
	subprocess.run(["ffmpeg", "-loglevel", "error", "-y", "-f", "f32le", "-ar", str(RATE), "-ac", "2", "-i", "-", *options, str(path)], input=sound.astype("<f4").tobytes(), check=True)


def render(name, song):
	with tempfile.TemporaryDirectory() as tmp:
		tmp = pathlib.Path(tmp)
		(tmp / "a.mid").write_bytes(midi(song))
		subprocess.run(["fluidsynth", "-ni", "-q", "-R", "0", "-C", "0", "-g", "0.5", "-r", str(RATE), "-O", "float", "-T", "raw", "-F", tmp / "a.raw", FONT, tmp / "a.mid"], check=True, capture_output=True)
		dry = np.fromfile(tmp / "a.raw", "<f4").reshape(-1, 2)
		wet = room(dry, *song.hall)
		length = int(song.seconds(song.bars * song.bar) * RATE)
		if song.loop:  # ekor sesudah birama terakhir ditumpuk ke awal, jadi sambungannya tidak terdengar
			tail = wet[length:length * 2]
			wet = wet[:length].copy()
			wet[:len(tail)] += tail
		else:
			length = min(len(wet), length + int(3.5 * RATE))
			wet = wet[:length].copy()
			fade = int(2.5 * RATE)
			wet[-fade:] *= np.linspace(1, 0, fade)[:, None] ** 2
		write(tmp / "b.wav", wet, "-c:a", "pcm_f32le")
		wet *= 10 ** ((song.loud - loudness(tmp / "b.wav")) / 20)
		peak = np.abs(wet).max()
		if peak > .8:  # hanya puncaknya yang dilunakkan
			over = np.abs(wet) > .6
			wet[over] = np.sign(wet[over]) * (.6 + .3 * np.tanh((np.abs(wet[over]) - .6) / .3))
		OUT.mkdir(parents=True, exist_ok=True)
		write(OUT / f"{name}.ogg", wet, "-c:a", "libvorbis", "-q:a", "0", "-map_metadata", "-1", "-fflags", "+bitexact", "-flags:a", "+bitexact")
	return length / RATE, float(peak)


def clashes(song):
	"""Nada melodi panjang di ketukan kuat yang tidak ada di akornya: hampir selalu salah tulis."""
	bad = []
	for who, start, length, p, _ in song.notes:
		bar = int((start + .1) // song.bar)
		if BAND[who][3] in ("tiup", "pedal") and bar in song.harmony and length >= song.bar / 3 and abs(start - bar * song.bar) < .15:
			root, parts = chord(song.harmony[bar][0])
			if (p - song.harmony[bar][1] - root) % 12 not in parts:
				bad.append(f"{who} birama {bar} nada {p} di atas {song.harmony[bar][0]}")
	return bad


if __name__ == "__main__":
	sys.path.insert(0, str(pathlib.Path(__file__).parent))
	import lagu, lagu_alami, lagu_dungeon, lagu_permukaan

	every = lagu.SONGS | lagu_permukaan.SONGS | lagu_dungeon.SONGS | lagu_alami.SONGS
	picked = [a for a in sys.argv[1:] if a in every] or list(every)
	songs = {name: every[name]() for name in picked}
	with concurrent.futures.ThreadPoolExecutor(4) as pool:
		for name, (length, peak) in zip(songs, pool.map(lambda n: render(n, songs[n]), songs)):
			size = (OUT / f"{name}.ogg").stat().st_size
			print(f"{name:13} {length:5.1f} detik {size / 1024:5.0f} KB  puncak {peak:.2f}  {'; '.join(clashes(songs[name]))}")
	defs = {k: v for k, v in json.loads(SOUNDS.read_text()).items() if not k.startswith("music.")}
	defs |= {f"music.{name}": {"sounds": [{"name": f"mineadd:music/{name}", "stream": True}]} for name in every}
	SOUNDS.write_text(json.dumps(defs, indent="\t") + "\n")
	print(f"semua: {sum(p.stat().st_size for p in OUT.glob('*.ogg')) / 1e6:.1f} MB")
