"""Lagu latar Mineadd. Semuanya karangan sendiri dengan tangga nada gereja abad pertengahan (doria, frigia, miksolidia), dengungan kuin kosong,
dan alat musik yang mendekati zamannya: kecapi, harpa, rekorder, dulcimer, syalmai, gaita, tabor. Dimainkan musik.py."""
from musik import Song, bass, grow, pad, pluck

HALL, CAVE, FIELD, DEEP = (2.6, 4200, .26), (3.6, 3000, .34), (1.3, 5200, .15), (4.8, 2200, .42)


def menu():
	"""Gerbang Fajar: doria D, tiga ketuk, dari harpa sendirian sampai semua alat."""
	s = Song(80, 3, loop=True, hall=HALL)
	arp = pluck("harpa", 50, (0, 2, 3, 4, 3, 2), .5, 66)
	a = "Dm C Dm Am F C G Am Dm C F G Dm C Dm Dm"
	tune = """d5:2 e5:1 | e5:1.5 d5:.5 c5:1 | a4:2 d5:1 | e5:3 | f5:1.5 g5:.5 a5:1 | g5:1.5 f5:.5 e5:1 | d5:1 b4 d5 | ~e5:3 |
		d5:2 e5:1 | g5:1.5 f5:.5 e5:1 | f5:1 a5 c6 | b5:2 g5:1 | a5:1.5 f5:.5 d5:1 | e5:1 c5 e5 | d5:3 | d5:2 r:1"""
	s.play(0, "Dm C Dm Am", arp, bass("selo", 38, loud=52))
	s.play(4, a, arp, bass("selo", 38, loud=58))
	s.tune("rekorder", 4, tune, 78)
	b = "F G Am Em F G Am Am"
	s.play(20, b, arp, pad("dawai", 53, 58), bass("bas", 36, loud=70), pad("paduan", 57, 40))
	s.tune("biola", 20, "a5:2 c6:1 | b5:1.5 a5:.5 g5:1 | e5:1 a5 c6 | b5:3 | a5:1 g5 f5 | g5:1 b5 d6 | ~c6:2 b5:1 | a5:3", 80)
	s.tune("terompet", 20, "f4:3 | g4:2 d4:1 | c4:2 e4:1 | g4:3 | f4:2 a4:1 | g4:3 | a4:2 g4:1 | e4:3", 62)
	s.drum(20, 7, "o..... | o...t.", 56)
	s.drum(27, 1, "o..ttO", 66)
	s.play(28, a, arp, pad("dawai", 53, 66), pad("paduan", 57, 56), bass("bas", 36, loud=78))
	s.tune("rekorder", 28, tune, 86)
	s.tune("biola", 28, tune, 78, up=-12)
	s.tune("terompet", 28, "a4:3 | g4:3 | f4:2 g4:1 | a4:3 | c5:3 | g4:3 | b4:2 g4:1 | a4:3 | a4:3 | g4:3 | c5:3 | d5:2 b4:1 | a4:3 | g4:3 | f4:2 e4:1 | d4:3", 66)
	s.drum(28, 15, "O...t. | o..tt.", 64)
	s.drum(43, 1, "o.....", 60)
	return grow(s, 28, {
		"C": ("Am Em F C Dm Am G G", "c6:2 b5:1 | g5:1 e5 b5 | a5:1.5 g5:.5 f5:1 | e5:3 | f5:1 a5 d6 | c6:2 a5:1 | b5:1 a5 g5 | d5:3"),
		"D": ("F C Dm Am F C Em Am", "a4:1 c5 f5 | e5:2 c5:1 | d5:1 f5 a5 | e5:3 | f5:1.5 e5:.5 c5:1 | g5:2 e5:1 | g5:1 e5 b4 | c5:3"),
	}, {
		"sepi": lambda: (pluck("kecapi", 50, (0, 2, 3, 4, 3, 2), .5, 62, 3), bass("selo", 38, loud=50),),
		"ramai": lambda: (arp, pad("dawai", 53, 60), pad("paduan", 57, 48), bass("bas", 36, loud=72),),
	}, {"pelan": ("o..... | o...t.", 54, "genderang")}, ["D klarinet bed=sepi loud=74", "C suling bed=sepi alto=klarinet loud=74", "D rekorder,selo- bed=ramai drum=pelan loud=78", "C biola bed=ramai drum=pelan alto=terompet loud=82"])


