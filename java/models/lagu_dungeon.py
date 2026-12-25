"""Lagu latar untuk gua, tiap zona dungeon seratus lantai, dan bos. Karangan sendiri, sama seperti lagu.py. Cara membaca baris susunannya: musik.perform.
Nama berkas dan judul tidak boleh membocorkan penghuni lantai terakhir."""
from musik import bass, compose, pad, pluck

CAVE, DEEP = (3.6, 3000, .34), (4.8, 2200, .42)


def gua_3():
	"""Tetes: hampir kosong, frigia B, gelas dan lonceng di ruang yang besar."""
	drip = pluck("kaca", 59, (0, None, None, 2, None, 1, None, None), .5, 50, 5)
	bell = pluck("lonceng", 59, (None, None, 2, None), 1, 34, 5)
	low = bass("bas", 28, loud=62)
	return compose(62, 4, {
		"I": ("Em . C .", ""),
		"A": ("B5 . C B5 Am . Em B5", "f#5:4 | r:2 b4:1 c5 | e5:3 c5:1 | b4:4 | a4:2 c5:1 e5 | c5:4 | g5:1 f#5 e5 b4 | f#4:4"),
		"B": ("G Am C B5 Em C Am B5", "d5:2 b4:1 g4 | c5:3 b4:1 | g4:2 e5 | f#5:4 | b5:2 g5:1 e5 | g5:3 e5:1 | c5:1 b4 a4 c5 | b4:4"),
	}, {"tetes": lambda: (drip,), "ruang": lambda: (drip, bell, pad("gumam", 47, 44), low), "dasar": lambda: (pluck("harpa", 40, (0, None, 2, None, 1, None, 3, None), .5, 50, 5), pad("dawai_pelan", 47, 44), low)}, {
	}, ["I - bed=tetes", "A klarinet- bed=ruang loud=70", "B suling bed=dasar loud=64", "A selo- bed=ruang loud=74", "B rekorder- bed=tetes alto=klarinet- loud=68", "I - bed=ruang"], ("B5", "harpa", 47), hall=(5.0, 3000, .42), loud=-23)


def gua_4():
	"""Obor: berjalan hati-hati, doria G, tujuh ketuk (dua dua tiga)."""
	step = pluck("dulcimer", 43, (0, None, 2, None, 3, None, 2), 1, 58, 3)
	pick = pluck("pizzicato", 43, (0, 2, 1, 2, 0, 3, 2), 1, 60, .9)
	foot = bass("selo", 31, ((0, 2), (2, 2), (4, 3)), 60, (1,))
	return compose(208, 7, {
		"I": ("Gm . F Gm", ""),
		"A": ("Gm . F Gm C . F Gm", "g4:2 bb4 d5:3 | c5:2 bb4 g4:3 | a4:2 c5 f5:3 | d5:7 | e5:2 g5 e5:3 | c5:2 e5 g4:3 | f5:2 e5 c5:3 | g4:7"),
		"B": ("Bb F Gm Dm Bb C Dm Gm", "f5:4 d5:3 | c5:2 a4 f5:3 | d5:2 g5 bb5:3 | a5:4 f5:3 | bb5:2 a5 f5:3 | g5:2 e5 c5:3 | f5:2 d5 a4:3 | g4:7"),
		"C": ("Gm C Gm C Bb F C Dm", "d5:7 | e5:4 g5:3 | bb5:4 g5:3 | e5:7 | d5:2 f5 bb5:3 | a5:4 c5:3 | g5:2 e5 c5:3 | a4:7"),
	}, {"obor": lambda: (step,), "jalan": lambda: (pick, foot), "lorong": lambda: (step, foot, pad("gumam", 50, 48))}, {
		"tapak": ("o.t.r.. | o.t.o.r", 46, "genderang"),
	}, ["I - bed=obor", "A klarinet bed=obor loud=74", "A fagot- bed=jalan drum=tapak", "C suling bed=lorong loud=70", "B syalmai bed=jalan drum=tapak loud=66", "C selo- bed=obor", "A pizzicato+ bed=lorong drum=tapak loud=86", "B klarinet bed=lorong alto=fagot loud=72", "A rekorder bed=jalan drum=tapak div loud=74",
		"C biola bed=lorong drum=tapak loud=70", "B syalmai,klarinet- bed=jalan drum=tapak loud=70", "I - bed=obor"], ("Gm", "dulcimer", 43), hall=CAVE)


