"""Generator model (geometry) dan tekstur placeholder untuk Hydra.

Jalankan: python3 tools/gen_assets.py  (dari folder addons/hydra)
Hasilnya ditimpa setiap kali dijalankan. Kalau nanti model sudah dibuat ulang
di Blockbench, berhenti pakai script ini untuk file yang sudah diganti.

Catatan arah: di file geometry, depan model = -Z. Seat di entity tubuh memakai
+Z = depan, dan X-nya terbalik dibanding model. Karena itu posisi leher di sini
memakai (-seat.x, -seat.z).
"""
import json
import math
import os
import random

from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.abspath(os.path.join(HERE, ".."))
RP = os.path.join(ROOT, "resource_pack")

# Harus sama dengan SEATS di behavior_pack/scripts/config.js
SEATS = [
    (-4.2, 6.8, 3.0),
    (4.2, 6.8, 3.0),
    (-3.0, 8.0, 4.4),
    (3.0, 8.0, 4.4),
    (-1.5, 8.9, 5.4),
    (1.5, 8.9, 5.4),
    (0.0, 10.0, 4.6),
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
                cube([-30, 24, -60], [60, 40, 64]),  # dada, lebih tinggi
                cube([-25, 22, 2], [50, 34, 54]),  # pinggul
                cube([-24, 18, -54], [48, 6, 100], "belly"),  # sisik perut
                cube([-40, 52, -78], [80, 18, 46]),  # gundukan tempat leher tumbuh
                cube([-30, 62, -72], [60, 6, 34], "belly"),
            ],
        },
    ]
    # duri punggung
    spikes = []
    for i, z in enumerate(range(-36, 56, 12)):
        h = 14 - abs(i - 3) * 2
        spikes.append(cube([-2, 62 if z < 4 else 54, z], [4, h, 6], "bone"))
    bones.append({"name": "spikes", "parent": "torso", "pivot": [0, 60, 0], "cubes": spikes})
    for name, x, z in (("leg_fl", 26, -40), ("leg_fr", -26, -40), ("leg_bl", 24, 38), ("leg_br", -24, 38)):
        sx = 1 if x > 0 else -1
        bones.append(
            {
                "name": name,
                "parent": "root",
                "pivot": [x, 34, z],
                "cubes": [
                    cube([x - 10 + sx * 3, 18, z - 11], [20, 22, 22]),  # paha
                    cube([x - 7 + sx * 3, 4, z - 7], [14, 16, 14]),  # betis
                    cube([x - 9 + sx * 3, 0, z - 13], [18, 5, 20]),  # telapak
                    cube([x - 8 + sx * 3, 0, z - 17], [3, 3, 5], "bone"),
                    cube([x - 1.5 + sx * 3, 0, z - 18], [3, 3, 5], "bone"),
                    cube([x + 5 + sx * 3, 0, z - 17], [3, 3, 5], "bone"),
                ],
            }
        )
    bones.append({"name": "tail", "parent": "root", "pivot": [0, 40, 54], "cubes": [cube([-16, 28, 54], [32, 26, 30]), cube([-2, 54, 60], [4, 8, 6], "bone")]})
    bones.append({"name": "tail2", "parent": "tail", "pivot": [0, 38, 84], "cubes": [cube([-11, 30, 84], [22, 18, 30]), cube([-2, 48, 90], [4, 7, 6], "bone")]})
    bones.append({"name": "tail3", "parent": "tail2", "pivot": [0, 36, 114], "cubes": [cube([-7, 32, 114], [14, 12, 28]), cube([-1.5, 44, 120], [3, 6, 5], "bone")]})
    bones.append({"name": "tail4", "parent": "tail3", "pivot": [0, 37, 142], "cubes": [cube([-4, 34, 142], [8, 7, 22]), cube([-8, 35, 158], [16, 4, 12], "bone")]})
    for i, (sx, sy, sz) in enumerate(SEATS):
        bx, by, bz = neck_base(i)
        mx, mz = -bx * 16, -bz * 16
        bones.append({"name": f"stump_{i}", "parent": "root", "pivot": [mx, 70, mz], "cubes": [cube([mx - 6, 68, mz - 6], [12, 7, 12], "flesh")]})
        bones.append({"name": f"burnt_{i}", "parent": "root", "pivot": [mx, 70, mz], "cubes": [cube([mx - 6.5, 68, mz - 6.5], [13, 5, 13], "burnt")]})
    return geometry("geometry.mineadd.hydra", bones, visible=(14, 10, 4))


