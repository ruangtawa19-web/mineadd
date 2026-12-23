// Pratinjau shader dengan WebGL2. Kode GLSL yang dijalankan SAMA dengan yang masuk ke Minecraft;
// yang diganti hanya nama bawaan OpenGL lama (gl_Vertex dkk.) yang disediakan Iris di game.
import { SHADER_DEFAULTS, SHADOW_DISTANCES, SHADOW_SIZES, resolveIncludes, programSource, settingsGlsl, shaderLibrary, shaderPrograms } from "./gen/shader.js";
import { CAVE, SPAWN, STRIDE, atlas, scene } from "./shader_scene.js";

const FAR = 128, ATTRIBUTES = ["a_pos", "a_uv", "a_light", "a_color", "a_normal", "mc_Entity", "mc_midTexCoord"], SIZES = [3, 2, 2, 4, 3, 1, 2];
const STAGES = { SUN: 4, MOON: 5, STARS: 6 };
/** Sudut kamera dan jam tetap diingat saat formulir digambar ulang. */
const view = { yaw: 0.55, pitch: 0.3, zoom: 27, hour: 9.5, cave: false };

// ---------- matriks (urutan kolom, seperti OpenGL) ----------
const mul = (a, b) => { const o = new Float32Array(16); for (let c = 0; c < 4; c++) for (let r = 0; r < 4; r++) for (let k = 0; k < 4; k++) o[c * 4 + r] += a[k * 4 + r] * b[c * 4 + k]; return o; };
const identity = () => new Float32Array([1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1]);
const move = (x, y, z) => { const m = identity(); m.set([x, y, z], 12); return m; };
const cross = (a, b) => [a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]];
const dot = (a, b) => a[0] * b[0] + a[1] * b[1] + a[2] * b[2];
const unit = (a) => { const l = Math.hypot(...a) || 1; return a.map((v) => v / l); };
/** Kamera di titik nol yang melihat ke arah dir. */
function look(dir) {
  const f = unit(dir), s = unit(cross(f, Math.abs(f[1]) > 0.999 ? [0, 0, 1] : [0, 1, 0])), u = cross(s, f);
  return new Float32Array([s[0], u[0], -f[0], 0, s[1], u[1], -f[1], 0, s[2], u[2], -f[2], 0, 0, 0, 0, 1]);
}
function perspective(fov, aspect, near, far) {
  const f = 1 / Math.tan(fov / 2);
  return new Float32Array([f / aspect, 0, 0, 0, 0, f, 0, 0, 0, 0, (far + near) / (near - far), -1, 0, 0, (2 * far * near) / (near - far), 0]);
}
const ortho = (r, depth) => new Float32Array([1 / r, 0, 0, 0, 0, 1 / r, 0, 0, 0, 0, -1 / depth, 0, 0, 0, 0, 1]);
const transform = (m, [x, y, z]) => [0, 1, 2].map((r) => m[r] * x + m[4 + r] * y + m[8 + r] * z + m[12 + r]);
function invert(m) {
  const a = Array.from({ length: 4 }, (_, r) => [0, 1, 2, 3].map((c) => m[c * 4 + r]).concat([0, 1, 2, 3].map((c) => +(c === r))));
  for (let i = 0; i < 4; i++) {
    let p = i;
    for (let r = i + 1; r < 4; r++) if (Math.abs(a[r][i]) > Math.abs(a[p][i])) p = r;
    [a[i], a[p]] = [a[p], a[i]];
    a[i] = a[i].map((v, _, row) => v / row[i]);
    for (let r = 0; r < 4; r++) if (r !== i) { const k = a[r][i]; a[r] = a[r].map((v, c) => v - k * a[i][c]); }
  }
  return new Float32Array(16).map((_, i) => a[i % 4][4 + (i >> 2)]);
}