def aman_2():
	"""Air yang Tenang: istirahat di tengah turunan, B mol ionia, harpa dan paduan suara lembut."""
	harp = pluck("harpa", 46, (0, 2, 3, 4, 5, 4, 3, 2), .5, 54, 4)
	return compose(68, 4, {
		"A": ("Bb F Gm Eb Bb F Eb Bb", "d5:2 f5:1 bb5 | a5:1.5 g5:.5 f5:2 | d5:1 g5 bb5 a5 | g5:4 | f5:1.5 g5:.5 f5:1 d5 | c5:2 a4:1 c5 | eb5:1 g5 f5 eb5 | d5:4"),
		"B": ("Eb F Dm Gm Eb F Bb .", "g5:2 bb5:1 eb5 | f5:1 a5 c6:2 | a5:1.5 f5:.5 d5:2 | bb4:3 d5:1 | eb5:1 g5 bb5 g5 | a5:2 c6:1 a5 | bb5:4 | f5:3 r:1"),
		"C": ("Gm Dm Eb Bb Cm Gm F .", "bb5:2 g5:1 d5 | f5:3 d5:1 | eb5:1 f5 g5 bb5 | d5:4 | c5:1 eb5 g5 eb5 | d5:2 bb4 | c5:1 f5 a5 g5 | f5:4"),
	}, {"harpa": lambda: (harp,), "air": lambda: (harp, pad("gumam", 53, 42), bass("selo", 34, loud=46)), "terang": lambda: (harp, pad("dawai_pelan", 53, 46), pad("paduan", 58, 36), bass("selo", 34, loud=50))}, {
	}, ["A - bed=harpa", "A rekorder bed=harpa loud=64", "C klarinet bed=air loud=66", "B biola bed=terang loud=66", "A lonceng bed=air loud=50", "B suling bed=terang alto=klarinet loud=68"], ("Bb", "harpa", 46), hall=(4.2, 4800, .34), loud=-23)


def lumut():
	"""Hijau yang Mengintai: lima ketuk, doria D, dipetik dan mengendap-endap."""
	pick = pluck("pizzicato", 50, (0, 2, 3, 2, 1, None, 3, 2, 4, None), .5, 62, .9)
	drone = pad("dawai_pelan", 50, 42, 2)
	return compose(120, 5, {
		"I": ("Dm . G Dm", ""),
		"A": ("Dm G Dm C F G Am Dm", "d5:1 r:.5 f5 e5:1 d5 a4 | b4:1 r:.5 d5 g5:3 | f5:1 r:.5 e5 d5:1 a4 f4 | g4:2 c5:3 | a4:1 c5 f5 e5:.5 f5 c5:1 | d5:1 b4 g4:3 | e5:1 r:.5 d5 c5:1 b4 a4 | d5:5"),
		"B": ("F C Dm G F C G Am", "c6:3 a5:2 | g5:2 e5:1 c5:2 | f5:1 a5 d5:3 | b5:3 g5:2 | a5:2 f5:1 c5:2 | e5:1 g5 c6:3 | b5:2 a5:1 g5:2 | e5:5"),
		"C": ("Dm . G . Dm . C Am", "a4:5 | d5:3 f4:2 | b4:5 | g4:3 d5:2 | f5:5 | a5:3 f5:2 | c5:1 g4 e4 g4:2 | a4:5"),
	}, {"petik": lambda: (pick,), "jamur": lambda: (pick, bass("fagot", 38, ((0, 1), (3, 1)), 62, (1,))), "kabut": lambda: (pick, drone, pad("gumam", 57, 40), bass("selo", 38, loud=54))}, {
		"kaki": ("r..r..r.r. | r..r..o...", 38, "genderang"), "gendang": ("o..t..o.t. | o..t..o.tt", 52, "genderang"),
	}, ["I - bed=petik", "A klarinet- bed=petik drum=kaki", "A rekorder bed=jamur drum=kaki loud=74", "C selo- bed=kabut", "B suling bed=kabut drum=gendang loud=72", "A pizzicato+ bed=jamur drum=kaki loud=88", "C biola bed=kabut alto=klarinet loud=68", "B syalmai bed=jamur drum=gendang loud=66", "A rekorder,fagot- bed=kabut drum=gendang loud=76"], ("Dm", "pizzicato", 50), hall=CAVE)


