"""Tongkat sihir player (5 tingkat) + ikon elemen untuk menu: item BP, ikon 16x16, item_texture.json, resep.

Jalankan dari folder addons/hydra: python3 tools/gen_staffs.py
Statistik tongkat (kekuatan, mana, cooldown, tingkat sihir) ada di behavior_pack/scripts/player_magic.js (STAFFS).
"""
import json
import os
import random

from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.abspath(os.path.join(HERE, ".."))
BP = os.path.join(ROOT, "behavior_pack")
RP = os.path.join(ROOT, "resource_pack")

# kunci, nama, warna gagang, warna permata, bahan resep (tongkat sebelumnya ikut jadi bahan = upgrade)
STAFFS = [
    ("kayu", "Tongkat Kayu", "§a", (110, 75, 40), (150, 110, 255), ["minecraft:stick", "minecraft:stick", "minecraft:amethyst_shard", "minecraft:lapis_lazuli"]),
    ("besi", "Tongkat Besi", "§f", (170, 170, 175), (90, 200, 255), ["mineadd:staff_kayu", "minecraft:iron_ingot", "minecraft:iron_ingot", "minecraft:iron_ingot", "minecraft:redstone"]),
    ("kristal", "Tongkat Kristal", "§b", (120, 80, 170), (230, 150, 255), ["mineadd:staff_besi", "minecraft:amethyst_shard", "minecraft:amethyst_shard", "minecraft:amethyst_shard", "minecraft:gold_ingot", "minecraft:gold_ingot"]),
    ("arcane", "Tongkat Arcane", "§d", (40, 40, 70), (80, 255, 230), ["mineadd:staff_kristal", "minecraft:diamond", "minecraft:diamond", "minecraft:ender_eye", "minecraft:blaze_rod"]),
    ("legenda", "Tongkat Legenda", "§6", (25, 20, 30), (255, 200, 60), ["mineadd:staff_arcane", "minecraft:netherite_ingot", "minecraft:nether_star", "minecraft:echo_shard"]),
]
ELEMENTS = [
    ("ignis", (255, 120, 40)), ("glacies", (120, 210, 255)), ("fulgur", (255, 230, 70)), ("venenum", (120, 255, 80)),
    ("terra", (230, 160, 80)), ("aqua", (60, 230, 220)), ("umbra", (190, 90, 255)),
]


def shade(c, k):
    return tuple(max(0, min(255, int(v * k))) for v in c)


def staff_icon(tier, shaft, gem):
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    # gagang diagonal dari kiri-bawah ke kanan-atas, makin tinggi tingkat makin tebal hiasannya
    for i in range(2, 13):
        x, y = i, 15 - i
        img.putpixel((x, y), shade(shaft, 1.0) + (255,))
        if y + 1 < 16:
            img.putpixel((x, y + 1), shade(shaft, 0.6) + (255,))
    # cincin pengikat
    for i in (5, 8)[: 1 + (tier >= 2)]:
        img.putpixel((i, 15 - i), (220, 200, 120, 255) if tier >= 3 else (200, 200, 205, 255))
    # kepala tongkat: permata + cakar
    cx, cy = 12, 3
    for dx in range(-2, 3):
        for dy in range(-2, 3):
            if abs(dx) + abs(dy) <= 2:
                k = 1.25 if (dx, dy) == (-1, -1) else (0.8 if dx + dy > 1 else 1.0)
                img.putpixel((cx + dx, cy + dy), shade(gem, k) + (255,))
    img.putpixel((cx - 1, cy - 1), (255, 255, 255, 255))
    claw = (230, 190, 70) if tier >= 3 else shade(shaft, 1.2)
    for (x, y) in [(9, 3), (12, 0), (14, 5)][: tier + 1 if tier < 3 else 3]:
        img.putpixel((x, y), claw + (255,))
    if tier >= 4:  # nyala di sekitar permata
        for (x, y) in [(15, 1), (9, 0), (15, 6), (8, 2)]:
            img.putpixel((x, y), gem + (150,))
    return img


def element_icon(glow, seed):
    rnd = random.Random(seed)
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y in range(16):
        for x in range(16):
            d = ((x - 7.5) ** 2 + (y - 7.5) ** 2) ** 0.5
            if d <= 6.5:
                k = 1.15 - d / 9 + rnd.random() * 0.1
                img.putpixel((x, y), shade(glow, k) + (255,))
            elif d <= 7.5:
                img.putpixel((x, y), shade(glow, 0.35) + (255,))
    for (x, y) in [(7, 4), (8, 4), (5, 7), (10, 8), (7, 11), (8, 11), (7, 7), (8, 8)]:
        img.putpixel((x, y), (255, 255, 255, 230))
    return img


