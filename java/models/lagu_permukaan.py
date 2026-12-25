"""Lagu latar untuk desa, alam terbuka, cuaca, dan bioma. Karangan sendiri, sama seperti lagu.py. Cara membaca baris susunannya: musik.perform."""
from musik import bass, compose, pad, pluck

HALL, FIELD, NIGHT = (2.6, 4200, .26), (1.4, 5000, .16), (3.0, 3600, .28)


def desa_3():
	"""Kedai Malam: lagu minum yang ramai, doria A, gaita mendengung di belakang."""
	strum = pluck("kecapi", 45, ((0, 2, 3), None, 4, 3, (1, 3, 4), None, 3, 4), .5, 68, 2)
	walk = bass("selo", 33, ((0, 1), (1, 1), (2, 1), (3, 1)), 64, (1, 3))
	return compose(138, 4, {
		"I": ("Am . G Am", ""),
		"A": ("Am G Am D C G Am Am", "a4:1 c5:.5 d5 e5:1 a4 | b4:1 d5:.5 b4 g4:1 b4 | c5:.5 b4 a4:1 e5 e5:.5 f#5 | d5:1 f#5 a5:2 | g5:1 e5:.5 d5 c5:1 e5 | d5:.5 c5 b4:1 g4 b4 | c5:.5 b4 a4 g4 a4:1 e4 | a4:3 r:1"),
		"B": ("C G Am Em C G Em Am", "e5:1 g5 e5 c5 | d5:1.5 e5:.5 d5:1 b4 | c5:1 e5 a5 g5:.5 e5 | g5:1 e5 b4:2 | c5:.5 d5 e5 f#5 g5:1 e5 | d5:1 b4 g4 b4 | e5:.5 d5 b4 g4 e4:1 g4 | a4:3 r:1"),
		"C": ("Am Am D D Am Em G Am", "a5:1 a5 g5:.5 e5 c5:1 | e5:1 c5:.5 d5 e5:2 | f#5:1 f#5 e5:.5 d5 a4:1 | d5:1 e5:.5 f#5 a5:2 | e5:1 e5 d5:.5 c5 a4:1 | b4:1 g4:.5 a4 b4:2 | d5:.5 b4 g4 b4 d5:1 g5 | a5:3 r:1"),
	}, {"kecapi": lambda: (strum,), "kedai": lambda: (strum, walk), "penuh": lambda: (strum, walk, pad("gaita", 57, 38, 2))}, {
		"meja": ("o.x.o.x. | o.x.ooxx", 58, "genderang"), "injak": ("O.xsOoxs", 66, "genderang"),
	}, ["I - bed=kecapi", "A biola_desa bed=kecapi", "A rekorder,biola_desa- bed=kedai drum=meja", "B syalmai bed=kedai drum=meja loud=72", "C biola_desa,rekorder bed=penuh drum=injak c loud=82",
		"A dulcimer+ bed=kecapi", "B klarinet bed=kedai alto=fagot drum=meja", "A biola_desa bed=penuh drum=injak div", "C gaita bed=kedai drum=injak key=2 loud=74", "B rekorder+,biola_desa bed=penuh drum=injak key=2 c loud=80",
		"A syalmai,biola_desa bed=penuh drum=injak loud=76", "C rekorder,biola_desa bed=penuh drum=injak c loud=88"], ("Am", "kecapi", 45), hall=FIELD)


