// Pratinjau partikel Bedrock memakai Wintersky (MIT): membaca .particle.json yang SAMA dengan yang masuk ke game.
// Satuan = blok. Lantai bergrid 1 blok + boneka sasaran 2 blok supaya ukuran terasa.

let libPromise;
const lib = () => (libPromise ??= import("../vendor/vfx-viewer.js"));

const toUrl = (png) => (typeof png === "string" ? png : URL.createObjectURL(new Blob([png], { type: "image/png" })));

/**
 * Buat panggung 3D. Kembalikan API untuk menambah emitter.
 * @param {HTMLElement} box
 * @param {{height?: number, dummy?: boolean, view?: number}} [opt]
 */
export async function createStage(box, opt = {}) {
  const { Wintersky, THREE, OrbitControls } = await lib();
  box.replaceChildren();
  const width = Math.max(240, box.clientWidth || 320);
  const height = opt.height ?? Math.round(Math.min(420, width * 0.75));
  const renderer = new THREE.WebGLRenderer({ antialias: false, alpha: false });
  renderer.setPixelRatio(Math.min(2, window.devicePixelRatio || 1));
  renderer.setSize(width, height);
  renderer.setClearColor(0x14121c);
  renderer.domElement.className = "viewer";
  box.append(renderer.domElement);

  const scene = new THREE.Scene();
  const camera = new THREE.PerspectiveCamera(60, width / height, 0.05, 500);
  const view = opt.view ?? 8;
  camera.position.set(view * 0.8, view * 0.55, view);
  if (opt.camera) camera.position.set(...opt.camera);
  const controls = new OrbitControls(camera, renderer.domElement);
  controls.target.set(0, 1, 0);
  controls.update();

  // lantai: papan catur 1 blok (gaya Minecraft), 96x96 blok
  const N = 96;
  const cv = document.createElement("canvas");
  cv.width = cv.height = N;
  const g = cv.getContext("2d");
  for (let y = 0; y < N; y++)
    for (let x = 0; x < N; x++) {
      g.fillStyle = (x + y) % 2 ? "#2a2638" : "#332e45";
      if (x === N / 2 || y === N / 2) g.fillStyle = "#4a3f70";
      g.fillRect(x, y, 1, 1);
    }
  const tex = new THREE.CanvasTexture(cv);
  tex.magFilter = THREE.NearestFilter;
  tex.minFilter = THREE.NearestFilter;
  const floor = new THREE.Mesh(new THREE.PlaneGeometry(N, N), new THREE.MeshBasicMaterial({ map: tex }));
  floor.rotation.x = -Math.PI / 2;
  floor.position.set(0.5, 0, 0.5);
  scene.add(floor);
  // boneka sasaran (abu-abu, tinggi pemain) dan perapal (ungu) bila diminta
  const figure = (pos, c1, c2) => {
    const body = new THREE.Mesh(new THREE.BoxGeometry(0.6, 1.4, 0.4), new THREE.MeshBasicMaterial({ color: c1 }));
    body.position.set(pos[0], 0.7, pos[2]);
    const head = new THREE.Mesh(new THREE.BoxGeometry(0.5, 0.5, 0.5), new THREE.MeshBasicMaterial({ color: c2 }));
    head.position.set(pos[0], 1.65, pos[2]);
    scene.add(body, head);
  };
  if (opt.dummy !== false) figure(opt.dummyAt ?? [0, 0, -4], 0x8a8f9a, 0xb0b5c0);
  if (opt.caster) figure([0, 0, 0], 0x6b3fb0, 0x9a6fe0);
  if (opt.target) controls.target.set(...opt.target), controls.update();
  const urls = [];
  const textures = new Map(); // path -> url
  const wscene = new Wintersky.Scene({ fetchTexture: (cfg) => textures.get(cfg.particle_texture_path) });
  wscene.global_options.max_emitter_particles = 3000;
  scene.add(wscene.space);
  const emitters = [];

  let raf = 0;
  let last = performance.now();
  const loop = (now) => {
    raf = requestAnimationFrame(loop);
    const dt = Math.min(0.1, (now - last) / 1000);
    last = now;
    for (const e of emitters) e.step(dt);
    wscene.updateFacingRotation(camera);
    renderer.render(scene, camera);
  };
  raf = requestAnimationFrame(loop);

  return {
    THREE,
    scene,
    camera,
    /**
     * Tambah emitter dari JSON partikel Bedrock.
     * @param {object} particle  isi .particle.json
     * @param {Uint8Array|string} png  tekstur pratinjau
     * @param {{pos?: number[], delay?: number, repeat?: number, move?: (t:number)=>number[]}} [o]
     *   repeat: putar ulang tiap N detik (0 = sekali). move: posisi sebagai fungsi waktu (untuk proyektil).
     */
    add(particle, png, o = {}) {
      const path = particle?.particle_effect?.description?.basic_render_parameters?.texture ?? "x";
      const url = toUrl(png);
      if (typeof png !== "string") urls.push(url);
      textures.set(path, url);
      const em = new Wintersky.Emitter(wscene, particle, { loop_mode: "once" });
      // posisi emitter dihitung dari matrixWorld local_space: harus ada di scene graph
      wscene.space.add(em.local_space);
      const pos = o.pos ?? [0, 0, 0];
      let t = -(o.delay ?? 0);
      let started = false;
      let acc = 0;
      const step = 1 / (wscene.global_options.tick_rate || 30);
      const entry = {
        step(dt) {
          t += dt;
          if (t < 0) return;
          const p = o.move ? o.move(t) : pos;
          em.local_space.position.set(p[0], p[1], p[2]);
          em.local_space.updateMatrixWorld(true);
          if (!started) {
            em.start();
            started = true;
          }
          // Wintersky memakai langkah tetap (tick_rate per detik)
          acc += dt;
          while (acc >= step) {
            em.tick();
            acc -= step;
          }
          if (o.repeat && t > o.repeat) {
            t = 0;
            em.stop(true);
            started = false;
            acc = 0;
          }
        },
      };
      emitters.push(entry);
      return em;
    },
    clear() {
      for (const e of [...wscene.emitters]) e.delete();
      emitters.length = 0;
    },
    dispose() {
      cancelAnimationFrame(raf);
      for (const e of [...wscene.emitters]) e.delete();
      controls.dispose();
      renderer.dispose();
      renderer.forceContextLoss?.();
      for (const u of urls) URL.revokeObjectURL(u);
    },
  };
}

/** Kotak warna 16x16 untuk partikel vanilla (pratinjau kira-kira, bukan tekstur Mojang). */
export function flatPng(hex) {
  const c = document.createElement("canvas");
  c.width = c.height = 16;
  const g = c.getContext("2d");
  g.fillStyle = hex;
  g.fillRect(0, 0, 16, 16);
  g.fillStyle = "rgba(255,255,255,.35)";
  g.fillRect(4, 4, 8, 8);
  return c.toDataURL("image/png");
}