def desa_1():
	"""Pasar Pagi: tarian enam per delapan, miksolidia G. Rekorder dulu, lalu biola desa dan tabor ikut."""
	s = Song(318, 6, hall=FIELD)
	strum = pluck("kecapi", 43, ((0, 2, 3), None, 3, (1, 3, 4), None, 4), 1, 70, 2)
	a, b, c = "G G F G G C F G", "G C F G Dm F G G", "Am G F G Am G F G"
	ta = """g4:2 b4:1 d5:2 b4:1 | d5:1 e5 d5 b4:2 g4:1 | a4:2 c5:1 f5:2 e5:1 | d5:1 c5 a4 b4:3 | g4:2 b4:1 d5:2 g5:1 | e5:1 f5 e5 c5:2 e5:1 | f5:1 e5 c5 a4:2 c5:1 | b4:1 a4 f4 g4:3"""
	tb = """g5:2 d5:1 g5:2 a5:1 | g5:1 e5 c5 e5:2 g5:1 | f5:2 c5:1 f5:1 g5 a5 | g5:1 f5 e5 d5:3 | f5:1 e5 d5 a4:2 d5:1 | c5:1 a4 c5 f5:2 e5:1 | d5:1 b4 g4 a4 b4 f4 | ~g4:4 r:2"""
	tc = """a4:3 c5:2 e5:1 | d5:3 b4:2 g4:1 | c5:3 a4:2 f4:1 | g4:3 b4:2 d5:1 | e5:2 c5:1 a4:2 c5:1 | d5:2 b4:1 g4:2 b4:1 | c5:1 a4 c5 f5:1 e5 c5 | d5:3 g5:3"""
	s.play(0, "G5 . F G", strum)
	s.drum(0, 4, "o..t.t", 60)
	s.play(4, a, strum); s.tune("rekorder", 4, ta, 82)
	s.play(12, a, strum, bass("selo", 36, ((0, 3), (3, 3)), 60, (1,))); s.tune("rekorder", 12, ta, 86); s.tune("biola_desa", 12, ta, 62, up=-12)
	s.play(20, b, strum, bass("selo", 36, ((0, 3), (3, 3)), 66, (1,))); s.tune("biola_desa", 20, tb, 84); s.tune("rekorder", 20, tb, 66)
	s.play(28, c, strum, pad("gaita", 55, 40, 2)); s.tune("syalmai", 28, tc, 72)
	s.play(36, b, strum, bass("selo", 36, ((0, 3), (3, 3)), 70, (1,))); s.tune("rekorder", 36, tb, 90); s.tune("biola_desa", 36, tb, 82)
	s.play(44, a, strum, bass("selo", 36, ((0, 3), (3, 3)), 70, (1,)), pad("gaita", 55, 38, 2)); s.tune("rekorder", 44, ta, 92, up=12); s.tune("biola_desa", 44, ta, 84)
	s.drum(4, 8, "o..t.t", 56); s.drum(12, 16, "o.xt.x", 62); s.drum(28, 8, "o..t..", 58); s.drum(36, 15, "O.xt.x | o.xtxx", 68); s.drum(51, 1, "O..O..", 74)
	s.play(52, "G5", pluck("kecapi", 43, ((0, 1, 2, 3),), 1, 82, 6), bass("selo", 36, loud=66)); s.tune("rekorder", 52, "g5:5 r:1", 80); s.drum(52, 1, "O.....", 70)
	return grow(s, 44, {
		"A": (a, ta),
		"B": (b, tb),
		"D": ("Dm C G . Dm F C G", "d5:2 f5:1 a5:2 f5:1 | e5:2 c5:1 g4:3 | b4:1 c5 d5 g5:2 d5:1 | b4:6 | a5:1 g5 f5 d5:2 f5:1 | c5:2 f5:1 a5:3 | g5:1 f5 e5 c5:2 e5:1 | d5:6"),
		"E": ("C G C G F C F G", "e5:3 g5:3 | d5:2 c5:1 b4:3 | c5:1 d5 e5 g5:2 e5:1 | d5:6 | f5:3 a5:3 | g5:2 f5:1 e5:3 | c5:1 d5 c5 a4:2 f4:1 | g4:6"),
	}, {
		"tipis": lambda: (pluck("dulcimer", 55, (0, 2, 3, 1, 3, 4), 1, 56, 2), bass("selo", 36, loud=54),),
		"penuh": lambda: (strum, bass("selo", 36, ((0, 3), (3, 3)), 68, (1,)), pad("gaita", 55, 36, 2),),
	}, {"tepuk": ("o..x.. | o.xx.x", 56, "genderang"), "tari": ("O.xt.x | o.xtxx", 64, "genderang")}, ["E suling bed=tipis", "D klarinet bed=tipis drum=tepuk alto=fagot", "E rekorder,biola_desa bed=penuh drum=tari", "D syalmai bed=penuh drum=tari loud=72", "B dulcimer+ bed=tipis drum=tepuk key=5", "A biola_desa bed=penuh drum=tari key=5 div", "E rekorder,suling bed=penuh drum=tari key=5 alto=klarinet", "D biola_desa bed=penuh drum=tari div", "B rekorder,syalmai bed=penuh drum=tari loud=84", "E gaita bed=penuh drum=tari c loud=76"])


def desa_2():
	"""Tungku Kedai: pelan dan hangat, C ionia, kecapi dengan suling."""
	s = Song(100, 3, hall=(1.5, 4600, .18))
	lute = pluck("kecapi", 48, (0, 2, 3, 4, 3, 2), .5, 66, 3)
	a, b = "C G Am Em F C F G C G Am Em F G C C", "Am Em F C Dm Am F G Am Em F C F G C C"
	ta = """e5:2 d5:1 | b4:1.5 c5:.5 d5:1 | c5:2 b4:1 | b4:1 g4:2 | a4:1 c5 f5 | e5:1.5 d5:.5 c5:1 | a4:1 c5 e5 | ~d5:3 |
		e5:2 g5:1 | d5:1.5 c5:.5 b4:1 | c5:1 e5 a5 | g5:2 e5:1 | f5:1.5 e5:.5 c5:1 | b4:1 d5 b4 | c5:3 | c5:2 r:1"""
	tb = """a5:2 e5:1 | g5:1.5 a5:.5 b5:1 | a5:1 f5 c5 | e5:3 | f5:1 e5 d5 | c5:1 e5 a5 | a5:1.5 g5:.5 f5:1 | ~g5:3 |
		a5:2 c6:1 | b5:1.5 a5:.5 g5:1 | a5:1 g5 f5 | g5:1 e5 c5 | f5:1.5 e5:.5 c5:1 | d5:1 b4 d5 | c5:3 | c5:3"""
	s.play(0, "C G Am G", lute)
	s.play(4, a, lute); s.tune("suling", 4, ta, 76)
	s.play(20, b, lute, bass("selo", 36, loud=56), pad("dawai_pelan", 52, 40)); s.tune("biola", 20, tb, 70)
	s.play(36, a, lute, pluck("harpa", 60, (4, None, 2, None, 3, None), .5, 46), bass("selo", 36, loud=60), pad("dawai_pelan", 52, 46))
	s.tune("suling", 36, ta, 84); s.tune("klarinet", 36, "c4:3 | d4:3 | e4:2 d4:1 | b3:3 | c4:3 | c4:2 e4:1 | f4:3 | g4:2 f4:1 | e4:3 | d4:3 | c4:2 e4:1 | g4:3 | a4:2 f4:1 | g4:2 f4:1 | e4:3 | e4:3", 56)
	s.drum(20, 32, "o...s. | o..ss.", 40)
	s.slow(50, 90); s.slow(51, 74)
	s.play(52, "C5", pluck("kecapi", 48, ((0, 1, 2, 3),), 1, 64, 5))
	return grow(s, 36, {
		"A": (a, ta),
		"C": ("F G Em Am F G C .", "a4:1 c5 f5 | d5:2 b4:1 | g4:1 b4 e5 | c5:3 | a5:1 f5 c5 | b4:1 d5 g5 | e5:3 | g4:3"),
		"D": ("Am G F C Dm Em F G", "e5:2 a5:1 | g5:1.5 d5:.5 b4:1 | c5:1 f5 a5 | g5:3 | f5:2 a5:1 | g5:1 e5 b4 | a4:1 c5 f5 | d5:3"),
	}, {
		"harpa": lambda: (pluck("harpa", 48, (0, 2, 4, 3, 5, 3), .5, 56, 3),),
		"hangat": lambda: (lute, bass("selo", 36, loud=56), pad("dawai_pelan", 52, 42),),
	}, {"lembut": ("o...s. | o..ss.", 36, "genderang")}, ["C harpa+ bed=harpa loud=72", "D klarinet bed=hangat drum=lembut loud=74", "C biola bed=hangat drum=lembut alto=klarinet loud=72", "D suling bed=harpa div loud=72", "A rekorder bed=hangat drum=lembut key=5 loud=70"])


