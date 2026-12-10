"""Generator partikel Hydra (file JSON partikel + sprite sheet).

Jalankan: python3 tools/gen_particles.py  (dari folder addons/hydra)
Partikel yang memakai variable.color diwarnai dari script (MolangVariableMap),
jadi satu partikel bisa dipakai semua elemen.
"""
import json
import math
import os
import random

from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
RP = os.path.abspath(os.path.join(HERE, "..", "resource_pack"))
SHEET = "textures/particle/mineadd_hydra"
SW = 128

# Sprite di sheet 128x128: (x, y, lebar, tinggi)
SPRITES = {
    "orb": (0, 0, 16, 16), "star": (16, 0, 16, 16), "shard": (32, 0, 16, 16), "smoke": (48, 0, 16, 16),
    "rock": (0, 16, 16, 16), "drop": (16, 16, 16, 16), "ring": (32, 16, 16, 16), "bubble": (48, 16, 16, 16),
    "streak": (0, 32, 32, 8), "spike": (32, 32, 16, 32), "rune": (64, 0, 32, 32), "crack": (96, 0, 32, 32),
    "splat": (64, 32, 32, 32), "rune2": (96, 32, 32, 32),
}

# Efek ikut membesar sebesar akar SCALE (bukan SCALE penuh, supaya tidak menutupi layar dan tidak berat).
import re as _re
_scale_js = open(os.path.join(HERE, "..", "behavior_pack", "scripts", "scale.js"), encoding="utf-8").read()
_S = float(_re.search(r"SCALE = ([\d.]+)", _scale_js).group(1))
PF = round(_S * 0.7, 3)  # jarak/kecepatan/radius (sama dengan area sihir A di spells.js)
PS = round(_S * 0.9, 3)  # ukuran partikel menyala: sebanding badan supaya efek tidak kerdil

AGE = "variable.particle_age / variable.particle_lifetime"
FADE = f"1 - {AGE}"
TINT = ["variable.color.r", "variable.color.g", "variable.color.b"]


