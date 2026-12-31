"""Memindahkan kode tes 1.21.1 ke API gametest 26.4.1. Aman diulang. Jalankan dari folder java/."""
import glob, re
n = 0
for f in glob.glob('src/gametest/java/**/*.java', recursive=True):
	s = old = open(f).read()
	s = s.replace('import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;\n', '')
	s = s.replace('import net.minecraft.gametest.framework.GameTest;', 'import net.fabricmc.fabric.api.gametest.v1.GameTest;')
	s = re.sub(r'import net\.minecraft\.gametest\.framework\.(GameTestGenerator|TestFunction);\n', '', s)
	s = re.sub(r'(class \w+) implements FabricGameTest\b', r'\1', s)
	def attr(m):
		parts = [p.strip() for p in re.split(r',\s*', m[1]) if p.strip()]
		out = []
		for p in parts:
			k, v = [x.strip() for x in p.split('=', 1)]
			if k == 'template': continue
			if k == 'batch':
				k, v = 'environment', 'Cases.BATCH + ' + v
			if k == 'timeoutTicks': k = 'maxTicks'
			if k == 'setupTicks': v = re.sub('L$', '', v)
			out.append(f'{k} = {v}')
		# Batas bawaan yang lama 100 tick, yang baru 20
		if not any(o.startswith('maxTicks') for o in out): out.append('maxTicks = 100')
		return '@GameTest(' + ', '.join(out) + ')'
	s = re.sub(r'@GameTest\(([^()]*)\)', attr, s)
	s = re.sub(r'@GameTestGenerator\n(\s*)public ', r'public static ', s) if '@GameTestGenerator' in s else s
	s = re.sub(r'new TestFunction\(("[^,]*"(?: \+ [^,]+)?), (.*?), EMPTY_STRUCTURE, (\w+), 0, true, ', r'new Cases.Case(\1, \2, \3, ', s)
	s = s.replace('<TestFunction>', '<Cases.Case>').replace('static TestFunction ', 'static Cases.Case ')
	# Layar, kamera, dan alat bantu game bergambar
	s = re.sub(r'\bmc\.screen\b', 'mc.gui.screen()', s)
	s = s.replace('mc.setScreen(', 'mc.gui.setScreen(').replace('mc.getOverlay()', 'mc.gui.overlay()').replace('mc.getToasts()', 'mc.gui.toastManager()')
	s = s.replace('mc.getMainRenderTarget()', 'mc.gameRenderer.mainRenderTarget()')
	s = re.sub(r'mc\.options\.hideGui = ([^;]+?)(?=\)?;|\)$)', r'Rig.hide(\1)', s)
	s = s.replace('mc.options.hideGui', 'mc.gui.hud.isHidden()')
	s = re.sub(r'keyPress\(mc\.getWindow\(\)\.getWindow\(\), key, 0, (.*), 0\)', r'keyPress(mc.getWindow().handle(), \1, new net.minecraft.client.input.KeyEvent(key, key, 0, false))', s)
	s = s.replace('import org.lwjgl.glfw.GLFW;', 'import com.mojang.blaze3d.platform.InputConstants;')
	s = re.sub(r'\bGLFW\.GLFW_KEY_(\w+)', lambda m: 'InputConstants.KEY_' + {'LEFT_ALT': 'LALT', 'GRAVE_ACCENT': 'GRAVE'}.get(m[1], m[1]), s)
	# Aturan world
	names = {'RULE_DAYLIGHT': 'ADVANCE_TIME', 'RULE_DOMOBSPAWNING': 'SPAWN_MOBS', 'RULE_NATURAL_REGENERATION': 'NATURAL_HEALTH_REGENERATION'}
	s = re.sub(r'GameRules rules = new GameRules\(\);\n((?:\s*rules\.getRule\(GameRules\.\w+\)\.set\(false, null\);\n)+)',
		lambda m: 'Rig.off(' + ', '.join('GameRules.' + x for x in re.findall(r'GameRules\.(\w+)', m[1])) + ');\n', s)
	s = re.sub(r'([\w.()]+)\.getGameRules\(\)\.getRule\(([\w.]+)\)\.set\((\w+), ([^;]+)\);', r'\1.getGameRules().set(\2, \3, \4);', s)
	for a, b in names.items(): s = s.replace('GameRules.' + a, 'GameRules.' + b)
	s = re.sub(r'(new LevelSettings\([^,]+, GameType\.\w+, )false, (Difficulty\.\w+), true,\s*(?:new GameRules\(\)|rules), ', r'\1new LevelSettings.DifficultySettings(\2, false, false), true, ', s)
	s = re.sub(r'\.lookupOrThrow\(([\w.]+)\)(\s*)\.getHolderOrThrow\(', r'.lookupOrThrow(\1)\2.getOrThrow(', s)
	s = re.sub(r'([\w.]+(?:\(\)[\w.]*)*)\.setDayTime\((\d+)\)', r'Cases.time(\1, \2)', s)
	s = re.sub(r'\bEntityType\.(?=[A-Z][A-Z_]+\b)', 'EntityTypes.', s)
	s = re.sub(r'(EntityTypes\.\w+)\.create\(([\w.]+(?:\(\))?)\)', r'\1.create(\2, net.minecraft.world.entity.EntitySpawnReason.EVENT)', s)
	s = re.sub(r'(EntityTypes\.\w+)\.create\((helper\.getLevel\(\)|p\.level\(\))\)', r'\1.create(\2, net.minecraft.world.entity.EntitySpawnReason.EVENT)', s)
	s = s.replace('EntitySpawnReason.SPAWN_EGG', 'EntitySpawnReason.SPAWN_ITEM_USE')
	if 'EntityTypes.' in s and 'import net.minecraft.world.entity.EntityTypes;' not in s:
		s = re.sub(r'(package [^;]+;\n\n)', r'\1import net.minecraft.world.entity.EntityTypes;\n', s, count=1)
	if not re.search(r'\bEntityType\b(?!;)', s): s = s.replace('import net.minecraft.world.entity.EntityType;\n', '')
	# Simpan dan muat
	s = re.sub(r'(\w+)\.saveWithoutId\(new CompoundTag\(\)\)', r'Cases.save(\1)', s)
	s = re.sub(r'\b(again|old)\.load\(saved\)', r'Cases.load(\1, saved)', s)
	s = re.sub(r'(\w+)\.withPermission\(2\)', r'\1.withPermission(net.minecraft.server.permissions.LevelBasedPermissionSet.GAMEMASTER)', s)
	s = s.replace('.withPermission(2)', '.withPermission(net.minecraft.server.permissions.LevelBasedPermissionSet.GAMEMASTER)')
	s = re.sub(r'\bbag\.selected = (\d+);', r'bag.setSelectedSlot(\1);', s)
	s = s.replace('getInventory().items.', 'getInventory().getNonEquipmentItems().')
	s = re.sub(r'(\w+)\.getMaxBuildHeight\(\) - 1', r'\1.getMaxY()', s)
	s = re.sub(r'(\w+(?:\.level)?)\.getMaxBuildHeight\(\)', r'(\1.getMaxY() + 1)', s)
	s = re.sub(r'\b(\w+)\.getRecipeManager\(\)', r'\1.recipeAccess()', s) if False else s.replace('getLevel().getRecipeManager()', 'getLevel().recipeAccess()').replace(' level.getRecipeManager()', ' level.recipeAccess()')
	s = s.replace('event.getLocation()', 'event.location()')
	s = re.sub(r'\b(c|chunk|at|from|to|pos|p|center|here)\.(x|z)\b(?!\()', lambda m: m[0] + '()' if m[1] == 'c' else m[0], s) if 'ChunkPos' in s else s
	s = re.sub(r'Screenshot\.grab\((mc\.gameDirectory), ((?:[^,()]|\([^()]*\))+(?:\([^()]*\))?), (mc\.gameRenderer\.mainRenderTarget\(\)),(\s(?!1,))', r'Screenshot.grab(\1, \2, \3, 1,\4', s)
	s = re.sub(r'"gerak-%03d-%s-%02d\.png"\.formatted\(index, name, n\), mc\.gameRenderer\.mainRenderTarget\(\), m', '"gerak-%03d-%s-%02d.png".formatted(index, name, n), mc.gameRenderer.mainRenderTarget(), 1, m', s)
	s = s.replace('Boolean.getBooleanOr(', 'getBooleanOr(').replace('getBooleanOr("mineadd.autopilot", false)', 'Boolean.getBoolean("mineadd.autopilot")').replace('getBooleanOr("mineadd.shadertour", false)', 'Boolean.getBoolean("mineadd.shadertour")')
	s = s.replace('.withPermission(4)', '.withPermission(net.minecraft.server.permissions.LevelBasedPermissionSet.OWNER)')
	s = re.sub(r'\.kill\(\(ServerLevel\) level\(\)\)', '.kill(helper.getLevel())' if '/hydra/HydraTests' in f or '/DungeonTests' in f else '.kill(p.level())', s)
	s = s.replace('streak.hurtOrSimulate()', 'streak.hurt()')
	s = re.sub(r'BuiltInRegistries\.(ITEM|ENTITY_TYPE)\.get\(', r'BuiltInRegistries.\1.getValue(', s)
	s = re.sub(r'(new BlockPos\([^()]*\))\.getCenter\(\)', r'Vec3.atCenterOf(\1)', s)
	s = re.sub(r'(new BlockPos\([^()]*\))\.getBottomCenter\(\)', r'Vec3.atBottomCenterOf(\1)', s)
	s = re.sub(r'mc\.player\.getFieldOfViewModifier\(\)', 'mc.player.getFieldOfViewModifier(true, 1)', s)
	s = re.sub(r'(mouseClicked|mouseReleased)\((?!new )(.+), 0\)(;|\))', lambda m: f'{m[1]}(new net.minecraft.client.input.MouseButtonEvent({m[2]}, new net.minecraft.client.input.MouseButtonInfo(1, 0))' + (', false' if m[1] == 'mouseClicked' else '') + ')' + m[3], s)
	s = re.sub(r'(\w+) (\w+) = helper\.getBlockEntity\((at|new BlockPos\([^()]*\))\)', r'\1 \2 = helper.getBlockEntity(\3, \1.class)', s)
	s = re.sub(r'\b(mid|at)\.(x|z)\b(?!\()', r'\1.\2()', s) if '/MetalTour' in f or '/WorldAutopilot' in f else s
	s = re.sub(r'\b(chunk|level)\.getNoiseBiome\(', lambda m: m[1] + ('.getUncachedBiome(' if m[1] == 'level' else '.getBiome('), s)
	s = s.replace('level.setWeatherParameters(', 'level.getServer().setWeatherParameters(').replace('getBaseHeight(', 'getFirstFreeHeight(')
	s = s.replace('Registries.CONFIGURED_FEATURE).get(', 'Registries.FEATURE).getValue(').replace('Registries.CONFIGURED_FEATURE)', 'Registries.FEATURE)').replace('features.get(id(', 'features.getValue(id(')
	s = s.replace('helper.getLevel().getStructureManager()', 'helper.getLevel().getServer().getStructureTemplateManager()').replace('Registries.STRUCTURE).get(id(', 'Registries.STRUCTURE).getValue(id(')
	s = re.sub(r'biomes\.getOrThrow\((Biomes\.\w+)\)\.getMobSettings\(\)\.getMobs\(MobCategory\.MONSTER\)', r'Cases.spawns(biomes.getOrThrow(\1).value(), MobCategory.MONSTER)', s)
	s = s.replace('biome.getMobSettings().getMobs(net.minecraft.world.entity.MobCategory.MONSTER)', 'Cases.spawns(biome, net.minecraft.world.entity.MobCategory.MONSTER)')
	s = s.replace('s -> s.type == ', 's -> s.value().type() == ').replace('getGrassColorOverride()', 'grassColorOverride()').replace('lookupOrThrow(Registries.BIOME).getOrThrow(PURPLE);', 'lookupOrThrow(Registries.BIOME).getOrThrow(PURPLE).value();').replace('plains.getGenerationSettings()', 'plains.value().getGenerationSettings()')
	s = re.sub(r'recipeAccess\(\)\.byKey\((.*?)\)(\.is(?:Present|Empty)\(\)|;)', r'recipeAccess().byKey(ResourceKey.create(Registries.RECIPE, \1))\2', s) if 'Registries.RECIPE, ' not in s else s
	s = re.sub(r'(r\.value\(\))\.getResultItem\(([\w.]+(?:\(\))?)\)', r'Cases.result(\1, helper.getLevel())', s)
	if 'Rig.' in s and '/test/' not in f and 'import com.mineadd.test.Rig;' not in s:
		s = re.sub(r'(package [^;]+;\n\n)', r'\1import com.mineadd.test.Rig;\n', s, count=1)
	if 'Cases.' in s and '/test/' not in f and 'import com.mineadd.test.Cases;' not in s:
		s = re.sub(r'(package [^;]+;\n\n)', r'\1import com.mineadd.test.Cases;\n', s, count=1)
	if s != old: open(f, 'w').write(s); n += 1
print(n, 'berkas tes diubah')
