// Presentasi: adegan masuk, adegan mati, musik, kabut fase 3, dan arena.
import { system, world } from "@minecraft/server";
import { ACT, CORE_SLOT, HEADS, IDS, PROP, SCALE, SFX } from "./config.js";
import { bodyAct, weakpoints } from "./battle.js";
import { FX, charge } from "./spells.js";
import { headAt, isAlive, localToWorld, playLayered, safe } from "./util.js";

const RANGE = 40 + 16 * SCALE;
const FOG_ID = "mineadd_hydra";

function playersNear(body, r = RANGE) {
  return safe("players", () => body.dimension.getPlayers({ location: body.location, maxDistance: r })) ?? [];
}

function cmd(entity, text) {
  try {
    entity.runCommand(text);
  } catch {
    // perintah gagal (misal pemain keluar): abaikan
  }
}

const fmt = (p) => `${p.x.toFixed(1)} ${p.y.toFixed(1)} ${p.z.toFixed(1)}`;

// ---------------------------------------------------------------- adegan masuk

/** Kamera menyorot dari depan bawah, 7 kepala bangkit satu per satu, lalu nama bos muncul (sekitar 8 detik). */
export function intro(h) {
  const body = h.body;
  const players = playersNear(body);
  if (players.length === 0) return 0;
  const yaw = body.getRotation().y;
  const at = (x, y, z) => localToWorld(body.location, yaw, { x: x * SCALE, y: y * SCALE, z: z * SCALE });
  const lookBody = at(0, 4, 0);
  const lookHeads = at(0, 9, 3);
  for (const p of players) {
    cmd(p, "inputpermission set @s movement disabled");
    cmd(p, "inputpermission set @s camera disabled");
    cmd(p, `camera @s set minecraft:free pos ${fmt(at(0, 1.2, 16))} facing ${fmt(lookBody)}`);
    cmd(p, `camera @s set minecraft:free ease 5 in_out_sine pos ${fmt(at(7, 6, 15))} facing ${fmt(lookHeads)}`);
  }
  // kepala bangkit satu per satu
  for (let s = 0; s < 7; s++) {
    system.runTimeout(() => {
      const head = h.heads[s];
      if (!isAlive(head) || !head) return;
      safe("intro cast", () => head.setProperty(PROP.cast, true));
      safe("intro fx", () => charge({ hydra: h, head, slot: s, target: undefined, enemies: [], power: 1 }));
      playLayered(body.dimension, SFX.charge[s], headAt(head), 4, 0.8);
      system.runTimeout(() => isAlive(head) && safe("intro off", () => head.setProperty(PROP.cast, false)), 24);
    }, 20 + s * 12);
  }
  system.runTimeout(() => {
    if (!isAlive(body)) return;
    bodyAct(h, ACT.roar, 40);
    playLayered(body.dimension, SFX.ultimate, body.location, 6, 0.6);
    for (const p of players) {
      cmd(p, "title @s times 10 60 20");
      cmd(p, "title @s subtitle §dSang Tujuh Kepala");
      cmd(p, "title @s title §5§lHYDRA");
      cmd(p, "camerashake add @s 0.8 2 rotational");
    }
  }, 110);
  system.runTimeout(() => {
    for (const p of players) {
      if (!p.isValid) continue;
      cmd(p, "camera @s clear");
      cmd(p, "inputpermission set @s movement enabled");
      cmd(p, "inputpermission set @s camera enabled");
    }
    music(body, true);
  }, 170);
  return 175;
}

/** Musik bos memakai lagu pertarungan ender dragon (vanilla). */
export function music(body, on) {
  for (const p of playersNear(body)) cmd(p, on ? "music play music.game.endboss 0.9 2 loop" : "music stop 4");
}

export function phaseShow(h, phase) {
  const body = h.body;
  bodyAct(h, ACT.roar, 36);
  playLayered(body.dimension, phase === 3 ? SFX.coreExposed : SFX.ultimate, body.location, 6, 0.6);
  const text = phase === 2 ? ["§c§lHYDRA MENGAMUK", "§fKepala-kepalanya mulai bekerja sama"] : ["§5§lKEGELAPAN UMBRA", "§fKepala Abadi terbuka. Ini kesempatanmu."];
  for (const p of playersNear(body)) {
    cmd(p, "title @s times 5 50 15");
    cmd(p, `title @s subtitle ${text[1]}`);
    cmd(p, `title @s title ${text[0]}`);
    cmd(p, "camerashake add @s 0.6 1.5 rotational");
    if (phase === 3) cmd(p, `fog @s push minecraft:fog_the_end ${FOG_ID}`);
  }
}

function clearFog(body) {
  for (const p of playersNear(body, RANGE + 40)) cmd(p, `fog @s remove ${FOG_ID}`);
}

// ---------------------------------------------------------------- adegan mati

