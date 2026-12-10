// Add-on TES: roda sihir transparan + auto target / kunci target, khusus untuk dicoba di HP.
// Bukan sistem sihir final. Efeknya sengaja sederhana (satu sinar warna elemen) supaya yang dites
// cuma 3 hal: roda muncul atau tidak, enak diketuk atau tidak, dan target kena atau tidak.
//
// Kontrol:
//   jongkok + ketuk tongkat  = buka roda 10 slot (ketuk slot = sihir aktif; tengah = Atur isi slot)
//   ketuk tongkat            = rapal sihir aktif ke target
//   pukul musuh pakai tongkat = kunci target (pukul lagi musuh lain = pindah kunci)
//   /scriptevent mineadd:roda       = buka roda tanpa tongkat (cadangan)
//   /scriptevent mineadd:roda polos = buka form yang sama TANPA JSON UI (pembanding)
//   /scriptevent mineadd:kamera off|on = kamera ikut berputar ke target saat kunci/rapal

import { world, system, EntityDamageCause, MolangVariableMap, Player } from "@minecraft/server";
import { ActionFormData, FormCancelationReason } from "@minecraft/server-ui";

// Harus sama dengan MARK10/MARK8/MARK6 di tools/gen_ui.py.
const MARK10 = "§1§0§r";
const MARK8 = "§1§8§r";
const MARK6 = "§1§6§r";

const STAFF = "mineadd:tongkat_tes";
const ICON = (k) => `textures/items/mineadd_${k}`;

const ELEMENTS = [
  { key: "ignis", name: "Api", rgb: [1, 0.45, 0.1] },
  { key: "glacies", name: "Es", rgb: [0.55, 0.85, 1] },
  { key: "fulgur", name: "Petir", rgb: [1, 0.95, 0.3] },
  { key: "venenum", name: "Racun", rgb: [0.4, 1, 0.3] },
  { key: "terra", name: "Bumi", rgb: [0.8, 0.55, 0.25] },
  { key: "aqua", name: "Air", rgb: [0.2, 0.8, 0.9] },
  { key: "umbra", name: "Bayangan", rgb: [0.7, 0.3, 1] },
];
const RANKS = [
  { name: "C", dmg: 6, cost: 10 },
  { name: "B", dmg: 12, cost: 20 },
  { name: "A", dmg: 22, cost: 35 },
  { name: "S", dmg: 40, cost: 60 },
  { name: "SS", dmg: 70, cost: 100 },
];
const NAMES = [
  ["Bola Api", "Semburan Api", "Hujan Meteor", "Matahari Jatuh", "Kiamat Surya"],
  ["Tombak Es", "Duri Es", "Badai Salju", "Zaman Es", "Musim Dingin Abadi"],
  ["Sambaran", "Tombak Petir", "Rantai Petir", "Penghakiman Langit", "Murka Dewa Petir"],
  ["Bola Asam", "Semprotan Racun", "Kabut Racun", "Rawa Maut", "Wabah Hitam"],
  ["Lempar Batu", "Duri Bumi", "Gempa", "Hantaman Gunung", "Runtuhnya Gunung"],
  ["Peluru Air", "Pusaran Air", "Mata Air Penyembuh", "Tsunami", "Banjir Bandang"],
  ["Tombak Bayangan", "Rantai Bayangan", "Langkah Bayangan", "Lubang Hitam", "Gerhana Abadi"],
];
const LEGEND = { name: "Runtuhnya Tujuh Langit", dmg: 200, cost: 100, rgb: [1, 1, 1] };

// Auto target: musuh di dalam kerucut depan layar.
const AIM = { range: 32, halfAngle: 20, lockRange: 48 };
const IGNORE_TYPES = new Set(["minecraft:item", "minecraft:xp_orb", "minecraft:arrow", "minecraft:player", "minecraft:armor_stand"]);

const MANA_MAX = 100;
/** @type {Map<string, { el: number, rank: number, legend: boolean, mana: number, cam: boolean, camToken?: number, lock?: string, busy?: boolean }>} */
const state = new Map();
const st = (p) => {
  let s = state.get(p.id);
  if (!s) state.set(p.id, (s = { el: 0, rank: 0, legend: false, mana: MANA_MAX, cam: true }));
  return s;
};

const activeName = (s) => (s.legend ? LEGEND.name : `${NAMES[s.el][s.rank]} (${RANKS[s.rank].name})`);
const holdsStaff = (p) => p.getComponent("equippable")?.getEquipment("Mainhand")?.typeId === STAFF;

// ---------- Roda ----------
// Roda utama = 10 slot loadout (sihir pilihan pemain). Tengah = Atur: pilih slot, lalu elemen, lalu kelas.
// Satu sihir disimpan sebagai angka: 0..34 = elemen*5 + kelas, 35 = Legenda.

