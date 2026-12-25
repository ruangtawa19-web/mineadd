"""Ikon, nama, dan keterangan bentuk jurus (Java: magic/art/Form), sihir gabungan, dan tongkat. Jalankan: python3 java/models/jurus.py [lembar.png]

Menambah bentuk: satu baris di Form.java dan satu entri di FORMS. Tes ArtTests memeriksa keduanya cocok.
Ikon abu-abu karena diwarnai elemennya di dalam game, sama seperti racik.py. Sepuluh bentuk racikan memakai ikon dari racik.py."""
import json, math, sys

from PIL import Image

from blok import ASSETS
from item import WANDS
from racik import GREY, Icon
from ui import NIGHT, OUT


class Mark(Icon):
	"""Tambahan coretan yang dipakai berulang oleh jurus senjata."""
	def arc(self, x, y, r, start, end, tone=4, thick=1.6):
		return self.ring(x, y, r, tone, thick, start, end)

	def arrow(self, a, b, tone=3, head=5, size=3):
		self.line(a, b, tone)
		d = math.atan2(b[1] - a[1], b[0] - a[0])
		for side in (-.75, .75):
			self.line(b, (b[0] - math.cos(d + side) * size, b[1] - math.sin(d + side) * size), head)
		return self.dot(*b, head)

	def blade(self, a, b, w=2, guard=True):
		"""Bilah dari gagang a ke ujung b."""
		self.line(a, b, 4, w)
		if guard:
			d = math.atan2(b[1] - a[1], b[0] - a[0])
			x, y = a[0] + math.cos(d) * 3, a[1] + math.sin(d) * 3
			self.line((x - math.sin(d) * 2.4, y + math.cos(d) * 2.4), (x + math.sin(d) * 2.4, y - math.cos(d) * 2.4), 2)
			self.line(a, (x, y), 2)
		return self

	def ground(self, y=14, a=1, b=14):
		return self.line((a, y), (b, y), 2)

	def axe(self, x, y, flip=1):
		"""Kepala kapak di (x, y) dengan gagang ke bawah."""
		self.line((x, y - 1), (x, y + 9), 2)
		return self.poly([(x, y), (x + 5 * flip, y - 2), (x + 6 * flip, y + 2), (x + 5 * flip, y + 6), (x, y + 4)], 4)

	def hammer(self, x, y):
		self.line((x, y + 3), (x, y + 9), 2, 2)
		return self.poly([(x - 4, y - 1), (x + 6, y - 1), (x + 6, y + 4), (x - 4, y + 4)], 4)

	def spark(self, x, y, r=2, tone=5):
		return self.line((x - r, y), (x + r, y), tone).line((x, y - r), (x, y + r), tone)

	def cut(self, *cells):
		for c in cells:
			self.px.pop(c, None)
		return self


M = Mark
spiral = lambda i, x, y, r, turns, tone=4: [i.dot(round(x + math.cos(a / 8) * r * (1 - a / turns / 50)), round(y + math.sin(a / 8) * r * (1 - a / turns / 50)), tone) for a in range(int(turns * 50))] and i
spears = lambda i, xs: [i.line((x, 14), (x, h + 3), 2).poly([(x - 1.5, h + 4), (x + .5, h - 1), (x + 2.5, h + 4)], 4) for x, h in xs] and i

