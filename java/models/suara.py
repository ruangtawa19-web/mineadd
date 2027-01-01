"""Suara Mineadd: rekaman asli berlisensi CC0 (suara-bahan/, daftar asalnya di SUMBER.md) dilapis dengan suara hitungan.
Resepnya sama untuk semua benturan: jentik tajam di milidetik pertama, retakan khas elemen, pukulan rendah yang pendek, serpihan, lalu gema ruangan.
Menulis sounds/*.ogg dan sounds.json. Namanya didaftarkan di registry/ModSounds. Entri dan berkas milik skrip lain (musik) tidak disentuh.

Jalankan: python3 java/models/suara.py [nama ...]   (perlu numpy dan ffmpeg; tanpa nama = semua)
Menambah suara: tulis resep di ONCE atau tabel elemen, daftarkan di ModSounds, tambah subtitle di dua berkas lang.
Claude tidak bisa mendengar: angka yang dicetak (puncak, nada tinggi, keras) hanya memastikan suaranya tajam dan setara suara bawaan Minecraft."""
import functools, json, pathlib, subprocess, sys, zlib

import numpy as np

HERE = pathlib.Path(__file__).resolve().parent
ASSETS = HERE.parent / "src/main/resources/assets/mineadd"
RATE = 44100
rng = np.random.default_rng(7)


# --- Bahan ---
def time(length):
	return np.arange(int(RATE * length)) / RATE


def decay(t, speed, attack=.001):
	return np.minimum(1, t / attack) * np.exp(-t * speed)


def band(wave, low=0, high=0):
	"""Hanya nada antara low dan high (Hz); 0 = tidak dibatasi."""
	spectrum, f = np.fft.rfft(wave), np.maximum(np.fft.rfftfreq(len(wave), 1 / RATE), 1)
	if low:
		spectrum = spectrum / (1 + (low / f) ** 6)
	if high:
		spectrum = spectrum / (1 + (f / high) ** 6)
	return np.fft.irfft(spectrum, len(wave))


def noise(length, low, high, speed, attack=.001):
	out = band(rng.normal(size=int(RATE * length)), low, high)
	return out / np.abs(out).max() * decay(time(length), speed, attack)


def sweep(length, start, end, speed, bend=12, attack=.001):
	"""Nada yang turun atau naik; dari sini pukulannya terasa berat."""
	t = time(length)
	return np.sin(2 * np.pi * np.cumsum(end + (start - end) * np.exp(-t * bend)) / RATE) * decay(t, speed, attack)


def bell(length, base, partials, speed):
	"""Benda keras yang bergetar: nada tinggi mati lebih dulu."""
	t, out = time(length), 0
	for n, (ratio, loud) in enumerate(partials):
		out = out + loud * np.sin(2 * np.pi * base * ratio * t + n) * np.exp(-t * speed * (1 + n * .45))
	return out * np.minimum(1, t / .0008)


@functools.cache
def tape(name):
	raw = subprocess.run(["ffmpeg", "-v", "error", "-i", str(HERE / f"suara-bahan/{name}.ogg"), "-f", "f32le", "-ac", "1", "-ar", str(RATE), "-"], capture_output=True, check=True).stdout
	return np.frombuffer(raw, "<f4").astype(float)