const LOADOUT_KEY = "mineadd:tes_loadout";
const DEFAULT_LOADOUT = [0, 5, 10, 15, 20, 25, 30, 2, 8, 35];

/** @param {import("@minecraft/server").Player} p */
function loadout(p) {
  try {
    const v = JSON.parse(String(p.getDynamicProperty(LOADOUT_KEY) ?? ""));
    if (Array.isArray(v) && v.length === 10) return v;
  } catch {}
  return [...DEFAULT_LOADOUT];
}

const spellName = (id) => (id === 35 ? LEGEND.name : NAMES[Math.floor(id / 5)][id % 5]);
const spellShort = (id) => (id === 35 ? "Legenda" : `${RANKS[id % 5].name} ${NAMES[Math.floor(id / 5)][id % 5]}`);
const spellIcon = (id) => (id === 35 ? ICON("sp_legend") : ICON(`sp_${ELEMENTS[Math.floor(id / 5)].key}_${id % 5}`));

function setActive(s, id) {
  s.legend = id === 35;
  if (!s.legend) (s.el = Math.floor(id / 5)), (s.rank = id % 5);
}

/** Buka form dan coba ulang kalau ditolak karena layar lain masih terbuka (UserBusy). */
async function show(player, form) {
  for (let i = 0; i < 12; i++) {
    const r = await form.show(player);
    if (!(r.canceled && r.cancelationReason === FormCancelationReason.UserBusy)) return r;
    await system.waitTicks(5);
  }
  player.onScreenDisplay.setActionBar("§cRoda gagal dibuka: layar lain masih terbuka");
  return undefined;
}

function infoText(player) {
  const s = st(player);
  const t = currentTarget(player);
  return `Mana ${Math.floor(s.mana)}  |  ${activeName(s)}\nTarget: ${t ? niceName(t) + (s.lock ? " (terkunci)" : "") : "-"}`;
}

/** Roda 10 slot. Hasil: index slot 0..9, 10 = tombol tengah, undefined = batal. */
async function wheel10(player, title, centerLabel, plain) {
  const lo = loadout(player);
  const f = new ActionFormData().title((plain ? "" : MARK10) + title).body(infoText(player));
  lo.forEach((id) => f.button(spellShort(id), spellIcon(id)));
  f.button(centerLabel, ICON("staff_legenda"));
  const r = await show(player, f);
  return r && !r.canceled ? r.selection : undefined;
}

/** Elemen -> kelas. Hasil: id sihir 0..35 atau undefined. */
async function pickSpell(player, plain) {
  for (;;) {
    const f = new ActionFormData().title((plain ? "" : MARK8) + "Pilih Elemen").body(infoText(player));
    ELEMENTS.forEach((e) => f.button(e.name, ICON("el_" + e.key)));
    f.button("Legenda", ICON("sp_legend"));
    f.button("Batal", ICON("staff_legenda"));
    const r = await show(player, f);
    if (!r || r.canceled || r.selection === undefined || r.selection === 8) return undefined;
    if (r.selection === 7) return 35;
    const el = r.selection;
    const g = new ActionFormData().title((plain ? "" : MARK6) + ELEMENTS[el].name).body(infoText(player));
    RANKS.forEach((k, i) => g.button(`${k.name} ${NAMES[el][i]}`, ICON(`sp_${ELEMENTS[el].key}_${i}`)));
    g.button("Kembali", ICON("el_" + ELEMENTS[el].key));
    const r2 = await show(player, g);
    if (!r2 || r2.canceled || r2.selection === undefined) return undefined;
    if (r2.selection === 5) continue;
    return el * 5 + r2.selection;
  }
}

async function openWheel(player, plain = false) {
  const s = st(player);
  if (s.busy) return;
  s.busy = true;
  try {
    const sel = await wheel10(player, "Roda Sihir", "Atur", plain);
    if (sel === undefined) return;
    if (sel < 10) {
      setActive(s, loadout(player)[sel]);
      return announce(player);
    }
    // Atur: pilih slot yang mau diganti, lalu sihir penggantinya.
    const slot = await wheel10(player, "Ganti slot mana?", "Batal", plain);
    if (slot === undefined || slot === 10) return;
    const id = await pickSpell(player, plain);
    if (id === undefined) return;
    const lo = loadout(player);
    lo[slot] = id;
    player.setDynamicProperty(LOADOUT_KEY, JSON.stringify(lo));
    setActive(s, id);
    player.onScreenDisplay.setActionBar(`§aSlot ${slot + 1} = §f${spellName(id)}`);
    player.playSound("random.orb", { pitch: 1.4 });
  } catch (e) {
    player.onScreenDisplay.setActionBar(`§cError roda: ${e}`);
  } finally {
    s.busy = false;
  }
}

