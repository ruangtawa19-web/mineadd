"""Menulis sumber .ashfox dari daftar kubus yang ringkas, lalu membangunnya menjadi aset mod (GeckoLib).

Ashfox (MIT, https://github.com/sigee-min/ashfox) memeriksa geometri dan mewarnai teksturnya. Pakai:
	ASHFOX=<repo ashfox>/apps/cli/dist/ashfox.cjs python3 java/models/gravewarden.py
Butuh Node 24 di PATH, dan Ashfox yang dibangun dari commit 1ac1558 (npm ci && npm run build:cli); rilis 2.0.1 memakai tata bahasa lama.
"""
import json, os, pathlib, re, shutil, subprocess

from PIL import Image

HERE = pathlib.Path(__file__).resolve().parent
ASSETS = HERE.parent / "src/main/resources/assets/mineadd"


def vec(v, unit):
	return "(" + ", ".join(f"{round(x, 3):g}{unit}" for x in v) + ")"


class Model:
	most = 150 # kubus tiap lapis; kecilkan kalau sumbernya melewati batas 20.000 huruf

	def __init__(self, name, palette, materials, stamps=()):
		self.name, self.palette, self.materials, self.stamps = name, palette, materials, stamps
		self.joints, self.cubes, self.motions = {}, [], {}
		self.profile = "creature"  # tolok ukur gerbang mutu Ashfox; "prop" untuk benda yang tidak hidup, seperti zirah

	def joint(self, name, at, parent=None, extra=""):
		self.joints[name] = (at, parent, extra)

	def cube(self, bone, at, size, material, rotate=None, pivot=None, mirror=False, **more):
		"""Letak dalam koordinat model, depan = -z. mirror: salinan cermin di sisi x yang lain (tulang tengah saja).
		Ashfox hanya menerima ukuran bulat, jadi ukuran pecahan dibulatkan dari titik tengahnya."""
		whole = [max(1, round(s)) for s in size]
		at, size = tuple(a + (s - w) / 2 for a, s, w in zip(at, size, whole)), tuple(whole)
		self.cubes.append((bone, at, size, material, rotate, pivot, mirror, more))

	def limb(self, bone, at, size, material, rotate=None, pivot=None, **more):
		"""Kubus untuk tulang kanan (r_) sekaligus cerminnya di tulang kiri (l_)."""
		self.cube("r_" + bone, at, size, material, rotate, pivot, **more)
		self.cube("l_" + bone, (-at[0] - size[0], at[1], at[2]), size, material,
				rotate and (rotate[0], -rotate[1], -rotate[2]), pivot and (-pivot[0], pivot[1], pivot[2]), **more)

	def motion(self, name, seconds, tracks, loop="loop"):
		"""tracks: {"tulang" atau "tulang.position": [(detik, (x, y, z), kurva)]}"""
		tracks = {k: v if len(v) > 1 else [*v, (seconds, *v[0][1:])] for k, v in tracks.items()}
		# Kunci yang nilainya sama dengan kedua tetangganya tidak mengubah apa pun, hanya memperpanjang berkas
		tracks = {k: [key for i, key in enumerate(v) if i in (0, len(v) - 1) or not v[i - 1][1] == key[1] == v[i + 1][1]] for k, v in tracks.items()}
		self.motions[name] = (seconds, tracks, loop)

	def sources(self):
		"""Satu file dibatasi 20.000 huruf oleh Ashfox, jadi dipecah: rangka, kulit, gerak, badan per bagian, lalu perakitan."""
		n, files = self.name, {}
		rig = ["export resource Rig : rig_contract {"]
		for j, (_, parent, extra) in self.joints.items():
			rig.append(f"  joint {j} {{ parent = {parent or 'none'}; {extra} channels = (position, rotation); }}")
		rig += ["}", "export skeleton Frame : Rig {"]
		for j, (at, parent, _) in self.joints.items():
			base = self.joints[parent][0] if parent else (0, 0, 0)
			rig.append(f"  bind {j} {{ parent_origin = {vec([a - b for a, b in zip(at, base)], 'u')}; }}")
		files["rangka"] = rig + ["}"]

		used = sorted({c[3] for c in self.cubes})
		skin = [f"style {m} {{ {self.materials[m]} }}" for m in used]
		skin += ["export surface Skin {", "  material = opaque;", "  texture atlas {",
				"    density = 1; render_mode = emissive; tone voxel; background = ink; background_alpha = 255;", "    palette {"]
		skin += [f"      {k} = {v};" for k, v in self.palette.items()] + ["    }", *self.stamps]
		skin += [f"    chart c{i} : {c[3]} {{ paint_key = {n}_{i}; {c[-1].get('chart', '')} }}" for i, c in enumerate(self.cubes)]
		files["kulit"] = skin + ["  }", "}"]

		for k, (seconds, tracks, loop) in self.motions.items():
			moves = [f"export motion {k} : r.Rig {{", f"  duration = {seconds}s; fps = 20; loop = {loop};"]
			for joint, keys in tracks.items():
				channel = joint if "." in joint else joint + ".rotation"
				unit = "u" if channel.endswith("position") else "deg"
				moves.append(f"  track {channel} {{ " + " ".join(f"key {t}s = {vec(v, unit)} {c};" for t, v, c in keys) + " }")
			files[k] = moves + ["}"]

		body = ["export component Body {", "  requires rig rig: r.Rig;", "  requires surface skin: k.Skin;"]
		body += [f"  bind bone {j} to rig.{j};" for j in self.joints] + ["  geometry {"]

		def bone(j, pad):
			body.append(f"{pad}bone {j} {{")
			for i, (b, at, size, _, rotate, pivot, mirror, more) in enumerate(self.cubes):
				if b != j:
					continue
				line = f"{pad} cube c{i} {{ at = {vec(at, 'u')}; size = {vec(size, 'u')}; surface = skin.c{i};"
				if rotate:
					line += f" pivot = {vec(pivot or [a + s / 2 for a, s in zip(at, size)], 'u')}; rotate = {vec(rotate, 'deg')};"
				if mirror:
					line += f" mirror_x = c{i}m;"
				body.append(line + "".join(f" {k} = {v};" for k, v in more.items() if k != "chart") + " }")
			for child, (_, parent, _) in self.joints.items():
				if parent == j:
					bone(child, pad + " ")
			body.append(pad + "}")
		for j, (_, parent, _) in self.joints.items():
			if not parent:
				bone(j, "    ")
		files["badan"] = [re.sub(r" ?([=;,{]) ?", r"\1", line.strip()) for line in body] + ["}", "}"]
		link = {"rangka": "", "kulit": 'import "std/model/grain" as grains;', **{k: f'import "./{n}_rangka.ashfox" as r;' for k in self.motions},
				"badan": f'import "./{n}_rangka.ashfox" as r;\nimport "./{n}_kulit.ashfox" as k;'}
		out = {f"{n}_{part}.ashfox": "\n".join(["ashfox 1", f"module {n}_{part} {{", link[part], *lines, "}", ""]) for part, lines in files.items()}
		out[f"{n}.ashfox"] = "\n".join(["ashfox 1", f"model {n} {{"] + [f'import "./{n}_{p}.ashfox" as {dict(rangka="r", kulit="k", badan="b").get(p, p)};' for p in files] + [
				'waive no_disconnected_floating_parts = "Bagian yang menempel pada tulang lain dinilai lewat gambar";', f'outputs {{ bedrock namespace = "mineadd" path = "entity/{n}"; }}',
				f"settings {{ density = 16; forward = north; profile = {self.profile}; }}", "skeleton = r.Frame;",
				f"motions = [{', '.join(f'{k}.{k}' for k in self.motions)}];", "use body : b.Body { rig = r.Rig; skin = k.Skin; }", "}", ""])
		return out

	def split(self):
		"""Berkas Ashfox hanya muat sekitar 190 kubus. Model yang lebih besar dibangun berlapis: rangkanya sama, kubusnya dibagi. Gerakannya hanya di lapis pertama."""
		layers, count = [], -(-len(self.cubes) // self.most) | 1 # ganjil: kiri dan kanan ditulis berselingan, jadi tiap lapis tetap setangkup
		for i in range(count):
			part = Model(f"{self.name}_l{i}", self.palette, self.materials, self.stamps)
			# Berselang-seling, supaya tiap lapis tetap makhluk utuh yang berpijak di tanah dan bisa dinilai Ashfox
			part.joints, part.cubes, part.profile = self.joints, self.cubes[i::count], self.profile
			part.motions = self.motions if i == 0 else {k: self.motions[k] for k in ("idle", "walk", "roar", "death") if k in self.motions}
			for *_, more in part.cubes: # tabrakan antarlapis tidak terlihat oleh Ashfox
				more["inflate"] = f"{float(more.get('inflate', '0u')[:-1]) + .012 * i:.3f}u"
			layers.append(part)
		return layers

	def merge(self):
		"""Menyatukan hasil semua lapis: tulangnya digabung, teksturnya ditumpuk ke bawah."""
		from concurrent.futures import ThreadPoolExecutor
		layers = self.split()
		with ThreadPoolExecutor(4) as pool:
			built = list(pool.map(lambda p: next((p.build() / p.name / "exports/bundles").iterdir()), layers))
		out = pathlib.Path("/tmp/ashfox") / self.name / "dist" / self.name / "exports/bundles/satu"
		shutil.rmtree(pathlib.Path("/tmp/ashfox") / self.name, ignore_errors=True)
		for d in ("models/entity/entity", "textures/entity/entity", "animations/entity"):
			(out / d).mkdir(parents=True)
		geos = [json.loads((b / f"models/entity/entity/{p.name}.geo.json").read_text()) for p, b in zip(layers, built)]
		skins = [Image.open(b / f"textures/entity/entity/{p.name}.png").convert("RGBA") for p, b in zip(layers, built)]
		whole = geos[0]["minecraft:geometry"][0]
		bones, y = {b["name"]: b for b in whole["bones"]}, 0
		for geo, skin in zip(geos, skins):
			for b in geo["minecraft:geometry"][0]["bones"]:
				for c in b.get("cubes", []):
					if isinstance(c["uv"], dict):
						for face in c["uv"].values():
							face["uv"][1] += y
					else:
						c["uv"][1] += y
				if geo is not geos[0] and b.get("cubes"):
					bones[b["name"]].setdefault("cubes", []).extend(b["cubes"])
			y += skin.height
		sheet = Image.new("RGBA", (max(s.width for s in skins), y))
		y = 0
		for skin in skins:
			sheet.paste(skin, (0, y))
			y += skin.height
		whole["description"].update(identifier=f"geometry.entity.{self.name}", texture_width=sheet.width, texture_height=y)
		moves = (built[0] / f"animations/entity/{layers[0].name}.animation.json").read_text().replace(layers[0].name, self.name)
		(out / f"models/entity/entity/{self.name}.geo.json").write_text(json.dumps(geos[0]))
		(out / f"animations/entity/{self.name}.animation.json").write_text(moves)
		sheet.save(out / f"textures/entity/entity/{self.name}.png")
		print("berhasil digabung:", len(self.cubes), "kubus,", len(layers), "lapis, tekstur", sheet.size)
		return out

	def export(self, glow):
		"""Membangun lalu menulis geo, animasi, dan tekstur ke aset mod. glow(r, g, b): piksel yang menyala dalam gelap."""
		n = self.name
		bundle = self.merge() if len(self.cubes) > 185 else next((self.build() / n / "exports/bundles").iterdir())
		geo = json.loads((bundle / f"models/entity/entity/{n}.geo.json").read_text())
		moves = json.loads((bundle / f"animations/entity/{n}.animation.json").read_text())
		moves["animations"] = {k.rsplit(".", 1)[-1]: v for k, v in moves["animations"].items()}
		for path, data in ((f"geckolib/models/{n}.geo.json", geo), (f"geckolib/animations/{n}.animation.json", moves)):
			(ASSETS / path).parent.mkdir(exist_ok=True)
			(ASSETS / path).write_text(json.dumps(data, separators=(",", ":")))
		skin = Image.open(bundle / f"textures/entity/entity/{n}.png").convert("RGBA")
		mask = Image.new("RGBA", skin.size)
		for x in range(skin.width):
			for y in range(skin.height):
				if glow(*skin.getpixel((x, y))[:3]):
					mask.putpixel((x, y), skin.getpixel((x, y)))
		skin.save(ASSETS / f"textures/entity/{n}.png")
		mask.save(ASSETS / f"textures/entity/{n}_glowmask.png")

	def build(self):
		work = pathlib.Path("/tmp/ashfox") / self.name
		shutil.rmtree(work, ignore_errors=True)
		work.mkdir(parents=True)
		for _ in range(200):
			for name, text in self.sources().items():
				(work / name).write_text(text)
			run = subprocess.run(["node", os.environ["ASHFOX"], "build", str(work / f"{self.name}.ashfox"), "--json"],
					capture_output=True, text=True)
			result = json.loads(run.stdout)
			# Dua sisi yang tepat sebidang akan berkedip di game. Salah satunya digembungkan sedikit, seperti lapisan luar skin Minecraft.
			pairs = [(int(a), int(b)) for d in result["diagnostics"] if d["code"] == "asset.invalid-surface-overlap"
					for a, b in re.findall(r"between \S+/c(\d+)m?\.\w+ and \S+/c(\d+)m?\.", d["message"])]
			for a, b in pairs:
				if a == b:
					raise SystemExit(f"Kubus {a} {self.cubes[a][:3]} bertabrakan dengan cerminnya sendiri; geser atau jadikan satu kubus di tengah")
			clashes = {max(pair) for pair in pairs}
			if not clashes:
				break
			for i in clashes:
				more = self.cubes[i][-1]
				more["inflate"] = f"{float(more.get('inflate', '0u')[:-1]) + 0.03:.2f}u"
		for d in result["diagnostics"]:
			print(d["severity"], d["code"], d["message"])
		print("berhasil" if result["ok"] else "GAGAL", len(self.cubes), "kubus,", sum(1 for c in self.cubes if "inflate" in c[-1]), "digembungkan")
		return work / "dist"
