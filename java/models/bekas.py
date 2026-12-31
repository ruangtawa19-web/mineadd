"""Bekas jurus di dunia (magic/trace): tekstur, model, dan blockstate tiap tahapnya. Jalankan: python3 java/models/bekas.py [lembar.png]"""
import json, math, pathlib, random, sys

from PIL import Image

ASSETS = pathlib.Path(__file__).resolve().parent.parent / "src/main/resources/assets/mineadd"
hexes = lambda s: [tuple(int(h[i:i + 2], 16) for i in (0, 2, 4)) for h in s.split()]
ICE = hexes("6fa9d6 9ccbec c4e6fa eefaff")
ASH = hexes("15120f 231d19 352c26 4b413a")
EMBER = hexes("c2431b f0812b ffc25a")
DUSK = hexes("150b22 24123a 3a1d59 5a3285")
MUD = hexes("33241a 463222 5c432e 7a5c40")
STONE = hexes("1b1613 2c2420 8b7a6c")
FIRE = hexes("a8260f e2521a fb8f2a ffcf57 fff4c0")
LEAF = [hexes("2c5a26 3f7d33 58a043 7cc25a"), hexes("6b5a1f 91792a b89c3a d6bd5a"), hexes("4a3420 65482b 80603b 9a7a50")]
BARK = [hexes("3a2a1a 543d26 6e5233 86683f"), hexes("40352a 5a4b3b 73624e 8b7962"), hexes("3f3d3b 58554f 726e66 8c877d")]


def noise(rng, step):
	"""Nilai acak halus 0 sampai 1 yang bersambung antar blok."""
	n = 16 // step
	grid = [[rng.random() for _ in range(n)] for _ in range(n)]
	def at(x, y):
		i, j, a, b = x // step, y // step, x % step / step, y % step / step
		a, b = a * a * (3 - 2 * a), b * b * (3 - 2 * b)
		g = lambda p, q: grid[q % n][p % n]
		return (g(i, j) * (1 - a) + g(i + 1, j) * a) * (1 - b) + (g(i, j + 1) * (1 - a) + g(i + 1, j + 1) * a) * b
	return at


def patch(seed, pal, cover, alpha=255, rim=True):
	"""Noda tidak beraturan yang menyusut: cover = bagian yang tertutup."""
	rng = random.Random(seed)
	big, small, tone = noise(rng, 8), noise(rng, 4), noise(rng, 4)
	field = {(x, y): big(x, y) * .55 + small(x, y) * .35 + rng.random() * .1 for x in range(16) for y in range(16)}
	cut = sorted(field.values())[min(255, int(256 * (1 - cover)))]
	im = Image.new("RGBA", (16, 16))
	for (x, y), v in field.items():
		if v < cut:
			continue
		edge = rim and any(field[(x + a) % 16, (y + b) % 16] < cut for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1)))
		t = 0 if edge else 1 + min(2, int(tone(x, y) * 2.2 + rng.random() * .8))
		im.putpixel((x, y), pal[t] + (alpha,))
	return im


def cracks(seed, arms, long):
	rng = random.Random(seed)
	im = Image.new("RGBA", (16, 16))
	for arm in range(arms):
		a = math.tau * arm / arms + rng.random() * .7
		x, y = 8.0, 8.0
		for step in range(long):
			p = (int(x) % 16, int(y) % 16)
			light = ((p[0] + 1) % 16, (p[1] + 1) % 16)
			if im.getpixel(light)[3] == 0:
				im.putpixel(light, STONE[2] + (120,))
			im.putpixel(p, STONE[0 if step < long * .6 else 1] + (255,))
			a += rng.uniform(-.6, .6)
			x, y = x + math.cos(a), y + math.sin(a)
	return im


def litter(seed, pal, count):
	rng = random.Random(seed)
	im = Image.new("RGBA", (16, 16))
	shapes = [((0, 0, 1), (1, 0, 2), (1, 1, 3), (2, 1, 2)), ((0, 1, 1), (1, 1, 2), (1, 0, 3), (2, 0, 2)), ((0, 0, 2), (0, 1, 3), (1, 1, 2), (1, 2, 1)), ((0, 0, 2), (1, 0, 3))]
	for _ in range(count):
		x, y, shift = rng.randrange(16), rng.randrange(16), rng.randrange(-1, 1)
		for a, b, t in rng.choice(shapes):
			im.putpixel(((x + a) % 16, (y + b) % 16), pal[max(0, t + shift)] + (255,))
	return im


def flames(seed, high, frames=8):
	"""Lidah api yang bergoyang; tiap baris satu gambar, jadi strip animasi Minecraft."""
	rng = random.Random(seed)
	tongues = [(x, rng.uniform(.6, 1) * high, rng.random() * math.tau, rng.uniform(2, 3.2)) for x in (2, 5.5, 8.5, 11.5, 14)]
	im = Image.new("RGBA", (16, 16 * frames))
	for f in range(frames):
		turn = math.tau * f / frames
		for x in range(16):
			for up in range(16):
				heat = 0
				for cx, tall, phase, wide in tongues:
					top = tall * (1 + .18 * math.sin(turn + phase))
					sway = cx + math.sin(turn + phase + up * .5) * up * .09
					if up < top:
						heat = max(heat, 1 - abs(x - sway) / (wide * (1 - up / top) ** .7 + .01) - up / top * .35)
				if heat > 0:
					im.putpixel((x, 16 * f + 15 - up), FIRE[min(4, int(heat * 6))] + (255,))
	return im