NECK_LEN = 64  # panjang leher sebelum diskala (piksel)


def neck_base(i):
    """Titik pangkal leher di atas gundukan tubuh (ruang entity, blok, +Z = depan)."""
    sx, sy, sz = SEATS[i]
    return (sx * 0.45, 4.1, 2.3 + (sz - 3.0) * 0.45)


def neck_pose(i):
    """Rotasi (rx, rz derajat, konvensi Bedrock) dan skala Y supaya leher kepala i
    menyambung dari kepala ke pangkalnya di tubuh."""
    sx, sy, sz = SEATS[i]
    bx, by, bz = neck_base(i)
    # ke ruang model kepala (piksel, depan = -Z, X terbalik)
    vx, vy, vz = -(bx - sx) * 16, (by - sy) * 16 - 4, -(bz - sz) * 16
    ln = math.sqrt(vx * vx + vy * vy + vz * vz)
    nx, ny, nz = vx / ln, vy / ln, vz / ln
    a = math.asin(max(-1, min(1, -nz)))
    c = math.atan2(nx, -ny)
    return -math.degrees(a), math.degrees(c), (ln + 8) / NECK_LEN


def head_geo():
    neck = []
    segs = 8
    for i in range(segs):
        t = i / (segs - 1)
        y = 4 - (i + 1) * (NECK_LEN / segs)
        w = 8 + 4 * t
        neck.append(cube([-w / 2, y, -w / 2], [w, NECK_LEN / segs + 1, w]))
        neck.append(cube([-w / 2 + 1, y, -w / 2 - 0.6], [w - 2, NECK_LEN / segs, 1], "belly"))
        if i % 2 == 0:
            neck.append(cube([-1, y + 2, w / 2 - 0.5], [2, 4, 4], "bone"))
    bones = [
        {"name": "root", "pivot": [0, 0, 0]},
        {"name": "neck", "parent": "root", "pivot": [0, 4, 0], "cubes": neck},
        {
            "name": "head",
            "parent": "root",
            "pivot": [0, 4, 0],
            "cubes": [
                cube([-6, 2, -6], [12, 10, 12]),  # tengkorak
                cube([-7, 10, -8], [14, 3, 7]),  # alis
                cube([-4.5, 5, -20], [9, 6, 15]),  # moncong atas
                cube([-3.5, 6, -23], [7, 4, 3]),  # ujung hidung
                cube([-3, 9.5, -22], [2, 1, 2], "burnt"),  # lubang hidung
                cube([1, 9.5, -22], [2, 1, 2], "burnt"),
                cube([-4, 4, -19.5], [8, 1, 13], "bone"),  # gigi atas
                cube([-6.6, 8, -6], [2, 2, 3], "eye"),
                cube([4.6, 8, -6], [2, 2, 3], "eye"),
                cube([-5.5, 10, 2], [3, 3, 13], "bone", [30, 0, -12], [-4, 11, 3]),  # tanduk
                cube([2.5, 10, 2], [3, 3, 13], "bone", [30, 0, 12], [4, 11, 3]),
                cube([-8, 4, -1], [2, 6, 6], "bone", [0, -20, 0], [-7, 7, 2]),  # sirip pipi
                cube([6, 4, -1], [2, 6, 6], "bone", [0, 20, 0], [7, 7, 2]),
            ],
        },
        {
            "name": "jaw",
            "parent": "head",
            "pivot": [0, 4, -4],
            "cubes": [cube([-4, 1, -19], [8, 3, 16], "belly"), cube([-3.5, 4, -18], [7, 1, 11], "bone")],
        },
    ]
    return geometry("geometry.mineadd.hydra_head", bones, visible=(6, 10, -2))


