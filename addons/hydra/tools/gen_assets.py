"""Generator model (geometry), animasi, dan tekstur Hydra gaya kristal hitam-ungu.

Jalankan: python3 tools/gen_assets.py  (dari folder addons/hydra)
Hasilnya ditimpa setiap kali dijalankan. Kalau nanti model dibuat ulang di
Blockbench, berhenti pakai script ini untuk file yang sudah diganti.

Arah: di file geometry, depan model = -Z. Seat di entity tubuh memakai
+Z = depan dan X terbalik dibanding model, jadi titik seat (x, y, z) blok
= (-x*16, y*16, -z*16) piksel di ruang model tubuh.

Tiap kepala punya geometry sendiri (hydra_head_0..6) karena lehernya
dilengkungkan dari posisi seat-nya sampai pangkalnya di punggung.
"""
import json
import math
import os
import random

from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.abspath(os.path.join(HERE, ".."))
RP = os.path.join(ROOT, "resource_pack")

# Harus sama dengan SEATS di behavior_pack/scripts/config.js dan seat di hydra.json
SEATS = [
    (-5.6, 7.6, 2.4),
    (5.6, 7.6, 2.4),
    (-3.8, 9.2, 4.0),
    (3.8, 9.2, 4.0),
    (-1.8, 10.2, 5.0),
    (1.8, 10.2, 5.0),
    (0.0, 11.4, 3.8),
]
CORE = 6

# Warna nyala tiap kepala (urutan = HEADS di config.js)
ELEMENTS = [
    ("ignis", (255, 120, 40)),
    ("glacies", (120, 210, 255)),
    ("fulgur", (255, 230, 70)),
    ("venenum", (120, 255, 80)),
    ("terra", (230, 160, 80)),
    ("aqua", (60, 230, 220)),
    ("umbra", (190, 90, 255)),
]
BODY_GLOW = (170, 80, 255)

# Tekstur 128x128, dibagi petak 32x32. UV di geometry memakai satuan piksel tekstur.
TEX = 128
CELL = 32
PATCH = {
    "skin_a": (0, 0), "skin_b": (32, 0), "skin_c": (64, 0), "skin_top": (96, 0),
    "dark": (0, 32), "vein_a": (32, 32), "vein_b": (64, 32), "crystal": (96, 32),
    "glow": (0, 64), "tooth": (32, 64), "flesh": (64, 64), "burnt": (96, 64),
    "crystal_top": (0, 96), "eye": (32, 96), "belly": (64, 96), "vein_top": (96, 96),
}
_variant = [0]


def faces(patch):
    """Tiap sisi kubus bisa pakai petak berbeda: atas lebih terang, bawah lebih gelap,
    sisi berganti-ganti varian supaya tidak terlihat berulang."""
    def uv(p):
        u, v = PATCH[p]
        return {"uv": [u, v], "uv_size": [CELL, CELL]}

    _variant[0] += 1
    n = _variant[0]
    if patch == "skin":
        sides = ["skin_a", "skin_b", "skin_c"]
        f = {k: uv(sides[(n + i) % 3]) for i, k in enumerate(("north", "south", "east", "west"))}
        f["up"], f["down"] = uv("skin_top"), uv("dark")
        return f
    if patch == "vein":
        f = {k: uv(("vein_a", "vein_b")[(n + i) % 2]) for i, k in enumerate(("north", "south", "east", "west"))}
        f["up"], f["down"] = uv("vein_top"), uv("dark")
        return f
    if patch == "crystal":
        f = {k: uv("crystal") for k in ("north", "south", "east", "west", "down")}
        f["up"] = uv("crystal_top")
        return f
    if patch == "dark":
        f = {k: uv("belly") for k in ("north", "south", "east", "west", "down")}
        f["up"] = uv("dark")
        return f
    return {k: uv(patch) for k in ("north", "south", "east", "west", "up", "down")}


def r1(v):
    return round(v, 3)


def cube(origin, size, patch="skin", rotation=None, pivot=None):
    c = {"origin": [r1(x) for x in origin], "size": [r1(x) for x in size], "uv": faces(patch)}
    if rotation:
        c["rotation"] = [r1(x) for x in rotation]
        c["pivot"] = [r1(x) for x in (pivot or origin)]
    return c