/** Kepala yang tersisa tumbang satu per satu, tubuh ambruk, baru mati. Mengembalikan lama adegan (tick). */
export function deathShow(h, onDone) {
  const body = h.body;
  const dim = body.dimension;
  h.dying = true;
  for (const [id, info] of weakpoints) {
    if (info.bodyId !== body.id) continue;
    weakpoints.delete(id);
    safe("wp", () => world.getEntity(id)?.remove());
  }
  bodyAct(h, ACT.collapse, 400);
  playLayered(dim, SFX.death, body.location, 6, 0.7);
  const alive = h.heads.map((x, i) => ({ x, i })).filter(({ x, i }) => isAlive(x) && i !== CORE_SLOT);
  alive.forEach(({ x: head, i }, k) => {
    system.runTimeout(() => {
      if (!isAlive(head) || !head) return;
      safe("fall", () => head.setProperty(PROP.dive, true));
      playLayered(dim, ["mob.enderdragon.hit", "mob.ravager.hurt"], headAt(head), 4, 0.6 + k * 0.05);
      system.runTimeout(() => {
        if (!isAlive(head) || !head) return;
        FX.sever(dim, { x: headAt(head).x, y: headAt(head).y + 0.6 * SCALE, z: headAt(head).z }, i);
        safe("rm head", () => head.remove());
      }, 30);
    }, 10 + k * 14);
  });
  const total = 10 + alive.length * 14 + 50;
  system.runTimeout(() => {
    const loc = isAlive(body) ? { ...body.location } : undefined;
    if (loc) FX.death(dim, loc);
    for (const p of loc ? playersNear(body, RANGE + 40) : []) {
      cmd(p, "title @s times 10 70 20");
      cmd(p, "title @s subtitle §7Tujuh kepala telah tumbang");
      cmd(p, "title @s title §6§lHYDRA TUMBANG");
    }
    if (isAlive(body)) {
      music(body, false);
      clearFog(body);
    }
    onDone();
  }, total);
  return total;
}

// ---------------------------------------------------------------- arena

/**
 * /scriptevent mineadd:hydra_arena  (butuh cheat aktif)
 * Membangun lantai bundar, membersihkan udara di atasnya, 8 pilar dengan scaffolding untuk naik,
 * lampu di lantai, lalu memanggil Hydra di tengah. Dikerjakan bertahap supaya tidak bikin game macet.
 */
export function buildArena(player) {
  const dim = player.dimension;
  const c = { x: Math.floor(player.location.x), y: Math.floor(player.location.y), z: Math.floor(player.location.z) };
  const R = Math.min(96, Math.round(14 * SCALE));
  const H = Math.min(80, Math.round(13 * SCALE));
  /** @type {string[]} */
  const jobs = [];
  for (let dz = -R; dz <= R; dz++) {
    const w = Math.floor(Math.sqrt(R * R - dz * dz));
    const z = c.z + dz;
    jobs.push(`fill ${c.x - w} ${c.y} ${z} ${c.x + w} ${c.y + H} ${z} air`);
    jobs.push(`fill ${c.x - w} ${c.y - 1} ${z} ${c.x + w} ${c.y - 1} ${z} polished_deepslate`);
    // tepi arena: dinding rendah
    jobs.push(`fill ${c.x - w} ${c.y} ${z} ${c.x - w} ${c.y + 2} ${z} deepslate_bricks`);
    jobs.push(`fill ${c.x + w} ${c.y} ${z} ${c.x + w} ${c.y + 2} ${z} deepslate_bricks`);
  }
  for (let k = 0; k < 24; k++) {
    const a = (k / 24) * Math.PI * 2;
    const r = k % 2 ? R * 0.45 : R * 0.75;
    jobs.push(`setblock ${Math.round(c.x + Math.cos(a) * r)} ${c.y - 1} ${Math.round(c.z + Math.sin(a) * r)} shroomlight`);
  }
  const ph = Math.min(30, Math.round(5 * SCALE));
  for (let k = 0; k < 8; k++) {
    const a = (k / 8) * Math.PI * 2 + Math.PI / 8;
    const px = Math.round(c.x + Math.cos(a) * (R - 10));
    const pz = Math.round(c.z + Math.sin(a) * (R - 10));
    jobs.push(`fill ${px - 2} ${c.y} ${pz - 2} ${px + 2} ${c.y + ph} ${pz + 2} deepslate_bricks`);
    jobs.push(`fill ${px - 3} ${c.y + ph + 1} ${pz - 3} ${px + 3} ${c.y + ph + 1} ${pz + 3} polished_deepslate`);
    jobs.push(`fill ${px + 3} ${c.y} ${pz} ${px + 3} ${c.y + ph} ${pz} scaffolding`);
    jobs.push(`setblock ${px} ${c.y + ph + 2} ${pz} lantern`);
  }
  safe("msg", () => player.sendMessage(`§7Membangun arena (radius ${R}). Tunggu sekitar ${Math.ceil(jobs.length / 6 / 20)} detik...`));
  let failed = 0;
  let i = 0;
  const run = system.runInterval(() => {
    for (let n = 0; n < 6 && i < jobs.length; n++, i++) {
      try {
        dim.runCommand(jobs[i]);
      } catch {
        failed++;
      }
    }
    if (i >= jobs.length) {
      system.clearRun(run);
      if (failed) safe("msg", () => player.sendMessage(`§e${failed} bagian gagal dibangun (chunk belum termuat). Jalankan lagi dari tengah arena.`));
      // muncul agak jauh di depan pemain supaya tidak menimpa pemain
      safe("summon", () => dim.spawnEntity(IDS.body, { x: c.x + 0.5, y: c.y, z: c.z + 0.5 + Math.round(R * 0.4) }));
      safe("msg", () => player.sendMessage("§5Hydra dipanggil."));
    }
  }, 1);
}


