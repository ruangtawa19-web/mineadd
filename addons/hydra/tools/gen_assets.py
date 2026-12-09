"""Generator model (geometry) dan tekstur placeholder untuk Hydra.

Jalankan: python3 tools/gen_assets.py  (dari folder addons/hydra)
Hasilnya ditimpa setiap kali dijalankan. Kalau nanti model sudah dibuat ulang
di Blockbench, berhenti pakai script ini untuk file yang sudah diganti.

Catatan arah: di file geometry, depan model = -Z. Seat di entity tubuh memakai
+Z = depan, dan X-nya terbalik dibanding model. Karena itu posisi leher di sini
memakai (-seat.x, -seat.z).
"""
import json
import os
import random

from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.abspath(os.path.join(HERE, ".."))
RP = os.path.join(ROOT, "resource_pack")

# Harus sama dengan SEATS di behavior_pack/scripts/config.js
SEATS = [
    (-3.4, 5.0, 2.4),
    (3.4, 5.0, 2.4),
    (-2.4, 5.8, 3.4),
    (2.4, 5.8, 3.4),
    (-1.2, 6.4, 4.2),
    (1.2, 6.4, 4.2),
    (0.0, 7.4, 3.6),
]

# Warna elemen (sama urutannya dengan HEADS di config.js)
ELEMENTS = [
    ("ignis", (200, 70, 20)),
    ("glacies", (120, 190, 235)),
    ("fulgur", (220, 200, 50)),
    ("venenum", (80, 170, 50)),
    ("terra", (120, 85, 50)),
    ("aqua", (40, 140, 160)),
    ("umbra", (90, 40, 140)),
]

# Petak UV (16x16) di tekstur 64x64
PATCH = {
    "scale": (0, 0),
    "belly": (16, 0),
    "bone": (32, 0),
    "eye": (48, 0),
    "flesh": (0, 16),
    "burnt": (16, 16),
}


def faces(patch):
    u, v = PATCH[patch]
    f = {"uv": [u, v], "uv_size": [16, 16]}
    return {k: dict(f) for k in ("north", "south", "east", "west", "up", "down")}


def cube(origin, size, patch="scale", rotation=None, pivot=None):
    c = {"origin": origin, "size": size, "uv": faces(patch)}
    if rotation:
        c["rotation"] = rotation
        c["pivot"] = pivot or origin
    return c


def write_json(path, data):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(data, f, indent=1)


def geometry(identifier, bones, w=64, h=64, visible=(8, 6, 2)):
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


def body_geo():
    bones = [
        {"name": "root", "pivot": [0, 0, 0]},
        {
            "name": "torso",
            "parent": "root",
            "pivot": [0, 40, 0],
            "cubes": [
                cube([-32, 20, -72], [64, 44, 136]),
                cube([-26, 16, -60], [52, 6, 110], "belly"),
                cube([-4, 64, -56], [8, 8, 100], "bone"),  # sirip punggung
            ],
        },
    ]
    for name, x, z in (("leg_fl", 26, -48), ("leg_fr", -26, -48), ("leg_bl", 26, 40), ("leg_br", -26, 40)):
        bones.append(
            {
                "name": name,
                "parent": "root",
                "pivot": [x, 28, z],
                "cubes": [cube([x - 9, 0, z - 9], [18, 28, 18]), cube([x - 10, 0, z - 13], [20, 4, 6], "bone")],
            }
        )
    bones.append({"name": "tail", "parent": "root", "pivot": [0, 40, 64], "cubes": [cube([-14, 30, 64], [28, 22, 36])]})
    bones.append({"name": "tail2", "parent": "tail", "pivot": [0, 38, 100], "cubes": [cube([-9, 32, 100], [18, 14, 36])]})
    bones.append({"name": "tail3", "parent": "tail2", "pivot": [0, 36, 136], "cubes": [cube([-5, 34, 136], [10, 8, 30]), cube([-1, 42, 150], [2, 8, 12], "bone")]})
    for i, (sx, sy, sz) in enumerate(SEATS):
        mx, mz = -sx * 16, -sz * 16
        bones.append({"name": f"stump_{i}", "parent": "root", "pivot": [mx, 64, mz], "cubes": [cube([mx - 6, 62, mz - 6], [12, 8, 12], "flesh")]})
        bones.append({"name": f"burnt_{i}", "parent": "root", "pivot": [mx, 64, mz], "cubes": [cube([mx - 6, 62, mz - 6], [12, 6, 12], "burnt")]})
    return geometry("geometry.mineadd.hydra", bones, visible=(14, 10, 4))


