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
# Skala seluruh hydra (1 = kira-kira sebesar ender dragon). Ganti angka ini lalu jalankan
# gen_assets.py: geometry, animasi, seat, hitbox, dan scripts/scale.js ikut menyesuaikan.
SCALE = 5.0
SEGS = 11  # ruas leher
# Gaya kulit kepala: "kristal" = kristal hitam dengan nyala warna elemen (sesuai gambar referensi Zero),
# "alami" = kulit bersisik per elemen (PALETTE).
STYLE = "kristal"
# Lama charge tiap kepala (tick), sama dengan CHARGE_TICKS di config.js
CHARGE_TICKS = [12, 8, 10, 8, 10, 8, 14]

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
# Tubuh memakai tekstur 256x128: separuh kanan berisi kulit tiap elemen untuk pangkal leher,
# supaya kulit kepala menyambung ke badan.
for _i in range(7):
    PATCH[f"collar_{_i}"] = (128 + (_i % 4) * 32, (_i // 4) * 32)
    PATCH[f"collarc_{_i}"] = (128 + (_i % 4) * 32, 64 + (_i // 4) * 32)
BODY_TEX_W = 256
_variant = [0]
# Kerapatan tekstur (texel per piksel model sebelum diskala). Tiap sisi kubus mengambil potongan
# petak seukuran sisinya, jadi pola sisik tidak melar di kubus besar atau mampat di kubus kecil.
_density = [2.0]
_uvrnd = random.Random(99)
_FACE_DIMS = {"north": (0, 1), "south": (0, 1), "east": (2, 1), "west": (2, 1), "up": (0, 2), "down": (0, 2)}


def faces(patch, size=None):
    """Tiap sisi kubus bisa pakai petak berbeda: atas lebih terang, bawah lebih gelap,
    sisi berganti-ganti varian supaya tidak terlihat berulang."""
    def uv(p, face=None):
        u, v = PATCH[p]
        if size is None or face is None or p in ("eye", "glow"):
            return {"uv": [u, v], "uv_size": [CELL, CELL]}
        a, b = _FACE_DIMS[face]
        w = max(1, min(CELL, round(size[a] * _density[0])))
        h = max(1, min(CELL, round(size[b] * _density[0])))
        ou = _uvrnd.randint(0, CELL - w)
        ov = _uvrnd.randint(0, CELL - h)
        return {"uv": [u + ou, v + ov], "uv_size": [w, h]}

    _variant[0] += 1
    n = _variant[0]
    if patch == "skin":
        sides = ["skin_a", "skin_b", "skin_c"]
        f = {k: uv(sides[(n + i) % 3], k) for i, k in enumerate(("north", "south", "east", "west"))}
        f["up"], f["down"] = uv("skin_top", "up"), uv("belly", "down")
        return f
    if patch == "skinv":  # kulit dengan sebagian sisi berurat menyala (acak, bukan berpola cincin)
        pool = ["skin_a", "skin_b", "skin_c", "vein_a", "skin_a", "vein_b"]
        f = {k: uv(pool[_uvrnd.randrange(len(pool))], k) for k in ("north", "south", "east", "west")}
        f["up"], f["down"] = uv("skin_top", "up"), uv("belly", "down")
        return f
    if patch == "vein":
        f = {k: uv(("vein_a", "vein_b")[(n + i) % 2], k) for i, k in enumerate(("north", "south", "east", "west"))}
        f["up"], f["down"] = uv("vein_top", "up"), uv("belly", "down")
        return f
    if patch == "crystal":
        f = {k: uv("crystal", k) for k in ("north", "south", "east", "west", "down")}
        f["up"] = uv("crystal_top", "up")
        return f
    if patch == "dark":
        f = {k: uv("belly", k) for k in ("north", "south", "east", "west", "down")}
        f["up"] = uv("dark", "up")
        return f
    return {k: uv(patch, k) for k in ("north", "south", "east", "west", "up", "down")}


def r1(v):
    return round(v, 3)


def cube(origin, size, patch="skin", rotation=None, pivot=None):
    c = {"origin": [r1(x) for x in origin], "size": [r1(x) for x in size], "uv": faces(patch, size)}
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


def rounded(c, size, patch="skin", k=0.2, rot=None):
    """Tiga kubus bertumpuk yang meniru bentuk lonjong (sudut-sudutnya terpangkas)."""
    w, h, l = size
    return [
        centered(c, [w, h * (1 - 2 * k), l * (1 - k)], patch, rot),
        centered(c, [w * (1 - 2 * k), h, l * (1 - k)], patch, rot),
        centered(c, [w * (1 - k), h * (1 - k), l], patch, rot),
    ]


def body_geo():
    _density[0] = 0.75
    rnd = random.Random(7)
    torso = []
    # badan lonjong: dada besar dan tinggi, pinggang menyempit, pinggul lebih rendah
    torso += rounded([0, 56, -34], [72, 44, 62])  # dada
    torso += rounded([0, 70, -50], [80, 20, 42])  # gundukan pangkal leher
    torso += rounded([0, 53, -2], [62, 36, 28])  # pinggang
    torso += rounded([0, 51, 26], [58, 34, 46])  # pinggul
    torso += rounded([-38, 54, -40], [16, 30, 34])  # bahu
    torso += rounded([38, 54, -40], [16, 30, 34])
    torso += rounded([-31, 50, 30], [12, 26, 30])  # pangkal paha belakang
    torso += rounded([31, 50, 30], [12, 26, 30])
    # punggung: lempeng menurun dari dada ke pinggul
    for k in range(6):
        z = -24 + k * 12
        y = 78 - k * 1.6
        torso.append(centered([0, y, z], [44 - k * 2.5, 4, 13], "dark", [-6, 0, 0]))
    # perut bersisik terang, lempeng melintang
    for k in range(9):
        z = -56 + k * 11
        wid = 50 - abs(k - 3) * 3
        torso.append(centered([0, 33.5 + abs(k - 3) * 0.5, z], [wid, 3, 10], "belly"))
    # urat menyala mengikuti lengkung sisi badan
    for side in (-1, 1):
        for k in range(7):
            z = -54 + k * 13
            y = 58 - abs(k - 2) * 1.8
            x = side * (36.2 - abs(k - 2) * 1.4 - (5 if k >= 3 else 0))
            torso.append(centered([x, y, z], [1, 2.5, 12], "vein", [0, side * (8 if k >= 3 else 0), side * 8]))
    torso.append(centered([0, 48, -65.2], [36, 20, 1], "vein"))  # pelat dada menyala
    torso.append(centered([0, 59, -65.8], [24, 3, 1], "crystal"))
    torso.append(centered([0, 40, -64], [26, 6, 4], "dark"))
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
        cx = x + s * 6
        front = z < 0
        # paha tebal, sedikit miring (depan ke belakang, belakang ke depan)
        tilt = 12 if front else -14
        thigh = rounded([cx, 40, z], [24, 26, 28], "skin", 0.2, [tilt, 0, s * 4])
        thigh.append(centered([cx + s * 11.5, 42, z], [1, 14, 16], "vein", [tilt, 0, 0]))
        thigh.append(crystal([cx + s * 9, 50, z + 4], 10, 3, 20, s * 40))
        kz = z + (3 if front else -3)
        lower = rounded([cx, 20, kz], [18, 20, 18], "skin", 0.2, [-tilt * 0.8, 0, 0])
        lower.append(centered([cx, 30, kz + (8 if front else -8)], [12, 8, 6], "dark"))  # siku
        lower += rounded([cx, 4.5, z - 4], [24, 9, 26], "dark", 0.25)  # telapak
        for k in (-8, 0, 8):  # jari + cakar kristal
            lower.append(centered([cx + k, 3, z - 18], [6, 6, 8], "skin"))
            lower.append(centered([cx + k, 2, z - 24], [3.5, 3.5, 6], "crystal", [25, 0, 0]))
        lower.append(centered([cx, 4, z + 9], [5, 4, 6], "crystal", [-30, 0, 0]))  # taji belakang
        bones.append({"name": name, "parent": "root", "pivot": [x, 48, z], "cubes": thigh})
        bones.append({"name": name.replace("leg", "knee"), "parent": name, "pivot": [cx, 28, z], "cubes": lower})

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
        # kerah: kulit elemen kepala ini melebar di pangkal leher, ada serpih kristal elemennya
        collar = [centered([mx, 79, mz], [24, 6, 24], f"collar_{i}"), centered([mx, 74, mz], [30, 6, 30], f"collar_{i}")]
        for k in range(4):
            a = math.radians(k * 90 + 45 + i * 13)
            collar.append(crystal([mx + math.cos(a) * 14, 82, mz + math.sin(a) * 14], 10 - k % 2 * 3, 3, math.cos(a) * 35, -math.sin(a) * 35, f"collarc_{i}"))
        collar.append(cube([mx - 1, 62, mz - 1], [2, 12, 2], f"collar_{i}"))
        bones.append({"name": f"collar_{i}", "parent": "torso", "pivot": [mx, 80, mz], "cubes": collar})
        bones.append({"name": f"stump_{i}", "parent": "root", "pivot": [mx, 82, mz], "cubes": [cube([mx - 7, 80, mz - 7], [14, 7, 14], "flesh")]})
        bones.append({"name": f"burnt_{i}", "parent": "root", "pivot": [mx, 82, mz], "cubes": [cube([mx - 7.5, 80, mz - 7.5], [15, 5, 15], "burnt")]})
    return geometry("geometry.mineadd.hydra", bones, w=BODY_TEX_W, visible=(20, 16, 4))


# ------------------------------------------------------------------ kepala


def bezier(p0, p1, p2, t):
    return [(1 - t) ** 2 * p0[k] + 2 * (1 - t) * t * p1[k] + t * t * p2[k] for k in range(3)]


def cubic(p0, p1, p2, p3, t):
    u = 1 - t
    return [u ** 3 * p0[k] + 3 * u * u * t * p1[k] + 3 * u * t * t * p2[k] + t ** 3 * p3[k] for k in range(3)]


def head_geo(i):
    _density[0] = 2.2
    sx, sy, sz = SEATS[i]
    bx, by, bz = neck_base(i)
    # titik di ruang model kepala (piksel): asal = seat, depan = -Z
    top = [0.0, 3.0, 5.0]
    base = [-(bx - sx) * 16, (by - sy) * 16 - 6, -(bz - sz) * 16]
    # leher naik dari punggung lalu melengkung ke depan menuju kepala (leher angsa)
    # kubik: keluar ke samping lebih dulu, naik ke belakang, lalu melengkung maju ke kepala (bentuk S)
    hgt = top[1] - base[1]
    c1 = [base[0] + (top[0] - base[0]) * 0.9, base[1] + hgt * 0.38, base[2] + 10]
    c2 = [top[0] * 1.05, top[1] - hgt * 0.3, top[2] + 22]
    segs = SEGS
    pts = [cubic(base, c1, c2, top, t / segs) for t in range(segs + 1)]
    # Leher = rantai bone neck0..neck10 (tiap ruas anak ruas sebelumnya), supaya bisa
    # melengkung seperti ular. Kepala jadi anak ruas terakhir dan ikut gerak ujung leher.
    neck_bones = []
    for k in range(segs):
        a, b = pts[k], pts[k + 1]
        mid = [(a[j] + b[j]) / 2 for j in range(3)]
        d = [b[j] - a[j] for j in range(3)]
        ln = math.sqrt(sum(x * x for x in d))
        w = 18 - 7 * (k / (segs - 1))  # leher tebal, mengecil ke kepala
        rot = align_rotation(d)
        cubes = [centered(mid, [w, ln * 1.35, w], "skinv", rot)]
        # sendi: bola di titik putar ruas (pivot) menutup celah saat leher menekuk ke arah mana pun
        wj = w * 1.08 if k else w * 1.5
        cubes += rounded(a, [wj, wj, wj], "skinv", 0.22)
        if k == 0:  # pangkal melebar & terbenam di kerah punggung, supaya leher tumbuh dari badan
            cubes += rounded([a[0], a[1] - 4, a[2]], [w * 1.9, 14, w * 1.9], "skinv", 0.25)
        # duri kristal menyala di punggung leher, kiri-kanan bergantian
        side = (-1 if k % 2 else 1) * w * 0.22
        cubes.append(centered([mid[0] + side, mid[1] + 1, mid[2] + w / 2 + 2], [3.5, 10 - k * 0.5, 3.5], "crystal", [rot[0] + 45, 0, rot[2] + side * 2]))
        neck_bones.append({"name": f"neck{k}", "parent": "root" if k == 0 else f"neck{k - 1}", "pivot": [r1(x) for x in a], "cubes": cubes})

    big = 1.9 if i == CORE else 1.6

    def S(v):
        return [x * big for x in v]

    def C(c, sz, patch="skin", rot=None):
        return centered(S(c), S(sz), patch, rot)

    head = rounded(S([0, 6, -0.5]), S([13, 10, 13]), "skin", 0.18)  # tengkorak
    head += rounded(S([0, 4.5, 5.5]), S([10, 9, 8]), "skin", 0.2)  # tengkuk, menutup sambungan leher
    head += [
        C([0, 6, -13.5], [11, 7, 9]),  # pangkal moncong
        C([0, 6.3, -20.5], [8.5, 5.6, 7], "skin", [5, 0, 0]),  # ujung moncong, sedikit menunduk
        C([0, 7.6, -24.3], [6, 2.6, 2.4]),  # ujung hidung
        C([-2, 8.9, -24.6], [1.6, 0.8, 1.2], "glow"),  # lubang hidung
        C([2, 8.9, -24.6], [1.6, 0.8, 1.2], "glow"),
        C([-4.6, 11.2, -6.5], [4, 2.4, 9], "dark", [12, 0, -12]),  # alis menonjol
        C([4.6, 11.2, -6.5], [4, 2.4, 9], "dark", [12, 0, 12]),
        C([-5.8, 7.2, -6], [2.6, 2.6, 3], "eye"),  # mata
        C([5.8, 7.2, -6], [2.6, 2.6, 3], "eye"),
        C([0, 3.4, -13.5], [9, 1, 14], "glow"),  # langit-langit mulut menyala
        C([-7.6, 5.5, -1], [1.6, 9, 7], "crystal", [0, -20, -22]),  # sirip pipi
        C([7.6, 5.5, -1], [1.6, 9, 7], "crystal", [0, 20, 22]),
        C([-7.2, 3, 3], [1.4, 6, 5], "crystal", [0, -30, -30]),
        C([7.2, 3, 3], [1.4, 6, 5], "crystal", [0, 30, 30]),
    ]
    for k in range(4):  # sisik di punggung moncong
        head.append(C([0, 9.6 - k * 0.35, -9 - k * 3.6], [3 - k * 0.4, 1.4, 3], "dark", [10, 0, 0]))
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
        C([0, -0.6, -11], [10, 3.2, 10], "dark"),  # rahang belakang lebar
        C([0, -0.4, -19], [8, 2.8, 8], "dark", [-4, 0, 0]),  # rahang depan menyempit
        C([0, 1.4, -15], [8, 0.8, 14], "glow"),  # dalam mulut menyala
        C([0, -2.2, -21.5], [2, 2, 2.6], "crystal", [30, 0, 0]),  # duri dagu
    ]
    for k in range(2):  # gigi bawah
        z = -19 + k * 6
        jaw.append(cube(S([-4.2, 1, z]), S([1.5, 2.2, 1.5]), "tooth"))
        jaw.append(cube(S([2.7, 1, z]), S([1.5, 2.2, 1.5]), "tooth"))
    bones = [
        {"name": "root", "pivot": [0, 0, 0]},
        *neck_bones,
        {"name": "head", "parent": f"neck{segs - 1}", "pivot": [r1(x) for x in top], "cubes": head},
        {"name": "jaw", "parent": "head", "pivot": S([0, 2, -4]), "rotation": [12, 0, 0], "cubes": jaw},
    ]
    # Entity kepala dipasang di pangkal leher (seat = neck_base), jadi asal model digeser ke sana.
    P = head_shift(i)
    for b in bones:
        b["pivot"] = [r1(b["pivot"][j] - P[j]) for j in range(3)]
        for c in b.get("cubes", []):
            c["origin"] = [r1(c["origin"][j] - P[j]) for j in range(3)]
            if "pivot" in c:
                c["pivot"] = [r1(c["pivot"][j] - P[j]) for j in range(3)]
    return geometry(f"geometry.mineadd.hydra_head_{i}", bones, visible=(26, 26, 4))


def head_shift(i):
    """Pangkal leher dalam ruang model kepala lama (asal = posisi kepala), piksel."""
    sx, sy, sz = SEATS[i]
    bx, by, bz = neck_base(i)
    return [-(bx - sx) * 16, (by - sy) * 16, -(bz - sz) * 16]


T = "query.life_time"
EL = "query.property('mineadd:element')"
BR = "query.life_time * (80 + query.property('mineadd:rage') * 30)"  # fase napas
# Amplop reaksi tubuh dari variable.act_t (detik sejak act dimulai)
ENV_ROAR = "(math.clamp(variable.act_t / 0.35, 0, 1) * (1 - math.clamp((variable.act_t - 1.4) / 0.4, 0, 1)))"
ENV_STOMP = "(math.clamp(variable.act_t / 0.4, 0, 1) * (1 - math.clamp((variable.act_t - 0.45) / 0.08, 0, 1)))"
BOUNCE = "(variable.act_t > 0.53 ? math.sin((variable.act_t - 0.53) * 900) * math.exp(-(variable.act_t - 0.53) * 6) : 0)"
FLINCH = "(math.exp(-variable.act_t * 4) * math.clamp(variable.act_t / 0.05, 0, 1))"
SWEEP = "(variable.act_t < 0.45 ? -math.clamp(variable.act_t / 0.4, 0, 1) : math.clamp(-1 + (variable.act_t - 0.45) / 0.12 * 2, -1, 1) * (1 - math.clamp((variable.act_t - 0.9) / 0.4, 0, 1)))"
FALL = "math.clamp(variable.act_t / 1.6, 0, 1)"
# Skill tubuh (act 6..10). Posisi torso sengaja kecil: kepala menunggang seat entity, bukan bone,
# jadi torso yang naik/turun/miring jauh akan membuat pangkal leher terlihat lepas.
def _seg(a, b, fade_in=0.15, fade_out=0.15):
    return f"(math.clamp((variable.act_t - {a}) / {fade_in}, 0, 1) * (1 - math.clamp((variable.act_t - {b}) / {fade_out}, 0, 1)))"
LEAP_CROUCH = _seg(0, 0.95, 0.7, 0.1)
LEAP_AIR = _seg(1.0, 2.15, 0.15, 0.12)
LEAP_LAND = "(variable.act_t > 2.25 ? math.exp(-(variable.act_t - 2.25) * 3.5) * math.clamp((variable.act_t - 2.25) / 0.06, 0, 1) : 0)"
SPIN = _seg(0, 2.7, 0.3, 0.4)
REAR = _seg(0, 1.8, 0.4, 0.4)
MS_U = "math.mod(variable.act_t, 1.2)"
MS_K = "math.floor(variable.act_t / 1.2)"
MS_ENV = f"(math.clamp({MS_U} / 0.4, 0, 1) * (1 - math.clamp(({MS_U} - 0.45) / 0.08, 0, 1)))"
MS_L = f"({MS_K} != 1 ? 1 : 0)"
MS_R = f"({MS_K} >= 1 ? 1 : 0)"
ARCH = _seg(0, 1.35, 0.3, 0.3)
ARCH_POP = "(variable.act_t > 0.35 ? math.exp(-(variable.act_t - 0.35) * 5) * math.clamp((variable.act_t - 0.35) / 0.05, 0, 1) : 0)"
# Gigitan menukik: rear = ancang-ancang mundur, plunge = turun ke tanah dan bertahan, lalu naik lagi
DIVE_REAR = "(math.clamp(variable.dive_t / 0.25, 0, 1) * (1 - math.clamp((variable.dive_t - 0.25) / 0.2, 0, 1)))"
DIVE_ENV = "(math.clamp((variable.dive_t - 0.25) / 0.35, 0, 1) * (1 - math.clamp((variable.dive_t - 2.6) / 0.6, 0, 1)))"
DIVE_BITE = "(math.clamp((variable.dive_t - 0.5) / 0.1, 0, 1) * (1 - math.clamp((variable.dive_t - 0.75) / 0.15, 0, 1)))"
# Berapa lama hentakan ditahan (detik) setelah sihir keluar, per kepala. Semburan api/air lebih lama.
STRIKE_HOLD = [0.6, 0.25, 0.2, 0.3, 0.3, 0.45, 0.4]

# Sifat gerak tiap kepala. Tiap sumbu: (amplitudo per ruas dalam derajat, kecepatan derajat/detik, jeda fase antar ruas).
# Jeda fase besar = gelombang merambat sepanjang leher (lentur seperti ular); kecil = leher bergerak kaku satu batang.
PERSONA = {
    # pemarah: cepat, gelisah, sesekali menggeram dan menggeleng
    "ignis": {"yaw": (2.0, 120, 22), "pitch": (1.2, 170, 18), "roll": (0.6, 90, 20), "counter": 0.5,
              "head": ["0", "0", f"math.sin({T} * 1500) * 4 * math.pow(math.max(0, math.sin({T} * 40)), 12)"],
              "jaw": f"math.pow(math.max(0, math.sin({T} * 75 + 40)), 8) * 30"},
    # pendendam: dingin, kaku, menatap dengan kepala dimiringkan
    "glacies": {"yaw": (0.5, 30, 8), "pitch": (0.35, 22, 6), "roll": (0, 1, 0), "counter": 0.9,
                "head": ["4", "0", f"math.sin({T} * 18) * 7"], "jaw": "0"},
    # oportunis: kedutan cepat, kepala melirik ke sana-sini secara tiba-tiba
    "fulgur": {"yaw": (0.9, 210, 14), "pitch": (0.6, 260, 12), "roll": (0.4, 240, 10), "counter": 0.3,
               "head": [f"math.sin({T} * 2600) * 0.8", f"math.sin(math.floor({T} * 2.2) * 137.5) * 18", "0"],
               "jaw": f"math.pow(math.max(0, math.sin({T} * 130)), 20) * 18"},
    # penyiksa: meliuk seperti kobra, kepala tetap mengunci sasaran, mendesis
    "venenum": {"yaw": (3.2, 55, 38), "pitch": (0.6, 55, 38), "roll": (0, 1, 0), "counter": 0.85,
                "head": ["0", "0", "0"], "jaw": f"6 + math.sin({T} * 500) * 3"},
    # pelindung: berat, pelan, kepala merunduk berjaga
    "terra": {"yaw": (0.4, 25, 10), "pitch": (0.9, 40, 10), "roll": (0, 1, 0), "counter": 0.6,
              "head": [f"6 + math.sin({T} * 40) * 2", "0", "0"], "jaw": "0"},
    # penyembuh: mengalir seperti rumput laut
    "aqua": {"yaw": (2.2, 45, 30), "pitch": (0.5, 35, 30), "roll": (1.4, 38, 30), "counter": 0.5,
             "head": ["0", "0", f"math.sin({T} * 38 - 200) * 6"], "jaw": f"math.sin({T} * 60) * 3 + 3"},
    # otak: tenang, berwibawa, pandangan selalu datar
    "umbra": {"yaw": (1.0, 22, 20), "pitch": (0.4, 18, 15), "roll": (0, 1, 0), "counter": 1.0,
              "head": ["0", "0", f"math.sin({T} * 15) * 5"], "jaw": "0"},
}

# Gerak merapal: hold = ancang-ancang selama charge (0..1), strike = hentakan saat sihir keluar (0..1).
# neck: (pitch per ruas saat hold, pitch per ruas saat strike); head: (pitch hold, pitch strike); jaw: (hold, strike)
CAST = {
    "ignis": {"neck": (-2.5, 3.5), "head": (-18, 14), "jaw": (22, 34), "shake": f"math.sin({T} * 2200) * 2", "whip": 2.5},
    "glacies": {"neck": (-2.2, 2.8), "head": (-30, 18), "jaw": (26, 30), "shake": "0"},
    "fulgur": {"neck": (-1.2, 3.0), "head": (-10, 12), "jaw": (20, 28), "shake": f"math.sin({T} * 3200) * 4",
               "coil": (1.5, 900, 40)},
    "venenum": {"neck": (-3.0, 5.0), "head": (18, 6), "jaw": (36, 40), "shake": "0", "whip": 3},
    "terra": {"neck": (-3.5, 6.0), "head": (-15, 30), "jaw": (4, 10), "shake": f"math.sin({T} * 700) * 1.5", "whip": 3.2},
    "aqua": {"neck": (-1.5, 3.0), "head": (-12, 10), "jaw": (18, 30), "shake": "0", "coil": (2.5, 360, 30)},
    "umbra": {"neck": (-2.0, 1.5), "head": (-14, -22), "jaw": (24, 45), "shake": f"math.sin({T} * 60) * 8", "grow": 0.12, "whip": 1.5},
}


def _wave(A, f, p, k):
    if A == 0:
        return "0"
    return f"math.sin({T} * {f} - {r1(k * p)}) * {A}"


def _wave_sum(A, f, p):
    """Jumlah gelombang semua ruas = R sin(x - phi). Dipakai untuk menahan arah kepala."""
    re = sum(math.cos(math.radians(k * p)) for k in range(SEGS))
    im = sum(math.sin(math.radians(k * p)) for k in range(SEGS))
    return A * math.hypot(re, im), math.degrees(math.atan2(im, re))


def _counter(axis, cf):
    A, f, p = axis
    if A == 0 or cf == 0:
        return "0"
    R, phi = _wave_sum(A, f, p)
    return f"-math.sin({T} * {f} - {r1(phi)}) * {r1(R * cf)}"


def animations():
    walk_p = f"query.modified_distance_moved * {r1(22 / SCALE)}"
    spd = "query.modified_move_speed"
    anims = {
        # jalan: pasangan kaki diagonal, lutut menekuk saat kaki diangkat, badan naik-turun dan bergoyang
        "animation.mineadd.hydra.walk": {"loop": True, "bones": {
            **{leg: {"rotation": [f"{sgn}math.cos({walk_p}) * 24 * {spd}", 0, 0],
                     "position": [0, f"math.max(0, {sgn}math.sin({walk_p})) * 2.5 * {spd}", 0]}
               for leg, sgn in (("leg_fl", ""), ("leg_br", ""), ("leg_fr", "-"), ("leg_bl", "-"))},
            **{knee: {"rotation": [f"math.max(0, {sgn}math.sin({walk_p})) * 38 * {spd}", 0, 0]}
               for knee, sgn in (("knee_fl", ""), ("knee_br", ""), ("knee_fr", "-"), ("knee_bl", "-"))},
            "torso": {"position": [0, f"math.abs(math.sin({walk_p})) * 1.2 * {spd}", 0],
                      "rotation": [f"math.sin({walk_p} * 2) * 1.2 * {spd}", 0, f"math.sin({walk_p}) * 2.5 * {spd}"]}}},
        "animation.mineadd.hydra.tail": {"loop": True, "bones": {
            name: {"rotation": [pitch, f"math.sin(query.life_time * (45 + 60 * {spd}) - {k * 30}) * {8 + k * 2} * (1 + {spd} * 0.6)", 0]}
            for k, (name, pitch) in enumerate((("tail", -6), ("tail2", 5), ("tail3", 5), ("tail4", 6), ("tail5", 6), ("tail6", -10)))}},
        # napas (lebih cepat kalau rage naik), badan bergoyang menahan beban 7 leher, kaki memindah berat
        "animation.mineadd.hydra.idle_body": {"loop": True, "bones": {
            "torso": {"position": [0, f"math.sin({BR}) * 0.6", 0],
                      "rotation": [f"math.sin({BR}) * 0.8", f"math.sin(query.life_time * 17) * 1.5", f"math.sin(query.life_time * 23) * 1.6"],
                      "scale": [f"1 + math.sin({BR}) * 0.012", f"1 + math.sin({BR}) * 0.02", 1]},
            "spikes": {"scale": f"1 + math.pow(math.max(0, math.sin({BR})), 6) * 0.06 + query.property('mineadd:rage') * 0.02"},
            "leg_fl": {"position": [0, f"math.max(0, math.sin(query.life_time * 23)) * 0.5", 0]},
            "leg_br": {"position": [0, f"math.max(0, -math.sin(query.life_time * 23)) * 0.5", 0]}}},
        # reaksi tubuh, dipicu script lewat property mineadd:act (1 raung, 2 hentak, 3 tersentak)
        "animation.mineadd.hydra.roar": {"loop": True, "bones": {
            "torso": {"rotation": [f"-9 * {ENV_ROAR}", 0, f"math.sin(query.life_time * 1800) * 0.8 * {ENV_ROAR}"], "position": [0, f"2 * {ENV_ROAR}", 0]},
            "leg_fl": {"rotation": [f"-22 * {ENV_ROAR}", 0, 0]}, "leg_fr": {"rotation": [f"-22 * {ENV_ROAR}", 0, 0]},
            "knee_fl": {"rotation": [f"30 * {ENV_ROAR}", 0, 0]}, "knee_fr": {"rotation": [f"30 * {ENV_ROAR}", 0, 0]},
            "tail": {"rotation": [f"-14 * {ENV_ROAR}", 0, 0]}, "tail3": {"rotation": [f"-8 * {ENV_ROAR}", 0, 0]},
            "spikes": {"scale": f"1 + 0.12 * {ENV_ROAR}"}}},
        "animation.mineadd.hydra.stomp": {"loop": True, "bones": {
            "torso": {"rotation": [f"-12 * {ENV_STOMP} + 4 * {BOUNCE}", 0, 0], "position": [0, f"3 * {ENV_STOMP} - 1 * {BOUNCE}", 0]},
            "leg_fl": {"rotation": [f"-38 * {ENV_STOMP}", 0, 0]}, "leg_fr": {"rotation": [f"-38 * {ENV_STOMP}", 0, 0]},
            "knee_fl": {"rotation": [f"45 * {ENV_STOMP}", 0, 0]}, "knee_fr": {"rotation": [f"45 * {ENV_STOMP}", 0, 0]},
            "tail": {"rotation": [f"8 * {ENV_STOMP}", 0, 0]}}},
        # 4 sapuan ekor: ekor ditarik ke satu sisi lalu disabetkan ke sisi lain
        "animation.mineadd.hydra.tail_sweep": {"loop": True, "bones": {
            **{name: {"rotation": [0, f"({SWEEP}) * {14 + k * 4}", 0]} for k, name in enumerate(("tail", "tail2", "tail3", "tail4", "tail5", "tail6"))},
            "torso": {"rotation": [0, f"({SWEEP}) * -4", f"({SWEEP}) * 2"]}}},
        # 5 tumbang: kaki tertekuk, badan ambruk dan miring
        "animation.mineadd.hydra.collapse": {"loop": False, "bones": {
            "torso": {"position": [0, f"-14 * {FALL}", 0], "rotation": [f"6 * {FALL}", 0, f"14 * {FALL}"]},
            **{leg: {"rotation": [f"{a} * {FALL}", 0, f"{b} * {FALL}"]} for leg, a, b in (("leg_fl", -50, -20), ("leg_fr", -50, 20), ("leg_bl", 50, -20), ("leg_br", 50, 20))},
            **{knee: {"rotation": [f"{a} * {FALL}", 0, 0]} for knee, a in (("knee_fl", 80), ("knee_fr", 80), ("knee_bl", -60), ("knee_br", -60))},
            "tail": {"rotation": [f"12 * {FALL}", 0, 0]}, "tail3": {"rotation": [f"8 * {FALL}", 0, 0]}}},
        # 6 Lompatan Bumi: jongkok mengumpulkan tenaga, kaki menjulur di udara, mendarat dengan lutut menekuk
        "animation.mineadd.hydra.leap": {"loop": True, "bones": {
            "torso": {"rotation": [f"7 * {LEAP_CROUCH} - 9 * {LEAP_AIR} + 6 * {LEAP_LAND}", 0, 0],
                      "position": [0, f"-2.5 * {LEAP_CROUCH} - 2.5 * {LEAP_LAND}", 0]},
            "leg_fl": {"rotation": [f"-14 * {LEAP_CROUCH} - 48 * {LEAP_AIR} - 10 * {LEAP_LAND}", 0, f"-6 * {LEAP_LAND}"]},
            "leg_fr": {"rotation": [f"-14 * {LEAP_CROUCH} - 48 * {LEAP_AIR} - 10 * {LEAP_LAND}", 0, f"6 * {LEAP_LAND}"]},
            "knee_fl": {"rotation": [f"38 * {LEAP_CROUCH} + 22 * {LEAP_AIR} + 45 * {LEAP_LAND}", 0, 0]},
            "knee_fr": {"rotation": [f"38 * {LEAP_CROUCH} + 22 * {LEAP_AIR} + 45 * {LEAP_LAND}", 0, 0]},
            "leg_bl": {"rotation": [f"22 * {LEAP_CROUCH} + 42 * {LEAP_AIR} + 18 * {LEAP_LAND}", 0, 0]},
            "leg_br": {"rotation": [f"22 * {LEAP_CROUCH} + 42 * {LEAP_AIR} + 18 * {LEAP_LAND}", 0, 0]},
            "knee_bl": {"rotation": [f"-40 * {LEAP_CROUCH} - 25 * {LEAP_AIR} - 40 * {LEAP_LAND}", 0, 0]},
            "knee_br": {"rotation": [f"-40 * {LEAP_CROUCH} - 25 * {LEAP_AIR} - 40 * {LEAP_LAND}", 0, 0]},
            "tail": {"rotation": [f"-10 * {LEAP_CROUCH} - 16 * {LEAP_AIR} + 10 * {LEAP_LAND}", 0, 0]},
            "tail3": {"rotation": [f"-10 * {LEAP_AIR} + 8 * {LEAP_LAND}", 0, 0]},
            "tail5": {"rotation": [f"-8 * {LEAP_AIR}", 0, 0]},
            "spikes": {"scale": f"1 + 0.1 * {LEAP_CROUCH} + 0.15 * {LEAP_LAND}"}}},
        # 7 Ekor Berputar: badan diputar script (setRotation); di sini ekor terentang lurus dan tertinggal di belakang putaran
        "animation.mineadd.hydra.spin": {"loop": True, "bones": {
            **{name: {"rotation": [f"{-6 if k == 0 else 3} * {SPIN}", f"-{6 + k * 3} * {SPIN}", 0]} for k, name in enumerate(("tail", "tail2", "tail3", "tail4", "tail5", "tail6"))},
            "torso": {"rotation": [0, f"-5 * {SPIN}", f"7 * {SPIN}"], "position": [0, f"-1 * {SPIN}", 0]},
            **{leg: {"rotation": [f"math.sin(variable.act_t * 720 + {ph}) * 18 * {SPIN}", 0, 0],
                     "position": [0, f"math.max(0, math.sin(variable.act_t * 720 + {ph})) * 2 * {SPIN}", 0]}
               for leg, ph in (("leg_fl", 0), ("leg_br", 0), ("leg_fr", 180), ("leg_bl", 180))}}},
        # 8 Raungan Pengusir: kaki depan terangkat tinggi, ekor menegang, duri punggung mekar, badan bergetar
        "animation.mineadd.hydra.rear_roar": {"loop": True, "bones": {
            "torso": {"rotation": [f"-10 * {REAR}", f"math.sin(query.life_time * 2400) * 0.6 * {REAR}", f"math.sin(query.life_time * 1900) * 1.2 * {REAR}"],
                      "position": [0, f"2.5 * {REAR}", 0]},
            "leg_fl": {"rotation": [f"-58 * {REAR}", 0, f"-8 * {REAR}"]}, "leg_fr": {"rotation": [f"-58 * {REAR}", 0, f"8 * {REAR}"]},
            "knee_fl": {"rotation": [f"62 * {REAR}", 0, 0]}, "knee_fr": {"rotation": [f"62 * {REAR}", 0, 0]},
            "leg_bl": {"rotation": [f"16 * {REAR}", 0, 0]}, "leg_br": {"rotation": [f"16 * {REAR}", 0, 0]},
            "knee_bl": {"rotation": [f"-24 * {REAR}", 0, 0]}, "knee_br": {"rotation": [f"-24 * {REAR}", 0, 0]},
            "tail": {"rotation": [f"-22 * {REAR}", f"math.sin(query.life_time * 1500) * 4 * {REAR}", 0]},
            "tail3": {"rotation": [f"-10 * {REAR}", 0, 0]}, "tail5": {"rotation": [f"-8 * {REAR}", 0, 0]},
            "spikes": {"scale": f"1 + 0.25 * {REAR}"}}},
        # 9 Hentakan Beruntun: kiri, kanan, lalu keduanya; badan miring ke kaki yang menghentak
        "animation.mineadd.hydra.stomp_chain": {"loop": True, "bones": {
            "torso": {"rotation": [f"-9 * {MS_ENV} * math.max({MS_L}, {MS_R})", 0, f"5 * {MS_ENV} * ({MS_R} - {MS_L})"],
                      "position": [0, f"2.5 * {MS_ENV} * math.max({MS_L}, {MS_R})", 0]},
            "leg_fl": {"rotation": [f"-44 * {MS_ENV} * {MS_L}", 0, 0]}, "leg_fr": {"rotation": [f"-44 * {MS_ENV} * {MS_R}", 0, 0]},
            "knee_fl": {"rotation": [f"50 * {MS_ENV} * {MS_L}", 0, 0]}, "knee_fr": {"rotation": [f"50 * {MS_ENV} * {MS_R}", 0, 0]},
            "tail": {"rotation": [f"8 * {MS_ENV}", f"10 * {MS_ENV} * ({MS_L} - {MS_R})", 0]}}},
        # 10 Duri Punggung: punggung melengkung, kaki merenggang, duri mekar besar lalu "meletus"
        "animation.mineadd.hydra.spike_arch": {"loop": True, "bones": {
            "torso": {"rotation": [f"6 * {ARCH}", 0, f"math.sin(query.life_time * 2600) * 1.5 * {ARCH_POP}"], "position": [0, f"1.5 * {ARCH}", 0]},
            "spikes": {"scale": f"1 + 0.45 * {ARCH} + 0.25 * {ARCH_POP}"},
            "leg_fl": {"rotation": [0, 0, f"-14 * {ARCH}"]}, "leg_fr": {"rotation": [0, 0, f"14 * {ARCH}"]},
            "leg_bl": {"rotation": [0, 0, f"-12 * {ARCH}"]}, "leg_br": {"rotation": [0, 0, f"12 * {ARCH}"]},
            "knee_fl": {"rotation": [f"20 * {ARCH}", 0, 0]}, "knee_fr": {"rotation": [f"20 * {ARCH}", 0, 0]},
            "tail": {"rotation": [f"-14 * {ARCH}", 0, 0]}, "tail2": {"rotation": [f"-6 * {ARCH}", 0, 0]},
            "tail6": {"rotation": [f"-14 * {ARCH}", f"math.sin(query.life_time * 1700) * 10 * {ARCH}", 0]}}},
        "animation.mineadd.hydra.flinch": {"loop": True, "bones": {
            "torso": {"rotation": [f"4 * {FLINCH}", f"math.sin(variable.act_t * 1300) * 3 * {FLINCH}", f"math.sin(variable.act_t * 1700) * 5 * {FLINCH}"],
                      "position": [f"math.sin(variable.act_t * 2100) * 0.8 * {FLINCH}", f"-1.2 * {FLINCH}", 0]},
            "tail": {"rotation": [0, f"math.sin(variable.act_t * 900) * 18 * {FLINCH}", 0]}}},
        "animation.mineadd.hydra_head.dive": {"loop": True, "bones": {
            "neck0": {"rotation": [f"variable.dive_a * {DIVE_ENV} - 14 * {DIVE_REAR}", 0, 0]},
            "head": {"rotation": [f"-variable.dive_a * 0.62 * {DIVE_ENV} - 20 * {DIVE_REAR}", 0, 0]},
            "jaw": {"rotation": [f"42 * {DIVE_BITE} + 10 * {DIVE_REAR} + 8 * {DIVE_ENV}", 0, 0]}}},
        # menoleh dibagi ke 3 ruas leher terakhir + kepala, supaya sambungan tidak patah
        "animation.mineadd.hydra_head.look": {"loop": True, "bones": {
            **{f"neck{SEGS - 1 - k}": {"rotation": [f"query.property('mineadd:pitch') * {w}", f"query.property('mineadd:yaw') * {w}", 0]}
               for k, w in enumerate((0.25, 0.2, 0.15))},
            "head": {"rotation": ["query.property('mineadd:pitch') * 0.4", "query.property('mineadd:yaw') * 0.4", 0]}}},
    }
    # Gaya rapal skill khusus (property mineadd:style), ditumpuk di atas gerak rapal elemen.
    # Negatif pitch = mendongak. SB = amplop panjang untuk semburan/kanal (sampai ~1,6 dtk setelah sihir keluar).
    SB = "(math.clamp(variable.since / 0.15, 0, 1) * (1 - math.clamp((variable.since - 1.5) / 0.4, 0, 1)))"
    QS = "(variable.since > 0 ? math.exp(-variable.since * 7) * math.clamp(variable.since / 0.04, 0, 1) : 0)"
    styles = {
        1: {**{f"neck{k}": {"rotation": [f"variable.hold * -1.5 + {SB} * 1.2", f"{SB} * math.sin(variable.since * 160) * {1.2 + k * 0.25}", 0]} for k in range(SEGS)},
            "head": {"rotation": [f"variable.hold * -12 + {SB} * 6", f"{SB} * math.sin(variable.since * 160 - 60) * 6", f"{SB} * math.sin(query.life_time * 2200) * 2"]},
            "jaw": {"rotation": [f"variable.hold * 18 + {SB} * 30", 0, 0]}},
        2: {**{f"neck{k}": {"rotation": [f"(variable.hold + variable.strike * 0.6) * -2.6", 0, 0]} for k in range(SEGS)},
            "head": {"rotation": [f"(variable.hold + variable.strike) * -38", f"variable.hold * math.sin(query.life_time * 1800) * 3", f"variable.hold * math.sin(query.life_time * 2400) * 4"]},
            "jaw": {"rotation": [f"variable.hold * 32 + variable.strike * 14", 0, 0]}},
        3: {**{f"neck{k}": {"rotation": [f"variable.hold * -3.2 + variable.strike * 6.5 + {QS} * 2", 0, 0]} for k in range(SEGS)},
            "head": {"rotation": [f"variable.hold * -26 + variable.strike * 34", 0, f"{QS} * math.sin(variable.since * 3000) * 6"]},
            "jaw": {"rotation": [f"variable.hold * 10 + variable.strike * 26", 0, 0]}},
        4: {**{f"neck{k}": {"rotation": [f"variable.hold * -2.4 + {QS} * 5", 0, 0]} for k in range(SEGS)},
            "head": {"rotation": [f"variable.hold * -16 + {QS} * 26", 0, 0]},
            "jaw": {"rotation": [f"variable.hold * 12 + {QS} * 40", 0, 0]}},
        5: {**{f"neck{k}": {"rotation": [f"(variable.hold + {SB}) * math.cos(query.life_time * 260 - {k * 32}) * 2.2",
                                          f"(variable.hold + {SB}) * math.sin(query.life_time * 260 - {k * 32}) * 3", 0]} for k in range(SEGS)},
            "head": {"rotation": [0, 0, f"(variable.hold + {SB}) * math.sin(query.life_time * 260) * 10"]},
            "jaw": {"rotation": [f"(variable.hold + {SB}) * 20", 0, 0]}},
    }
    # skill besar: gerak gaya dipertegas 1,5x supaya terbaca dari jauh
    for n, bones in styles.items():
        for b in bones.values():
            b["rotation"] = [x if x in ("0", 0) else f"({x}) * 1.5" for x in b["rotation"]]
        anims[f"animation.mineadd.hydra_head.style{n}"] = {"loop": True, "bones": bones}
    for key, P in PERSONA.items():
        bones = {}
        for k in range(SEGS):
            bones[f"neck{k}"] = {"rotation": [_wave(*P["pitch"], k), _wave(*P["yaw"], k), _wave(*P["roll"], k)]}
        hx, hy, hz = P["head"]
        bones["head"] = {"rotation": [f"{hx} + {_counter(P['pitch'], P['counter'])}", f"{hy} + {_counter(P['yaw'], P['counter'])}", f"{hz} + {_counter(P['roll'], P['counter'])}"]}
        bones["jaw"] = {"rotation": [P["jaw"], 0, 0]}
        anims[f"animation.mineadd.hydra_head.idle_{key}"] = {"loop": True, "bones": bones}

        C = CAST[key]
        bones = {}
        for k in range(SEGS):
            ry = "0"
            if "coil" in C:
                A, f, p = C["coil"]
                ry = f"variable.hold * math.sin({T} * {f} - {k * p}) * {A}"
            whip = f"variable.whip * math.sin(variable.since * 650 - {k * 35}) * {C.get('whip', 2)}"
            bones[f"neck{k}"] = {"rotation": [f"variable.hold * {r1(C['neck'][0] * 1.3)} + variable.strike * {r1(C['neck'][1] * 1.3)} + {whip}", ry, 0]}
        bones["head"] = {"rotation": [f"variable.hold * {r1(C['head'][0] * 1.3)} + variable.strike * {r1(C['head'][1] * 1.3)} - variable.whip * math.sin(variable.since * 650 - 400) * {C.get('whip', 2) * 4}",
                                      f"variable.hold * {C['shake']} * 0.5", f"variable.hold * {C['shake']}"]}
        if "grow" in C:
            bones["head"]["scale"] = f"1 + variable.strike * {C['grow']}"
        bones["jaw"] = {"rotation": [f"variable.hold * {C['jaw'][0]} + variable.strike * {C['jaw'][1]}", 0, 0]}
        anims[f"animation.mineadd.hydra_head.cast_{key}"] = {"loop": True, "bones": bones}
    return {"format_version": "1.8.0", "animations": anims}


def body_client_entity():
    act = "query.property('mineadd:act')"
    return {"format_version": "1.10.0", "minecraft:client_entity": {"description": {
        "identifier": "mineadd:hydra",
        "materials": {"default": "entity_emissive_alpha"},
        "textures": {"default": "textures/entity/hydra/body"},
        "geometry": {"default": "geometry.mineadd.hydra"},
        "animations": {
            "walk": "animation.mineadd.hydra.walk", "tail": "animation.mineadd.hydra.tail", "breathe": "animation.mineadd.hydra.idle_body",
            "roar": "animation.mineadd.hydra.roar", "stomp": "animation.mineadd.hydra.stomp", "flinch": "animation.mineadd.hydra.flinch",
            "tail_sweep": "animation.mineadd.hydra.tail_sweep", "collapse": "animation.mineadd.hydra.collapse",
            "leap": "animation.mineadd.hydra.leap", "spin": "animation.mineadd.hydra.spin", "rear_roar": "animation.mineadd.hydra.rear_roar",
            "stomp_chain": "animation.mineadd.hydra.stomp_chain", "spike_arch": "animation.mineadd.hydra.spike_arch",
        },
        "scripts": {
            "pre_animation": [f"variable.act_t = {act} == 0 ? 0 : variable.act_t + query.delta_time;"],
            "animate": ["walk", "tail", "breathe", {"roar": f"{act} == 1"}, {"stomp": f"{act} == 2"}, {"flinch": f"{act} == 3"}, {"tail_sweep": f"{act} == 4"}, {"collapse": f"{act} == 5"},
                        {"leap": f"{act} == 6"}, {"spin": f"{act} == 7"}, {"rear_roar": f"{act} == 8"}, {"stomp_chain": f"{act} == 9"}, {"spike_arch": f"{act} == 10"}],
        },
        "render_controllers": ["controller.render.mineadd.hydra"],
        "spawn_egg": {"base_color": "#2f4a33", "overlay_color": "#8a2be2"},
    }}}


def head_client_entity():
    keys = [k for k, _ in ELEMENTS]
    ct = f"{CHARGE_TICKS[-1] / 20}"
    for i in range(len(keys) - 2, -1, -1):
        ct = f"({EL} == {i} ? {CHARGE_TICKS[i] / 20} : {ct})"
    dive_ang = f"{dive_params(len(keys) - 1)[0]}"
    for i in range(len(keys) - 2, -1, -1):
        dive_ang = f"({EL} == {i} ? {dive_params(i)[0]} : {dive_ang})"
    sh = f"{STRIKE_HOLD[-1]}"
    for i in range(len(keys) - 2, -1, -1):
        sh = f"({EL} == {i} ? {STRIKE_HOLD[i]} : {sh})"
    pre = [
        f"variable.ct = {ct};",
        "variable.cast_t = query.property('mineadd:cast') ? variable.cast_t + query.delta_time : 0;",
        "variable.h0 = math.clamp(variable.cast_t / variable.ct, 0, 1);",
        "variable.hold = variable.h0 * variable.h0 * (3 - 2 * variable.h0) * (1 - math.clamp((variable.cast_t - variable.ct) / 0.12, 0, 1));",
        f"variable.sh = {sh};",
        "variable.since = variable.cast_t - variable.ct;",
        "variable.strike = math.clamp(variable.since / 0.1, 0, 1) * (1 - math.clamp((variable.since - variable.sh) / 0.45, 0, 1));",
        "variable.whip = variable.since > 0 ? math.exp(-variable.since * 3.5) : 0;",
        "variable.dive_t = query.property('mineadd:dive') ? variable.dive_t + query.delta_time : 0;",
        f"variable.dive_a = {dive_ang};",
    ]
    anims = {"look": "animation.mineadd.hydra_head.look", "dive": "animation.mineadd.hydra_head.dive",
             **{f"style{n}": f"animation.mineadd.hydra_head.style{n}" for n in range(1, 6)}}
    animate = ["look", {"dive": "query.property('mineadd:dive')"},
               *[{f"style{n}": f"query.property('mineadd:style') == {n}"} for n in range(1, 6)]]
    for i, k in enumerate(keys):
        anims[f"idle_{k}"] = f"animation.mineadd.hydra_head.idle_{k}"
        anims[f"cast_{k}"] = f"animation.mineadd.hydra_head.cast_{k}"
        animate.append({f"idle_{k}": f"{EL} == {i}"})
        animate.append({f"cast_{k}": f"{EL} == {i}"})
    return {"format_version": "1.10.0", "minecraft:client_entity": {"description": {
        "identifier": "mineadd:hydra_head",
        "materials": {"default": "entity_emissive_alpha"},
        "textures": {k: f"textures/entity/hydra/head_{k}" for k in keys},
        "geometry": {f"g{i}": f"geometry.mineadd.hydra_head_{i}" for i in range(len(keys))},
        "animations": anims,
        "scripts": {"pre_animation": pre, "animate": animate},
        "render_controllers": ["controller.render.mineadd.hydra_head"],
    }}}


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


# ------------------------------------------------------------------ tema tekstur per elemen
# Tiap kepala punya kulit sendiri, bukan cuma beda warna urat.


def vnoise(rnd, n=8):
    """Value noise yang nyambung di tepi petak (tileable). Mengembalikan f(x, y) -> 0..1."""
    g = [[rnd.random() for _ in range(n)] for _ in range(n)]
    s = CELL / n

    def f(x, y):
        gx, gy = x / s, y / s
        x0, y0 = int(gx) % n, int(gy) % n
        x1, y1 = (x0 + 1) % n, (y0 + 1) % n
        tx, ty = gx - int(gx), gy - int(gy)
        tx, ty = tx * tx * (3 - 2 * tx), ty * ty * (3 - 2 * ty)
        a = g[y0][x0] + (g[y0][x1] - g[y0][x0]) * tx
        b = g[y1][x0] + (g[y1][x1] - g[y1][x0]) * tx
        return a + (b - a) * ty

    return f


def fbm(rnd):
    layers = [(vnoise(rnd, 4), 0.55), (vnoise(rnd, 8), 0.3), (vnoise(rnd, 16), 0.15)]
    return lambda x, y: sum(f(x, y) * w for f, w in layers)


def shade(c, k):
    return (clamp(c[0] * k), clamp(c[1] * k), clamp(c[2] * k))


def mix(a, b, t):
    return tuple(a[i] + (b[i] - a[i]) * t for i in range(3))


def scale_cells(rnd, cols, rows, jitter=0.35):
    """Titik pusat sisik pada grid berselang-seling yang diacak sedikit (nyambung di tepi petak)."""
    pts = []
    cw, ch = CELL / cols, CELL / rows
    for r in range(rows):
        for c in range(cols):
            ox = 0.5 if r % 2 else 0.0
            pts.append(((c + ox + 0.5 + rnd.uniform(-jitter, jitter)) * cw % CELL,
                        (r + 0.5 + rnd.uniform(-jitter, jitter)) * ch % CELL,
                        rnd.uniform(-1, 1)))
    return pts, cw, ch


def scale_at(pts, cw, ch, x, y):
    """Sisik terdekat (jarak diperpipih supaya sisik melebar), jarak ke tepi, dan posisi relatif di dalam sisik."""
    best = second = 1e9
    bi, bdx, bdy = 0, 0.0, 0.0
    for i, (px, py, _) in enumerate(pts):
        for ox in (-CELL, 0, CELL):
            for oy in (-CELL, 0, CELL):
                dx = (x - px - ox) / cw
                dy = (y - py - oy) / ch
                # sisik bertumpuk: bagian bawah sisik "menindih" sisik di bawahnya
                d = dx * dx + (dy * 1.15 if dy > 0 else dy * 0.85) ** 2
                if d < best:
                    second, best, bi, bdx, bdy = best, d, i, dx, dy
                elif d < second:
                    second = d
    return bi, math.sqrt(second) - math.sqrt(best), bdx, bdy


# palet: punggung (gelap), sisi, perut (terang), warna celah antar sisik
PALETTE = {
    "ignis":   {"back": (52, 24, 20), "side": (96, 38, 24), "belly": (150, 92, 52), "gap": (24, 10, 8), "cols": 5, "rows": 7},
    "glacies": {"back": (92, 124, 150), "side": (138, 170, 192), "belly": (205, 222, 232), "gap": (52, 70, 92), "cols": 6, "rows": 8},
    "fulgur":  {"back": (34, 36, 58), "side": (58, 62, 92), "belly": (150, 140, 104), "gap": (16, 16, 28), "cols": 6, "rows": 8},
    "venenum": {"back": (26, 46, 24), "side": (54, 86, 38), "belly": (150, 150, 82), "gap": (12, 20, 10), "cols": 6, "rows": 8},
    "terra":   {"back": (70, 56, 40), "side": (104, 84, 58), "belly": (150, 128, 96), "gap": (34, 26, 18), "cols": 4, "rows": 5},
    "aqua":    {"back": (18, 70, 92), "side": (34, 118, 132), "belly": (170, 210, 200), "gap": (8, 34, 48), "cols": 7, "rows": 9},
}


def theme_skin(theme, rnd, glow, light=0.0, veins=False, belly=False):
    """Kulit bersisik alami. light: -0.5 (bawah) .. 0.6 (atas). veins: celah sisik menyala (bagian urat)."""
    if theme not in PALETTE:  # umbra, tubuh, dan gaya "kristal": kristal gelap, kepala lain sedikit diwarnai elemennya
        base = (36, 30, 50) if theme == "umbra" else tuple(int(v) for v in mix((30, 26, 40), glow, 0.1))
        return crystal_skin(rnd, base, glow, light=light, veins=veins)
    P = PALETTE[theme]
    n = fbm(rnd)
    mott = fbm(rnd)
    if belly:
        # perut: lempeng melintang yang lebar dan terang
        def fb(x, y):
            row = y % 8
            v = n(x, y)
            base = mix(P["belly"], P["side"], 0.25 + v * 0.3)
            if row == 0:
                return shade(P["gap"], 1.4) + (255,)
            k = 1.08 - row * 0.035 + (v - 0.5) * 0.15
            return shade(base, k) + (255,)
        return fb
    pts, cw, ch = scale_cells(rnd, P["cols"], P["rows"])
    # warna dasar: atas = punggung gelap, makin ke bawah makin ke warna sisi
    t_side = max(0.0, min(1.0, 0.55 - light * 0.9))
    base = mix(P["back"], P["side"], t_side)
    # Terra: sebagian sisik berupa lempeng batu
    stone = [rnd.random() < 0.45 for _ in pts] if theme == "terra" else [False] * len(pts)
    bolts = []
    if theme == "fulgur" and veins:
        for _ in range(2):
            x0 = rnd.uniform(0, CELL)
            seg = []
            for yy in range(0, CELL + 6, 6):
                x0 += rnd.uniform(-5, 5)
                seg.append((x0 % CELL, yy))
            bolts.append(seg)

    def near_bolt(x, y):
        best = 9
        for b in bolts:
            for (ax, ay), (bx, by) in zip(b, b[1:]):
                if abs(ax - bx) > 12:
                    continue
                vx, vy = bx - ax, by - ay
                u = max(0, min(1, ((x - ax) * vx + (y - ay) * vy) / (vx * vx + vy * vy or 1)))
                best = min(best, math.hypot(x - ax - vx * u, y - ay - vy * u))
        return best

    def f(x, y):
        i, edge, dx, dy = scale_at(pts, cw, ch, x, y)
        v = n(x, y)
        m = mott(x, y)
        gap = edge < 0.16
        if bolts and near_bolt(x, y) < 0.9:
            return (255, 245, 190, 40)
        if gap:
            if veins and theme in ("ignis", "terra", "glacies", "aqua") and m > 0.45:
                hot = 0.6 + 0.3 * v
                return (clamp(glow[0] * hot + 10), clamp(glow[1] * hot + 5), clamp(glow[2] * hot), 150)
            return shade(mix(base, P["gap"], 0.65), 0.9 + v * 0.3) + (255,)
        c = base
        if stone[i]:
            g = 88 + pts[i][2] * 18
            c = (g, g * 0.96, g * 0.9)
        # belang/bercak alami dari noise (bukan pola teratur)
        if theme == "venenum" and m > 0.56:
            c = mix(c, (12, 18, 10), 0.65)
        if theme == "ignis" and m > 0.6:
            c = mix(c, (20, 14, 14), 0.6)
        if theme == "fulgur" and m > 0.58:
            c = mix(c, (80, 84, 120), 0.5)
        if theme == "aqua" and m > 0.6:
            c = mix(c, (10, 40, 60), 0.5)
        # tiap sisik membulat: atas terang, bawah gelap, tepi bawah paling gelap (bayangan tumpukan)
        k = 1.0 + pts[i][2] * 0.07 + (v - 0.5) * 0.18
        k += -dy * 0.35
        if edge < 0.32 and dy > 0:
            k -= 0.18
        if dx * dx + (dy + 0.25) ** 2 < 0.04:  # kilau kecil di puncak sisik
            k += 0.22 if theme in ("aqua", "glacies", "fulgur") else 0.1
        k *= 1 + light * 0.3
        rgb = shade(c, k)
        if theme == "glacies" and light > 0.3 and m > 0.52:  # bunga es / salju tipis
            rgb = mix(rgb, (236, 244, 252), min(1, (m - 0.52) * 5))
        if theme == "terra" and light > 0.2 and m > 0.6 and not stone[i]:  # lumut di bagian atas
            rgb = mix(rgb, (66, 96, 40), min(1, (m - 0.6) * 5))
        if theme == "venenum" and veins and m < 0.3 and dy < 0:  # bintik racun hanya di bagian urat
            return (clamp(glow[0] * 0.8 + 30), clamp(glow[1]), clamp(glow[2] * 0.4), 90)
        return (clamp(rgb[0]), clamp(rgb[1]), clamp(rgb[2]), 255)

    return f


def theme_horn(theme, rnd, glow, top=False):
    """Tanduk/sirip: gradasi pangkal gelap ke ujung terang dengan guratan memanjang, bukan pola kotak-kotak."""
    n = fbm(rnd)
    streak = [rnd.uniform(-1, 1) for _ in range(CELL)]
    if theme == "terra":
        lo, hi = (70, 64, 56), (150, 142, 128)
    elif theme == "ignis":
        lo, hi = (30, 18, 18), (90, 50, 36)
    elif theme == "umbra" or theme not in PALETTE:
        lo, hi = shade(glow, 0.35), shade(glow, 1.0)
    else:
        lo = mix(PALETTE[theme]["back"], (20, 20, 24), 0.4)
        hi = mix(PALETTE[theme]["belly"], glow, 0.35)

    def f(x, y):
        t = 1 - y / (CELL - 1) if not top else 1 - (abs(x - 15.5) + abs(y - 15.5)) / 31
        v = n(x, y)
        c = mix(lo, hi, max(0, min(1, t * 0.85 + (v - 0.5) * 0.3)))
        k = 1 + streak[x] * 0.08 + (0.12 if x < 6 else (-0.12 if x > 25 else 0))
        rgb = shade(c, k)
        if theme == "ignis" and t > 0.82:
            return (255, clamp(140 + v * 80), 50, 60)  # ujung membara
        if theme in ("glacies", "aqua", "fulgur", "venenum", "umbra") or theme not in PALETTE:
            if t > 0.86:
                return (clamp(rgb[0] + 30), clamp(rgb[1] + 30), clamp(rgb[2] + 30), 120)  # ujung sedikit berpendar
        return (clamp(rgb[0]), clamp(rgb[1]), clamp(rgb[2]), 255)

    return f


def texture(path, glow, seed, theme="umbra"):
    rnd = random.Random(seed)
    img = Image.new("RGBA", (TEX, TEX))
    sk = lambda **kw: theme_skin(theme, rnd, glow, **kw)  # noqa: E731
    paint(img, "skin_a", sk())
    paint(img, "skin_b", sk(light=-0.2))
    paint(img, "skin_c", sk(light=0.1))
    paint(img, "skin_top", sk(light=0.6))
    paint(img, "dark", sk(light=-0.5))
    paint(img, "belly", sk(light=-0.4, belly=True))
    paint(img, "vein_a", sk(veins=True))
    paint(img, "vein_b", sk(light=-0.2, veins=True))
    paint(img, "vein_top", sk(light=0.5, veins=True))
    paint(img, "crystal", theme_horn(theme, rnd, glow))
    paint(img, "crystal_top", theme_horn(theme, rnd, glow, top=True))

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
            return (clamp(60 + k), 12, 22, 255)
        return (clamp(125 + k), clamp(30 + k * 0.3), clamp(42 + k * 0.4), 255)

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


def scale_geo(geo, S):
    g = geo["minecraft:geometry"][0]
    d = g["description"]
    d["visible_bounds_width"] = r1(d["visible_bounds_width"] * S)
    d["visible_bounds_height"] = r1(d["visible_bounds_height"] * S)
    d["visible_bounds_offset"] = [r1(x * S) for x in d["visible_bounds_offset"]]
    for b in g["bones"]:
        if "pivot" in b:
            b["pivot"] = [r1(x * S) for x in b["pivot"]]
        for c in b.get("cubes", []):
            for k in ("origin", "size", "pivot"):
                if k in c:
                    c[k] = [r1(x * S) for x in c[k]]
    return geo


def scale_anims(anims, S):
    for a in anims["animations"].values():
        for ch in a.get("bones", {}).values():
            if "position" in ch:
                ch["position"] = [e if e in (0, "0") else f"({e}) * {S}" for e in ch["position"]]
    return anims


# ------------------------------------------------------------------ gigitan menukik
# Saat menggigit, seluruh leher diputar di pangkalnya (neck0) sampai kepala hampir menyentuh tanah
# di depan dada. Sudut dan titik jatuhnya dihitung di sini supaya animasi dan script (titik lemah,
# area gigitan) memakai angka yang sama.
DIVE_TICKS = 64  # lama property mineadd:dive menyala (3,2 detik)


def dive_params(i):
    sx, sy, sz = SEATS[i]
    bx, by, bz = neck_base(i)
    base = [-(bx - sx) * 16, (by - sy) * 16 - 6, -(bz - sz) * 16]
    big = 1.9 if i == CORE else 1.6
    head = [0.0, 6 * big, -8 * big]  # kira-kira tengah kepala (piksel, ruang model)
    ry, rz = head[1] - base[1], head[2] - base[2]
    best = None
    for k in range(0, 300):
        th = k * 0.5
        a = math.radians(-th)
        y = ry * math.cos(a) - rz * math.sin(a)
        z = ry * math.sin(a) + rz * math.cos(a)
        h = sy + (base[1] + y) / 16
        if best is None or abs(h - 0.9) < abs(best[1] - 0.9):
            best = (th, h, base[0] + (head[0] - base[0]), base[1] + y, base[2] + z)
        if h <= 0.9:
            break
    th, h, px, py, pz = best
    local = (sx - px / 16, sy + py / 16, sz - pz / 16)  # ruang entity tubuh, +Z depan
    return r1(th), local


def write_dive_js(S):
    BP = os.path.join(ROOT, "behavior_pack")
    rows = []
    for i in range(len(SEATS)):
        _, (x, y, z) = dive_params(i)
        rows.append(f"  {{ x: {r1(x * S)}, y: {r1(y * S)}, z: {r1(z * S)} }},")
    with open(os.path.join(BP, "scripts", "dive.js"), "w", encoding="utf-8") as f:
        f.write("// Dibuat oleh tools/gen_assets.py. Titik jatuh kepala saat menggigit (ruang tubuh, blok).\n")
        f.write(f"export const DIVE_TICKS = {DIVE_TICKS};\nexport const DIVE = [\n" + "\n".join(rows) + "\n];\n")


def write_weakpoint(S):
    """Titik lemah tak terlihat di tempat kepala menukik. Kerusakan ke sini diteruskan ke kepalanya."""
    BP = os.path.join(ROOT, "behavior_pack")
    write_json(os.path.join(BP, "entities", "hydra_weakpoint.json"), {"format_version": "1.21.0", "minecraft:entity": {
        "description": {"identifier": "mineadd:hydra_weakpoint", "is_spawnable": False, "is_summonable": True, "is_experimental": False},
        "components": {
            "minecraft:type_family": {"family": ["mineadd_hydra", "mineadd_weakpoint", "inanimate"]},
            "minecraft:health": {"value": 1000, "max": 1000},
            "minecraft:collision_box": {"width": 1.0, "height": 1.0},
            "minecraft:custom_hit_test": {"hitboxes": [{"width": r1(1.9 * S), "height": r1(1.7 * S), "pivot": [0, r1(0.85 * S), 0]}]},
            "minecraft:physics": {"has_gravity": False, "has_collision": False},
            "minecraft:pushable": {"is_pushable": False, "is_pushable_by_piston": False},
            "minecraft:knockback_resistance": {"value": 1.0},
            "minecraft:damage_sensitivity": {"triggers": [{"cause": "fall", "deals_damage": "no"}, {"cause": "suffocation", "deals_damage": "no"}]},
            "minecraft:fire_immune": {},
            "minecraft:persistent": {},
            "minecraft:nameable": {"always_show": False},
        }}})
    RPd = os.path.join(ROOT, "resource_pack")
    write_json(os.path.join(RPd, "entity", "hydra_weakpoint.entity.json"), {"format_version": "1.10.0", "minecraft:client_entity": {"description": {
        "identifier": "mineadd:hydra_weakpoint",
        "materials": {"default": "entity_alphatest"},
        "textures": {"default": "textures/entity/hydra/body"},
        "geometry": {"default": "geometry.mineadd.empty"},
        "render_controllers": ["controller.render.default"]}}})
    write_json(os.path.join(RPd, "models", "entity", "empty.geo.json"), {"format_version": "1.16.0", "minecraft:geometry": [{
        "description": {"identifier": "geometry.mineadd.empty", "texture_width": 16, "texture_height": 16},
        "bones": [{"name": "root", "pivot": [0, 0, 0]}]}]})


def head_hit_pivot(i, S):
    """Pivot hitbox kepala relatif ke pangkal leher (entity), blok; +X kiri, +Z depan seperti seat."""
    sx, sy, sz = SEATS[i]
    bx, by, bz = neck_base(i)
    return [r1((sx - bx) * S), r1((sy - by + 0.8) * S), r1((sz - bz + 0.6) * S)]


def patch_behavior(S):
    """Seat, hitbox, dan scale.js mengikuti SCALE."""
    BP = os.path.join(ROOT, "behavior_pack")
    p = os.path.join(BP, "entities", "hydra.json")
    d = json.load(open(p, encoding="utf-8"))
    c = d["minecraft:entity"]["components"]
    # Kotak tabrakan sengaja kecil supaya pathfinding tetap jalan (entity selebar 20 blok tidak
    # bisa mencari jalan). Area kena pukul/panah memakai custom_hit_test yang mengikuti ukuran model.
    c["minecraft:collision_box"] = {"width": r1(min(4.0 * S, 6.0)), "height": r1(min(4.6 * S, 9.0))}
    c["minecraft:custom_hit_test"] = {"hitboxes": [
        {"width": r1(5.0 * S), "height": r1(5.8 * S), "pivot": [0, r1(2.9 * S), r1(2.4 * S)]},
        {"width": r1(4.4 * S), "height": r1(5.2 * S), "pivot": [0, r1(2.6 * S), r1(-2.0 * S)]},
        {"width": r1(2.0 * S), "height": r1(2.0 * S), "pivot": [0, r1(3.0 * S), r1(-7.0 * S)]},
    ]}
    # langkah besar: naik bukit kecil tanpa melompat
    step = r1(min(0.5625 * S, 3.0))
    c["minecraft:variable_max_auto_step"] = {"base_value": step, "controlled_value": step, "jump_prevented_value": step}
    d["minecraft:entity"]["description"]["properties"]["mineadd:act"] = {"type": "int", "range": [0, 10], "default": 0, "client_sync": True}
    for i, seat in enumerate(c["minecraft:rideable"]["seats"]):
        seat["position"] = [r1(x * S) for x in neck_base(i)]  # kepala dipasang di pangkal leher
    write_json(p, d)
    p = os.path.join(BP, "entities", "hydra_head.json")
    d = json.load(open(p, encoding="utf-8"))
    d["minecraft:entity"]["components"]["minecraft:collision_box"] = {"width": r1(min(1.6 * S, 6.0)), "height": r1(min(1.6 * S, 6.0))}
    # Hitbox tiap kepala beda tempat (relatif ke pangkal lehernya), jadi dipasang lewat component group
    # mineadd:hit_<slot> yang dipicu script saat kepala dibuat.
    E = d["minecraft:entity"]
    E["components"]["minecraft:custom_hit_test"] = {"hitboxes": [
        {"width": r1(2.3 * S), "height": r1(1.9 * S), "pivot": head_hit_pivot(0, S)}]}
    for i in range(len(SEATS)):
        E["component_groups"][f"mineadd:hit_{i}"] = {"minecraft:custom_hit_test": {"hitboxes": [
            {"width": r1(2.3 * S), "height": r1(1.9 * S), "pivot": head_hit_pivot(i, S)}]}}
        E["events"][f"mineadd:hit_{i}"] = {"add": {"component_groups": [f"mineadd:hit_{i}"]}}
    d["minecraft:entity"]["description"]["properties"]["mineadd:dive"] = {"type": "bool", "default": False, "client_sync": True}
    d["minecraft:entity"]["description"]["properties"]["mineadd:style"] = {"type": "int", "range": [0, 5], "default": 0, "client_sync": True}
    write_json(p, d)
    write_weakpoint(S)
    write_dive_js(S)
    with open(os.path.join(BP, "scripts", "scale.js"), "w", encoding="utf-8") as f:
        f.write(f"// Dibuat oleh tools/gen_assets.py dari SCALE. Jangan diubah manual.\nexport const SCALE = {S};\n")


def main():
    body = body_geo()
    scale_geo(body, SCALE)
    write_json(os.path.join(RP, "models", "entity", "hydra.geo.json"), body)
    patch_behavior(SCALE)
    old = os.path.join(RP, "models", "entity", "hydra_head.geo.json")
    if os.path.exists(old):
        os.remove(old)
    count = sum(len(b.get("cubes", [])) for b in body["minecraft:geometry"][0]["bones"] if not b["name"].startswith(("stump", "burnt")))
    for i in range(len(SEATS)):
        g = scale_geo(head_geo(i), SCALE)
        count += sum(len(b.get("cubes", [])) for b in g["minecraft:geometry"][0]["bones"])
        write_json(os.path.join(RP, "models", "entity", f"hydra_head_{i}.geo.json"), g)
    write_json(os.path.join(RP, "animations", "hydra.animation.json"), scale_anims(animations(), SCALE))
    write_json(os.path.join(RP, "entity", "hydra_head.entity.json"), head_client_entity())
    write_json(os.path.join(RP, "entity", "hydra.entity.json"), body_client_entity())
    body_png = os.path.join(RP, "textures", "entity", "hydra", "body.png")
    texture(body_png, BODY_GLOW, 1)
    small = Image.open(body_png)
    img = Image.new("RGBA", (BODY_TEX_W, TEX))
    img.paste(small, (0, 0))
    for i, (key, rgb) in enumerate(ELEMENTS):
        rnd = random.Random(500 + i)
        tk = key if STYLE == "alami" or key == "umbra" else "kristal"
        paint(img, f"collar_{i}", theme_skin(tk, rnd, rgb, light=0.2, veins=True))
        paint(img, f"collarc_{i}", theme_horn(tk, rnd, rgb))
    img.save(body_png)
    for i, (key, rgb) in enumerate(ELEMENTS):
        texture(os.path.join(RP, "textures", "entity", "hydra", f"head_{key}.png"), rgb, 10 + i * 7, key if STYLE == "alami" or key == "umbra" else "kristal")
    print(f"geometry + animasi + tekstur dibuat ({count} kubus terlihat)")


if __name__ == "__main__":
    main()
