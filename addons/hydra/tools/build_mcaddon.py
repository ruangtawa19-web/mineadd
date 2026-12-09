"""Bungkus behavior pack + resource pack Hydra jadi satu file .mcaddon.

Jalankan dari folder addons/hydra: python3 tools/build_mcaddon.py
Hasil: dist/mineadd-hydra.mcaddon
"""
import json
import os
import zipfile

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), ".."))
PACKS = {
    "mineadd_hydra_BP": os.path.join(ROOT, "behavior_pack"),
    "mineadd_hydra_RP": os.path.join(ROOT, "resource_pack"),
}
OUT_DIR = os.path.join(ROOT, "dist")
OUT = os.path.join(OUT_DIR, "mineadd-hydra.mcaddon")


def main():
    os.makedirs(OUT_DIR, exist_ok=True)
    count = 0
    with zipfile.ZipFile(OUT, "w", zipfile.ZIP_DEFLATED) as z:
        for prefix, folder in PACKS.items():
            for base, dirs, files in os.walk(folder):
                for name in files:
                    full = os.path.join(base, name)
                    if name.endswith(".json"):
                        with open(full, encoding="utf-8") as f:
                            json.load(f)  # gagal di sini = ada JSON rusak
                    z.write(full, os.path.join(prefix, os.path.relpath(full, folder)))
                    count += 1
    print(f"{count} file dibungkus ke {OUT}")


if __name__ == "__main__":
    main()
