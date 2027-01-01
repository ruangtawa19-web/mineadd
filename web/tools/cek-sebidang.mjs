import { TEMPLATES, applyTemplate, buildModel, MODEL_DEFAULTS } from "../js/gen/model.js";
// hitung pasangan sisi yang sebidang & saling tumpang (sama arah normal) dalam bone yang sama
function faces(c) {
  const inf = c.inflate || 0;
  const [x, y, z] = c.origin.map((v) => v - inf), [w, h, d] = c.size.map((v) => v + 2 * inf);
  return [
    ["x", -1, x, [y, y + h, z, z + d]], ["x", 1, x + w, [y, y + h, z, z + d]],
    ["y", -1, y, [x, x + w, z, z + d]], ["y", 1, y + h, [x, x + w, z, z + d]],
    ["z", -1, z, [x, x + w, y, y + h]], ["z", 1, z + d, [x, x + w, y, y + h]],
  ];
}
const ov = (a, b) => Math.min(a[1], b[1]) - Math.max(a[0], b[0]) > 0.01 && Math.min(a[3], b[3]) - Math.max(a[2], b[2]) > 0.01;
for (const key of Object.keys(TEMPLATES)) {
  const m = applyTemplate({ ...MODEL_DEFAULTS, id: "t" }, key);
  const geo = JSON.parse(JSON.stringify(buildModel(m).geo ?? buildModel(m).geometry ?? {}));
  const g = geo["minecraft:geometry"]?.[0] ?? geo;
  let n = 0;
  for (const b of g.bones ?? []) {
    const cs = (b.cubes ?? []).filter((c) => c.size[0] && c.size[1] && c.size[2]);
    for (let i = 0; i < cs.length; i++) for (let j = i + 1; j < cs.length; j++)
      for (const fa of faces(cs[i])) for (const fb of faces(cs[j]))
        if (fa[0] === fb[0] && fa[1] === fb[1] && Math.abs(fa[2] - fb[2]) < 0.001 && ov(fa[3], fb[3])) { n++; if (process.env.V === key) console.log(b.name, fa[0], fa[1], JSON.stringify(cs[i]).slice(0,90), "|", JSON.stringify(cs[j]).slice(0,90)); }
  }
  console.log(key.padEnd(14), "sisi sebidang:", n);
}