// ---------- menerjemahkan GLSL ----------
/** Angka dan warna dijadikan uniform, supaya penggeser terasa langsung tanpa menyusun ulang program. */
const live = (glsl) => glsl.replace(/^#define (\w+) -?\d+\.\d+ \/\/\[.*$/gm, "uniform float $1;").replace(/^const vec3 (\w+) = .*$/gm, "uniform vec3 $1;");
/** Nilai uniform dari settings.glsl yang sama. */
function liveValues(entry) {
  const values = {}, glsl = settingsGlsl(entry);
  for (const [, name, v] of glsl.matchAll(/^#define (\w+) (-?\d+\.\d+) \/\//gm)) values[name] = Number(v);
  for (const [, name, v] of glsl.matchAll(/^const vec3 (\w+) = vec3\((.*)\);$/gm)) values[name] = v.split(",").map(Number);
  return values;
}
/** Bagian yang memaksa program disusun ulang kalau berubah. */
const structure = (entry) => live(settingsGlsl(entry));

const COMPAT = [
  [/gl_TextureMatrix\[\d\]/g, "mat4(1.0)"], [/gl_MultiTexCoord0/g, "vec4(a_uv, 0.0, 1.0)"], [/gl_MultiTexCoord1/g, "vec4(a_light, 0.0, 1.0)"],
  [/gl_ModelViewMatrix/g, "u_modelView"], [/gl_ProjectionMatrix/g, "u_projection"], [/gl_NormalMatrix/g, "mat3(u_modelView)"],
  [/gl_Vertex\b/g, "vec4(a_pos, 1.0)"], [/gl_Normal\b/g, "a_normal"], [/gl_Color\b/g, "a_color"],
];
function translate(source, stage) {
  const head = `#version 300 es\nprecision highp float;\nprecision highp int;\nprecision highp sampler2D;\nprecision highp sampler2DShadow;\n${Object.entries(STAGES).map(([k, v]) => `#define MC_RENDER_STAGE_${k} ${v}\n`).join("")}`;
  if (stage === "fsh") return head + source;
  const inputs = "uniform mat4 u_modelView;\nuniform mat4 u_projection;\nin vec3 a_pos;\nin vec2 a_uv;\nin vec2 a_light;\nin vec4 a_color;\nin vec3 a_normal;\n";
  return head + inputs + COMPAT.reduce((s, [from, to]) => s.replace(from, to), source);
}

let shared; // geometri dan tekstur cukup dibuat sekali

/**
 * @returns {{canvas, update(entry), draw(seconds), dispose(), view}} view boleh diubah langsung (hour, cave)
 */
export function createShaderPreview(stage, first, { animate = true } = {}) {
  const canvas = document.createElement("canvas");
  canvas.className = "viewer shader";
  const gl = canvas.getContext("webgl2", { antialias: false, alpha: false, preserveDrawingBuffer: true, powerPreference: "high-performance" });
  if (!gl || !gl.getExtension("EXT_color_buffer_float")) throw new Error("Pratinjau butuh WebGL2, yang tidak tersedia di perangkat ini. Shadernya tetap bisa dipasang.");
  stage.replaceChildren(canvas);
  shared ??= { atlas: atlas(), ...scene() };

  // ---------- tekstur dan buffer ----------
  const texture = (internal, format, type, w, h, filter, data = null) => {
    const t = gl.createTexture();
    gl.bindTexture(gl.TEXTURE_2D, t);
    gl.texImage2D(gl.TEXTURE_2D, 0, internal, w, h, 0, format, type, data);
    for (const [k, v] of [[gl.TEXTURE_MIN_FILTER, filter], [gl.TEXTURE_MAG_FILTER, filter], [gl.TEXTURE_WRAP_S, gl.CLAMP_TO_EDGE], [gl.TEXTURE_WRAP_T, gl.CLAMP_TO_EDGE]]) gl.texParameteri(gl.TEXTURE_2D, k, v);
    return t;
  };
  const target = (colors, depth) => {
    const f = gl.createFramebuffer();
    gl.bindFramebuffer(gl.FRAMEBUFFER, f);
    colors.forEach((t, i) => gl.framebufferTexture2D(gl.FRAMEBUFFER, gl.COLOR_ATTACHMENT0 + i, gl.TEXTURE_2D, t, 0));
    if (depth) gl.framebufferTexture2D(gl.FRAMEBUFFER, gl.DEPTH_ATTACHMENT, gl.TEXTURE_2D, depth, 0);
    return f;
  };
  const free = (set) => { for (const v of Object.values(set ?? {})) v instanceof WebGLTexture ? gl.deleteTexture(v) : v instanceof WebGLFramebuffer && gl.deleteFramebuffer(v); };
  const hdr = (w, h) => texture(gl.RGBA16F, gl.RGBA, gl.HALF_FLOAT, w, h, gl.LINEAR);
  const depthMap = (w, h) => texture(gl.DEPTH_COMPONENT24, gl.DEPTH_COMPONENT, gl.UNSIGNED_INT, w, h, gl.NEAREST);
  const { image } = shared.atlas, atlasMap = texture(gl.RGBA8, gl.RGBA, gl.UNSIGNED_BYTE, image.width, image.height, gl.NEAREST, image.data);

  const meshes = {};
  const upload = (name, data) => {
    const vao = gl.createVertexArray();
    gl.bindVertexArray(vao);
    gl.bindBuffer(gl.ARRAY_BUFFER, gl.createBuffer());
    gl.bufferData(gl.ARRAY_BUFFER, data, gl.STATIC_DRAW);
    let offset = 0;
    SIZES.forEach((size, i) => { gl.enableVertexAttribArray(i); gl.vertexAttribPointer(i, size, gl.FLOAT, false, STRIDE * 4, offset * 4); offset += size; });
    meshes[name] = { vao, count: data.length / STRIDE };
  };
  for (const [name, data] of Object.entries(shared.mesh)) upload(name, data);
  const corner = (x, y) => [x, y, 0, x, y, ...new Array(STRIDE - 5).fill(0)];
  upload("screen", new Float32Array([...corner(0, 0), ...corner(1, 0), ...corner(1, 1), ...corner(0, 0), ...corner(1, 1), ...corner(0, 1)]));

  // ---------- program ----------
  let entry, programs = {}, built = "", values = {}, size = null, shadow = null, lost = false;
  const WANTED = { shadow: 1, gbuffers_terrain: 1, gbuffers_water: 1, gbuffers_clouds: 1, gbuffers_skybasic: 1, gbuffers_skytextured: 1, deferred: 1, composite: 1, composite1: 1, composite2: 1, composite3: 1, final: 1 };
  function compile() {
    const files = shaderLibrary(entry);
    files["lib/settings.glsl"] = live(files["lib/settings.glsl"]);
    const next = {};
    for (const [name, [source, flags]] of Object.entries(shaderPrograms(entry))) {
      if (!WANTED[name]) continue;
      const p = gl.createProgram();
      const shaders = ["vsh", "fsh"].map((kind) => {
        const s = gl.createShader(kind === "vsh" ? gl.VERTEX_SHADER : gl.FRAGMENT_SHADER);
        gl.shaderSource(s, translate(resolveIncludes(programSource(source, kind, flags), files), kind));
        gl.compileShader(s);
        gl.attachShader(p, s);
        return s;
      });
      ATTRIBUTES.forEach((a, i) => gl.bindAttribLocation(p, i, a));
      gl.linkProgram(p);
      next[name] = { p, shaders };
    }
    // Hasilnya baru ditanyakan setelah semua dikirim, supaya driver bisa menyusunnya bersamaan.
    for (const [name, { p, shaders }] of Object.entries(next)) {
      if (!gl.getProgramParameter(p, gl.LINK_STATUS) && !gl.isContextLost()) throw new Error(`${name}: ${shaders.map((s) => gl.getShaderInfoLog(s)).join("") || gl.getProgramInfoLog(p)}`);
      shaders.forEach((s) => gl.deleteShader(s));
      next[name].uniforms = Array.from({ length: gl.getProgramParameter(p, gl.ACTIVE_UNIFORMS) }, (_, i) => gl.getActiveUniform(p, i)).map((u) => ({ name: u.name, type: u.type, at: gl.getUniformLocation(p, u.name) }));
    }
    for (const { p } of Object.values(programs)) gl.deleteProgram(p);
    programs = next;
  }
  function run(name, mesh, set) {
    const { p, uniforms } = programs[name];
    gl.useProgram(p);
    let unit = 0;
    for (const u of uniforms) {
      const v = set[u.name] ?? 0;
      if (u.type === gl.SAMPLER_2D || u.type === gl.SAMPLER_2D_SHADOW) { gl.activeTexture(gl.TEXTURE0 + unit); gl.bindTexture(gl.TEXTURE_2D, v); gl.uniform1i(u.at, unit++); }
      else if (u.type === gl.FLOAT) gl.uniform1f(u.at, v);
      else if (u.type === gl.FLOAT_VEC3) gl.uniform3fv(u.at, v || [0, 0, 0]);
      else if (u.type === gl.FLOAT_VEC4) gl.uniform4fv(u.at, v || [0, 0, 0, 0]);
      else if (u.type === gl.INT_VEC2) gl.uniform2iv(u.at, v || [0, 0]);
      else if (u.type === gl.FLOAT_MAT4) gl.uniformMatrix4fv(u.at, false, v || identity());
      else gl.uniform1i(u.at, v);
    }
    gl.bindVertexArray(meshes[mesh].vao);
    gl.drawArrays(gl.TRIANGLES, 0, meshes[mesh].count);
  }

  function resize() {
    const w = Math.max(160, Math.round(Math.min(stage.clientWidth || 480, 960) * Math.min(devicePixelRatio || 1, 1.5))), h = Math.round(w * 0.62);
    if (size?.w === w) return;
    free(size);
    canvas.width = w;
    canvas.height = h;
    const bw = w >> 2, bh = h >> 2;
    size = { w, h, bw, bh, a: hdr(w, h), b: hdr(w, h), mask: texture(gl.RGBA8, gl.RGBA, gl.UNSIGNED_BYTE, w, h, gl.NEAREST), depth0: depthMap(w, h), depth1: depthMap(w, h), glow1: hdr(bw, bh), glow2: hdr(bw, bh) };
    Object.assign(size, { opaque: target([size.a, size.mask], size.depth1), sky: target([size.b]), water: target([size.b, size.mask], size.depth0), finish: target([size.a]), bloom1: target([size.glow1]), bloom2: target([size.glow2]) });
  }
  const nearest = (list, v) => list.reduce((a, b) => (Math.abs(b - v) < Math.abs(a - v) ? b : a));
  function resizeShadow() {
    const res = nearest(SHADOW_SIZES, entry.shadowRes);
    if (shadow?.res === res) return;
    free(shadow);
    const map = () => {
      const t = texture(gl.DEPTH_COMPONENT24, gl.DEPTH_COMPONENT, gl.UNSIGNED_INT, res, res, gl.LINEAR);
      gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_COMPARE_MODE, gl.COMPARE_REF_TO_TEXTURE);
      return t;
    };
    shadow = { res, all: map(), solid: map(), color: texture(gl.RGBA8, gl.RGBA, gl.UNSIGNED_BYTE, res, res, gl.NEAREST) };
    Object.assign(shadow, { solidTarget: target([shadow.color], shadow.solid), allTarget: target([shadow.color], shadow.all) });
  }
  const copyDepth = (from, to, w, h) => {
    gl.bindFramebuffer(gl.READ_FRAMEBUFFER, from);
    gl.bindFramebuffer(gl.DRAW_FRAMEBUFFER, to);
    gl.blitFramebuffer(0, 0, w, h, 0, 0, w, h, gl.DEPTH_BUFFER_BIT, gl.NEAREST);
    gl.bindFramebuffer(gl.FRAMEBUFFER, to);
  };

  function draw(time) {
    if (lost || !entry) return;
    resize();
    resizeShadow();
    const dir = [Math.sin(view.yaw) * Math.cos(view.pitch), -Math.sin(view.pitch), Math.cos(view.yaw) * Math.cos(view.pitch)];
    const back = (far) => SPAWN.map((v, i) => Math.max(v - dir[i] * far, i === 1 ? 10.6 : -Infinity));
    let zoom = 0;
    // Mundur sampai jarak yang diminta, atau sampai hampir menabrak bukit.
    while (zoom < view.zoom && !shared.blocked(...back(zoom + 1))) zoom += 0.5;
    const camera = view.cave ? CAVE : back(zoom);
    const angle = ((view.hour - 6) / 12) * Math.PI, tilt = (-25 * Math.PI) / 180;
    const sun = [Math.cos(angle), Math.sin(angle) * Math.cos(tilt), -Math.sin(angle) * Math.sin(tilt)], light = sun[1] > 0 ? sun : sun.map((v) => -v);
    const modelView = look(dir), projection = perspective(1.15, size.w / size.h, 0.1, FAR * 4), world = mul(modelView, move(...camera.map((v) => -v)));
    const distance = nearest(SHADOW_DISTANCES, entry.shadowDistance), shadowView = look(light.map((v) => -v)), shadowProjection = ortho(distance, 160);
    const viewer = (v) => transform(modelView, v).map((c) => c * 100);
    const set = {
      ...values, gtexture: atlasMap, alphaTestRef: 0.1, frameTimeCounter: time, cameraPosition: camera, viewWidth: size.w, viewHeight: size.h, far: FAR, hasSkylight: 1,
      gbufferModelView: modelView, gbufferModelViewInverse: invert(modelView), gbufferProjection: projection, gbufferProjectionInverse: invert(projection),
      shadowModelView: shadowView, shadowModelViewInverse: invert(shadowView), shadowProjection, sunPosition: viewer(sun), shadowLightPosition: viewer(light),
      eyeBrightnessSmooth: view.cave ? [160, 60] : [0, 240], u_modelView: world, u_projection: projection,
      shadowtex0: shadow.all, shadowtex1: shadow.solid, shadowcolor0: shadow.color, depthtex0: size.depth1, depthtex1: size.depth1, colortex3: size.mask,
    };
    gl.enable(gl.DEPTH_TEST);
    gl.depthFunc(gl.LEQUAL);
    gl.disable(gl.BLEND);
    gl.disable(gl.CULL_FACE);
    if (programs.shadow) {
      const s = { ...set, u_modelView: mul(shadowView, move(...camera.map((v) => -v))), u_projection: shadowProjection };
      gl.viewport(0, 0, shadow.res, shadow.res);
      gl.bindFramebuffer(gl.FRAMEBUFFER, shadow.solidTarget);
      gl.clear(gl.DEPTH_BUFFER_BIT);
      run("shadow", "solid", s);
      copyDepth(shadow.solidTarget, shadow.allTarget, shadow.res, shadow.res);
      run("shadow", "glassy", s);
    }
    gl.viewport(0, 0, size.w, size.h);
    gl.bindFramebuffer(gl.FRAMEBUFFER, size.opaque);
    gl.drawBuffers([gl.COLOR_ATTACHMENT0, gl.COLOR_ATTACHMENT1]);
    gl.clear(gl.DEPTH_BUFFER_BIT);
    gl.clearBufferfv(gl.COLOR, 0, [0, 0, 0, 1]);
    gl.clearBufferfv(gl.COLOR, 1, [0, 0, 0, 0]);
    gl.drawBuffers([gl.COLOR_ATTACHMENT0, gl.NONE]);
    // Matahari, bulan, dan bintang dulu, tanpa mengisi kedalaman.
    gl.disable(gl.DEPTH_TEST);
    gl.enable(gl.BLEND);
    gl.blendFunc(gl.SRC_ALPHA, gl.ONE);
    if (sun[1] < -0.05) { const spin = look([Math.cos(angle), 0.3, Math.sin(angle)]); run("gbuffers_skybasic", "stars", { ...set, renderStage: STAGES.STARS, u_modelView: mul(modelView, spin) }); }
    for (const [name, d] of [["sun", sun], ["moon", sun.map((v) => -v)]]) run("gbuffers_skytextured", name, { ...set, renderStage: STAGES[name.toUpperCase()], u_modelView: mul(modelView, mul(invert(look(d)), move(0, 0, -100))) });
    gl.disable(gl.BLEND);
    gl.enable(gl.DEPTH_TEST);
    gl.drawBuffers([gl.COLOR_ATTACHMENT0, gl.COLOR_ATTACHMENT1]);
    run("gbuffers_terrain", "solid", set);

    const screen = (name, to, extra, w = size.w, h = size.h) => {
      gl.bindFramebuffer(gl.FRAMEBUFFER, to);
      gl.viewport(0, 0, w, h);
      gl.disable(gl.DEPTH_TEST);
      run(name, "screen", { ...set, u_modelView: identity(), u_projection: new Float32Array([2, 0, 0, 0, 0, 2, 0, 0, 0, 0, 1, 0, -1, -1, 0, 1]), ...extra });
    };
    screen("deferred", size.sky, { colortex0: size.a });

    copyDepth(size.opaque, size.water, size.w, size.h);
    gl.enable(gl.DEPTH_TEST);
    // Warna dan tanda air digambar terpisah: di game keduanya sekaligus, tapi WebGL tidak bisa mencampur satu buffer saja.
    gl.drawBuffers([gl.COLOR_ATTACHMENT0, gl.NONE]);
    gl.enable(gl.BLEND);
    gl.blendFunc(gl.SRC_ALPHA, gl.ONE_MINUS_SRC_ALPHA);
    run("gbuffers_water", "glassy", set);
    gl.disable(gl.BLEND);
    gl.drawBuffers([gl.NONE, gl.COLOR_ATTACHMENT1]);
    run("gbuffers_water", "glassy", set);
    gl.drawBuffers([gl.COLOR_ATTACHMENT0, gl.NONE]);
    gl.enable(gl.BLEND);
    run("gbuffers_clouds", "clouds", { ...set, u_modelView: mul(world, move((time * 0.6) % 60, 0, 0)) });
    gl.disable(gl.BLEND);

    set.depthtex0 = size.depth0;
    screen("composite", size.finish, { colortex0: size.b });
    if (programs.composite1) {
      screen("composite1", size.bloom1, { colortex0: size.a }, size.bw, size.bh);
      screen("composite2", size.bloom2, { colortex4: size.glow1 }, size.bw, size.bh);
      screen("composite3", size.bloom1, { colortex4: size.glow2 }, size.bw, size.bh);
    }
    screen("final", null, { colortex0: size.a, colortex4: size.glow1 });
  }

  // ---------- interaksi ----------
  let grab = null, frame = 0, last = 0;
  canvas.addEventListener("pointerdown", (ev) => { grab = [ev.clientX, ev.clientY]; canvas.setPointerCapture(ev.pointerId); });
  canvas.addEventListener("pointermove", (ev) => {
    if (!grab) return;
    view.yaw -= (ev.clientX - grab[0]) * 0.007;
    view.pitch = Math.max(view.cave ? -1.2 : -0.35, Math.min(1.4, view.pitch + (ev.clientY - grab[1]) * 0.007));
    grab = [ev.clientX, ev.clientY];
  });
  for (const type of ["pointerup", "pointercancel"]) canvas.addEventListener(type, () => (grab = null));
  canvas.addEventListener("wheel", (ev) => { ev.preventDefault(); view.zoom = Math.max(6, Math.min(40, view.zoom * (1 + Math.sign(ev.deltaY) * 0.1))); }, { passive: false });
  canvas.addEventListener("webglcontextlost", () => (lost = true));
  const loop = (now) => {
    frame = requestAnimationFrame(loop);
    if (now - last < 30 || !canvas.isConnected || !stage.clientWidth) return;
    last = now;
    draw(now / 1000);
  };

  const api = {
    kind: "shader", canvas, view, draw,
    update(next) {
      entry = { ...SHADER_DEFAULTS, ...next };
      values = liveValues(entry);
      const now = structure(entry);
      if (now !== built) { compile(); built = now; }
    },
    dispose() {
      cancelAnimationFrame(frame);
      gl.getExtension("WEBGL_lose_context")?.loseContext();
      canvas.remove();
    },
  };
  try {
    api.update(first);
  } catch (e) {
    api.dispose();
    throw e;
  }
  if (animate) frame = requestAnimationFrame(loop);
  return api;
}
