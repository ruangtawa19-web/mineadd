#!/usr/bin/env python3
"""Mengubah JSON data dan aset dari format Minecraft 1.21.1 ke 26.4.1. Aman diulang: yang sudah berformat baru tidak disentuh.

Skrip di models/ tetap menulis format lama yang sudah dikenal; jalankan ini sesudahnya:  python3 java/port/data.py"""
import json
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
RES = ROOT / "src/main/resources"
MOBS = ROOT / "src/main/java/com/mineadd/registry/ModMonsters.java"
changed = 0


def dump(path, data, old=None):
	global changed
	if data == old:
		return
	path.parent.mkdir(parents=True, exist_ok=True)
	path.write_text(json.dumps(data, indent="\t", ensure_ascii=False) + "\n", encoding="utf-8")
	changed += 1


# Nama yang diganti Minecraft
RENAMED = {"minecraft:chain": "minecraft:iron_chain"}


def ns(name):
	return name if ":" in name else f"minecraft:{name}"


# --- resep

def ingredient(o):
	if isinstance(o, dict) and len(o) == 1 and ("item" in o or "tag" in o):
		return RENAMED.get(o["item"], o["item"]) if "item" in o else "#" + o["tag"]
	if isinstance(o, str):
		return RENAMED.get(o, o)
	if isinstance(o, list):
		out = [ingredient(x) for x in o]
		if any(x.startswith("#") for x in out) and len(out) > 1:
			raise ValueError(f"campuran tag dan item tidak didukung lagi: {out}")
		return out[0] if len(out) == 1 else out
	return o


def recipe(o):
	o = dict(o)
	for key in ("ingredient", "metal", "mix"):
		if key in o:
			o[key] = ingredient(o[key])
	if "key" in o:
		o["key"] = {k: ingredient(v) for k, v in o["key"].items()}
	if "ingredients" in o:
		o["ingredients"] = [i | {"ingredient": ingredient(i["ingredient"])} if isinstance(i, dict) and "ingredient" in i else ingredient(i) for i in o["ingredients"]]
	return o


# --- loot

ENTITY_PARTS = {"flags", "location", "type", "equipment", "effects", "vehicle", "team", "nbt", "distance", "movement"}


def entity(o):
	return {("minecraft:entity_type" if k == "type" else f"minecraft:{k}") if k in ENTITY_PARTS else k: v for k, v in o.items()}


def one(items, kind, key):
	items = [loot(i) for i in items]
	return items[0] if len(items) == 1 else {"type": kind, key: items}


def loot(o):
	if isinstance(o, list):
		return [loot(x) for x in o]
	if not isinstance(o, dict):
		return o
	out = {}
	for key, value in o.items():
		if key in ("condition", "function") and isinstance(value, str) and "type" not in o and "name" not in o:
			out["type"] = ns(value)
		elif key == "conditions" and isinstance(value, list):
			if value:
				out["condition"] = one(value, "minecraft:all_of", "terms")
		elif key == "functions" and isinstance(value, list):
			if value:
				out["modifier"] = loot(value) if len(value) > 1 else loot(value[0])
		else:
			out[key] = loot(value)
	if out.get("type") == "minecraft:block_state_property":
		out = {"type": "minecraft:match_block", "blocks": out["block"], "state": out.get("properties", {})}
	if out.get("type") == "minecraft:entity_properties":
		out["predicate"] = entity(out["predicate"])
	return out


def advancement(o):
	o = json.loads(json.dumps(o))
	for c in o.get("criteria", {}).values():
		player = c.get("conditions", {}).get("player")
		if isinstance(player, list):
			c["conditions"]["player"] = one(player, "minecraft:all_of", "terms")
	return o


# --- dunia

def state(o):
	if isinstance(o, dict) and "Name" in o:
		return o["Name"] if not o.get("Properties") else {"id": o["Name"], "properties": o["Properties"]}
	return o


# Di 1.21.1 tuff termasuk deepslate_ore_replaceables. Di 26.4.1 ia punya tag sendiri, dan di bawah gurun isinya kebanyakan tuff: tanpa ini solarite tidak ada sama sekali
STONE, DEEP, TUFF = (f"minecraft:{n}_ore_replaceables" for n in ("stone", "deepslate", "height_specific"))


def tuff(targets):
	by = {t["target"].get("tag"): t["state"] for t in targets}
	if DEEP not in by or TUFF in by:
		return targets
	rule = {"predicate_type": "minecraft:tag_match", "tag": TUFF}
	high = {"predicate_type": "minecraft:all_of", "rules": [{"predicate_type": "minecraft:height_match", "min_inclusive": 4, "max_inclusive": 2031}, rule]}
	return targets + ([{"target": high, "state": by[STONE]}] if STONE in by else []) + [{"target": rule, "state": by[DEEP]}]


