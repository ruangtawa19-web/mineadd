"""Balok dan bahan Nether serta End yang tidak lagi bisa ditambang: resep pengganti dari dunia biasa, dan pencapaian Minecraft yang
tidak lagi bisa diraih disembunyikan. Jalankan: python3 java/models/pengganti.py

Bahan dari monster dan peti (batang blaze, kutil nether, kulit shulker, dst) ada di realm/Substitutes.java."""
from blok import DATA, write

item = lambda name: {"item": name if ":" in name else f"minecraft:{name}"}


def around(ring, center):
	"""Delapan bahan mengelilingi satu bahan pengubah."""
	return {"type": "minecraft:crafting_shaped", "category": "building", "pattern": ["###", "#o#", "###"], "key": {"#": item(ring), "o": item(center)}}


def mix(*parts):
	return {"type": "minecraft:crafting_shapeless", "category": "misc", "ingredients": [item(p) for p in parts]}


# Hasil: (resep, jumlah). Jamur dan bunga chorus cukup dibuat sekali, sesudah itu bisa ditanam terus.
RECIPES = {
	"netherrack": (around("cobblestone", "magma_block"), 8), "blackstone": (around("cobblestone", "black_dye"), 8),
	"soul_sand": (around("sand", "mineadd:umbra_essence"), 8), "soul_soil": (around("dirt", "mineadd:umbra_essence"), 8),
	"end_stone": (around("sandstone", "ender_pearl"), 8),
	"crimson_nylium": (around("netherrack", "crimson_fungus"), 8), "warped_nylium": (around("netherrack", "warped_fungus"), 8),
	"crimson_fungus": (mix("red_mushroom", "nether_wart"), 1), "warped_fungus": (mix("brown_mushroom", "nether_wart", "ender_pearl"), 1),
	"chorus_flower": (mix("allium", "ender_pearl", "ender_pearl"), 1)}
# Kebalikan resep diorit bawaan (2 batu + 2 kuarsa = 2 diorit), jadi tidak bisa digandakan
QUARTZ = {"type": "minecraft:smelting", "category": "misc", "ingredient": item("diorite"), "cookingtime": 200, "experience": 0.1, "result": {"id": "minecraft:quartz"}}

# Pencapaian: (induk baru, disembunyikan). Dua yang menuju Nether dan End tidak dihapus, supaya yang sudah meraihnya tidak kehilangan.
STORY = {"enter_the_nether": ("form_obsidian", "flint_and_steel", {"trigger": "minecraft:changed_dimension", "conditions": {"to": "minecraft:the_nether"}}, "entered_nether", True),
	"enter_the_end": ("follow_ender_eye", "end_stone", {"trigger": "minecraft:changed_dimension", "conditions": {"to": "minecraft:the_end"}}, "entered_end", True),
	"follow_ender_eye": ("form_obsidian", "ender_eye", {"trigger": "minecraft:location", "conditions": {"player": [{"condition": "minecraft:entity_properties", "entity": "this",
		"predicate": {"location": {"structures": "minecraft:stronghold"}}}]}}, "in_stronghold", False),
	"cure_zombie_villager": ("form_obsidian", "golden_apple", {"trigger": "minecraft:cured_zombie_villager"}, "cured_zombie", False)}

if __name__ == "__main__":
	for name, (recipe, count) in RECIPES.items():
		write(DATA / f"mineadd/recipe/sealed/{name}.json", recipe | {"result": {"id": f"minecraft:{name}", "count": count}})
	write(DATA / "mineadd/recipe/sealed/quartz.json", QUARTZ)
	ids = [f"mineadd:sealed/{n}" for n in (*RECIPES, "quartz")]
	write(DATA / "mineadd/advancement/recipes/sealed.json", {"parent": "minecraft:recipes/root", "criteria": {"batu": {"trigger": "minecraft:inventory_changed",
		"conditions": {"items": [{"items": ["minecraft:cobblestone", "minecraft:diorite", "minecraft:magma_block", "minecraft:ender_pearl", "minecraft:nether_wart", "mineadd:umbra_essence"]}]}}},
		"rewards": {"recipes": ids}})
	for name, (parent, icon, trigger, criterion, hidden) in STORY.items():
		text = f"advancements.story.{name}"
		display = {"icon": {"id": f"minecraft:{icon}", "count": 1}, "title": {"translate": f"{text}.title"}, "description": {"translate": f"{text}.description"}}
		display |= {"frame": "goal"} if name == "cure_zombie_villager" else {}
		write(DATA / f"minecraft/advancement/story/{name}.json", {"parent": f"minecraft:story/{parent}", "criteria": {criterion: trigger},
			"display": display | ({"hidden": True} if hidden else {}), "requirements": [[criterion]], "sends_telemetry_event": True})
