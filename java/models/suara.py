"""Suara Mineadd, dibuat dari nol dengan hitungan (tidak ada rekaman): klik tajam di depan, badan pendek, ekor khas elemen.
Menulis sounds/*.ogg dan sounds.json. Namanya didaftarkan di registry/ModSounds. Jalankan: python3 java/models/suara.py [lembar.png]
Perlu numpy dan ffmpeg. Lembar gambar berisi gelombang dan spektrumnya, karena container tidak punya pengeras suara."""
import json, pathlib, subprocess, sys

import numpy as np

ASSETS = pathlib.Path(__file__).resolve().parent.parent / "src/main/resources/assets/mineadd"
RATE = 44100
rng = np.random.default_rng(7)


def time(length):
	return np.arange(int(RATE * length)) / RATE


def decay(t, speed, attack=.001):
	return np.minimum(1, t / attack) * np.exp(-t * speed)


def noise(length, low, high, speed, attack=.001):
	"""Desis yang hanya berisi nada antara low dan high."""
	t = time(length)
	spectrum = np.fft.rfft(rng.normal(size=len(t)))
	f = np.fft.rfftfreq(len(t), 1 / RATE)
	spectrum *= 1 / (1 + (low / np.maximum(f, 1)) ** 6) / (1 + (f / high) ** 6)
	out = np.fft.irfft(spectrum, len(t))
	return out / np.abs(out).max() * decay(t, speed, attack)


def sweep(length, start, end, speed, bend=12, attack=.001):
	"""Nada yang turun atau naik; dari sini pukulannya terasa berat."""
	t = time(length)
	f = end + (start - end) * np.exp(-t * bend)
	return np.sin(2 * np.pi * np.cumsum(f) / RATE) * decay(t, speed, attack)


def bell(length, base, partials, speed):
	"""Benda keras yang bergetar: nada tinggi mati lebih dulu."""
	t, out = time(length), 0
	for n, (ratio, loud) in enumerate(partials):
		out = out + loud * np.sin(2 * np.pi * base * ratio * t + n) * np.exp(-t * speed * (1 + n * .45))
	return out * np.minimum(1, t / .0008)


def click(loud=1):
	return noise(.012, 2500, 14000, 420, .0002) * loud


def crackle(length, count, low, high, late=1.0):
	out = np.zeros(int(RATE * length))
	for at in np.sort(rng.random(count) ** late) * (length - .03):
		put(out, noise(.02, low, high, 260, .0003) * rng.uniform(.3, 1), at)
	return out


def put(out, part, at=0.0, loud=1.0):
	i = int(at * RATE)
	part = part[:max(0, len(out) - i)]
	out[i:i + len(part)] += part * loud


def mix(length, *parts):
	"""parts: (suara, mulai, keras). Dipadatkan sedikit supaya pukulannya terasa padat, lalu ujungnya dihaluskan."""
	out = np.zeros(int(RATE * length))
	for part, at, loud in parts:
		put(out, part, at, loud)
	# Nada di atas 2 kHz dikuatkan 2,4 kali: bagian itu yang membuat suara terdengar tajam di antara musik dan langkah kaki
	spectrum, f = np.fft.rfft(out), np.fft.rfftfreq(len(out), 1 / RATE)
	out = np.fft.irfft(spectrum * (1 + 1.4 / (1 + (2000 / np.maximum(f, 1)) ** 4)), len(out))
	out = np.tanh(out / np.abs(out).max() * 1.7)
	fade = int(RATE * min(.03, length / 4))
	out[-fade:] *= np.linspace(1, 0, fade) ** 2
	return out / np.abs(out).max() * .92


GLASS = [(1, 1), (2.76, .7), (5.4, .45), (8.93, .3), (11.3, .2)]
METAL = [(1, 1), (1.51, .8), (2.33, .7), (3.17, .6), (4.21, .5), (5.63, .35), (7.1, .25)]
CHIME = [(1, 1), (2, .5), (3.01, .3), (4.2, .18)]


def hit_arcane(v):
	return mix(.42, (click(), 0, .9), (sweep(.12, 520, 130, 32), 0, .8), (bell(.4, 1480 * v, GLASS, 13), .004, .5), (bell(.3, 2217 * v, GLASS, 17), .03, .3))