def tanah():
	"""Beban Batu: langkah berat para penambang, C aeolia."""
	step = pluck("kecapi", 36, ((0, 1), None, 2, 1, (0, 2), None, 3, 2), .5, 66, 2)
	foot = bass("bas", 24, ((0, 1.5), (2, 1.5)), 80, (1,))
	return compose(94, 4, {
		"I": ("C5 . Ab Bb", ""),
		"A": ("Cm . Ab Bb Cm . Fm G5", "c4:1.5 c4:.5 eb4:1 g4 | g4:1.5 f4:.5 eb4:2 | c4:1 eb4 ab4 g4 | f4:3 d4:1 | eb4:1.5 f4:.5 g4:1 c5 | c5:1 g4 eb4:2 | ab4:1.5 g4:.5 f4:1 c4 | d4:2 g4"),
		"B": ("Ab Bb Cm Gm Ab Eb Fm G", "c5:3 ab4:1 | d5:2 bb4:1 f4 | eb5:1.5 d5:.5 c5:2 | bb4:4 | ab4:1 c5 eb5 c5 | g4:1 bb4 eb5:2 | c5:1 ab4 f4 ab4 | b4:4"),
		"C": ("Cm Fm Cm Fm Ab Bb Eb G", "g4:2 c5 | ab4:2 f4 | g4:1 eb4 c4 eb4 | f4:4 | eb5:2 c5 | d5:1 bb4 f4 bb4 | g4:1 bb4 eb5 g5 | d5:4"),
	}, {"palu": lambda: (step, foot), "gelap": lambda: (foot, pad("gumam", 48, 56)), "runtuh": lambda: (step, foot, pad("dawai", 48, 58), pad("paduan", 55, 48))}, {
		"palu": ("O...r.r. | O..or.r.", 58, "genderang"), "runtuh": ("O..oO.o. | O..oO.oo", 62, "taiko"),
	}, ["I - bed=palu drum=palu", "A fagot bed=palu drum=palu loud=84", "A trombon,fagot- bed=palu drum=palu loud=68", "C klarinet bed=gelap loud=74", "B selo bed=runtuh drum=runtuh loud=84", "A siter bed=palu drum=palu loud=84", "C terompet- bed=gelap drum=palu loud=70", "B biola,selo- bed=runtuh drum=runtuh loud=80", "A trombon,fagot bed=runtuh drum=runtuh loud=76"],
		("C5", "kecapi", 36), hall=CAVE)


