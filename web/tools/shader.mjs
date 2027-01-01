// Menulis semua gaya shader bawaan sebagai .zip siap pakai: node web/tools/shader.mjs <folder>
import { mkdirSync, writeFileSync } from "node:fs";
import { SHADER_PRESETS, applyShaderPreset, shaderFiles } from "../js/gen/shader.js";
import { makeZip } from "../js/zip.js";

const folder = process.argv[2];
if (!folder) throw new Error("Pakai: node web/tools/shader.mjs <folder>");
mkdirSync(folder, { recursive: true });
for (const [id, { label }] of Object.entries(SHADER_PRESETS)) {
  const entry = { id, name: label };
  applyShaderPreset(entry, id);
  writeFileSync(`${folder}/${id}.zip`, makeZip(shaderFiles(entry)));
  console.log(`${id}.zip`);
}
