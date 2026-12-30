"""Lagu alam terbuka yang tenang dan tidak bernuansa medieval: piano jarang-jarang, akor lebar, tanpa gendang. Karangan sendiri.
Diputar bergantian dengan lagu medieval (client/sound/Backsound.java). Cara membaca baris susunannya: musik.perform."""
from musik import bass, compose, pad, pluck

OPEN, WIDE = (3.4, 4200, .3), (4.6, 3400, .38)


def air(low, loud=44):
	"""Bantalan suara yang hampir tidak terasa, dipakai semua lagu di sini."""
	return pad("kabut", low, loud), pad("dawai_pelan", low, loud - 6)


def alami_padang():
	"""Rumput Pagi: C mayor, piano sendirian di padang."""
	left = pluck("piano", 41, (0, None, 2, None, 3, None, None, None), .5, 44, 4)
	return compose(68, 4, {
		"A": ("FM7 C9 Am7 G FM7 C9 Dm7 Gsus4", "r:1 a5 g5 e5 | g5:3 r:1 | r:1 c5 e5 g5 | d5:4 | r:1 a5 c6 g5 | e5:3 d5:1 | f5:2 c5 | d5:4"),
		"B": ("Am7 FM7 C9 G Am7 FM7 Gsus4 G", "c6:2 b5:1 g5 | a5:3 e5:1 | g5:1 e5 d5:2 | b4:4 | e5:1 g5 c6 b5 | a5:4 | g5:1 d5 c5:2 | d5:4"),
		"C": ("Dm7 Am7 FM7 C Dm7 Em7 FM7 G", "f5:1 a5 d6:2 | c6:4 | a5:1 g5 e5 c5 | e5:4 | f5:1 a5 c6:2 | b5:3 g5:1 | a5:2 e5 | g5:4"),
	}, {"piano": lambda: (left,), "rumput": lambda: (left, *air(53)), "luas": lambda: (left, *air(53, 52), bass("selo", 36, loud=44))}, {
	}, ["A piano bed=piano loud=58", "B piano bed=rumput loud=60", "A suling bed=rumput loud=58", "C piano bed=luas alto=selo loud=64", "B klarinet bed=luas loud=58", "A piano+ bed=piano loud=54"], ("C9", "piano", 48), hall=OPEN, loud=-23)


def alami_awan():
	"""Awan Lewat: D mayor, tiga ketuk yang mengambang."""
	waltz = pluck("gitar", 45, (0, None, 2, None, 3, None), .5, 48, 4)
	bells = pluck("vibrafon", 62, (None, 1, None, None, 3, None), .5, 34, 4)
	return compose(82, 3, {
		"I": ("GM7 . D .", ""),
		"A": ("GM7 . D . Em7 Bm7 A .", "b5:2 a5:1 | f#5:3 | r:1 a5 f#5 | d5:3 | e5:1 g5 b5 | a5:2 f#5:1 | e5:3 | c#5:3"),
		"B": ("Bm7 GM7 D A Bm7 GM7 Em7 A", "d6:2 c#6:1 | b5:3 | a5:1 f#5 d5 | e5:3 | f#5:1 b5 d6 | b5:2 f#5:1 | g5:1 e5 d5 | e5:3"),
		"C": ("Em7 F#m7 GM7 D Em7 F#m7 GM7 A", "g5:3 | a5:2 e5:1 | f#5:1 g5 b5 | a5:3 | b5:2 g5:1 | c#6:3 | d6:1 b5 f#5 | a5:3"),
	}, {"gitar": lambda: (waltz,), "awan": lambda: (waltz, bells, *air(54)), "langit": lambda: (waltz, *air(54, 52), bass("selo", 38, loud=44))}, {
	}, ["I - bed=gitar", "A piano bed=gitar loud=58", "A suling bed=awan loud=56", "B piano bed=awan loud=60", "C biola bed=langit loud=56", "A vibrafon bed=gitar loud=58", "B suling bed=langit alto=klarinet loud=58", "C piano bed=awan loud=60", "A piano bed=langit loud=58", "I - bed=awan"], ("D9", "gitar", 45), hall=OPEN, loud=-23)