# id: (ikon, nama Indonesia, keterangan, nama Inggris, keterangan)
FORMS = {
	"bolt": (lambda: M().disc(10.5, 5, 3.4, 4).line((1, 14), (7, 8), 2).line((1, 10), (5, 6), 2).line((5, 14), (9, 10), 2).dot(9, 3, 5, 2),
		"Peluru", "Satu tembakan lurus yang meledak kecil di musuh pertama.", "Bolt", "One straight shot that bursts on the first enemy."),
	"breath": (lambda: M().poly([(1, 7.5), (13, 1), (15, 7.5), (13, 14)], 3).poly([(3, 7.5), (11, 4), (12, 7.5), (11, 11)], 5),
		"Napas", "Semburan kerucut ke depan, empat kali berturut-turut.", "Breath", "A cone sprayed ahead, four times in a row."),
	"wall": (lambda: M().poly([(1, 5), (4, 3), (4, 14), (1, 14)], 3).poly([(5, 2), (10, 2), (10, 14), (5, 14)], 4).poly([(11, 3), (14, 5), (14, 14), (11, 14)], 3).line((5, 8), (9, 8), 2),
		"Tembok", "Tembok elemen berdiri di depanmu dan melukai yang menyentuhnya.", "Wall", "A wall of the element that hurts whoever touches it."),
	"orbit": (lambda: M().arc(7.5, 7.5, 6, 0, 360, 2, 1).disc(7.5, 1.8, 1.7, 5).disc(2.4, 10.8, 1.7, 5).disc(12.6, 10.8, 1.7, 5).dot(7, 7, 3, 2),
		"Cincin Orbit", "Bola elemen mengitarimu tiga detik dan memukul yang mendekat.", "Orbit", "Orbs circle you for three seconds and strike whoever comes near."),
	"tide": (lambda: M().poly([(1, 13), (3, 6), (8, 2), (14, 4), (10, 6), (10, 9), (14, 13)], 3).arc(8.5, 7, 4.6, 180, 330, 5, 1.2).ground(14),
		"Ombak", "Ombak lebar menyapu lurus ke depan dan menembus semua musuh.", "Tide", "A wide wave that sweeps forward through every enemy."),
	"pillar": (lambda: M().poly([(5, 1), (11, 1), (11, 13), (5, 13)], 4).line((8, 2), (8, 12), 5).ground(14).poly([(1, 13), (4, 9), (4, 13)], 3).poly([(12, 9), (15, 13), (12, 13)], 3),
		"Pilar", "Pilar menyembur tiga kali dari bawah sasaran, makin besar.", "Pillar", "A pillar erupts three times under the target, bigger each time."),
	"tornado": (lambda: M().line((1, 2), (14, 2), 4, 1).line((2, 4), (13, 4), 3).line((4, 6), (13, 6), 4).line((4, 8), (10, 8), 3).line((6, 10), (11, 10), 4).line((6, 12), (9, 12), 3).line((7, 14), (8, 14), 4),
		"Tornado", "Pusaran berdiri yang menarik musuh lalu mencabiknya lima kali.", "Tornado", "A standing funnel that pulls enemies in and shreds them five times."),
	"swarm": (lambda: M().disc(3, 4, 1.8, 4).disc(9, 2.6, 1.8, 4).disc(13, 8, 1.8, 4).disc(6, 9, 1.8, 4).disc(11, 13, 1.8, 4).line((0, 8), (2, 6), 2).line((3, 13), (5, 11), 2).line((8, 15), (9, 14), 2),
		"Kawanan", "Enam bola kecil mengejar musuh terdekat sendiri-sendiri.", "Swarm", "Six small orbs, each hunting the nearest enemy."),

	"twin_cut": (lambda: M().arc(-2, 14, 13, 285, 355, 4, 1.8).arc(17, 14, 13, 185, 255, 3, 1.8),
		"Tebasan Kembar", "Dua sabetan menyilang yang cepat dan murah.", "Twin Cut", "Two quick, cheap crossing slashes."),
	"cross_wave": (lambda: M().line((2, 2), (12, 12), 4, 2).line((12, 2), (2, 12), 4, 2).dot(6, 6, 5, 3).line((14, 5), (14, 10), 3),
		"Gelombang Silang", "Dua sabit miring terbang menembus barisan.", "Cross Wave", "Two tilted crescents fly through a whole line."),
	"blade_dance": (lambda: M().arc(7.5, 7.5, 6.4, 200, 340, 4).arc(7.5, 7.5, 6.4, 20, 160, 4).blade((4, 11), (11, 4), 1),
		"Tarian Pedang", "Empat putaran beruntun, yang terakhir paling keras.", "Blade Dance", "Four spins in a row, the last one hardest."),
	"flash_step": (lambda: M().line((0, 8), (15, 8), 5).line((1, 7), (12, 7), 4).line((1, 9), (12, 9), 3).spark(11, 8, 4, 5).line((2, 4), (6, 4), 2).line((2, 12), (6, 12), 2),
		"Langkah Kilat", "Melesat menembus musuh sambil menebas semua di jalurnya.", "Flash Step", "Dash through enemies and cut everyone on the way."),
	"moon_rise": (lambda: M().arc(4, 7, 7.5, 285, 410, 4, 2.4).arrow((3, 14), (3, 4), 2, 4, 3),
		"Bulan Terbit", "Sabetan ke atas, melompat, lalu menghantam turun.", "Moon Rise", "Slash upward, leap, then crash down."),
	"sword_rain": (lambda: M().blade((3, 0), (3, 9), 1).blade((8, 3), (8, 13), 1).blade((13, 0), (13, 9), 1).ground(15, 5, 11),
		"Hujan Pedang", "Pedang cahaya berjatuhan di area sasaran.", "Sword Rain", "Swords of light rain down on the target area."),

	"earth_split": (lambda: M().path((8, 1), (6, 5), (9, 8), (6, 11), (8, 15), tone=5, w=2).poly([(0, 13), (4, 4), (5, 13)], 3).poly([(11, 13), (12, 4), (15.5, 13)], 3),
		"Belah Bumi", "Tebasan tegak yang membelah tanah lurus ke depan.", "Earth Split", "An overhead cut that splits the ground ahead."),
	"giant_sweep": (lambda: M().arc(7.5, 14, 13, 185, 355, 4, 4).arc(7.5, 14, 9, 200, 340, 2, 1).dot(7, 13, 3, 2),
		"Sapuan Raksasa", "Satu sapuan sangat lebar, separuh lingkaran penuh.", "Giant Sweep", "One huge sweep covering half a circle."),
	"steel_gale": (lambda: spiral(M(), 7.5, 7.5, 7, 2.2, 4).disc(7.5, 7.5, 1.4, 5).line((0, 3), (3, 1), 3),
		"Badai Baja", "Berputar empat kali dengan jangkauan pedang besar.", "Steel Gale", "Four spins with a greatsword's reach."),
	"execution": (lambda: M().poly([(5, 0), (11, 0), (11, 8), (8, 11), (5, 8)], 4).line((8, 1), (8, 8), 5).ground(14, 2, 13).line((3, 12), (5, 13), 3).line((12, 12), (10, 13), 3),
		"Eksekusi", "Satu tebasan jatuh yang sangat sakit ke satu musuh.", "Execution", "One falling cut that hits a single enemy very hard."),
	"falling_blade": (lambda: M().blade((8, 0), (8, 11), 2).ground(14).arc(8, 14, 6.5, 190, 240, 3, 1).arc(8, 14, 6.5, 300, 350, 3, 1),
		"Pedang Jatuh", "Lompat tinggi dan menancap; gelombang keduanya menyebar.", "Falling Blade", "Leap high and plunge; a second shock spreads out."),
	"titan_wave": (lambda: M().arc(-3, 7.5, 8, 310, 410, 5, 1.6).arc(-3, 7.5, 12.5, 315, 405, 4, 1.6).arc(-3, 7.5, 17, 325, 395, 3, 1.6),
		"Gelombang Titan", "Tiga gelombang kerucut, tiap gelombang menjangkau lebih jauh.", "Titan Wave", "Three cone waves, each reaching farther."),

	"shadow_step": (lambda: M().disc(4, 4, 2.2, 2).poly([(1, 14), (2, 7), (6, 7), (7, 14)], 2).blade((9, 14), (14, 3), 1),
		"Langkah Bayangan", "Muncul di belakang musuh lalu menusuk dua kali.", "Shadow Step", "Appear behind an enemy and stab twice."),
	"knife_fan": (lambda: M().line((7, 14), (1, 5), 3).line((7, 14), (4, 2), 4).line((7, 14), (8, 1), 5).line((7, 14), (12, 2), 4).line((7, 14), (15, 5), 3).dot(7, 13, 2, 2),
		"Kipas Pisau", "Tujuh pisau dilempar menyebar ke depan.", "Knife Fan", "Seven knives thrown in a fan."),
	"hundred_stabs": (lambda: M().line((1, 2), (9, 4), 3).line((0, 6), (12, 6), 4).line((1, 9), (14, 8), 5).line((0, 12), (11, 10), 4).line((2, 15), (9, 12), 3),
		"Seratus Tusukan", "Delapan tusukan secepat kilat, yang terakhir dua kali lipat.", "Hundred Stabs", "Eight lightning-fast stabs, the last one doubled."),
	"knife_ring": (lambda: [i := M().dot(7, 7, 3, 2)] and [i.line((7.5 + math.cos(a) * 3.6, 7.5 + math.sin(a) * 3.6), (7.5 + math.cos(a) * 7, 7.5 + math.sin(a) * 7), 4) for a in [k * math.pi / 4 for k in range(8)]] and i,
		"Cincin Pisau", "Pisau menyebar ke segala arah, dua kali.", "Knife Ring", "Knives fly in every direction, twice."),
	"retreat_throw": (lambda: M().arrow((8, 4), (14, 4), 4).arrow((6, 11), (1, 11), 2, 4).line((8, 11), (11, 11), 2),
		"Lempar Mundur", "Melempar pisau, melompat mundur, lalu melempar lagi.", "Retreat Throw", "Throw a knife, hop back, and throw again."),
	"phantom_rush": (lambda: M().path((1, 13), (5, 4), (9, 12), (14, 2), tone=3).dot(0, 12, 4, 2).dot(4, 3, 4, 2).dot(8, 11, 4, 2).spark(13, 3, 2, 5),
		"Serbuan Hantu", "Berpindah dari musuh ke musuh, empat tusukan.", "Phantom Rush", "Blink from enemy to enemy, four strikes."),

	"tree_feller": (lambda: M().axe(5, 4).line((12, 1), (12, 14), 2, 3).line((11, 6), (13, 6), 5),
		"Penebang", "Dua ayunan ke satu musuh, yang kedua jauh lebih berat.", "Tree Feller", "Two swings at one enemy, the second far heavier."),
	"axe_storm": (lambda: M().axe(8, 2, 1).arc(7.5, 8, 7, 90, 260, 3, 1.4).arc(7.5, 8, 7, 20, 60, 3, 1.4),
		"Badai Kapak", "Dua putaran lalu hantaman ke sekeliling.", "Axe Storm", "Two spins, then a slam all around."),
	"skull_drop": (lambda: M().disc(7.5, 10, 4, 4).cut((5, 9), (6, 9), (9, 9), (10, 9), (7, 12), (8, 12)).arrow((7, 0), (7, 4), 3, 5, 2),
		"Hantam Tengkorak", "Melompat pendek dan membelah kepala yang di depan.", "Skull Drop", "A short leap that splits the heads in front."),
	"boomerang": (lambda: M().poly([(2, 2), (13, 7.5), (2, 13), (6, 7.5)], 4).arc(9, 7.5, 6, 280, 440, 2, 1),
		"Kapak Bumerang", "Kapak bayangan terbang lurus dua kali.", "Boomerang Axe", "A ghost axe flies the line twice."),
	"rage_chop": (lambda: M().line((2, 1), (7, 14), 4, 2).line((7, 1), (4, 14), 3, 2).line((12, 0), (12, 13), 5, 2),
		"Cincang Murka", "Tiga bacokan, makin lama makin berat.", "Rage Chop", "Three chops, each heavier than the last."),
	"ground_claw": (lambda: M().path((3, 1), (2, 6), (4, 10), (3, 15), tone=4).path((8, 0), (7, 5), (9, 10), (8, 15), tone=5).path((13, 1), (12, 6), (14, 10), (13, 15), tone=4),
		"Cakar Tanah", "Retakan lebar mencakar tanah di depan.", "Ground Claw", "Wide cracks claw the ground ahead."),

	"quake_slam": (lambda: M().hammer(7, 1).ground(12).line((1, 14), (4, 13), 3).line((14, 14), (11, 13), 3).line((6, 15), (9, 15), 3),
		"Hantaman Gempa", "Menghantam tanah; gelombang kedua melebar.", "Quake Slam", "Slam the ground; a second shock widens."),
	"sky_hammer": (lambda: M().poly([(3, 4), (13, 4), (13, 10), (3, 10)], 4).line((8, 0), (8, 3), 2, 1).line((1, 1), (1, 6), 3).line((15, 1), (15, 6), 3).ground(14).line((4, 12), (11, 12), 5),
		"Palu Langit", "Palu raksasa jatuh dari langit di sasaran.", "Sky Hammer", "A giant hammer falls from the sky on the target."),
	"pendulum": (lambda: M().line((7, 0), (3, 8), 2).disc(3, 10.6, 3, 4).arc(7.5, 1, 12, 40, 90, 3, 1).line((8, 0), (12, 8), 1).disc(12, 9, 1.4, 3),
		"Bandul", "Dua ayunan lebar bolak-balik.", "Pendulum", "Two wide swings, back and forth."),
	"bone_breaker": (lambda: M().line((2, 13), (12, 3), 4, 2).disc(2.5, 11.5, 1.6, 4).disc(4.5, 13.5, 1.6, 4).disc(11, 2.4, 1.6, 4).disc(13.4, 4.6, 1.6, 4).cut((7, 8), (8, 7), (8, 8), (7, 9), (9, 7)),
		"Pematah Tulang", "Satu pukulan lambat yang meremukkan satu musuh.", "Bone Breaker", "One slow blow that crushes a single enemy."),
	"long_crack": (lambda: M().path((0, 8), (4, 6), (7, 9), (11, 6), (15, 8), tone=5).path((4, 6), (5, 2), tone=3).path((7, 9), (6, 13), tone=3).path((11, 6), (13, 2), tone=3).path((11, 7), (12, 12), tone=3),
		"Retakan Panjang", "Hantaman yang merambat jauh lurus ke depan.", "Long Crack", "A slam whose crack runs far ahead."),
	"gravity_pull": (lambda: M().disc(7.5, 7.5, 2, 5).arrow((0, 0), (4, 4), 3, 4, 2).arrow((15, 0), (11, 4), 3, 4, 2).arrow((0, 15), (4, 11), 3, 4, 2).arrow((15, 15), (11, 11), 3, 4, 2),
		"Tarikan Bumi", "Menarik semua yang dekat, lalu menghantam mereka.", "Gravity Pull", "Drag everyone nearby in, then slam them."),

	"flurry": (lambda: M().arrow((0, 3), (11, 3), 3, 4, 2).arrow((0, 8), (14, 8), 4, 5, 3).arrow((0, 13), (11, 13), 3, 4, 2),
		"Tusukan Beruntun", "Tiga tusukan cepat dan satu tusukan penutup.", "Flurry", "Three fast thrusts and a finisher."),
	"dragon_dive": (lambda: M().line((8, 0), (8, 8), 3, 1).poly([(4, 7), (8, 14), (13, 7)], 5).poly([(0, 2), (6, 5), (6, 8), (2, 6)], 3).poly([(16, 2), (10, 5), (10, 8), (14, 6)], 3).ground(15, 3, 13),
		"Terjun Naga", "Melompat tinggi; sasaran dihantam dari atas.", "Dragon Dive", "Leap high while the target is struck from above."),
	"pole_sweep": (lambda: M().arc(7.5, 7.5, 7, 0, 300, 3, 1.4).line((7, 7), (13, 2), 4).poly([(11, 1), (15.5, 0), (14, 5)], 5),
		"Sapuan Gagang", "Satu putaran dengan jangkauan tombak penuh.", "Pole Sweep", "One spin at the spear's full reach."),
	"skewer_charge": (lambda: M().line((4, 8), (12, 8), 4, 1).poly([(10, 4), (16, 8), (10, 12)], 5).line((0, 4), (6, 4), 2).line((0, 8), (3, 8), 2).line((0, 12), (6, 12), 2),
		"Terjang Sate", "Menerjang lurus dan menusuk semua di jalur.", "Skewer Charge", "Charge straight and skewer the whole line."),
	"javelin": (lambda: M().line((1, 14), (11, 4), 3).poly([(9, 3), (15, 0), (12, 6)], 5).line((1, 9), (4, 6), 2).line((6, 14), (9, 11), 2),
		"Lembing", "Tombak cahaya melesat sangat jauh.", "Javelin", "A spear of light flies very far."),
	"spear_forest": (lambda: spears(M().ground(15), [(2, 6), (7, 1), (12, 5)]),
		"Hutan Tombak", "Tombak mencuat dari tanah tiga kali, makin luas.", "Spear Forest", "Spears burst from the ground three times, wider each time."),

	"harvest": (lambda: M().arc(6, 10, 9, 200, 350, 4, 2.6).line((2, 14), (2, 9), 3).line((6, 14), (6, 8), 3).line((10, 14), (10, 9), 3).ground(15),
		"Panen", "Sabetan sangat lebar ke semua yang di depan.", "Harvest", "A very wide reap across everything in front."),
	"soul_reap": (lambda: M().arc(5, 9, 7, 230, 370, 4, 2).disc(6, 11, 2.4, 5).cut((5, 11), (7, 11)).dot(6, 14, 4),
		"Cabut Jiwa", "Dua sabetan ke satu musuh, jeda lalu mencabut.", "Soul Reap", "Two cuts on one enemy, a pause, then the reaping."),
	"death_wheel": (lambda: M().arc(7.5, 7.5, 6.6, 0, 360, 3, 1.4).line((7, 1), (7, 14), 4).line((1, 7), (14, 7), 4).line((3, 3), (12, 12), 2).line((12, 3), (3, 12), 2).dot(6, 6, 5, 3),
		"Roda Maut", "Tiga roda sabit menggelinding lurus ke depan.", "Death Wheel", "Three scythe wheels roll straight ahead."),
	"grim_hook": (lambda: M().line((14, 1), (6, 9), 2).arc(5, 9, 4.4, 0, 200, 5, 1.7).arrow((14, 12), (10, 12), 3, 4, 2),
		"Kait Maut", "Mengait musuh mendekat, lalu menyabet semuanya.", "Grim Hook", "Hook enemies close, then reap them all."),
	"scythe_field": (lambda: M().arc(4, 5, 4, 180, 320, 4, 1.5).arc(12, 5, 4, 180, 320, 4, 1.5).arc(8, 12, 4, 180, 320, 5, 1.5).ground(15, 3, 12),
		"Ladang Sabit", "Sabit berputar menetap di area sasaran.", "Scythe Field", "Spinning scythes linger on the target area."),
	"night_dance": (lambda: M().disc(9, 6, 5, 3).cut(*[(x, y) for x in range(16) for y in range(16) if math.hypot(x - 11.6, y - 4.6) <= 4]).arc(7.5, 9, 6.4, 40, 170, 4, 1.4).spark(12, 5, 1, 5),
		"Tarian Malam", "Tiga putaran sabit, yang terakhir melebar.", "Night Dance", "Three scythe spins, the last one widens."),

	"heavy_arrow": (lambda: M().line((1, 13), (9, 5), 3, 2).poly([(6, 2), (15.5, 0), (14, 9)], 5).line((0, 11), (2, 9), 2).line((4, 15), (6, 13), 2),
		"Panah Berat", "Satu panah berat ke satu sasaran.", "Heavy Arrow", "One heavy arrow at one target."),
	"arrow_rain": (lambda: M().arrow((3, 0), (3, 9), 3, 5, 2).arrow((8, 4), (8, 13), 3, 5, 2).arrow((13, 0), (13, 9), 3, 5, 2),
		"Hujan Panah", "Lima gelombang panah jatuh di area luas.", "Arrow Rain", "Five waves of arrows over a wide area."),
	"split_arrow": (lambda: M().line((0, 8), (5, 8), 3).arrow((5, 8), (13, 2), 3, 5, 3).arrow((5, 8), (14, 8), 3, 5, 3).arrow((5, 8), (13, 14), 3, 5, 3),
		"Panah Pecah", "Satu panah pecah menjadi tujuh.", "Split Arrow", "One arrow splits into seven."),
	"piercing_arrow": (lambda: M().arrow((0, 8), (15, 8), 4, 5, 3).arc(5, 8, 3.6, 0, 360, 2, 1).arc(10, 8, 3.6, 0, 360, 2, 1).line((0, 8), (13, 8), 5),
		"Panah Tembus", "Menembus semua musuh sampai sangat jauh.", "Piercing Arrow", "Pierces every enemy over a long distance."),
	"hunter_arrows": (lambda: M().arc(10, 6, 4.6, 0, 360, 3, 1).spark(10, 6, 1, 5).arrow((0, 10), (5, 8), 4, 5, 2).arrow((3, 15), (7, 11), 4, 5, 2),
		"Panah Pemburu", "Empat panah mengejar musuh terdekat.", "Hunter Arrows", "Four arrows hunt the nearest enemies."),
	"burst_arrow": (lambda: [i := M().disc(9, 7, 3, 5)] and [i.line((9 + math.cos(a) * 4, 7 + math.sin(a) * 4), (9 + math.cos(a) * 6.4, 7 + math.sin(a) * 6.4), 3) for a in [k * math.pi / 4 for k in range(8)]] and i.line((0, 15), (6, 10), 4),
		"Panah Ledak", "Meledak di sasaran dan mengenai sekitarnya.", "Burst Arrow", "Explodes on the target and everyone near it."),

	"rapid_bolts": (lambda: M().line((0, 4), (3, 4), 4, 2).line((5, 4), (8, 4), 4, 2).line((10, 4), (14, 4), 5, 2).line((2, 10), (5, 10), 3, 2).line((7, 10), (10, 10), 3, 2).line((12, 10), (14, 10), 4, 2),
		"Tembakan Beruntun", "Lima anak panah cepat ke satu arah.", "Rapid Bolts", "Five quick bolts in one direction."),
	"scatter_bolts": (lambda: [i := M().poly([(0, 5), (4, 6), (4, 9), (0, 10)], 2)] and [i.line((5 + abs(k) * .2, 7.5 + k), (14 - abs(k) * .8, 7.5 + k * 3), 4 if k else 5) for k in (-2, -1, 0, 1, 2)] and i,
		"Tembakan Sebar", "Sembilan anak panah menyebar jarak dekat.", "Scatter Bolts", "Nine bolts spread at close range."),
	"grenade_bolt": (lambda: M().disc(7, 9.5, 4.6, 3).dot(5, 7, 5, 2).line((9, 4), (12, 2), 2, 1).spark(13, 2, 2, 5),
		"Granat", "Peledak jatuh di sasaran dan menghantam area.", "Grenade Bolt", "An explosive drops on the target area."),
	"rail_bolt": (lambda: M().line((0, 7), (15, 7), 5, 2).line((0, 4), (11, 4), 2).line((0, 11), (11, 11), 2).arc(5, 7.5, 5, 290, 430, 3, 1).arc(9, 7.5, 5, 290, 430, 3, 1),
		"Panah Rel", "Mengisi tenaga, lalu garis lurus terjauh dari semua skill.", "Rail Bolt", "Charges up, then the longest line of all skills."),
	"bolt_mine": (lambda: M().poly([(2, 13), (4, 9), (11, 9), (13, 13)], 3).line((7, 6), (7, 8), 2, 1).dot(6, 4, 5, 3).ground(14).line((2, 5), (3, 6), 4).line((12, 5), (11, 6), 4),
		"Ranjau", "Ranjau menunggu dan meledak saat ada musuh mendekat.", "Bolt Mine", "A mine that waits and blows when an enemy comes near."),
	"recoil_blast": (lambda: M().disc(11, 7.5, 3.4, 5).arc(11, 7.5, 5.2, 0, 360, 3, 1).arrow((6, 7), (0, 7), 2, 4, 3),
		"Ledakan Mundur", "Meledakkan sekeliling dan melemparmu mundur.", "Recoil Blast", "Blast everything around and kick yourself back."),
}