def head_geo():
    bones = [
        {"name": "root", "pivot": [0, 0, 0]},
        {
            "name": "neck",
            "parent": "root",
            "pivot": [0, 0, 0],
            "cubes": [
                cube([-5, -64, -5], [10, 18, 10]),
                cube([-5, -48, -5], [10, 18, 10]),
                cube([-5, -32, -5], [10, 18, 10]),
                cube([-5, -16, -5], [10, 18, 10]),
                cube([-1, -56, 4], [2, 6, 4], "bone"),
                cube([-1, -36, 4], [2, 6, 4], "bone"),
                cube([-1, -16, 4], [2, 6, 4], "bone"),
            ],
        },
        {
            "name": "head",
            "parent": "root",
            "pivot": [0, 6, 0],
            "cubes": [
                cube([-7, 2, -8], [14, 12, 16]),
                cube([-5, 5, -22], [10, 6, 14]),
                cube([-5, 3, -22], [10, 2, 12], "bone"),  # gigi atas
                cube([-6, 11, -6], [3, 3, 3], "eye"),
                cube([3, 11, -6], [3, 3, 3], "eye"),
                cube([-6, 12, 4], [3, 12, 3], "bone", [-35, 0, -10], [-4.5, 12, 5]),
                cube([3, 12, 4], [3, 12, 3], "bone", [-35, 0, 10], [4.5, 12, 5]),
            ],
        },
        {
            "name": "jaw",
            "parent": "head",
            "pivot": [0, 4, -4],
            "cubes": [cube([-4.5, 0, -20], [9, 3, 16], "belly"), cube([-4.5, 3, -20], [9, 1, 10], "bone")],
        },
    ]
    return geometry("geometry.mineadd.hydra_head", bones, visible=(4, 6, -1))


def noise_patch(img, x0, y0, base, spread=30, seed=0, dots=False):
    rnd = random.Random(seed)
    for y in range(16):
        for x in range(16):
            k = rnd.randint(-spread, spread)
            # pola sisik: garis diagonal sedikit lebih gelap
            if (x + 2 * (y % 4)) % 6 == 0:
                k -= 25
            c = tuple(max(0, min(255, v + k)) for v in base)
            if dots and rnd.random() < 0.05:
                c = (255, 140, 40)
            img.putpixel((x0 + x, y0 + y), c + (255,))


def texture(path, base, seed):
    img = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
    noise_patch(img, *PATCH["scale"], base, seed=seed)
    noise_patch(img, *PATCH["belly"], tuple(min(255, int(v * 1.35) + 30) for v in base), spread=15, seed=seed + 1)
    noise_patch(img, *PATCH["bone"], (215, 205, 180), spread=12, seed=seed + 2)
    eye = tuple(min(255, v + 120) for v in base)
    for y in range(16):
        for x in range(16):
            img.putpixel((PATCH["eye"][0] + x, PATCH["eye"][1] + y), eye + (255,))
    noise_patch(img, *PATCH["flesh"], (150, 20, 25), spread=25, seed=seed + 3)
    noise_patch(img, *PATCH["burnt"], (35, 25, 20), spread=15, seed=seed + 4, dots=True)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    img.save(path)


def main():
    write_json(os.path.join(RP, "models", "entity", "hydra.geo.json"), body_geo())
    write_json(os.path.join(RP, "models", "entity", "hydra_head.geo.json"), head_geo())
    texture(os.path.join(RP, "textures", "entity", "hydra", "body.png"), (55, 75, 55), 1)
    for i, (key, rgb) in enumerate(ELEMENTS):
        texture(os.path.join(RP, "textures", "entity", "hydra", f"head_{key}.png"), rgb, 10 + i * 7)
    print("geometry + tekstur placeholder dibuat")


if __name__ == "__main__":
    main()
