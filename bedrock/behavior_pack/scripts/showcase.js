import { system, world, EasingType, EntityDamageCause } from "@minecraft/server";
import { IDS, PARTICLES, SFX } from "./config.js";
import { add, distance, isValid, particle, playLayered, timeline } from "./util.js";

// "Showcase ultimate": satu NPC dapat panggung beberapa detik.
// Kamera pindah ke NPC, efek + sound berlapis + screen shake, lalu kamera kembali.
// Struktur ini sengaja dibuat generik supaya 9 NPC lain tinggal menambah definisi di ULTIMATES.

let running = false;

export function isShowcaseRunning() {
  return running;
}

/** Bekukan musuh selama cutscene supaya pemain tidak dipukul saat kamera dikunci. */
function freezeEnemies(dim, center, ticks) {
  for (const e of dim.getEntities({ location: center, maxDistance: 40, families: ["monster"] })) {
    e.addEffect("slowness", ticks, { amplifier: 255, showParticles: false });
    e.addEffect("weakness", ticks, { amplifier: 255, showParticles: false });
  }
}

function shake(players, intensity, seconds) {
  for (const p of players) {
    try {
      p.runCommand(`camerashake add @s ${intensity} ${seconds} positional`);
    } catch {
      /* abaikan */
    }
  }
}

function hitArea(dim, center, radius, damage, source) {
  for (const e of dim.getEntities({ location: center, maxDistance: radius, families: ["monster"] })) {
    e.applyDamage(damage, { cause: EntityDamageCause.magic, damagingEntity: source });
  }
}

/**
 * Definisi ultimate. Setiap ultimate menerima (caster, target, players) dan
 * mengembalikan daftar langkah [tick, fn] relatif terhadap awal showcase.
 */
export const ULTIMATES = {
  /** Aria: "Hujan Bintang Arkana" */
  aria_starfall(caster, target, players) {
    const dim = caster.dimension;
    const frontOf = (ent, dist, height) => {
      const v = ent.getViewDirection();
      return add(ent.location, { x: v.x * dist, y: height, z: v.z * dist });
    };
    const strikes = [];
    for (let i = 0; i < 7; i++) {
      strikes.push([
        70 + i * 6,
        () => {
          if (!isValid(target)) return;
          const t = target.location;
          const p = {
            x: t.x + (Math.random() - 0.5) * 8,
            y: t.y + 0.2,
            z: t.z + (Math.random() - 0.5) * 8,
          };
          particle(dim, PARTICLES.pillar, p);
          particle(dim, PARTICLES.burst, add(p, { x: 0, y: 1, z: 0 }));
          playLayered(dim, SFX.ultImpact, p, 1.5, 0.8 + Math.random() * 0.4);
          shake(players, 0.35, 0.4);
          hitArea(dim, p, 5, 12, caster);
        },
      ]);
    }

    return [
      // 1. Layar gelap sebentar, lalu kamera menyorot Aria
      [
        0,
        () => {
          for (const p of players) {
            p.camera.fade({
              fadeColor: { red: 0, green: 0, blue: 0 },
              fadeTime: { fadeInTime: 0.3, holdTime: 0.2, fadeOutTime: 0.4 },
            });
          }
        },
      ],
      [
        8,
        () => {
          const camPos = frontOf(caster, 3.5, 1.6);
          for (const p of players) {
            p.camera.setCamera("minecraft:free", {
              location: camPos,
              facingEntity: caster,
              easeOptions: { easeTime: 0.6, easeType: EasingType.InOutSine },
            });
            p.onScreenDisplay.setTitle("§l§dARIA", {
              subtitle: "§5Ultimate: Hujan Bintang Arkana",
              fadeInDuration: 5,
              stayDuration: 40,
              fadeOutDuration: 10,
            });
          }
          playLayered(dim, SFX.ultCharge, caster.location, 2);
          particle(dim, PARTICLES.pillar, caster.location);
        },
      ],
      // 2. Lingkaran sihir raksasa muncul di bawah target
      [
        35,
        () => {
          if (!isValid(target)) return;
          const circle = dim.spawnEntity(IDS.magicCircle, add(target.location, { x: 0, y: 0.1, z: 0 }));
          system.runTimeout(() => {
            if (isValid(circle)) circle.remove();
          }, 100);
          playLayered(dim, SFX.ultCharge, target.location, 2, 0.6);
        },
      ],
      // 3. Kamera mundur ke wide shot dari atas
      [
        45,
        () => {
          if (!isValid(target)) return;
          const t = target.location;
          for (const p of players) {
            p.camera.setCamera("minecraft:free", {
              // Arena tingginya 9 blok (langit-langit di y+9), jadi kamera dijaga di bawahnya
              location: { x: t.x - 7, y: t.y + 6, z: t.z - 7 },
              facingEntity: target,
              easeOptions: { easeTime: 1.0, easeType: EasingType.InOutQuad },
            });
          }
        },
      ],
      // 4. Bintang jatuh bertubi-tubi
      ...strikes,
      // 5. Ledakan terakhir
      [
        120,
        () => {
          if (!isValid(target)) return;
          const t = target.location;
          particle(dim, PARTICLES.vanillaExplosion, t);
          particle(dim, PARTICLES.burst, add(t, { x: 0, y: 1, z: 0 }));
          playLayered(dim, SFX.ultFinal, t, 2);
          shake(players, 0.8, 1.2);
          hitArea(dim, t, 8, 30, caster);
          for (const p of players) {
            p.camera.fade({
              fadeColor: { red: 1, green: 1, blue: 1 },
              fadeTime: { fadeInTime: 0.1, holdTime: 0.1, fadeOutTime: 0.6 },
            });
          }
        },
      ],
      // 6. Kamera kembali ke pemain
      [
        150,
        () => {
          for (const p of players) p.camera.clear();
        },
      ],
    ];
  },
};

export const SHOWCASE_LENGTH_TICKS = 155;

/**
 * Jalankan showcase. Mengembalikan false kalau showcase lain sedang berjalan
 * atau ada entity yang sudah tidak valid.
 * @param {string} ultimateId
 * @param {import("@minecraft/server").Entity} caster
 * @param {import("@minecraft/server").Entity} target
 */
export function runShowcase(ultimateId, caster, target) {
  if (running || !isValid(caster) || !isValid(target)) return false;
  const def = ULTIMATES[ultimateId];
  if (!def) return false;
  const players = world.getPlayers().filter((p) => distance(p.location, caster.location) < 48);
  running = true;
  freezeEnemies(caster.dimension, caster.location, SHOWCASE_LENGTH_TICKS);
  // Pemain kebal selama cutscene (skeleton masih bisa menembak walau di-slow)
  for (const p of players) {
    p.addEffect("resistance", SHOWCASE_LENGTH_TICKS, { amplifier: 255, showParticles: false });
  }
  timeline(system, def(caster, target, players));
  system.runTimeout(() => {
    running = false;
    // Jaring pengaman: pastikan kamera pemain pasti kembali normal
    for (const p of players) {
      try {
        p.camera.clear();
      } catch {
        /* pemain mungkin sudah keluar */
      }
    }
  }, SHOWCASE_LENGTH_TICKS + 5);
  return true;
}