def hit_fire(v):
	return mix(.5, (click(), 0, .7), (sweep(.22, 260 * v, 52, 17), 0, 1), (noise(.3, 300, 5200, 15), 0, .8), (crackle(.45, 16, 1800, 9000, 1.6), .03, .5))


def hit_soul(v):
	return mix(.5, (click(), 0, .5), (sweep(.3, 340 * v, 92, 12), 0, .9), (sweep(.4, 700 * v, 390, 9, 5, .02), .02, .3), (noise(.35, 600, 3400, 11, .01), 0, .4))


def hit_wind(v):
	return mix(.3, (noise(.2, 1400 * v, 9000, 24, .008), 0, 1), (click(), .008, .6), (sweep(.09, 900, 240, 40), .008, .4))


def hit_steel(v):
	return mix(.45, (click(), 0, 1), (bell(.42, 870 * v, METAL, 14), .001, .7), (noise(.05, 3000, 13000, 70), 0, .5), (sweep(.08, 300, 110, 42), 0, .5))


def hit_holy(v):
	return mix(.6, (click(), 0, .5), (bell(.6, 1046 * v, CHIME, 8), 0, .6), (bell(.5, 1568 * v, CHIME, 9), .035, .45), (sweep(.12, 400, 140, 30), 0, .6), (noise(.2, 5000, 14000, 20), .01, .25))


def hit_storm(v):
	zap = noise(.16, 1200 * v, 12000, 26) * (rng.random(int(RATE * .16)) > .45)
	return mix(.5, (click(), 0, 1), (zap, 0, .9), (sweep(.2, 1900 * v, 90, 26, 30), 0, .7), (crackle(.4, 14, 2500, 13000, 1.8), .05, .5), (sweep(.3, 110, 46, 12), .01, .6))


def hit_frost(v):
	shards = [(bell(.16, rng.uniform(2300, 5200) * v, GLASS, 30), .012 + i * .019 * rng.uniform(.6, 1.3), rng.uniform(.2, .45)) for i in range(8)]
	return mix(.42, (click(), 0, 1), (noise(.1, 3500, 14000, 45), 0, .8), (sweep(.07, 480, 170, 45), 0, .5), *shards)


def hit_shadow(v):
	rise = noise(.07, 300, 2600, 1, .06)
	return mix(.45, (rise, 0, .4), (click(), .065, .6), (sweep(.3, 210 * v, 44, 13), .065, 1), (noise(.22, 700, 5200, 22), .065, .6))


def hit_spirit(v):
	return mix(.34, (click(), 0, .7), (bell(.2, 410 * v, [(1, 1), (2.6, .6), (4.4, .3)], 28), 0, .9), (bell(.2, 615 * v, [(1, 1), (2.6, .5)], 30), .045, .5), (crackle(.25, 9, 2600, 9000), .02, .35))


def hit_rage(v):
	return mix(.42, (click(), 0, .9), (sweep(.26, 330 * v, 48, 15, 24), 0, 1.1), (noise(.09, 500, 6500, 40), 0, .9), (noise(.2, 90, 700, 16), .01, .5))


def hit_stone(v):
	bits = [(noise(.05, 700 * rng.uniform(.7, 1.6), 5200, 70), .04 + i * .034, .5 * .86 ** i) for i in range(8)]
	return mix(.46, (click(), 0, .8), (noise(.12, 260, 3600, 32), 0, 1), (sweep(.18, 210 * v, 58, 21), 0, .9), *bits)