def centered(center, size, patch="skin", rotation=None):
    """Kubus yang ditaruh berdasarkan titik tengah; rotasi berporos di tengah."""
    origin = [center[i] - size[i] / 2 for i in range(3)]
    return cube(origin, size, patch, rotation, center if rotation else None)


def align_rotation(d):
    """Rotasi Bedrock [rx, 0, rz] yang membuat sumbu +Y kubus searah vektor d."""
    ln = math.sqrt(sum(x * x for x in d)) or 1
    nx, ny, nz = (x / ln for x in d)
    a = math.asin(max(-1, min(1, nz)))
    c = math.atan2(-nx, ny)
    return [-math.degrees(a), 0, math.degrees(c)]


def crystal(center, height, width, tilt_x, tilt_z, patch="crystal"):
    """Satu batang kristal miring."""
    return centered(center, [width, height, width], patch, [tilt_x, 45, tilt_z])


def write_json(path, data):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(data, f, indent=1)


def geometry(identifier, bones, w=TEX, h=TEX, visible=(8, 6, 2)):
    return {
        "format_version": "1.16.0",
        "minecraft:geometry": [
            {
                "description": {
                    "identifier": identifier,
                    "texture_width": w,
                    "texture_height": h,
                    "visible_bounds_width": visible[0],
                    "visible_bounds_height": visible[1],
                    "visible_bounds_offset": [0, visible[2], 0],
                },
                "bones": bones,
            }
        ],
    }


# ------------------------------------------------------------------ tubuh


def neck_base(i):
    """Pangkal leher di punggung (ruang entity, blok, +Z = depan)."""
    sx, sy, sz = SEATS[i]
    return (sx * 0.4, 4.5, 2.6 + (sz - 2.4) * 0.4)


def body_geo():
    rnd = random.Random(7)
    torso = [
        cube([-34, 36, -64], [68, 40, 64]),  # dada
        cube([-28, 34, -2], [56, 34, 54]),  # pinggul
        cube([-24, 66, -4], [48, 6, 50]),  # punggung membulat
        cube([-26, 30, -58], [52, 8, 104], "dark"),  # perut
        cube([-30, 26, -50], [60, 6, 40], "dark"),
        cube([-40, 62, -84], [80, 18, 54]),  # gundukan leher
        cube([-34, 78, -80], [68, 5, 44], "dark"),
        cube([-44, 44, -62], [12, 30, 42]),  # bahu
        cube([32, 44, -62], [12, 30, 42]),
        cube([-35, 42, -56], [1, 6, 50], "vein"),  # urat menyala di sisi
        cube([34, 42, -56], [1, 6, 50], "vein"),
        cube([-29, 40, 4], [1, 5, 44], "vein"),
        cube([-20, 40, -65], [40, 18, 1], "vein"),  # pelat dada dengan urat menyala
        cube([-14, 58, -65.5], [28, 3, 1], "crystal"),
        cube([28, 40, 4], [1, 5, 44], "vein"),
    ]
    bones = [
        {"name": "root", "pivot": [0, 0, 0]},
        {"name": "torso", "parent": "root", "pivot": [0, 40, 0], "cubes": torso},
    ]
    spikes = []  # gugusan kristal di punggung
    for z in range(-30, 48, 13):
        base_y = 80 if z < 0 else 72
        h = 22 - abs(z - 8) * 0.18
        spikes.append(crystal([0, base_y + h / 2 - 4, z], h, 6, rnd.uniform(-15, 5), rnd.uniform(-10, 10)))
        for side in (-1, 1):
            spikes.append(crystal([side * 9, base_y + h * 0.3 - 4, z + 4], h * 0.55, 4, rnd.uniform(-10, 10), side * rnd.uniform(18, 30)))
    bones.append({"name": "spikes", "parent": "torso", "pivot": [0, 60, 0], "cubes": spikes})

    for name, x, z in (("leg_fl", 32, -40), ("leg_fr", -32, -40), ("leg_bl", 28, 32), ("leg_br", -28, 32)):
        s = 1 if x > 0 else -1
        cx = x + s * 4
        cubes = [
            centered([cx, 38, z], [24, 24, 28]),  # paha
            centered([cx, 18, z - 1], [18, 22, 18]),  # betis
            centered([cx, 3, z - 4], [24, 6, 26], "dark"),  # telapak
            centered([cx, 12, z + 6], [12, 4, 1], "vein"),
        ]
        for k in (-8, 0, 8):
            cubes.append(cube([cx + k - 2, 0, z - 22], [4, 4, 7], "crystal"))  # cakar kristal
        bones.append({"name": name, "parent": "root", "pivot": [x, 48, z], "cubes": cubes})

    # ekor 6 ruas, makin kecil, ujungnya gugusan kristal
    parent, pz, py = "root", 52, 50
    for k in range(6):
        w = 30 - k * 4.4
        ln = 26 - k * 1.5
        name = "tail" if k == 0 else f"tail{k + 1}"
        cubes = [cube([-w / 2, py - w * 0.4, pz], [w, w * 0.8, ln])]
        cubes.append(crystal([0, py + w * 0.4 + 3, pz + ln / 2], 8 - k * 0.6, 3, -20, 0))
        if k == 5:
            for j in range(6):
                ang = j * 60
                cubes.append(crystal([math.cos(math.radians(ang)) * 4, py + math.sin(math.radians(ang)) * 4, pz + ln], 18 - (j % 2) * 6, 5, 50 + rnd.uniform(-10, 10), ang * 0.5 - 45))
        bones.append({"name": name, "parent": parent, "pivot": [0, py, pz], "cubes": cubes})
        parent, pz, py = name, pz + ln, py - 1.5

    for i in range(len(SEATS)):
        bx, by, bz = neck_base(i)
        mx, mz = -bx * 16, -bz * 16
        bones.append({"name": f"stump_{i}", "parent": "root", "pivot": [mx, 82, mz], "cubes": [cube([mx - 7, 80, mz - 7], [14, 7, 14], "flesh")]})
        bones.append({"name": f"burnt_{i}", "parent": "root", "pivot": [mx, 82, mz], "cubes": [cube([mx - 7.5, 80, mz - 7.5], [15, 5, 15], "burnt")]})
    return geometry("geometry.mineadd.hydra", bones, visible=(16, 12, 4))