# Pasangannya sama dengan Art.FUSIONS; di id-nya selalu elemen yang lebih dulu di enum ModParticles.Element di depan
FUSIONS = {
	"arcane_frost": ("Aurora", "Aurora"), "arcane_shadow": ("Gerhana", "Eclipse"), "fire_wind": ("Badai Api", "Firestorm"), "fire_stone": ("Magma", "Magma"),
	"soul_holy": ("Leluhur", "Ancestor"), "soul_shadow": ("Kematian", "Death"), "wind_frost": ("Badai Salju", "Blizzard"), "holy_spirit": ("Kehidupan", "Life"),
	"storm_rage": ("Guntur", "Thunder"), "storm_water": ("Badai Laut", "Seastorm"), "spirit_stone": ("Akar", "Root"), "rage_water": ("Darah", "Blood"),
}

NAMES = {
	"arcane": ("Bintang", "Star"), "fire": ("Api", "Fire"), "soul": ("Jiwa", "Soul"), "wind": ("Angin", "Wind"), "holy": ("Suci", "Holy"), "storm": ("Petir", "Storm"), "frost": ("Es", "Frost"),
	"shadow": ("Bayangan", "Shadow"), "spirit": ("Roh", "Spirit"), "rage": ("Amarah", "Rage"), "stone": ("Batu", "Stone"), "water": ("Air", "Water"),
}
# Tongkat legenda punya nama sendiri
LEGENDS = {
	"arcane": ("Astrarion, Tongkat Bintang Pertama", "Astrarion, Staff of the First Star"), "fire": ("Ignivar, Jantung Matahari", "Ignivar, Heart of the Sun"),
	"soul": ("Requiem, Penuntun Arwah", "Requiem, Guide of Souls"), "wind": ("Zephyra, Napas Langit", "Zephyra, Breath of the Sky"), "holy": ("Lumenora, Fajar Abadi", "Lumenora, Eternal Dawn"),
	"storm": ("Voltaris, Murka Langit", "Voltaris, Wrath of Heaven"), "frost": ("Glaciem, Musim Dingin Terakhir", "Glaciem, the Last Winter"), "shadow": ("Noctis, Malam Tanpa Akhir", "Noctis, Night Without End"),
	"spirit": ("Yggra, Akar Dunia", "Yggra, Root of the World"), "rage": ("Berserka, Amarah Purba", "Berserka, Primal Fury"), "stone": ("Terragon, Tulang Bumi", "Terragon, Bone of the Earth"),
	"water": ("Thalassa, Air Mata Samudra", "Thalassa, Tear of the Ocean"),
}

