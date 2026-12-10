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
SW = 64

# Sprite 16x16 di sheet 64x64
SPRITES = {"orb": (0, 0), "star": (16, 0), "shard": (32, 0), "smoke": (48, 0), "rock": (0, 16), "drop": (16, 16), "ring": (32, 16), "bubble": (48, 16)}

AGE = "variable.particle_age / variable.particle_lifetime"
FADE = f"1 - {AGE}"
TINT = ["variable.color.r", "variable.color.g", "variable.color.b"]


def sprite_sheet():
    img = Image.new("RGBA", (SW, SW), (0, 0, 0, 0))
    rnd = random.Random(3)

    def draw(name, fn):
        x0, y0 = SPRITES[name]
        for y in range(16):
            for x in range(16):
                img.putpixel((x0 + x, y0 + y), fn(x - 7.5, y - 7.5))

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

    for name, fn in (("orb", orb), ("star", star), ("shard", shard), ("smoke", smoke), ("rock", rock), ("drop", drop), ("ring", ring), ("bubble", bubble)):
        draw(name, fn)
    path = os.path.join(RP, SHEET + ".png")
    os.makedirs(os.path.dirname(path), exist_ok=True)
    img.save(path)


def particle(ident, *, material="particles_add", sprite="orb", count=10, lifetime="0.6", shape=("sphere", 0.2, "outwards"),
             speed="1", accel=(0, 0, 0), drag=0.0, size="0.15", color=None, spin=None, collide=False):
    comps = {
        "minecraft:emitter_rate_instant": {"num_particles": count},
        "minecraft:emitter_lifetime_once": {"active_time": 0.05},
        "minecraft:particle_lifetime_expression": {"max_lifetime": lifetime},
        "minecraft:particle_initial_speed": speed,
        "minecraft:particle_motion_dynamic": {"linear_acceleration": list(accel), "linear_drag_coefficient": drag},
        "minecraft:particle_appearance_billboard": {
            "size": [size, size],
            "facing_camera_mode": "rotate_xyz",
            "uv": {"texture_width": SW, "texture_height": SW, "uv": list(SPRITES[sprite]), "uv_size": [16, 16]},
        },
        "minecraft:particle_appearance_tinting": {"color": color or TINT + [FADE]},
    }
    kind, radius, direction = shape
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
    particle("mineadd:hydra_mist", material="particles_blend", sprite="smoke", count=2, lifetime="0.8 + math.random(0, 0.4)", shape=("sphere", 0.5, "outwards"), speed="math.random(0.2, 0.5)", accel=(0, 0.3, 0), drag=1, size=f"0.3 + {AGE} * 0.3", color=TINT + [f"0.45 * ({FADE})"])
    particle("mineadd:hydra_charge", sprite="orb", count=6, lifetime="0.35", shape=("sphere", 1.4, "inwards"), speed="3.5", size=f"0.12 + {AGE} * 0.1")
    particle("mineadd:hydra_flash", sprite="orb", count=1, lifetime="0.18", shape=("point", 0, "outwards"), speed="0", size=f"2.2 * ({FADE})")
    particle("mineadd:hydra_shockwave", sprite="orb", count=48, lifetime="0.55", shape=("disc", 0.6, "outwards"), speed="14", drag=3, size=f"0.35 * ({FADE})")
    particle("mineadd:hydra_vortex", sprite="star", count=36, lifetime="0.9", shape=("disc", 7, "inwards"), speed="7", accel=(0, 1.5, 0), size=f"0.14 + {AGE} * 0.1")
    particle("mineadd:hydra_ring", sprite="ring", count=1, lifetime="0.45", shape=("point", 0, "outwards"), speed="0", size=f"0.4 + {AGE} * 3", color=TINT + [FADE])
    # api
    particle("mineadd:hydra_flame", sprite="orb", count=3, lifetime="0.45 + math.random(0, 0.25)", shape=("sphere", 0.25, "outwards"), speed="math.random(0.2, 0.8)", accel=(0, 2.5, 0), drag=1.5, size=f"0.28 + {AGE} * 0.35",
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
    particle("mineadd:hydra_bolt", sprite="star", count=2, lifetime="0.4", shape=("sphere", 0.15, "outwards"), speed="math.random(0, 0.4)", size=f"0.3 * ({FADE})")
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
    print("partikel + sprite sheet dibuat")


if __name__ == "__main__":
    main()