def alam_1():
	"""Jalan Raya Tua: mengembara siang hari, doria G, langkah tegap."""
	s = Song(104, 4, hall=HALL)
	harp = pluck("harpa", 43, (0, 1, 2, 3, 4, 3, 2, 1), .5, 62)
	a, b = "Gm F Gm Dm Bb F C Gm Gm F Bb C Gm F Gm Gm", "Bb F Gm C Bb F Dm Dm Eb Bb C Gm Bb F Gm Gm".replace("Eb", "C")
	ta = """g4:1.5 a4:.5 bb4:1 d5 | c5:1.5 bb4:.5 a4:2 | bb4:1 d5 g5 f5 | d5:3 r:1 | f5:1.5 g5:.5 f5:1 d5 | c5:1 a4 c5:2 | e5:1 d5 c5 bb4 | g4:3 r:1 |
		g4:1.5 a4:.5 bb4:1 d5 | f5:1.5 g5:.5 a5:2 | bb5:1 a5 g5 f5 | g5:1 e5 c5:2 | d5:1.5 c5:.5 bb4:1 g4 | a4:1 c5 f4:2 | ~g4:4 | g4:3 r:1"""
	tb = """d5:2 f5:1 bb5 | a5:1.5 g5:.5 f5:2 | g5:1 f5 d5 bb4 | c5:3 e5:1 | f5:2 d5:1 bb4 | c5:1 f5 a5:2 | a5:1.5 g5:.5 f5:1 e5 | d5:4 |
		e5:1.5 f5:.5 g5:1 c5 | d5:1 f5 bb5:2 | g5:1 a5 g5 e5 | d5:2 bb4 | bb4:1 d5 f5 d5 | c5:1.5 bb4:.5 a4:1 f4 | g4:4 | g4:3 r:1"""
	s.play(0, "G5 . F Gm", harp, bass("selo", 36, loud=52))
	s.play(4, a, harp, bass("selo", 36, loud=60)); s.tune("rekorder", 4, ta, 80)
	s.play(20, b, harp, pad("dawai", 55, 56), bass("bas", 31, loud=70)); s.tune("biola", 20, tb, 82); s.tune("terompet", 20, "bb3:4 | c4:4 | d4:4 | e4:4 | f4:4 | f4:4 | d4:4 | a4:4 | g4:4 | f4:4 | e4:4 | d4:4 | f4:4 | f4:4 | d4:4 | d4:4", 56)
	s.play(36, a, harp, pad("dawai", 55, 62), bass("bas", 31, loud=74)); s.tune("rekorder", 36, ta, 88); s.tune("biola", 36, ta, 72, up=-12)
	s.drum(4, 16, "o...t...", 44); s.drum(20, 32, "o..to.t. | o..t.ttt", 52)
	s.slow(50, 92); s.play(52, "G5", pluck("harpa", 43, (0, 1, 2, 3, 4, None, None, None), .5, 62), bass("selo", 36, loud=56))
	return grow(s, 36, {
		"C": ("Bb C Gm . Bb C Dm .", "d5:1 f5 bb5 a5 | g5:2 e5 | d5:1 bb4 g4 bb4 | d5:4 | f5:1 d5 bb4 d5 | e5:1 g5 c6:2 | a5:3 f5:1 | d5:4"),
		"D": ("Gm Dm C Gm Bb F C Gm", "bb4:2 d5:1 g5 | f5:2 d5:1 a4 | c5:1 e5 g5 e5 | d5:4 | bb5:1.5 a5:.5 f5:2 | c5:1 f5 a5:2 | g5:1 e5 c5 e5 | g5:4"),
	}, {
		"padang": lambda: (pluck("kecapi", 43, (0, 2, 3, 4, 3, 2, 3, 1), .5, 60, 3), bass("selo", 36, loud=54),),
		"luas": lambda: (harp, pad("dawai", 55, 60), pad("paduan", 55, 46), bass("bas", 31, loud=74),),
	}, {"langkah": ("o..to.t. | o..t.ttt", 48, "genderang")}, ["D syalmai bed=padang loud=68", "C suling bed=padang drum=langkah alto=klarinet loud=76", "D biola,selo- bed=luas drum=langkah loud=80"])


def alam_2():
	"""Ladang Gandum: cerah dan ringan, miksolidia D, tiga ketuk."""
	s = Song(126, 3, hall=(1.8, 4800, .2))
	lute = pluck("kecapi", 50, ((0, 2), 3, 4), 1, 68, 2.5)
	dul = pluck("dulcimer", 62, (0, 2, 1, 3, 2, 1), .5, 44, 1.5)
	a, b = "D C D A5 G D C D D C G D G C D D", "G D Em Bm G D C A5 G D Em Bm C G D D"
	ta = """d5:1 f#5 a5 | g5:1 e5 c5 | d5:2 f#5:1 | e5:3 | g5:1 b5 g5 | f#5:1.5 e5:.5 d5:1 | e5:1 c5 e5 | ~d5:3 |
		d5:1 f#5 a5 | c6:1.5 b5:.5 a5:1 | b5:1 g5 d5 | f#5:1 a5:2 | b5:1 a5 g5 | e5:1 g5 e5 | d5:3 | d5:2 r:1"""
	tb = """b4:2 d5:1 | f#5:2 d5:1 | e5:1 g5 b5 | f#5:3 | g5:1 f#5 g5 | a5:1 f#5 d5 | e5:2 g5:1 | e5:3 |
		b5:2 a5:1 | a5:1 f#5 d5 | g5:1 f#5 e5 | d5:1 b4 f#5 | e5:1 c5 g5 | d5:1 g5 b5 | a5:3 | a5:2 r:1"""
	s.play(0, "D5 . C D", lute)
	s.play(4, a, lute, bass("selo", 38, loud=54)); s.tune("suling", 4, ta, 78)
	s.play(20, b, lute, dul, bass("selo", 38, loud=60)); s.tune("biola_desa", 20, tb, 78)
	s.play(36, a, lute, dul, bass("selo", 38, loud=62), pad("dawai", 57, 44)); s.tune("suling", 36, ta, 86); s.tune("rekorder", 36, ta, 64, up=-12)
	s.play(52, b, lute, dul, bass("selo", 38, loud=66), pad("dawai", 57, 52)); s.tune("biola_desa", 52, tb, 84); s.tune("suling", 52, tb, 66)
	s.drum(20, 48, "o.t | o.x | o.t | otx", 46)
	s.slow(66, 110); s.play(68, "D5", pluck("kecapi", 50, ((0, 1, 2, 3),), 1, 66, 5), bass("selo", 38, loud=56))
	return grow(s, 52, {
		"C": ("Em Bm C G Em Bm C A5", "g5:1 e5 b4 | d5:2 f#5:1 | e5:1 g5 c6 | b5:3 | b5:1 g5 e5 | f#5:2 d5:1 | c5:1 e5 g5 | a5:3"),
		"D": ("G C D . G C A5 D", "d5:2 b4:1 | c5:1 e5 g5 | f#5:1.5 g5:.5 a5:1 | d5:3 | b5:2 g5:1 | e5:1 g5 c6 | a5:2 e5:1 | d5:3"),
	}, {
		"harpa": lambda: (pluck("harpa", 50, (0, 2, 3, 4, 3, 2), .5, 56, 3), bass("selo", 38, loud=54),),
		"cerah": lambda: (lute, dul, bass("selo", 38, loud=62), pad("dawai", 57, 46),),
	}, {"ringan": ("o.t | o.x | o.t | otx", 44, "genderang")}, ["C klarinet bed=harpa loud=74", "D dulcimer+ bed=harpa loud=74", "C rekorder bed=cerah alto=klarinet loud=76", "D suling,biola_desa- bed=cerah div drum=ringan loud=76", "C biola bed=cerah drum=ringan loud=78"])


