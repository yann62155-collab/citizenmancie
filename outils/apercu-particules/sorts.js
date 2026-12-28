// Portage JS des effets de Citizen Mancie.
// Sources : client/SpellFx.java, spell/SpellCaster.java, client/SpellGeometryRenderer.java,
// et les classes de particules de Minecraft 1.21.1, Ars Nouveau 5.14 et ParticleStorm 1.6.5.
'use strict';
const TAU = Math.PI * 2, rnd = Math.random;
const gauss = () => { let u = 0; while (!u) u = rnd(); return Math.sqrt(-2 * Math.log(u)) * Math.cos(TAU * rnd()); };
const V = (x, y, z) => [x, y, z];
const add = (a, b) => [a[0] + b[0], a[1] + b[1], a[2] + b[2]];
const off = (a, x, y, z) => [a[0] + x, a[1] + y, a[2] + z];
const sub = (a, b) => [a[0] - b[0], a[1] - b[1], a[2] - b[2]];
const mul = (a, s) => [a[0] * s, a[1] * s, a[2] * s];
const len = a => Math.hypot(a[0], a[1], a[2]);
const norm = a => { const l = len(a); return l < 1e-4 ? [0, 0, 0] : mul(a, 1 / l); };
const mix = (a, b, t) => [a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t, a[2] + (b[2] - a[2]) * t];
const cross = (a, b) => [a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]];
const rgbOf = c => [(c >> 16 & 255) / 255, (c >> 8 & 255) / 255, (c & 255) / 255];

// ---------------------------------------------------------------- monde
const W = {
  parts: [], emitters: [], fx: [], anims: [], beams: [], salvos: [], geo: [], bolts: [], tick: 0,
  caster: null, target: null, level: 1, mode: 'prevu',
  layers: { client: true, storm: true, serveur: true, traces: true },
};
const CUT = 0, BLEND = 1, ADD = 2;
let layer = 'client';

function P(o) {
  const p = Object.assign({
    vx: 0, vy: 0, vz: 0, age: 0, life: 20, fric: 0.98, grav: 0, phys: true, size: 0.1 * (rnd() * 0.5 + 0.5) * 2,
    r: 1, g: 1, b: 1, a: 1, roll: 0, oroll: 0, frames: null, anim: false, mode: CUT, kind: '', dead: false, layer,
  }, o);
  p.ox = p.x; p.oy = p.y; p.oz = p.z;
  p.frame = p.frames[p.anim ? 0 : rnd() * p.frames.length | 0];
  W.parts.push(p);
  return p;
}
// Constructeur Particle(level, x, y, z, dx, dy, dz) de Minecraft : direction aléatoire et petite poussée vers le haut.
function kick(vx, vy, vz) {
  const r = () => (rnd() * 2 - 1) * 0.4;
  const x = vx + r(), y = vy + r(), z = vz + r(), d0 = (rnd() + rnd() + 1) * 0.15, d1 = Math.hypot(x, y, z) || 1;
  return [x / d1 * d0 * 0.4, y / d1 * d0 * 0.4 + 0.1, z / d1 * d0 * 0.4];
}
function move(p) {
  p.x += p.vx; p.z += p.vz;
  const ny = p.y + p.vy;
  if (p.phys && ny < 0 && p.y >= 0) { p.y = 0; p.vy = 0; p.vx *= 0.7; p.vz *= 0.7; } else p.y = ny;
}
function tickPart(p) {
  p.ox = p.x; p.oy = p.y; p.oz = p.z;
  if (p.kind === 'portal') {
    if (p.age++ >= p.life) { p.dead = true; return; }
    const f = p.age / p.life; p.x += p.vx * f; p.y += p.vy * f; p.z += p.vz * f; return;
  }
  if (p.age++ >= p.life) { p.dead = true; return; }
  if (p.kind === 'still') { setFrame(p); return; }
  p.vy -= 0.04 * p.grav;
  move(p);
  p.vx *= p.fric; p.vy *= p.fric; p.vz *= p.fric;
  if (p.anim) setFrame(p);
  switch (p.kind) {
    case 'glow': {
      if (rnd() < 1 / 6) p.age++;
      const c = p.age / p.life;
      p.size = p.size0 * (1 - c); p.a = p.a0 * (1 - c); p.oroll = p.roll; p.roll += 1; break;
    }
    case 'spark': p.a = 1 - p.age / p.life; break;
    case 'fade':
      if (p.age > (p.life / 2 | 0)) {
        p.a = 1 - (p.age - (p.life / 2 | 0)) / p.life;
        if (p.fade) { p.r += (p.fade[0] - p.r) * 0.2; p.g += (p.fade[1] - p.g) * 0.2; p.b += (p.fade[2] - p.b) * 0.2; }
      } break;
    case 'lava': if (rnd() > p.age / p.life) mc('smoke', p.x, p.y, p.z, p.vx, p.vy, p.vz, p.layer); break;
    case 'crit': p.g *= 0.96; p.b *= 0.9; break;
    case 'snow': p.vx *= 0.95; p.vy *= 0.9; p.vz *= 0.95; break;
    case 'storm': stormTick(p); break;
  }
}
function setFrame(p) { p.frame = p.frames[Math.min(p.frames.length - 1, p.age * (p.frames.length - 1) / p.life | 0)]; }
// Taille réellement affichée (getQuadSize) à l'instant partiel t.
function sizeOf(p, t) {
  const f = (p.age + t) / p.life;
  switch (p.kind) {
    case 'flame': return p.size * (1 - f * f * 0.5);
    case 'lava': return p.size * (1 - f * f);
    case 'flash': return 7.1 * Math.sin((p.age + t - 1) * 0.25 * Math.PI);
    case 'portal': return p.size * (1 - (p.age + t) / (p.life * 1.5));
    case 'pop': case 'crit': return p.size * Math.min(1, Math.max(0, f * 32));
    default: return p.size;
  }
}
const alphaOf = (p, t) => p.kind === 'flash' ? 0.6 - (p.age + t - 1) * 0.125 : p.a;