# ------------------------------------------------------------------ kepala


def bezier(p0, p1, p2, t):
    return [(1 - t) ** 2 * p0[k] + 2 * (1 - t) * t * p1[k] + t * t * p2[k] for k in range(3)]


def head_geo(i):
    sx, sy, sz = SEATS[i]
    bx, by, bz = neck_base(i)
    # titik di ruang model kepala (piksel): asal = seat, depan = -Z
    top = [0.0, 3.0, 5.0]
    base = [-(bx - sx) * 16, (by - sy) * 16 - 6, -(bz - sz) * 16]
    # leher naik dari punggung lalu melengkung ke depan menuju kepala (leher angsa)
    ctrl = [base[0] * 0.75, top[1] - 6, base[2] * 0.8]
    segs = 11
    pts = [bezier(base, ctrl, top, t / segs) for t in range(segs + 1)]
    neck = []
    for k in range(segs):
        a, b = pts[k], pts[k + 1]
        mid = [(a[j] + b[j]) / 2 for j in range(3)]
        d = [b[j] - a[j] for j in range(3)]
        ln = math.sqrt(sum(x * x for x in d))
        w = 14 - 6 * (k / (segs - 1))
        rot = align_rotation(d)
        neck.append(centered(mid, [w, ln * 1.35, w], "vein" if k % 3 == 1 else "skin", rot))
        if k % 2 == 0:  # duri kristal di sisi belakang ruas
            neck.append(centered([mid[0], mid[1] + 1, mid[2] + w / 2 + 1.5], [2.5, 7 - k * 0.3, 2.5], "crystal", [rot[0] + 40, 0, rot[2]]))

    big = 1.6 if i == CORE else 1.35

    def S(v):
        return [x * big for x in v]

    head = [
        cube(S([-6.5, 1, -6]), S([13, 10, 13])),  # tengkorak
        cube(S([-7.5, 9, -9]), S([15, 3, 7]), "dark"),  # alis
        cube(S([-5, 3, -21]), S([10, 6, 16])),  # moncong atas
        cube(S([-4, 6, -24]), S([8, 3, 4])),  # ujung hidung
        cube(S([-3.5, 8.5, -23.5]), S([2, 1, 2]), "glow"),  # lubang hidung
        cube(S([1.5, 8.5, -23.5]), S([2, 1, 2]), "glow"),
        cube(S([-7, 6, -7.5]), S([2.5, 2.5, 3]), "eye"),  # mata
        cube(S([4.5, 6, -7.5]), S([2.5, 2.5, 3]), "eye"),
        cube(S([-4.5, 3, -20]), S([9, 1, 14]), "glow"),  # langit-langit mulut menyala
    ]
    for k in range(3):  # gigi atas
        z = -20 + k * 5
        head.append(cube(S([-4.6, 1, z]), S([1.6, 2.5, 1.6]), "tooth"))
        head.append(cube(S([3, 1, z]), S([1.6, 2.5, 1.6]), "tooth"))
    # mahkota tanduk kristal ke belakang
    horns = [(-4.5, 11, 0, 14, 35, -15), (4.5, 11, 0, 14, 35, 15), (-2, 12, 4, 10, 55, -5), (2, 12, 4, 10, 55, 5), (-7, 7, 2, 7, 70, -40), (7, 7, 2, 7, 70, 40)]
    if i == CORE:
        horns += [(0, 13, -2, 16, 20, 0), (-6, 12, -3, 9, 15, -25), (6, 12, -3, 9, 15, 25)]
    for x, y, z, h, tx, tz in horns:
        head.append(crystal(S([x, y + h / 3, z + h / 3]), h * big, 3 * big, tx, tz))
    jaw = [
        cube(S([-4.5, -2, -20]), S([9, 3, 16]), "dark"),
        cube(S([-4, 1, -19]), S([8, 1, 13]), "glow"),
    ]
    for k in range(2):  # gigi bawah
        z = -19 + k * 6
        jaw.append(cube(S([-4.2, 1, z]), S([1.5, 2.2, 1.5]), "tooth"))
        jaw.append(cube(S([2.7, 1, z]), S([1.5, 2.2, 1.5]), "tooth"))
    bones = [
        {"name": "root", "pivot": [0, 0, 0]},
        {"name": "neck", "parent": "root", "pivot": top, "cubes": neck},
        {"name": "head", "parent": "root", "pivot": [0, 4, 0], "cubes": head},
        {"name": "jaw", "parent": "head", "pivot": S([0, 2, -4]), "rotation": [12, 0, 0], "cubes": jaw},
    ]
    return geometry(f"geometry.mineadd.hydra_head_{i}", bones, visible=(8, 12, -3))