def malam():
	"""Api Unggun: malam di alam terbuka, aeolia A, kecapi jarang-jarang."""
	s = Song(66, 4, hall=(3.0, 3600, .28), loud=-23)
	lute = pluck("kecapi", 45, (0, 2, 3, None, 4, 3, 2, None), .5, 58, 4)
	a, b = "Am G F Em Am C G Am", "F C G Am F C Em Am"
	ta = "e5:2 c5:1 d5 | b4:3 a4:.5 g4 | a4:2 c5:1 f5 | e5:4 | a5:2 g5:1 e5 | g5:1.5 f5:.5 e5:2 | d5:1 b4 g4 b4 | a4:3 r:1"
	tb = "c5:2 a4:1 f4 | g4:3 c5:1 | b4:1.5 c5:.5 d5:1 g4 | a4:4 | f5:2 e5:1 c5 | e5:3 d5:1 | b4:1 g4 e4 g4 | ~a4:3 r:1"
	s.play(0, "Am . F Em", lute)
	s.play(4, a, lute); s.tune("rekorder", 4, ta, 66, up=-12)
	s.play(12, b, lute, pad("dawai_pelan", 52, 42), bass("selo", 33, loud=48)); s.tune("rekorder", 12, tb, 70)
	s.play(20, a, lute, pad("dawai_pelan", 52, 46), pad("gumam", 57, 34), bass("selo", 33, loud=52)); s.tune("suling", 20, ta, 68)
	s.slow(27, 58); s.play(28, "A5", pluck("kecapi", 45, ((0, 1, 2, 3),), 1, 54, 5), pad("dawai_pelan", 52, 36))
	return grow(s, 20, {
		"C": ("Dm Am Dm Em F C G Am", "a4:1 d5 f5:2 | e5:3 c5:1 | d5:1 f5 a5 f5 | g5:4 | a5:1.5 g5:.5 f5:2 | e5:1 c5 g4:2 | b4:1 d5 g5 d5 | e5:4"),
	}, {
		"harpa": lambda: (pluck("harpa", 45, (0, 2, 4, None, 3, 2, 1, None), .5, 52, 4),),
		"selimut": lambda: (lute, pad("dawai_pelan", 52, 42), bass("selo", 33, loud=48),),
	}, {}, ["C klarinet- bed=harpa loud=66", "C selo- bed=selimut alto=klarinet- loud=70"])


def gua_1():
	"""Lorong Biru: gua atas, doria D. Dulcimer menetes di atas dengungan kuin, syalmai jauh."""
	s = Song(84, 4, hall=CAVE)
	drip = pluck("dulcimer", 50, (0, 1, 3, 2, 4, 2, 3, 1), .5, 58, 3)
	a, b = "D5 . C5 D5 D5 . Am D5", "F C Dm Am F G Am Am"
	ta = "d5:3 e5:1 | f5:1 e5 d5 a4 | c5:3 g4:1 | a4:4 | d5:2 f5 | g5:1 f5 e5 d5 | e5:1.5 d5:.5 c5:2 | d5:3 r:1"
	tb = "a5:3 f5:1 | g5:2 e5 | f5:1 e5 d5 f5 | e5:4 | c5:2 f5 | b4:1 d5 g5 f5 | e5:4 | e5:2 r:2"
	drone = pad("dawai_pelan", 38, 52, 3)
	s.play(0, "D5 . C5 D5", drip, drone)
	s.play(4, a, drip, drone); s.tune("klarinet", 4, ta, 74, up=-12)
	s.play(12, b, drip, pad("gumam", 53, 48), bass("selo", 36, loud=62)); s.tune("syalmai", 12, tb, 62)
	s.play(20, a, drip, drone, pad("gumam", 50, 44)); s.tune("rekorder", 20, ta, 74); s.tune("klarinet", 20, ta, 58, up=-12)
	s.play(28, "D5 . C5 D5", drip, drone)
	s.drum(4, 24, "o.....t. | o....... | o.....t. | o..t....", 48); s.drum(4, 28, "....T... | ........", 26)
	return grow(s, 20, {
		"C": ("C G Dm Am C G Am D5", "g4:2 c5:1 e5 | d5:3 b4:1 | f5:1 e5 d5 a4 | c5:4 | e5:1 g5 c5:2 | b4:1 d5 g4:2 | c5:1 b4 a4 e4 | d5:4"),
		"B": (b, tb),
	}, {
		"tetes": lambda: (drip, bass("selo", 36, loud=54),),
		"kaca": lambda: (pluck("kaca", 62, (0, None, 2, None, 3, None, 1, None), .5, 44, 4), pad("gumam", 50, 46), bass("selo", 36, loud=56),),
	}, {}, ["C selo- bed=tetes loud=74", "C rekorder bed=kaca alto=klarinet- loud=70", "B klarinet- bed=kaca loud=72"])