def by_element(values):
    """Molang: pilih nilai sesuai mineadd:element (0..6) lewat ternary bertingkat."""
    expr = f"{values[-1]:.3f}"
    for i in range(len(values) - 2, -1, -1):
        expr = f"(query.property('mineadd:element') == {i} ? {values[i]:.3f} : {expr})"
    return expr


def animations():
    poses = [neck_pose(i) for i in range(len(SEATS))]
    rx = by_element([p[0] for p in poses])
    rz = by_element([p[1] for p in poses])
    sy = by_element([p[2] for p in poses])
    sway = "math.sin(query.life_time * 60 + query.property('mineadd:element') * 51)"
    return {
        "format_version": "1.8.0",
        "animations": {
            "animation.mineadd.hydra.walk": {"loop": True, "bones": {
                "leg_fl": {"rotation": ["math.cos(query.modified_distance_moved * 22) * 28 * query.modified_move_speed", 0, 0]},
                "leg_br": {"rotation": ["math.cos(query.modified_distance_moved * 22) * 28 * query.modified_move_speed", 0, 0]},
                "leg_fr": {"rotation": ["-math.cos(query.modified_distance_moved * 22) * 28 * query.modified_move_speed", 0, 0]},
                "leg_bl": {"rotation": ["-math.cos(query.modified_distance_moved * 22) * 28 * query.modified_move_speed", 0, 0]}}},
            "animation.mineadd.hydra.tail": {"loop": True, "bones": {
                "tail": {"rotation": [-8, "math.sin(query.life_time * 50) * 10", 0]},
                "tail2": {"rotation": [6, "math.sin(query.life_time * 50 - 40) * 14", 0]},
                "tail3": {"rotation": [6, "math.sin(query.life_time * 50 - 80) * 18", 0]},
                "tail4": {"rotation": [4, "math.sin(query.life_time * 50 - 120) * 22", 0]}}},
            "animation.mineadd.hydra.idle_body": {"loop": True, "bones": {
                "torso": {"position": [0, "math.sin(query.life_time * 90) * 0.4", 0]}}},
            "animation.mineadd.hydra_head.pose": {"loop": True, "bones": {
                "neck": {"rotation": [f"{rx} + {sway} * 2", f"{sway} * 3", f"{rz} + {sway} * 1.5"], "scale": [1, sy, 1]}}},
            "animation.mineadd.hydra_head.look": {"loop": True, "bones": {
                "head": {"rotation": ["query.property('mineadd:pitch')", "query.property('mineadd:yaw')", 0]}}},
            "animation.mineadd.hydra_head.idle": {"loop": True, "bones": {
                "head": {"position": [0, f"{sway} * 0.5", 0]}}},
            "animation.mineadd.hydra_head.cast": {"loop": True, "bones": {
                "jaw": {"rotation": ["query.property('mineadd:cast') * 32", 0, 0]},
                "head": {"scale": "1 + query.property('mineadd:cast') * 0.08"}}},
        },
    }


def noise_patch(img, x0, y0, base, spread=30, seed=0, dots=False):
    rnd = random.Random(seed)
    for y in range(16):
        for x in range(16):
            k = rnd.randint(-spread, spread) // 2
            # pola sisik: busur tiap 4x4 piksel, tepi bawah lebih gelap
            cx, cy = x % 4, (y + (x // 4) % 2 * 2) % 4
            if cy == 3 or (cy == 2 and cx in (0, 3)):
                k -= 28
            elif cy == 0 and cx in (1, 2):
                k += 14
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
    write_json(os.path.join(RP, "animations", "hydra.animation.json"), animations())
    texture(os.path.join(RP, "textures", "entity", "hydra", "body.png"), (55, 75, 55), 1)
    for i, (key, rgb) in enumerate(ELEMENTS):
        texture(os.path.join(RP, "textures", "entity", "hydra", f"head_{key}.png"), rgb, 10 + i * 7)
    print("geometry + tekstur placeholder dibuat")


if __name__ == "__main__":
    main()