// ---------------------------------------------------------------- particules Minecraft
const seq = (n, a, b) => { const r = [], s = a <= b ? 1 : -1; for (let i = a; i !== b + s; i += s) r.push(n + i); return r; };
const GEN = seq('generic_', 7, 0), GLIT = seq('glitter_', 7, 0), SPK = seq('spark_', 7, 0);
function mc(type, x, y, z, vx = 0, vy = 0, vz = 0, lay = layer) {
  const L = d => 8 / (rnd() * 0.8 + 0.2) * d | 0, base = { x, y, z, layer: lay }, j = () => (rnd() - rnd()) * 0.05;
  let k, c, q;
  switch (type) {
    case 'flame': case 'soul_fire_flame': case 'small_flame':
      k = kick(vx, vy, vz);
      return P({ ...base, x: x + j(), y: y + j(), z: z + j(), vx: k[0] * 0.01 + vx, vy: k[1] * 0.01 + vy, vz: k[2] * 0.01 + vz, fric: 0.96, phys: false,
        life: L(1) + 4, kind: 'flame', frames: [type === 'soul_fire_flame' ? type : 'flame'], size: 0.1 * (rnd() * 0.5 + 0.5) * 2 * (type === 'small_flame' ? 0.5 : 1) });
    case 'lava':
      k = kick(0, 0, 0);
      return P({ ...base, vx: k[0] * 0.8, vy: rnd() * 0.4 + 0.05, vz: k[2] * 0.8, grav: 0.75, fric: 0.999, life: L(2), kind: 'lava', frames: ['lava'],
        size: 0.1 * (rnd() * 0.5 + 0.5) * 2 * (rnd() * 2 + 0.2) });
    case 'flash': return P({ ...base, life: 4, kind: 'flash', mode: BLEND, frames: ['flash'] });
    case 'smoke': case 'large_smoke': {
      const s = type === 'smoke' ? 1 : 2.5; k = kick(0, 0, 0); c = rnd() * 0.3;
      return P({ ...base, vx: k[0] * 0.1 + vx, vy: k[1] * 0.1 + vy, vz: k[2] * 0.1 + vz, fric: 0.96, grav: -0.1, r: c, g: c, b: c, anim: true, frames: GEN, kind: 'pop',
        life: Math.max(1, L(s)), size: 0.1 * (rnd() * 0.5 + 0.5) * 2 * 0.75 * s });
    }
    case 'dust_sang': case 'dust_bleu': case 'dust_rouge': case 'dust_plasma': {
      const d = { dust_sang: [0.55, 0.02, 0.05, 1.2], dust_bleu: [0.25, 0.55, 1, 1.6], dust_rouge: [0.85, 0.05, 0.05, 1.6], dust_plasma: [0.55, 0.3, 1, 1.8] }[type];
      return dust(d, d[3], base, vx, vy, vz);
    }
    case 'end_rod': return P({ ...base, vx, vy, vz, fric: 0.91, grav: 0.0125, phys: false, life: 60 + (rnd() * 12 | 0), kind: 'fade', mode: BLEND, anim: true, frames: GLIT,
      fade: rgbOf(15916745), size: 0.1 * (rnd() * 0.5 + 0.5) * 2 * 0.75 });
    case 'firework': return P({ ...base, vx, vy, vz, fric: 0.91, grav: 0.1, life: 48 + (rnd() * 12 | 0), kind: 'fade', mode: BLEND, anim: true, frames: SPK, a: 0.99,
      size: 0.1 * (rnd() * 0.5 + 0.5) * 2 * 0.75 });
    case 'glow':
      k = kick(0.5 - rnd(), vy, 0.5 - rnd()); c = rnd() < 0.5 ? [0.6, 1, 0.8] : [0.08, 0.4, 0.4]; q = vx === 0 && vz === 0 ? 0.1 : 1;
      return P({ ...base, vx: k[0] * q, vy: k[1] * 0.2, vz: k[2] * q, fric: 0.96, phys: false, r: c[0], g: c[1], b: c[2], life: L(1), mode: BLEND, frames: ['glow'],
        size: 0.1 * (rnd() * 0.5 + 0.5) * 2 * 0.75 });
    case 'electric_spark': return P({ ...base, vx: vx * 0.25, vy: vy * 0.25, vz: vz * 0.25, fric: 0.96, phys: false, g: 0.9, life: 2 + (rnd() * 2 | 0), mode: BLEND, frames: ['glow'],
      size: 0.1 * (rnd() * 0.5 + 0.5) * 2 * 0.75 });
    case 'heart': k = kick(0, 0, 0);
      return P({ ...base, vx: k[0] * 0.01, vy: k[1] * 0.01 + 0.1, vz: k[2] * 0.01, fric: 0.86, phys: false, life: 16, kind: 'pop', frames: ['heart'], size: 0.1 * (rnd() * 0.5 + 0.5) * 2 * 1.5 });
    case 'happy_villager': k = kick(vx, vy, vz);
      return P({ ...base, vx: k[0] * 0.02, vy: k[1] * 0.02, vz: k[2] * 0.02, fric: 0.99, phys: false, life: 20 / (rnd() * 0.8 + 0.2) | 0, frames: ['glint'],
        size: 0.1 * (rnd() * 0.5 + 0.5) * 2 * (rnd() * 0.6 + 0.5) });
    case 'crimson_spore': k = kick(0, 0, 0);
      return P({ ...base, y: y - 0.125, vx: k[0], vy: k[1], vz: k[2], fric: 1, phys: false, r: 0.9, g: 0.4, b: 0.5, life: L(2), frames: ['generic_0'],
        size: 0.1 * (rnd() * 0.5 + 0.5) * 2 * (rnd() * 0.6 + 0.6) });
    case 'snowflake': { const n = () => (rnd() * 2 - 1) * 0.05;
      return P({ ...base, vx: vx + n(), vy: vy + n(), vz: vz + n(), grav: 0.225, fric: 1, r: 0.923, g: 0.964, b: 0.999, life: L(2) + 2, kind: 'snow', anim: true, frames: GEN,
        size: 0.1 * (rnd() * rnd() + 1) }); }
    case 'reverse_portal': c = rnd() * 0.6 + 0.4;
      return P({ ...base, vx, vy, vz, r: c * 0.9, g: c * 0.3, b: c, life: 60 + (rnd() * 2 | 0), kind: 'portal', frames: GEN, size: 0.1 * (rnd() * 0.2 + 0.5) * 1.5 });
    case 'cloud': k = kick(0, 0, 0); c = 1 - rnd() * 0.3;
      return P({ ...base, vx: k[0] * 0.1 + vx, vy: k[1] * 0.1 + vy, vz: k[2] * 0.1 + vz, fric: 0.96, phys: false, r: c, g: c, b: c, mode: BLEND, anim: true, frames: GEN, kind: 'pop',
        life: Math.max(1, (8 / (rnd() * 0.8 + 0.3) | 0) * 2.5 | 0), size: 0.1 * (rnd() * 0.5 + 0.5) * 2 * 1.875 });
    case 'crit': case 'damage_indicator': { const d = type !== 'crit'; k = kick(0, 0, 0); c = rnd() * 0.3 + 0.6;
      return P({ ...base, vx: k[0] * 0.1 + vx * 0.4, vy: k[1] * 0.1 + (vy + (d ? 1 : 0)) * 0.4, vz: k[2] * 0.1 + vz * 0.4, fric: 0.7, grav: 0.5, phys: false, r: c, g: c, b: c, kind: 'crit',
        life: d ? 20 : Math.max(1, 6 / (rnd() * 0.8 + 0.6) | 0), frames: [d ? 'damage' : 'critical_hit'], size: 0.1 * (rnd() * 0.5 + 0.5) * 2 * 0.75 }); }
    case 'explosion': c = rnd() * 0.6 + 0.4;
      return P({ ...base, r: c, g: c, b: c, life: 6 + (rnd() * 4 | 0), kind: 'still', anim: true, frames: seq('explosion_', 0, 15), size: 2 * (1 - vx * 0.5) });
    case 'sonic_boom': c = rnd() * 0.6 + 0.4;
      return P({ ...base, r: c, g: c, b: c, life: 16, kind: 'still', anim: true, frames: seq('sonic_boom_', 0, 15), size: 1.5 });
    case 'sweep_attack': c = rnd() * 0.6 + 0.4;
      return P({ ...base, r: c, g: c, b: c, life: 4, kind: 'still', anim: true, frames: seq('sweep_', 0, 7), size: 1 - vx * 0.5 });
  }
  throw new Error('particule inconnue : ' + type);
}
function dust(c, scale, base, vx, vy, vz) {
  const k = kick(vx, vy, vz), m = rnd() * 0.4 + 0.6, v = () => (rnd() * 0.2 + 0.8) * m;
  return P({ ...base, vx: k[0] * 0.1, vy: k[1] * 0.1, vz: k[2] * 0.1, fric: 0.96, r: c[0] * v(), g: c[1] * v(), b: c[2] * v(), anim: true, frames: GEN, kind: 'pop',
    life: Math.max(1, (8 / (rnd() * 0.8 + 0.2) | 0) * scale | 0), size: 0.1 * (rnd() * 0.5 + 0.5) * 2 * 0.75 * scale });
}