def gua_2():
	"""Bara di Bawah Batu: gua dalam, frigia E, detak gendang pelan dan gumam rendah."""
	s = Song(72, 4, hall=DEEP)
	low = pluck("harpa", 40, (0, 1, 2, None, 1, None, 3, None), .5, 60, 4)
	a, b = "E5 . F E5 E5 . Dm E5", "Am F Dm E5 C F Dm E5"
	ta = "e4:3 f4:1 | g4:1 f4 e4 b3 | c4:3 a3:1 | b3:4 | e4:2 g4 | b4:1 a4 g4 e4 | f4:2 d4 | e4:3 r:1"
	tb = "c5:3 b4:1 | a4:2 c5 | d5:1 c5 a4 f4 | e4:4 | g4:2 c5 | a4:1 c5 f4 a4 | f4:1.5 e4:.5 d4:2 | e4:4"
	drone = pad("gumam", 40, 58, 2)
	s.play(0, "E5 .", drone, bass("bas", 28, loud=70))
	s.play(2, a, low, drone, bass("bas", 28, loud=70)); s.tune("fagot", 2, ta, 78)
	s.play(10, b, low, pad("dawai_pelan", 45, 54), bass("bas", 28, loud=74)); s.tune("selo", 10, tb, 80)
	s.play(18, a, low, drone, pad("getar", 52, 40, 2), bass("bas", 28, loud=76)); s.tune("fagot", 18, ta, 82); s.tune("klarinet", 18, ta, 60, up=12)
	s.play(26, "E5 .", drone, bass("bas", 28, loud=70))
	s.drum(0, 28, "k..k.... | k..k..o.", 62)
	return grow(s, 18, {
		"C": ("Am G F E5 Am G F E5", "a4:2 e4:1 a4 | g4:1 b4 d5:2 | c5:1 a4 f4 a4 | b4:4 | e5:1 d5 c5 a4 | b4:2 g4 | a4:1 g4 f4 c4 | e4:4"),
		"B": (b, tb),
	}, {
		"siter": lambda: (pluck("siter", 45, (0, None, 2, 1, None, 3, 2, None), .5, 54, 4), bass("bas", 28, loud=68),),
		"gelap": lambda: (low, pad("gumam", 45, 52), pad("getar", 57, 36, 2), bass("bas", 28, loud=74),),
	}, {}, ["C klarinet bed=siter loud=72", "C trombon- bed=gelap loud=62", "B biola bed=gelap alto=selo- loud=70"])


def aman():
	"""Padang Kristal: lantai tanpa monster, lidia F, harpa dan suara manusia lembut."""
	s = Song(72, 3, hall=(4.0, 5000, .34), loud=-23)
	harp = pluck("harpa", 53, (0, 2, 4, 5, 4, 2), .5, 58, 4)
	a, b = "F G F C Dm G C C F G Am Em F G C C", "Am Em F C Dm Am G G"
	ta = """a5:2 c6:1 | b5:3 | a5:1 g5 f5 | g5:3 | f5:1 a5 d6 | b5:2 g5:1 | ~e5:3 | e5:2 r:1 |
		a5:2 c6:1 | d6:3 | c6:1 b5 a5 | g5:3 | a5:1 f5 c5 | d5:1 g5 b5 | c6:3 | c6:2 r:1"""
	tb = "e5:2 a5:1 | b5:3 | a5:1 f5 a5 | g5:3 | f5:2 d5:1 | e5:1 a5 c6 | b5:3 | d5:3"
	s.play(0, "F G F C", harp)
	s.play(4, a, harp, pad("gumam", 57, 40)); s.tune("suling", 4, ta, 68)
	s.play(20, b, harp, pad("dawai_pelan", 53, 46), pad("gumam", 57, 42), bass("selo", 36, loud=50)); s.tune("rekorder", 20, tb, 66)
	s.play(28, a, harp, pad("dawai_pelan", 53, 48), pad("gumam", 57, 46), pluck("kaca", 77, (0, None, None, 2, None, None), .5, 36), bass("selo", 36, loud=52)); s.tune("suling", 28, ta, 74)
	s.slow(42, 62); s.play(44, "C", pluck("harpa", 48, (0, 1, 2, 3, 4, 5), .5, 56, 6), pad("gumam", 57, 36))
	return grow(s, 28, {
		"C": ("Dm Em F G Am G F C", "d5:1 f5 a5 | g5:2 b4:1 | c5:1 f5 a5 | b5:3 | c6:1 a5 e5 | d5:2 g5:1 | a5:1 f5 c5 | e5:3"),
		"B": (b, tb),
	}, {
		"kaca": lambda: (pluck("kaca", 65, (0, 2, 1, 3, 2, 1), .5, 44, 4), pad("gumam", 57, 40),),
		"harpa": lambda: (harp, pad("dawai_pelan", 53, 46), bass("selo", 36, loud=50),),
	}, {}, ["C harpa+ bed=kaca loud=68", "C biola bed=harpa alto=klarinet loud=64", "B suling bed=kaca div loud=64"])


def dalam_1():
	"""Turun Lagi: barisan masuk makin dalam, aeolia A, enam per delapan pelan dengan siter."""
	s = Song(192, 6, hall=CAVE)
	zither = pluck("siter", 45, (0, 2, 3, 4, 3, 2), 1, 60, 3)
	a, b = "Am . F G Am C Em Am", "F G Am . Dm Am Em E5"
	ta = "a4:3 e5:3 | c5:2 b4:1 a4:3 | f5:3 e5:2 c5:1 | d5:3 b4:3 | a4:2 b4:1 c5:2 e5:1 | g5:3 e5:3 | b4:2 d5:1 g4:2 b4:1 | a4:6"
	tb = "c5:3 a4:2 c5:1 | d5:3 b4:2 d5:1 | e5:4 c5:2 | e5:3 a5:3 | f5:3 d5:2 f5:1 | e5:3 c5:2 a4:1 | b4:3 g4:3 | b4:6"
	step = bass("bas", 33, ((0, 3), (3, 3)), 70, (1,))
	s.play(0, "A5 . F G", zither, step)
	s.play(4, a, zither, step); s.tune("syalmai", 4, ta, 66)
	s.play(12, a, zither, step, pad("dawai", 52, 50)); s.tune("syalmai", 12, ta, 72); s.tune("selo", 12, ta, 70, up=-12)
	s.play(20, b, zither, step, pad("paduan", 52, 50)); s.tune("biola", 20, tb, 76)
	s.play(28, b, zither, step, pad("paduan", 52, 56), pad("dawai", 52, 50)); s.tune("biola", 28, tb, 82); s.tune("terompet", 28, tb, 60, up=-12)
	s.play(36, a, zither, step, pad("dawai", 52, 54)); s.tune("rekorder", 36, ta, 78); s.tune("selo", 36, ta, 70, up=-12)
	s.play(44, "A5 .", zither, step)
	s.drum(0, 12, "o..o..", 52); s.drum(12, 32, "o..o.t | o..ott", 60); s.drum(44, 2, "o..o..", 52)
	return grow(s, 36, {
		"A": (a, ta),
		"C": ("C G Dm Am C G F E5", "g5:3 e5:2 c5:1 | d5:3 b4:3 | f5:2 e5:1 d5:2 a4:1 | c5:6 | e5:2 g5:1 c6:3 | b5:2 a5:1 g5:2 d5:1 | c5:2 a4:1 f5:3 | e5:6"),
		"D": ("Am Dm Am Dm F G Em E5", "e4:6 | f4:3 a4:3 | c5:2 b4:1 a4:3 | d5:6 | c5:3 f5:3 | d5:2 b4:1 g4:3 | e5:2 d5:1 b4:2 g4:1 | e4:6"),
	}, {
		"sunyi": lambda: (pluck("harpa", 45, (0, 2, 3, 4, 3, 2), 1, 56, 3), pad("gumam", 52, 46),),
		"barisan": lambda: (zither, step, pad("dawai", 52, 52), pad("paduan", 52, 46),),
	}, {"baris": ("o..o.t | o..ott", 58, "genderang")}, ["D fagot bed=sunyi loud=74", "C rekorder bed=sunyi loud=74", "D trombon bed=barisan drum=baris alto=fagot- loud=66", "C biola,terompet- bed=barisan drum=baris loud=80", "A syalmai bed=barisan drum=baris key=3 div loud=72"])