def sprite_sheet():
    img = Image.new("RGBA", (SW, SW), (0, 0, 0, 0))
    rnd = random.Random(3)

    def draw(name, fn):
        x0, y0, w, h = SPRITES[name]
        for y in range(h):
            for x in range(w):
                img.putpixel((x0 + x, y0 + y), fn(x - (w - 1) / 2, y - (h - 1) / 2))

    def orb(x, y):
        d = math.hypot(x, y) / 8
        a = max(0, 1 - d) ** 1.6
        return (255, 255, 255, int(a * 255))

    def star(x, y):
        d = math.hypot(x, y) / 8
        arm = max(0, 1 - min(abs(x), abs(y)) / 1.6) * max(0, 1 - d)
        a = min(1, max(0, 1 - d * 2.2) + arm)
        return (255, 255, 255, int(a * 255))

    def shard(x, y):
        inside = abs(x) * 2.4 + abs(y) < 8
        light = 255 if x < 0 else 190
        return (light, light, 255, 255 if inside else 0)

    def smoke(x, y):
        d = math.hypot(x, y) / 8
        n = rnd.uniform(0.75, 1)
        a = max(0, 1 - d) * n
        return (200, 200, 200, int(a * 200))

    def rock(x, y):
        inside = max(abs(x + 0.5), abs(y)) < 5.5 - (abs(x - y) > 8) * 2
        k = 150 + int(-x * 6 - y * 4) + rnd.randint(-15, 15)
        k = max(60, min(220, k))
        return (k, int(k * 0.8), int(k * 0.62), 255 if inside else 0)

    def drop(x, y):
        inside = (x * x) / 9 + ((y - 1) ** 2) / 25 < 1 and not (y < -2 and abs(x) > (y + 6) * 0.7)
        return (220, 240, 255, 230 if inside else 0)

    def ring(x, y):
        d = math.hypot(x, y)
        a = max(0, 1 - abs(d - 6) / 1.6)
        return (255, 255, 255, int(a * 255))

    def bubble(x, y):
        d = math.hypot(x, y)
        a = max(0, 1 - abs(d - 5.5) / 1.3)
        hi = 255 if (-4 < x < -1 and -4 < y < -1) else 0
        return (255, 255, 255, max(int(a * 255), hi))

    def streak(x, y):  # 32x8, memanjang di sumbu u, terang di tengah
        a = max(0, 1 - (abs(x) / 16) ** 2) * max(0, 1 - abs(y) / 4) ** 1.5
        return (255, 255, 255, int(min(1, a * 1.4) * 255))

    def spike(x, y):  # 16x32, duri kristal ujung di atas
        t = (y + 15.5) / 31  # 0 = ujung atas, 1 = pangkal
        half = 7 * t
        inside = abs(x) <= half
        light = 255 if x < 0 else 200
        edge = abs(abs(x) - half) < 1
        return (light, light, 255, (255 if edge else 210) if inside else 0)

    def rune(x, y, hexa=True):  # 32x32 lingkaran sihir
        d = math.hypot(x, y)
        ang = math.atan2(y, x)
        a = 0.0
        a = max(a, 1 - abs(d - 14.5) / 0.9)
        a = max(a, 1 - abs(d - 11.5) / 0.7)
        # tanda-tanda kecil di antara dua cincin
        if 11.5 < d < 14.5 and int((ang + math.pi) / (2 * math.pi) * 24) % 3 == 0:
            a = max(a, 0.8)
        # bintang segi enam / segitiga di dalam
        n = 6 if hexa else 3
        for k in range(n):
            t0 = 2 * math.pi * k / n
            t1 = 2 * math.pi * (k + (2 if hexa else 1)) / n
            ax, ay = math.cos(t0) * 11, math.sin(t0) * 11
            bx, by = math.cos(t1) * 11, math.sin(t1) * 11
            vx, vy = bx - ax, by - ay
            L = math.hypot(vx, vy)
            u = max(0, min(1, ((x - ax) * vx + (y - ay) * vy) / (L * L)))
            dist = math.hypot(x - ax - vx * u, y - ay - vy * u)
            a = max(a, 1 - dist / 0.8)
        a = max(a, 1 - abs(d - 4) / 0.6)
        return (255, 255, 255, int(max(0, min(1, a)) * 255))

    crack_lines = []
    for k in range(7):
        ang = k / 7 * 2 * math.pi + rnd.uniform(-0.3, 0.3)
        pts = [(0.0, 0.0)]
        r = 0
        while r < 15:
            r += rnd.uniform(2.5, 4)
            ang += rnd.uniform(-0.45, 0.45)
            pts.append((math.cos(ang) * r, math.sin(ang) * r))
        crack_lines.append(pts)

    def crack(x, y):
        best = 9
        for pts in crack_lines:
            for (ax, ay), (bx, by) in zip(pts, pts[1:]):
                vx, vy = bx - ax, by - ay
                L2 = vx * vx + vy * vy or 1
                u = max(0, min(1, ((x - ax) * vx + (y - ay) * vy) / L2))
                best = min(best, math.hypot(x - ax - vx * u, y - ay - vy * u))
        width = 0.75 - math.hypot(x, y) / 40
        a = 1 if best < width else max(0, 1 - (best - width) / 0.7) * 0.4
        a *= max(0, 1 - (math.hypot(x, y) / 16) ** 3)
        return (255, 255, 255, int(a * 255))

    blob = [(rnd.uniform(-8, 8), rnd.uniform(-8, 8), rnd.uniform(6, 10)) for _ in range(9)]

    def splat(x, y):
        v = sum(max(0, 1 - math.hypot(x - bx, y - by) / r) for bx, by, r in blob)
        a = min(1, v * 1.6) * (0.75 + 0.25 * rnd.random())
        return (255, 255, 255, int(a * 230) if v > 0.12 and math.hypot(x, y) < 15.5 else 0)

    for name, fn in (("orb", orb), ("star", star), ("shard", shard), ("smoke", smoke), ("rock", rock), ("drop", drop), ("ring", ring), ("bubble", bubble),
                     ("streak", streak), ("spike", spike), ("rune", rune), ("crack", crack), ("splat", splat), ("rune2", lambda x, y: rune(x, y, False))):
        draw(name, fn)
    path = os.path.join(RP, SHEET + ".png")
    os.makedirs(os.path.dirname(path), exist_ok=True)
    img.save(path)