// ---------------------------------------------------------------- ParticleStorm
const hex2 = (h, i) => parseInt(h.substr(i, 2), 16) / 255;
function gradient(g, t) {
  const keys = g.k; let n = keys.length - 1;
  for (let i = 0; i < keys.length; i++) if (keys[i] > t) { n = Math.max(0, i - 1); break; }
  const read = h => W.mode === 'jeu'
    ? [hex2(h, 3), hex2(h, 5), hex2(h, 7), hex2(h, 1)]   // ce que lit ParticleStorm : #AARRGGBB
    : [hex2(h, 1), hex2(h, 3), hex2(h, 5), hex2(h, 7)];  // ce que le mod a écrit : #RRGGBBAA
  const a = read(g.v[n]); if (n === keys.length - 1) return a;
  const b = read(g.v[n + 1]), f = (t - keys[n]) / (keys[n + 1] - keys[n]);
  return a.map((x, i) => x + (b[i] - x) * f);
}
function storm(name, pos) { W.emitters.push({ d: DATA.storm[name], pos, age: 0, live: [], done: false }); }
function tickEmitter(e) {
  const d = e.d;
  if (!e.done) {
    let count = d.num;
    if (d.rate) { const r = d.rate / 20; count = (r | 0) + (rnd() < r % 1 ? 1 : 0); }
    if (d.max) { e.live = e.live.filter(p => !p.dead); count = Math.min(count, d.max - e.live.length); }
    for (let i = 0; i < count; i++) stormSpawn(e);
    if (d.num) e.done = true;
  }
  e.age++;
  return e.age < d.active * 20 && !e.done;
}
function stormSpawn(e) {
  const d = e.d; let pos;
  if (d.shape === 'disc') { const a = rnd() * TAU; pos = [d.offset[0] + d.radius * Math.cos(a), d.offset[1], d.offset[2] + d.radius * Math.sin(a)]; }
  else pos = mul(norm([gauss(), gauss(), gauss()]), d.radius);
  let v = Array.isArray(d.dir) ? norm(d.dir) : norm(pos);
  if (d.dir === 'inwards') v = mul(v, -1);
  v = mul(v, d.speed / 20);
  const r1 = rnd(), r2 = rnd();
  const p = P({ x: e.pos[0] + pos[0], y: e.pos[1] + pos[1], z: e.pos[2] + pos[2], vx: v[0], vy: v[1], vz: v[2], fric: 1, phys: false, layer: 'storm', kind: 'storm', d,
    life: Math.max(1, (d.life[0] + r1 * d.life[1]) * 20 | 0), size0: d.size * (0.6 + r2 * 0.8), roll: d.spin ? rnd() * TAU : 0, frames: [d.tex], mode: d.add ? ADD : BLEND });
  p.oroll = p.roll; stormLook(p); e.live.push(p);
}
function stormLook(p) {
  const f = Math.min(1, p.age / p.life), c = gradient(p.d.grad, f);
  p.size = p.size0 * (1 - f * 0.75); p.r = c[0]; p.g = c[1]; p.b = c[2]; p.a = c[3];
}
function stormTick(p) {
  p.oroll = p.roll; p.roll += p.d.spin / 20 * Math.PI / 180;
  const a = p.d.acc, k = 1 - p.d.drag / 20;
  p.vx = p.vx * k + a[0] / 400; p.vy = p.vy * k + a[1] / 400; p.vz = p.vz * k + a[2] / 400;
  stormLook(p);
}

// ---------------------------------------------------------------- client : SpellFx.java
class Fx {
  constructor(id, origin, dir, end) {
    this.id = id; this.origin = origin; this.dir = dir; this.end = end; this.power = 1 + 0.1 * (W.level - 1); this.age = -1;
    let r = cross(dir, [0, 1, 0]); if (len(r) < 1e-2) r = [1, 0, 0];
    this.right = norm(r); this.up = norm(cross(this.right, dir));
  }
  n(b) { return Math.max(1, Math.round(b * this.power)); }
  caster() { return W.caster.pos; }
  eye() { return off(W.caster.pos, 0, 1.62, 0); }
  chest() { return off(this.caster(), 0, 1.2, 0); }
  hand() { return off(add(add(this.eye(), mul(this.dir, 0.6)), mul(this.right, 0.3)), 0, -0.25, 0); }
  mouth() { return off(add(this.eye(), mul(this.dir, 0.7)), 0, -0.15, 0); }
  at(p, a, r, b = r) { return add(add(p, mul(this.right, Math.cos(a) * r)), mul(this.up, Math.sin(a) * b)); }
  glow(p, rgb, size, a, life, vx = 0, vy = 0, vz = 0) {
    const c = rgbOf(rgb);
    // Ars Nouveau : durée divisée par deux, vitesse doublée.
    P({ x: p[0], y: p[1], z: p[2], vx: vx * 2, vy: vy * 2, vz: vz * 2, phys: false, r: c[0], g: c[1], b: c[2], size, size0: size, a0: a, mode: ADD, kind: 'glow',
      life: Math.max(1, W.mode === 'jeu' ? life * 0.5 | 0 : life), frames: ['particle_glow'] });
  }
  spark(p, rgb, size, life) {
    const c = rgbOf(rgb), n = () => (rnd() * 2 - 1) * 0.01;
    P({ x: p[0], y: p[1], z: p[2], vx: n(), vy: -0.02, vz: n(), phys: false, r: c[0], g: c[1], b: c[2], size, life, mode: ADD, kind: 'spark', frames: seq('sparkle_', 0, 3) });
  }
  mc(type, c, count, spread) {
    for (let i = 0; i < count; i++) mc(type, c[0] + gauss() * spread, c[1] + gauss() * spread * 0.5, c[2] + gauss() * spread, gauss() * 0.02, 0.03, gauss() * 0.02);
  }
  jit(r) { return [gauss() * r * 0.5, gauss() * r * 0.5, gauss() * r * 0.5]; }
  shoot(c, count, rgb, size, speed, life, vary) {
    for (let i = 0; i < count; i++) { const v = mul(norm([gauss(), gauss(), gauss()]), speed * (vary ? rnd() : 1)); this.glow(c, rgb, size, 0.9, life, ...v); }
  }
  burst(c, n, rgb, size, speed) { this.shoot(c, n, rgb, size, speed, 10, true); }
  sphere(c, n, rgb, size, speed) { this.shoot(c, n, rgb, size, speed, 18, false); }
  rise(p, rgb, size, speed) { this.glow(p, rgb, size, 0.85, 20, gauss() * 0.01, speed, gauss() * 0.01); }
  ring(c, r, n, rgb, size, up) {
    if (r <= 0.05) return;
    for (let i = 0; i < n; i++) { const a = TAU * i / n; this.glow(off(c, Math.cos(a) * r, 0, Math.sin(a) * r), rgb, size, 0.9, 6, 0, up, 0); }
  }
  fib(c, r, n, rgb, size) {
    if (r <= 0.05) return;
    const g = Math.PI * (3 - Math.sqrt(5));
    for (let i = 0; i < n; i++) { const y = 1 - i / (n - 1) * 2, q = Math.sqrt(1 - y * y), t = g * i; this.glow(off(c, Math.cos(t) * q * r, y * r, Math.sin(t) * q * r), rgb, size, 0.9, 5); }
  }
  bolt(a, b, core, halo) {
    let prev = a;
    for (let i = 1; i <= 10; i++) {
      let next = mix(a, b, i / 10); if (i < 10) next = add(next, this.jit(0.9));
      const l = len(sub(next, prev));
      for (let d = 0; d < l; d += 0.2) { const p = mix(prev, next, d / l); this.glow(p, core, 0.12, 1, 3); this.glow(p, halo, 0.3, 0.5, 4); }
      prev = next;
    }
    this.mc('electric_spark', b, 6, 0.4);
  }
  tick() { this.age++; return this[this.id.replace(/_dragon_(blanc|noir)$/, '')](this.id.endsWith('blanc')); }