def alami_sungai():
	"""Sungai Kecil: G mayor, gitar yang mengalir terus."""
	stream = pluck("gitar", 43, (0, 2, 3, 4, 3, 2), 1, 48, 3)
	return compose(150, 6, {
		"A": ("G9 . CM7 . Em7 D CM7 D", "b5:3 a5:2 g5:1 | d5:6 | e5:3 g5:3 | b5:6 | g5:2 a5:1 b5:3 | a5:4 f#5:2 | e5:3 g5:3 | a5:6"),
		"B": ("Em7 CM7 G D Am7 CM7 G D", "d6:3 b5:3 | g5:6 | b5:2 d6:1 g5:3 | f#5:6 | e5:2 g5:1 c6:3 | b5:3 g5:3 | d5:6 | a5:6"),
		"C": ("CM7 D Bm7 Em7 Am7 D G9 .", "e5:3 b5:3 | a5:6 | f#5:3 d5:3 | g5:6 | c6:3 a5:3 | f#5:3 a5:3 | b5:6 | g5:6"),
	}, {"arus": lambda: (stream,), "tepi": lambda: (stream, *air(55)), "muara": lambda: (stream, *air(55, 52), bass("selo", 36, loud=46))}, {
	}, ["A - bed=arus", "A piano bed=arus loud=58", "B suling bed=tepi loud=56", "C piano bed=muara loud=62", "A klarinet bed=tepi loud=58", "B piano bed=muara alto=vibrafon loud=60", "C biola bed=muara loud=54", "A piano+ bed=tepi loud=52", "C piano bed=arus loud=56"], ("G9", "gitar", 43), hall=(2.6, 4600, .24), loud=-23)


def alami_daun():
	"""Cahaya di Daun: E mayor, marimba pelan seperti bayangan yang bergerak."""
	leaf = pluck("marimba", 52, (0, None, 2, 3, None, 1, None, 2), .5, 44, 2)
	left = pluck("piano", 40, (0, None, None, 2, None, None, 3, None), .5, 42, 4)
	return compose(72, 4, {
		"A": ("AM7 E9 C#m7 B AM7 E9 F#m7 B", "c#6:2 b5:1 g#5 | f#5:3 e5:1 | g#5:1 e5 b4:2 | d#5:4 | r:1 e5 g#5 c#6 | b5:4 | a5:1 g#5 e5 c#5 | f#5:4"),
		"B": ("C#m7 AM7 E B C#m7 G#m7 AM7 Bsus4", "e5:1 g#5 b5:2 | c#6:3 g#5:1 | b5:1 g#5 e5:2 | f#5:4 | e6:2 b5:1 g#5 | f#5:1 d#5 b4:2 | c#5:1 e5 a5 g#5 | f#5:4"),
		"C": ("F#m7 E9 AM7 B F#m7 G#m7 AM7 E", "a5:2 e5 | g#5:4 | e5:1 a5 c#6:2 | b5:4 | c#6:1 a5 f#5 e5 | d#5:3 b4:1 | c#5:2 g#5 | e5:4"),
	}, {"daun": lambda: (leaf,), "teduh": lambda: (leaf, *air(52)), "batang": lambda: (left, *air(52, 50), bass("selo", 40, loud=42))}, {
	}, ["A piano bed=daun loud=58", "C klarinet bed=teduh loud=56", "B piano bed=batang loud=60", "A suling bed=teduh loud=56", "C piano bed=batang alto=selo loud=60", "B vibrafon bed=daun loud=58", "A piano bed=teduh loud=56"], ("E9", "piano", 40), hall=OPEN, loud=-23)