def feature(o):
	if "config" in o:
		o = {"type": o["type"]} | o["config"]
	if "targets" in o:
		o = o | {"targets": tuff([t | {"state": state(t["state"])} for t in o["targets"]])}
	return o


rgb = lambda n: f"#{n:06x}" if isinstance(n, int) else n
EMPTY_SPAWNS = {"argument": {"spawn_costs": {}, "spawns_by_category": {}}, "modifier": "overlay"}


def biome(o):
	if "attributes" in o:
		return o
	o = json.loads(json.dumps(o))
	if any(o.pop("spawners", {}).values()) or o.pop("spawn_costs", {}):
		raise ValueError("bioma dengan mob belum diurus")
	e = o["effects"]
	at = {}
	for old in ("sky_color", "fog_color", "water_fog_color"):
		if old in e:
			at[f"minecraft:visual/{old}"] = rgb(e.pop(old))
	at["minecraft:gameplay/natural_mob_spawns"] = EMPTY_SPAWNS
	o["effects"] = {k: rgb(v) for k, v in e.items()}
	o["carvers"] = [] if not o["carvers"] else o["carvers"]
	return {"attributes": at} | o


NO_BED = {"can_set_spawn": "never", "can_sleep": "never", "destroy_on_use": True}
BASE = {"minecraft:gameplay/bed_rule": NO_BED, "minecraft:gameplay/straw_bed_rule": NO_BED, "minecraft:gameplay/can_start_raid": False,
	"minecraft:gameplay/respawn_anchor_works": False}
# Dulu gua memakai efek The End: kabut 15% dari warna kabut bioma. Cahaya dasarnya dari rumus peta cahaya 1.21.1 di cahaya 0 dengan ambient_light 0,42, lalu dicocokkan di kecerahan bawaan (50%)
CAVE = {"attributes": BASE | {"minecraft:visual/ambient_light_color": "#b8b4a3", "minecraft:visual/fog_color": "#1d2026", "minecraft:visual/sky_color": "#000000",
	"minecraft:visual/sky_light_factor": 0.0}, "has_fixed_time": True, "skybox": "end"}
# Selalu pagi, jam 6.36. Sudut matahari dari rumus lama untuk waktu 600; awan 352 supaya di atas puncak kerajaan
HORIZON = {"attributes": BASE | {"minecraft:visual/ambient_light_color": "#0a0a0a", "minecraft:visual/cloud_color": "#ccffffff", "minecraft:visual/cloud_height": 352.0,
	"minecraft:visual/fog_color": "#c0d8ff", "minecraft:visual/sky_color": "#78a7ff", "minecraft:visual/sun_angle": 291.6, "minecraft:visual/moon_angle": 111.6,
	"minecraft:visual/star_angle": 291.6, "minecraft:visual/has_sky_occluder": True}, "has_fixed_time": True}
OVERWORLD = {"attributes": {
	"minecraft:audio/ambient_sounds": {"mood": {"block_search_extent": 8, "offset": 2.0, "sound": "minecraft:ambient.cave", "tick_delay": 6000}},
	"minecraft:audio/background_music": {"creative": {"max_delay": 24000, "min_delay": 12000, "sound": "minecraft:music.creative"},
		"default": {"max_delay": 24000, "min_delay": 12000, "sound": "minecraft:music.game"}},
	"minecraft:gameplay/bed_rule": {"can_set_spawn": "always", "can_sleep": "when_dark", "error_message": {"translate": "block.minecraft.bed.no_sleep"}},
	"minecraft:gameplay/nether_portal_spawns_piglin": True, "minecraft:gameplay/respawn_anchor_works": False,
	"minecraft:gameplay/straw_bed_rule": {"can_set_spawn": "never", "can_sleep": "when_dark", "destroy_on_leave": True, "error_message": {"translate": "block.minecraft.bed.no_sleep"}},
	"minecraft:visual/ambient_light_color": "#0a0a0a", "minecraft:visual/cloud_color": "#ccffffff", "minecraft:visual/cloud_height": 192.33,
	"minecraft:visual/fog_color": "#c0d8ff", "minecraft:visual/has_sky_occluder": True, "minecraft:visual/sky_color": "#78a7ff"},
	"default_clock": "minecraft:overworld", "timelines": "#minecraft:in_overworld"}


def dimension(o):
	if "effects" not in o:
		return o
	extra = {"minecraft:the_end": CAVE, "mineadd:horizon": HORIZON, "minecraft:overworld": OVERWORLD}[o["effects"]]
	keep = {k: v for k, v in o.items() if k not in ("ultrawarm", "natural", "piglin_safe", "respawn_anchor_works", "bed_works", "has_raids", "fixed_time", "effects")}
	return keep | {"has_ender_dragon_fight": False} | extra


# --- model

