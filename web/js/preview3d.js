// Pratinjau 3D model Bedrock memakai bridge-model-viewer (MIT), dimuat hanya saat dibutuhkan.
// Membaca .geo.json + tekstur + .animation.json yang SAMA dengan yang masuk ke game.

let libPromise;
function lib() {
  libPromise ??= import("../vendor/model-viewer.js");
  return libPromise;
}

/**
 * @param {HTMLElement} box  wadah (lebar diambil dari wadah)
 * @param {{geo: object, png: Uint8Array | string, anim?: object, play?: string, particles?: Record<string, {json: object, png: Uint8Array}>}} m
 *   particles: efek partikel yang dipanggil animasi (particle_effects + locator), mis. semburan
 *   png: byte PNG atau data URL
 * @returns {Promise<{play: (name: string) => void, dispose: () => void, animations: string[]}>}
 */
export async function showModel(box, m) {
  const { StandaloneModelViewer, Wintersky } = await lib();
  box.replaceChildren();
  const canvas = document.createElement("canvas");
  canvas.className = "viewer";
  box.append(canvas);
  const url = typeof m.png === "string" ? m.png : URL.createObjectURL(new Blob([m.png], { type: "image/png" }));
  const width = Math.max(240, box.clientWidth || 320);
  const height = Math.round(Math.min(420, width * 0.8));
  let viewer;
  try {
    // viewer butuh satu entri geometry, bukan seluruh file .geo.json
    let geo = m.geo?.["minecraft:geometry"]?.[0] ?? m.geo;
    // bridge-model-viewer menaruh locator di dalam grup pivot tanpa mengurangi pivot (di game locator = koordinat
    // model absolut). Salinan khusus pratinjau: geser locator relatif ke pivot. File game tidak diubah.
    if (geo?.bones?.some((b) => b.locators)) {
      geo = structuredClone(geo);
      for (const b of geo.bones) {
        if (!b.locators) continue;
        const pv = b.pivot ?? [0, 0, 0];
        for (const [k, v] of Object.entries(b.locators)) {
          const p = Array.isArray(v) ? v : v?.offset;
          if (!Array.isArray(p)) continue;
          // Wintersky (mode locator) membalik X & Y arah butiran (konvensi locator Blockbench yang berputar 180° di Z).
          // Locator penampil tidak berputar, jadi diberi putaran Z 180° supaya balikan itu batal.
          b.locators[k] = { offset: [-(p[0] - pv[0]), p[1] - pv[1], p[2] - pv[2]], rotation: [0, 0, Math.PI] };
        }
      }
    }
    viewer = new StandaloneModelViewer(canvas, geo, url, { width, height, antialias: true });
    await viewer.loadedModel;
  } catch (e) {
    if (typeof m.png !== "string") URL.revokeObjectURL(url);
    throw new Error(`Pratinjau gagal: ${e?.message ?? e}. Browser ini mungkin tidak mendukung WebGL.`);
  }
  const model = viewer.getModel();
  const texUrls = [];
  if (Wintersky && m.particles && Object.keys(m.particles).length) {
    const textures = new Map();
    const scene = new Wintersky.Scene({ fetchTexture: (cfg) => textures.get(cfg.particle_texture_path) });
    // model di penampil memakai satuan piksel (16 per blok), partikel Bedrock memakai satuan blok
    scene.global_options.scale = 16;
    scene.global_options.tick_rate = 60;
    viewer.scene.add(scene.space);
    model.animator.setupWintersky(scene);
    for (const [name, p] of Object.entries(m.particles)) {
      const path = p.json?.particle_effect?.description?.basic_render_parameters?.texture ?? "x";
      const url = URL.createObjectURL(new Blob([p.png], { type: "image/png" }));
      texUrls.push(url);
      textures.set(path, url);
      const pj = p.json;
      model.animator.addEmitter(name, pj);
    }
  }
  const names = Object.keys(m.anim?.animations ?? {});
  for (const n of names) {
    try {
      let a = m.anim.animations[n];
      // Animasi jalan yang digerakkan jarak (anim_time_update = q.modified_distance_moved): penampil tidak punya
      // jarak tempuh, jadi waktu dipercepat ~10,5x (≈ mob berjalan normal) supaya langkahnya terlihat.
      if (/modified_distance_moved/.test(a?.anim_time_update ?? "")) a = JSON.parse(JSON.stringify(a).replace(/q(uery)?\.anim_time/g, "(q.anim_time * 10.48)"));
      model.animator.addAnimation(n, a);
    } catch (e) {
      console.warn("animasi dilewati", n, e);
    }
  }
  viewer.positionCamera(1.6);
  // positionCamera mengukur jarak dari lantai, jadi kepala model tinggi terpotong. Diukur ulang dari titik tengahnya.
  const { camera, controls } = viewer, target = controls.target;
  let radius = 0;
  viewer.model.getGroup().traverse((o) => {
    const at = o.geometry?.attributes?.position;
    if (!at) return;
    o.updateWorldMatrix(true, false);
    const p = target.clone();
    for (let i = 0; i < at.count; i++) {
      p.fromBufferAttribute(at, i).applyMatrix4(o.matrixWorld);
      radius = Math.max(radius, p.distanceTo(target));
    }
  });
  const away = (radius / Math.sin((camera.fov * Math.min(1, camera.aspect) * Math.PI) / 360)) * 1.02;
  camera.position.set(0.62, 0.35, 0.9).normalize().multiplyScalar(away).add(target);
  controls.update();
  if (location.hostname === "localhost") /** @type {any} */ (window).__mv = viewer; // untuk tes otomatis
  viewer.requestRendering();
  let current = "";
  const api = {
    animations: names,
    play(name) {
      if (current) model.animator.pause(current);
      current = "";
      if (name && names.includes(name)) {
        model.animator.play(name);
        current = name;
      }
      viewer.requestRendering();
    },
    dispose() {
      viewer.dispose();
      try {
        // lepas konteks WebGL supaya HP tidak kehabisan konteks setelah banyak ganti model
        const r = /** @type {any} */ (viewer).renderer;
        r?.dispose?.();
        r?.forceContextLoss?.();
      } catch {
        /* abaikan */
      }
      canvas.remove();
      if (typeof m.png !== "string") URL.revokeObjectURL(url);
      for (const u of texUrls) URL.revokeObjectURL(u);
    },
  };
  if (m.play) api.play(m.play);
  return api;
}