def pasang():
	"""Air Naik: arus yang naik turun, A aeolia dan lidia F, enam ketuk."""
	flow = pluck("harpa", 41, (0, 2, 4, 5, 4, 2), 1, 58, 3.5)
	return compose(138, 6, {
		"A": ("Am F C G Am F Em .", "e5:4 c5:2 | a4:2 c5:1 f5:3 | e5:2 d5:1 c5:2 g4:1 | b4:3 d5:3 | c5:2 e5:1 a5:3 | a5:2 g5:1 f5:2 c5:1 | e5:4 b4:2 | g4:6"),
		"B": ("F G Am Em F C Dm E5", "f5:3 a5:3 | g5:2 b5:1 d6:3 | c6:2 b5:1 a5:3 | g5:2 e5:1 b4:3 | a4:2 c5:1 f5:2 a5:1 | g5:3 e5:3 | f5:2 e5:1 d5:2 a4:1 | b4:6"),
		"C": ("F . C . F . G .", "a5:6 | c6:4 a5:2 | g5:6 | e5:4 c5:2 | f5:6 | a5:4 c5:2 | b4:3 d5:3 | g5:6"),
	}, {"arus": lambda: (flow,), "dalam": lambda: (flow, pad("gumam", 52, 50), bass("bas", 29, loud=64)), "pasang": lambda: (flow, pad("dawai_pelan", 53, 54), pad("paduan", 57, 48), bass("bas", 29, loud=72))}, {
		"ombak": ("o..... | ...o.o", 54, "taiko"),
	}, ["A - bed=arus", "A klarinet bed=arus loud=72", "C suling bed=dalam loud=68", "A selo- bed=dalam drum=ombak loud=78", "B biola bed=pasang drum=ombak loud=76", "C lonceng bed=arus loud=48", "B klarinet,fagot- bed=dalam drum=ombak loud=74", "A suling bed=pasang drum=ombak alto=klarinet loud=74", "C biola bed=pasang loud=72"], ("Am", "harpa", 45), hall=(4.6, 3000, .4))


def racun():
	"""Kabut Kuning: frigia B yang goyah, tujuh ketuk, klarinet dan dawai dipetik."""
	pick = pluck("pizzicato", 47, (0, None, 2, 1, 3, None, 2), 1, 62, .9)
	zither = pluck("siter", 47, (2, 1, 0, 1, 2, 3, 1), 1, 48, 2)
	return compose(212, 7, {
		"I": ("B5 C B5 C", ""),
		"A": ("Bm C Bm . Em C F#dim B5", "b4:2 d5 f#5:3 | e5:2 c5 g4:3 | b4:2 c5 d5:3 | f#5:7 | g5:2 f#5 e5:3 | c5:2 e5 g5:3 | a5:2 f#5 c5:3 | b4:7"),
		"B": ("Em . C Am Em G C Bm", "e5:4 g5:3 | b5:2 a5 g5:3 | e5:4 c5:3 | a4:2 c5 e5:3 | g5:2 b5 e5:3 | d5:4 b4:3 | g4:2 c5 e5:3 | d5:4 b4:3"),
		"C": ("B5 C B5 C Am C F#dim Bm", "f#4:7 | g4:4 e4:3 | f#4:4 b4:3 | c5:7 | a4:2 c5 e5:3 | g5:4 e5:3 | f#5:2 c5 a4:3 | b4:7"),
	}, {"petik": lambda: (pick,), "kabut": lambda: (pick, pad("getar", 54, 44, 2), bass("bas", 28, loud=66)), "demam": lambda: (pick, zither, pad("gumam", 47, 50), bass("bas", 28, ((0, 4), (4, 3)), 70))}, {
		"detak": ("k.....k | k...k..", 60, "genderang"), "goyah": ("o.r.t.r | o.r.tt.", 48, "genderang"),
	}, ["I - bed=petik drum=detak", "A klarinet bed=petik drum=detak loud=76", "C fagot- bed=kabut", "A klarinet,pizzicato+ bed=demam drum=goyah loud=76", "B syalmai bed=kabut drum=detak loud=66", "C selo bed=demam drum=goyah loud=76", "I - bed=kabut drum=detak", "B biola bed=demam drum=goyah loud=74", "A siter bed=kabut drum=detak loud=84",
		"C klarinet,trombon- bed=demam drum=goyah loud=68", "A syalmai,fagot- bed=demam drum=goyah loud=70", "I - bed=petik drum=detak"], ("B5", "pizzicato", 47), hall=CAVE)