  trait_de_feu() {
    const from = this.hand(), T = 6, a = this.age;
    if (a === 0) storm('pyro_cast', from);
    if (a <= T) {
      const head = mix(from, this.end, a / T), d1 = norm(sub(this.end, from)), l = len(sub(head, from));
      this.burst(head, this.n(10), 16760896, 0.32, 0.04); this.burst(head, this.n(8), 16726528, 0.24, 0.06);
      for (let d = 0; d < l; d += 0.3) { const p = add(from, mul(d1, d)), q = d * 2.2 + a * 0.9; this.glow(this.at(p, q, 0.22), 16755234, 0.14, 0.8, 8); this.glow(this.at(p, q, -0.22), 16722432, 0.14, 0.8, 8); }
      this.mc('flame', head, 4, 0.05);
    }
    if (a === T) {
      storm('pyro_impact', this.end); this.sphere(this.end, this.n(60), 16747034, 0.3, 0.35); this.sphere(this.end, this.n(30), 16769136, 0.22, 0.2);
      this.mc('lava', this.end, 10, 0.2); this.mc('flash', this.end, 1, 0);
    }
    if (a > T) for (let i = 0; i < this.n(3); i++) this.rise(add(this.end, this.jit(0.6)), 16734736, 0.18, 0.06);
    return a < 26;
  }
  embrasement() {
    const c = this.caster(), a = this.age;
    if (a === 0) { storm('pyro_nova', c); this.mc('flash', off(c, 0, 1, 0), 1, 0); }
    if (a <= 10) { const r = 5 * Math.min(1, a / 8); this.ring(off(c, 0, 0.2, 0), r, this.n(56), 16742928, 0.3, 0.06); this.ring(off(c, 0, 0.25, 0), r * 0.8, this.n(40), 16720896, 0.24, 0.04); this.mc('flame', off(c, 0, 0.3, 0), this.n(12), r * 0.5); }
    if (a < 20) for (let i = 0; i < 8; i++) { const q = TAU * i / 8 + a * 0.05, b = off(c, Math.cos(q) * 3.5, a * 0.15, Math.sin(q) * 3.5); this.glow(b, 16738816, 0.35, 0.9, 14); this.glow(off(b, 0, 0.3, 0), 16765024, 0.2, 0.9, 10); }
    for (let i = 0; i < this.n(6); i++) this.rise(off(c, gauss() * 2.5, 0.2, gauss() * 2.5), 16730624, 0.16, 0.08);
    return a < 34;
  }
  peau_de_braise() {
    const c = this.caster(), a = this.age;
    if (a === 0) storm('pyro_aura', c);
    for (let s = 0; s < 2; s++) for (let i = 0; i < this.n(4); i++) { const h = (a * 0.08 + i * 0.25) % 2.2, q = a * 0.45 + i * 1.6 + s * Math.PI; this.glow(off(c, Math.cos(q) * 0.7, h, Math.sin(q) * 0.7), s ? 16764992 : 16742912, 0.2, 0.85, 12); }
    if (a % 3 === 0) this.mc('small_flame', off(c, 0, 1, 0), 4, 0.4);
    return a < 60;
  }
  lumiere_guerisseuse() {
    const c = this.caster(), a = this.age;
    if (a === 0) storm('lumino_heal', c);
    if (a < 12) for (let i = 0; i < this.n(10); i++) this.glow(off(c, gauss() * 0.25, 9 - a * 0.75 + rnd() * 1.5, gauss() * 0.25), 16773808, 0.3, 0.9, 14);
    if (a <= 14) this.ring(off(c, 0, 0.15, 0), 5 * Math.min(1, a / 12), this.n(48), 16769136, 0.22, 0.02);
    this.ring(off(c, 0, 2.35, 0), 0.55, 18, 16774856, 0.14, 0);
    for (let i = 0; i < this.n(5); i++) this.spark(off(c, gauss() * 2.5, rnd() * 0.5, gauss() * 2.5), 16777184, 0.12, 30);
    if (a % 6 === 0) this.mc('heart', off(c, 0, 2, 0), 1, 0.4);
    return a < 40;
  }
  eblouissement() {
    const c = this.chest(), a = this.age;
    if (a === 0) { storm('lumino_flash', c); this.mc('flash', c, 3, 0.5); }
    if (a <= 7) { const r = 6 * a / 7; this.fib(c, r, this.n(90), 16777215, 0.28); this.fib(c, r * 0.85, this.n(50), 16773280, 0.2); }
    if (a < 16) for (let i = 0; i < this.n(8); i++) this.spark(add(c, this.jit(5)), 16777215, 0.15, 20);
    return a < 22;
  }
  revelation() {
    const c = this.caster(), a = this.age;
    if (a === 0) storm('lumino_reveal', c);
    if (a <= 22) { const r = 24 * a / 22, n = Math.min(220, (r * 8 | 0) + 16); this.ring(off(c, 0, 0.3, 0), r, n, 9433343, 0.25, 0); this.ring(off(c, 0, 0.5, 0), r * 0.97, n / 2 | 0, 16769930, 0.18, 0); }
    if (a < 50) { const e = off(c, 0, 3.2, 0); for (let i = 0; i < 24; i++) { const t = TAU * i / 24 + a * 0.12; this.glow(off(e, Math.cos(t) * 1.4, Math.sin(t * 2) * 0.12, Math.sin(t) * 1.4), 10483455, 0.12, 0.9, 4); } this.glow(e, 16777215, 0.6, 0.9, 4); }
    return a < 52;
  }
  drain_de_sang() {
    const to = this.chest(), a = this.age;
    if (a === 0) storm('hemato_drain', this.end);
    if (a < 18) for (let s = 0; s < this.n(10); s++) { const t = rnd(), p = this.at(mix(this.end, to, t), t * 9 + s * 0.7 + a * 0.4, Math.sin(t * Math.PI) * 0.6); this.glow(p, s % 3 ? 11534360 : 3801096, 0.22, 0.9, 10, ...mul(norm(sub(to, p)), 0.25)); }
    if (a >= 10 && a < 26) this.ring(to, 0.8 - (a - 10) * 0.04, 20, 14684208, 0.18, 0);
    if (a === 14) { storm('hemato_absorb', to); this.sphere(to, this.n(24), 16719936, 0.2, 0.08); }
    return a < 28;
  }
  lame_de_sang() {
    const from = this.hand(), T = 6, a = this.age;
    if (a === 0) storm('hemato_cast', from);
    if (a <= T) {
      const head = mix(from, this.end, a / T);
      for (let i = 0; i <= 18; i++) { const q = (-75 + i * 150 / 18) * Math.PI / 180, p = sub(add(add(head, mul(this.right, Math.sin(q) * 1.2)), mul(this.up, (Math.cos(q) - 0.6) * 0.5)), mul(this.dir, Math.cos(q) * 0.4)); this.glow(p, 16715824, 0.26, 0.95, 8); this.glow(sub(p, mul(this.dir, 0.4)), 5898256, 0.2, 0.8, 10); }
    }
    if (a === T) { storm('hemato_slash', this.end); this.sphere(this.end, this.n(40), 12582944, 0.26, 0.3); this.mc('sweep_attack', this.end, 2, 0.3); this.mc('damage_indicator', this.end, 6, 0.3); }
    return a < 18;
  }
  pacte_de_sang() {
    const c = off(this.caster(), 0, 0.12, 0), a = this.age;
    if (a === 0) storm('hemato_pact', c);
    this.ring(c, 2.2, this.n(44), 11534360, 0.22, 0);
    const star = [0, 1, 2, 3, 4].map(i => { const q = -Math.PI / 2 + i * TAU / 5; return off(c, Math.cos(q) * 2.2, 0, Math.sin(q) * 2.2); });
    for (let i = 0; i < 5; i++) for (let t = 0; t <= Math.min(1, a / 12); t += 0.06) this.glow(mix(star[i], star[(i + 2) % 5], t), 14684192, 0.18, 0.9, 4);
    if (a > 10) {
      for (let i = 0; i < this.n(6); i++) { const h = ((a - 10) * 0.12 + i * 0.35) % 2.4, q = a * 0.5 + i * 1.05; this.glow(off(this.caster(), Math.cos(q) * 0.8, h, Math.sin(q) * 0.8), 9043984, 0.24, 0.9, 12); }
      if (a % 2 === 0) this.mc('crimson_spore', off(this.caster(), 0, 1, 0), 6, 0.8);
    }
    return a < 50;
  }
  souffle(blanc) {
    const a = this.age, m = off(add(this.eye(), mul(this.dir, 0.8)), 0, -0.1, 0), d = this.dir;
    if (a === 0) storm(blanc ? 'dragon_blanc_souffle' : 'dragon_noir_souffle', m);
    if (a < 22) {
      const cols = blanc ? [10476543, 16777215, 3832831] : [16719904, 16742912, 4849664], sp = s => off(d, gauss() * s, gauss() * s, gauss() * s);
      for (let i = 0; i < this.n(34); i++) this.glow(m, cols[i % 3], 0.3 + rnd() * 0.25, 0.85, 16, ...mul(norm(sp(0.13)), 0.6 + rnd() * 0.5));
      for (let i = 0; i < this.n(8); i++) { const v = mul(sp(0.15), 0.7); mc(blanc ? 'soul_fire_flame' : 'flame', ...m, ...v); if (blanc) mc('snowflake', ...m, ...v); }
      if (!blanc && a % 3 === 0) this.bolt(m, this.end, 16769248, 16719920);
      if (blanc && a % 4 === 0) for (let i = 0; i < this.n(12); i++) this.spark(add(this.end, this.jit(2.5)), 14677247, 0.18, 26);
    }
    if (a === 10) { storm(blanc ? 'dragon_blanc_impact' : 'dragon_noir_impact', this.end); this.sphere(this.end, this.n(50), blanc ? 12577023 : 16724000, 0.3, 0.3); }
    return a < 30;
  }
  rugissement(blanc) {
    const c = this.caster(), a = this.age, main = blanc ? 10476543 : 16722474, acc = blanc ? 16777215 : 2752512;
    if (a === 0) { storm(blanc ? 'dragon_blanc_rugissement' : 'dragon_noir_rugissement', c); this.mc('sonic_boom', off(c, 0, 1.4, 0), 1, 0); }
    for (let w = 0; w < 3; w++) { const l = a - w * 5; if (l >= 0 && l <= 10) { const r = 0.8 * l; this.ring(off(c, 0, 0.4 + w * 0.5, 0), r, this.n(64), main, 0.32, 0.02); this.ring(off(c, 0, 0.5 + w * 0.5, 0), r * 0.92, this.n(32), acc, 0.22, 0); } }
    if (a < 14) {
      for (let i = 0; i < this.n(10); i++) this.glow(off(c, 0, 1.4, 0), i % 2 ? acc : main, 0.28, 0.9, 14, ...mul(norm([gauss(), 0.2, gauss()]), 0.6));
      this.mc(blanc ? 'snowflake' : 'electric_spark', off(c, 0, 1, 0), blanc ? 10 : 12, 3);
    }
    return a < 32;
  }
  ailes(blanc) {
    const c = this.caster(), a = this.age, fwd = [0, 0, 1], side = norm(cross(fwd, [0, 1, 0])), back = mul(fwd, -0.45), sh = add(off(c, 0, 1.35, 0), back);
    const mem = blanc ? 12577023 : 3801094, edge = blanc ? 16777215 : 16719904;
    if (a === 0) { storm(blanc ? 'dragon_blanc_ailes' : 'dragon_noir_ailes', c); this.ring(off(c, 0, 0.2, 0), 1, this.n(40), edge, 0.3, 0.25); this.mc('cloud', c, 30, 1.5); }
    if (a < 32) {
      const flap = Math.sin(a * 0.55) * 0.7;
      for (const s of [-1, 1]) for (let i = 0; i <= 16; i++) {
        const q = i / 16, bone = add(off(add(sh, mul(side, s * q * 3.4 * Math.cos(flap))), 0, q * 1.7 * Math.sin(flap) + Math.sin(q * Math.PI) * 0.55, 0), mul(back, q * 0.8));
        this.glow(bone, edge, 0.22, 0.95, 3);
        for (let k = 1; k <= ((1 - q) * 5 | 0) + 1; k++) this.glow(add(off(bone, 0, -k * 0.28 * (1.2 - q), 0), mul(back, 0.12 * k)), mem, 0.2, 0.7, 3);
      }
      if (a % 2 === 0) for (let i = 0; i < this.n(4); i++) this.spark(off(add(sh, mul(side, (rnd() - 0.5) * 6)), 0, rnd(), 0), edge, 0.16, 30);
      if (!blanc && a % 6 === 0) { const t = off(c, gauss() * 4, 6, gauss() * 4); this.bolt(t, off(t, gauss(), -6, gauss()), 16777215, 16719920); }
    }
    return a < 34;
  }
  shot(from, to, l, sway) {
    const T = 5; if (l < 0) return;
    if (l === 0) { storm('fury_cast', from); this.burst(from, this.n(16), 9063935, 0.3, 0.12); }
    if (l <= T) {
      const pt = t => add(mix(from, to, t), mul(this.up, Math.sin(t * Math.PI) * sway)), head = pt(l / T), pT = Math.max(0, (l - 1) / T), prev = pt(pT), seg = len(sub(head, prev));
      this.glow(head, 16051967, 0.55, 1, 4); this.glow(head, 9063935, 0.9, 0.7, 5); this.glow(head, 3844351, 1.3, 0.35, 6); this.burst(head, this.n(10), 3844351, 0.22, 0.08);
      for (let d = 0; d < seg; d += 0.25) { const p = mix(prev, head, d / Math.max(0.01, seg)), q = (pT + d) * 14 + this.age; this.glow(p, 9063935, 0.3, 0.85, 10); this.glow(this.at(p, q, 0.3), 3844351, 0.16, 0.9, 12); this.glow(this.at(p, q, -0.3), 16051967, 0.12, 0.9, 8); }
    }
    if (l === T) this.boom(to, 1);
  }
  boom(p, s) {
    storm('fury_impact', p); this.mc('flash', p, 2, 0.2); this.glow(p, 16051967, 2.2 * s, 0.9, 6);
    this.sphere(p, this.n(70 * s | 0), 9063935, 0.35, 0.42 * s); this.sphere(p, this.n(50 * s | 0), 3844351, 0.28, 0.3 * s); this.sphere(p, this.n(25 * s | 0), 16051967, 0.22, 0.18 * s);
    this.ring(off(p, 0, 0.1, 0), 0.6, this.n(40), 3844351, 0.3, 0);
    const n = this.n(40); for (let i = 0; i < n; i++) { const q = TAU * i / n; this.glow(off(p, 0, 0.15, 0), i % 2 ? 3844351 : 9063935, 0.3, 0.9, 14, ...mul([Math.cos(q), 0.05, Math.sin(q)], 0.55 * s)); }
    this.mc('reverse_portal', p, 20, 0.8); this.mc('electric_spark', p, 16, 0.8);
  }
  tir_plasma() {
    this.shot(this.mouth(), this.end, this.age, 0);
    if (this.age > 5 && this.age < 22) for (let i = 0; i < this.n(3); i++) this.rise(add(this.end, this.jit(1.2)), i % 2 ? 3844351 : 9063935, 0.16, 0.05);
    return this.age < 24;
  }
  salve_plasma() {
    const from = this.mouth();
    for (let s = 0; s < 3; s++) this.shot(add(from, mul(this.right, (s - 1) * 0.3)), off(add(this.end, mul(this.right, (s - 1) * 1.2)), 0, s === 1 ? 0.3 : 0, 0), this.age - s * 6, (s - 1) * 0.6);
    if (this.age === 0) for (let i = 0; i < 24; i++) this.glow(this.at(from, TAU * i / 24, 0.6), 9063935, 0.2, 0.9, 12);
    return this.age < 34;
  }
  pique_nocturne() {
    const st = off(this.origin, 0, 1, 0), ar = off(this.end, 0, 1, 0), D = 4, a = this.age;
    if (a === 0) { storm('fury_shadow', this.origin); for (let i = 0; i < this.n(40); i++) this.glow(add(st, this.jit(1.4)), 1310751, 0.45, 0.9, 20); }
    if (a <= D) {
      const head = mix(st, ar, a / D), l = len(sub(head, st)), d = norm(sub(ar, st));
      for (let k = 0; k < l; k += 0.3) { const p = add(st, mul(d, k)); this.glow(add(p, this.jit(0.5)), 1310751, 0.5, 0.85, 14); this.glow(p, 9063935, 0.18, 0.9, 10); }
      for (const s of [-1, 1]) for (let i = 0; i <= 10; i++) { const q = i / 10; this.glow(sub(off(add(head, mul(this.right, s * q * 2.4)), 0, -q * q * 0.6, 0), mul(d, q * 0.8)), i === 10 ? 3844351 : 1310751, 0.3, 0.95, 6); }
    }
    if (a === D) { storm('fury_dive', this.end); this.boom(off(this.end, 0, 0.5, 0), 1.2); this.mc('sonic_boom', off(this.end, 0, 1, 0), 1, 0); }
    if (a >= D && a <= D + 10) { const r = 0.4 * (a - D); this.ring(off(this.end, 0, 0.2, 0), r, this.n(56), 9063935, 0.32, 0.03); this.ring(off(this.end, 0, 0.3, 0), r * 0.85, this.n(36), 3844351, 0.24, 0); }
    return a < 22;
  }
}