def particle(ident, *, material="particles_add", sprite="orb", count=10, lifetime="0.6", shape=("sphere", 0.2, "outwards"),
             speed="1", accel=(0, 0, 0), drag=0.0, size="0.15", color=None, spin=None, collide=False, facing="rotate_xyz", size2=None):
    # asap/kabut (blend) tidak diperbesar sebanyak partikel menyala: kalau terlalu besar menutupi layar pemain
    k = PF if material == "particles_blend" else PS
    size = f"({size}) * {k}"
    size2 = f"({size2}) * {k}" if size2 else None
    speed = f"({speed}) * {PF}"
    accel = tuple(a * PF for a in accel)
    shape = (shape[0], shape[1] * PF, shape[2])
    comps = {
        "minecraft:emitter_rate_instant": {"num_particles": count},
        "minecraft:emitter_lifetime_once": {"active_time": 0.05},
        "minecraft:particle_lifetime_expression": {"max_lifetime": lifetime},
        "minecraft:particle_initial_speed": speed,
        "minecraft:particle_motion_dynamic": {"linear_acceleration": list(accel), "linear_drag_coefficient": drag},
        "minecraft:particle_appearance_billboard": {
            "size": [size, size2 or size],
            "facing_camera_mode": facing,
            "uv": {"texture_width": SW, "texture_height": SW, "uv": list(SPRITES[sprite][:2]), "uv_size": list(SPRITES[sprite][2:])},
        },
        "minecraft:particle_appearance_tinting": {"color": color or TINT + [FADE]},
    }
    if facing == "lookat_direction":
        comps["minecraft:particle_appearance_billboard"]["direction"] = {"mode": "derive_from_velocity", "min_speed_threshold": 0.01}
    kind, radius, direction = shape
    if direction == "dir":  # arah dari script: variable.dir (MolangVariableMap.setVector3), sedikit diacak
        direction = [f"variable.dir.{a} + math.random(-0.12, 0.12)" for a in "xyz"]
    if kind == "sphere":
        comps["minecraft:emitter_shape_sphere"] = {"radius": radius, "direction": direction}
    elif kind == "disc":
        comps["minecraft:emitter_shape_disc"] = {"plane_normal": "y", "radius": radius, "direction": direction, "surface_only": True}
    else:
        comps["minecraft:emitter_shape_point"] = {"direction": direction}
    if spin:
        comps["minecraft:particle_initial_spin"] = {"rotation": "math.random(0, 360)", "rotation_rate": spin}
    if collide:
        comps["minecraft:particle_motion_collision"] = {"collision_radius": 0.1, "coefficient_of_restitution": 0.25, "collision_drag": 4}
    if material == "particles_blend":
        pass
    else:
        comps["minecraft:particle_appearance_lighting"] = {}
        del comps["minecraft:particle_appearance_lighting"]  # partikel menyala tidak ikut gelap-terang dunia
    data = {
        "format_version": "1.10.0",
        "particle_effect": {
            "description": {"identifier": ident, "basic_render_parameters": {"material": material, "texture": SHEET}},
            "components": comps,
        },
    }
    name = ident.split(":")[1]
    with open(os.path.join(RP, "particles", name + ".json"), "w", encoding="utf-8") as f:
        json.dump(data, f, indent=1)


def grad(stops):
    return {"interpolant": AGE, "gradient": {f"{k:.2f}": v for k, v in stops}}