def rec(name, rate=1.0, low=0, high=0, speed=0, length=9, start=0.0, snap=True):
	"""Potongan rekaman. rate 2 = dua kali lebih cepat dan tinggi, speed = secepat apa dimatikan, snap = mulai tepat di hentakannya."""
	wave = tape(name)[int(start * RATE):]
	wave = np.interp(np.arange(0, len(wave) - 1, rate), np.arange(len(wave)), wave)
	if low or high:
		wave = band(wave, low, high)
	if snap:
		wave = wave[max(0, int(np.argmax(np.abs(wave) > np.abs(wave).max() * .25)) - 30):]
	wave = wave[:int(length * RATE)].copy()
	wave[:30] *= np.linspace(0, 1, len(wave[:30]))
	wave *= np.exp(-np.arange(len(wave)) / RATE * speed)
	fade = min(len(wave) // 3, int(.05 * RATE))
	wave[len(wave) - fade:] *= np.linspace(1, 0, fade)
	return wave / np.abs(wave).max()


def back(wave):
	return wave[::-1]


def swell(wave, power=2.0):
	"""Makin keras sampai ujung."""
	return wave * np.linspace(0, 1, len(wave)) ** power


def whoosh(length, start, end, wide=1.6, peak=.8):
	"""Benda besar yang lewat: desis yang bergeser dari start ke end (Hz), makin keras sampai peak (0..1)."""
	t, wave, out = time(length), rng.normal(size=int(RATE * length)), 0
	for i in range(14):
		f, middle = start * (end / start) ** (i / 13), i / 13 * length
		out = out + band(wave, f / wide, f * wide) * np.exp(-((t - middle) / (length / 14 * 1.1)) ** 2)
	return out / np.abs(out).max() * np.minimum(1, (t / (length * peak)) ** 1.3 + .12) * np.minimum(1, (length - t) / (length * (1 - peak)))


def roar(length, rate):
	"""Gemuruh api yang membesar."""
	return swell(rec("api_obor", rate, 60, length=length, snap=False), 1.1)


def put(out, part, at=0.0, loud=1.0):
	i = int(at * RATE)
	part = part[:max(0, len(out) - i)]
	out[i:i + len(part)] += part * loud


def grains(length, count, make, late=1.0):
	"""Banyak serpihan kecil, makin jarang ke belakang."""
	out = np.zeros(int(RATE * length))
	for at in np.sort(rng.random(count) ** late) * length * .85:
		put(out, make(), at, rng.uniform(.3, 1) * (1 - at / length))
	return out


def snap(high=1.0):
	"""Jentik di milidetik pertama. Tanpa ini suaranya tumpul, sekeras apa pun badannya."""
	out = np.zeros(int(RATE * .03))
	put(out, noise(.004, 4500, 17000, 700, .0001), 0, 1)
	put(out, noise(.012, 2200, 9000, 330, .0002), .0004, .8)
	put(out, rec("jentik", 1.2 * high, 1500, 0, 150, .03), .0008, .8)
	return out


def thump(start, end, length=.2, speed=20):
	"""Pukulan rendah. Nada kedua di atasnya supaya tetap terdengar di pengeras suara laptop yang tidak punya bas."""
	return sweep(length, start, end, speed, 30) + .45 * sweep(length, start * 2.1, end * 2.2, speed * 1.7, 34)


def room(wave, size, wet):
	"""Pantulan ruangan batu, karena Minecraft tidak punya gema sendiri."""
	t = time(size)
	tail = np.random.default_rng(3).normal(size=len(t)) * np.exp(-t * 5.5 / size) * np.minimum(1, t / .012)
	for at, loud in ((.011, 5), (.019, 4), (.031, 3), (.043, 2.4)):
		tail[int(at * RATE)] += loud * 4
	tail = band(tail, 350, 7500)
	n = len(wave) + len(tail)
	echo = np.fft.irfft(np.fft.rfft(wave, n) * np.fft.rfft(tail, n), n)[:len(wave)]
	return wave + echo / np.abs(echo).max() * np.abs(wave).max() * wet


def mix(length, *parts, wet=.12, size=.35, drive=1.8, bright=.5, dull=0):
	"""parts: (suara, mulai, keras). bright menguatkan nada di atas 3 kHz, dull membuang nada di atasnya, drive memadatkan."""
	out = np.zeros(int(RATE * length))
	for part, at, loud in parts:
		put(out, part, at, loud)
	out = band(room(out, size, wet), 32, dull)
	spectrum, f = np.fft.rfft(out), np.maximum(np.fft.rfftfreq(len(out), 1 / RATE), 1)
	out = np.fft.irfft(spectrum * (1 + bright / (1 + (3000 / f) ** 4)), len(out))
	out = np.tanh(out / np.abs(out).max() * drive)
	fade = int(RATE * min(.08, length / 4))
	out[-fade:] *= np.linspace(1, 0, fade) ** 2
	return out / np.abs(out).max() * .94


GLASS = [(1, 1), (2.76, .7), (5.4, .45), (8.93, .3)]
CHIME = [(1, 1), (2, .5), (3.01, .3), (4.2, .18)]
WOOD = [(1, 1), (2.6, .5), (4.4, .25)]


# --- Kena: pendek dan paling tajam, karena paling sering terdengar. v = tinggi nada versi itu, n = nomornya ---
def pick(n, *names):
	return names[n % len(names)]


def hit_arcane(v, n):
	return mix(.5, (snap(), 0, 1), (rec(pick(n, "kaca2", "kaca", "kaca3"), 1.15 * v, 1500, 0, 16), .002, .75), (rec("es_pecah", 1.3 * v, 700, 0, 30), .001, .7),
		(thump(230 * v, 75, .16, 26), .001, .9), (bell(.4, 1480 * v, GLASS, 13), .004, .3), (bell(.3, 2220 * v, GLASS, 17), .05, .16), wet=.16)


def hit_fire(v, n):
	return mix(.55, (snap(), 0, 1), (rec("api_bola", 1.5 * v, 120, 0, 9, start=.12), 0, .9), (rec("api_letup", v, 600), .003, .8), (thump(170 * v, 55, .2, 19), .001, .9),
		(noise(.2, 500, 6000, 17), .002, .5), (grains(.45, 9, lambda: rec("api_letup", rng.uniform(.9, 1.9), 900, 0, 60, .05), 1.4), .05, .5))


def hit_soul(v, n):
	return mix(.6, (snap(), 0, .8), (rec("tulang", 1.05 * v, 300, 0, 9), 0, .9), (thump(190 * v, 60, .2, 18), .001, .8), (rec("mangkuk", 2.2 * v, 200, 5000, 6, .5), .004, .4),
		(swell(rec("angin_seram", 2.4 * v, 300, 0, 0, .25)) * .9, .03, .35), wet=.25, size=.5)


def hit_wind(v, n):
	return mix(.38, (rec(pick(n, "desir_pisau", "desir_pisau2", "desir_tajam"), 1.35 * v, 900, 0, 12), 0, .85), (snap(1.2), .006, .8), (rec("kain", 1.4 * v, 150, 0, 14), .004, .7),
		(rec("kepak", 1.6 * v, 90, 0, 16), .004, .5), wet=.08)


def hit_steel(v, n):
	return mix(.55, (snap(), 0, 1), (rec(pick(n, "pedang_adu", "pedang_adu2", "pedang_adu3"), v, 700, 0, 9), 0, .9), (rec("landasan", 1.2 * v, 500, 0, 16), .001, .5),
		(thump(210 * v, 80, .13, 30), .001, .8), wet=.14)


def hit_holy(v, n):
	return mix(.8, (snap(), 0, .9), (rec("lonceng_angin", 1.5 * v, 300, 0, 6, .7), .003, .55), (bell(.7, 1046.5 * v, CHIME, 7), .002, .4), (bell(.6, 1568 * v, CHIME, 8), .04, .3),
		(rec("lonceng_naik", 1.3 * v, 3000, 0, 7, .5), .02, .22), (thump(200 * v, 80, .16, 24), .001, .75), wet=.22, size=.55)


def hit_storm(v, n):
	return mix(.6, (snap(1.2), 0, 1), (rec("percik_las", 1.1 * v, 700, 0, 9, .4), 0, .9), (rec("petir_tepuk", 1.8 * v, 150, 0, 11, .5), .002, .8), (sweep(.09, 3200 * v, 180, 34, 45), 0, .45),
		(thump(160 * v, 48, .22, 17), .002, .8), (grains(.45, 12, lambda: rec("percik_gas", rng.uniform(.9, 1.5), 2500, 0, 130, .02), 1.5), .06, .5), wet=.16)


def hit_frost(v, n):
	return mix(.55, (snap(1.1), 0, 1), (rec(pick(n, "es_retak", "es_pecah", "es_hantam"), 1.1 * v, 500, 0, 13), 0, 1), (rec(pick(n, "kaca", "kaca4", "kaca2"), 1.3 * v, 2500, 0, 12), .012, .6),
		(thump(240 * v, 90, .12, 32), .001, .75), (grains(.45, 9, lambda: rec("es_krak", rng.uniform(1.2, 2.2), 2000, 0, 90, .04), 1.3), .05, .5), wet=.14)


def hit_shadow(v, n):
	return mix(.6, (swell(back(rec("sobek", 1.6 * v, 200, 0, 30, .035)), 3), 0, .5), (snap(.8), .034, .9), (rec("sobek", 1.2 * v, 250, 0, 15, .35), .035, .7), (thump(150 * v, 38, .32, 11), .035, 1.1),
		(rec("hantam", .8 * v, 0, 900, 12), .035, .7), (rec("angin_seram", .8 * v, 100, 2500, 5, .5), .045, .35), wet=.24, size=.6, bright=.9)


def hit_spirit(v, n):
	return mix(.45, (snap(), 0, .9), (rec(pick(n, "ranting", "kayu_retak", "kayu_retak3"), 1.1 * v, 250, 0, 15), 0, .95), (bell(.2, 392 * v, WOOD, 26), .001, .6), (bell(.2, 588 * v, WOOD, 28), .045, .4),
		(rec("daun", 1.3 * v, 1500, 0, 9, .35), .015, .5), (thump(210 * v, 85, .13, 30), .001, .6))


def hit_rage(v, n):
	return mix(.5, (snap(), 0, 1), (rec("tinju", 1.1 * v, 60, 0, 10), 0, .95), (rec(pick(n, "kayu_retak2", "tulang", "kayu_sobek"), .95 * v, 350, 0, 15), .002, .7), (thump(180 * v, 45, .26, 14), .001, 1.1),
		(noise(.1, 400, 5000, 38), .001, .6), drive=2.6)


def hit_stone(v, n):
	return mix(.6, (snap(.9), 0, 1), (rec(pick(n, "batu_jatuh", "tembok", "batu_jatuh2"), .95 * v, 200, 0, 11), 0, 1), (rec("debuk", 1.1 * v, 50, 0, 12), .001, .9), (thump(170 * v, 52, .2, 20), .001, .8),
		(grains(.5, 10, lambda: rec(pick(rng.integers(3), "batu_jatuh2", "batu_jatuh", "tembok"), rng.uniform(1, 1.9), 600, 0, 70, .06), 1.3), .05, .55))


def bubble(base, length=.07):
	"""Gelembung pecah: nada pendek yang naik, sama seperti tetes air sungguhan."""
	t = time(length)
	return np.sin(2 * np.pi * np.cumsum(base * (1 + 2.2 * t / length)) / RATE) * decay(t, 38, .002)


def splash(length, speed):
	"""Cipratan: desis basah yang bergelombang, tanpa rekaman."""
	t = time(length)
	return noise(length, 900, 9000, speed, .004) * (.7 + .3 * np.sin(2 * np.pi * 19 * t + np.sin(2 * np.pi * 5 * t)))


def hit_water(v, n):
	return mix(.6, (snap(1.1), 0, 1.1), (splash(.4, 11), .001, 1.6), (sweep(.14, 620 * v, 150, 20, 26), .001, .4), (thump(150 * v, 52, .22, 16), .001, .6),
		(grains(.5, 14, lambda: bubble(rng.uniform(420, 1500) * v), 1.3), .03, .6), (rec("desir_bambu", 1.4 * v, 700, 0, 10), 0, .3), wet=.18)


# --- Ledakan elemen: untuk benturan besar. Badannya sama, permukaannya khas ---
def blast(v, length, *parts, **how):
	return mix(length, (snap(.9), 0, 1), (rec("ledak_padat", v, 40, 0, 3.2), .001, .9), (rec("ledak_sub", .9 * v, 0, 400, 5), .002, .7), (thump(150 * v, 34, .5, 7), .001, .9), *parts,
		**{"wet": .2, "size": .8, "drive": 2.4, "bright": .9, **how})


BLASTS = {
	"arcane": lambda v: blast(v, 1.3, (rec("kaca4", .9 * v, 900, 0, 6), .004, .9), (rec("kaca", .75 * v, 900, 0, 6), .05, .6), (bell(.9, 740 * v, GLASS, 5), .01, .3), (rec("lonceng_naik", 1.1 * v, 2500, 0, 4, 1), .08, .25)),
	"fire": lambda v: blast(v, 1.5, (rec("api_bola", .85 * v, 60, 0, 2.4, start=.1), .002, 1), (rec("api_korek", .8 * v, 800, 0, 5), .02, .5), (grains(1.2, 26, lambda: rec("api_letup", rng.uniform(.7, 1.6), 700, 0, 45, .07), 1.4), .12, .5)),
	"soul": lambda v: blast(v, 1.5, (rec("tulang2", .85 * v, 250, 0, 4), .003, .8), (rec("gong", 1.4 * v, 150, 6000, 2.5, 1.3), .005, .5), (rec("angin_seram", 1.5 * v, 200, 0, 2, 1.2), .1, .4), wet=.32, size=1),
	"wind": lambda v: blast(v, 1.0, (rec("desir_tajam", .8 * v, 300, 0, 5), 0, .9), (rec("desir_rendah", v, 80, 0, 4), .02, .8), (rec("kain", .8 * v, 100, 0, 7), .004, .8), (rec("desir_pisau", .8 * v, 800, 0, 5), .1, .5)),
	"steel": lambda v: blast(v, 1.3, (rec("landasan2", .8 * v, 300, 0, 4), 0, .9), (rec("palu_logam", .85 * v, 200, 0, 5), .003, .7), (rec("pedang_adu2", .8 * v, 700, 0, 5), .03, .5)),
	"holy": lambda v: blast(v, 1.6, (rec("lonceng_angin", v, 200, 0, 2.5), .004, .6), (bell(1.4, 523.3 * v, CHIME, 3), .004, .4), (bell(1.3, 784 * v, CHIME, 3.4), .05, .35), (bell(1.2, 1046.5 * v, CHIME, 4), .1, .3), (rec("lonceng_naik", 1.1 * v, 2500, 0, 2.5, 1.4), .06, .35), wet=.3, size=1),
	"storm": lambda v: blast(v, 1.6, (rec("petir_langsung", 1.05 * v, 80, 0, 2), 0, 1), (rec("petir_dekat", 1.2 * v, 200, 0, 3), .004, .9), (rec("percik_las", 1.1 * v, 900, 0, 6, .6), 0, .8), (sweep(.12, 3800 * v, 140, 24, 40), 0, .4), bright=1.4),
	"frost": lambda v: blast(v, 1.4, (rec("es_hantam", .85 * v, 300, 0, 5), 0, 1), (rec("kaca3", .8 * v, 1200, 0, 4), .01, .8), (rec("es_baki", v, 700, 0, 6), .05, .6), (grains(1.1, 20, lambda: rec("es_krak", rng.uniform(.9, 2), 1500, 0, 70, .05), 1.3), .1, .5)),
	"shadow": lambda v: blast(v, 1.5, (rec("sobek", .75 * v, 150, 0, 5), 0, .9), (rec("ledak_besar", .8 * v, 30, 1500, 2.5), .002, .9), (rec("gong", .7 * v, 60, 2500, 2, 1.4), .01, .5), (rec("tulang2", .7 * v, 600, 0, 7), .02, .4), wet=.34, size=1.1, bright=1.2),
	"spirit": lambda v: blast(v, 1.2, (rec("kayu_sobek", .85 * v, 200, 0, 7), 0, 1), (rec("kayu_retak2", .75 * v, 200, 0, 6), .03, .8), (rec("daun", .95 * v, 1000, 0, 3.5), .03, .6), (bell(.5, 294 * v, WOOD, 11), .002, .4)),
	"rage": lambda v: blast(v, 1.3, (rec("hantam", 1.05 * v, 40, 0, 6), 0, 1), (rec("tinju", .85 * v, 60, 0, 7), .001, .9), (rec("kayu_retak2", .7 * v, 250, 0, 6), .01, .7), (rec("puing", 1.1 * v, 300, 0, 4), .04, .5), drive=3),
	"stone": lambda v: blast(v, 1.5, (rec("tembok", .7 * v, 150, 0, 6), 0, .9), (rec("batu_jatuh", .75 * v, 100, 0, 5), .003, 1), (rec("puing", v, 200, 0, 2.6), .02, .8), (rec("batu_ember", .9 * v, 300, 0, 3), .09, .6)),
	"water": lambda v: blast(v, 1.5, (splash(1.2, 3.4), .002, 1), (rec("desir_berat", .8 * v, 80, 0, 4), 0, .8), (sweep(.3, 480 * v, 70, 9, 14), .002, .6), (grains(1.3, 40, lambda: bubble(rng.uniform(300, 1300) * v, .09), 1.4), .1, .55), wet=.28, size=.9),
}

# --- Merapal: mengembang cepat lalu menjentik lepas. Bunyi pemainnya sendiri, jadi tidak seberat benturan ---
def cast(v, body, ring=None, length=.55, **how):
	"""body: suara khas elemennya, dibalik sampai titik lepas lalu diputar maju. Ancang-ancangnya hanya 70 ms supaya tombol tidak terasa telat."""
	rise = swell(back(body[:int(.07 * RATE)]), 2.2)
	return mix(length, (rise, 0, .5), (snap(1.1), .07, .9), (body, .07, .9), (rec("desir_tinggi", 1.8 * v, 300, 0, 10), 0, .4), (thump(260 * v, 110, .12, 30), .07, .6),
		*([(ring, .074, .4)] if ring is not None else []), **{"drive": 1.5, **how})


CASTS = {
	"arcane": lambda v: cast(v, rec("kaca2", v, 1200, 0, 9), bell(.45, 1318.5 * v, GLASS, 9)),
	"fire": lambda v: cast(v, rec("api_korek", 1.3 * v, 500, 0, 6, .45), rec("api_bola", 1.8 * v, 100, 0, 7, start=.1) * 2),
	"soul": lambda v: cast(v, rec("angin_seram", 1.8 * v, 250, 0, 4, .5) * .8, rec("mangkuk", 1.9 * v, 200, 0, 5, .5), wet=.25),
	"wind": lambda v: cast(v, rec("desir_tajam", 1.1 * v, 400, 0, 6), rec("siul_angin", 1.7 * v, 300, 0, 6, .4)),
	"steel": lambda v: cast(v, rec("pedang_adu", 1.15 * v, 900, 0, 9), rec("landasan2", 1.4 * v, 600, 0, 9, .4)),
	"holy": lambda v: cast(v, rec("lonceng_naik", 1.2 * v, 1500, 0, 5, .5), bell(.5, 1046.5 * v, CHIME, 6), .7, wet=.22),
	"storm": lambda v: cast(v, rec("percik_las", 1.2 * v, 700, 0, 7, .45), rec("percik_gas", v, 2000, 0, 8, .4)),
	"frost": lambda v: cast(v, rec("es_baki", 1.2 * v, 700, 0, 8), rec("kaca", 1.4 * v, 2500, 0, 8)),
	"shadow": lambda v: cast(v, rec("sobek", 1.4 * v, 200, 0, 8, .45), thump(120 * v, 45, .4, 9) * 1.4, wet=.24, bright=.8),
	"spirit": lambda v: cast(v, rec("daun", 1.2 * v, 900, 0, 6, .45), bell(.3, 587 * v, WOOD, 16)),
	"rage": lambda v: cast(v, rec("kepak", v, 60, 0, 6), rec("api_bola", 1.4 * v, 80, 0, 7, start=.1) * 1.6, drive=2.2),
	"stone": lambda v: cast(v, rec("batu_ember", 1.1 * v, 250, 0, 7, .45), rec("debuk", v, 50, 0, 9) * 1.6),
	"water": lambda v: cast(v, splash(.4, 9), grains(.4, 9, lambda: bubble(rng.uniform(600, 1600) * v), 1.1) * 1.4, wet=.2),
}


# --- Sisanya, satu resep tiap nama ---
def slash(v, n):
	return mix(.36, (rec(pick(n, "desir_pisau", "desir_tajam", "desir_pisau2", "desir_pisau"), 1.15 * v, 1200, 0, 9), 0, .9), (rec(pick(n, "desir_pedang2", "desir_pedang", "desir_pedang3", "desir_bambu"), v, 250, 0, 6), 0, .8),
		(rec("desir_berat", 1.2 * v, 100, 0, 8), .01, .5), (rec("pedang_adu3", 1.5 * v, 3000, 0, 14, .3), .035, .22), wet=.06)


def cut(v, n):
	"""Senjata masuk ke badan musuh."""
	return mix(.34, (snap(), 0, 1), (rec(pick(n, "tulang", "es_retak", "sobek"), 1.4 * v, 300, 0, 20), .001, .7), (rec("tinju", 1.5 * v, 80, 0, 16), 0, .85), (rec("pedang_adu", 1.3 * v, 1500, 0, 16), .001, .4), (thump(230 * v, 80, .1, 34), .001, .7), wet=.07)


def swing(v, n):
	return mix(.32, (snap(1.3), 0, .8), (rec("desir_tinggi", 2 * v, 400, 0, 14), 0, .6), (rec(pick(n, "kaca2", "kaca4", "kaca"), 1.6 * v, 2500, 0, 26), .002, .45), (sweep(.1, 1700 * v, 480, 30), 0, .4), (bell(.25, 1975 * v, GLASS, 17), .003, .28), wet=.1)


def boom(v, n):
	return blast(v, 1.6, (rec("ledak_meriam", v, 60, 0, 5), 0, .8), (rec("ledak_besar", 1.1 * v, 60, 0, 2.6), .003, .8), (rec("puing", 1.05 * v, 350, 0, 3), .05, .45), size=1, wet=.24, bright=1.3)


def throat(length, start, end, rough=.5, breath=.3, swellat=.3):
	"""Tenggorokan yang sangat besar: denyut pita suara yang tidak rata, dibentuk rongga mulut, dengan napas yang ikut bergetar."""
	t = time(length)
	drift = np.interp(t, np.linspace(0, length, 24), 1 + rng.normal(size=24) * .09)
	pitch = np.interp(t, [0, length * swellat, length], [start * .75, start, end]) * drift
	phase = np.cumsum(pitch) / RATE
	pulse = (1 - phase % 1) ** 3 - .25 + .6 * ((1 - phase * .5 % 1) ** 3 - .25)
	pulse *= 1 + rough * band(rng.normal(size=len(t)), 0, 40) * 12
	air = band(rng.normal(size=len(t)), 200, 3500) * (.25 + (1 - phase % 1) ** 2)
	out = sum(band(pulse, f * .75, f * 1.3) * loud for f, loud in ((90, 1), (260, 1), (560, .8), (1050, .5), (1900, .25)))
	out = out / np.abs(out).max() + breath * air / np.abs(air).max()
	return np.tanh(out * 2.2) * np.minimum(1, t / (length * swellat)) ** 1.4 * np.minimum(1, (length - t) / (length * .45)) ** 1.2


ONCE = {
	# Yang tidak pernah terlihat, di prolog. Tidak memakai rekaman hewan, supaya tidak bisa ditebak hewan apa
	"beast_breath": (2, lambda v, n: mix(2.4, (whoosh(1.1, 260 * v, 700, 1.9, .55), 0, .9), (whoosh(1.2, 520, 180 * v, 1.9, .3), 1.15, 1), (throat(2.2, 34 * v, 26, .7, .2, .5), .1, .35), wet=.35, size=1.2, bright=.1, dull=2600)),
	"beast_growl": (2, lambda v, n: mix(2.2, (throat(2.1, 46 * v, 33, .8, .35), 0, 1), (throat(1.8, 71 * v, 48, .6, .2), .12, .45), (rec("batu_guling", .7, 60, 900, 1, 1.8, snap=False), 0, .3), wet=.35, size=1.3, bright=.2, drive=2.2)),
	"beast_roar": (1, lambda v, n: mix(2.6, (throat(2.5, 88, 41, .7, .6, .06), 0, 1), (throat(2.3, 131, 60, .8, .5, .08), .02, .8), (throat(2.4, 44, 28, .5, .1, .08), 0, .9), (rec("ledak_besar", .7, 30, 1200, 1.6), 0, .5), wet=.35, size=1.5, drive=3.2, bright=.9)),
	"crush": (1, lambda v, n: mix(1.4, (snap(), 0, .9), (rec("tulang2", .7, 120, 0, 5), 0, 1), (rec("tulang", .6, 100, 0, 6), .035, .9), (rec("kayu_retak2", .55, 100, 0, 6), .06, .6), (rec("hantam", .7, 30, 0, 5), 0, 1), (thump(120, 28, .6, 6), 0, 1), wet=.12, size=.6, drive=2.6)),
	"swing": (4, swing), "slash": (4, slash), "cut": (3, cut), "boom": (3, boom),
	"cast": (3, lambda v, n: CASTS["arcane"](v * 1.05)),
	"fall": (1, lambda v, n: mix(.62, (rec("api_bola", 1.3, 80, 0, 5, .4, start=.1), 0, .55), (whoosh(.58, 1500, 220), 0, 1), (roar(.55, .8), 0, .9), (swell(rec("petir_dekat", .8, 40, 500, 0, .5, snap=False), 1.5), 0, .9), (grains(.5, 16, lambda: rec("api_letup", rng.uniform(.7, 1.7), 700, 0, 50, .06), .6), .03, .5), wet=.12, drive=2.4)),
	"ward": (1, lambda v, n: mix(1.2, (snap(), 0, .9), (rec("ledak_padat", 1.2, 40, 900, 5), 0, .9), (rec("mangkuk", 1.1, 150, 0, 3, 1.1), .01, .6), (rec("kaca4", .6, 800, 0, 4), .01, .6), (rec("desir_rendah", .8, 80, 0, 4), 0, .7), (thump(120, 38, .5, 7), 0, .9), wet=.3, size=.9, drive=2)),
	"mend": (1, lambda v, n: mix(1.6, *[(bell(1, 659.3 * r, CHIME, 5), i * .075, .5) for i, r in enumerate((1, 1.26, 1.498, 2))], (rec("harpa_naik", 1.25, 200, 0, 1.2, 1.4), 0, .7), (rec("lonceng_naik", 1.2, 2500, 0, 2, 1.3), .18, .3), (snap(), 0, .3), wet=.3, size=.9, drive=1.4)),
	"pull": (1, lambda v, n: mix(1.9, (swell(back(rec("gong", .8, 40, 3000, 1, 1.85)), 1.3), 0, .8), (swell(rec("angin_seram", 1.1, 80, 0, 0, 1.8, snap=False), 1.2), 0, .8), (sweep(1.9, 60, 210, .1, .8, .25), 0, .5), (swell(rec("batu_guling", 1, 300, 0, 0, 1.6), 2.5), .2, .4), wet=.2, size=.8)),
	"dodge": (2, lambda v, n: mix(.34, (rec("kepak", 1.5 * v, 70, 0, 11), .015, .8), (rec("desir_rendah", 1.7 * v, 150, 0, 8), 0, .8), (rec("desir_tajam", 1.5 * v, 1500, 0, 12), 0, .6), wet=.05)),
	"blink": (2, lambda v, n: mix(.6, (swell(back(rec("kaca2", 1.4 * v, 1500, 0, 14, .07)), 2), 0, .6), (snap(1.3), .07, 1), (sweep(.07, 420 * v, 2600, 24, 18), 0, .35), (rec("kaca4", 1.5 * v, 2500, 0, 11), .072, .6), (thump(260 * v, 90, .14, 26), .07, .8), (bell(.4, 2093 * v, GLASS, 10), .075, .2), wet=.2)),
	"spike": (4, lambda v, n: mix(.7, (snap(1.2), 0, 1), (rec("es_hantam", 1.25 * v, 400, 0, 12), 0, .9), (rec(pick(n, "kaca4", "kaca2", "kaca3", "kaca"), .9 * v, 900, 0, 6), .004, .8), (rec("lonceng_batang", 1.3 * v, 2500, 0, 7, .5), .02, .4), (thump(240 * v, 85, .15, 24), 0, .9), wet=.24, size=.6, drive=1.9)),
	"lance": (1, lambda v, n: mix(1.4, (snap(1.1), 0, 1), (sweep(.35, 3400, 160, 9, 16), 0, .5), (rec("petir_dekat", 1.6, 200, 0, 5), .001, .7), (rec("kaca3", .85, 900, 0, 5), .004, .8), (rec("ledak_padat", 1.25, 40, 0, 5), .001, .8), (thump(190, 42, .4, 9), 0, 1), (bell(1.1, 1109, GLASS, 4.5), .01, .3), wet=.24, size=.9, drive=2.4, bright=.9)),
	# Penutup rantai pukulan (magic/Finisher): ledakan membuka lebar, tusukan melesat kering, sapuan mengayun panjang
	"end_blast": (2, lambda v, n: mix(.9, (snap(), 0, 1), (rec("ledak_padat", 1.2 * v, 60, 0, 6), 0, .9), (rec("tembok", 1.1 * v, 250, 0, 10), .002, .6), (thump(180 * v, 45, .35, 11), .001, 1), (rec("desir_rendah", 1.3 * v, 150, 0, 8), .03, .4), wet=.2, size=.6, drive=2.4, bright=.9)),
	"end_thrust": (2, lambda v, n: mix(.6, (rec("desir_tajam", 1.8 * v, 1200, 0, 16), 0, .7), (snap(1.2), .012, 1), (sweep(.14, 2600 * v, 240, 20, 26), .01, .4), (rec("pedang_adu3", 1.25 * v, 1500, 0, 11), .012, .7), (thump(250 * v, 70, .18, 22), .012, .9), wet=.14, drive=2.2, bright=.8)),
	"end_sweep": (2, lambda v, n: mix(.7, (rec("desir_berat", 1.05 * v, 120, 0, 5), 0, .9), (rec("desir_pedang2", .85 * v, 400, 0, 6), 0, .9), (snap(), .02, .8), (rec("desir_pisau", .85 * v, 900, 0, 8), .02, .8), (rec("kain", 1.1 * v, 120, 0, 10), .03, .6), (thump(190 * v, 70, .2, 18), .02, .6), wet=.12, drive=2, bright=.7)),
	"charge": (1, lambda v, n: mix(.3, (bell(.28, 988, GLASS, 12), 0, .6), (rec("kaca2", 1.8, 3000, 0, 30), 0, .4), (snap(1.3), 0, .3), wet=.12)),
	"full": (1, lambda v, n: mix(.8, (snap(1.2), 0, .9), (bell(.7, 1318.5, CHIME, 6), 0, .5), (bell(.6, 1975.5, CHIME, 7), .05, .45), (rec("lonceng_naik", 1.6, 3000, 0, 5, .6), .03, .3), (rec("desir_pedang2", 1.4, 500, 0, 8), 0, .4), wet=.2, size=.6)),
	"drain": (2, lambda v, n: mix(.9, (swell(back(rec("angin_seram", 1.5 * v, 200, 0, 1, .55)), 1.2), 0, .35), (swell(noise(.5, 500, 5000, .1, .2), 1.5), 0, .35), (rec("sobek", 1.1 * v, 200, 0, 10, .4), 0, .8), (snap(.8), 0, .7), (thump(140 * v, 50, .3, 12), 0, .8), (thump(110 * v, 50, .2, 16), .5, .7), wet=.3, size=.8)),
	"ready": (1, lambda v, n: mix(.8, (rec("harpa_naik", 1.9, 250, 0, 3, .7), 0, 1), (rec("jentik", 1.6, 1500, 0, 70, .05), 0, .4), (rec("kaca2", 1.5, 2500, 0, 16), .12, .25), wet=.22, size=.6, drive=1.5)),
	"key": (1, lambda v, n: mix(.16, (rec("jentik", 1.5, 1200, 0, 70, .05), 0, .6), (rec("kaca2", 1.7, 1200, 0, 30, .15), 0, .9), (rec("es_krak", 1.5, 1200, 0, 45, .08), 0, .6), (thump(380, 190, .06, 55), 0, .4), wet=.05, bright=.2)),
	"denied": (1, lambda v, n: mix(.38, (rec("percik_gas", .9, 700, 0, 12, .2), 0, .9), (rec("api_korek", 1.6, 600, 0, 18, .2), .03, .6), (rec("debuk", 1.2, 60, 0, 20, .15), .1, 1), (whoosh(.25, 1800, 250, 1.6, .2), .08, .4), wet=.08, bright=.2, drive=1.8)),
}
ELEMENTS = "arcane fire soul wind steel holy storm frost shadow spirit rage stone water".split()
SOUNDS = {
	**ONCE,
	**{f"hit_{e}": (3, globals()[f"hit_{e}"]) for e in ELEMENTS},
	**{f"blast_{e}": (2, lambda v, n, make=BLASTS[e]: make(v)) for e in ELEMENTS},
	**{f"cast_{e}": (2, lambda v, n, make=CASTS[e]: make(v)) for e in ELEMENTS},
}
# Jarak terdengar dalam blok. Bawaan Minecraft 16: sihir yang kena musuh 12 blok jauhnya tinggal seperempat kerasnya, jadi terdengar lemah. Harus sama dengan ModSounds
REACH, FAR = 32, 64


def reach(name):
	return FAR if name.startswith(("blast_", "beast_")) or name in ("boom", "fall", "lance") else REACH


# Keras yang dituju dalam dB menurut telinga (lihat loudness). Bawaan Minecraft: -8 sampai -21, umumnya -13
LEVELS = {"hit": -11.5, "blast": -9.5, "cast": -14, "boom": -9.5, "lance": -9.5, "end": -10.5, "slash": -12, "cut": -12, "spike": -11, "ward": -10, "ready": -13, "denied": -13, "mend": -13, "pull": -13, "fall": -10.5, "drain": -13, "crush": -9.5, "beast_roar": -7.5, "beast_growl": -11}


def loudness(wave):
	"""Keras 50 ms terkeras, ditimbang dengan kurva A: telinga jauh lebih peka di 2-5 kHz daripada di bas."""
	f = np.maximum(np.fft.rfftfreq(len(wave), 1 / RATE), 1)
	curve = 12194 ** 2 * f ** 4 / ((f ** 2 + 20.6 ** 2) * np.sqrt((f ** 2 + 107.7 ** 2) * (f ** 2 + 737.9 ** 2)) * (f ** 2 + 12194 ** 2)) * 1.2589
	heard, window = np.fft.irfft(np.fft.rfft(wave) * curve, len(wave)), int(RATE * .05)
	return 10 * np.log10(np.convolve(heard ** 2, np.ones(window) / window, "valid").max())


def level(wave, goal):
	"""Yang terlalu pelan dipadatkan sampai cukup keras, yang terlalu keras dikecilkan, supaya semua suara setara."""
	if loudness(wave) > goal:
		return wave * 10 ** ((goal - loudness(wave)) / 20)
	low, high = 1.0, 12.0
	for _ in range(12):
		drive = (low + high) / 2
		hot = np.tanh(wave * drive)
		hot *= .94 / np.abs(hot).max()
		low, high = (drive, high) if loudness(hot) < goal else (low, drive)
	return hot


def measure(wave):
	"""(ms sampai hentakannya, persen tenaga di atas 2 kHz pada 60 ms sesudahnya, keras)"""
	loud = np.abs(wave)
	first = int(np.argmax(loud > .5 * loud.max()))
	part = wave[first:first + int(RATE * .06)]
	power, f = np.abs(np.fft.rfft(part)) ** 2, np.fft.rfftfreq(len(part), 1 / RATE)
	return first / RATE * 1000, power[f > 2000].sum() / power.sum() * 100, loudness(wave)


def main():
	global rng
	folder, table = ASSETS / "sounds", ASSETS / "sounds.json"
	folder.mkdir(exist_ok=True)
	defs = json.loads(table.read_text()) if table.exists() else {}
	for name in sys.argv[1:] or SOUNDS:
		count, make = SOUNDS[name]
		rng = np.random.default_rng(zlib.crc32(name.encode())) # tiap suara punya undian sendiri, jadi mengubah satu tidak mengubah yang lain
		files = [name + (f"_{i + 1}" if count > 1 else "") for i in range(count)]
		for old in (*folder.glob(f"{name}.ogg"), *folder.glob(f"{name}_[0-9].ogg")):
			old.unlink()
		for i, file in enumerate(files):
			wave = level(make((1, 1.07, .94, 1.12)[i], i), LEVELS.get(name, LEVELS.get(name.split("_")[0], -14)))
			subprocess.run(["ffmpeg", "-v", "error", "-y", "-f", "s16le", "-ar", str(RATE), "-ac", "1", "-i", "-", "-map_metadata", "-1", "-fflags", "+bitexact", "-flags:a", "+bitexact",
				"-c:a", "libvorbis", "-q:a", "4", str(folder / f"{file}.ogg")], input=(wave * 32767).astype("<i2").tobytes(), check=True)
			if i == 0:
				print("{:14} {:.2f} s  keras di {:5.1f} ms  di atas 2 kHz {:3.0f}%  {:5.1f} dB".format(name, len(wave) / RATE, *measure(wave)))
		# Tiap berkas dipakai di dua nada, jadi jarang terdengar persis sama dua kali
		pitches = (1, .95) if count > 1 else (1,)
		defs[name] = {"subtitle": f"mineadd.sound.{name}", "sounds": [{"name": f"mineadd:{file}", "attenuation_distance": reach(name), **({"pitch": p} if p != 1 else {})} for p in pitches for file in files]}
	table.write_text(json.dumps(defs, indent="\t") + "\n")


if __name__ == "__main__":
	main()