def bark(seed, pal, dry):
	rng = random.Random(seed)
	im = Image.new("RGBA", (16, 16))
	for x in range(16):
		base = rng.choice((1, 1, 2, 2, 3))
		y = 0
		while y < 16:
			run, t = rng.randrange(2, 6), max(0, min(3, base + rng.choice((-1, 0, 0, 1))))
			for j in range(y, min(16, y + run)):
				im.putpixel((x, j), pal[t] + (255,))
			y += run
	for _ in range(3 + dry * 3):
		x, y = rng.randrange(16), rng.randrange(16)
		for j in range(rng.randrange(2, 5)):
			im.putpixel((x, (y + j) % 16), pal[0] + (255,))
	return im


def rings(seed, pal):
	rng = random.Random(seed)
	im = Image.new("RGBA", (16, 16))
	for x in range(16):
		for y in range(16):
			d = max(abs(x - 7.5), abs(y - 7.5))
			im.putpixel((x, y), pal[1 if d > 7 else 3 if int(d + rng.random() * .4) % 2 else 2] + (255,))
	return im


def leaves(seed, pal, holes):
	rng = random.Random(seed)
	tone = noise(rng, 4)
	im = Image.new("RGBA", (16, 16))
	for x in range(16):
		for y in range(16):
			if rng.random() >= holes:
				im.putpixel((x, y), pal[max(0, min(3, int(tone(x, y) * 3.2 + rng.random() * 1.2)))] + (255,))
	return im


def scorch(stage):
	im = patch(31, ASH, (.85, .62, .32)[stage])
	rng = random.Random(33)
	solid = [(x, y) for x in range(16) for y in range(16) if im.getpixel((x, y))[3]]
	for p in rng.sample(solid, 9) if stage == 0 else ():
		im.putpixel(p, rng.choice(EMBER) + (255,))
	return im


FLAT = {
	"frost": lambda s: patch(11, ICE, (.92, .66, .34)[s], (215, 200, 170)[s]),
	"scorch": scorch,
	"shade": lambda s: patch(41, DUSK, (.88, .6, .3)[s], (225, 190, 150)[s]),
	"litter": lambda s: litter(51, LEAF[s], (13, 10, 6)[s]),
	"crack": lambda s: cracks(61, (5, 4, 3)[s], (11, 8, 5)[s]),
	"mud": lambda s: patch(71, MUD, (.9, .68, .36)[s])}


def write(path, data):
	path = ASSETS / path
	path.parent.mkdir(parents=True, exist_ok=True)
	path.write_text(json.dumps(data, indent="\t") + "\n")


def save(name, im):
	im.save(ASSETS / f"textures/block/{name}.png")
	return im.crop((0, 0, 16, 16))


def flat(name):
	face = {"uv": [0, 0, 16, 16], "texture": "#all"}
	write(f"models/block/{name}.json", {"ambientocclusion": False, "textures": {"all": f"mineadd:block/{name}", "particle": f"mineadd:block/{name}"},
		"elements": [{"from": [0, .3, 0], "to": [16, .3, 16], "faces": {"up": face}}]})


sheet = []
for kind in [*FLAT, "flame", "trunk", "crown"]:
	variants = {}
	for stage in range(3):
		name = f"trace_{kind}_{stage}"
		texture = f"mineadd:block/{name}"
		turns = range(0, 360, 90)
		if kind in FLAT:
			sheet.append(save(name, FLAT[kind](stage)))
			flat(name)
		elif kind == "flame" and stage < 2:
			sheet.append(save(name, flames(21 + stage, (15, 8)[stage])))
			write(f"textures/block/{name}.png.mcmeta", {"animation": {"frametime": 2}})
			write(f"models/block/{name}.json", {"parent": "minecraft:block/cross", "textures": {"cross": texture, "particle": texture}})
			turns = (0,)
		elif kind == "flame":
			sheet.append(save(name, patch(23, hexes("2a2725 45413d 65605a 8a847c"), .4)))
			flat(name)
		elif kind == "trunk":
			sheet.append(save(name, bark(81, BARK[stage], stage)))
			save(name + "_top", rings(82, BARK[stage]))
			write(f"models/block/{name}.json", {"parent": "minecraft:block/cube_column", "textures": {"end": texture + "_top", "side": texture}})
			turns = (0,)
		else:
			sheet.append(save(name, leaves(91, LEAF[stage], (.16, .28, .5)[stage])))
			write(f"models/block/{name}.json", {"parent": "minecraft:block/cube_all", "textures": {"all": texture}})
			turns = (0,)
		models = [{"model": texture} | ({"y": y} if y else {}) for y in turns]
		variants[f"stage={stage}"] = models if len(models) > 1 else models[0]
	write(f"blockstates/trace_{kind}.json", {"variants": variants})

if len(sys.argv) > 1:
	out = Image.new("RGB", (3 * 136, len(sheet) // 3 * 136), (110, 130, 90))
	for i, im in enumerate(sheet):
		im = im.resize((128, 128), 0)
		out.paste(im, (i % 3 * 136 + 4, i // 3 * 136 + 4), im)
	out.save(sys.argv[1])
