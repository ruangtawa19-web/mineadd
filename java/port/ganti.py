#!/usr/bin/env python3
"""Penggantian nama mekanis 1.21.1 -> 26.4.1. Aman dijalankan berulang, misalnya setelah menggabung kode baru dari 1.21.1."""
import pathlib, re
IMPORT = {
 'net.minecraft.Util': 'net.minecraft.util.Util',
 'net.minecraft.resources.ResourceLocation': 'net.minecraft.resources.Identifier',
 'net.minecraft.client.gui.GuiGraphics': 'net.minecraft.client.gui.GuiGraphicsExtractor',
 'net.minecraft.client.model.PlayerModel': 'net.minecraft.client.model.player.PlayerModel',
 'net.minecraft.client.renderer.FogRenderer': 'net.minecraft.client.renderer.fog.FogRenderer',
 'net.minecraft.client.renderer.RenderType': 'net.minecraft.client.renderer.rendertype.RenderType',
 'net.minecraft.client.renderer.block.model.BakedQuad': 'net.minecraft.client.resources.model.geometry.BakedQuad',
 'net.minecraft.util.FastColor': 'net.minecraft.util.ARGB',
 'net.minecraft.world.InteractionResultHolder': 'net.minecraft.world.InteractionResult',
 'net.minecraft.world.ItemInteractionResult': 'net.minecraft.world.InteractionResult',
 'net.minecraft.world.entity.MobSpawnType': 'net.minecraft.world.entity.EntitySpawnReason',
 'net.minecraft.world.entity.animal.IronGolem': 'net.minecraft.world.entity.animal.golem.IronGolem',
 'net.minecraft.world.entity.animal.horse.Horse': 'net.minecraft.world.entity.animal.equine.Horse',
 'net.minecraft.world.entity.monster.Husk': 'net.minecraft.world.entity.monster.zombie.Husk',
 'net.minecraft.world.entity.monster.Skeleton': 'net.minecraft.world.entity.monster.skeleton.Skeleton',
 'net.minecraft.world.entity.npc.Villager': 'net.minecraft.world.entity.npc.villager.Villager',
 'net.minecraft.world.entity.projectile.AbstractArrow': 'net.minecraft.world.entity.projectile.arrow.AbstractArrow',
 'net.minecraft.world.entity.projectile.Arrow': 'net.minecraft.world.entity.projectile.arrow.Arrow',
 'net.minecraft.world.entity.projectile.ThrownTrident': 'net.minecraft.world.entity.projectile.arrow.ThrownTrident',
 'net.minecraft.world.item.ArmorMaterial': 'net.minecraft.world.item.equipment.ArmorMaterial',
 'net.minecraft.world.item.UseAnim': 'net.minecraft.world.item.ItemUseAnimation',
 'net.minecraft.world.level.GameRules': 'net.minecraft.world.level.gamerules.GameRules',
 'net.minecraft.world.level.block.SoundType': 'net.minecraft.world.level.block.sounds.BlockSoundSets',
 'net.minecraft.world.level.portal.DimensionTransition': 'net.minecraft.world.level.portal.TeleportTransition',
 'net.minecraft.world.level.block.FarmBlock': 'net.minecraft.world.level.block.FarmlandBlock',
 'net.minecraft.world.inventory.ClickType': 'net.minecraft.world.inventory.ContainerInput',
 'net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents': 'net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents',
 'net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup': 'net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab',
 'net.minecraft.world.level.NoiseColumn': 'net.minecraft.world.level.levelgen.NoiseColumn',
 'net.minecraft.world.level.block.state.properties.DirectionProperty': 'net.minecraft.world.level.block.state.properties.EnumProperty',
 'software.bernie.geckolib.animation.AnimatableManager': 'com.geckolib.animatable.manager.AnimatableManager',
 'software.bernie.geckolib.animation.PlayState': 'com.geckolib.animation.object.PlayState',
 'software.bernie.geckolib.cache.object': 'com.geckolib.cache.model',
 'software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer': 'com.geckolib.renderer.layer.builtin.AutoGlowingGeoLayer',
 'software.bernie.geckolib': 'com.geckolib',
}
WORD = {'ResourceLocation': 'Identifier', 'GuiGraphics': 'GuiGraphicsExtractor', 'MobSpawnType': 'EntitySpawnReason', 'UseAnim': 'ItemUseAnimation',
 'ItemInteractionResult': 'InteractionResult', 'SoundType': 'BlockSoundSets', 'DimensionTransition': 'TeleportTransition', 'FarmBlock': 'FarmlandBlock', 'ClickType': 'ContainerInput', 'ItemGroupEvents': 'CreativeModeTabEvents', 'FabricItemGroup': 'FabricCreativeModeTab',
 'DirectionProperty': 'EnumProperty<Direction>'}