def desa_4():
	"""Alun-Alun Tua: tari jalan yang anggun, ionia F, seperti kuartet tiup di balai kota."""
	lute = pluck("kecapi", 41, ((0, 2), 3, 4, 3), 1, 62, 2.5)
	return compose(84, 4, {
		"A": ("F C Dm Am Bb F C F", "a4:2 a4:1 bb4 | c5:1.5 bb4:.5 g4:2 | a4:1 d5 c5 bb4 | a4:2 e4 | d5:1.5 c5:.5 bb4:1 d5 | c5:1 a4 f4 a4 | g4:1.5 a4:.5 bb4:1 e4 | f4:4"),
		"B": ("Dm C Bb C F Gm C C", "f5:2 e5:1 d5 | e5:1.5 d5:.5 c5:2 | d5:1 f5 d5 bb4 | c5:4 | a5:2 g5:1 f5 | bb4:1 d5 g5 f5 | e5:1 c5 d5 e5 | c5:3 r:1"),
		"C": ("Bb F Gm Dm Bb F C F", "d5:1.5 c5:.5 bb4:2 | c5:1 a4 f5:2 | d5:1 c5 bb4 g4 | a4:3 f4:1 | bb4:1 d5 f5 d5 | c5:1.5 d5:.5 c5:1 a4 | g4:1 bb4 a4 g4 | f4:4"),
	}, {"kecapi": lambda: (lute,), "tiup": lambda: (bass("fagot", 41, ((0, 2), (2, 2)), 64, (1,)), lute), "balai": lambda: (lute, bass("selo", 36, loud=60), pad("dawai", 53, 48))}, {
		"tabor": ("o...o.t. | o...o.tt", 46, "genderang"),
	}, ["A rekorder bed=kecapi", "B rekorder bed=tiup alto=klarinet", "C syalmai bed=tiup alto=klarinet drum=tabor loud=66", "A biola bed=balai alto=klarinet drum=tabor div", "B harpa bed=kecapi loud=76",
		"C rekorder,biola- bed=balai drum=tabor", "A rekorder,biola bed=balai alto=terompet drum=tabor loud=82"], ("F", "kecapi", 41), hall=(1.8, 4600, .2))


def alam_3():
	"""Di Atas Bukit: angin terbuka, doria E, enam per delapan yang menggulung."""
	roll = pluck("harpa", 40, (0, 2, 3, 4, 3, 2), 1, 62, 2.5)
	lute = pluck("kecapi", 52, ((0, 1, 2), None, 2, (1, 2, 3), None, 3), 1, 58, 2)
	return compose(204, 6, {
		"I": ("Em . D Em", ""),
		"A": ("Em D Em Bm G D A Em", "e5:2 f#5:1 g5:2 e5:1 | d5:2 a4:1 d5:3 | e5:1 g5 b5 a5 g5 e5 | f#5:3 d5:3 | b5:2 a5:1 g5:2 d5:1 | f#5:2 e5:1 d5:2 a4:1 | c#5:2 e5:1 a5:2 g5:1 | e5:6"),
		"B": ("G D Em A G D Bm Em", "b5:3 d6:3 | a5:2 f#5:1 d5:3 | g5:1 f#5 e5 b5:2 g5:1 | a5:3 e5:3 | d6:2 b5:1 g5:2 b5:1 | a5:1 b5 a5 f#5:2 d5:1 | f#5:2 d5:1 b4:2 d5:1 | e5:6"),
		"C": ("A Em A Em G D A Bm", "c#5:3 e5:3 | b4:3 g4:3 | a4:2 b4:1 c#5:2 e5:1 | g5:3 e5:3 | d5:3 g5:3 | f#5:2 g5:1 a5:3 | e5:1 f#5 e5 c#5:2 a4:1 | b4:6"),
	}, {"harpa": lambda: (roll,), "jalan": lambda: (roll, lute, bass("selo", 33, loud=58)), "puncak": lambda: (roll, lute, bass("bas", 28, loud=72), pad("dawai", 55, 60), pad("paduan", 55, 44))}, {
		"lari": ("o..o.t | o..ott", 50, "genderang"),
	}, ["I - bed=harpa", "A suling bed=harpa", "C klarinet bed=jalan loud=74", "A suling,rekorder- bed=jalan drum=lari", "B biola bed=puncak drum=lari alto=terompet loud=82", "C selo bed=harpa loud=78",
		"A syalmai bed=jalan drum=lari div loud=66", "B rekorder bed=harpa alto=klarinet loud=74", "C biola,selo- bed=puncak drum=lari", "B biola,suling bed=puncak drum=lari key=3 loud=84", "A suling,biola- bed=puncak drum=lari alto=terompet loud=86", "I - bed=harpa"],
		("Em", "harpa", 40), hall=HALL)


