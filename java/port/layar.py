"""Penggantian nama mekanis untuk kode layar (src/client), 1.21.1 ke 26.4.1. Aman diulang. Jalankan sesudah ganti.py."""
import pathlib, re
AKAR = pathlib.Path(__file__).parent.parent / 'src/client/java'
TOMBOL = {'GRAVE_ACCENT': 'GRAVE', 'LEFT_ALT': 'LALT', 'RIGHT_ALT': 'RALT'}
G = r'(\b(?:g|graphics)\b)'
GANTI = [
 (G + r'\.drawString\(', r'\1.text('), (G + r'\.drawCenteredString\(', r'\1.centeredText('), (G + r'\.drawWordWrap\(', r'\1.textWithWordWrap('),
 (G + r'\.renderFakeItem\(', r'\1.fakeItem('), (G + r'\.renderItemDecorations\(', r'\1.itemDecorations('), (G + r'\.renderItem\(', r'\1.item('),
 (G + r'\.renderOutline\(', r'\1.outline('), (G + r'\.renderComponentTooltip\(', r'\1.setComponentTooltipForNextFrame('), (G + r'\.renderTooltip\(', r'\1.setTooltipForNextFrame('),
 (G + r'\.pose\(\)\.pushPose\(\)', r'\1.pose().pushMatrix()'), (G + r'\.pose\(\)\.popPose\(\)', r'\1.pose().popMatrix()'),
 # Kedalaman tidak ada lagi di layar: yang digambar belakangan selalu di atas
 (r'\n[ \t]*' + G + r'\.pose\(\)\.translate\(0, 0, \d+\);[^\n]*', ''),
 (G + r'\.pose\(\)\.translate\((.*), 0\);', r'\1.pose().translate(\2);'), (G + r'\.pose\(\)\.scale\((.*), 1\);', r'\1.pose().scale(\2);'),
 (G + r'\.(blitSprite|blit)\((?!GuiPipeline)', r'\1.\2(GuiPipeline.TEXTURED, '),
 (r'GLFW\.GLFW_KEY_UNKNOWN', 'InputConstants.UNKNOWN.getValue()'), (r'GLFW\.GLFW_KEY_(\w+)', lambda m: 'InputConstants.KEY_' + TOMBOL.get(m[1], m[1])),
 (r'GLFW\.GLFW_MOUSE', 'InputConstants.MOUSE'), (r'import org\.lwjgl\.glfw\.GLFW;', 'import com.mojang.blaze3d.platform.InputConstants;'),
 (r'\b(mc|minecraft|client|client\(\)|getInstance\(\))\.setScreen\(', r'\1.gui.setScreen('), (r'(?<!\.)\b(mc|minecraft|client|getInstance\(\)|\.getInstance\(\))\.screen\b(?![(.]v1)', r'\1.gui.screen()'),
 (r'\b(mc|minecraft|client|getInstance\(\))\.options\.hideGui\b', r'\1.gui.hud.isHidden()'), (r'\.gui\.getChat\(\)', '.gui.hud.getChat()'),
 (r'\bScreen\.has(Shift|Control)Down\(\)', r'Minecraft.getInstance().has\1Down()'), (r'\.getTimer\(\)', '.getDeltaTracker()'),
 (r'forUI\((SoundEvents|net\.minecraft\.sounds\.SoundEvents)\.UI_BUTTON_CLICK, 1\)', r'forUI(\1.UI_BUTTON_CLICK, 1, 0.25f)'),
 (r'public boolean mouseClicked\(double (\w+), double (\w+), int button\) \{', r'public boolean mouseClicked(MouseButtonEvent event, boolean twice) {\n\t\tdouble \1 = event.x(), \2 = event.y();'),
 (r'super\.mouseClicked\(\w+, \w+, button\)', 'super.mouseClicked(event, twice)'),
 (r'public boolean mouseDragged\(double (\w+), double (\w+), int button, double', r'public boolean mouseDragged(MouseButtonEvent event, double'),
 (r'public boolean keyPressed\(int key, int scan, int \w+\)', 'public boolean keyPressed(KeyEvent event)'), (r'super\.keyPressed\(key, scan, \w+\)', 'super.keyPressed(event)'),
 (r'\.matches\(key, scan\)', '.matches(event)'),
 (r'(public|protected) void renderBackground\(GuiGraphicsExtractor (\w+), int mouseX, int mouseY, float partial\) \{\n\s*super\.renderBackground\([^\n]*', r'\1 void extractBackground(GuiGraphicsExtractor \2) {\n\t\tint mouseX = \2.mouseX(), mouseY = \2.mouseY();\n\t\tsuper.extractBackground(\2);'),
 (r'protected void renderBg\(GuiGraphicsExtractor (\w+), float partial, int mouseX, int mouseY\) \{', r'public void extractBackground(GuiGraphicsExtractor \1) {\n\t\tsuper.extractBackground(\1);\n\t\tint mouseX = \1.mouseX(), mouseY = \1.mouseY();'),
 (r'protected void renderLabels\(GuiGraphicsExtractor (\w+), int mouseX, int mouseY\)', r'protected void extractLabels(GuiGraphicsExtractor \1)'),
 (r'public void render\(GuiGraphicsExtractor (\w+), int mouseX, int mouseY, float partial\) \{\n\s*super\.render\([^\n]*', r'public void extractRenderState(GuiGraphicsExtractor \1) {\n\t\tint mouseX = \1.mouseX(), mouseY = \1.mouseY();\n\t\tsuper.extractRenderState(\1);'),
 (r'protected void renderWidget\(GuiGraphicsExtractor (\w+), int mouseX, int mouseY, float partial\) \{', r'protected void extractWidgetRenderState(GuiGraphicsExtractor \1) {\n\t\t\tint mouseX = \1.mouseX(), mouseY = \1.mouseY();'),
 (r'\n\t\trenderTooltip\(g, mouseX, mouseY\);', ''),
 (r'getMainCamera\(\)', 'mainCamera()'), (r'(mainCamera\(\)|\bcamera)\.getPosition\(\)', r'\1.position()'), (r'(mainCamera\(\)|\bcamera)\.getBlockPosition\(\)', r'\1.blockPosition()'),
 (r'(mainCamera\(\)|\bcamera)\.get(X|Y)Rot\(\)', lambda m: f'{m[1]}.{m[2].lower()}Rot()'), (r'(mainCamera\(\)|\bcamera)\.getLookVector\(\)', r'\1.forwardVector()'),
 (r'(mainCamera\(\)|\bcamera)\.get(Up|Left)Vector\(\)', lambda m: f'{m[1]}.{m[2].lower()}Vector()'), (r'\.getFluidInCamera\(\)', '.getFogType()'),
 (r'\bLightTexture\.', 'LightCoordsUtil.'), (r'import net\.minecraft\.client\.renderer\.LightTexture;', 'import net.minecraft.util.LightCoordsUtil;'),
 (r'KeyBindingHelper(\.|::)registerKeyBinding', r'KeyMappingHelper\1registerKeyMapping'), (r'client\.keybinding\.v1\.KeyBindingHelper', 'client.keymapping.v1.KeyMappingHelper'),
 (r'\bEntityRendererRegistry\.register', 'EntityRenderers.register'), (r'import net\.fabricmc\.fabric\.api\.client\.rendering\.v1\.EntityRendererRegistry;', 'import net.minecraft.client.renderer.entity.EntityRenderers;'),
 (r'ParticleFactoryRegistry', 'ParticleProviderRegistry'), (r'FabricSpriteProvider', 'FabricSpriteSet'),
]
IMPOR = {'GuiPipeline': 'net.minecraft.client.gui.GuiPipeline', 'MouseButtonEvent': 'net.minecraft.client.input.MouseButtonEvent', 'KeyEvent': 'net.minecraft.client.input.KeyEvent', 'Minecraft': 'net.minecraft.client.Minecraft', 'InputConstants': 'com.mojang.blaze3d.platform.InputConstants'}
def impor(s):
	badan = re.sub(r'^import .*$', '', s, flags=re.M)
	paket = re.search(r'^package .*;\n', s, re.M)
	for k, v in IMPOR.items():
		if re.search(r'(?<![\w.])' + k + r'\b', badan) and f'import {v};' not in s:
			s = s.replace(paket[0] + '\n', paket[0] + '\nimport ' + v + ';\n', 1)
	return s
if __name__ == '__main__':
	n = 0
	for p in AKAR.rglob('*.java'):
		a = s = p.read_text()
		for x, y in GANTI:
			s = re.sub(x, y, s)
		s = impor(s)
		if s != a:
			p.write_text(s); n += 1
	print(n, 'berkas')
