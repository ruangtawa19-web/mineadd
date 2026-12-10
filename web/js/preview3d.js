// Pratinjau 3D model Bedrock memakai bridge-model-viewer (MIT), dimuat hanya saat dibutuhkan.
// Membaca .geo.json + tekstur + .animation.json yang SAMA dengan yang masuk ke game.

let libPromise;
function lib() {
  libPromise ??= import("../vendor/model-viewer.js");
  return libPromise;
}

/**
 * @param {HTMLElement} box  wadah (lebar diambil dari wadah)
 * @param {{geo: object, png: Uint8Array | string, anim?: object, play?: string}} m
 *   png: byte PNG atau data URL
 * @returns {Promise<{play: (name: string) => void, dispose: () => void, animations: string[]}>}
 */
export async function showModel(box, m) {
  const { StandaloneModelViewer } = await lib();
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
    const geo = m.geo?.["minecraft:geometry"]?.[0] ?? m.geo;
    viewer = new StandaloneModelViewer(canvas, geo, url, { width, height, antialias: true });
    await viewer.loadedModel;
  } catch (e) {
    if (typeof m.png !== "string") URL.revokeObjectURL(url);
    throw new Error(`Pratinjau gagal: ${e?.message ?? e}. Browser ini mungkin tidak mendukung WebGL.`);
  }
  const model = viewer.getModel();
  const names = Object.keys(m.anim?.animations ?? {});
  for (const n of names) {
    try {
      model.animator.addAnimation(n, m.anim.animations[n]);
    } catch (e) {
      console.warn("animasi dilewati", n, e);
    }
  }
  viewer.positionCamera(1.6);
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
    },
  };
  if (m.play) api.play(m.play);
  return api;
}