def alam_4():
	"""Kereta Pedagang: riang, miksolidia G dengan irama tersentak, dulcimer yang memimpin."""
	clop = pluck("kecapi", 43, ((0, 2), 3, (1, 3), 4), 1, 66, 1.6)
	return compose(116, 4, {
		"I": ("G F G .", ""),
		"A": ("G F G C G F C G", "d5:.75 c5:.25 b4:1 g4 b4 | a4:.75 g4:.25 f4:1 a4 c5 | b4:1 d5 g5 d5 | e5:1.5 f5:.5 e5:1 c5 | d5:.75 e5:.25 d5:1 b4 g4 | c5:1 a4 f5 e5:.5 c5 | e5:1 d5:.5 c5 g4:1 c5 | b4:.75 a4:.25 g4:3"),
		"B": ("C G F G C G Am Dm", "g5:1 e5:.5 f5 g5:1 c6 | b5:1 g5 d5:2 | a5:.75 g5:.25 f5:1 c5 f5 | d5:1 b4 g4:2 | c5:1 e5 g5 e5 | d5:.75 b4:.25 g4:1 b4 d5 | c5:1 e5 a5 g5 | f5:1 d5 a4:2"),
		"C": ("F C G G F C Dm G", "c5:2 a4:1 f4 | e5:2 c5:1 g4 | d5:1.5 b4:.5 g4:1 d5 | b4:4 | a5:2 f5:1 c5 | g5:2 e5:1 c5 | f5:.75 e5:.25 d5:1 f5 a5 | g5:4"),
	}, {"kuda": lambda: (clop,), "roda": lambda: (clop, bass("fagot", 36, ((0, 1), (2, 1)), 62, (1,))), "rombongan": lambda: (clop, bass("selo", 36, ((0, 2), (2, 2)), 64, (1,)), pad("dawai", 55, 46))}, {
		"tapal": ("r.rr r.rr r.rr r.r.", 34, "genderang"), "tabor": ("o..x o..x o..x o.xx", 52, "genderang"),
	}, ["I - bed=kuda drum=tapal", "A dulcimer bed=kuda drum=tapal loud=88", "B rekorder bed=roda drum=tapal", "A dulcimer,rekorder bed=roda drum=tabor loud=84", "C klarinet bed=roda drum=tapal alto=fagot loud=74", "B biola_desa bed=rombongan drum=tabor",
		"C harpa bed=kuda loud=80", "A suling bed=roda drum=tapal div", "B biola_desa,rekorder bed=rombongan drum=tabor key=5 loud=78", "C biola bed=rombongan drum=tabor alto=terompet", "A dulcimer+,biola_desa bed=rombongan drum=tabor loud=86"], ("G", "kecapi", 43), hall=FIELD)


def hutan():
	"""Di Antara Pohon: teduh dan sedikit angker, aeolia E, tiga ketuk pelan."""
	harp = pluck("harpa", 40, (0, 2, 4, 3, 5, 2), .5, 56, 3.5)
	pick = pluck("pizzicato", 52, (0, None, 2, None, 3, None), .5, 54, 1)
	return compose(90, 3, {
		"I": ("Em . C .", ""),
		"A": ("Em . C . G D Am Em", "b4:2 e5:1 | g5:1.5 f#5:.5 e5:1 | e5:2 c5:1 | g4:3 | d5:1 b4 d5 | f#5:2 d5:1 | c5:1.5 d5:.5 e5:1 | b4:3"),
		"B": ("C D Em . C D G Bm", "g5:2 e5:1 | a5:1.5 g5:.5 f#5:1 | g5:1 e5 b4 | e5:3 | c6:1 b5 g5 | a5:2 f#5:1 | d5:1 g5 b5 | f#5:3"),
		"C": ("Am Em Am Em C G D Em", "a4:1 c5 e5 | g5:2 e5:1 | c6:1.5 b5:.5 a5:1 | b5:3 | e5:1 g5 c5 | d5:2 b4:1 | a4:1 d5 f#5 | e5:3"),
	}, {"daun": lambda: (harp,), "akar": lambda: (harp, pick, bass("selo", 33, loud=52)), "kabut": lambda: (harp, pad("dawai_pelan", 52, 46), pad("gumam", 55, 38), bass("selo", 33, loud=54))}, {
		"ranting": ("r.. ..r | ... r..", 30, "genderang"),
	}, ["I - bed=daun", "A klarinet- bed=daun", "A suling bed=akar drum=ranting", "B klarinet bed=akar drum=ranting loud=74", "C selo- bed=kabut", "A pizzicato+ bed=daun loud=84", "B suling bed=kabut alto=klarinet loud=74", "C harpa+ bed=akar loud=78",
		"A fagot- bed=akar drum=ranting", "C biola bed=kabut alto=klarinet loud=72", "B suling,selo- bed=kabut loud=76"], ("Em", "harpa", 40), hall=(3.2, 3200, .32), loud=-22)