def main():
    os.makedirs(os.path.join(RP, "particles"), exist_ok=True)
    sprite_sheet()
    # umum (diwarnai elemen)
    particle("mineadd:hydra_spark", sprite="star", count=3, lifetime="0.4 + math.random(0, 0.3)", speed="math.random(0.3, 1.2)", drag=2, size=f"0.16 * ({FADE})")
    particle("mineadd:hydra_burst", sprite="star", count=28, lifetime="0.35 + math.random(0, 0.3)", speed="math.random(5, 9)", drag=6, size=f"0.22 * ({FADE})")
    particle("mineadd:hydra_mist", material="particles_blend", sprite="smoke", count=2, lifetime="0.8 + math.random(0, 0.4)", shape=("sphere", 0.5, "outwards"), speed="math.random(0.2, 0.5)", accel=(0, 0.3, 0), drag=1, size=f"0.22 + {AGE} * 0.25", color=TINT + [f"0.28 * ({FADE})"])
    particle("mineadd:hydra_charge", sprite="orb", count=6, lifetime="0.35", shape=("sphere", 1.4, "inwards"), speed="3.5", size=f"0.12 + {AGE} * 0.1")
    particle("mineadd:hydra_flash", sprite="orb", count=1, lifetime="0.18", shape=("point", 0, "outwards"), speed="0", size=f"2.2 * ({FADE})")
    particle("mineadd:hydra_shockwave", sprite="orb", count=48, lifetime="0.55", shape=("disc", 0.6, "outwards"), speed="14", drag=3, size=f"0.35 * ({FADE})")
    particle("mineadd:hydra_vortex", sprite="star", count=36, lifetime="0.9", shape=("disc", 7, "inwards"), speed="7", accel=(0, 1.5, 0), size=f"0.14 + {AGE} * 0.1")
    particle("mineadd:hydra_ring", sprite="ring", count=1, lifetime="0.45", shape=("point", 0, "outwards"), speed="0", size=f"0.4 + {AGE} * 3", color=TINT + [FADE])
    # api
    particle("mineadd:hydra_flame", sprite="orb", count=5, lifetime="0.5 + math.random(0, 0.3)", shape=("sphere", 0.4, "outwards"), speed="math.random(0.3, 1.0)", accel=(0, 2.5, 0), drag=1.5, size=f"0.32 + {AGE} * 0.55", spin="math.random(-90, 90)",
             color=grad([(0, [1, 1, 0.85, 1]), (0.25, [1, 0.75, 0.2, 1]), (0.6, [0.95, 0.25, 0.05, 0.8]), (1, [0.2, 0.05, 0.05, 0])]))
    particle("mineadd:hydra_ember", sprite="star", count=4, lifetime="0.8 + math.random(0, 0.6)", speed="math.random(1, 3)", accel=(0, -3, 0), drag=0.5, size="0.06",
             color=grad([(0, [1, 0.9, 0.4, 1]), (1, [1, 0.3, 0.05, 0])]), collide=True)
    particle("mineadd:hydra_smoke", material="particles_blend", sprite="smoke", count=2, lifetime="1.2 + math.random(0, 0.6)", speed="math.random(0.2, 0.6)", accel=(0, 1.2, 0), drag=1, size=f"0.35 + {AGE} * 0.6",
             color=[0.12, 0.1, 0.12, f"0.55 * ({FADE})"])
    # es
    particle("mineadd:hydra_shard", sprite="shard", count=10, lifetime="0.9 + math.random(0, 0.5)", speed="math.random(3, 7)", accel=(0, -14, 0), drag=0.5, size="0.13", spin="math.random(-400, 400)", collide=True,
             color=TINT + [f"1 - math.pow({AGE}, 3)"])
    particle("mineadd:hydra_frost", material="particles_blend", sprite="smoke", count=4, lifetime="0.9 + math.random(0, 0.5)", shape=("disc", 1.6, "outwards"), speed="math.random(0.3, 0.9)", accel=(0, 0.4, 0), drag=1, size=f"0.3 + {AGE} * 0.4",
             color=[0.85, 0.95, 1, f"0.5 * ({FADE})"])
    # petir
    particle("mineadd:hydra_bolt", sprite="star", count=2, lifetime="0.4", shape=("sphere", 0.15, "outwards"), speed="math.random(0, 0.4)", size=f"0.42 * ({FADE})", spin="math.random(-200, 200)")
    # racun
    particle("mineadd:hydra_bubble", sprite="bubble", count=3, lifetime="0.8 + math.random(0, 0.8)", shape=("sphere", 0.8, "outwards"), speed="math.random(0.1, 0.4)", accel=(0, 0.9, 0), drag=1, size="0.08 + variable.particle_random_1 * 0.08")
    # bumi
    particle("mineadd:hydra_rock", material="particles_alpha", sprite="rock", count=8, lifetime="1.2 + math.random(0, 0.6)", shape=("disc", 0.6, "outwards"), speed="math.random(3, 6)", accel=(0, -16, 0), size="0.12 + variable.particle_random_1 * 0.12", spin="math.random(-300, 300)", collide=True,
             color=[1, 1, 1, 1])
    particle("mineadd:hydra_dust", material="particles_blend", sprite="smoke", count=6, lifetime="1 + math.random(0, 0.6)", shape=("disc", 1.2, "outwards"), speed="math.random(1, 3)", accel=(0, 0.3, 0), drag=2, size=f"0.4 + {AGE} * 0.6",
             color=[0.45, 0.36, 0.28, f"0.6 * ({FADE})"])
    # air
    particle("mineadd:hydra_drop", sprite="drop", count=6, lifetime="0.7 + math.random(0, 0.4)", speed="math.random(2, 5)", accel=(0, -14, 0), size="0.07 + variable.particle_random_1 * 0.04", collide=True,
             color=TINT + ["0.9"])
    # ---- tahap 2: lingkaran sihir & bekas di tanah (rebah di bidang XZ), jejak memanjang, duri
    APPEAR = f"math.min(1, {AGE} * 8)"
    particle("mineadd:hydra_rune", sprite="rune", count=1, lifetime="1.1", shape=("point", 0, "outwards"), speed="0", size=f"1.7 * {APPEAR}",
             facing="emitter_transform_xz", spin="70", color=TINT + [f"math.min(1, (1 - {AGE}) * 4)"])
    particle("mineadd:hydra_rune_big", sprite="rune", count=1, lifetime="1.6", shape=("point", 0, "outwards"), speed="0", size=f"5 * {APPEAR}",
             facing="emitter_transform_xz", spin="-40", color=TINT + [f"math.min(1, (1 - {AGE}) * 3)"])
    particle("mineadd:hydra_rune_tri", sprite="rune2", count=1, lifetime="0.9", shape=("point", 0, "outwards"), speed="0", size=f"0.9 * {APPEAR}",
             facing="lookat_xyz", spin="160", color=TINT + [f"math.min(1, (1 - {AGE}) * 4)"])
    particle("mineadd:hydra_crack", material="particles_blend", sprite="crack", count=1, lifetime="3", shape=("point", 0, "outwards"), speed="0", size=f"2.4 * math.min(1, {AGE} * 15)",
             facing="emitter_transform_xz", color=TINT + [f"math.min(1, (1 - {AGE}) * 3)"])
    particle("mineadd:hydra_decal", material="particles_blend", sprite="splat", count=1, lifetime="3.5", shape=("point", 0, "outwards"), speed="0", size=f"1.5 * math.min(1, {AGE} * 10)",
             facing="emitter_transform_xz", color=TINT + [f"0.8 * math.min(1, (1 - {AGE}) * 3)"])
    particle("mineadd:hydra_streak", sprite="streak", count=10, lifetime="0.25 + math.random(0, 0.2)", speed="math.random(8, 15)", drag=4, size=f"0.55 * ({FADE})", size2="0.07",
             facing="lookat_direction")
    particle("mineadd:hydra_jet", sprite="streak", count=6, lifetime="0.35 + math.random(0, 0.15)", shape=("sphere", 0.2, "dir"), speed="math.random(14, 22)", drag=1.5, size="0.7", size2=f"0.12 * ({FADE})",
             facing="lookat_direction")
    particle("mineadd:hydra_spike", sprite="spike", count=1, lifetime="1.1", shape=("point", 0, "outwards"), speed="0", size="0.45", size2=f"1.3 * math.min(1, {AGE} * 12)",
             facing="rotate_y", color=TINT + [f"math.min(1, (1 - {AGE}) * 3)"])
    # asap hitam pekat yang membubung di titik benturan (kesan seram)
    particle("mineadd:hydra_dread", material="particles_blend", sprite="smoke", count=10, lifetime="1.6 + math.random(0, 0.8)", shape=("disc", 1.5, "outwards"), speed="math.random(0.8, 2)", accel=(0, 1.6, 0), drag=1.2,
             size=f"0.6 + {AGE} * 1.2", spin="math.random(-40, 40)", color=[f"0.06 + variable.particle_random_2 * 0.05", "0.03", f"0.07 + variable.particle_random_2 * 0.06", f"0.75 * ({FADE})"])
    # percikan api roh: naik berliku, diwarnai elemen
    particle("mineadd:hydra_soul", sprite="star", count=8, lifetime="1 + math.random(0, 0.8)", shape=("disc", 2, "outwards"), speed="math.random(0.5, 1.5)", accel=(0, 3, 0), drag=1, size=f"0.1 * ({FADE})")
    giant()
    print("partikel + sprite sheet dibuat")