def badai():
	"""Langit di Bawah Tanah: gelisah dan cepat, aeolia E, tapi belum pertarungan."""
	run = pluck("selo", 40, (0, 1, 2, 1, 3, 2, 1, 2), .5, 68, .9)
	harp = pluck("harpa", 52, (4, 3, 2, 1, 4, 3, 2, 1), .5, 52, 2)
	return compose(132, 4, {
		"I": ("Em . C D", ""),
		"A": ("Em . C D Em . Am B5", "e5:1 b4 e5 g5 | g5:.5 a5 g5 e5 b4:2 | c5:1 e5 g5 c6 | a5:3 f#5:1 | g5:1.5 f#5:.5 e5:1 b5 | b5:.5 a5 g5 f#5 e5:2 | c5:1 a4 e5 c5 | b4:4"),
		"B": ("C G D Em C G Am Bm", "g5:3 e5:1 | d5:2 g5:1 b5 | a5:1.5 g5:.5 f#5:1 d5 | e5:4 | c6:2 b5:1 g5 | b5:2 d5 | c5:1 e5 a5 c6 | b5:4"),
		"C": ("Am Em Am Em C D Bm Em", "a4:2 e5 | g5:3 e5:1 | a5:2 c6 | b5:4 | g5:1 e5 c5 e5 | f#5:1 d5 a4 d5 | d5:1 f#5 b5 a5 | g5:4"),
	}, {"angin": lambda: (run,), "awan": lambda: (harp, pad("getar", 52, 48), bass("bas", 28, loud=70)), "guntur": lambda: (run, harp, pad("dawai", 52, 60), pad("paduan", 55, 50), bass("bas", 28, ((0, 1.5), (1.5, 2.5)), 76))}, {
		"jauh": ("O....... | ......oo", 60, "taiko"), "dekat": ("O..o..o. | O..o.ooo", 64, "taiko"),
	}, ["I - bed=angin drum=jauh", "A suling bed=angin drum=jauh loud=76", "C klarinet bed=awan drum=jauh loud=74", "A biola bed=angin drum=dekat", "B terompet bed=guntur drum=dekat c loud=74", "C selo bed=awan loud=80", "I - bed=angin drum=jauh", "B suling bed=awan drum=jauh alto=klarinet loud=74", "A dulcimer bed=angin drum=dekat div loud=84", "C biola,selo- bed=guntur drum=dekat loud=80", "B biola,terompet- bed=guntur drum=dekat c loud=82", "I - bed=awan drum=jauh"],
		("Em", "harpa", 40), hall=(3.4, 3600, .3))


def bara():
	"""Tungku Tua: panas dan berat, tangga nada hijaz di G, genderang besar dan trombon."""
	forge = pluck("siter", 43, (0, None, 1, 0, None, 2, 1, None), .5, 62, 2)
	foot = bass("bas", 31, ((0, 1.5), (1.5, 1.5), (3, 1)), 82)
	return compose(100, 4, {
		"I": ("G5 . Ab G5", ""),
		"A": ("G . Ab G Fm . Ab G", "g4:1.5 ab4:.5 b4:1 ab4 | g4:2 d4 | c5:1 b4:.5 ab4 c5:1 eb5 | d5:4 | c5:1.5 d5:.5 c5:1 ab4 | f4:2 ab4 | eb5:1 d5:.5 c5 b4:1 ab4 | g4:4"),
		"B": ("Cm . Ab G Cm Fm Ab G", "eb5:2 g5:1 c5 | eb5:1 d5 c5:2 | c5:1 eb5 ab5:2 | g5:3 d5:1 | eb5:1 g5 c6:2 | ab5:1.5 g5:.5 f5:2 | eb5:1 c5 ab4 c5 | b4:4"),
		"C": ("G5 Ab G5 Ab Cm Fm Ab G5", "d4:4 | eb4:2 c4 | d4:2 g4 | ab4:4 | g4:2 c5 | ab4:1 c5 f4:2 | eb5:2 c5 | d5:4"),
	}, {"tungku": lambda: (forge, foot), "arang": lambda: (foot, pad("gumam", 43, 56)), "api": lambda: (forge, foot, pad("dawai", 50, 60), pad("paduan", 55, 56))}, {
		"palu": ("O..oO.o. | O..oO.oo", 68, "taiko"), "denyut": ("O....... | O...o...", 66, "taiko"),
	}, ["I - bed=tungku drum=denyut", "A syalmai bed=tungku drum=denyut loud=70", "A trombon,fagot- bed=tungku drum=palu loud=72", "C klarinet bed=arang drum=denyut loud=76", "B biola bed=api drum=palu loud=78", "C trombon bed=arang loud=68", "A dulcimer bed=tungku drum=palu div loud=86", "B terompet bed=api drum=palu alto=trombon- loud=72", "A syalmai,trombon- bed=api drum=palu loud=74"], ("G5", "siter", 43), hall=(3.4, 2800, .32))