TEXT = {
	"mineadd.element.water": ("Air", "Water"),
	"mineadd.element.water.desc": ("Memadamkan mob api dan mendorong musuh.", "Douses fiery mobs and pushes enemies."),
	"mineadd.element.steel": ("Baja", "Steel"),
	"mineadd.element.steel.desc": ("Senjata tanpa elemen: paling murah, tanpa efek.", "Plain weapon: cheapest, no effect."),
	"mineadd.area.single": ("Satu musuh", "Single target"), "mineadd.area.line": ("Garis", "Line"), "mineadd.area.cone": ("Kerucut", "Cone"),
	"mineadd.area.around": ("Sekeliling (AoE)", "Around you (AoE)"), "mineadd.area.zone": ("Area di sasaran", "Target area"), "mineadd.area.chain": ("Berantai", "Chain"),
	"mineadd.weapon.sword": ("Pedang", "Sword"), "mineadd.weapon.greatsword": ("Pedang Besar", "Greatsword"), "mineadd.weapon.dagger": ("Belati", "Dagger"), "mineadd.weapon.axe": ("Kapak", "Axe"),
	"mineadd.weapon.hammer": ("Palu", "Hammer"), "mineadd.weapon.spear": ("Tombak", "Spear"), "mineadd.weapon.scythe": ("Sabit", "Scythe"), "mineadd.weapon.staff": ("Tongkat", "Wand"),
	"mineadd.weapon.bow": ("Busur", "Bow"), "mineadd.weapon.crossbow": ("Busur Silang", "Crossbow"),
	"mineadd.art.up": ("%s naik ke rank %s!", "%s reached rank %s!"), "mineadd.art.rank": ("Rank %s", "Rank %s"), "mineadd.art.unknown": ("Jurus itu tidak dikenal.", "Unknown art."),
	"mineadd.art.need": ("Jurus ini butuh %s di tangan.", "This art needs a %s in hand."),
	"mineadd.art.title": ("Buku Jurus", "Book of Arts"), "mineadd.art.open": ("Buku Jurus", "Book of Arts"), "mineadd.art.mine": ("Jurusku", "Mine"),
	"mineadd.art.second": ("Gabung:", "Fuse:"), "mineadd.art.damage": ("Damage %s", "Damage %s"),
	"mineadd.art.mana": ("%s mana", "%s mana"), "mineadd.art.energy": ("%s energi", "%s energy"), "mineadd.art.set": ("Pasang ke:", "Assign to:"),
	"mineadd.art.next": ("%s / %s ke rank %s", "%s / %s to rank %s"), "mineadd.art.max": ("Rank tertinggi", "Highest rank"), "mineadd.art.foe": ("Musuh minimal level %s", "Foe level %s or higher"),
	"mineadd.art.empty": ("Belum ada jurus yang pernah kena musuh.", "No art has hit an enemy yet."),
	"mineadd.art.rule": ("Rank naik kalau jurus mengenai musuh yang sepadan. Memukul udara atau mob spawner tidak dihitung.", "Ranks rise when the art hits worthy foes. Hitting air or spawner mobs does not count."),
	"mineadd.combo.grades": ("Rank musuh: %s", "Enemy rank: %s"),
	"mineadd.combo.grades.desc": ("Huruf rank di atas musuh yang dibidik. Merah = di atas rank senjatamu, menangkisnya membuat senjata cepat habis. Bos tidak ditandai.",
		"Rank letter above the enemy you aim at. Red = above your weapon rank, parrying it wears the weapon out fast. Bosses are not marked."),
	"mineadd.weapon.rank": ("Rank senjata: %s", "Weapon rank: %s"),
	"mineadd.parry.worn": ("Rank musuh %s, senjatamu %s: senjata cepat habis!", "Enemy rank %s, your weapon %s: it is wearing out fast!"),
	"mineadd.parry.strained": ("Rank musuh %s, senjatamu %s: energimu terkuras!", "Enemy rank %s, your weapon %s: your energy drains!"),
	"mineadd.skill.parry": ("Tangkis", "Parry"), "key.mineadd.parry": ("Skill: Tangkis", "Skill: Parry"),
	"mineadd.skill.parry.desc": ("Tepat sebelum kena: serangan dari depan batal, panah berbalik, musuh goyah, jatuh tidak sakit. Musuh di atas rank senjatamu membuat senjata cepat habis. Klik kanan kalau tangan kiri kosong",
		"Right before impact: attacks from the front are cancelled, arrows fly back, foes stagger, falls do not hurt. Foes above your weapon rank wear it out fast. Right click when the off hand is empty"),
	"key.mineadd.arts": ("Buku Jurus", "Book of Arts"),
	"mineadd.sound.hit_water": ("Air menghantam", "Water hits"), "mineadd.sound.blast_water": ("Air meledak", "Water bursts"), "mineadd.sound.cast_water": ("Sihir air dirapal", "Water magic is cast"),
	"mineadd.wand.tier.common": ("Tongkat biasa", "Common wand"), "mineadd.wand.tier.rare": ("Tongkat langka", "Rare wand"), "mineadd.wand.tier.legend": ("Tongkat legenda", "Legendary wand"),
	"mineadd.wand.boost": ("Spell %s +%s%%, spell lain +%s%%", "%s spells +%s%%, other spells +%s%%"), "mineadd.wand.thrift": ("Spell %s lebih hemat 15%% mana", "%s spells cost 15%% less mana"),
	"mineadd.wand.click": ("Klik kanan: %s (%s mana)", "Right click: %s (%s mana)"),
}