def animations():
    sway = "math.sin(query.life_time * 60 + query.property('mineadd:element') * 51)"
    sway2 = "math.sin(query.life_time * 40 + query.property('mineadd:element') * 37)"
    walk = "math.cos(query.modified_distance_moved * 22) * 26 * query.modified_move_speed"
    return {
        "format_version": "1.8.0",
        "animations": {
            "animation.mineadd.hydra.walk": {"loop": True, "bones": {
                "leg_fl": {"rotation": [walk, 0, 0]},
                "leg_br": {"rotation": [walk, 0, 0]},
                "leg_fr": {"rotation": ["-" + walk, 0, 0]},
                "leg_bl": {"rotation": ["-" + walk, 0, 0]}}},
            "animation.mineadd.hydra.tail": {"loop": True, "bones": {
                "tail": {"rotation": [-6, "math.sin(query.life_time * 45) * 8", 0]},
                "tail2": {"rotation": [5, "math.sin(query.life_time * 45 - 30) * 10", 0]},
                "tail3": {"rotation": [5, "math.sin(query.life_time * 45 - 60) * 12", 0]},
                "tail4": {"rotation": [6, "math.sin(query.life_time * 45 - 90) * 14", 0]},
                "tail5": {"rotation": [6, "math.sin(query.life_time * 45 - 120) * 16", 0]},
                "tail6": {"rotation": [-10, "math.sin(query.life_time * 45 - 150) * 18", 0]}}},
            "animation.mineadd.hydra.idle_body": {"loop": True, "bones": {
                "torso": {"position": [0, "math.sin(query.life_time * 90) * 0.4", 0]}}},
            "animation.mineadd.hydra_head.look": {"loop": True, "bones": {
                "head": {"rotation": ["query.property('mineadd:pitch')", "query.property('mineadd:yaw')", 0]}}},
            "animation.mineadd.hydra_head.idle": {"loop": True, "bones": {
                "neck": {"rotation": [f"{sway} * 2", f"{sway2} * 3", f"{sway2} * 1.5"]},
                "head": {"position": [0, f"{sway} * 0.3", 0]}}},
            "animation.mineadd.hydra_head.cast": {"loop": True, "bones": {
                "jaw": {"rotation": ["query.property('mineadd:cast') * 28", 0, 0]},
                "head": {"rotation": ["query.property('mineadd:cast') * -12", 0, 0], "scale": "1 + query.property('mineadd:cast') * 0.06"}}},
        },
    }