def gelap():
	"""Tanpa Lampu: hampir tidak ada apa-apa, frigia A, selo dan gumaman."""
	low = pluck("harpa", 33, (0, None, 2, None, None, None), .5, 54, 5)
	bell = pluck("lonceng", 57, (0, None, None), 1, 36, 6)
	return compose(58, 3, {
		"I": ("A5 . . . Bb . A5 .", ""),
		"A": ("A5 . Bb A5 Gm . Dm A5", "e5:3 | a4:3 | bb4:2 d5:1 | e5:3 | d5:1.5 c5:.5 bb4:1 | g4:3 | f4:1 a4 d5 | e4:3"),
		"B": ("F Gm Bb A5 Dm Bb Gm A5", "a4:2 c5:1 | bb4:2 g4:1 | f4:1 bb4 d5 | e5:3 | f5:2 d5:1 | d5:1.5 c5:.5 bb4:1 | bb4:1 g4 d4 | e4:3"),
	}, {"sunyi": lambda: (low, bass("bas", 26, loud=66)), "gumam": lambda: (pad("gumam", 45, 52, 2), bell, bass("bas", 26, loud=68)), "getar": lambda: (low, pad("getar", 57, 38, 2), pad("gumam", 45, 46, 2), bass("bas", 26, loud=70))}, {
		"jantung": ("k.k... | ......", 54, "genderang"),
	}, ["I - bed=sunyi", "A selo- bed=sunyi loud=78", "B klarinet- bed=gumam loud=70", "A suling- bed=getar drum=jantung loud=68", "I - bed=gumam drum=jantung", "B selo- bed=getar loud=80", "A fagot- bed=gumam drum=jantung loud=74"], ("A5", "harpa", 45), hall=(5.4, 2000, .46), loud=-24)


