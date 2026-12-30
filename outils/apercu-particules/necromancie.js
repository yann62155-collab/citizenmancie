
// ---------------------------------------------------------------- Nécromancie
// Portage de LegionDesMortsFx, PentagrammeMauditFx, HordeDesMortsFx et AppelDesHerosFx.
const NECRO = { VERT: 0x7ce08a, PALE: 0xc8ffd0, SOMBRE: 0x123a1e, OS: 0xe8e0c8, VIOLET: 0x7a3aa8 };
Object.assign(HEREDITAIRES, {
  legion_des_morts: { voile: [0.02, 0.06, 0.03], nuit: 0.3, foules: [[9, 7], [-10, 5], [11, -4], [-8, -9], [2, 12], [-3, -12]], cam: { dist: 22, at: [0, 1.5, 0], pitch: .42, yaw: .9 } },
  pentagramme_maudit: { voile: [0.02, 0.06, 0.03], nuit: 0.3, foules: [[3, 2], [-4, 1], [2, -4], [-2, -3], [5, -1], [0, 4.5]], cam: { dist: 17, at: [0, 1, 0], pitch: .5, yaw: .9 } },
  horde_des_morts: { voile: [0.02, 0.07, 0.03], nuit: 0.45, foules: [[14, 6], [-15, 4], [13, -8], [-12, -10], [3, 16], [-4, -15]], cam: { dist: 32, at: [0, 1.5, 0], pitch: .5, yaw: .9 } },
  appel_des_heros: { voile: [0.01, 0.05, 0.025], nuit: 0.75, foules: [[12, 14], [-14, 12], [16, -6], [-10, -16], [4, 20], [-6, 18]], cam: { dist: 62, at: [0, 12, 0], pitch: .55, yaw: .9 } },
});
const NEC = {
  legion_des_morts: { R: [4.5], N: [10], sortie: i => 22 + 2 * i, fin: 22 + 20 + 26 },
  horde_des_morts: { R: [4, 7, 10], N: [8, 10, 12], sortie: i => [26, 42, 58][necroAnneau([8, 10, 12], i)] + i % 4, fin: 58 + 34 },
};
function necroAnneau(n, i) { let k = 0; while (k < n.length - 1 && i >= n[k]) { i -= n[k]; k++; } return k; }
function necroTombe(o, r, n, i) { let k = 0; while (k < n.length - 1 && i >= n[k]) { i -= n[k]; k++; } const q = TAU * (i + 0.5 * k) / n[k]; return [o[0] + Math.cos(q) * r[k], o[1], o[2] + Math.sin(q) * r[k]]; }
function necroPointe(o, r, k, tour) { return auSol(o, r, -Math.PI / 2 + k * TAU / 5 + tour, 0.03); }
function necroPentagramme(P, o, r, t, f, a, w) {
  if (a <= 0 || f <= 0) return; const tour = t * 0.004, c = Math.min(1, f * 1.6), { VERT, PALE, SOMBRE } = NECRO;
  P.arc(o, r, 0.24 * w, SOMBRE, 0.85 * a, 0, TAU * c); P.arc(o, r, 0.08 * w, VERT, 0.95 * a, 0, TAU * c);
  P.arc(o, r * 1.08, 0.05 * w, PALE, 0.7 * a, TAU * (1 - c), TAU); P.arc(o, r * 0.42, 0.07 * w, VERT, 0.8 * a * c);
  for (let k = 0; k < 5; k++) {
    const q = borne(f * 1.4 - 0.2 - k * 0.12); if (q <= 0) continue;
    const A = necroPointe(o, r, k, tour), B = necroPointe(o, r, (k + 2) % 5, tour), M = mix(A, B, q);
    P.ligne([A, M], 0.22 * w, SOMBRE, 0.85 * a, SOL); P.ligne([A, M], 0.07 * w, VERT, a, SOL);
    if (q >= 1) { P.arc(A, 0.9 * w, 0.06 * w, PALE, 0.9 * a); P.arc(A, 0.55 * w, 0.05 * w, VERT, 0.8 * a); }
  }
  const n = Math.round(r * 3);
  for (let i = 0; i < n * c; i++) { const q = TAU * i / n - tour * 2; P.ligne([auSol(o, r * 1.04, q, 0.03), auSol(o, r * 1.04 + 0.35 * w, q + 0.02, 0.03), auSol(o, r * 1.04 + 0.2 * w, q + 0.12 / Math.max(1, r * 0.2), 0.03)], 0.04 * w, PALE, 0.7 * a, SOL); }
}
function necroSceau(P, o, r, n, t, a) {
  if (a <= 0) return; const e = sortir(t / 14), { VERT, PALE, SOMBRE } = NECRO; let total = 0;
  for (let k = 0; k < n.length; k++) { P.arc(o, r[k] * e, 0.16, SOMBRE, 0.8 * a); P.arc(o, r[k] * e, 0.05, VERT, 0.9 * a); total += n[k]; }
  P.arc(o, 1.4 * e, 0.08, PALE, 0.8 * a, t * 0.05, t * 0.05 + TAU * 0.8);
  for (let i = 0; i < total; i++) { const b = necroTombe(o, r, n, i), m = mix(o, b, e); P.ligne([mix(o, b, 0.2 * e), m], 0.04, VERT, 0.55 * a, SOL); P.arc(m, 0.75 * e, 0.06, PALE, 0.85 * a); P.arc(m, 0.45 * e, 0.12, SOMBRE, 0.8 * a); }
}
function necroColonne(P, b, f, h, a) {
  if (f <= 0 || f >= 1) return; const v = a * Math.sin(Math.PI * f), haut = off(b, 0, h * sortir(f * 2), 0);
  P.os(b, haut, 0.55, 0.05, NECRO.VERT, 0.35 * v); P.os(b, haut, 0.16, 0.02, NECRO.PALE, 0.8 * v); P.disque(off(b, 0, 0.3, 0), 1.1, NECRO.VERT, 0.4 * v);
}
/** Les morts sortent de terre : ils montent du sol pendant 14 ticks puis marchent vers les ennemis. */
function necroLever(fx, p, ne, heros) {
  const e = { p: [p[0], -1.85, p[2]], v: null, ami: true, mort: !heros, heros, ne }; W.foule.push(e); (fx.morts ||= []).push(e); return e;
}
function necroBouger(fx) {
  for (const e of fx.morts || []) {
    const a = fx.age - e.ne;
    if (a < 14) { e.p[1] = -1.85 * (1 - sortir(a / 14)); continue; }
    e.p[1] = 0; const proie = fx.ennemis().reduce((m, x) => !m || len(sub(x.p, e.p)) < len(sub(m.p, e.p)) ? x : m, null);
    if (proie) { const d = sub(proie.p, e.p), l = len([d[0], 0, d[2]]); if (l > 1.2) { e.p[0] += d[0] / l * (e.heros ? 0.16 : 0.1); e.p[2] += d[2] / l * (e.heros ? 0.16 : 0.1); } else if (a % 12 === 0) fx.gerbe(off(proie.p, 0, 1.2, 0), 6, NECRO.VERT, 0.2, 0.2, 10, 0.5); }
  }
}
Object.assign(FxPlus.prototype, {
  necroInvocation(cfg) {
    const a = this.age, o = this.origin, total = cfg.N.reduce((x, y) => x + y, 0), { VERT, PALE, SOMBRE, OS } = NECRO;
    W.voile = 0.6 * borne(a / 12) * (1 - borne((a - cfg.fin - 40) / 30));
    if (a < 20) { this.crete(o, cfg.R[cfg.R.length - 1] * sortir(a / 16), 8, [VERT, SOMBRE, PALE], 0.22, 16, 0.05); this.aspire(this.chest(), 3, VERT, 3, 10); }
    for (let i = 0; i < total; i++) {
      const t = necroTombe(o, cfg.R, cfg.N, i), s = cfg.sortie(i);
      if (a > s - 14 && a < s && rnd() < 0.7) this.rise(add(t, this.jit(0.6)), rnd() < 0.5 ? VERT : PALE, 0.18, 0.12);
      else if (a === s) { this.gerbe(off(t, 0, 0.4, 0), 22, VERT, 0.3, 0.3, 16, 0.6); this.gerbe(off(t, 0, 0.2, 0), 10, OS, 0.16, 0.22, 12, 0.3); necroLever(this, t, a, false); }
    }
    if (cfg.N.length > 1) for (const v of [26, 42, 58]) if (a === v) W.secousse = 0.18; else if (a === v + 6) W.secousse = 0;
    necroBouger(this);
    return a < cfg.fin + 90;
  },
  necroRubans(cfg, P, t) {
    const o = this.origin, a = enveloppe(t, 4, cfg.fin - 18, cfg.fin), total = cfg.N.reduce((x, y) => x + y, 0);
    necroSceau(P, o, cfg.R, cfg.N, t, a);
    if (cfg.N.length > 1) { necroPentagramme(P, o, cfg.R[0] - 1.2, t, sortir(t / 22), a * 0.8, 0.7); for (const v of [26, 42, 58]) this.ondeAuSol(P, o, t - v, 16, cfg.R[2] + 2, 0.5, NECRO.VERT, 0.8); }
    for (let i = 0; i < total; i++) { const b = necroTombe(o, cfg.R, cfg.N, i), s = cfg.sortie(i); necroColonne(P, b, (t - s + 14) / 30, cfg.N.length > 1 ? 2.8 : 3.2, a); if (cfg.N.length === 1) this.ondeAuSol(P, b, t - s, 12, 1.8, 0.2, NECRO.VERT, 0.9); }
  },
  legion_des_morts() { return this.necroInvocation(NEC.legion_des_morts); },
  legion_des_morts_rubans(P, t) { this.necroRubans(NEC.legion_des_morts, P, t); },
  horde_des_morts() { return this.necroInvocation(NEC.horde_des_morts); },
  horde_des_morts_rubans(P, t) { this.necroRubans(NEC.horde_des_morts, P, t); },

  pentagramme_maudit() {
    const a = this.age, o = this.origin, R = 6, F = [16, 27, 38], { VERT, SOMBRE, OS, VIOLET } = NECRO;
    W.voile = 0.5 * borne(a / 8) * (1 - borne((a - 50) / 20));
    if (a < F[0]) this.crete(o, R * sortir(a / 12), 6, [VERT, SOMBRE], 0.22, 14, 0.04);
    for (const f of F) if (a === f) {
      for (let k = 0; k < 5; k++) { const b = necroPointe(o, R, k, a * 0.004); this.gerbe(off(b, 0, 0.3, 0), 14, VERT, 0.3, 0.35, 14, 1); this.gerbe(off(b, 0, 0.2, 0), 6, OS, 0.15, 0.25, 10, 0.6); }
      this.gerbe(off(o, 0, 0.3, 0), 30, SOMBRE, 0.4, 0.4, 18, 0.3);
      for (const e of this.ennemis()) if (len([e.p[0] - o[0], 0, e.p[2] - o[2]]) < R) { e.v = [0, 0.32, 0]; this.gerbe(off(e.p, 0, 1, 0), 10, VERT, 0.22, 0.2, 12, 0.4); }
      W.secousse = 0.12;
    } else if (a === f + 4) W.secousse = 0;
    if (a < 50 && rnd() < 0.7) this.rise(auSol(o, R * Math.sqrt(rnd()), rnd() * TAU, 0.1), rnd() < 0.6 ? VERT : VIOLET, 0.18, 0.08);
    return a < 56;
  },
  pentagramme_maudit_rubans(P, t) {
    const o = this.origin, R = 6, F = [16, 27, 38], a = enveloppe(t, 3, 46, 56), { VERT, SOMBRE, OS, PALE } = NECRO;
    let eclat = 0; for (const f of F) eclat = Math.max(eclat, enveloppe(t - f, 1, 2, 7));
    necroPentagramme(P, o, R, t, sortir(t / F[0]), a, 1 + 0.4 * eclat);
    P.disque(off(o, 0, 0.05, 0), R * 0.9, SOMBRE, 0.25 * a);
    for (const f of F) {
      this.ondeAuSol(P, o, t - f, 10, R + 1, 0.4, VERT, 0.9);
      const l = t - f;
      if (l >= 0 && l < 12) {
        const g = sortir(l / 3) * (l > 6 ? Math.max(0, 1 - (l - 6) / 6) : 1);
        for (let k = 0; k < 5; k++) { const b = necroPointe(o, R, k, t * 0.004); pic(P, b, SOL, 2.2 * g, 0.35, OS, 0x8a8270, PALE, 0.95, 0.3); P.os(b, off(b, 0, 6 * g, 0), 0.35, 0.05, VERT, 0.5 * g); }
        for (let k = 0; k < 8; k++) pic(P, auSol(o, R * 0.55, TAU * k / 8 + f, 0), SOL, 1.2 * g, 0.22, OS, 0x8a8270, PALE, 0.9, 0.3);
      }
    }
  },

  // --- Héréditaire : pentagramme géant sous l'orage, sceau dans les nuages, deux héros se lèvent.
  appelPlace(i) { return add(this.origin, [i === 0 ? 4.5 : -4.5, 0, 3]); },
  appel_des_heros() {
    const a = this.age, o = this.origin, R = 26, LEVER = 72, CIEL = 34, { VERT, PALE, SOMBRE, OS, VIOLET } = NECRO;
    W.voile = borne(a / 20) * (1 - borne((a - 170) / 40)); W.secousse = 0;
    if (a < LEVER) { this.crete(o, R * sortir(a / 40), 18, [VERT, SOMBRE, PALE], 0.3, 20, 0.06); this.aspire(this.chest(), 4, a % 2 ? VERT : VIOLET, 5, 12); for (let i = 0; i < 3; i++) this.glow(auSol(o, R * Math.sqrt(rnd()), rnd() * TAU, CIEL - 2), VERT, 0.3, 0.8, 30, 0, -0.6, 0); }
    for (const e of [12, 20, 29, 37, 44, 50, 56, 61, 66, 70]) if (a === e) { const de = auSol(o, R * rnd(), rnd() * TAU, CIEL); this.arcs = [eclair(de, [de[0], 0, de[2]], 14, 1.6, false)]; this.flash = a; W.secousse = 0.1; }
    if (a > LEVER - 24 && a < LEVER) for (let i = 0; i < 2; i++) { const b = this.appelPlace(i); this.glow(off(add(b, this.jit(1)), 0, CIEL * rnd(), 0), PALE, 0.25, 0.9, 16, 0, -0.9, 0); this.rise(add(b, this.jit(1.2)), VERT, 0.25, 0.2); }
    if (a === LEVER) { W.secousse = 0.45; for (let i = 0; i < 2; i++) { const b = off(this.appelPlace(i), 0, 0.6, 0); this.gerbe(b, 70, VERT, 0.45, 0.6, 26, 0.6); this.gerbe(b, 30, OS, 0.25, 0.4, 18, 0.4); this.gerbe(b, 20, 0xffffff, 0.3, 0.3, 10); necroLever(this, this.appelPlace(i), a, true); } }
    necroBouger(this);
    return a < 220;
  },
  appel_des_heros_rubans(P, t) {
    const o = this.origin, R = 26, LEVER = 72, FIN = 200, CIEL = 34, a = enveloppe(t, 4, FIN - 20, FIN), { VERT, PALE, SOMBRE } = NECRO, f = sortir(t / 50);
    necroPentagramme(P, o, R, t, f, a, 3.2); necroPentagramme(P, o, R * 0.55, -t, sortir((t - 20) / 30), a * 0.8, 2);
    P.arc(o, R * 1.22, 0.6, SOMBRE, 0.7 * a * f); P.arc(o, R * 1.22, 0.2, VERT, 0.9 * a * f);
    for (let i = 0; i < 24; i++) { const q = TAU * i / 24 + t * 0.003; P.ligne([auSol(o, R * 1.13, q, 0.03), auSol(o, R * 1.31, q + 0.04, 0.03)], 0.16, PALE, 0.8 * a * f, SOL); }
    const ciel = off(o, 0, CIEL, 0), c = sortir((t - 25) / 30);
    necroPentagramme(P, ciel, R * 0.7, -t * 1.5, c, a * 0.75, 2.6); P.disque(ciel, R * 0.5 * c, VERT, 0.12 * a);
    for (let k = 0; k < 5; k++) { const b = necroPointe(o, R, k, t * 0.004); P.os(b, off(b, 0, c * CIEL, 0), 0.7, 0.2, VERT, 0.25 * a * c); P.os(b, off(b, 0, c * CIEL, 0), 0.16, 0.06, PALE, 0.6 * a * c); }
    if (this.arcs && t - this.flash < 8) this.foudre(P, this.arcs, VERT, 0xf0fff4, a * (1 - borne((t - this.flash - 2) / 4)), 2.2);
    for (let i = 0; i < 2; i++) {
      const b = this.appelPlace(i), l = (t - (LEVER - 24)) / 50;
      if (l > 0 && l < 1) { const v = a * Math.sin(Math.PI * l), haut = off(b, 0, CIEL, 0), bas = mix(haut, b, sortir(l * 2.4)); P.os(haut, bas, 1.6, 1.2, VERT, 0.35 * v); P.os(haut, bas, 0.4, 0.3, PALE, 0.9 * v); necroPentagramme(P, b, 2.6, t * 3, sortir(l * 3), v, 0.8); }
      this.ondeAuSol(P, b, t - LEVER, 18, 9, 0.8, VERT, 0.95);
    }
    this.ondeAuSol(P, o, t - LEVER, 30, R * 1.3, 1.4, PALE, 0.8);
  },
});