// ---------------------------------------------------------------- serveur : SpellCaster.java
function send(t, x, y, z, n, dx, dy, dz, sp) {
  for (let i = 0; i < n; i++) mc(t, x + gauss() * dx, y + gauss() * dy, z + gauss() * dz, gauss() * sp, gauss() * sp, gauss() * sp, 'serveur');
}
const sAt = (t, p, ...a) => send(t, p[0], p[1], p[2], ...a);
const sRing = (r, t) => { const c = W.caster.pos; for (let i = 0; i < 48; i++) { const a = TAU * i / 48; send(t, c[0] + Math.cos(a) * r, c[1] + 0.3, c[2] + Math.sin(a) * r, 1, 0, 0.05, 0, 0); } };
const sRings = (a, b, s, t) => { for (let r = a; r <= b + 1e-9; r += s) sRing(r, t); };
const ringAt = (c, r, t) => { for (let i = 0; i < 56; i++) { const a = TAU * i / 56; send(t, c[0] + Math.cos(a) * r, c[1] + 0.12, c[2] + Math.sin(a) * r, 1, 0, 0.025, 0, 0); } };
function impact(p, core, r) { sAt(core, p, 28, 0.35, 0.35, 0.35, 0.08); sAt('crit', p, 16, 0.45, 0.45, 0.45, 0.18); for (const q of [0.45, 0.72, 1]) ringAt(p, r * q, core); }
function beam(end, t) { W.beams.push({ s: off(W.caster.pos, 0, 1.62, 0.35), e: end, t, age: 0 }); }
function plasma(end) {
  const f = off(W.caster.pos, 0, 1.42, 0), d = sub(end, f), l = len(d), u = norm(d);
  for (let k = 0; k < l; k += 0.5) sAt('dust_plasma', add(f, mul(u, k)), 1, 0.03, 0.03, 0.03, 0);
  sAt('explosion', end, 1, 0, 0, 0, 0); sAt('dust_plasma', end, 40, 0.8, 0.8, 0.8, 0.1); sAt('reverse_portal', end, 30, 0.5, 0.5, 0.5, 0.2);
}
function serverCast(id, hit) {
  const c = W.caster.pos, blanc = id.endsWith('blanc'), eye = off(c, 0, 1.62, 0), y1 = off(c, 0, 1, 0);
  switch (id.replace(/_dragon_(blanc|noir)$/, '')) {
    case 'trait_de_feu': sRing(1.15, 'flame'); sAt('smoke', eye, 12, 0.18, 0.18, 0.18, 0.025); beam(hit, 'flame'); impact(hit, 'lava', 1.1); break;
    case 'embrasement': sRings(1, 5, 0.8, 'flame'); sAt('lava', off(c, 0, 0.5, 0), 36, 2.5, 0.45, 2.5, 0.02); sAt('smoke', off(c, 0, 0.5, 0), 28, 2.2, 0.3, 2.2, 0.015); break;
    case 'peau_de_braise': for (let i = 0; i < 3; i++) sRing(0.8 + i * 0.65, 'flame'); sAt('soul_fire_flame', y1, 55, 0.55, 0.9, 0.55, 0.035); sAt('lava', y1, 10, 0.35, 0.6, 0.35, 0.02); break;
    case 'lumiere_guerisseuse': sRings(1, 5, 1, 'end_rod'); sAt('happy_villager', y1, 36, 1, 1.1, 1, 0.04); sAt('glow', y1, 30, 0.8, 0.9, 0.8, 0.05); break;
    case 'eblouissement': sRings(1, 6, 1, 'end_rod'); sAt('flash', eye, 1, 0, 0, 0, 0); sAt('firework', eye, 65, 0.8, 0.8, 0.8, 0.24); break;
    case 'revelation': sRings(2, 12, 2, 'glow'); sAt('end_rod', y1, 65, 2, 1.2, 2, 0.05); break;
    case 'drain_de_sang': beam(hit, 'dust_sang'); sAt('crimson_spore', eye, 24, 0.2, 0.2, 0.2, 0.025); impact(hit, 'dust_sang', 0.9); break;
    case 'lame_de_sang': beam(hit, 'dust_sang'); for (let r = 0.35; r <= 1.4 + 1e-9; r += 0.35) ringAt(hit, r, 'dust_sang'); sAt('damage_indicator', hit, 14, 0.35, 0.35, 0.35, 0.18); sAt('dust_sang', y1, 15, 0.3, 0.5, 0.3, 0); break;
    case 'pacte_de_sang': sRings(0.8, 3.2, 0.8, 'dust_sang'); sAt('crimson_spore', y1, 75, 0.8, 1, 0.8, 0.04); sAt('damage_indicator', y1, 20, 0.6, 0.7, 0.6, 0.12); sAt('dust_sang', y1, 15, 0.3, 0.5, 0.3, 0); break;
    case 'souffle':
      for (let i = 0; i < 90; i++) {
        const d = 1 + Math.pow(rnd(), 0.7) * 12, s = 0.2 + d * 0.13, j = () => (rnd() - 0.5) * s * 2;
        const t = i % 4 === 0 ? (blanc ? 'snowflake' : 'electric_spark') : i % 3 === 0 ? (blanc ? 'dust_bleu' : 'dust_rouge') : (blanc ? 'soul_fire_flame' : 'flame');
        send(t, eye[0] + j(), eye[1] + j(), eye[2] + d + j(), 1, 0, 0, 0, 0.02);
      }
      if (!blanc) W.bolts.push(newBolt(W.target)); break;
    case 'rugissement': sRings(1, 8, 0.7, blanc ? 'snowflake' : 'electric_spark'); sRings(1, 5, 0.8, blanc ? 'soul_fire_flame' : 'flame'); sAt(blanc ? 'dust_bleu' : 'dust_rouge', eye, 40, 1.2, 0.6, 1.2, 0.05); break;
    case 'ailes': {
      const t = blanc ? 'snowflake' : 'electric_spark';
      sRings(1, 5, 0.7, t); sAt('cloud', c, 65, 1.8, 0.25, 1.8, 0.1); sAt(t, y1, 75, 1.4, 1, 1.4, 0.08); sAt(blanc ? 'dust_bleu' : 'dust_rouge', off(c, 0, 1.2, 0), 45, 0.8, 1, 0.8, 0.06);
      if (!blanc) for (let i = 0; i < 2; i++) { const a = rnd() * TAU; W.bolts.push(newBolt(off(c, Math.cos(a) * 4, 0, Math.sin(a) * 4))); }
      W.caster.vel = [0, 1.35, 1.1]; break;
    }
    case 'tir_plasma': plasma(hit); break;
    case 'salve_plasma': W.salvos.push({ n: 3, next: W.tick, hit }); break;
    case 'pique_nocturne': sAt('large_smoke', y1, 30, 0.4, 0.6, 0.4, 0.02); W.caster.pos = off(c, 0, 0, 10); W.caster.hidden = 40; sRing(4, 'reverse_portal'); sAt('dust_plasma', off(W.caster.pos, 0, 0.5, 0), 40, 1.5, 0.3, 1.5, 0.05); break;
  }
}
function newBolt(p) { const pts = [p]; for (let i = 1; i <= 16; i++) pts.push([p[0] + gauss() * 0.7, p[1] + i * 1.6, p[2] + gauss() * 0.7]); return { pts, age: 0 }; }