def dalam_2():
	"""Angin di Lorong Beku: tempat yang sepi dan dingin, doria E, lima ketuk supaya langkahnya terasa pincang."""
	s = Song(88, 5, hall=DEEP)
	ice = pluck("kaca", 64, (0, None, 2, None, 3, None, 1, None, 4, None), .5, 48, 4)
	low = pluck("harpa", 40, (0, None, 1, 2, None, 3, None, 2, 1, None), .5, 58, 4)
	a, b = "Em . D Em G D Bm Em", "C G Am Em C D E5 ."
	ta = "e5:3 b4:2 | g5:2 f#5:1 e5:2 | d5:3 a4:2 | b4:5 | g5:3 d5:2 | f#5:2 e5:1 d5:2 | b4:2 d5:1 f#5:2 | e5:5"
	tb = "g5:3 e5:2 | d5:2 b4:1 g4:2 | a4:2 c5:1 e5:2 | b4:5 | e5:3 g5:2 | a5:2 f#5:1 d5:2 | e5:5 | e5:3 r:2"
	s.play(0, "Em .", ice, low)
	s.play(2, a, ice, low, pad("getar", 52, 40, 2)); s.tune("biola", 2, ta, 68)
	s.play(10, b, low, pad("gumam", 52, 52), bass("bas", 28, loud=68)); s.tune("rekorder", 10, tb, 72)
	s.play(18, a, ice, low, pad("getar", 52, 46), pad("gumam", 52, 46), bass("bas", 28, loud=70)); s.tune("biola", 18, ta, 78); s.tune("selo", 18, ta, 66, up=-12)
	s.play(26, "Em .", ice, low, bass("bas", 28, loud=60))
	s.drum(10, 16, "k...o.k... | k...o...o.", 52)
	return grow(s, 18, {
		"C": ("Bm A Em . G A Bm .", "d5:3 f#5:2 | e5:2 c#5:1 a4:2 | b4:2 e5:1 g5:2 | b5:5 | g5:3 d5:2 | c#5:2 e5:1 a5:2 | f#5:5 | b4:3 r:2"),
		"B": (b, tb),
	}, {
		"es": lambda: (ice, pad("gumam", 54, 44),),
		"badan": lambda: (low, pad("dawai_pelan", 54, 50), bass("bas", 28, loud=66),),
	}, {}, ["C suling bed=es loud=70", "C selo- bed=badan alto=klarinet- loud=76", "B biola bed=badan key=-2 loud=72"])


def dalam_3():
	"""Yang Tidak Disebut: lantai terdalam, frigia D, lonceng dan nyanyian rendah. Judulnya sengaja tidak menjelaskan."""
	s = Song(60, 4, hall=(5.5, 1900, .46))
	a, b = "D5 . Eb D5 Gm . Eb D5", "Bb Eb Gm D5 Cm Eb D5 D5"
	chant = "d4:2 eb4:1 d4 | f4:1 eb4 d4:2 | eb4:2 g4:1 f4 | d4:4 | g4:2 bb4:1 a4 | g4:1 f4 d4:2 | eb4:1 f4 eb4 c4 | d4:4"
	answer = "f4:2 d4:1 bb3 | eb4:2 g4 | g4:1 f4 d4 bb3 | a3:4 | c4:2 eb4:1 g4 | g4:1 f4 eb4 g4 | d4:4 | d4:3 r:1"
	drone = pad("orgel", 38, 40, 2)
	s.play(0, "D5 .", drone, bass("bas", 26, loud=74))
	for at in (0, 2, 6, 10, 14, 18, 22, 26):
		s.note("lonceng", at * 4, 4, 50, 66)
	s.play(2, a, drone, bass("bas", 26, loud=76)); s.tune("fagot", 2, chant, 72); s.play(2, a, pad("gumam", 45, 46, 2))
	s.play(10, b, pad("paduan", 50, 58), bass("bas", 26, loud=78)); s.tune("selo", 10, answer, 82)
	s.play(18, a, drone, pad("paduan", 50, 60), pad("getar", 57, 44, 2), bass("bas", 26, loud=82)); s.tune("trombon", 18, chant, 58); s.tune("fagot", 18, chant, 74)
	s.play(26, "D5 .", drone, bass("bas", 26, loud=74))
	s.drum(2, 24, "o....... | ......o.", 66, "taiko"); s.drum(18, 8, "o..o.... | o..o..oo", 58, "taiko")
	return grow(s, 18, {
		"C": ("Gm D5 Cm Gm Eb Bb Cm D5", "bb4:2 a4:1 g4 | a4:3 d4:1 | eb4:1 g4 c5:2 | bb4:4 | g4:2 bb4:1 eb5 | d5:3 bb4:1 | c5:1 bb4 g4 eb4 | d4:4"),
	}, {
		"sunyi": lambda: (pluck("harpa", 38, (0, None, 1, None, 2, None, None, None), .5, 52, 5), bass("bas", 26, loud=72),),
		"suara": lambda: (pad("paduan", 50, 56), pad("orgel", 38, 36, 2), bass("bas", 26, loud=78),),
	}, {}, ["C klarinet- bed=sunyi loud=72", "C selo- bed=suara loud=80"])


