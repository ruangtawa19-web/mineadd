"""Buat file JSON UI roda sihir + tekstur UI/partikel untuk add-on tes sihir.

Jalankan dari folder addons/sihir: python3 tools/gen_ui.py

Cara kerja roda (pola yang terbukti jalan di Bedrock stable):
- Script membuka ActionFormData biasa. Judulnya diberi penanda tersembunyi (MARK8 / MARK6).
- server_form.json TIDAK menyalin file vanilla. Hanya:
  1. main_screen_content: modifications insert_back -> panel roda kita (tampil kalau judul berisi penanda).
  2. long_form: bungkus form vanilla, disembunyikan kalau judul berisi penanda.
- Tombol roda = anak collection_panel "form_buttons" dengan collection_index, jadi urutan tombol
  di script = urutan slot di roda. Ikon dari #form_button_texture (path ikon yang dikirim script).
"""
import json
import math
import os

from PIL import Image, ImageDraw, ImageFilter

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), ".."))
RP = os.path.join(ROOT, "resource_pack")

# Penanda judul. Harus sama dengan MARK8/MARK6 di behavior_pack/scripts/main.js.
MARK10 = "§1§0§r"  # roda 10 slot (loadout) + tombol tengah
MARK8 = "§1§8§r"  # roda 8 slot + tombol tengah
MARK6 = "§1§6§r"  # roda 5 slot + tombol tengah

WHEEL = 190  # ukuran roda (satuan UI; layar HP landscape kira-kira setinggi 240-260)
SLOT = 34
TEX = "textures/ui/mineadd_roda"


def title_has(mark):
    return f"(not ((#title_text - '{mark}') = #title_text))"


def slot_button(name, index, x, y, center=False):
    """Satu tombol roda. x,y = pusat slot relatif pusat roda."""
    size = 28 if center else SLOT
    icon = 15 if center else 22
    img = lambda tex: {
        "type": "image",
        "texture": tex,
        "size": ["100%", "100%"],
        "layer": 1,
    }
    content = lambda ring: [
        {"ring": img(ring)},
        {
            "icon": {
                "type": "image",
                "size": [icon, icon],
                "layer": 3,
                "bindings": [
                    {
                        "binding_name": "#form_button_texture",
                        "binding_name_override": "#texture",
                        "binding_type": "collection",
                        "binding_collection_name": "form_buttons",
                    },
                    {
                        "binding_name": "#form_button_texture_file_system",
                        "binding_name_override": "#texture_file_system",
                        "binding_type": "collection",
                        "binding_collection_name": "form_buttons",
                    },
                ],
            }
        },
    ]
    label = {
        "name": {
            "type": "label",
            "text": "#form_button_text",
            "size": [64, "default"],
            "font_scale_factor": 0.7,
            "color": [1, 1, 1],
            "shadow": True,
            "text_alignment": "center",
            "anchor_from": "center",
            "anchor_to": "top_middle",
            "offset": [0, size / 2 + 1],
            "layer": 5,
            "bindings": [
                {
                    "binding_name": "#form_button_text",
                    "binding_type": "collection",
                    "binding_collection_name": "form_buttons",
                }
            ],
        }
    }
    return {
        f"{name}@common.button": {
            "size": [size, size],
            "anchor_from": "center",
            "anchor_to": "center",
            "offset": [round(x, 1), round(y, 1)],
            "layer": 6,
            "collection_index": index,
            "$pressed_button_name": "button.form_button_click",
            "bindings": [
                {"binding_type": "collection_details", "binding_collection_name": "form_buttons"}
            ],
            "controls": [
                {"default": {"type": "panel", "size": ["100%", "100%"], "controls": content(f"{TEX}_slot")}},
                {"hover": {"type": "panel", "size": ["100%", "100%"], "controls": content(f"{TEX}_slot_on")}},
                {"pressed": {"type": "panel", "size": ["100%", "100%"], "controls": content(f"{TEX}_slot_on")}},
                label,
            ],
        }
    }


def wheel(mark, ring_count, radius):
    """Roda: ring_count slot melingkar (index 0..n-1) + 1 tombol tengah (index n)."""
    buttons = []
    for i in range(ring_count):
        a = -math.pi / 2 + i * 2 * math.pi / ring_count
        buttons.append(slot_button(f"s{i}", i, math.cos(a) * radius, math.sin(a) * radius))
    buttons.append(slot_button("tengah", ring_count, 0, 0, center=True))
    return {
        "type": "panel",
        "size": [0, 0],
        "layer": 100,
        "controls": [
            {
                "roda": {
                    "type": "input_panel",
                    "modal": True,
                    "size": [WHEEL, WHEEL],
                    "anchor_from": "center",
                    "anchor_to": "center",
                    "layer": 1,
                    "bindings": [
                        {"binding_name": "#title_text"},
                        {
                            "binding_type": "view",
                            "source_property_name": title_has(mark),
                            "target_property_name": "#visible",
                        },
                    ],
                    "controls": [
                        {"bg": {"type": "image", "texture": f"{TEX}_bg", "size": ["100%", "100%"], "layer": 1}},
                        {
                            # Teks keterangan (body form): mana, sihir aktif, target.
                            "info": {
                                "type": "label",
                                "text": "#form_text",
                                "size": [150, "default"],
                                "color": [0.75, 0.9, 1],
                                "shadow": True,
                                "font_scale_factor": 0.8,
                                "text_alignment": "center",
                                "anchor_from": "top_middle",
                                "anchor_to": "bottom_middle",
                                "offset": [0, -4],
                                "layer": 5,
                                "bindings": [{"binding_name": "#form_text"}],
                            }
                        },
                        {
                            "grid": {
                                "type": "collection_panel",
                                "size": ["100%", "100%"],
                                "layer": 3,
                                "collection_name": "form_buttons",
                                "controls": buttons,
                            }
                        },
                    ],
                }
            }
        ],
    }


