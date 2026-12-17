#!/usr/bin/env python3
"""Generator resource pack "Mineadd Visuals" (mode grafis biasa, BUKAN Vibrant Visuals).

Tahap 1 (dasar): langit, kabut per bioma, air, palet rumput/daun, matahari, bulan, awan.

Pakai:
  python3 generate.py <path ke bedrock-samples/resource_pack> <folder output pack>

Semua tekstur dibuat dengan kode (numpy + Pillow). File JSON bioma & kabut disalin dari
bedrock-samples (vanilla) lalu hanya field yang perlu yang diubah, supaya tidak ada field karangan.
"""
import colorsys
import copy
import json
import math
import os
import sys

import numpy as np
from PIL import Image

PACK_NAME = "Mineadd Visuals"
HEADER_UUID = "482a68aa-9c9f-4dda-97ba-cda15db0f9e6"
MODULE_UUID = "583d3978-be2b-47ea-bf90-71265eef3cd6"
VERSION = [1, 0, 0]
MIN_ENGINE = [1, 21, 120]  # format client_biome vanilla yang disalin = 1.21.120

RNG = np.random.default_rng(1907)

# ---------------------------------------------------------------- palet per kelompok bioma
# sky: warna langit; fog: warna kabut udara (juga mewarnai cakrawala); fs: fog_start (relatif jarak render)
# water: warna permukaan air; op: opacity permukaan; uw: warna kabut bawah air; uw_end: jarak pandang bawah air
GROUPS = {
    "temperate": dict(sky="#78A7FF", fog="#B9D7F2", fs=0.62, water="#3FB6D3", op=0.55, uw="#2C8FB0", uw_end=72),
    "cherry":    dict(sky="#86AEFF", fog="#F2D6E4", fs=0.58, water="#4BC0D8", op=0.55, uw="#3396B4", uw_end=72),
    "warm":      dict(sky="#8DB6FF", fog="#E8D7B0", fs=0.55, water="#3FC3CF", op=0.55, uw="#2D9AA8", uw_end=72),
    "jungle":    dict(sky="#7AACF5", fog="#B4D6C6", fs=0.50, water="#33B9B5", op=0.58, uw="#24908C", uw_end=64),
    "swamp":     dict(sky="#7E9FD8", fog="#A7BC9E", fs=0.45, water="#4E9483", op=0.70, uw="#3A7366", uw_end=48),
    "cold":      dict(sky="#7FA2EE", fog="#CBDDEE", fs=0.58, water="#3D93D6", op=0.55, uw="#2A6FA8", uw_end=72),
    "mountain":  dict(sky="#7CA4F7", fog="#C3D6E8", fs=0.62, water="#3FA8D6", op=0.55, uw="#2C84B0", uw_end=72),
    "ocean":     dict(sky="#78A7FF", fog="#ADD0EE", fs=0.66, water="#3AB4D8", op=0.52, uw="#2A8DB8", uw_end=80),
    "warm_ocean":dict(sky="#84AEFF", fog="#B2D8EE", fs=0.66, water="#40D2E2", op=0.48, uw="#2FB0C4", uw_end=88),
    "cold_ocean":dict(sky="#7AA0EC", fog="#C0D6EC", fs=0.62, water="#3A86CC", op=0.55, uw="#2A64A0", uw_end=72),
    "mushroom":  dict(sky="#8AA8F0", fog="#CDBEDD", fs=0.55, water="#4AA6CF", op=0.55, uw="#3682A8", uw_end=64),
}

# bioma yang SENGAJA tidak disentuh (Nether, End, gua, pale garden, dan bioma yang format_version-nya
# lebih baru dari 1.21.120 supaya pack tetap jalan di versi game yang sedikit lebih lama)
SKIP = {
    "hell", "crimson_forest", "warped_forest", "soulsand_valley", "basalt_deltas", "the_end",
    "deep_dark", "lush_caves", "dripstone_caves", "ice_caves", "sulfur_caves", "pale_garden",
    "dappled_forest",
}


def group_of(name: str) -> str:
    n = name
    if "cherry" in n:
        return "cherry"
    if "mushroom" in n:
        return "mushroom"
    if "swamp" in n:
        return "swamp"
    if "warm_ocean" in n or "lukewarm" in n:
        return "warm_ocean"
    if "frozen_ocean" in n or "cold_ocean" in n:
        return "cold_ocean"
    if "ocean" in n:
        return "ocean"
    if "jungle" in n:
        return "jungle"
    if any(k in n for k in ("desert", "mesa", "savanna")):
        return "warm"
    if any(k in n for k in ("cold", "ice", "frozen", "snow", "taiga", "grove", "jagged", "frozen_peaks")):
        return "cold"
    if any(k in n for k in ("extreme_hills", "stony", "stone_beach", "meadow")):
        return "mountain"
    return "temperate"