def bos_1():
	"""Palu dan Perisai: pertarungan, doria D, cepat dan tegap."""
	s = Song(148, 4, loop=True, hall=(2.0, 4200, .2), loud=-18)
	run = pluck("selo", 38, (0, 0, 1, 0, 2, 0, 1, 0), .5, 84, .9)
	hit = bass("bas", 26, ((0, 1.5), (1.5, 1.5), (3, 1)), 88)
	a, b = "Dm . C Dm F C Am Dm", "Bb C Dm . Bb C Am Am"
	ta = "d4:1.5 e4:.5 f4:1 a4 | g4:1 f4 e4 d4 | c4:1.5 d4:.5 e4:1 g4 | f4:2 d4 | f4:1.5 g4:.5 a4:1 c5 | g4:1 e4 c4 e4 | a4:1.5 g4:.5 e4:1 c4 | d4:4"
	tb = "f5:3 d5:1 | e5:2 c5:1 e5 | f5:1 e5 d5 a4 | d5:4 | bb5:2 a5:1 f5 | g5:2 e5:1 c5 | e5:1 d5 c5 b4 | a4:4"
	s.play(0, "D5 . C D5", run, hit)
	s.play(4, a, run, hit); s.tune("terompet", 4, ta, 88)
	s.play(12, a, run, hit, pad("dawai", 57, 66)); s.tune("terompet", 12, ta, 92); s.tune("syalmai", 12, ta, 74, up=12)
	s.play(20, b, run, hit, pad("paduan", 57, 76)); s.tune("biola", 20, tb, 90); s.tune("trombon", 20, "bb3:4 | c4:4 | d4:4 | d4:2 f4 | f4:4 | g4:2 e4 | e4:4 | c4:4", 76)
	s.play(28, "Dm . . . Gm . Am .", run, bass("bas", 26, loud=80), pad("getar", 57, 62)); s.tune("gaita", 28, "a4:1 d5 a4 f4 | a4:1 g4 f4 e4 | d4:1 f4 a4 d5 | a4:4 | bb4:1 d5 bb4 g4 | bb4:1 a4 g4 f4 | e4:1 a4 c5 a4 | e4:4", 80)
	s.play(36, b, run, hit, pad("paduan", 57, 84), pad("dawai", 57, 72)); s.tune("biola", 36, tb, 96); s.tune("terompet", 36, tb, 84, up=-12)
	s.drum(0, 4, "o..o..o.", 78, "taiko"); s.drum(4, 24, "O..oo.o. | O..oo.oo", 84, "taiko"); s.drum(28, 8, "O....... | ....o.oo", 76, "taiko"); s.drum(36, 8, "O.ooo.o. | O.oooooo", 90, "taiko")
	s.drum(12, 16, "x.t.x.tt", 60); s.drum(28, 8, "x.t.x.t.", 50); s.drum(36, 8, "xxt.xxtt", 66)
	for at in (4, 12, 20, 36):
		s.drum(at, 1, "c.......", 66)
	return grow(s, 28, {
		"B": (b, tb),
		"C": ("Gm . F C Gm . Am Dm", "d5:1 bb4 g4 bb4 | d5:2 g5:1 f5 | c5:1 a4 f4 a4 | e5:4 | g5:1.5 f5:.5 d5:1 bb4 | g4:1 bb4 d5:2 | e5:1 c5 a4 c5 | d5:4"),
		"D": ("F C Gm Dm Bb F C Am", "a5:3 f5:1 | g5:3 e5:1 | d5:1 g5 bb5 g5 | a5:4 | bb5:1 a5 f5 d5 | c5:2 a5 | g5:1 e5 c5 e5 | a4:4"),
	}, {
		"lari": lambda: (run, hit, pad("getar", 57, 60),),
		"suara": lambda: (run, hit, pad("paduan", 57, 78), pad("dawai", 57, 66),),
	}, {"maju": ("O..oo.o. | O..oo.oo", 82, "taiko"), "gila": ("O.ooo.o. | O.oooooo", 88, "taiko")}, ["C terompet bed=lari drum=maju loud=86", "D biola bed=suara drum=maju c loud=90", "C syalmai,trombon- bed=lari drum=gila loud=80", "D biola,terompet- bed=suara drum=gila c loud=92", "B gaita bed=suara drum=maju key=3 loud=82"])


def bos_2():
	"""Tujuh Luka: bos yang lebih dalam, frigia E, tujuh ketuk (dua dua tiga)."""
	s = Song(330, 7, loop=True, hall=(2.4, 3800, .22), loud=-18)
	run = pluck("selo", 40, (0, 1, 0, 1, 0, 2, 1), 1, 86, .9)
	hit = bass("bas", 28, ((0, 2), (2, 2), (4, 3)), 88)
	a, b = "E5 . F E5 G F Dm E5", "Am . F G C Dm F E5"
	ta = "e4:2 f4 g4:3 | f4:2 e4 b3:3 | c4:2 f4 a4:3 | b4:2 a4 e4:3 | g4:2 b4 d5:3 | c5:2 a4 f4:3 | a4:2 f4 d4:3 | e4:7"
	tb = "a5:4 e5:3 | c5:2 d5 e5:3 | f5:4 a5:3 | g5:2 f5 d5:3 | e5:4 g5:3 | f5:2 e5 d5:3 | c5:2 a4 f4:3 | e4:7"
	s.play(0, "E5 . F E5", run, hit)
	s.play(4, a, run, hit); s.tune("syalmai", 4, ta, 84)
	s.play(12, a, run, hit, pad("dawai", 52, 68)); s.tune("syalmai", 12, ta, 86); s.tune("trombon", 12, ta, 80)
	s.play(20, b, run, hit, pad("paduan", 57, 80)); s.tune("biola", 20, tb, 92); s.tune("terompet", 20, tb, 78, up=-12)
	s.play(28, "E5 . . . F . E5 .", hit, pad("getar", 52, 66), pad("orgel", 40, 50, 2)); s.tune("fagot", 28, "e3:7 | b3:4 a3:3 | e3:4 f3:3 | e3:7 | f3:4 a3:3 | c4:4 a3:3 | b3:7 | e3:7", 88)
	s.play(36, a, run, hit, pad("dawai", 52, 72), pad("paduan", 57, 72)); s.tune("terompet", 36, ta, 92); s.tune("syalmai", 36, ta, 80, up=12)
	s.play(44, b, run, hit, pad("paduan", 57, 88), pad("dawai", 52, 74)); s.tune("biola", 44, tb, 98); s.tune("terompet", 44, tb, 86, up=-12)
	s.drum(0, 28, "O.o.O.o", 84, "taiko"); s.drum(28, 8, "O...... | O...o.o", 78, "taiko"); s.drum(36, 16, "O.o.Ooo | OoO.Ooo", 92, "taiko")
	s.drum(12, 16, "x.x.xtt", 60); s.drum(36, 16, "x.xtxtt", 68)
	for at in (4, 12, 20, 36, 44):
		s.drum(at, 1, "c......", 66)
	return grow(s, 28, {
		"A": (a, ta),
		"C": ("Dm . Am . Dm F E5 .", "d5:4 f5:3 | a5:2 f5 d5:3 | e5:4 c5:3 | a4:7 | d5:2 f5 a5:3 | c6:4 a5:3 | b5:7 | e5:7"),
		"D": ("C G Am Em F C Dm E5", "g5:2 e5 c5:3 | d5:2 b4 g4:3 | c5:2 e5 a5:3 | g5:4 e5:3 | f5:2 a5 c6:3 | g5:4 e5:3 | f5:2 d5 a4:3 | b4:7"),
	}, {
		"siter": lambda: (pluck("siter", 40, (0, 2, 1, 2, 3, 2, 1), 1, 76, 2), hit,),
		"suara": lambda: (run, hit, pad("paduan", 57, 82), pad("dawai", 52, 68),),
	}, {"tujuh": ("O.o.O.o", 82, "taiko"), "gila": ("O.o.Ooo | OoO.Ooo", 88, "taiko")}, ["C syalmai bed=siter drum=tujuh loud=80", "D biola bed=suara drum=tujuh c loud=88", "C terompet,trombon- bed=suara drum=gila c loud=86", "D rekorder+ bed=siter drum=tujuh div loud=80", "A trombon bed=siter drum=tujuh key=3 loud=84", "D biola,terompet- bed=suara drum=gila c loud=92"])