def bos_4():
	"""Tarian Pedang: secepat kaki bisa, aeolia E, enam per delapan."""
	run = pluck("selo", 40, (0, 1, 2, 1, 2, 1), 1, 82, .9)
	saw = pluck("dulcimer", 52, (0, 2, 3, 0, 2, 4), 1, 58, 1.5)
	hit = bass("bas", 28, ((0, 3), (3, 3)), 88, (1,))
	return compose(372, 6, {
		"I": ("E5 . D5 E5", ""),
		"A": ("Em . D Em C D Bm Em", "e5:2 b4:1 e5 f#5 g5 | g5:2 e5:1 b4:3 | a4:1 d5 f#5 a5:2 f#5:1 | g5:3 e5:3 | g5:2 e5:1 c5 e5 g5 | f#5:2 d5:1 a4:3 | b4:1 d5 f#5 b5:2 f#5:1 | e5:6"),
		"B": ("G D Em Bm C G Am Bm", "b5:3 d6:3 | a5:3 f#5:2 d5:1 | g5:3 b5:3 | f#5:6 | e5:3 g5:2 c6:1 | b5:3 g5:3 | c6:2 b5:1 a5:2 e5:1 | f#5:6"),
		"C": ("Em Am Em Am C D Em .", "b4:6 | c5:3 e5:3 | g5:3 e5:3 | a5:6 | g5:2 a5:1 g5 e5 c5 | a5:2 b5:1 a5 f#5 d5 | b5:6 | g5:3 e5:3"),
		"D": ("Em F Em F Am G F B5", "e4:3 b3:3 | c4:3 f4:3 | g4:2 f#4:1 e4:3 | f4:6 | a4:3 c5:3 | b4:3 g4:3 | a4:2 g4:1 f4:3 | b3:6"),
	}, {"lari": lambda: (run, hit), "pedang": lambda: (run, saw, hit), "suara": lambda: (run, hit, pad("paduan", 55, 78), pad("dawai", 55, 66)), "intai": lambda: (saw, bass("bas", 28, loud=78), pad("getar", 52, 58))}, {
		"maju": ("O..o.o | O..ooo", 82, "taiko"), "intai": ("O..... | ...o.o", 74, "taiko"), "gila": ("O.oO.o | OooOoo", 88, "taiko"),
	}, ["I - bed=lari drum=maju c", "A biola_desa bed=lari drum=maju loud=84", "A biola_desa,rekorder bed=pedang drum=maju loud=86", "D trombon bed=lari drum=maju c loud=84", "B biola bed=suara drum=maju c loud=90", "C syalmai bed=pedang drum=maju loud=76", "A rekorder+ bed=pedang drum=gila loud=84", "B biola,terompet- bed=suara drum=gila c loud=92",
		"D fagot,trombon- bed=intai drum=intai loud=84", "C selo bed=intai drum=intai loud=86", "A syalmai bed=lari drum=maju key=3 c loud=80", "B terompet- bed=suara drum=maju key=3 loud=88", "D trombon,terompet bed=pedang drum=gila c loud=82", "C biola bed=suara drum=gila loud=90", "A biola_desa,syalmai bed=pedang drum=gila c loud=88", "B biola,terompet- bed=suara drum=gila c loud=96", "C biola,trombon- bed=suara drum=gila loud=92"], hall=(2.0, 4200, .2), loud=-18)


def bos_5():
	"""Rantai Putus: lima ketuk (tiga dua), frigia G, berat dan pincang."""
	run = pluck("selo", 43, (0, 1, 2, 1, 0, 1, 0, 2, 1, 2), .5, 82, .9)
	hit = bass("bas", 31, ((0, 1.5), (1.5, 1.5), (3, 2)), 88)
	return compose(178, 5, {
		"I": ("G5 . Ab G5", ""),
		"A": ("Gm . Ab Gm Fm . Ab Gm", "g4:1.5 ab4:.5 bb4:1 d5:2 | d5:1 c5 bb4 g4:2 | ab4:1.5 c5:.5 eb5:1 c5:2 | d5:5 | c5:1.5 bb4:.5 ab4:1 f4:2 | ab4:1 c5 f5 c5:2 | eb5:1 c5 ab4 c5:2 | g4:5"),
		"B": ("Eb Fm Gm . Ab Eb Fm Gm", "g5:3 bb5:2 | ab5:2 g5:1 f5:2 | g5:3 d5:2 | bb4:5 | c5:2 eb5:1 ab5:2 | g5:3 eb5:2 | f5:1 ab5 c6 ab5:2 | g5:5"),
		"C": ("Cm . Gm . Ab . Fm Gm", "eb5:5 | c5:3 g4:2 | d5:5 | bb4:3 g4:2 | c5:3 eb5:2 | ab5:5 | f5:2 eb5:1 c5:2 | d5:5"),
	}, {"rantai": lambda: (run, hit), "gelap": lambda: (hit, pad("orgel", 43, 50, 2), pad("getar", 55, 60)), "suara": lambda: (run, hit, pad("paduan", 55, 82), pad("dawai", 55, 68))}, {
		"lima": ("O..o..O.o. | O..o..O.oo", 84, "taiko"), "sela": ("O......... | ......o.oo", 76, "taiko"), "gila": ("O.oO.oO.oo | OooO.oOooo", 90, "taiko"),
	}, ["I - bed=rantai drum=lima c", "A trombon bed=rantai drum=lima loud=84", "A trombon,syalmai bed=rantai drum=lima c loud=84", "B biola bed=suara drum=lima c loud=90", "C terompet- bed=suara drum=gila loud=88", "A fagot- bed=gelap drum=sela loud=88", "C selo bed=gelap drum=sela loud=84", "I - bed=rantai drum=lima", "B syalmai bed=rantai drum=lima key=-2 loud=76",
		"A terompet,trombon- bed=suara drum=gila key=-2 c loud=88", "C biola,terompet- bed=suara drum=gila c loud=92", "B biola,trombon- bed=suara drum=gila c loud=96"], hall=(2.6, 3600, .24), loud=-18)