def lang():
	text = dict(TEXT)
	for name, (_, title, desc, title_en, desc_en) in FORMS.items():
		text[f"mineadd.form.{name}"], text[f"mineadd.form.{name}.desc"] = (title, title_en), (desc, desc_en)
	text.update({f"mineadd.fusion.{pair}": names for pair, names in FUSIONS.items()})
	for name, (e, tier) in WANDS.items():
		a, b = NAMES[e]
		text[f"item.mineadd.{name}"] = LEGENDS[e] if tier == "legend" else (f"Tongkat {a}", f"{b} Wand") if tier == "common" else (f"Tongkat {a} Agung", f"Grand {b} Staff")
	for side, code in enumerate(("id_id", "en_us")):
		path = ASSETS / f"lang/{code}.json"
		old = json.loads(path.read_text())
		# Sepuluh bentuk racikan sudah punya nama
		for shape in "spear nova rain trail dome vortex crescent chain meteor trap".split():
			for tail in ("", ".desc"):
				old[f"mineadd.form.{shape}{tail}"] = old[f"mineadd.shape.{shape}{tail}"]
		old.update({k: v[side] for k, v in text.items()})
		path.write_text(json.dumps(old, ensure_ascii=False, indent="\t") + "\n")


if __name__ == "__main__":
	made = {name: form[0]().image(GREY) for name, form in FORMS.items()}
	for name, im in made.items():
		im.save(OUT / f"craft/{name}.png")
	steel = Icon().poly([(13, 0), (15.5, 2.5), (7, 11), (4.5, 8.5)], 4).line((3, 8), (7, 12), 2).line((1, 14), (4, 11), 3, 1).image(GREY)
	steel.save(OUT / "craft/element/steel.png")
	lang()
	if len(sys.argv) > 1: # lembar periksa
		sheet = Image.new("RGBA", (12 * 72, -(-len(made) // 12) * 72), NIGHT[2])
		for i, im in enumerate([*made.values(), steel]):
			sheet.alpha_composite(im.resize((64, 64), 0), (i % 12 * 72 + 4, i // 12 * 72 + 4))
		sheet.save(sys.argv[1])