def bos_3():
	"""Lagu Terakhir: C minor dengan orgel dan paduan suara penuh, tiga ketuk cepat, dengan jeda sunyi di tengah."""
	s = Song(174, 3, loop=True, hall=(3.0, 3600, .26), loud=-19.5)
	run = pluck("selo", 36, (0, 1, 2, 1, 2, 1), .5, 86, .9)
	hit = bass("bas", 24, ((0, 2), (2, 1)), 92)
	a, b = "Cm . Ab . Fm . G . Cm . Eb Bb Ab G Cm .", "Ab Bb Cm . Ab Bb Eb . Fm Cm Ab Eb Fm G Cm ."
	ta = """c5:2 d5:1 | eb5:2 g5:1 | ab5:3 | eb5:2 c5:1 | f5:2 eb5:1 | c5:2 ab4:1 | b4:2 d5:1 | g5:3 | c5:2 d5:1 | eb5:2 g5:1 | bb5:2 g5:1 | f5:2 d5:1 | c5:1 eb5 ab5 | g5:2 b4:1 | c5:3 | c5:3"""
	tb = """ab5:3 | bb5:2 f5:1 | g5:3 | eb5:2 g5:1 | ab5:2 c6:1 | bb5:2 ab5:1 | g5:3 | g5:2 bb5:1 | ab5:2 f5:1 | g5:2 eb5:1 | c5:2 ab5:1 | g5:3 | f5:1 ab5 c6 | b5:2 g5:1 | c6:3 | c6:3"""
	s.play(0, "C5 . . . Ab . G .", pad("orgel", 48, 70), bass("bas", 24, loud=84)); s.drum(0, 8, "O..... | O...oo", 86, "taiko")
	s.play(8, a, run, hit, pad("orgel", 48, 58)); s.tune("terompet", 8, ta, 88, up=-12)
	s.play(24, a, run, hit, pad("dawai", 55, 74), pad("paduan", 55, 74)); s.tune("terompet", 24, ta, 92, up=-12); s.tune("biola", 24, ta, 84)
	s.play(40, b, run, hit, pad("paduan", 60, 88), pad("orgel", 48, 66)); s.tune("biola", 40, tb, 94); s.tune("trombon", 40, tb, 80, up=-24)
	s.play(56, "Cm . Ab . Fm . G .", pluck("harpa", 48, (0, 2, 3, 4, 3, 2), .5, 74, 3), pad("gumam", 55, 56)); s.tune("rekorder", 56, "g5:3 | eb5:3 | c5:3 | ab4:2 c5:1 | f5:3 | c5:2 ab4:1 | b4:3 | d5:3", 78)
	s.play(64, "Cm . Ab . Fm . G .", run, pad("getar", 60, 72), bass("bas", 24, loud=84)); s.drum(64, 8, "o..o.. | o.oooo", 80, "taiko")
	s.play(72, b, run, hit, pad("paduan", 60, 96), pad("orgel", 48, 72), pad("dawai", 55, 78)); s.tune("biola", 72, tb, 100); s.tune("terompet", 72, tb, 92, up=-12); s.tune("trombon", 72, tb, 82, up=-24)
	s.drum(8, 48, "O..oo. | O.o.oo", 86, "taiko"); s.drum(24, 32, "x.tx.t", 60); s.drum(72, 16, "O.oOoo | Oooooo", 94, "taiko"); s.drum(72, 16, "xttxtt", 66)
	for at in (8, 24, 40, 72, 80):
		s.drum(at, 1, "c.....", 72)
	for at in (0, 8, 40, 72):
		s.note("lonceng", at * 3, 3, 48, 82)
	return grow(s, 56, {
		"C": ("Fm . Cm . Ab Bb G .", "ab4:1 c5 f5 | ab5:3 | g5:2 eb5:1 | c5:3 | eb5:1 ab5 c6 | bb5:2 f5:1 | g5:3 | b4:3"),
		"D": ("Eb Bb Cm Gm Ab Eb Fm G", "g5:2 bb5:1 | f5:2 d5:1 | eb5:1 g5 c6 | bb5:3 | ab5:1 eb5 c5 | g5:2 eb5:1 | f5:1 ab5 c6 | b5:3"),
	}, {
		"orgel": lambda: (run, hit, pad("orgel", 48, 64),),
		"semua": lambda: (run, hit, pad("paduan", 60, 88), pad("dawai", 55, 74),),
	}, {"maju": ("O..oo. | O.o.oo", 84, "taiko"), "gila": ("O.oOoo | Oooooo", 90, "taiko")}, ["C trombon- bed=orgel drum=maju c loud=84", "D biola bed=semua drum=maju c loud=90", "C terompet- bed=semua drum=gila alto=trombon- loud=90", "D paduan bed=orgel drum=gila loud=86", "C biola,terompet- bed=semua drum=gila key=2 c loud=94", "D biola,terompet- bed=semua drum=gila key=2 c loud=96"])


SONGS = {f.__name__: f for f in (menu, desa_1, desa_2, alam_1, alam_2, malam, gua_1, gua_2, aman, dalam_1, dalam_2, dalam_3, bos_1, bos_2, bos_3)}