def giant_particle(ident, sprite, comps_extra, *, material="particles_add", size=("1", "1"), facing="lookat_xyz", color=None, lifetime="1",
                   count=None, rate=None, shape=None, speed="0", accel=(0, 0, 0), drag=0, spin=None, expire_on_contact=False):
    """Partikel raksasa: ukuran/radius/kecepatan TIDAK diskalakan otomatis; semuanya dari variable.* yang dikirim script
    (variable.size, variable.radius, variable.speed, variable.fall, variable.rate, variable.life). Satu panggilan script
    = satu efek besar, jadi murah di sisi script."""
    comps = {
        "minecraft:particle_lifetime_expression": {"max_lifetime": lifetime},
        "minecraft:particle_initial_speed": speed,
        "minecraft:particle_motion_dynamic": {"linear_acceleration": list(accel), "linear_drag_coefficient": drag},
        "minecraft:particle_appearance_billboard": {
            "size": list(size), "facing_camera_mode": facing,
            "uv": {"texture_width": SW, "texture_height": SW, "uv": list(SPRITES[sprite][:2]), "uv_size": list(SPRITES[sprite][2:])},
        },
        "minecraft:particle_appearance_tinting": {"color": color or TINT + [FADE]},
    }
    if rate:
        comps["minecraft:emitter_rate_steady"] = {"spawn_rate": rate, "max_particles": 400}
        comps["minecraft:emitter_lifetime_once"] = {"active_time": "variable.life"}
    else:
        comps["minecraft:emitter_rate_instant"] = {"num_particles": count or 1}
        comps["minecraft:emitter_lifetime_once"] = {"active_time": 0.05}
    kind, radius, direction = shape or ("point", 0, "outwards")
    if kind == "sphere":
        comps["minecraft:emitter_shape_sphere"] = {"radius": radius, "direction": direction}
    elif kind == "disc":
        comps["minecraft:emitter_shape_disc"] = {"plane_normal": "y", "radius": radius, "direction": direction, "surface_only": False}
    else:
        comps["minecraft:emitter_shape_point"] = {"direction": direction}
    if facing == "lookat_direction":
        comps["minecraft:particle_appearance_billboard"]["direction"] = {"mode": "derive_from_velocity", "min_speed_threshold": 0.01}
    if spin:
        comps["minecraft:particle_initial_spin"] = {"rotation": "math.random(0, 360)", "rotation_rate": spin}
    if expire_on_contact:
        comps["minecraft:particle_motion_collision"] = {"collision_radius": 0.1, "expire_on_contact": True}
    comps.update(comps_extra)
    data = {"format_version": "1.10.0", "particle_effect": {
        "description": {"identifier": ident, "basic_render_parameters": {"material": material, "texture": SHEET}}, "components": comps}}
    with open(os.path.join(RP, "particles", ident.split(":")[1] + ".json"), "w", encoding="utf-8") as f:
        json.dump(data, f, indent=1)