// Cercle d'incantation envoyé par le serveur pendant 14 ticks (tickVisualAnimation).
function tickAnim(a) {
  if (++a.age > 14) return false;
  const id = a.id, t = a.age / 14, c = a.o, blanc = id.endsWith('blanc');
  const [m, s] = /feu|embras|braise/.test(id) ? ['flame', 'soul_fire_flame'] : /lumiere|eblou|revel/.test(id) ? ['end_rod', 'glow'] : /sang/.test(id) ? ['dust_sang', 'crimson_spore']
    : blanc ? ['snowflake', 'dust_bleu'] : /plasma|nocturne/.test(id) ? ['reverse_portal', 'dust_plasma'] : ['electric_spark', 'dust_rouge'];
  const R = 0.45 + t * 2.65, I = R * 0.62, one = (ty, x, y, z, dy = 0) => send(ty, c[0] + x, c[1] + y, c[2] + z, 1, 0, dy, 0, 0);
  for (let i = 0; i < 72; i++) { const q = TAU * i / 72; one(m, Math.cos(q) * R, 0.06, Math.sin(q) * R, 0.012); if (i % 2 === 0) one(s, Math.cos(-q - a.age * 0.035) * I, 0.075, Math.sin(-q - a.age * 0.035) * I, 0.01); }
  for (let i = 0; i < 12; i++) {
    const q = TAU * i / 12 + a.age * 0.018, C = Math.cos(q), S = Math.sin(q);
    for (let k = -1; k <= 1; k++) one(s, C * R - S * k * 0.105, 0.09, S * R + C * k * 0.105, 0.012);
    if (i % 2 === 0) for (let k = 1; k <= 4; k++) { const f = R - R * 0.38 * k / 4; one(m, C * f, 0.08, S * f); }
  }
  for (let i = 0; i < 5; i++) { const q = a.age * 0.48 + i * TAU / 5, y = 0.25 + (a.age * 0.19 + i * 0.28) % 1.8, r = 0.45 + y * 0.12; send(i % 2 ? s : m, c[0] + Math.cos(q) * r, c[1] + y, c[2] + Math.sin(q) * r, 1, 0.015, 0.025, 0.015, 0.005); }
  if (/^souffle/.test(id)) for (let i = 0; i < 7; i++) { const d = 0.8 + t * 8.5 + i * 0.22, sp = 0.12 + d * 0.095; send(i % 3 ? m : s, c[0] - Math.sin(a.age * 0.8 + i) * sp, c[1] + 1 + Math.cos(a.age + i) * sp * 0.45, c[2] + d, 2, sp * 0.12, sp * 0.12, sp * 0.12, 0.01); }
  const pts = (n, f) => { for (let i = 0; i < n; i++) f(TAU * i / n, i); };
  if (id === 'embrasement') { const w = 0.6 + t * 5.2; pts(64, (q, i) => { const x = c[0] + Math.cos(q) * w, z = c[2] + Math.sin(q) * w; send('flame', x, c[1] + 0.12, z, 2, 0.04, 0.16, 0.04, 0.025); if (i % 4 === 0) send('lava', x, c[1] + 0.35, z, 1, 0, 0.22, 0, 0.01); }); }
  else if (id === 'peau_de_braise') pts(30, (q, i) => { const r = 0.72 + 0.12 * Math.sin(a.age * 0.3 + i); send('soul_fire_flame', c[0] + Math.cos(q + a.age * 0.2) * r, c[1] + 0.2 + i % 10 * 0.19, c[2] + Math.sin(q + a.age * 0.2) * r, 1, 0, 0.025, 0, 0.006); });
  else if (id === 'lumiere_guerisseuse') { pts(16, (q, i) => { const r = 0.5 + i % 4 * 0.35; send('end_rod', c[0] + Math.cos(q + a.age * 0.08) * r, c[1] + 1.1 + i % 3 * 0.28, c[2] + Math.sin(q + a.age * 0.08) * r, 1, 0, 0.025, 0, 0.005); }); if (a.age % 3 === 0) one('heart', 0, 1.8, 0); }
  else if (id === 'eblouissement') pts(32, q => { const r = 0.4 + t * 4.8; one('firework', Math.cos(q) * r, 1 + Math.sin(q * 3 + a.age) * 0.25, Math.sin(q) * r); });
  else if (id === 'revelation') pts(40, q => { const r = 1 + t * 11; one('glow', Math.cos(q) * r, 0.1, Math.sin(q) * r, 0.02); });
  else if (id === 'pacte_de_sang') for (let k = 0; k < 3; k++) pts(24, q => { const r = 0.8 + k * 0.72, g = q + a.age * (k % 2 ? -0.1 : 0.12); one('dust_sang', Math.cos(g) * r, 0.12 + k * 0.24, Math.sin(g) * r); });
  else if (/^ailes/.test(id)) for (const k of [-1, 1]) for (let i = 0; i <= 18; i++) { const q = i / 18, x = c[0] + k * (0.25 + q * 3.2), y = c[1] + 0.7 + Math.sin(q * Math.PI) * (blanc ? 1.7 : 2), z = c[2] - 0.35 - q * 0.8; send(m, x, y, z, 2, 0.025, 0.025, 0.025, 0.006); if (i % 3 === 0) send(s, x, y, z, 1, 0, 0, 0, 0); }
  else if (/^rugissement/.test(id)) pts(56, q => { const w = 0.5 + t * 8; send(m, c[0] + Math.cos(q) * w, c[1] + 0.18, c[2] + Math.sin(q) * w, 1, 0, 0.05, 0, 0.005); });
  else if (/^(drain|lame)/.test(id)) for (let i = 0; i < 9; i++) { const q = (i + a.age % 3 * 0.33) / 9; send('dust_sang', c[0], c[1] + 1, c[2] + (id[0] === 'd' ? 8 : 11) * q, 2, 0.04, 0.04, 0.04, 0.01); }
  if (/dragon_noir/.test(id)) for (let b = 0; b < 5; b++) {
    const q = b * TAU / 5 + a.age * 0.31, r = 0.7 + t * 2.1, f = off(c, Math.cos(q) * r, 0.25, Math.sin(q) * r), e = off(c, Math.cos(q + 0.42) * (r + 0.8), 1.5 + b % 2 * 0.45, Math.sin(q + 0.42) * (r + 0.8));
    for (let k = 0; k < 7; k++) sAt('electric_spark', off(mix(f, e, k / 6), 0, Math.sin(k / 6 * Math.PI * 5 + a.age) * 0.12, 0), 1, 0, 0, 0, 0);
  } else if (/dragon_blanc/.test(id)) for (let k = 0; k < 18; k++) { const q = k * 2.399 + a.age * 0.12, r = 0.35 + k % 6 * 0.36; send('snowflake', c[0] + Math.cos(q) * r, c[1] + 0.25 + k % 4 * 0.38, c[2] + Math.sin(q) * r, 1, 0.015, 0.025, 0.015, 0.005); }
  if (a.age === 14) { sAt(s, off(c, 0, 1, 0), 48, 0.9, 1, 0.9, 0.08); sAt(m, off(c, 0, 0.15, 0), 36, 1.3, 0.08, 1.3, 0.035); sAt('flash', off(c, 0, 1, 0), 1, 0, 0, 0, 0); }
  return true;
}
function tickBeam(b) {
  b.age++; const p1 = Math.min(1, b.age / 7);
  for (let t = (b.age - 1) / 7; t <= p1; t += 0.035) { const p = mix(b.s, b.e, t); sAt(b.t, p, 2, 0.035, 0.035, 0.035, 0.01); if (b.age >= 4) sAt('end_rod', p, 1, 0.02, 0.02, 0.02, 0.005); }
  if (b.age < 7) return true;
  sAt('explosion', b.e, 1, 0, 0, 0, 0); sAt('crit', b.e, 18, 0.35, 0.35, 0.35, 0.2); return false;
}