# ------------------------------------------------------------------ tekstur
# Material entity_emissive_alpha: piksel dengan alpha < 255 menyala.
# Makin kecil alpha, makin terang nyalanya. Alpha 255 = tidak menyala.


def clamp(v):
    return max(0, min(255, int(v)))


def facets(rnd, n=9):
    """Titik-titik acak untuk pola bidang kristal (voronoi) di petak 32x32, bisa nyambung di tepi."""
    pts = []
    while len(pts) < n:
        p = (rnd.uniform(0, CELL), rnd.uniform(0, CELL), rnd.uniform(-1, 1))
        ok = all(min(abs(p[0] - q[0]), CELL - abs(p[0] - q[0])) ** 2 + min(abs(p[1] - q[1]), CELL - abs(p[1] - q[1])) ** 2 > 64 for q in pts)
        if ok or rnd.random() < 0.02:
            pts.append(p)
    return pts


def voronoi(pts, x, y):
    best = second = 1e9
    bi = 0
    for i, (px, py, _) in enumerate(pts):
        for ox in (-CELL, 0, CELL):
            for oy in (-CELL, 0, CELL):
                d = (x - px - ox) ** 2 + (y - py - oy) ** 2
                if d < best:
                    second, best, bi = best, d, i
                elif d < second:
                    second = d
    return bi, math.sqrt(second) - math.sqrt(best)


def paint(img, patch, fn):
    x0, y0 = PATCH[patch]
    for y in range(CELL):
        for x in range(CELL):
            img.putpixel((x0 + x, y0 + y), fn(x, y))


def crystal_skin(rnd, base, glow, light=0.0, veins=False, specks=True):
    pts = facets(rnd)

    def f(x, y):
        i, edge = voronoi(pts, x, y)
        shade = pts[i][2] * 14 + light * 30
        # gradasi dalam satu bidang: kiri-atas lebih terang
        shade += (pts[i][0] - x) * 0.4 + (pts[i][1] - y) * 0.5
        if edge < (0.9 if veins else 0.7):
            if veins:
                k = 0.6 + 0.4 * rnd.random()
                return (clamp(glow[0] * k + 30), clamp(glow[1] * k + 20), clamp(glow[2] * k + 30), 40)
            shade += 22  # tepi bidang berkilau
        elif edge < 1.8:
            shade -= 12  # bayangan di sebelah tepi
        shade += rnd.uniform(-4, 4)
        if specks and rnd.random() < 0.012:
            return (clamp(glow[0]), clamp(glow[1]), clamp(glow[2]), 120)
        return (clamp(base[0] + shade), clamp(base[1] + shade), clamp(base[2] + shade * 1.2), 255)

    return f


def crystal_glass(rnd, glow, top=False):
    def f(x, y):
        t = y / CELL if not top else (abs(x - 16) + abs(y - 16)) / 32
        k = 1.15 - t * 0.6
        stripe = ((x + y) % 11 == 0) or ((x - y) % 13 == 0)
        if stripe:
            k += 0.35
        if x in (0, CELL - 1) or y in (0, CELL - 1):
            k -= 0.3
        a = 70 if stripe else 150 - int(t * 40)
        return (clamp(glow[0] * k + 15), clamp(glow[1] * k + 10), clamp(glow[2] * k + 25), a)

    return f