# ---------------------------------------------------------------- util
def save_png(arr, path):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    Image.fromarray(np.clip(arr, 0, 255).astype(np.uint8), "RGBA").save(path, optimize=True)


def write_json(obj, path):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(obj, f, indent=2, ensure_ascii=False)
        f.write("\n")


def hex_rgb(h):
    h = h.lstrip("#")
    return np.array([int(h[i:i + 2], 16) for i in (0, 2, 4)], float)


def tile_noise(size, cells, seed_rng, octaves=4):
    """Value noise yang tileable (mulus di tepi), 0..1."""
    out = np.zeros((size, size))
    amp, tot = 1.0, 0.0
    c = cells
    for _ in range(octaves):
        g = seed_rng.random((c, c))
        ys = np.arange(size) * c / size
        y0 = np.floor(ys).astype(int)
        fy = ys - y0
        fy = fy * fy * (3 - 2 * fy)
        y1 = (y0 + 1) % c
        a = g[y0][:, y0] * (1 - fy)[None, :] + g[y0][:, y1] * fy[None, :]
        b = g[y1][:, y0] * (1 - fy)[None, :] + g[y1][:, y1] * fy[None, :]
        out += amp * (a * (1 - fy)[:, None] + b * fy[:, None])
        tot += amp
        amp *= 0.5
        c *= 2
    return out / tot


# ---------------------------------------------------------------- tekstur
def make_sun():
    s = 32
    img = np.zeros((s, s, 4))
    img[..., 3] = 255
    c = (s - 1) / 2
    yy, xx = np.mgrid[0:s, 0:s]
    d = np.maximum(abs(xx - c), abs(yy - c))  # jarak "kotak" -> bentuk blok khas Minecraft
    core = d <= 3.5
    ring1 = (d > 3.5) & (d <= 4.5)
    img[..., :3] = 0
    # cahaya luar bertingkat (dikuantisasi supaya tetap pixel art)
    glow = np.clip(1 - (d - 4.5) / 9.0, 0, 1) ** 1.6
    glow = np.round(glow * 5) / 5
    img[..., 0] += glow * 70
    img[..., 1] += glow * 52
    img[..., 2] += glow * 16
    img[ring1, :3] = [255, 214, 92]
    img[core, :3] = [255, 247, 205]
    # bintik terang 2x2 di inti (detail)
    img[13:15, 13:15, :3] = [255, 255, 240]
    img[16:18, 16:18, :3] = [255, 236, 170]
    return img


def make_moon_phases():
    cell = 32
    W, H = cell * 4, cell * 2
    img = np.zeros((H, W, 4))
    img[..., 3] = 255
    # piringan bulan kotak membulat 14x14, kawah dibuat dengan noise
    base = np.zeros((cell, cell, 3))
    c = (cell - 1) / 2
    yy, xx = np.mgrid[0:cell, 0:cell]
    r = 4.6
    dist = np.maximum(abs(xx - c), abs(yy - c)) + 0.35 * np.minimum(abs(xx - c), abs(yy - c)) / r
    disc = dist <= r
    n = tile_noise(cell, 4, np.random.default_rng(7), 3)
    shade = 0.80 + 0.25 * n
    col = np.array([214, 222, 236])
    base[disc] = col * shade[disc][:, None]
    craters = [(14, 14, 1), (17, 17, 1), (13, 18, 0), (18, 13, 0)]
    for (cy, cx, rr) in craters:
        m = (np.maximum(abs(yy - cy), abs(xx - cx)) <= rr) & disc
        base[m] *= 0.72
    glow = np.clip(1 - (dist - r) / 6, 0, 1) ** 1.5 * (~disc)
    glow = np.round(glow * 3) / 3
    # urutan fase vanilla: baris 1 = purnama..sabit tua, baris 2 = bulan mati..cembung muda
    phases = [1.0, 0.75, 0.5, 0.25, 0.0, -0.25, -0.5, -0.75]
    x0, x1 = c - r, c + r
    for i, p in enumerate(phases):
        lit = np.zeros((cell, cell), bool)
        frac = (xx - x0) / (x1 - x0)  # 0..1 dari kiri ke kanan
        if p >= 0:  # menyusut: bagian terang di kiri
            lit = frac <= p if p < 1 else np.ones_like(lit)
        else:
            lit = frac >= 1 + p
        tile = np.zeros((cell, cell, 3))
        tile[disc] = base[disc] * 0.10  # sisi gelap samar
        tile[disc & lit] = base[disc & lit]
        g = glow * (abs(p) if p != 0 else 0.0)
        tile += g[..., None] * np.array([40, 48, 70])
        r_, c_ = divmod(i, 4)
        img[r_ * cell:(r_ + 1) * cell, c_ * cell:(c_ + 1) * cell, :3] = tile
    return img