// ---------------------------------------------------------------- tracés : SpellGeometryRenderer.java
function geoLines(g, age, out) {
  if (age > 34) return;
  const id = g.id, e = g.p, fade = Math.max(0.08, 1 - age / 36), R = 0.8 + Math.min(1, age / 12) * 2.4;
  const c = /feu|embrasement|braise/.test(id) ? [1, 0.28, 0.035] : /lumiere|eblou|revel/.test(id) ? [1, 0.78, 0.2] : /sang/.test(id) ? [0.88, 0.025, 0.1] : /blanc/.test(id) ? [0.36, 0.78, 1] : [0.62, 0.12, 1];
  const L = (a, b, k = c) => out.push(e[0] + a[0], e[1] + a[1], e[2] + a[2], ...k, fade, e[0] + b[0], e[1] + b[1], e[2] + b[2], ...k, fade);
  const ring = (y, r, n, k) => { for (let i = 0; i < n; i++) { const a = TAU * i / n, b = TAU * (i + 1) / n; L([Math.cos(a) * r, y, Math.sin(a) * r], [Math.cos(b) * r, y, Math.sin(b) * r], k); } };
  ring(0.035, R, 96, c); ring(0.055, R * 0.66, 72, [Math.min(1, c[0] + 0.22), Math.min(1, c[1] + 0.18), Math.min(1, c[2] + 0.18)]);
  for (let i = 0; i < 12; i++) { const a = TAU * i / 12 + age * 0.012, C = Math.cos(a), S = Math.sin(a), r = R * 0.84, o = [C * r, 0.07, S * r]; L(o, off(o, C * 0.18, 0, S * 0.18)); L(o, off(o, -S * 0.13, 0, C * 0.13)); L(o, off(o, S * 0.13, 0, -C * 0.13)); }
  const sp = i => { const a = i * TAU / 48 + age * 0.09, r = 0.42 + 0.1 * Math.sin(i * 0.2); return [Math.cos(a) * r, 0.15 + i * 0.055, Math.sin(a) * r]; };
  for (let i = 0; i < 48; i++) L(sp(i), sp(i + 1));
  if (/^ailes/.test(id)) {
    const ice = /blanc/.test(id), k = ice ? [0.4, 0.82, 1] : [0.7, 0.16, 1];
    for (const s of [-1, 1]) { const w = q => [s * (0.18 + q * 3.25), 0.75 + Math.sin(q * Math.PI) * (ice ? 1.5 : 1.85), -q * 0.8]; for (let i = 0; i < 22; i++) { const q = i / 22, a = w(q); L(a, w((i + 1) / 22), k); if (i % 3 === 0) L(a, [s * (0.18 + q * 3), a[1] + 0.24, -q * 1.05], k); } }
  }
}