def server_form():
    hide_vanilla = " and ".join(f"((#title_text - '{m}') = #title_text)" for m in (MARK10, MARK8, MARK6))
    hide_vanilla = f"({hide_vanilla})"
    return {
        "namespace": "server_form",
        "main_screen_content": {
            "modifications": [
                {
                    "array_name": "controls",
                    "operation": "insert_back",
                    "value": [
                        {"mineadd_roda10@server_form.mineadd_roda10": {}},
                        {"mineadd_roda8@server_form.mineadd_roda8": {}},
                        {"mineadd_roda6@server_form.mineadd_roda6": {}},
                    ],
                }
            ]
        },
        "long_form": {
            "type": "panel",
            "size": [225, 200],
            "controls": [
                {
                    "mineadd_vanilla@common_dialogs.main_panel_no_buttons": {
                        "$title_panel": "common_dialogs.standard_title_label",
                        "$title_size": ["100% - 15px", 10],
                        "$title_max_size": ["100% - 15px", 10],
                        "size": [225, 200],
                        "$text_name": "#title_text",
                        "$title_text_binding_type": "none",
                        "$child_control": "server_form.long_form_panel",
                        "layer": 2,
                        "bindings": [
                            {"binding_name": "#title_text"},
                            {"binding_type": "view", "source_property_name": hide_vanilla, "target_property_name": "#visible"},
                        ],
                    }
                }
            ],
        },
        "mineadd_roda10": wheel(MARK10, 10, 72),
        "mineadd_roda8": wheel(MARK8, 8, 66),
        "mineadd_roda6": wheel(MARK6, 5, 62),
    }


def textures():
    out = os.path.join(RP, "textures", "ui")
    os.makedirs(out, exist_ok=True)
    S = 256
    # Latar roda: cincin gelap transparan (game tetap kelihatan), tengah bolong.
    bg = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    d = ImageDraw.Draw(bg)
    d.ellipse([4, 4, S - 5, S - 5], fill=(18, 10, 38, 110), outline=(210, 190, 255, 150), width=3)
    d.ellipse([84, 84, S - 85, S - 85], fill=(0, 0, 0, 0), outline=(210, 190, 255, 90), width=2)
    hole = Image.new("L", (S, S), 255)
    ImageDraw.Draw(hole).ellipse([86, 86, S - 87, S - 87], fill=0)
    bg.putalpha(Image.composite(bg.getchannel("A"), Image.new("L", (S, S), 0), hole))
    bg.save(os.path.join(out, "mineadd_roda_bg.png"))

    def ring(path, fill, line, glow):
        n = 64
        im = Image.new("RGBA", (n, n), (0, 0, 0, 0))
        if glow:
            g = Image.new("RGBA", (n, n), (0, 0, 0, 0))
            ImageDraw.Draw(g).ellipse([2, 2, n - 3, n - 3], outline=glow, width=6)
            im = Image.alpha_composite(im, g.filter(ImageFilter.GaussianBlur(2)))
        dd = ImageDraw.Draw(im)
        dd.ellipse([5, 5, n - 6, n - 6], fill=fill, outline=line, width=3)
        im.save(os.path.join(out, path))

    ring("mineadd_roda_slot.png", (0, 0, 0, 90), (255, 255, 255, 120), None)
    ring("mineadd_roda_slot_on.png", (255, 216, 96, 80), (255, 216, 96, 255), (255, 216, 96, 200))

    # Titik partikel putih bercahaya (diwarnai script lewat variable.color).
    p = os.path.join(RP, "textures", "particle")
    os.makedirs(p, exist_ok=True)
    n = 16
    dot = Image.new("RGBA", (n, n), (0, 0, 0, 0))
    for yy in range(n):
        for xx in range(n):
            r = math.hypot(xx - 7.5, yy - 7.5) / 7.5
            a = max(0.0, 1 - r) ** 1.6
            dot.putpixel((xx, yy), (255, 255, 255, int(255 * a)))
    dot.save(os.path.join(p, "mineadd_ts_dot.png"))


def write(path, obj):
    full = os.path.join(RP, path)
    os.makedirs(os.path.dirname(full), exist_ok=True)
    with open(full, "w", encoding="utf-8") as f:
        json.dump(obj, f, indent=1, ensure_ascii=False)


def main():
    write("ui/server_form.json", server_form())
    write("ui/_ui_defs.json", {"ui_defs": ["ui/server_form.json"]})
    items = sorted(f[:-4] for f in os.listdir(os.path.join(RP, "textures", "items")) if f.endswith(".png"))
    write(
        "textures/item_texture.json",
        {
            "resource_pack_name": "mineadd_sihir",
            "texture_name": "atlas.items",
            "texture_data": {k: {"textures": f"textures/items/{k}"} for k in items},
        },
    )
    textures()
    print("server_form.json, _ui_defs.json, item_texture.json, tekstur UI ditulis")


if __name__ == "__main__":
    main()
