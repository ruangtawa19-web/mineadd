// Bundel skills3.js (kode skill asli) untuk preview browser. Dipanggil oleh build_preview.py.
import { build } from "esbuild";
import path from "node:path";
import { fileURLToPath } from "node:url";
const here = path.dirname(fileURLToPath(import.meta.url));
const out = await build({
  // skill tambahan + sihir utama + skill kedua + kombo: semua kode asli
  stdin: {
    contents: 'export * from "./skills3.js"; export { SPELLS, SKILLS2, COMBOS, charge } from "./spells.js"; export { invoke } from "./giant.js";',
    resolveDir: path.join(here, "..", "behavior_pack", "scripts"),
  },
  bundle: true,
  write: false,
  format: "iife",
  globalName: "HydraSkills",
  target: "es2020",
  plugins: [{
    name: "preview",
    setup(b) {
      b.onResolve({ filter: /^@minecraft\/server$/ }, () => ({ path: path.join(here, "preview_shim.js") }));
      b.onResolve({ filter: /\/scar\.js$/ }, () => ({ path: path.join(here, "preview_scar.js") }));
    },
  }],
});
process.stdout.write(out.outputFiles[0].text);