function announce(player) {
  player.onScreenDisplay.setActionBar(`§eSihir aktif: §f${activeName(st(player))}`);
  player.playSound("random.orb", { pitch: 1.4 });
}

// ---------- Target ----------

function niceName(e) {
  return e.nameTag || e.typeId.replace(/^.*:/, "").replace(/_/g, " ");
}

function aimable(e, player) {
  return e.isValid && e.id !== player.id && !IGNORE_TYPES.has(e.typeId) && !!e.getComponent("health");
}

/** Target yang dipakai: kunci (kalau masih hidup & dekat), kalau tidak ada -> musuh paling lurus di depan. */
function currentTarget(player) {
  const s = st(player);
  if (s.lock) {
    const e = world.getEntity(s.lock);
    if (e && e.isValid && e.dimension.id === player.dimension.id && dist(e.location, player.location) <= AIM.lockRange) return e;
    s.lock = undefined;
  }
  return autoTarget(player);
}

function autoTarget(player) {
  const eye = player.getHeadLocation();
  const dir = player.getViewDirection();
  let best, bestScore = Infinity;
  for (const e of player.dimension.getEntities({ location: eye, maxDistance: AIM.range })) {
    if (!aimable(e, player)) continue;
    const c = center(e);
    const v = sub(c, eye);
    const d = len(v);
    if (d < 0.5) continue;
    const ang = (Math.acos(Math.max(-1, Math.min(1, dot(v, dir) / d))) * 180) / Math.PI;
    if (ang > AIM.halfAngle) continue;
    const score = ang + d * 0.35; // lebih lurus & lebih dekat = lebih diutamakan
    if (score < bestScore) (best = e), (bestScore = score);
  }
  return best;
}

function center(e) {
  const h = e.getHeadLocation?.() ?? e.location;
  return { x: e.location.x, y: (e.location.y + h.y) / 2 + 0.2, z: e.location.z };
}

// ---------- Kamera ----------

/** Putar kamera pemain ke target secara halus (5 tick). Posisi & laju tidak diubah. */
function faceTarget(player, target) {
  const s = st(player);
  if (!s.cam || !target?.isValid) return;
  const token = (s.camToken = (s.camToken ?? 0) + 1);
  const steps = 5;
  let i = 0;
  const id = system.runInterval(() => {
    i++;
    if (token !== s.camToken || !player.isValid || !target.isValid || i > steps) return system.clearRun(id);
    const eye = player.getHeadLocation();
    const v = sub(center(target), eye);
    const yawT = (Math.atan2(-v.x, v.z) * 180) / Math.PI;
    const pitchT = (-Math.atan2(v.y, Math.hypot(v.x, v.z)) * 180) / Math.PI;
    const r = player.getRotation();
    const k = 1 / (steps - i + 1); // sisa jarak dibagi sisa langkah = gerak rata
    const dy = ((yawT - r.y + 540) % 360) - 180;
    const yaw = r.y + dy * k;
    const pitch = r.x + (pitchT - r.x) * k;
    try {
      player.teleport(player.location, { rotation: { x: pitch, y: yaw }, keepVelocity: true });
    } catch {}
  }, 1);
}

// ---------- Rapal ----------

function cast(player) {
  const s = st(player);
  const cost = s.legend ? LEGEND.cost : RANKS[s.rank].cost;
  if (s.mana < cost) {
    player.onScreenDisplay.setActionBar(`§cMana kurang (${Math.floor(s.mana)}/${cost})`);
    player.playSound("note.bass", { pitch: 0.6 });
    return;
  }
  s.mana -= cost;
  const rgb = s.legend ? LEGEND.rgb : ELEMENTS[s.el].rgb;
  const dmg = s.legend ? LEGEND.dmg : RANKS[s.rank].dmg;
  const size = s.legend ? 0.9 : 0.25 + s.rank * 0.1;
  const eye = player.getHeadLocation();
  const dir = player.getViewDirection();
  const start = add(eye, mul(dir, 1.2));
  const target = currentTarget(player);
  faceTarget(player, target);

  let end;
  if (target) {
    end = center(target);
  } else {
    const hit = player.dimension.getBlockFromRay(eye, dir, { maxDistance: AIM.range, includeLiquidBlocks: false });
    end = hit ? add(hit.block.location, hit.faceLocation) : add(eye, mul(dir, AIM.range));
  }
  beam(player.dimension, start, end, rgb, size);
  burst(player.dimension, end, rgb, size * 2.2, s.legend ? 60 : 14 + s.rank * 6);
  player.playSound(s.legend ? "mob.enderdragon.growl" : "mob.blaze.shoot", { pitch: 1.2 - s.rank * 0.1 });

  const hitList = target ? [target] : [];
  const radius = s.legend ? 8 : 1.2 + s.rank * 0.6;
  for (const e of player.dimension.getEntities({ location: end, maxDistance: radius })) {
    if (aimable(e, player) && !hitList.includes(e)) hitList.push(e);
  }
  for (const e of hitList) {
    try {
      e.applyDamage(dmg, { cause: EntityDamageCause.magic, damagingEntity: player });
    } catch {}
  }
  player.onScreenDisplay.setActionBar(
    `§f${activeName(s)}  §b${Math.floor(s.mana)} mana  §7→ ${target ? niceName(target) : "lurus"}`
  );
}

