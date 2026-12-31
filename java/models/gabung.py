"""Nama sihir dan skill gabungan (magic/fuse). Jalankan: python3 java/models/gabung.py
Hanya mengisi kunci mineadd.fuse.* di kedua berkas bahasa. Ganti nama di sini, bukan id-nya."""
import json, pathlib, re

LANG = pathlib.Path(__file__).parent.parent / "src/main/resources/assets/mineadd/lang"
E, M = "fire water earth wind light dark".split(), "dash leap spin slash thrust slam pull dodge".split()
# (Indonesia, Inggris); pasangan diurut seperti Atom.java: a+a, a+b, ...
ONE = dict(zip(E + M, ["Api|Fire", "Air|Water", "Tanah|Earth", "Angin|Wind", "Cahaya|Light", "Gelap|Dark",
	"Lesat|Dash", "Lompat|Leap", "Putar|Spin", "Tebas|Slash", "Tusuk|Thrust", "Hentak|Slam", "Tarik|Pull", "Hindar|Dodge"]))
TRAIT = dict(zip(E + M, ["Berapi|Burning", "Berair|Drenched", "Berbatu|Stony", "Berangin|Windborne", "Bercahaya|Radiant", "Kelam|Gloomy",
	"Melesat|Rushing", "Melompat|Leaping", "Berputar|Whirling", "Menebas|Slashing", "Menusuk|Piercing", "Menghentak|Crushing", "Menarik|Dragging", "Mengelak|Evasive"]))