// ---------------------------------------------------------------- déroulé
const PORTEE = { trait_de_feu: 20, lame_de_sang: 16, drain_de_sang: 12, souffle_dragon_blanc: 12, souffle_dragon_noir: 12, tir_plasma: 32, salve_plasma: 32 };
const FOULE = [[6, 0, 3], [-5, 0, 6], [9, 0, -6], [-10, 0, -3], [1, 0, -9], [-3, 0, 12]];
function cast(id, dist) {
  W.parts = []; W.emitters = []; W.fx = []; W.anims = []; W.beams = []; W.salvos = []; W.geo = []; W.bolts = []; W.tick = 0;
  W.caster = { pos: V(0, 0, 0), old: V(0, 0, 0), vel: null, hidden: 0 };
  const her = HEREDITAIRES[id]; W.voile = 0; W.secousse = 0; W.voileC = her ? her.voile : [0.2, 0.005, 0.015]; W.nuit = her ? her.nuit : 0.55;
  W.foule = id === 'eclipse_de_sang' || her ? (her ? her.foules.map(p => [p[0], 0, p[1]]) : FOULE).map(p => ({ p: [...p], v: null })) : []; if (her && her.amis) W.foule.push(...[[3, 0, -3], [-3, 0, -2], [-1.5, 0, 3.5]].map(p => ({ p, v: null, ami: true })));
  W.target = PORTEE[id] ? V(0, 0, dist) : null;
  const o = V(0, 0.15, 0), hit = V(0, 1.62, dist - 0.3);
  if (ameliore() || id === 'ailes_de_sang' || id === 'eclipse_de_sang' || HEREDITAIRES[id]) { // les ailes de sang sont déjà ainsi dans le mod
    // sorts retravaillés : un seul déroulé, sans la couche serveur
    const pique = id === 'pique_nocturne';
    if (pique) { W.caster.pos = V(0, 0, 10); W.caster.old = W.caster.pos; W.caster.hidden = 40; }
    const fx = new FxPlus(id, o, V(0, 0, 1), pique ? V(0, 0.15, 10) : PORTEE[id] ? hit : o);
    W.fx.push(fx); W.geo.push({ fx }); return;
  }
  serverCast(id, hit);
  const end = id === 'pique_nocturne' ? off(W.caster.pos, 0, 0.15, 0) : PORTEE[id] ? hit : o;
  W.anims.push({ id, o: id === 'pique_nocturne' ? off(W.caster.pos, 0, 0.15, 0) : o, age: 0 });
  W.fx.push(new Fx(id, o, V(0, 0, 1), end)); W.geo.push({ id, p: o });
}
function worldTick() {
  const c = W.caster; c.old = c.pos;
  if (c.vel) {
    c.pos = add(c.pos, c.vel);
    c.vel = [0, (c.vel[1] - (c.vel[1] <= 0 ? 0.01 : 0.08)) * 0.98, c.vel[2] * 0.91];
    if (c.pos[1] < 0) { c.pos = [c.pos[0], 0, c.pos[2]]; c.vel = null; }
  }
  for (const e of W.foule) if (e.v) { e.p = add(e.p, e.v); e.v = [e.v[0] * 0.96, e.v[1] - 0.08, e.v[2] * 0.96]; if (e.p[1] < 0) { e.p[1] = 0; e.v = null; } }
  if (c.hidden) c.hidden--;
  layer = 'serveur';
  W.anims = W.anims.filter(tickAnim); W.beams = W.beams.filter(tickBeam);
  W.salvos = W.salvos.filter(s => { if (W.tick >= s.next) { plasma(s.hit); s.next = W.tick + 6; s.n--; } return s.n > 0; });
  W.bolts = W.bolts.filter(b => ++b.age < 8);
  layer = 'client'; W.fx = W.fx.filter(f => f.tick()); W.geo = W.geo.filter(g => !g.fx || W.fx.includes(g.fx));
  layer = 'storm'; W.emitters = W.emitters.filter(tickEmitter);
  const all = W.parts; for (let i = 0, n = all.length; i < n; i++) tickPart(all[i]);
  W.parts = W.parts.filter(p => !p.dead);
  W.tick++;
}
const alive = () => W.parts.length || W.fx.length || W.anims.length || W.emitters.length || W.salvos.length;