function particle(dim, pos, rgb, size, life) {
  const m = new MolangVariableMap();
  m.setColorRGB("variable.color", { red: rgb[0], green: rgb[1], blue: rgb[2] });
  m.setFloat("variable.size", size);
  m.setFloat("variable.life", life);
  try {
    dim.spawnParticle("mineadd:ts_dot", pos, m);
  } catch {}
}

function beam(dim, a, b, rgb, size) {
  const v = sub(b, a);
  const d = len(v);
  const n = Math.min(120, Math.ceil(d * 3));
  for (let i = 0; i <= n; i++) particle(dim, add(a, mul(v, i / n)), rgb, size, 0.4);
}

function burst(dim, p, rgb, size, count) {
  for (let i = 0; i < count; i++) {
    const r = Math.random() * size;
    const a = Math.random() * Math.PI * 2;
    const y = (Math.random() - 0.5) * size;
    particle(dim, { x: p.x + Math.cos(a) * r, y: p.y + y, z: p.z + Math.sin(a) * r }, rgb, size * 0.6, 0.6);
  }
}

// ---------- Event ----------

world.afterEvents.itemUse.subscribe(({ source, itemStack }) => {
  if (itemStack?.typeId !== STAFF) return;
  if (source.isSneaking) openWheel(source);
  else cast(source);
});

// Pukul musuh pakai tongkat = kunci target.
world.afterEvents.entityHitEntity.subscribe(({ damagingEntity, hitEntity: e }) => {
  if (!(damagingEntity instanceof Player) || !holdsStaff(damagingEntity) || !aimable(e, damagingEntity)) return;
  const p = damagingEntity;
  const s = st(p);
  s.lock = e.id;
  p.onScreenDisplay.setActionBar(`§6Target terkunci: §f${niceName(e)}`);
  p.playSound("random.click", { pitch: 1.6 });
  faceTarget(p, e);
});

system.afterEvents.scriptEventReceive.subscribe(({ id, message, sourceEntity }) => {
  if (!(sourceEntity instanceof Player)) return;
  if (id === "mineadd:kamera") {
    st(sourceEntity).cam = message.trim() !== "off";
    sourceEntity.sendMessage(`Kamera ikut target: ${st(sourceEntity).cam ? "ON" : "OFF"}`);
    return;
  }
  if (id !== "mineadd:roda") return;
  openWheel(sourceEntity, message.trim() === "polos");
});

// Beri tongkat saat pertama masuk.
world.afterEvents.playerSpawn.subscribe(({ player, initialSpawn }) => {
  if (!initialSpawn || player.getDynamicProperty("mineadd:tes_roda_diberi")) return;
  player.setDynamicProperty("mineadd:tes_roda_diberi", true);
  system.run(() => player.runCommand(`give @s ${STAFF}`));
  player.sendMessage("§d[Tes Roda]§r Jongkok + ketuk tongkat = roda. Ketuk = rapal. Pukul musuh = kunci target.");
});

// Isi ulang mana + tanda target tiap 0,5 dtk.
system.runInterval(() => {
  for (const p of world.getAllPlayers()) {
    const s = st(p);
    s.mana = Math.min(MANA_MAX, s.mana + 3);
    if (!holdsStaff(p)) continue;
    const t = currentTarget(p);
    if (!t) continue;
    const c = t.location;
    const rgb = s.lock ? [1, 0.85, 0.3] : [1, 1, 1];
    for (let i = 0; i < 12; i++) {
      const a = (i / 12) * Math.PI * 2;
      particle(p.dimension, { x: c.x + Math.cos(a) * 0.9, y: c.y + 0.1, z: c.z + Math.sin(a) * 0.9 }, rgb, 0.18, 0.55);
    }
  }
}, 10);

// ---------- Vektor ----------
const add = (a, b) => ({ x: a.x + b.x, y: a.y + b.y, z: a.z + b.z });
const sub = (a, b) => ({ x: a.x - b.x, y: a.y - b.y, z: a.z - b.z });
const mul = (a, k) => ({ x: a.x * k, y: a.y * k, z: a.z * k });
const dot = (a, b) => a.x * b.x + a.y * b.y + a.z * b.z;
const len = (a) => Math.hypot(a.x, a.y, a.z);
const dist = (a, b) => len(sub(a, b));