def texture(path, glow, seed):
    rnd = random.Random(seed)
    img = Image.new("RGBA", (TEX, TEX))
    base = (36, 30, 50)
    paint(img, "skin_a", crystal_skin(rnd, base, glow))
    paint(img, "skin_b", crystal_skin(rnd, base, glow, light=-0.2))
    paint(img, "skin_c", crystal_skin(rnd, (40, 30, 54), glow, light=0.1))
    paint(img, "skin_top", crystal_skin(rnd, base, glow, light=0.6))
    paint(img, "dark", crystal_skin(rnd, (24, 20, 32), glow, light=-0.3, specks=False))
    paint(img, "belly", crystal_skin(rnd, (28, 24, 36), glow, light=-0.5, specks=False))
    paint(img, "vein_a", crystal_skin(rnd, base, glow, veins=True))
    paint(img, "vein_b", crystal_skin(rnd, base, glow, light=-0.2, veins=True))
    paint(img, "vein_top", crystal_skin(rnd, base, glow, light=0.5, veins=True))
    paint(img, "crystal", crystal_glass(rnd, glow))
    paint(img, "crystal_top", crystal_glass(rnd, glow, top=True))

    def glow_fn(x, y):
        d = math.hypot(x - 15.5, y - 15.5) / 22
        k = 1.3 - d * 0.5
        return (clamp(glow[0] * k + 60), clamp(glow[1] * k + 60), clamp(glow[2] * k + 60), clamp(d * 60))

    paint(img, "glow", glow_fn)

    def eye(x, y):
        if 13 <= x <= 18 and 4 <= y <= 27:  # pupil vertikal seperti reptil
            return (10, 5, 15, 255)
        return glow_fn(x, y)

    paint(img, "eye", eye)

    def tooth(x, y):
        k = 225 - y * 2.2 - (abs(x - 16) * 0.8) + rnd.uniform(-6, 6)
        return (clamp(k), clamp(k - 4), clamp(k + 8), 255)

    paint(img, "tooth", tooth)
    pts = facets(rnd, 12)

    def flesh(x, y):
        i, edge = voronoi(pts, x, y)
        k = pts[i][2] * 25
        if edge < 1.5:
            return (clamp(90 + k), 10, 25, 255)
        return (clamp(170 + k), clamp(30 + k * 0.3), clamp(50 + k * 0.4), 255)

    paint(img, "flesh", flesh)

    def burnt(x, y):
        i, edge = voronoi(pts, x, y)
        if edge < 1.0:
            return (255, clamp(120 + rnd.uniform(0, 60)), 30, 30)  # retakan bara menyala
        k = pts[i][2] * 8 + rnd.uniform(-5, 5)
        return (clamp(32 + k), clamp(24 + k), clamp(22 + k), 255)

    paint(img, "burnt", burnt)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    img.save(path)


def main():
    body = body_geo()
    write_json(os.path.join(RP, "models", "entity", "hydra.geo.json"), body)
    old = os.path.join(RP, "models", "entity", "hydra_head.geo.json")
    if os.path.exists(old):
        os.remove(old)
    count = sum(len(b.get("cubes", [])) for b in body["minecraft:geometry"][0]["bones"] if not b["name"].startswith(("stump", "burnt")))
    for i in range(len(SEATS)):
        g = head_geo(i)
        count += sum(len(b.get("cubes", [])) for b in g["minecraft:geometry"][0]["bones"])
        write_json(os.path.join(RP, "models", "entity", f"hydra_head_{i}.geo.json"), g)
    write_json(os.path.join(RP, "animations", "hydra.animation.json"), animations())
    texture(os.path.join(RP, "textures", "entity", "hydra", "body.png"), BODY_GLOW, 1)
    for i, (key, rgb) in enumerate(ELEMENTS):
        texture(os.path.join(RP, "textures", "entity", "hydra", f"head_{key}.png"), rgb, 10 + i * 7)
    print(f"geometry + animasi + tekstur dibuat ({count} kubus terlihat)")


if __name__ == "__main__":
    main()
