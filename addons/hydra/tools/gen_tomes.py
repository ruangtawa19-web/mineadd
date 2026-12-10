"""Kitab sihir player (7 elemen): item BP, ikon 16x16, item_texture.json, resep, nama.

Jalankan dari folder addons/hydra: python3 tools/gen_tomes.py
"""
import json
import os
import random

from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.abspath(os.path.join(HERE, ".."))
BP = os.path.join(ROOT, "behavior_pack")
RP = os.path.join(ROOT, "resource_pack")

# kunci, nama, warna sampul, warna rune, bahan khas
TOMES = [
    ("ignis", "Kitab Api", (150, 30, 15), (255, 190, 60), "minecraft:blaze_powder"),
    ("glacies", "Kitab Es", (40, 90, 150), (190, 240, 255), "minecraft:packed_ice"),
    ("fulgur", "Kitab Petir", (120, 100, 20), (255, 245, 120), "minecraft:copper_ingot"),
    ("venenum", "Kitab Racun", (40, 90, 30), (170, 255, 90), "minecraft:spider_eye"),
    ("terra", "Kitab Bumi", (95, 65, 35), (230, 180, 110), "minecraft:obsidian"),
    ("aqua", "Kitab Air", (20, 90, 120), (120, 240, 240), "minecraft:prismarine_shard"),
    ("umbra", "Kitab Bayangan", (45, 15, 70), (210, 120, 255), "minecraft:ender_pearl"),
]


def icon(cover, rune, seed):
    rnd = random.Random(seed)
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    dark = tuple(int(c * 0.55) for c in cover)
    for y in range(2, 15):
        for x in range(2, 14):
            if x == 2:  # punggung buku
                c = dark
            elif x == 13 or y == 14:  # tepi halaman
                c = (235, 225, 200)
            else:
                k = 0.85 + rnd.random() * 0.25
                c = tuple(min(255, int(v * k)) for v in cover)
            img.putpixel((x, y), c + (255,))
    # rune menyala di sampul (belah ketupat + titik tengah)
    for (x, y) in [(8, 5), (7, 6), (9, 6), (6, 8), (10, 8), (7, 10), (9, 10), (8, 11), (8, 8)]:
        img.putpixel((x, y), rune + (255,))
    for (x, y) in [(8, 7), (7, 8), (9, 8), (8, 9)]:
        img.putpixel((x, y), tuple(int(v * 0.7) for v in rune) + (255,))
    return img


def write(path, data):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(data, f, indent=1, ensure_ascii=False)


def main():
    textures = {}
    for i, (key, name, cover, rune, mat) in enumerate(TOMES):
        ident = f"mineadd:tome_{key}"
        tex = f"mineadd_tome_{key}"
        os.makedirs(os.path.join(RP, "textures", "items"), exist_ok=True)
        icon(cover, rune, i).save(os.path.join(RP, "textures", "items", tex + ".png"))
        textures[tex] = {"textures": f"textures/items/{tex}"}
        write(os.path.join(BP, "items", f"tome_{key}.json"), {"format_version": "1.21.60", "minecraft:item": {
            "description": {"identifier": ident, "menu_category": {"category": "equipment"}},
            "components": {
                "minecraft:icon": {"textures": {"default": tex}},
                "minecraft:display_name": {"value": f"§d{name}"},
                "minecraft:max_stack_size": 1,
                "minecraft:glint": True,
                # bisa ditahan seperti busur: ketuk = sihir, tahan = ultimate (lihat scripts/player_magic.js)
                "minecraft:use_modifiers": {"use_duration": 3600, "movement_modifier": 0.5},
                "minecraft:use_animation": "bow",
            },
        }})
        write(os.path.join(BP, "recipes", f"tome_{key}.json"), {"format_version": "1.21.60", "minecraft:recipe_shapeless": {
            "description": {"identifier": f"mineadd:recipe_tome_{key}"},
            "tags": ["crafting_table"],
            "ingredients": [{"item": "minecraft:book"}, {"item": mat}, {"item": mat}, {"item": "minecraft:amethyst_shard"}, {"item": "minecraft:diamond"}],
            "result": {"item": ident},
            "unlock": [{"item": "minecraft:book"}],
        }})
    write(os.path.join(RP, "textures", "item_texture.json"), {"resource_pack_name": "mineadd_hydra", "texture_name": "atlas.items", "texture_data": textures})
    print(f"{len(TOMES)} kitab sihir dibuat")


if __name__ == "__main__":
    main()