def alami_pasir():
	"""Sore di Pasir: A minor yang hangat, piano elektrik dan ruang kosong."""
	warm = pluck("elektrik", 45, (0, None, 2, None, None, 3, None, None), .5, 46, 5)
	string = pluck("gitar", 52, (None, None, None, 2, None, None, 4, 3), .5, 40, 4)
	return compose(66, 4, {
		"A": ("Am9 . FM7 . Am9 . Em7 .", "e5:3 b4:1 | c5:4 | r:1 a4 c5 e5 | e5:4 | a5:2 g5:1 e5 | b4:4 | d5:1 e5 g5 b5 | e5:4"),
		"B": ("FM7 G Am9 . FM7 G C9 .", "a5:2 c6:1 e5 | d5:4 | e5:1 g5 a5:2 | b5:4 | c6:1 a5 f5:2 | g5:3 d5:1 | e5:4 | d5:4"),
		"C": ("Dm7 . Am9 . Dm7 . Em7 .", "f5:2 d5:1 a4 | c5:4 | e5:2 c5:1 b4 | a4:4 | d5:1 f5 a5 c6 | a5:4 | g5:1 e5 d5 b4 | e5:4"),
	}, {"hangat": lambda: (warm,), "angin": lambda: (warm, string, *air(52)), "senja": lambda: (warm, *air(52, 52), bass("selo", 33, loud=46))}, {
	}, ["A - bed=hangat", "A gitar bed=hangat loud=62", "B piano bed=angin loud=58", "C selo bed=senja loud=60", "A klarinet bed=angin loud=56", "B gitar bed=senja loud=64"], ("Am9", "elektrik", 45), hall=OPEN, loud=-23)


def alami_putih():
	"""Salju Turun: Es mayor, selesta dan piano, tiga ketuk pelan."""
	flakes = pluck("selesta", 63, (0, None, 2, None, 3, None), .5, 36, 4)
	left = pluck("piano", 39, (0, None, 2, None, 3, None), .5, 40, 4)
	return compose(66, 3, {
		"A": ("AbM7 . Eb9 . Cm7 . Bbsus4 Bb", "g5:3 | c6:2 eb5:1 | f5:2 g5:1 | bb4:3 | g5:1 bb5 c6 | eb6:3 | eb5:1 f5 bb5 | d5:3"),
		"B": ("Fm7 Gm7 AbM7 Eb Fm7 Gm7 AbM7 Bb", "ab5:2 c6:1 | bb5:3 | g5:1 eb5 c5 | g5:3 | c6:1 ab5 eb5 | d5:3 | eb5:1 g5 c6 | bb5:3"),
	}, {"salju": lambda: (flakes,), "sepi": lambda: (left, *air(51)), "putih": lambda: (left, flakes, *air(51, 50), bass("selo", 39, loud=40))}, {
	}, ["A - bed=salju", "A piano bed=salju loud=56", "B piano bed=sepi loud=58", "A suling bed=putih loud=52", "B biola bed=putih alto=klarinet loud=52", "A selesta bed=sepi loud=58", "B piano bed=salju loud=56"], ("Eb9", "piano", 39), hall=WIDE, loud=-24)


def alami_ombak():
	"""Ombak Pelan: F mayor, bantalan suara yang datang dan pergi."""
	tide = pluck("piano", 41, (0, 2, 3, 4, None, None, None, None), .5, 40, 6)
	return compose(60, 4, {
		"A": ("BbM7 . F9 . Gm7 . C9 .", "d5:2 a5 | f5:4 | r:1 c5 g5 a5 | g5:4 | bb5:2 a5:1 f5 | d5:4 | e5:1 g5 c6:2 | d5:4"),
		"B": ("Dm7 BbM7 F C Dm7 BbM7 Gm7 C", "a5:2 c6:1 d6 | a5:4 | c6:1 a5 f5 c5 | e5:4 | f5:1 a5 d6:2 | a5:3 f5:1 | bb5:1 g5 d5:2 | e5:4"),
	}, {"surut": lambda: (tide, *air(53, 42)), "pasang": lambda: (tide, *air(50, 56), pad("gumam", 57, 34), bass("selo", 34, loud=46))}, {
	}, ["A - bed=surut", "A piano bed=surut loud=58", "B vibrafon bed=pasang loud=58", "A suling bed=pasang loud=54", "B piano bed=surut alto=selo loud=58"], ("F9", "piano", 41), hall=WIDE, loud=-23)