def gurun():
	"""Pasir Panjang: tangga nada hijaz di D, irama tiga tiga dua, siter dan syalmai."""
	oud = pluck("siter", 50, (0, None, None, 1, None, 2, 1, None), .5, 62, 2.5)
	saz = pluck("kecapi", 38, (0, 1, 2, 1, 2, 3, 2, 1), .5, 62, 2)
	return compose(112, 4, {
		"I": ("D5 . Eb D5", ""),
		"A": ("D . Eb D D . Cm D", "d5:1.5 eb5:.5 f#5:1 eb5 | d5:3 a4:1 | g5:1 f#5:.5 eb5 f#5:1 g5 | a5:3 f#5:1 | a5:1.5 bb5:.5 a5:1 g5 | f#5:1 g5:.5 f#5 eb5:1 d5 | c5:1 eb5 d5:.5 c5 bb4 c5 | d5:4"),
		"B": ("Gm . Cm Gm Gm Eb Cm D", "bb5:1.5 a5:.5 g5:1 d5 | g5:1 a5:.5 bb5 d6:2 | c6:1 bb5:.5 a5 g5:1 eb5 | d5:3 g5:1 | bb5:1 a5:.5 g5 f#5:1 g5 | eb5:1.5 f#5:.5 g5:2 | eb5:.5 d5 c5 d5 eb5:1 c5 | d5:4"),
		"C": ("D Eb D Eb D Cm Eb D", "d4:1 f#4 a4 d5 | eb5:2 d5:.5 eb5 d5 bb4 | a4:1 bb4:.5 a4 f#4:2 | g4:1.5 f#4:.5 eb4:2 | f#4:1 a4 d5 f#5 | eb5:1 d5:.5 c5 eb5:1 g5 | bb5:1 a5:.5 g5 f#5:1 eb5 | d5:4"),
	}, {"siter": lambda: (oud, pad("getar", 50, 34, 2)), "kafilah": lambda: (saz, oud, bass("selo", 38, ((0, 1.5), (1.5, 1.5), (3, 1)), 62)), "matahari": lambda: (saz, bass("selo", 38, ((0, 1.5), (1.5, 1.5), (3, 1)), 66), pad("dawai", 50, 50, 2))}, {
		"doum": ("o..to.t. | o..tottt", 58, "genderang"), "rebana": ("O.xtO.xt | O.xtOoxx", 62, "genderang"),
	}, ["I - bed=siter", "A syalmai bed=siter loud=68", "A syalmai bed=kafilah drum=doum loud=70", "C kecapi+ bed=siter drum=doum loud=90", "B biola bed=kafilah drum=doum", "A dulcimer bed=kafilah drum=rebana div loud=84", "C klarinet bed=siter loud=80",
		"B suling bed=matahari drum=doum div", "A syalmai,biola bed=matahari drum=rebana key=5 loud=74", "C biola,selo- bed=matahari drum=rebana", "A syalmai,dulcimer bed=kafilah drum=rebana loud=76"], ("D5", "siter", 50), hall=(1.8, 4400, .2))


def salju():
	"""Jejak Putih: bening dan dingin, B aeolia, gelas dan harpa."""
	glass = pluck("kaca", 66, (0, 2, 1, 3, 2, 4), .5, 42, 4)
	harp = pluck("harpa", 47, (0, 1, 2, 3, 4, 3), .5, 54, 4)
	return compose(80, 3, {
		"I": ("Bm . G .", ""),
		"A": ("Bm . G . D A Em Bm", "f#5:3 | b5:1.5 a5:.5 f#5:1 | d5:2 g5:1 | b4:3 | a4:1 d5 f#5 | e5:2 c#5:1 | b4:1 e5 g5 | f#5:3"),
		"B": ("G A Bm . Em D A .", "b5:2 d6:1 | c#6:1.5 b5:.5 a5:1 | b5:3 | f#5:3 | g5:2 e5:1 | f#5:1 d5 a4 | c#5:2 e5:1 | a5:3"),
		"C": ("D G D A Bm G A Bm", "a5:1 f#5 d5 | g5:2 d5:1 | f#5:1.5 g5:.5 f#5:1 | e5:3 | d5:1 f#5 b5 | g5:2 b5:1 | a5:1 e5 c#5 | b4:3"),
	}, {"gelas": lambda: (glass,), "harpa": lambda: (harp, bass("selo", 35, loud=48)), "putih": lambda: (harp, glass, pad("dawai_pelan", 54, 44), pad("gumam", 57, 38), bass("selo", 35, loud=50))}, {
		"giring": ("s.. ... | s.. s..", 24, "genderang"),
	}, ["I - bed=gelas", "A suling bed=gelas loud=70", "A suling bed=harpa drum=giring loud=74", "C klarinet bed=harpa loud=72", "B biola bed=putih drum=giring loud=70", "A harpa+ bed=gelas loud=76", "C rekorder bed=harpa alto=klarinet loud=70", "B suling,selo- bed=putih drum=giring loud=74", "A biola bed=putih alto=klarinet loud=68", "I - bed=gelas"],
		("Bm", "harpa", 47), hall=(3.6, 5200, .32), loud=-22)