def make_clouds():
    s = 256
    n = tile_noise(s, 28, np.random.default_rng(42), 3)
    # sedikit "gumpalan" lebih bulat: haluskan dengan rata-rata tetangga yang wrap
    for _ in range(1):
        n = (n + np.roll(n, 1, 0) + np.roll(n, -1, 0) + np.roll(n, 1, 1) + np.roll(n, -1, 1)) / 5
    thr = np.quantile(n, 1 - 0.27)  # cakupan ~27%, sama dengan vanilla
    m = n > thr
    # buang bintik tunggal yang terlihat aneh sebagai awan 1 blok
    nb = sum(np.roll(np.roll(m, dy, 0), dx, 1) for dy in (-1, 0, 1) for dx in (-1, 0, 1)) - m
    m &= nb >= 3
    img = np.zeros((s, s, 4))
    img[..., :3] = 255
    img[..., 3] = np.where(m, 255, 0)
    return img


def water_frames(fw, nframes, flow=False, seed=3):
    rng = np.random.default_rng(seed)
    yy, xx = np.mgrid[0:fw, 0:fw]
    frames = []
    waves = []
    for _ in range(5):
        kx, ky = rng.integers(-2, 3), rng.integers(1 if flow else -2, 3)
        if kx == 0 and ky == 0:
            ky = 1
        w = rng.integers(1, 3) * (1 if rng.random() < 0.5 else -1)
        ph = rng.random() * 2 * math.pi
        waves.append((kx, ky, w, ph, 0.5 + rng.random() * 0.5))
    for t in range(nframes):
        v = np.zeros((fw, fw))
        for kx, ky, w, ph, a in waves:
            if flow:
                w = abs(w) + 1  # arus selalu turun
                arg = 2 * math.pi * (kx * xx / fw + ky * (yy / fw) - w * t / nframes) + ph
            else:
                arg = 2 * math.pi * (kx * xx / fw + ky * yy / fw + w * t / nframes) + ph
            v += a * np.sin(arg)
        v /= sum(w[4] for w in waves)
        q = np.round(v * 3) / 3  # dikuantisasi -> tetap terasa pixel
        g = 162 + 20 * q
        fr = np.zeros((fw, fw, 4))
        fr[..., :3] = g[..., None]
        fr[..., 3] = 240 if not flow else 255
        frames.append(fr)
    return np.concatenate(frames, axis=0)


def unify_colormap(path_in, target_h=0.27, keep=0.55, sat_mul=0.95):
    im = np.array(Image.open(path_in).convert("RGBA")).astype(float)
    out = im.copy()
    rgb = im[..., :3] / 255
    flat = rgb.reshape(-1, 3)
    res = np.zeros_like(flat)
    for i, (r, g, b) in enumerate(flat):
        h, s, v = colorsys.rgb_to_hsv(r, g, b)
        dh = ((h - target_h + 0.5) % 1) - 0.5
        h2 = (target_h + dh * keep) % 1
        res[i] = colorsys.hsv_to_rgb(h2, min(1, s * sat_mul), v)
    out[..., :3] = res.reshape(rgb.shape) * 255
    return out


# ---------------------------------------------------------------- JSON
def make_icon():
    s = 64
    img = np.zeros((s, s, 4))
    img[..., 3] = 255
    top, bot = hex_rgb("#5E95F2"), hex_rgb("#BFDDF5")
    for y in range(s):
        t = np.round((y / 40) * 5) / 5
        img[y, :, :3] = top * (1 - min(t, 1)) + bot * min(t, 1)
    img[8:20, 40:52, :3] = [255, 240, 190]
    img[10:18, 42:50, :3] = [255, 250, 225]
    img[44:, :, :3] = [96, 160, 74]
    img[44:47, :, :3] = [120, 186, 86]
    img[52:, :, :3] = [134, 96, 67]
    img[38:44, 6:30, :3] = [63, 182, 211]
    img[38:40, 6:30, :3] = [120, 214, 232]
    return img