def alami_rintik():
	"""Rintik: D minor yang lembut, nada-nada kecil yang jatuh tidak beraturan."""
	drops = pluck("piano", 62, (2, None, 0, 3, None, 1, None, 2), .5, 36, 2)
	left = pluck("piano", 38, (0, None, None, None, 2, None, None, None), .5, 42, 5)
	return compose(74, 4, {
		"A": ("Dm9 . BbM7 . F9 . C .", "a5:1 f5 e5:2 | d5:4 | f5:1 d5 a5:2 | f5:4 | c6:1 a5 g5:2 | a5:4 | g5:1 e5 g5:2 | e5:4"),
		"B": ("Gm7 Dm9 BbM7 F Gm7 Am7 BbM7 C", "bb5:2 g5:1 d5 | f5:4 | a5:1 f5 d5:2 | c5:4 | d5:1 g5 bb5:2 | c6:2 g5 | a5:1 f5 d5 f5 | g5:4"),
	}, {"rintik": lambda: (drops, left), "jendela": lambda: (drops, left, *air(53)), "reda": lambda: (left, *air(53, 50), bass("selo", 38, loud=42))}, {
	}, ["A - bed=rintik", "A klarinet bed=rintik loud=56", "B elektrik bed=jendela loud=60", "A piano bed=reda loud=58", "B suling bed=jendela loud=54", "A selo bed=jendela loud=58", "B piano bed=reda loud=56"], ("Dm9", "piano", 38), hall=(2.8, 3600, .26), loud=-24)


def alami_bintang():
	"""Langit Penuh Bintang: A mayor, sangat pelan, selesta jauh di atas."""
	stars = pluck("selesta", 69, (None, None, 2, None, None, None, 0, None), .5, 32, 5)
	left = pluck("elektrik", 45, (0, None, 2, None, 3, None, None, None), .5, 42, 5)
	return compose(58, 4, {
		"A": ("DM7 . A9 . Bm7 . E .", "f#5:4 | r:2 c#5:1 d5 | b5:3 e5:1 | a4:4 | d5:1 f#5 a5:2 | b5:4 | g#5:2 e5:1 b4 | e5:4"),
		"B": ("F#m7 DM7 A E F#m7 DM7 Bm7 E", "c#6:2 a5:1 e5 | f#5:4 | e5:1 a5 c#6:2 | b5:4 | a5:1 c#6 e6:2 | d6:2 a5 | f#5:1 d5 b4:2 | g#5:4"),
	}, {"malam": lambda: (left, stars), "langit": lambda: (left, stars, *air(50, 50)), "diam": lambda: (*air(50, 46), bass("selo", 33, loud=42))}, {
	}, ["A piano bed=malam loud=54", "B piano bed=langit loud=56", "A selo- bed=diam loud=58", "B suling bed=langit loud=50", "A piano bed=langit loud=54"], ("A9", "elektrik", 45), hall=WIDE, loud=-24)


def alami_embun():
	"""Embun: G mayor yang tidak pernah benar-benar pulang, tiga ketuk."""
	left = pluck("piano", 40, (0, None, 2, None, None, 3), .5, 42, 5)
	return compose(62, 3, {
		"A": ("CM7 D Bm7 Em7 CM7 D G9 .", "g5:2 b5:1 | a5:3 | f#5:1 d5 b4 | g5:3 | e5:1 g5 b5 | a5:2 f#5:1 | b5:3 | d5:3"),
		"B": ("Am7 Bm7 CM7 G Am7 Bm7 CM7 D", "c6:2 g5:1 | b5:2 f#5:1 | e5:3 | d5:3 | e5:1 a5 c6 | d6:3 | b5:1 g5 e5 | f#5:3"),
	}, {"embun": lambda: (left,), "kabut": lambda: (left, *air(52)), "terbit": lambda: (left, pluck("vibrafon", 64, (None, None, 1, None, 3, None), .5, 32, 4), *air(52, 52), bass("selo", 36, loud=42))}, {
	}, ["A piano bed=embun loud=56", "B piano bed=kabut loud=58", "A vibrafon bed=kabut loud=56", "B klarinet bed=terbit loud=54", "A biola bed=terbit loud=50", "B piano bed=embun loud=56", "A piano+ bed=kabut loud=50"], ("G9", "piano", 43), hall=WIDE, loud=-24)