def model(o):
	"""tintindex 1 dulu menandai bagian yang menyala, dan shade false bagian yang tidak diberi bayangan."""
	if "elements" not in o:
		return o
	o = json.loads(json.dumps(o))
	for e in o["elements"]:
		if e.pop("shade", True) is False:
			e["shade_direction_override"] = "up"
		faces = e["faces"].values()
		if any(f.get("tintindex") == 1 for f in faces):
			e["light_emission"] = 15
			for f in faces:
				f.pop("tintindex", None)
	return o


plain = lambda name: {"type": "minecraft:model", "model": name}


def item(name, old, eggs):
	"""Isi assets/<ns>/items/<nama>.json: model mana yang dipakai, kapan."""
	base = plain(f"mineadd:item/{name}")
	if name in eggs:
		return {"model": plain("mineadd:item/spawn_egg") | {"tints": [{"type": "minecraft:constant", "value": c} for c in eggs[name]]}}
	steps = old.get("overrides")
	if not steps:
		return {"model": base}
	keys = {k for s in steps for k in s["predicate"]}
	if keys == {"blocking"}:
		return {"model": {"type": "minecraft:condition", "property": "minecraft:using_item", "on_true": plain(steps[0]["model"]), "on_false": base}}
	if keys == {"pulling", "pull"}:
		return {"model": {"type": "minecraft:condition", "property": "minecraft:using_item", "on_false": base, "on_true": {
			"type": "minecraft:range_dispatch", "property": "minecraft:use_duration", "scale": 0.05, "fallback": plain(steps[0]["model"]),
			"entries": [{"threshold": s["predicate"]["pull"], "model": plain(s["model"])} for s in steps[1:]]}}}
	if keys == {"custom_model_data"}:
		return {"model": {"type": "minecraft:range_dispatch", "property": "minecraft:custom_model_data", "index": 0, "fallback": base,
			"entries": [{"threshold": s["predicate"]["custom_model_data"], "model": plain(s["model"])} for s in steps]}}
	raise ValueError(f"{name}: overrides {keys} belum diurus")


def eggs():
	out = {}
	for m in re.finditer(r'(?:boss|add|create)\("(\w+)", [\w.]+::new.*?0x([0-9A-Fa-f]{6}), 0x([0-9A-Fa-f]{6})\)', MOBS.read_text(encoding="utf-8"), re.S):
		out[m[1] + "_spawn_egg"] = [int(m[2], 16), int(m[3], 16)]
	return out


def items():
	folder = RES / "assets/mineadd/models/item"
	models = {p.stem: json.loads(p.read_text(encoding="utf-8")) for p in folder.glob("*.json")}
	colors = eggs()
	parts = {s["model"].split("/")[-1] for m in models.values() for s in m.get("overrides", [])} | {"spawn_egg"}
	target = RES / "assets/mineadd/items"
	for name, m in models.items():
		path = target / f"{name}.json"
		if name in parts or (path.exists() and "overrides" not in m and name not in colors):
			continue
		if re.search(r"_(blocking|\d)$", name) and name.rsplit("_", 1)[0] in models and not path.exists():
			continue
		new = item(name, m, colors)
		dump(path, new, json.loads(path.read_text(encoding="utf-8")) if path.exists() else None)
		if "overrides" in m:
			dump(folder / f"{name}.json", {k: v for k, v in m.items() if k != "overrides"})
		if name in colors:
			(folder / f"{name}.json").unlink()
	for name, tint in colors.items():
		path = target / f"{name}.json"
		dump(path, item(name, {}, colors), json.loads(path.read_text(encoding="utf-8")) if path.exists() else None)
	dump(folder / "spawn_egg.json", egg := {"parent": "minecraft:item/generated", "textures": {"layer0": "mineadd:item/spawn_egg", "layer1": "mineadd:item/spawn_egg_overlay"}},
		models.get("spawn_egg"))


def each(pattern, change):
	for path in sorted(RES.glob(pattern)):
		old = json.loads(path.read_text(encoding="utf-8"))
		try:
			dump(path, change(old), old)
		except (ValueError, KeyError) as e:
			sys.exit(f"{path.relative_to(ROOT)}: {e!r}")


def move(old, new):
	for path in sorted(RES.glob(old)):
		target = Path(str(path).replace(*new))
		target.parent.mkdir(parents=True, exist_ok=True)
		path.replace(target)
		if not any(path.parent.iterdir()):
			path.parent.rmdir()


def main():
	move("data/*/worldgen/configured_feature/**/*.json", ("/configured_feature/", "/feature/"))
	move("data/minecraft/tags/item/enchantable/sword.json", ("/sword.json", "/sweeping.json"))
	each("data/*/recipe/**/*.json", recipe)
	each("data/*/loot_table/**/*.json", loot)
	each("data/*/advancement/**/*.json", advancement)
	each("data/*/worldgen/feature/**/*.json", feature)
	each("data/*/worldgen/biome/*.json", biome)
	each("data/*/dimension_type/*.json", dimension)
	each("assets/*/models/**/*.json", model)
	items()
	print(f"{changed} berkas diubah")


if __name__ == "__main__":
	main()
