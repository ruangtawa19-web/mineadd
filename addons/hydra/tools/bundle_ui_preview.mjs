// Bundel openSpellUI() asli untuk preview roda sihir. Dipanggil oleh build_ui_preview.py.
import { build } from "esbuild";
import path from "node:path";
import { fileURLToPath } from "node:url";
const here = path.dirname(fileURLToPath(import.meta.url));
const out = await build({
  stdin: { contents: 'export { openSpellUI, STAFFS, SPELL_NAMES, LEGEND } from "./player_magic.js";', resolveDir: path.join(here, "..", "behavior_pack", "scripts") },
  bundle: true, write: false, format: "iife", globalName: "Magic", target: "es2020",
  plugins: [{ name: "preview", setup(b) {
    b.onResolve({ filter: /^@minecraft\/server$/ }, () => ({ path: path.join(here, "preview_shim.js") }));
    b.onResolve({ filter: /\/scar\.js$/ }, () => ({ path: path.join(here, "preview_scar.js") }));
    b.onResolve({ filter: /^@minecraft\/server-ui$/ }, () => ({ path: path.join(here, "preview_ui.js") }));
  } }],
});
process.stdout.write(out.outputFiles[0].text);