def manifest():
    return {
        "format_version": 2,
        "header": {
            "name": PACK_NAME,
            "description": "Langit, kabut, air & warna alam untuk grafis biasa (bukan Vibrant Visuals). Tahap 1.",
            "uuid": HEADER_UUID,
            "version": VERSION,
            "min_engine_version": MIN_ENGINE,
        },
        "modules": [{"type": "resources", "uuid": MODULE_UUID, "version": VERSION}],
        "subpacks": [
            {"folder_name": "ringan", "name": "Ringan: langit, kabut, air, warna", "memory_tier": 0},
            {"folder_name": "sedang", "name": "Sedang: + partikel & item 3D (tahap 2-3)", "memory_tier": 1},
            {"folder_name": "maksimal", "name": "Maksimal: + suasana & mob (tahap 2 & 4)", "memory_tier": 2},
        ],
    }


def main(vanilla, out):
    report = {}
    # bioma
    bdir = os.path.join(vanilla, "biomes")
    fdir = os.path.join(vanilla, "fogs")
    fog_files = {}
    for f in os.listdir(fdir):
        d = json.load(open(os.path.join(fdir, f)))
        fog_files[d["minecraft:fog_settings"]["description"]["identifier"]] = (f, d)
    for f in sorted(os.listdir(bdir)):
        d = json.load(open(os.path.join(bdir, f)))
        name = d["minecraft:client_biome"]["description"]["identifier"].split(":")[1]
        if name in SKIP or d["format_version"] != "1.21.120":
            continue
        g = GROUPS[group_of(name)]
        nd = copy.deepcopy(d)
        comp = nd["minecraft:client_biome"]["components"]
        comp["minecraft:sky_color"] = {"sky_color": g["sky"]}
        comp["minecraft:water_appearance"] = {"surface_color": g["water"], "surface_opacity": g["op"]}
        write_json(nd, os.path.join(out, "biomes", f))
        report[name] = group_of(name)
        fog_id = comp.get("minecraft:fog_appearance", {}).get("fog_identifier")
        if fog_id in fog_files:
            ff, fd = fog_files[fog_id]
            nf = copy.deepcopy(fd)
            dist = nf["minecraft:fog_settings"].setdefault("distance", {})
            dist["air"] = {
                "fog_start": g["fs"], "fog_end": 1.0,
                "fog_color": g["fog"], "render_distance_type": "render",
            }
            if "water" in dist:
                w = dist["water"]
                w["fog_color"] = g["uw"]
                w["fog_end"] = float(g["uw_end"])
                if "transition_fog" in w:
                    w["transition_fog"]["init_fog"]["fog_color"] = g["uw"]
            write_json(nf, os.path.join(out, "fogs", ff))
    # tekstur
    tdir = os.path.join(out, "textures")
    save_png(make_sun(), os.path.join(tdir, "environment", "sun.png"))
    save_png(make_moon_phases(), os.path.join(tdir, "environment", "moon_phases.png"))
    save_png(make_clouds(), os.path.join(tdir, "environment", "clouds.png"))
    save_png(water_frames(16, 32), os.path.join(tdir, "blocks", "water_still_grey.png"))
    save_png(water_frames(32, 32, flow=True, seed=9), os.path.join(tdir, "blocks", "water_flow_grey.png"))
    for cm in ("grass", "foliage", "birch", "evergreen", "swamp_grass", "swamp_foliage"):
        save_png(unify_colormap(os.path.join(vanilla, "textures", "colormap", cm + ".png")),
                 os.path.join(tdir, "colormap", cm + ".png"))
    save_png(make_icon(), os.path.join(out, "pack_icon.png"))
    write_json(manifest(), os.path.join(out, "manifest.json"))
    for sp in ("ringan", "sedang", "maksimal"):
        os.makedirs(os.path.join(out, "subpacks", sp), exist_ok=True)
        with open(os.path.join(out, "subpacks", sp, "subpack.txt"), "w") as f:
            f.write(f"Subpack {sp}. Isi khusus subpack ini menyusul di tahap berikutnya.\n")
    write_json(report, os.path.join(os.path.dirname(os.path.abspath(__file__)), "biome_groups.json"))
    print(f"{len(report)} bioma diubah")


if __name__ == "__main__":
    main(sys.argv[1], sys.argv[2])