def laut():
	"""Garam dan Layar: ayunan kapal, miksolidia D, biola desa dan gaita."""
	sway = pluck("kecapi", 50, ((0, 2), None, 3, (1, 3), None, 4), 1, 62, 2)
	wave = pluck("harpa", 38, (0, 2, 3, 5, 3, 2), 1, 54, 3)
	keel = bass("selo", 38, ((0, 3), (3, 3)), 62, (1,))
	return compose(176, 6, {
		"I": ("D . C D", ""),
		"A": ("D . C . G D C D", "a4:3 d5:2 e5:1 | f#5:3 d5:3 | g5:2 e5:1 c5:2 e5:1 | g4:6 | b4:2 d5:1 g5:3 | f#5:2 e5:1 d5:3 | e5:2 c5:1 g4:2 c5:1 | d5:6"),
		"B": ("G D C D G D Am D", "b5:3 g5:2 b5:1 | a5:3 f#5:3 | g5:2 e5:1 c5:3 | d5:6 | d6:3 b5:2 g5:1 | a5:2 f#5:1 d5:2 f#5:1 | e5:3 c5:2 e5:1 | d5:6"),
		"C": ("Am G Am D C G C D", "c5:3 a4:3 | b4:2 d5:1 g4:3 | a4:2 b4:1 c5:2 e5:1 | d5:6 | e5:3 g5:3 | d5:2 b4:1 g4:2 b4:1 | c5:2 d5:1 e5:2 c5:1 | d5:6"),
	}, {"ombak": lambda: (wave,), "geladak": lambda: (sway, keel), "layar": lambda: (sway, wave, keel, pad("dawai", 54, 50))}, {
		"dayung": ("O..o.. | o..o.t", 54, "genderang"), "kelasi": ("O.xo.x | O.xoxx", 58, "genderang"),
	}, ["I - bed=ombak", "A rekorder bed=ombak loud=76", "A biola_desa bed=geladak drum=dayung", "C klarinet bed=geladak drum=dayung alto=fagot loud=76", "B biola_desa,rekorder bed=layar drum=kelasi", "C selo bed=ombak loud=78", "A gaita bed=geladak drum=dayung loud=74",
		"B suling bed=ombak alto=klarinet loud=74", "A biola_desa bed=layar drum=kelasi div", "C biola,selo- bed=layar drum=dayung", "B biola_desa,suling bed=layar drum=kelasi loud=86"], ("D", "kecapi", 50), hall=(2.2, 4600, .24))


def hujan():
	"""Di Bawah Atap: menunggu hujan reda, kecapi, D aeolia."""
	lute = pluck("kecapi", 45, (0, 3, 2, 4, 1, 3, 2, 3), .5, 56, 3)
	drops = pluck("harpa", 65, (None, 2, None, 0, None, None, 3, None), .5, 38, 3)
	return compose(72, 4, {
		"A": ("Dm C Bb F Gm Dm C Dm", "d5:2 f5:1 a4 | c5:1.5 d5:.5 e5:1 c5 | d5:2 bb4:1 f4 | a4:3 c5:1 | bb4:1 d5 g5 f5 | a4:1 d5 f5:2 | e5:1 d5:.5 c5 g4:1 c5 | d5:4"),
		"B": ("F C Gm Dm Bb F C .", "a5:2 g5:1 f5 | e5:1 g5 c5:2 | bb4:1 d5 f5 d5 | a4:3 d5:1 | f5:1.5 d5:.5 bb4:2 | c5:1 f5 a5 f5 | g5:2 e5 | c5:3 r:1"),
		"C": ("Bb C Dm . Gm C F A5", "f4:1 bb4 d5 f5 | e5:3 c5:1 | d5:1 a4 f4 a4 | d5:4 | g4:1 bb4 d5:2 | c5:1 e5 g5 e5 | f5:2 c5:1 a4 | a4:4"),
	}, {"atap": lambda: (lute,), "tetes": lambda: (lute, drops), "dalam": lambda: (lute, drops, pad("dawai_pelan", 53, 40), bass("selo", 38, loud=48))}, {
	}, ["A - bed=tetes", "A rekorder- bed=atap loud=70", "B klarinet bed=tetes loud=68", "C selo- bed=dalam loud=74", "A kecapi+ bed=tetes loud=82", "B suling bed=dalam alto=klarinet loud=66", "A rekorder bed=dalam loud=66"], ("Dm", "kecapi", 45), hall=(1.6, 3800, .2), loud=-23)