def alami_pulang():
	"""Jalan Pulang: Bes mayor, piano elektrik dan selo, sedikit lebih hangat."""
	step = pluck("elektrik", 46, (0, None, 2, 3, None, 2, 4, None), .5, 44, 3)
	return compose(72, 4, {
		"A": ("EbM7 Bb9 Gm7 F EbM7 Bb9 Cm7 F", "d5:1 g5 bb5:2 | f5:3 d5:1 | bb4:1 d5 f5:2 | c5:4 | g5:1 bb5 d6:2 | c6:4 | bb5:1 g5 eb5:2 | f5:4"),
		"B": ("Gm7 Dm7 EbM7 Bb Gm7 Dm7 EbM7 F", "d6:2 bb5:1 f5 | a5:4 | g5:1 eb5 d5:2 | f5:4 | bb5:1 d6 g5:2 | f5:2 c5 | d5:1 g5 bb5:2 | a5:4"),
	}, {"jalan": lambda: (step,), "rumah": lambda: (step, *air(53)), "lampu": lambda: (step, *air(53, 52), pluck("gitar", 58, (None, 2, None, 0, None, 3, None, 1), .5, 36, 3), bass("selo", 34, loud=46))}, {
	}, ["A - bed=jalan", "A piano bed=jalan loud=60", "B piano bed=rumah loud=60", "A selo bed=lampu loud=58", "B suling bed=lampu alto=klarinet loud=54", "A gitar bed=rumah loud=64", "B piano bed=lampu loud=60"], ("Bb9", "elektrik", 46), hall=OPEN, loud=-23)


def alami_fajar():
	"""Fajar: As mayor, ayunan enam ketuk yang membuka pelan-pelan."""
	rise = pluck("piano", 44, (0, 2, 3, 4, None, None), 1, 42, 4)
	return compose(132, 6, {
		"A": ("DbM7 . Ab9 . Fm7 . Eb .", "f5:3 ab5:3 | c6:6 | bb5:3 ab5:3 | eb5:6 | c5:2 eb5:1 ab5:3 | f5:6 | g5:3 bb5:3 | eb5:6"),
		"B": ("Bbm7 Cm7 DbM7 Ab Bbm7 Cm7 DbM7 Eb", "db6:3 bb5:3 | g5:6 | f5:2 ab5:1 c6:3 | eb5:6 | f5:3 ab5:3 | bb5:6 | ab5:3 f5:3 | g5:6"),
	}, {"gelap": lambda: (rise,), "terang": lambda: (rise, *air(53)), "pagi": lambda: (rise, *air(53, 54), pad("terompet", 53, 30), bass("selo", 37, loud=46))}, {
	}, ["A - bed=gelap", "A piano bed=gelap loud=58", "B klarinet bed=terang loud=56", "A suling bed=terang loud=56", "B piano bed=pagi loud=62", "A biola bed=pagi alto=selo loud=56", "B vibrafon bed=terang loud=58", "A piano bed=gelap loud=56"], ("Ab9", "piano", 44), hall=OPEN, loud=-23)


SONGS = {f.__name__: f for f in (alami_padang, alami_awan, alami_sungai, alami_daun, alami_pasir, alami_putih, alami_ombak, alami_rintik, alami_bintang, alami_embun, alami_pulang, alami_fajar)}
