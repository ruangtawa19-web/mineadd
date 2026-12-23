"""Tekstur piksel untuk efek ultimate (ArcaneFxRenderer): batu, kubah, tebasan, matahari, dan lingkaran api. Jalankan: python3 java/models/efek.py"""
import colorsys, pathlib, random

from PIL import Image

OUT = pathlib.Path(__file__).resolve().parent.parent / "src/main/resources/assets/mineadd/textures/entity"


def ramp(colors, v):
	return colors[min(len(colors) - 1, max(0, int(v * len(colors))))]


def draw(name, w, h, pixel):
	im = Image.new("RGBA", (w, h))
	for x in range(w):
		for y in range(h):
			im.putpixel((x, y), pixel(x, y))
	im.save(OUT / name)


rng = random.Random(7)
noise = [[rng.random() for _ in range(16)] for _ in range(16)]
rock = [(63, 70, 82, 255), (84, 93, 106, 255), (108, 118, 130, 255), (140, 150, 160, 255)]
draw("fx_rock.png", 16, 16, lambda x, y: ramp(rock, noise[x // 2][y // 3] * .5 + noise[x][y] * .2 + (1 - y / 15) * .35))
gold = lambda a: (255, 214, 120, a)
draw("fx_dome.png", 32, 32, lambda x, y: gold(255) if x % 31 == 0 or y % 31 == 0 else gold(190) if (x + (y // 8 % 2) * 4) % 8 == 0 or y % 8 == 0 else (96, 190, 150, 90))
draw("fx_slash.png", 32, 8, lambda x, y: (lambda d: (240, 255, 252, 255) if d < .25 else (120, 246, 226, 255) if d < .6 else (40, 180, 180, 200) if d < 1 else (0, 0, 0, 0))(abs(y - 3.5) / max(.4, 4 * (1 - abs(x - 15.5) / 16))))
sun = [(200, 60, 24, 255), (240, 112, 42, 255), (255, 160, 60, 255), (255, 204, 90, 255), (255, 244, 180, 255)]
draw("fx_sun.png", 16, 16, lambda x, y: ramp(sun, noise[x // 3][y // 3] * .55 + noise[y][x] * .3 + .3))
circle = Image.open(OUT / "magic_circle.png").convert("RGBA")
def fire(x, y):
	r, g, b, a = circle.getpixel((x, y))
	_, l, _ = colorsys.rgb_to_hls(r / 255, g / 255, b / 255)
	return (255, int(70 + 180 * l), int(20 + 150 * max(0, l - .4)), a)
draw("magic_circle_fire.png", *circle.size, fire)
def soul(x, y):
	r, g, b, a = circle.getpixel((x, y))
	_, l, _ = colorsys.rgb_to_hls(r / 255, g / 255, b / 255)
	return (int(20 + 200 * max(0, l - .35)), int(110 + 145 * l), int(130 + 120 * l), a)
draw("magic_circle_soul.png", *circle.size, soul)
