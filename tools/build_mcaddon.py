"""Bungkus behavior pack + resource pack jadi satu file .mcaddon.

Jalankan dari root repo: python3 tools/build_mcaddon.py
Hasil: dist/mineadd-prolog.mcaddon (buka file ini di HP/PC untuk import ke Minecraft).
"""
import json
import os
import zipfile

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), ".."))
PACKS = {
    "mineadd_BP": os.path.join(ROOT, "bedrock", "behavior_pack"),
    "mineadd_RP": os.path.join(ROOT, "bedrock", "resource_pack"),
}
OUT_DIR = os.path.join(ROOT, "dist")
OUT = os.path.join(OUT_DIR, "mineadd-prolog.mcaddon")


def check_json(path):
    with open(path, encoding="utf-8") as f:
        json.load(f)


def main():
    os.makedirs(OUT_DIR, exist_ok=True)
    count = 0
    with zipfile.ZipFile(OUT, "w", zipfile.ZIP_DEFLATED) as z:
        for prefix, folder in PACKS.items():
            for base, dirs, files in os.walk(folder):
                dirs[:] = [d for d in dirs if d != "node_modules"]
                for name in files:
                    full = os.path.join(base, name)
                    if name.endswith(".json"):
                        check_json(full)  # gagal di sini = ada JSON rusak
                    rel = os.path.relpath(full, folder)
                    z.write(full, os.path.join(prefix, rel))
                    count += 1
    print(f"{count} file dibungkus ke {OUT}")


if __name__ == "__main__":
    main()