SPELLS = """Api Agung|Great Fire; Uap|Steam; Magma|Magma; Kobaran|Blaze; Surya|Sunfire; Bara Hitam|Black Ember
Samudra|Ocean; Tanaman|Plant; Hujan Badai|Rainstorm; Embun Suci|Holy Dew; Racun|Poison
Gunung|Mountain; Badai Pasir|Sandstorm; Kristal|Crystal; Makam|Tomb
Topan|Typhoon; Listrik|Lightning; Bayangan|Shade
Fajar|Dawn; Gerhana|Eclipse
Kehampaan|Emptiness"""
SKILLS = """Lesat Ganda|Double Dash; Lesat Pantul|Rebound Dash; Bor Lesat|Drill Dash; Tebas Kilat|Flash Slash; Tusuk Terobos|Breakthrough; Terjang Bumi|Ground Charge; Seret Paksa|Forced Drag; Langkah Semu|Phantom Step
Lompat Langit|Sky Leap; Salto|Somersault; Tebas Udara|Air Slash; Tukik Elang|Eagle Dive; Jatuh Meteor|Meteor Fall; Angkat Jerat|Snare Lift; Lenting Mundur|Back Spring
Gasing|Spinning Top; Kincir Pedang|Blade Mill; Bor Baja|Steel Drill; Putaran Gempa|Quake Spin; Pusaran Tarik|Pulling Whirl; Kelit Putar|Spin Dodge
Tebas Silang|Cross Slash; Tebas Tembus|Piercing Cut; Belah Tanah|Earth Splitter; Sabit Jerat|Hooked Sickle; Tebas Balas|Counter Slash
Tusuk Beruntun|Flurry Thrust; Pasak Bumi|Earth Stake; Kail Tombak|Spear Hook; Sengat Kelit|Dodging Sting
Gempa Ganda|Twin Quake; Banting|Body Slam; Hentak Mundur|Recoil Slam
Jerat Rantai|Chain Snare; Tukar Tempat|Switch Places
Kelit Bayangan|Shadow Dodge"""
REST = {
	"water+earth+wind": "Daun|Leaf", "water+earth+earth": "Pohon|Tree", "water+water+earth": "Lumpur|Mud", "water+water+earth+earth+earth": "Hutan|Forest",
	"pure": "Inti %1$s %2$s|%1$s Core %2$s", "three": "%1$s %2$s|%2$s %1$s", "four": "%1$s %2$s|%1$s %2$s", "five": "Amukan %1$s %2$s %3$s|%3$s %1$s %2$s Fury", "combo": "%1$s × %2$s|%1$s × %2$s",
	"problem.unstable": "Terlalu tidak stabil|Too unstable", "problem.inert": "Tidak bereaksi|No reaction",
	"new": "Penemuan baru: %s|New discovery: %s", "ultimate": "Ultimate ditemukan: %s|Ultimate discovered: %s", "again": "Sudah ditemukan: %s|Already discovered: %s",
	"title": "Grimoire|Grimoire", "tab.spell": "Sihir|Spells", "tab.ultimate": "Ultimate|Ultimates", "tab.skill": "Skill|Skills", "tab.combo": "Combo|Combos",
	"sort.newest": "Terbaru|Newest", "sort.name": "Nama|Name", "sort.size": "Isi|Contents", "clear": "Bersihkan meja|Clear table", "search": "Cari|Search",
	"count": "%1$s / %2$s|%1$s / %2$s", "hidden": "???|???", "found_from": "Pertama dari %1$s + %2$s|First made from %1$s + %2$s", "found_at": "Ditemukan %s|Found %s",
	"base": "Bahan dasar|Base ingredient", "help": "Seret dua benda ke meja ini dan tumpuk, atau klik satu lalu klik yang lain|Drag two things here and stack them, or click one and then the other",
	"hidden.tip": "Kamu sudah punya bahannya|You already have the ingredients", "banner.new": "Penemuan baru!|New discovery!", "banner.ultimate": "Ultimate ditemukan!|Ultimate discovered!",
	"kind.basic": "Dasar|Basic", "kind.basic.name": "Percik %s|%s Spark", "kind.basic.desc": "Tembakan cepat dan murah ke satu musuh, tanpa jeda. Sifatnya separuh|Quick, cheap shot at one foe with no cooldown. Half the traits",
	"kind.damage": "Proyektil|Projectile", "kind.damage.name": "Tombak %s|%s Lance", "kind.damage.desc": "Tombak yang berhenti di musuh atau dinding pertama, lalu meledak kecil|A lance that stops at the first foe or wall, then bursts",
	"kind.aoe": "Ledakan|Blast", "kind.aoe.name": "Ledakan %s|%s Blast", "kind.aoe.desc": "Lingkaran muncul di titik bidikan, lalu meledak mengenai semua di dalamnya|A circle appears where you aim, then blasts everything inside",
	"kind.area": "Area|Zone", "kind.area.name": "Ladang %s|%s Field", "kind.area.desc": "Tanah di titik bidikan melukai musuh selama 5 detik|The ground where you aim hurts foes for 5 seconds",
	"kind.buff": "Penguat|Blessing", "kind.buff.name": "Berkah %s|%s Blessing", "kind.buff.desc": "Kamu dan pendampingmu mendapat sisi baik tiap elemennya selama 20 detik|You and your companions gain the good side of each element for 20 seconds",
	"kind.heal": "Sembuh|Healing", "kind.heal.name": "Pemulih %s|%s Remedy", "kind.heal.desc": "Menyembuhkan kamu dan pendampingmu. Cahaya juga menghapus racun dan pelambat|Heals you and your companions. Light also cures poison and slowness",
	"kind.guard": "Pelindung|Ward", "kind.guard.name": "Kubah %s|%s Dome", "kind.guard.desc": "Melindungi kamu dan pendampingmu 8 detik dan mendorong musuh yang menempel|Shields you and your companions for 8 seconds and shoves nearby foes",
	"kind.stun": "Pelumpuh|Stun", "kind.stun.name": "Belenggu %s|%s Shackles", "kind.stun.desc": "Musuh di titik bidikan tidak bisa bergerak atau menyerang 2 detik. Bos kebal|Foes where you aim cannot move or attack for 2 seconds. Bosses are immune",
	"kind.domain": "Wilayah|Domain", "kind.domain.name": "Wilayah %s|%s Domain", "kind.domain.desc": "10 detik: musuh di sekitarmu terus terkena sifatnya, kamu dapat sisi baiknya, dan 40% mana sihir berelemen sama kembali|10 seconds: foes around you keep suffering its traits, you gain its good side, and 40% of the mana of matching spells returns",
	"kind.summon": "Panggilan|Summon", "kind.summon.name": "Roh %s|%s Spirit", "kind.summon.desc": "Roh ikut denganmu 30 detik dan menembak musuh terdekat. Paling banyak dua|A spirit follows you for 30 seconds and shoots the nearest foe. Two at most",
	"kind.ultimate": "Ultimate|Ultimate", "kind.ultimate.name": "Kiamat %s|%s Cataclysm", "kind.ultimate.desc": "Tiap isinya menyerang bergiliran, lalu ledakan besar. Hanya satu yang bisa dipasang, jedanya dipakai bersama|Each ingredient strikes in turn, then a huge blast. Only one can be equipped, and all share one cooldown",
	"use": "Pasang|Equip", "use.none": "Klik satu sihir di meja dulu|Click a spell on the table first", "use.later": "Yang ini belum bisa dipakai|This one cannot be used yet", "use.tip": "Klik kanan di daftar: pasang ke kombo|Right-click in the list: equip to a combo",
	"use.help": "Pilih bentuknya, lalu klik kombo untuk memasang. Klik kanan: kosongkan|Pick a form, then click a combo to equip it. Right-click: clear", "use.stats": "%1$s mana, jeda %2$s dtk|%1$s mana, %2$s s cooldown",
	"unknown": "Nama bahannya tidak dikenal. Contoh: api+air|Unknown ingredient. Example: fire+water", "not_owned": "Kamu belum menemukan %s|You have not discovered %s yet",
}


def pairs(atoms, text):
	names = [n.strip() for n in re.split(r"[;\n]", text)]
	keys = [f"{a}+{b}" for i, a in enumerate(atoms) for b in atoms[i:]]
	assert len(names) == len(keys), (len(names), len(keys))
	return dict(zip(keys, names))


names = ONE | {"trait." + k: v for k, v in TRAIT.items()} | pairs(E, SPELLS) | pairs(M, SKILLS) | REST
for i, code in enumerate(["id_id", "en_us"]):
	path = LANG / f"{code}.json"
	lang = {k: v for k, v in json.loads(path.read_text("utf-8")).items() if not k.startswith("mineadd.fuse.")}
	lang["key.mineadd.grimoire"] = "Buka Grimoire|Open Grimoire".split("|")[i]
	lang |= {"mineadd.fuse." + k: v.split("|")[i] for k, v in names.items()}
	path.write_text(json.dumps(lang, ensure_ascii=False, indent="\t") + "\n", "utf-8")
