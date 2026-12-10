"""Bungkus behavior pack + resource pack tes sihir jadi satu file .mcaddon.

Jalankan dari folder addons/sihir: python3 tools/build_mcaddon.py
Hasil: dist/mineadd-tes-roda.mcaddon
"""
import json
import os
import time
import zipfile

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), ".."))
PACKS = {
    "mineadd_sihir_BP": os.path.join(ROOT, "behavior_pack"),
    "mineadd_sihir_RP": os.path.join(ROOT, "resource_pack"),
}
OUT_DIR = os.path.join(ROOT, "dist")
OUT = os.path.join(OUT_DIR, "mineadd-tes-roda.mcaddon")


# Minecraft menolak impor ulang pack dengan uuid + versi yang sama ("sudah terpasang") dan tetap
# memakai versi lama. Jadi tiap build diberi versi baru [1, MMDD, HHMM] (UTC) di dalam .mcaddon saja.
BUILD_VERSION = [1, int(time.strftime("%m%d", time.gmtime())), int(time.strftime("%H%M", time.gmtime()))]


def bump(manifest):
    def fix(obj):
        if isinstance(obj, dict):
            for k, v in obj.items():
                if k == "version" and isinstance(v, list):
                    obj[k] = BUILD_VERSION
                else:
                    fix(v)
        elif isinstance(obj, list):
            for v in obj:
                fix(v)
    fix(manifest)
    return json.dumps(manifest, indent=2)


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
                    arc = os.path.join(prefix, os.path.relpath(full, folder))
                    if name == "manifest.json":
                        with open(full, encoding="utf-8") as f:
                            z.writestr(arc, bump(json.load(f)))
                    else:
                        z.write(full, arc)
                    count += 1
    print(f"{count} file dibungkus ke {OUT} (versi pack {'.'.join(map(str, BUILD_VERSION))})")


if __name__ == "__main__":
    main()