def spell_icon(glow, rank, seed):
    """Ikon sihir untuk layar sihir: orb elemen, makin tinggi kelas makin terang dan bergerigi.
    Tanda kelas di pojok: titik (C), 2 titik (B), 3 titik (A), bintang (S), bintang besar (SS)."""
    rnd = random.Random(seed)
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y in range(16):
        for x in range(16):
            dx, dy = x - 7.5, y - 7.5
            d = (dx * dx + dy * dy) ** 0.5
            spikes = 0.55 * rank * max(0.0, __import__("math").cos(6 * __import__("math").atan2(dy, dx)))
            R = min(7.2, 3.6 + rank * 0.45 + spikes)
            if d <= R:
                k = 0.55 + 0.25 * rank / 4 + (1 - d / R) * 0.6 + rnd.random() * 0.08
                img.putpixel((x, y), shade(glow, k) + (255,))
            elif d <= R + 1:
                img.putpixel((x, y), shade(glow, 0.3) + (200,))
    core = (255, 255, 255, 255)
    for (x, y) in [(7, 7), (8, 7), (7, 8), (8, 8)]:
        img.putpixel((x, y), core)
    gold = (255, 215, 90, 255)
    marks = {0: [(1, 14)], 1: [(1, 14), (3, 14)], 2: [(1, 14), (3, 14), (5, 14)],
             3: [(2, 12), (1, 13), (2, 13), (3, 13), (2, 14)],
             4: [(2, 11), (1, 12), (2, 12), (3, 12), (0, 13), (1, 13), (2, 13), (3, 13), (4, 13), (2, 14), (1, 15), (3, 15)]}
    for (x, y) in marks[rank]:
        img.putpixel((x, y), gold)
    return img


def legend_icon():
    import math
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for i, (_, glow) in enumerate(ELEMENTS):
        a = i / 7 * math.pi * 2
        x, y = int(round(7.5 + math.cos(a) * 5.5)), int(round(7.5 + math.sin(a) * 5.5))
        for dx in (0, 1):
            for dy in (0, 1):
                if 0 <= x + dx < 16 and 0 <= y + dy < 16:
                    img.putpixel((x + dx, y + dy), glow + (255,))
    for y in range(5, 11):
        for x in range(5, 11):
            if (x - 7.5) ** 2 + (y - 7.5) ** 2 <= 7:
                img.putpixel((x, y), (255, 255, 240, 255))
    return img


def lock_icon():
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for x in range(4, 12):
        for y in range(7, 14):
            img.putpixel((x, y), (90, 90, 95, 255) if 4 < x < 11 and 7 < y < 13 else (50, 50, 55, 255))
    for (x, y) in [(5, 6), (5, 5), (5, 4), (6, 3), (7, 3), (8, 3), (9, 3), (10, 4), (10, 5), (10, 6)]:
        img.putpixel((x, y), (140, 140, 150, 255))
    img.putpixel((7, 9), (20, 20, 20, 255)); img.putpixel((8, 9), (20, 20, 20, 255)); img.putpixel((7, 10), (20, 20, 20, 255))
    return img


def write(path, data):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(data, f, indent=1, ensure_ascii=False)


def main():
    tex_dir = os.path.join(RP, "textures", "items")
    os.makedirs(tex_dir, exist_ok=True)
    textures = {}
    for tier, (key, name, color, shaft, gem, mats) in enumerate(STAFFS):
        ident = f"mineadd:staff_{key}"
        tex = f"mineadd_staff_{key}"
        staff_icon(tier, shaft, gem).save(os.path.join(tex_dir, tex + ".png"))
        textures[tex] = {"textures": f"textures/items/{tex}"}
        write(os.path.join(BP, "items", f"staff_{key}.json"), {"format_version": "1.21.60", "minecraft:item": {
            "description": {"identifier": ident, "menu_category": {"category": "equipment"}},
            "components": {
                "minecraft:icon": {"textures": {"default": tex}},
                "minecraft:display_name": {"value": f"{color}{name}"},
                "minecraft:max_stack_size": 1,
                "minecraft:hand_equipped": True,
                "minecraft:glint": tier >= 3,
                # bisa ditahan seperti busur: ketuk = sihir, tahan = ultimate (lihat scripts/player_magic.js)
                "minecraft:use_modifiers": {"use_duration": 3600, "movement_modifier": 0.6},
                "minecraft:use_animation": "bow",
            },
        }})
        write(os.path.join(BP, "recipes", f"staff_{key}.json"), {"format_version": "1.21.60", "minecraft:recipe_shapeless": {
            "description": {"identifier": f"mineadd:recipe_staff_{key}"},
            "tags": ["crafting_table"],
            "ingredients": [{"item": m} for m in mats],
            "result": {"item": ident},
            "unlock": [{"item": mats[0]}],
        }})
    for i, (key, glow) in enumerate(ELEMENTS):
        tex = f"mineadd_el_{key}"
        element_icon(glow, i).save(os.path.join(tex_dir, tex + ".png"))
    for i, (key, glow) in enumerate(ELEMENTS):
        for rank in range(5):
            spell_icon(glow, rank, i * 10 + rank).save(os.path.join(tex_dir, f"mineadd_sp_{key}_{rank}.png"))
    legend_icon().save(os.path.join(tex_dir, "mineadd_sp_legend.png"))
    lock_icon().save(os.path.join(tex_dir, "mineadd_lock.png"))
    write(os.path.join(RP, "textures", "item_texture.json"), {"resource_pack_name": "mineadd_hydra", "texture_name": "atlas.items", "texture_data": textures})
    print(f"{len(STAFFS)} tongkat + {len(ELEMENTS)} ikon elemen dibuat")


if __name__ == "__main__":
    main()
