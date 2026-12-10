"""Bikin dist/preview.html: preview 3D hydra di browser, tanpa Minecraft.

Jalankan dari folder addons/hydra: python3 tools/build_preview.py
Semua data (geometry, animasi, render controller, tekstur) dibaca dari
resource_pack/ lalu ditanam ke satu file HTML, jadi preview selalu sama
dengan yang dipakai game.
"""
import base64
import glob
import json
import os
import re
import subprocess

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.abspath(os.path.join(HERE, ".."))
RP = os.path.join(ROOT, "resource_pack")
BP = os.path.join(ROOT, "behavior_pack")


def load(path):
    with open(path, encoding="utf-8") as f:
        return json.load(f)


def main():
    geometry = {}
    for p in glob.glob(os.path.join(RP, "models", "**", "*.json"), recursive=True):
        for g in load(p)["minecraft:geometry"]:
            geometry[g["description"]["identifier"]] = g
    animations = {}
    for p in glob.glob(os.path.join(RP, "animations", "*.json")):
        animations.update(load(p)["animations"])
    rcs = {}
    for p in glob.glob(os.path.join(RP, "render_controllers", "*.json")):
        rcs.update(load(p)["render_controllers"])
    entities = {}
    for p in glob.glob(os.path.join(RP, "entity", "*.json")):
        d = load(p)["minecraft:client_entity"]["description"]
        role = {"mineadd:hydra": "body", "mineadd:hydra_head": "head"}.get(d["identifier"])
        if role:
            entities[role] = d
    textures = {}
    for d in entities.values():
        for t in d["textures"].values():
            with open(os.path.join(RP, t + ".png"), "rb") as f:
                textures[t] = "data:image/png;base64," + base64.b64encode(f.read()).decode()

    # Seat dan nama kepala diambil dari behavior pack supaya tidak dobel sumber.
    seats = [s["position"] for s in load(os.path.join(BP, "entities", "hydra.json"))["minecraft:entity"]["components"]["minecraft:rideable"]["seats"]]
    config = open(os.path.join(BP, "scripts", "config.js"), encoding="utf-8").read()
    # posisi kepala sebenarnya (seat di hydra.json kini = pangkal leher)
    bs = re.search(r"const BASE_SEATS = \[(.*?)\];", config, re.S).group(1)
    head_at = [[float(a), float(b), float(c)] for a, b, c in re.findall(r"x: ([-\d.]+), y: ([-\d.]+), z: ([-\d.]+)", bs)]
    heads = []
    for m in re.finditer(r'name: "(\w+)",\s*title: "([^"]+)",\s*color: \{ red: ([\d.]+), green: ([\d.]+), blue: ([\d.]+)', config):
        r, g, b = (int(float(x) * 255) for x in m.group(3, 4, 5))
        heads.append({"name": m.group(1), "title": m.group(2), "css": f"rgb({r},{g},{b})", "rgb": [float(x) for x in m.group(3, 4, 5)]})
    scale = float(re.search(r"SCALE = ([\d.]+)", open(os.path.join(BP, "scripts", "scale.js"), encoding="utf-8").read()).group(1))
    m = re.search(r"CHARGE_TICKS = \[([\d, ]+)\]", config)
    charge_ticks = [int(x) for x in m.group(1).split(",")]

    # Partikel: definisi asli + sprite sheet, dimainkan ulang oleh preview.
    particles = {}
    for p in glob.glob(os.path.join(RP, "particles", "*.json")):
        d = load(p)["particle_effect"]
        particles[d["description"]["identifier"]] = d
    sheets = {}
    for d in particles.values():
        t = d["description"]["basic_render_parameters"]["texture"]
        if t not in sheets:
            with open(os.path.join(RP, t + ".png"), "rb") as f:
                sheets[t] = "data:image/png;base64," + base64.b64encode(f.read()).decode()

    # ikon item/sihir untuk tiruan layar sihir (form Bedrock) di preview
    icons = {}
    for f in glob.glob(os.path.join(RP, "textures", "items", "mineadd_*.png")):
        with open(f, "rb") as fh:
            icons["textures/items/" + os.path.basename(f)[:-4]] = "data:image/png;base64," + base64.b64encode(fh.read()).decode()
    data = {"icons": icons, "geometry": geometry, "animations": animations, "render_controllers": rcs, "entities": entities, "textures": textures, "seats": seats, "headAt": head_at, "heads": heads, "particles": particles, "sheets": sheets, "chargeTicks": charge_ticks, "scale": scale}
    html = open(os.path.join(HERE, "preview_template.html"), encoding="utf-8").read()
    # Skill tambahan: kode asli skills3.js dibundel (esbuild) dengan pengganti API Minecraft.
    bundle = subprocess.run(["node", os.path.join(HERE, "bundle_preview.mjs")], check=True, capture_output=True, text=True).stdout
    html = html.replace("/*SKILLS3*/", bundle.replace("</", "<\\/"))
    html = html.replace("/*DATA*/null", json.dumps(data, separators=(",", ":")).replace("</", "<\\/"))
    os.makedirs(os.path.join(ROOT, "dist"), exist_ok=True)
    out = os.path.join(ROOT, "dist", "preview.html")
    with open(out, "w", encoding="utf-8") as f:
        f.write(html)
    print(f"{out} ({len(html) // 1024} KB, {len(heads)} kepala)")


if __name__ == "__main__":
    main()
