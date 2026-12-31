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
REGEX = [(r'(?<!super)\.hurt\((?!\))', '.hurtOrSimulate('), (r'super\.hurt\(', 'super.hurtServer(level, '), (r'public boolean hurt\(DamageSource', 'public boolean hurtServer(ServerLevel level, DamageSource'),
 (r'void customServerAiStep\(\)', 'void customServerAiStep(ServerLevel level)'), (r'super\.customServerAiStep\(\)', 'super.customServerAiStep(level)'),
 (r'(?<!Helper)\.getInt\((\"[^\"]*\"|[A-Z_]+)\)', r'.getIntOr(\1, 0)'), (r'\.getLong\((\"[^\"]*\"|[A-Z_]+)\)', r'.getLongOr(\1, 0)'), (r'\.getFloat\((\"[^\"]*\"|[A-Z_]+)\)', r'.getFloatOr(\1, 0)'),
 (r'\.getDouble\((\"[^\"]*\"|[A-Z_]+)\)', r'.getDoubleOr(\1, 0)'), (r'\.getBoolean\((\"[^\"]*\"|[A-Z_]+)\)', r'.getBooleanOr(\1, false)'), (r'\.getString\((\"[^\"]*\"|[A-Z_]+)\)(?!\.map)', r'.getStringOr(\1, "")'),
 (r'\.getIntArray\((\"[^\"]*\"|[A-Z_]+)\)(?!\.orElse)', r'.getIntArray(\1).orElse(new int[0])'), (r'\.getCompound\(', '.getCompoundOrEmpty('), (r'\.getList\(([^,()]+), [^()]+\)', r'.getListOrEmpty(\1)'), (r'\.getAllKeys\(\)', '.keySet()'),
 (r'\.requires\((\w+) -> \1\.hasPermission\(2\)\)', '.requires(Commands.hasPermission(net.minecraft.commands.CommandPermissionLevels.LEVEL_GAMEMASTERS))'), (r'com\.mojang\.brigadier\.arguments\.(String|Integer|Float|Double)ArgumentType', r'net.minecraft.commands.arguments.\1Argument'), (r'\b(String|Integer|Float|Double)ArgumentType\b', r'\1Argument'), (r'\.hasPermission\(2\)', '.permissions().hasPermission(net.minecraft.server.permissions.Permissions.COMMANDS_GAMEMASTER)'), (r'ServerTickEvents\.END_WORLD_TICK', 'ServerTickEvents.END_LEVEL_TICK'), (r'ServerTickEvents\.START_WORLD_TICK', 'ServerTickEvents.START_LEVEL_TICK'),
 (r'CreativeModeTabEvents\.modifyEntriesEvent', 'CreativeModeTabEvents.modifyOutputEvent'), (r'\.setInvulnerable\(', '.setPermanentlyInvulnerable('), (r'BlockEntityType\.Builder\.of\(', 'net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder.create('), (r'\.build\(null\)', '.build()'),
 (r'Blocks\.(WHITE|ORANGE|MAGENTA|LIGHT_BLUE|YELLOW|LIME|PINK|GRAY|LIGHT_GRAY|CYAN|PURPLE|BLUE|BROWN|GREEN|RED|BLACK)_(WOOL|CARPET|TERRACOTTA|CONCRETE|CONCRETE_POWDER|BED|BANNER|WALL_BANNER|CANDLE|STAINED_GLASS|STAINED_GLASS_PANE|GLAZED_TERRACOTTA)\b',
  lambda m: f"Blocks.{ {'TERRACOTTA': 'DYED_TERRACOTTA', 'CANDLE': 'DYED_CANDLE'}.get(m[2], m[2]) }.pick(net.minecraft.world.item.DyeColor.{m[1]})"),
 (r'BlockSoundSets sound\b', 'ResourceKey<BlockSoundSet> sound'), (r'BlockSoundSets>', 'ResourceKey<BlockSoundSet>>'),
 (r'MobEffects\.MOVEMENT_SLOWDOWN', 'MobEffects.SLOWNESS'), (r'MobEffects\.MOVEMENT_SPEED', 'MobEffects.SPEED'), (r'MobEffects\.DAMAGE_RESISTANCE', 'MobEffects.RESISTANCE'),
 (r'MobEffects\.DAMAGE_BOOST', 'MobEffects.STRENGTH'), (r'MobEffects\.DIG_SPEED', 'MobEffects.HASTE'), (r'MobEffects\.DIG_SLOWDOWN', 'MobEffects.MINING_FATIGUE'), (r'MobEffects\.CONFUSION', 'MobEffects.NAUSEA'), (r'MobEffects\.JUMP(?!_)', 'MobEffects.JUMP_BOOST'),
 (r'\bhurtMarked\b', 'syncVelocity'), (r'\.isClientSide\b(?!\()', '.isClientSide()'), (r'\bMth\.clamp\(', 'Math.clamp('), (r'\.serverLevel\(\)', '.level()'),
 (r'\.playS2C\(\)', '.clientboundPlay()'), (r'\.playC2S\(\)', '.serverboundPlay()'), (r'\.invulnerableTime = (\w+);', r'.damageCooldownTime = \1;'),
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
	for name, full in (('BlockSoundSet', 'net.minecraft.world.level.block.sounds.BlockSoundSet'), ('ServerLevel', 'net.minecraft.server.level.ServerLevel'), ('ResourceKey', 'net.minecraft.resources.ResourceKey')):
		if re.search(r'(?<![\w.])' + name + r'(?!\w)', re.sub(r'(?m)^import .*$', '', s)) and f'import {full};' not in s and not str(f).endswith(name + '.java'):
			s = re.sub(r'(?m)^import ', f'import {full};\nimport ', s, count=1)
	if s != old:
		f.write_text(s); n += 1
print(n, 'berkas diubah')