ONCE = {
	"cast": lambda v: mix(.34, (noise(.26, 1800, 9500, 13, .04), 0, .55), (sweep(.26, 420 * v, 1250, 11, 9, .01), 0, .35), (bell(.3, 1760 * v, GLASS, 13), .06, .3), (click(), .055, .4)),
	"swing": lambda v: mix(.24, (click(), 0, .5), (noise(.14, 2200 * v, 11000, 28, .006), 0, .6), (sweep(.12, 1500 * v, 520, 27), 0, .6), (bell(.2, 1975 * v, GLASS, 20), .004, .3)),
	"slash": lambda v: mix(.26, (noise(.16, 2600 * v, 13000, 24, .022), 0, 1), (sweep(.13, 1600 * v, 500, 30, 16, .015), .012, .25)),
	"fall": lambda v: mix(.5, (sweep(.5, 1700 * v, 260, 1.2, 3.2, .06), 0, .5), (noise(.5, 900, 6000, .6, .3), 0, .5)),
	"boom": lambda v: mix(.95, (click(), 0, 1), (sweep(.7, 190 * v, 34, 6, 16), 0, 1.3), (noise(.16, 400, 7500, 26), 0, .9), (noise(.7, 60, 900, 6.5), .01, .6), (crackle(.7, 18, 900, 5200, 1.7), .1, .3)),
	"ward": lambda v: mix(.9, (click(), 0, .4), (bell(.9, 523 * v, CHIME, 5), 0, .6), (bell(.8, 784 * v, CHIME, 5.5), .06, .5), (bell(.7, 1046 * v, CHIME, 6), .12, .45), (sweep(.3, 130, 65, 11), 0, .7), (noise(.4, 4000, 12000, 9, .05), .02, .2)),
	"mend": lambda v: mix(1.0, *[(bell(.6, 659.3 * v * r, CHIME, 7), i * .075, .55) for i, r in enumerate((1, 1.26, 1.498, 2))], (noise(.5, 5000, 13000, 7, .1), .1, .15)),
	"pull": lambda v: mix(1.9, (sweep(1.9, 70 * v, 190, .1, .8, .25), 0, .8), (noise(1.9, 300, 2200, .1, 1.7), 0, .55), (sweep(1.9, 141 * v, 383, .1, .8, .9), 0, .3)),
	"dodge": lambda v: mix(.24, (noise(.2, 1100 * v, 8000, 19, .018), 0, 1), (sweep(.12, 320, 760, 22, 14, .01), 0, .25)),
	"ready": lambda v: mix(.3, (bell(.26, 2093 * v, CHIME, 16), 0, .6), (bell(.24, 3136 * v, CHIME, 18), .05, .45), (click(), 0, .2)),
	"key": lambda v: mix(.07, (click(), 0, .7), (bell(.06, 1320 * v, CHIME, 55), 0, .6)),
	"denied": lambda v: mix(.18, (bell(.08, 330 * v, [(1, 1), (3, .5)], 40), 0, .8), (bell(.09, 247 * v, [(1, 1), (3, .5)], 36), .075, .8), (click(), 0, .3)),
}
HITS = "arcane fire soul wind steel holy storm frost shadow spirit rage stone".split()
# Yang sering terdengar punya tiga versi, supaya tidak seperti rekaman yang diulang
VARIED = {"swing", "slash", "boom", "cast"}


def main():
	folder = ASSETS / "sounds"
	folder.mkdir(exist_ok=True)
	for old in folder.glob("*.ogg"):
		old.unlink()
	made, defs = {}, {}
	for name, make in [*ONCE.items(), *((f"hit_{e}", globals()[f"hit_{e}"]) for e in HITS)]:
		pitches = (1, 1.08, .93) if name in VARIED or name.startswith("hit_") else (1,)
		for i, pitch in enumerate(pitches):
			file = name + (f"_{i + 1}" if len(pitches) > 1 else "")
			made[file] = wave = make(pitch)
			pcm = (wave * 32767).astype("<i2").tobytes()
			subprocess.run(["ffmpeg", "-v", "error", "-y", "-f", "s16le", "-ar", str(RATE), "-ac", "1", "-i", "-", "-map_metadata", "-1", "-c:a", "libvorbis", "-q:a", "5", str(folder / f"{file}.ogg")], input=pcm, check=True)
		defs[name] = {"subtitle": f"mineadd.sound.{name}", "sounds": [f"mineadd:{name}" + (f"_{i + 1}" if len(pitches) > 1 else "") for i in range(len(pitches))]}
	(ASSETS / "sounds.json").write_text(json.dumps(defs, indent="\t") + "\n")
	for name, wave in made.items():
		if name.endswith(("_2", "_3")):
			continue
		loud = np.abs(wave)
		power = np.abs(np.fft.rfft(wave[:int(RATE * .06)])) ** 2
		f = np.fft.rfftfreq(int(RATE * .06), 1 / RATE)[:len(power)]
		print(f"{name:14} {len(wave) / RATE:.2f} s  puncak di {np.argmax(loud) / RATE * 1000:5.1f} ms  di atas 2 kHz {power[f > 2000].sum() / power.sum() * 100:4.0f}%  rms {np.sqrt((wave ** 2).mean()):.2f}")


if __name__ == "__main__":
	main()