REGEX = [(r'MobEffects\.MOVEMENT_SLOWDOWN', 'MobEffects.SLOWNESS'), (r'MobEffects\.MOVEMENT_SPEED', 'MobEffects.SPEED'), (r'MobEffects\.DAMAGE_RESISTANCE', 'MobEffects.RESISTANCE'),
 (r'MobEffects\.DAMAGE_BOOST', 'MobEffects.STRENGTH'), (r'MobEffects\.DIG_SPEED', 'MobEffects.HASTE'), (r'MobEffects\.DIG_SLOWDOWN', 'MobEffects.MINING_FATIGUE'), (r'MobEffects\.CONFUSION', 'MobEffects.NAUSEA'), (r'MobEffects\.JUMP(?!_)', 'MobEffects.JUMP_BOOST'),
 (r'\bhurtMarked\b', 'syncVelocity'), (r'\.isClientSide\b(?!\()', '.isClientSide()'), (r'\bMth\.clamp\(', 'Math.clamp('), (r'\.serverLevel\(\)', '.level()'),
 (r'\.playS2C\(\)', '.clientboundPlay()'), (r'\.playC2S\(\)', '.serverboundPlay()'), (r'\.invulnerableTime = (\w+);', r'.setInvulnerableTime(\1);'),
 (r'SoundEvents\.([A-Z_]+)_(BREAK|STEP|PLACE|HIT|FALL)\b', lambda m: suara(m)),
 (r'InteractionResultHolder\.(success|consume|fail|pass)\([^()]*(\([^()]*\))?[^()]*\)', lambda m: 'InteractionResult.' + m[1].upper()),
 (r'InteractionResultHolder\.sidedSuccess\(', 'InteractionResult.sidedSuccess('), (r'InteractionResult\.sidedSuccess\([^()]*(\([^()]*\)[^()]*)*\)', 'InteractionResult.SUCCESS'),
 (r'\.getMinBuildHeight\(', '.getMinY('), (r'\.getNormal\(\)', '.getUnitVec3i()'), (r'\bnoCollission\(', 'noCollision('), (r'\.registryOrThrow\(', '.lookupOrThrow('),
 (r'FastColor\.ARGB32\.', 'ARGB.'), (r'InteractionResultHolder<ItemStack>', 'InteractionResult'), (r'EnumProperty<Direction>\.create\(("[^"]+")', r'EnumProperty.create(\1, Direction.class')]
KOLEKSI = set((pathlib.Path(__file__).parent / 'koleksi-suara.txt').read_text().split())
def suara(m):
	return f"SoundEvents.{m[1]}.{m[2].lower()}Sound().orElseThrow().value()" if m[1] in KOLEKSI else m[0]
def pesan(s):
	"""displayClientMessage(x, true/false) -> sendOverlayMessage(x) / sendSystemMessage(x)"""
	key, at = 'displayClientMessage(', 0
	while (at := s.find(key, at)) >= 0:
		i, depth, comma = at + len(key), 1, -1
		text = False
		while depth:
			c = s[i]
			if text:
				if c == '\\': i += 1
				elif c == '"': text = False
			elif c == '"': text = True
			elif c == '(': depth += 1
			elif c == ')': depth -= 1
			elif c == ',' and depth == 1: comma = i
			i += 1
		flag = s[comma + 1:i - 1].strip()
		if flag in ('true', 'false'):
			s = s[:at] + ('sendOverlayMessage(' if flag == 'true' else 'sendSystemMessage(') + s[at + len(key):comma] + ')' + s[i:]
		at += 5
	return s
n = 0
for f in pathlib.Path(__file__).parent.parent.joinpath('src').rglob('*.java'):
	old = s = f.read_text()
	for a in sorted(IMPORT, key=len, reverse=True):
		s = re.sub(r'(?<![\w.])' + re.escape(a) + r'(?!\w)', IMPORT[a], s)
	head, body = [], []
	for line in s.split('\n'):
		if not re.match(r'\s*import ', line):
			for a, b in WORD.items():
				line = re.sub(r'(?<!\w)' + a + r'(?!\w)', b, line)
			for a, b in REGEX:
				line = re.sub(a, b, line)
		body.append(line)
	seen, out = set(), []
	for line in body:
		if line.startswith('import '):
			if line in seen: continue
			seen.add(line)
		out.append(line)
	s = '\n'.join(out)
	s = pesan(s)
	if s != old:
		f.write_text(s); n += 1
print(n, 'berkas diubah')