def giant():
    HOT = ["math.min(1, variable.color.r + 0.65)", "math.min(1, variable.color.g + 0.55)", "math.min(1, variable.color.b + 0.4)"]
    # putih panas -> warna elemen -> gelap
    LERP = [f"math.lerp(1, variable.color.{c}, math.min(1, {AGE} * 3)) * (1 - math.max(0, {AGE} - 0.6) * 1.8)" for c in "rgb"]
    # inti meteor/bola raksasa: dipancarkan ulang tiap tick oleh script mengikuti lintasan
    giant_particle("mineadd:hydra_meteor", "orb", {}, size=("variable.size", "variable.size"), lifetime="0.12", color=HOT + ["1"])
    giant_particle("mineadd:hydra_meteor_glow", "orb", {}, size=("variable.size * 2.3", "variable.size * 2.3"), lifetime="0.12", color=TINT + ["0.5"])
    giant_particle("mineadd:hydra_boulder", "rock", {}, material="particles_alpha", size=("variable.size", "variable.size"), lifetime="0.12", spin="200",
                   color=["0.75", "0.68", "0.6", "1"])
    giant_particle("mineadd:hydra_trail", "orb", {}, size=(f"variable.size * (0.6 + {AGE} * 0.5) * (1 - {AGE})",) * 2, lifetime="0.7 + math.random(0, 0.3)", count=2,
                   shape=("sphere", "variable.size * 0.35", "outwards"), speed="variable.size * 0.4", drag=2, color=LERP + [FADE])
    giant_particle("mineadd:hydra_trail_smoke", "smoke", {}, material="particles_blend", size=(f"variable.size * (0.5 + {AGE} * 0.9)",) * 2, lifetime="1.4 + math.random(0, 0.6)",
                   shape=("sphere", "variable.size * 0.3", "outwards"), speed="variable.size * 0.2", accel=(0, 2, 0), drag=1, spin="math.random(-30, 30)",
                   color=["0.07", "0.05", "0.08", f"0.55 * ({FADE})"])
    # ledakan raksasa: bola api mengembang + jamur asap; variable.size = radius ledakan dalam blok
    giant_particle("mineadd:hydra_inferno", "orb", {}, size=(f"variable.size * (0.3 + {AGE} * 0.45) * (1 - {AGE} * 0.45)",) * 2, lifetime="1.1 + math.random(0, 0.7)", count=30,
                   shape=("sphere", "variable.size * 0.2", "outwards"), speed="variable.size * (0.9 + math.random(0, 1.2))", accel=(0, 8, 0), drag=2.2, spin="math.random(-60, 60)",
                   color=LERP + [FADE])
    giant_particle("mineadd:hydra_inferno_smoke", "smoke", {}, material="particles_blend", size=(f"variable.size * (0.3 + {AGE} * 0.5)",) * 2, lifetime="3 + math.random(0, 1.5)", count=18,
                   shape=("sphere", "variable.size * 0.25", "outwards"), speed="variable.size * (0.5 + math.random(0, 0.7))", accel=(0, 5, 0), drag=1.4, spin="math.random(-25, 25)",
                   color=["0.06 + variable.color.r * 0.08", "0.04 + variable.color.g * 0.05", "0.07 + variable.color.b * 0.08", f"0.7 * ({FADE})"])
    # cincin rata di tanah yang melebar sampai variable.size blok
    giant_particle("mineadd:hydra_nova", "ring", {}, facing="emitter_transform_xz", size=(f"variable.size * (0.08 + math.pow({AGE}, 0.6)) * 1.25",) * 2, lifetime="1",
                   color=TINT + [f"(1 - {AGE})"])
    # tiang cahaya vertikal setinggi variable.size * 1.6
    giant_particle("mineadd:hydra_column", "orb", {}, facing="rotate_y", size=(f"variable.size * 0.28 * (1 - {AGE})", f"variable.size * 1.7 * math.min(1, {AGE} * 8)"), lifetime="0.9",
                   color=HOT + [f"(1 - {AGE})"])
    # hujan dari langit: satu emitter di ketinggian variable.fall, menghujani piringan radius variable.radius selama variable.life detik
    rain_common = dict(rate="variable.rate", shape=("disc", "variable.radius", ["math.random(-0.1, 0.1)", "-1", "math.random(-0.1, 0.1)"]),
                       speed="variable.speed", lifetime="variable.fall / variable.speed", facing="lookat_direction", expire_on_contact=True)
    giant_particle("mineadd:hydra_rain", "streak", {}, size=("variable.size", "variable.size * 0.09"), color=HOT + ["0.95"], **rain_common)
    giant_particle("mineadd:hydra_rain_shard", "shard", {}, size=("variable.size * 0.55", "variable.size * 0.28"), color=TINT + ["1"], **rain_common)
    giant_particle("mineadd:hydra_rain_fire", "orb", {}, size=("variable.size * 0.8", "variable.size * 0.35"), color=["1", "math.lerp(0.9, 0.35, variable.particle_random_1)", "0.15", "1"], **rain_common)
    # petir tebal: satu ruas = satu billboard memanjang searah variable.dir sepanjang variable.len, tebal variable.w (berkedip)
    beam = dict(shape=("point", 0, ["variable.dir.x", "variable.dir.y", "variable.dir.z"]), speed="0.05", lifetime="variable.life", facing="lookat_direction")
    giant_particle("mineadd:hydra_beam", "orb", {}, size=("variable.len * 0.62", f"variable.w * (0.55 + math.random(0, 0.45)) * (1 - {AGE} * 0.6)"),
                   color=["1", "1", "1", f"1 - math.pow({AGE}, 3)"], **beam)
    giant_particle("mineadd:hydra_beam_glow", "orb", {}, size=("variable.len * 0.75", f"variable.w * 4 * (1 - {AGE} * 0.5)"),
                   color=TINT + [f"0.65 * (1 - {AGE})"], **beam)
    # rapalan besar: lingkaran sihir raksasa menghadap kamera di depan mulut, membesar & berputar selama variable.life
    giant_particle("mineadd:hydra_sigil", "rune2", {}, size=(f"variable.size * math.min(1, {AGE} * 5)",) * 2, lifetime="variable.life", spin="120",
                   color=HOT[:2] + [HOT[2], f"math.min(1, (1 - {AGE}) * 5)"])
    giant_particle("mineadd:hydra_sigil_ground", "rune", {}, facing="emitter_transform_xz", size=(f"variable.size * math.min(1, {AGE} * 4)",) * 2, lifetime="variable.life", spin="-50",
                   color=TINT + [f"math.min(1, (1 - {AGE}) * 5)"])
    # energi tersedot dari bola radius variable.size ke titik pusat
    giant_particle("mineadd:hydra_gather", "star", {}, size=(f"variable.size * 0.06 * (0.5 + {AGE})",) * 2, lifetime="0.45", count=14,
                   shape=("sphere", "variable.size", "inwards"), speed="variable.size * 2.1", color=HOT + [f"math.min(1, {AGE} * 4)"])
    # awan badai gelap di atas area hujan
    giant_particle("mineadd:hydra_cloud", "smoke", {}, material="particles_blend", rate="variable.rate * 0.08",
                   shape=("disc", "variable.radius", "outwards"), speed="math.random(0.5, 2)", lifetime="2.4 + math.random(0, 1)",
                   size=(f"variable.size * 6 * (0.7 + {AGE} * 0.5)",) * 2, spin="math.random(-10, 10)",
                   color=["0.05 + variable.color.r * 0.12", "0.04 + variable.color.g * 0.1", "0.06 + variable.color.b * 0.12", f"0.6 * math.sin({AGE} * 180)"])


if __name__ == "__main__":
    main()
