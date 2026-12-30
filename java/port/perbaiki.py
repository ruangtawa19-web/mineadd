#!/usr/bin/env python3
"""Perbaikan yang butuh tahu tipe: membaca letak kesalahan dari log javac (/tmp/all.log), lalu mengganti tepat di sana. Ulangi sampai tidak ada yang berubah."""
import collections, re, sys
ROOT = sys.argv[1]
L = open('/tmp/all.log').read().split('\n')
E = 'net.minecraft.world.entity.EntitySpawnReason.EVENT'
def args(s, i):
	"""i tepat sesudah '('; hasil: daftar argumen dan letak ')'"""
	out, depth, start, text = [], 0, i, False
	while True:
		c = s[i]
		if text:
			if c == '\\': i += 1
			elif c == '"': text = False
		elif c == '"': text = True
		elif c in '([{': depth += 1
		elif c in ')]}':
			if depth == 0:
				out.append(s[start:i]); return out, i
			depth -= 1
		elif c == ',' and depth == 0:
			out.append(s[start:i]); start = i + 1
		i += 1
def call(s, at, name, change):
	i = s.find(name + '(', at)
	if i < 0 or i > at + 3: return None
	a, end = args(s, i + len(name) + 1)
	new = change([x.strip() for x in a])
	return None if new is None else s[:i] + new + s[end + 1:]
def receiver(s, dot):
	i, depth = dot, 0
	while i > 0:
		c = s[i - 1]
		if c in ')]': depth += 1
		elif c in '([':
			if depth == 0: break
			depth -= 1
		elif depth == 0 and not (c.isalnum() or c in '_.'): break
		i -= 1
	return s[i:dot]
todo = collections.defaultdict(dict)
for i, l in enumerate(L):
	m = re.match(r'(src/\S+\.java):(\d+): error: (.*)', l)
	if m:
		col = next((len(x) - 1 for x in L[i + 1:i + 5] if x.strip() == '^'), None)
		sym = ' '.join(x.strip() for x in L[i + 2:i + 6] if 'symbol:' in x or 'location:' in x)
		if col is not None: todo[m[1]].setdefault((int(m[2]), col), (m[3], sym))
count = collections.Counter()
for f, errors in todo.items():
	path = ROOT + '/' + f
	lines = open(path).read().split('\n')
	for (n, col), (msg, sym) in sorted(errors.items(), reverse=True):
		src = lines[n - 1]
		s = '\n'.join(lines[n - 1:n + 12]); k = None; new = None
		at = col + 1 if s[col:col + 1] == '.' else col
		if 'server has private access' in msg: k, new = 'server', s[:at] + 'level().getServer()' + s[at + 6:]
		elif 'random has protected access' in msg: k, new = 'random', s[:at] + 'getRandom()' + s[at + 6:]
		elif 'method location()' in sym and 'ResourceKey' in sym: k, new = 'location', s[:at] + 'identifier()' + s[at + 10:]
		elif 'method moveTo(' in sym: k, new = 'moveTo', s[:at] + 'snapTo' + s[at + 6:]
		elif 'method getTags()' in sym: k, new = 'tags', s[:at] + 'entityTags()' + s[at + 9:]
		elif 'for teleportTo(' in msg: k = 'teleport'; new = call(s, at, 'teleportTo', lambda a: f"teleportTo({', '.join(a[:4])}, java.util.Set.of(), {a[4]}, {a[5]}, true)" if len(a) == 6 else None)
		elif 'for create(' in msg: k = 'create'; new = call(s, at, 'create', lambda a: f'create({a[0]}, {E})' if len(a) == 1 else None)
		elif 'for knockback(' in msg:
			k = 'knockback'; who = receiver(s, col); new = call(s, at, 'knockback', lambda a: f"knockback({', '.join(a)}, {who + '.' if who else ''}damageSources().generic(), 0)" if len(a) == 3 else None)
		elif 'isSolidRender in class' in msg: k = 'solid'; new = call(s, at, 'isSolidRender', lambda a: 'isSolidRender()')
		elif 'constructor ChunkPos' in msg: k = 'chunk'; new = call(s, at + 4, 'ChunkPos', lambda a: f'@@{a[0]}@@' if len(a) == 1 else None); new = new and re.sub(r'new @@(.*?)@@', r'ChunkPos.containing(\1)', new, count=1, flags=re.S)
		elif 'Holder<SoundEvent> cannot be converted' in msg or 'Reference<SoundEvent> cannot be converted' in msg:
			m = re.match(r'(SoundEvents)?\.?[A-Z_0-9]+', s[at:]); k = 'suara'; new = m and s[:at] + m[0] + '.value()' + s[at + len(m[0]):]
		elif 'constructor ServerBossEvent' in msg: k = 'bar'; new = s[:at] + s[at:].replace('new ServerBossEvent(', 'new ServerBossEvent(java.util.UUID.randomUUID(), ', 1)
		elif 'swing in class LivingEntity' in msg: k = 'swing'; who = receiver(s, col); new = call(s, at, 'swing', lambda a: f"swing({a[0]}, {who + '.' if who else ''}getItemInHand({a[0]}).getAttackAnimation(), {a[1] if len(a) > 1 else 'false'})")
		elif 'kill in class' in msg: k = 'kill'; new = s[:at] + s[at:].replace('kill()', 'kill((ServerLevel) level())', 1)
		elif 'placeItemBackInInventory(' in msg: k = 'taruh'; new = call(s, at, 'placeItemBackInInventory', lambda a: f"placeItemBackInInventory({', '.join(a)}, net.minecraft.util.Prediction.SERVER_ONLY)")
		elif 'double to float' in msg and 'smoothstep' in src:
			k = 'halus'; new = s[:src.find('smoothstep(')] + s[src.find('smoothstep('):].replace('smoothstep((double) ', 'smoothstep((float) ') if 'smoothstep((double) ' in src else None
		if new and new != s:
			lines[n - 1:n + 12] = new.split('\n'); count[k] += 1
	open(path, 'w').write('\n'.join(lines))
print(dict(count))