def bos_6():
	"""Pintu Terakhir: lambat, besar, F aeolia, orgel dan paduan suara di atas genderang."""
	run = pluck("selo", 41, (0, 1, 2, 1, 3, 1, 2, 1), .5, 82, .9)
	hit = bass("bas", 29, ((0, 1.5), (1.5, 1.5), (3, 1)), 92)
	return compose(126, 4, {
		"I": ("F5 . Db C5", ""),
		"A": ("Fm . Db Eb Fm . Bbm C", "f4:2 ab4:1 c5 | c5:1.5 bb4:.5 ab4:2 | db5:2 c5:1 ab4 | bb4:3 g4:1 | c5:1 f5 eb5 c5 | ab4:1 c5 f5:2 | f5:1.5 eb5:.5 db5:1 bb4 | c5:4"),
		"B": ("Db Eb Fm . Db Ab Bbm C", "ab5:3 f5:1 | g5:2 bb5 | ab5:1 g5 f5 c5 | f5:4 | db5:1 f5 ab5 f5 | eb5:2 c5 | db5:1 f5 bb5 ab5 | g5:4"),
		"C": ("Fm Db Fm Db Bbm Eb Ab C", "c5:4 | db5:3 ab4:1 | c5:2 f4 | ab4:4 | bb4:2 db5:1 f5 | eb5:3 bb4:1 | c5:1 eb5 ab5:2 | e5:4"),
	}, {"orgel": lambda: (pad("orgel", 41, 70), bass("bas", 29, loud=84)), "maju": lambda: (run, hit, pad("orgel", 48, 54)), "suara": lambda: (run, hit, pad("paduan", 56, 90), pad("dawai", 53, 74)), "napas": lambda: (pluck("harpa", 41, (0, 2, 3, 4, 5, 4, 3, 2), .5, 70, 3), pad("gumam", 53, 56))}, {
		"baris": ("O..oO.o. | O..oO.oo", 86, "taiko"), "sela": ("O....... | ....o.oo", 80, "taiko"), "gila": ("O.oOo.oo | OoooOooo", 92, "taiko"),
	}, ["I - bed=orgel drum=sela c", "A trombon bed=maju drum=baris c loud=86", "A terompet,trombon- bed=maju drum=baris loud=88", "B biola bed=suara drum=baris c loud=92", "C paduan bed=maju drum=gila c loud=88", "C selo bed=napas loud=80", "I - bed=orgel drum=sela c", "B terompet- bed=suara drum=baris alto=trombon- c loud=90",
		"A biola,trombon- bed=suara drum=gila key=2 c loud=92", "B biola,terompet- bed=suara drum=gila key=2 c loud=98", "C biola,trombon- bed=suara drum=gila c loud=94"], hall=(3.2, 3400, .28), loud=-19.5)


SONGS = {f.__name__: f for f in (gua_3, gua_4, aman_2, lumut, tanah, pasang, racun, badai, bara, gelap, bos_4, bos_5, bos_6)}