def malam_2():
	"""Burung Hantu: aeolia G, klarinet rendah dan harpa, tiga ketuk."""
	harp = pluck("harpa", 43, (0, None, 2, 3, None, 4), .5, 52, 4)
	return compose(68, 3, {
		"A": ("Gm . F Dm Eb Bb Cm Gm", "d5:2 g5:1 | bb5:2 a5:1 | a5:1.5 g5:.5 f5:1 | d5:3 | g5:1 eb5 bb4 | d5:2 f5:1 | eb5:1 d5 c5 | d5:3"),
		"B": ("Eb F Gm . Cm Dm Eb F", "bb4:1 eb5 g5 | f5:2 c5:1 | d5:1.5 c5:.5 bb4:1 | g4:3 | eb5:1 g5 c6 | a5:2 f5:1 | g5:1 bb5 eb5 | f5:3"),
		"C": ("Gm Cm Gm Dm Eb Cm Dm Gm", "g4:3 | c5:2 d5:1 | bb4:1 a4 g4 | a4:3 | bb4:1 eb5 g5 | eb5:2 c5:1 | a4:1 d5 f5 | g5:3"),
	}, {"harpa": lambda: (harp,), "bulan": lambda: (harp, pad("dawai_pelan", 50, 40), bass("selo", 31, loud=46)), "suara": lambda: (harp, pad("gumam", 55, 42), bass("selo", 31, loud=48))}, {
	}, ["C - bed=harpa", "A klarinet- bed=harpa loud=70", "C suling bed=bulan loud=64", "B selo- bed=suara loud=74", "A harpa+ bed=bulan loud=72", "B klarinet bed=suara loud=66", "C fagot- bed=harpa loud=72", "A suling bed=suara alto=klarinet loud=66"],
		("Gm", "harpa", 43), hall=NIGHT, loud=-23)


def malam_3():
	"""Bintang Gembala: nina bobo, D ionia, ayunan enam ketuk."""
	rock = pluck("kecapi", 45, (0, 2, 3, 4, 3, 2), 1, 52, 3)
	star = pluck("lonceng", 74, (0, None, None, 2, None, None), 1, 26, 4)
	return compose(126, 6, {
		"A": ("D G D A Bm G A D", "f#5:3 a5:2 f#5:1 | g5:2 d5:1 b4:3 | a4:2 d5:1 f#5:2 d5:1 | e5:6 | d5:2 f#5:1 b5:3 | b5:2 g5:1 d5:3 | c#5:2 e5:1 a5:2 g5:1 | f#5:6"),
		"B": ("G A F#m Bm Em A D .", "b5:3 d6:3 | c#6:2 a5:1 e5:3 | a5:2 f#5:1 c#5:3 | d5:6 | e5:2 g5:1 b5:3 | a5:2 e5:1 c#5:3 | d5:2 f#5:1 a5:3 | d6:6"),
		"C": ("Bm F#m G D Em Bm G A", "d5:3 b4:3 | c#5:2 f#5:1 a5:3 | g5:2 f#5:1 d5:3 | a4:6 | g4:2 b4:1 e5:3 | f#5:2 d5:1 b4:3 | d5:2 g5:1 b5:3 | a5:6"),
	}, {"ayun": lambda: (rock,), "bintang": lambda: (rock, star, pad("dawai_pelan", 54, 38)), "selimut": lambda: (rock, pad("gumam", 57, 38), bass("selo", 38, loud=44))}, {
	}, ["A - bed=ayun", "A suling bed=ayun loud=66", "C rekorder- bed=selimut loud=68", "B harpa bed=bintang loud=74", "A biola bed=selimut loud=62", "C klarinet bed=bintang loud=64", "B suling bed=selimut alto=klarinet loud=64", "A harpa+ bed=bintang loud=70"],
		("D", "kecapi", 45), hall=NIGHT, loud=-23)


SONGS = {f.__name__: f for f in (desa_3, desa_4, alam_3, alam_4, hutan, gurun, salju, laut, hujan, malam_2, malam_3)}
