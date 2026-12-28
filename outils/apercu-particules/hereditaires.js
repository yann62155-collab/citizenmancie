// Sorts héréditaires proposés, pas encore dans le mod : un par mancie, en plus de la Lune de sang.
// Règle : chacun a sa forme (transformation, bâtiment, coupes, vague, monstre). Pas de sceau ni d'explosion en commun.
const HEREDITAIRES = {
  renaissance_du_phenix: { voile: [0, 0, 0], nuit: 0, foules: [[5, 9], [-7, 7], [9, -1], [-9, -4], [3, -9], [-2, 13]], cam: { dist: 23, at: [0, 3.2, 1], pitch: .3 } },
  cathedrale_celeste: { voile: [0, 0, 0], nuit: 0, foules: [[4, 5], [-4, -6], [12, -2], [-13, 7], [14, 9], [-12, -9]], amis: 3, cam: { dist: 40, at: [0, 6.5, 0], pitch: .3, yaw: .75 } },
  nuit_sans_fin: { voile: [0.004, 0.002, 0.012], nuit: 0.95, foules: [[5, 4], [-5, 6], [7, -4], [-7, -2], [0, -7], [1, 9]], cam: { dist: 19, at: [0, 1.5, 1], pitch: .38 } },
  ere_glaciaire: { voile: [0.3, 0.42, 0.54], nuit: 0, foules: [[-3, 9], [3, 12], [-1, 17], [6, 20], [-7, 22], [1, 25]], cam: { dist: 38, at: [0, 4, 15], pitch: .28, yaw: .75 } },
  ragnarok: { voile: [0.12, 0.045, 0.05], nuit: 0.4, foules: [[-14, 9], [-8, 14], [-1, 16], [4, 17], [10, 13], [15, 8]], cam: { dist: 37, at: [0, 7, 3], pitch: .24, yaw: .8 } },
};
const borne = (x, a = 0, b = 1) => Math.min(b, Math.max(a, x)), doux = x => { const k = borne(x); return k * k * (3 - 2 * k); };

// ---------------------------------------------------------------- formes communes
// Tube effilé fermé, faces triées de la plus loin à la plus proche.
function tube(P, q, rayons, c0, c1, f, C = 9, plat = 1) {
  const n = q.length - 1, L = norm([0.35, 0.85, 0.4]), an = [], faces = [];
  for (let i = 0; i <= n; i++) {
    const d = norm(sub(q[Math.min(n, i + 1)], q[Math.max(0, i - 1)])), c = norm(cross(d, Math.abs(d[1]) > 0.95 ? [0, 0, 1] : SOL)), h = cross(c, d);
    an.push(Array.from({ length: C }, (_, j) => { const a = TAU * j / C, N = add(mul(c, Math.cos(a)), mul(h, Math.sin(a) * plat)); return [add(q[i], mul(N, rayons[i])), norm(N)]; }));
  }
  for (let i = 0; i < n; i++) for (let j = 0; j < C; j++) { const [A, N] = an[i][j], [B] = an[i][(j + 1) % C], [D] = an[i + 1][j], [E] = an[i + 1][(j + 1) % C]; faces.push([P.loin(mix(A, E, 0.5)), A, B, D, E, melRgb(c0, c1, i / n, 0.45 + 0.9 * Math.max(0, dot3(N, L)) + 0.14 * (i % 2))]); }
  faces.sort((a, b) => b[0] - a[0]); for (const [, A, B, D, E, c] of faces) { P.tri(A, B, E, c, f, f, f); P.tri(A, E, D, c, f, f, f); }
}
// Pointe à deux facettes : pic, lance, corne ou épée.
function pic(P, b, d, h, w, c0, c1, arete, a, creux = 0.12) {
  const s = mul(norm(cross(d, P.vers(b))), w), m = add(b, mul(d, h * creux)), t = add(b, mul(d, h));
  P.tri(b, add(m, s), t, c0, a, a, a); P.tri(b, sub(m, s), t, c1, a, a, a); P.ligne([b, t], w * 0.16, arete, 0.9 * a, null, a, 0.01);
}
// Dragon entier. o : poitrine ; d : direction du vol ; k : échelle ; gueule : 0 fermée, 1 ouverte ; penche : inclinaison dans le virage.
const DRAGONS = {
  glace: { aile: { ...STYLE_DRAGON.blanc }, corps: [0x1c4fa8, 0x9cd8ff], crete: [0x2878e8, 0xb0e8ff, 0xf4fdff], oeil: 0xeaffff, lueur: 0x58b8ff },
  lave: { aile: { ...STYLE_DRAGON.noir, peau: 0x8a1008, bord: 0xff5a18, os: 0x241c22, lisere: 0xffa040 }, corps: [0x2e262e, 0x5c4a50], crete: [0x3a2c30, 0x8a7068, 0xffa050], oeil: 0xffd060, lueur: 0xff2008, veines: true },
  ombre: { aile: { ...STYLE_AILES.noir, prop: null, peau: 0x160e34, bord: 0x4a2c98, os: 0x221648, lueur: 0x6a30ff, lisere: 0x9a60ff }, corps: [0x1c1438, 0x342462], crete: [0x221848, 0x4a3490, 0xa070ff], oeil: 0xc8ff60, lueur: 0x8a4dff, furie: true },
};
for (const k in DRAGONS) DRAGONS[k].aile.large = 0;
function dragon(P, o, d, st, f, t, k, gueule = 0, penche = 0, pique = 0, vite = 0.13) {
  if (f <= 0) return null;
  d = norm(d); let r = norm(cross(d, Math.abs(d[1]) > 0.97 ? [1, 0, 0] : SOL)), u = cross(r, d);
  const cp = Math.cos(penche), sp = Math.sin(penche); [r, u] = [add(mul(r, cp), mul(u, sp)), sub(mul(u, cp), mul(r, sp))];
  const m = (x, y, z) => add(o, mul(add(add(mul(r, x), mul(u, y)), mul(d, -z)), k)), bat = Math.cos(t * vite), ond = z => 0.16 * Math.sin(t * 0.12 - z * 0.75), corps = [], ray = [];
  P.disque(o, 6.5 * k, st.lueur, (st.veines ? 0.16 : 0.3) * f);
  // Cou, corps, queue : la queue ondule de plus en plus vers le bout.
  const E = st.furie ? [[-1.9, 0.12, 0.3], [-1.3, 0.1, 0.42], [-0.6, 0.02, 0.56], [0.1, 0, 0.6], [0.9, 0, 0.5], [1.7, 0, 0.34]] : [[-3.5, 0.95, 0.22], [-3, 0.9, 0.24], [-2.4, 0.68, 0.27], [-1.8, 0.4, 0.33], [-1.1, 0.12, 0.46], [-0.4, 0, 0.6], [0.4, -0.02, 0.62], [1.2, 0, 0.5], [2, 0.03, 0.34]];
  for (const [z, y, q] of E) { corps.push(m(ond(z) * Math.max(0, -z) * 0.25, y - 0.1 * bat, z)); ray.push(q * k); }
  const zq = E[E.length - 1][0], Q = st.furie ? 9 : 14;
  for (let i = 1; i <= Q; i++) { const z = zq + i * 0.42; corps.push(m(ond(z) * i * 0.28, 0.03 - 0.1 * bat + 0.05 * i * Math.sin(t * 0.09 - i * 0.35), z)); ray.push(k * (0.03 + 0.3 * Math.pow(1 - i / Q, 1.1))); }
  // Buste seul : le cou descend jusqu'au point donné, sans corps ni ailes.
  if (st.buste) { const A = m(0, E[0][1], E[0][0] + 0.1), B = st.buste, c1 = add(A, mul(d, -2.2 * k)), c2 = off(B, 0, len(sub(A, B)) * 0.55, 0); corps.length = ray.length = 0; for (let i = 0; i < 18; i++) { const e = i / 17, g = 1 - e; corps.push(add(add(mul(A, g ** 3), mul(c1, 3 * g * g * e)), add(mul(c2, 3 * g * e * e), mul(B, e ** 3)))); ray.push(k * (0.24 + 0.42 * e)); } }
  const n = corps.length - 1, parts = [];
  parts.push([P.loin(o), () => {
    tube(P, corps, ray, st.corps[0], st.corps[1], f);
    if (!st.furie) for (let i = 1; i < n; i++) { const ar = norm(sub(corps[i + 1], corps[i])), l = k * (i < 5 || st.buste ? 0.42 : 0.62 - 0.5 * i / n), dos = st.buste ? norm(cross(ar, r)) : u; pic(P, add(corps[i], mul(dos, ray[i] * 0.75)), norm(add(dos, mul(ar, 0.75))), l, 0.09 * k, ...st.crete, f); }
    if (st.veines) for (const s of [1, -1]) for (let i = 1; i < n - 1; i++) { const a = 0.3 + 0.7 * Math.max(0, Math.sin(t * 0.25 - i * 0.55)) ** 2, c = j => add(corps[j], add(mul(r, s * ray[j] * 0.95), mul(u, ray[j] * 0.35 * Math.sin(j * 2.1)))); P.ligne([c(i), c(i + 1)], 0.09 * k, 0xff2008, 0.6 * a * f); P.ligne([c(i), c(i + 1)], 0.025 * k, 0xffb060, a * f); }
    if (st.buste) return;
    // Bout de la queue : lame, ou deux ailerons pour la Furie.
    const p = corps[n], q = norm(sub(p, corps[n - 1])); for (const s of st.furie ? [1, -1] : [0, 0.6, -0.6]) pic(P, p, norm(add(q, mul(r, s * (st.furie ? 1.1 : 1)))), k * (s ? 0.75 : 1), 0.16 * k, ...st.crete, f, 0.4);
    // Pattes repliées
    for (const [z, y] of [[-0.7, -0.4], [1.2, -0.35]]) for (const s of [1, -1]) { const h = m(s * 0.42, y + 0.1, z), g = m(s * 0.6, y - 0.4, z + 0.45), e = m(s * 0.55, y - 0.65, z + 0.05); P.os(h, g, 0.17 * k, 0.11 * k, st.corps[0], f); P.os(g, e, 0.1 * k, 0.06 * k, st.corps[1], f); for (const c of [-0.12, 0, 0.12]) P.os(e, m(s * 0.55 + c, y - 0.78, z - 0.22), 0.04 * k, 0.004, st.crete[2], f); }
  }]);
  // Tête : crâne et mâchoires en troncs de pyramide, cornes, yeux.
  const zt = E[0][0], yt = E[0][1] - 0.1 * bat, xt = ond(zt) * -zt * 0.25, larg = st.furie ? 1.5 : 1, tete = (x, y, z, ang = 0) => { const c = Math.cos(ang), s = Math.sin(ang); return m(xt + x * larg, yt + y * c + z * s, zt + z * c - y * s); };
  parts.push([P.loin(m(xt, yt, zt - 0.6)), () => {
    const bloc = (A, B, c) => { const L = norm([0.35, 0.85, 0.4]), F = [[A[0], A[1], A[2], A[3]], [B[0], B[1], B[2], B[3]]]; for (let i = 0; i < 4; i++) F.push([A[i], A[(i + 1) % 4], B[(i + 1) % 4], B[i]]); F.map(q => [P.loin(mix(q[0], q[2], 0.5)), q]).sort((a, b) => b[0] - a[0]).forEach(([, q]) => { const N = norm(cross(sub(q[2], q[0]), sub(q[3], q[1]))), c2 = melRgb(c, c, 0, 0.55 + 0.8 * Math.abs(dot3(N, L))); P.tri(q[0], q[1], q[2], c2, f, f, f); P.tri(q[0], q[2], q[3], c2, f, f, f); }); };
    const g = 0.75 * gueule, sec = (l, b, h, z, a) => [tete(-l, b, z, a), tete(l, b, z, a), tete(l, h, z, a), tete(-l, h, z, a)], c = melRgb(st.corps[0], st.corps[1], 0.45);
    bloc(sec(0.2, -0.24, -0.1, 0.05, -g), sec(0.09, -0.14, -0.06, st.furie ? -0.95 : -1.35, -g), st.corps[0]);
    if (gueule > 0.05) { P.disque(tete(0, -0.05, -0.75, -g / 2), 0.55 * k * gueule, st.lueur, 0.9 * f); P.disque(tete(0, -0.05, -0.6, -g / 2), 0.22 * k * gueule, 0xffffff, 0.8 * f); }
    bloc(sec(0.27, -0.1, 0.3, 0.15, g * 0.25), sec(0.24, -0.08, 0.26, -0.5, g * 0.25), c); bloc(sec(0.24, -0.08, 0.2, -0.5, g * 0.25), sec(0.1, -0.05, 0.07, st.furie ? -1 : -1.45, g * 0.25), c);
    for (const s of [1, -1]) {
      if (st.furie) { pic(P, tete(s * 0.17, 0.22, 0.05), norm(add(add(mul(r, s * 0.7), mul(u, 0.55)), mul(d, -1))), 0.85 * k, 0.13 * k, ...st.crete, f, 0.4); }
      else {
        let q = tete(s * 0.17, 0.26, 0.05), e = norm(add(add(mul(r, s * 0.45), mul(u, 0.7)), mul(d, -1))); for (let i = 0; i < 5; i++) { const v = add(q, mul(e, 0.32 * k)); P.os(q, v, 0.1 * k * (1 - i / 5), 0.1 * k * (0.8 - i / 5), i < 3 ? st.crete[1] : st.crete[2], f); q = v; e = norm(add(e, mul(add(u, mul(d, 0.8)), 0.16))); }
        pic(P, tete(s * 0.26, 0.02, 0), norm(add(mul(r, s), mul(d, -0.9))), 0.5 * k, 0.08 * k, ...st.crete, f);
        if (gueule > 0.1) for (let i = 0; i < 4; i++) { pic(P, tete(s * (0.2 - i * 0.03), -0.06, -0.55 - i * 0.24, g * 0.25), mul(u, -1), 0.17 * k, 0.035 * k, 0xe8e0d8, 0xffffff, 0xffffff, f); pic(P, tete(s * (0.15 - i * 0.02), -0.1, -0.5 - i * 0.22, -g), u, 0.14 * k, 0.03 * k, 0xe8e0d8, 0xffffff, 0xffffff, f); }
      }
      const y = tete(s * 0.255, 0.15, -0.42, g * 0.25); P.disque(y, 0.24 * k, st.oeil, 0.9 * f); P.disque(y, 0.09 * k, 0xffffff, f);
    }
  }]);
  if (!st.buste) for (const s of [1, -1]) {
    const w = 1.55, z = aileSang({ ouv: 1, vol: 1, pique, vire: s * penche * 0.5, phase: t * vite, amp: 0.62 * (1 - pique), bat: -1, t }), g = q => m(s * (0.32 + q[0] * w), 0.28 - 0.1 * bat + (q[2] - 0.16) * w, -0.35 - (q[1] - 1.3) * w), a = { k: w * k * 0.8, bras: z.bras.map(g), doigts: z.doigts.map(e => e.map(g)), griffe: z.griffe.map(g), voiles: z.voiles.map(e => e.map(l => l.map(g))) };
    parts.push([P.loin(a.bras[2]), () => { dessinerAile(P, a, f, st.aile, { pts: [], coupe: true }, t); const o1 = [[a.bras[0], a.bras[1], 0.2], [a.bras[1], a.bras[2], 0.14]]; for (const [x, y, e] of o1) P.os(x, y, e * k, e * 0.75 * k, st.aile.os, f); a.doigts.forEach(e => { for (let i = 0; i < 3; i++) P.os(e[i], e[i + 1], 0.07 * k * (1 - i * 0.28), 0.07 * k * (0.72 - i * 0.28), st.aile.os, f); }); }]);
  }
  parts.sort((a, b) => b[0] - a[0]).forEach(p => p[1]());
  return { gueule: tete(0, 0, -1.4), avant: norm(sub(tete(0, -0.1, -2), tete(0, 0, -1))) };
}

// ---------------------------------------------------------------- mises en scène : une forme différente par sort
// Oiseau de feu : plumes en éventail, longue traîne à ocelles.
function phenix(P, o, d, k, t, f, penche = 0, replie = 0) {
  if (f <= 0) return; d = norm(d); let r = norm(cross(d, Math.abs(d[1]) > 0.97 ? [1, 0, 0] : SOL)), u = cross(r, d); const cp = Math.cos(penche), sp = Math.sin(penche); [r, u] = [add(mul(r, cp), mul(u, sp)), sub(mul(u, cp), mul(r, sp))];
  const m = (x, y, z) => add(o, mul(add(add(mul(r, x), mul(u, y)), mul(d, z)), k)), bat = Math.sin(t * 0.32);
  P.disque(o, 4.2 * k, 0xff5008, 0.3 * f);
  for (let i = 0; i < 7; i++) { const s = (i - 3) / 3, z = Array.from({ length: 13 }, (_, n) => { const e = n / 12; return m(s * (0.15 + 1.3 * e) + 0.35 * e * Math.sin(t * 0.16 - n * 0.5 + i), -0.25 * e + 0.45 * e * Math.sin(t * 0.13 - n * 0.42), -0.8 - e * (5.2 - Math.abs(s) * 1.3)); }); P.ligne(z, 0.4 * k, 0xff4a04, 0.6 * f, null, 0.25 * f, 0.12 * k); P.ligne(z, 0.1 * k, 0xffd060, 0.95 * f, null, 0.5 * f, 0.02 * k); const b = z[12]; P.disque(b, 0.5 * k, 0xff8a18, 0.8 * f); P.disque(b, 0.18 * k, 0x60d8ff, f); }
  for (const s of [1, -1]) for (let c = 0; c < 3; c++) for (let i = 0; i < 15; i++) {
    const e = (i + 0.5) / 15, bras = 2.7 * e * (1 - 0.65 * replie), lev = (0.75 * bat * e + 0.22 * Math.sin(t * 0.32 - 1.1) * e * e) * (1 - replie) + 0.5 * replie, a = m(s * (0.22 + bras * Math.cos(lev)), 0.12 + bras * Math.sin(lev), 0.55 * Math.sin(e * 2.6) - 0.1), q = 0.25 + 1.15 * e - 0.9 * replie;
    const v = norm(add(add(mul(r, s * Math.sin(q)), mul(d, -Math.cos(q))), mul(u, 0.55 * lev - 0.25))), l = k * [1.75, 1.05, 0.55][c] * (0.75 + 0.75 * e); pic(P, a, v, l, 0.17 * k, [0xc82004, 0xff6a08, 0xffb428][c], [0xff5a08, 0xffa820, 0xfff0a0][c], [0xffa030, 0xffe080, 0xffffff][c], 0.95 * f, 0.5);
  }
  const co = [[0, 0, -0.9], [0, -0.04, -0.4], [0, 0, 0.1], [0, 0.12, 0.55], [0, 0.42, 0.9], [0, 0.62, 1.2]].map(q => m(...q)); tube(P, co, [0.08, 0.27, 0.34, 0.24, 0.14, 0.15].map(q => q * k), 0xff8418, 0xffe070, f, 8);
  const te = m(0, 0.66, 1.22); pic(P, te, norm(sub(d, mul(u, 0.25))), 0.5 * k, 0.09 * k, 0xffe8a0, 0xffffff, 0xffffff, f, 0.2); for (let i = 0; i < 4; i++) pic(P, te, norm(add(mul(u, 0.9), mul(d, -0.3 - i * 0.3))), (0.75 - i * 0.08) * k, 0.06 * k, 0xff6a08, 0xffd060, 0xffffff, f, 0.4); for (const s of [1, -1]) P.disque(m(s * 0.13, 0.7, 1.26), 0.13 * k, 0xffffff, f);
}
// Arc brisé entre deux pieds ; g : part construite depuis le sol, h : hauteur de la clé.
function ogive(P, A, B, h, g, w, rgb, a) {
  if (g <= 0 || a <= 0) return; const cle = off(mix(A, B, 0.5), 0, h, 0), n = Math.max(2, Math.ceil(12 * g));
  for (const p of [A, B]) { const z = Array.from({ length: n + 1 }, (_, i) => { const s = g * i / n, q = s * Math.PI / 2; return [p[0] + (cle[0] - p[0]) * (1 - Math.cos(q)), p[1] + h * Math.sin(q) ** 0.92, p[2] + (cle[2] - p[2]) * (1 - Math.cos(q))]; }); for (let i = 0; i < n; i++) P.os(z[i], z[i + 1], w, w, rgb, a); P.ligne(z, w * 0.4, 0xfff0c8, 0.35 * a); }
}

Object.assign(FxPlus.prototype, {
  ennemis() { return W.foule.filter(e => !e.ami); },

  // --- Pyromancie : le lanceur brûle, un oeuf de braise se forme de ses cendres, le phénix en naît, chasse, puis redevient le lanceur.
  routePhenix(t) {
    const o = this.origin; this.route ||= [[0, 1.6, 0], [0, 7, 3], ...[...this.ennemis()].map(e => [e.p[0], 2.6, e.p[2]]).sort((a, b) => Math.atan2(a[0], a[2]) - Math.atan2(b[0], b[2])), [0, 11, -4], [0, 1.9, 0]].map(p => add(o, p));
    const R = this.route, u = borne((t - 52) / 118) * (R.length - 1), i = Math.min(R.length - 2, u | 0), s = u - i, [a, b, c, d] = [R[Math.max(0, i - 1)], R[i], R[i + 1], R[Math.min(R.length - 1, i + 2)]];
    return [0, 1, 2].map(n => 0.5 * (2 * b[n] + (c[n] - a[n]) * s + (2 * a[n] - 5 * b[n] + 4 * c[n] - d[n]) * s * s + (3 * b[n] - a[n] - 3 * c[n] + d[n]) * s ** 3));
  },
  renaissance_du_phenix() {
    const a = this.age, o = this.origin; if (a > 20 && a < 184) W.caster.hidden = 2;
    if (a < 24) for (let i = 0; i < 6; i++) this.un('flame', add(off(o, 0, rnd() * 1.8, 0), [gauss() * 0.25, 0, gauss() * 0.25]), [0, 0.06, 0]);
    if (a === 21) for (let i = 0; i < 40; i++) this.un('large_smoke', add(off(o, 0, rnd() * 1.8, 0), this.jit(0.4)), [0, -0.03, 0]);
    if (a > 24 && a < 50) { this.aspire(off(o, 0, 1.6, 0), 8, a % 2 ? 0xff5a08 : 0xffd060, 5, 9); W.secousse = 0.03 * (a - 24) / 26; } else W.secousse = 0;
    if (a === 50) { this.gerbe(off(o, 0, 1.6, 0), 60, 0xff7a18, 0.4, 0.4, 20, 0.4); this.coque = Array.from({ length: 22 }, () => { const d = this.dir3(0.4); return { d, w: rnd() * 9 }; }); W.secousse = 0.15; }
    if (a > 52 && a < 172) {
      const p = this.routePhenix(a); for (let i = 0; i < 4; i++) this.un(i < 2 ? 'flame' : 'small_flame', add(p, this.jit(1.6)), [0, -0.03, 0]); this.glow(add(p, this.jit(2)), 0xffb030, 0.2, 0.9, 22, 0, -0.05, 0);
      if (p[1] < 5) (this.trace ||= []).push({ p: [p[0], 0, p[2]], ne: a });
      for (const e of this.ennemis()) if (!e.feu && len([p[0] - e.p[0], 0, p[2] - e.p[2]]) < 2.2) { e.feu = a; this.gerbe(off(e.p, 0, 1, 0), 24, 0xff7a18, 0.34, 0.28, 14, 0.4); this.un('lava', off(e.p, 0, 1, 0)); }
    }
    for (const e of this.ennemis()) if (e.feu && a - e.feu < 60) this.un('flame', add(off(e.p, 0, rnd() * 1.8, 0), [gauss() * 0.3, 0, gauss() * 0.3]), [0, 0.05, 0]);
    if (a === 184) { this.gerbe(off(o, 0, 1, 0), 30, 0xffd060, 0.3, 0.2, 18, 0.5); this.plumes = Array.from({ length: 16 }, () => ({ p: add(o, [gauss() * 1.8, 3 + rnd() * 2.5, gauss() * 1.8]), w: rnd() * 6 })); }
    return a < 230;
  },
  renaissance_du_phenix_rubans(P, t) {
    const o = this.sol(), c = off(o, 0, 1.7, 0);
    if (t < 26) { const f = enveloppe(t, 8, 18, 26); for (let i = 0; i < 9; i++) { const q = TAU * i / 9 + t * 0.1; pic(P, auSol(o, 0.5, q), norm(auSol([0, 2.4, 0], -0.5, q)), 1.7 + 0.8 * hasard(i, t | 0), 0.3, 0xff4a04, 0xffa020, 0xfff0a0, 0.8 * f, 0.3); } }
    // Oeuf de braise : coque de plaques sombres entre lesquelles la lumière passe de plus en plus.
    if (t > 26 && t < 50.5) { const g = sortir((t - 26) / 16), b = 0.5 + 0.5 * Math.sin(t * (0.5 + t * 0.012)), M = 8, K = 12, p = (i, j, k) => { const u = Math.PI * i / M, q = TAU * j / K + (i % 2) * 0.26, r = 1.5 * g * k * (1 + 0.04 * b); return add(c, [Math.sin(u) * Math.cos(q) * r, Math.cos(u) * r * (Math.cos(u) > 0 ? 1.55 : 1.15), Math.sin(u) * Math.sin(q) * r]); }; P.disque(c, 3 + 2 * b, 0xff6a08, 0.6 * g); P.disque(c, 2.2, 0xfff0b0, g * (0.4 + 0.6 * b)); for (let i = 0; i < M; i++) for (let j = 0; j < K; j++) { const e = 1 + 0.25 * borne((t - 40) / 10) * hasard(i, j), A = p(i, j, e), B = p(i, j + 1, e), C = p(i + 1, j, e), D = p(i + 1, j + 1, e), m = mix(A, D, 0.5), z = [A, B, D, C].map(q => mix(q, m, 0.1 + 0.25 * borne((t - 30) / 20))), v = melRgb(0x3a0c04, 0xa83008, hasard(j, i) * 0.6 + 0.4 * b); P.tri(z[0], z[1], z[2], v, g, g, g); P.tri(z[0], z[2], z[3], v, g, g, g); } }
    for (const q of this.coque || []) { const l = t - 50; if (l > 0 && l < 26) { const p = add(c, add(mul(q.d, l * 0.24), [0, -0.012 * l * l, 0])); if (p[1] > 0) pic(P, p, norm([Math.sin(q.w + l * 0.4), Math.cos(q.w + l * 0.4), 0.3]), 0.7, 0.25, 0x5a1406, 0xc84008, 0xffc040, 1 - l / 26, 0.5); } }
    // Sillage : des flammes restent là où il est passé.
    (this.trace || []).forEach((q, i) => { const u = t - q.ne; if (u < 0 || u > 64) return; const f = enveloppe(u, 3, 34, 64); for (let j = 0; j < 2; j++) pic(P, add(q.p, [(hasard(i, j) - 0.5) * 1.3, 0, (hasard(j, i) - 0.5) * 1.3]), norm([0.35 * Math.sin(t * 0.4 + i), 1, 0.35 * Math.cos(t * 0.33 + i * 2)]), (1 + 1.1 * hasard(i, j, t / 2 | 0)) * f, 0.34, 0xd83004, 0xff9018, 0xffe890, 0.85 * f, 0.3); P.disque(off(q.p, 0, 0.3, 0), 1.3, 0xff5008, 0.22 * f); });
    if (t > 50 && t < 186) { const p = this.routePhenix(t), v = sub(this.routePhenix(t + 0.5), this.routePhenix(t - 0.5)), n = sub(this.routePhenix(t + 5), p), fin = borne((t - 160) / 12), g = sortir((t - 50) / 10); phenix(P, p, len(v) < 0.05 || fin > 0.8 ? [0, 0.35, 1] : v, (0.4 + 1.25 * g) * (1 - 0.35 * fin), t, g * (1 - borne((t - 176) / 10)), borne(cross(norm([v[0], 0, v[2]]), norm([n[0], 0, n[2]]))[1] * 1.4, -0.9, 0.9) || 0, fin); }
    // Le lanceur revient : deux ailes de braise s'éteignent dans son dos.
    const b = this.corps(), r = enveloppe(t - 182, 5, 24, 46); if (r > 0) for (const s of [1, -1]) for (let i = 0; i < 7; i++) pic(P, off(b, s * 0.15, 1.3, -0.2), norm([s * (0.6 + i * 0.12), 1.1 - i * 0.3, -0.35]), (2.3 - i * 0.17) * r, 0.16, 0xe04806, 0xffb030, 0xfff0b0, r, 0.5);
    for (const q of this.plumes || []) { const l = t - 184; if (l > 0 && l < 44) { const p = off(q.p, Math.sin(l * 0.16 + q.w) * 0.5, -l * 0.075, 0); if (p[1] > 0.05) pic(P, p, norm([Math.cos(l * 0.16 + q.w), 0.25, 0.3]), 0.6, 0.12, 0xff5a08, 0xffc040, 0xffffff, 1 - l / 44, 0.5); } }
  },

  // --- Luminomancie : une cathédrale de lumière se bâtit autour des alliés. Elle dure, soigne et repousse ; rien n'explose.
  cathedrale_celeste() {
    const a = this.age, o = this.origin;
    if (a > 4 && a < 62) for (const s of [1, -1]) for (let i = 0; i < 6; i++) if (rnd() < 0.5) { const z = -12.5 + i * 5; if (a > 4 + i * 5) this.glow(off(o, s * 6 + gauss() * 0.4, Math.min(11, (a - 4 - i * 5) * 0.4), z + gauss() * 0.4), 0xffe090, 0.18, 0.9, 12, 0, -0.05, 0); }
    if (a === 26) for (const e of this.ennemis()) if (Math.abs(e.p[0]) < 9 && Math.abs(e.p[2]) < 14) e.v = [(e.p[0] < 0 ? -1 : 1) * 0.5, 0.35, 0];
    // Les ennemis avancent et butent contre les vitraux.
    if (a > 60 && a < 170) this.ennemis().forEach((e, i) => { if (e.v) return; const mur = 7.6, s = Math.sign(e.p[0]) || 1; if (Math.abs(e.p[0]) > mur) e.p[0] -= s * 0.1; else { e.v = [s * 0.42, 0.28, 0]; const h = [s * 6.2, 1.2, e.p[2]]; (this.heurts ||= []).push({ p: h, s, ne: a }); this.gerbe(h, 12, 0xffe090, 0.22, 0.16, 12); } });
    if (a > 60 && a < 172 && a % 4 === 0) for (const p of [W.caster.pos, ...W.foule.filter(e => e.ami).map(e => e.p)]) this.un(rnd() < 0.3 ? 'heart' : 'end_rod', add(off(p, 0, 1.4, 0), this.jit(0.6)), [0, 0.05, 0]);
    if (a > 60 && a < 176 && a % 2) this.glow(off(o, gauss() * 2.6, 3 + rnd() * 9, gauss() * 6), 0xfff0c0, 0.1, 0.9, 40, 0.004, -0.025, 0);
    if (a > 176 && a < 210) for (let i = 0; i < 6; i++) { const s = rnd() < 0.5 ? 6 : -6; this.glow(off(o, s, rnd() * 12, -13 + rnd() * 26), [0xffe090, 0x60a0ff, 0xff6a80, 0x70e0a0][rnd() * 4 | 0], 0.2, 0.9, 30, 0, 0.09, 0); }
    return a < 225;
  },
  cathedrale_celeste_rubans(P, t) {
    const o = this.sol(), fin = 1 - borne((t - 176) / 36), pierre = 0xf4e4bc, or = 0xffc040, V = [0x3868e8, 0xe83850, 0xffb020, 0x28b070, 0x9048d8], L = 6, H = 13;
    const q = (x, y, z) => off(o, x, y, z), pose = i => sortir((t - 4 - i * 5) / 30), parts = [], vit = (A, B, C, i, a) => { P.tri(A, B, C, V[((i % 5) + 5) % 5], a, a, a); };
    // Les travées se posent l'une après l'autre, de l'arrière vers l'avant.
    for (let i = 0; i < 6; i++) {
      const z = -12.5 + i * 5, g = pose(i), a = 0.92 * fin; if (g <= 0) continue;
      for (const s of [1, -1]) parts.push([P.loin(q(s * L, 4, z)), () => {
        const h = 7.5 * g; P.os(q(s * L, 0, z), q(s * L, h, z), 0.34, 0.3, pierre, a); for (const [x, y] of [[0.38, 0], [-0.38, 0], [0, 0.38], [0, -0.38]]) P.ligne([q(s * L + x, 0, z + y), q(s * L + x, h, z + y)], 0.08, 0xffe8b0, 0.4 * a); P.os(q(s * L, 0, z), q(s * L, 0.6, z), 0.62, 0.5, 0xd8b870, a); if (g > 0.95) P.os(q(s * L, 7.2, z), q(s * L, 7.8, z), 0.35, 0.6, or, a);
        // Arc-boutant et sa flèche
        const b = borne((t - 26 - i * 5) / 14); if (b > 0) { const p = Array.from({ length: 9 }, (_, k) => { const e = b * k / 8; return q(s * (L + 4.2 * e), 8.6 - 4.6 * e * e, z); }); for (let k = 0; k < 8; k++) P.os(p[k], p[k + 1], 0.16, 0.18, pierre, a); P.os(q(s * (L + 4.2), 0, z), q(s * (L + 4.2), 4.6 * b, z), 0.36, 0.26, pierre, a); pic(P, q(s * (L + 4.2), 4.4 * b, z), SOL, 2.4 * b, 0.34, 0xd8b870, 0xfff4d8, 0xffffff, a, 0.05); }
      }]);
      // Voûte : arcs brisés au-dessus de la nef, en croix d'une travée à l'autre
      const v = borne((t - 30 - i * 5) / 18); parts.push([P.loin(q(0, 11, z)), () => { ogive(P, q(-L, 7.5, z), q(L, 7.5, z), H - 7.5, v, 0.2, pierre, a); if (i < 5) { ogive(P, q(-L, 7.5, z), q(L, 7.5, z + 5), H - 7.6, borne(v * 1.1 - 0.1), 0.11, or, a); ogive(P, q(L, 7.5, z), q(-L, 7.5, z + 5), H - 7.6, borne(v * 1.1 - 0.1), 0.11, or, a); } }]);
      // Vitraux entre deux piliers : losanges colorés dans une ogive
      if (i < 5) for (const s of [1, -1]) parts.push([P.loin(q(s * L, 4, z + 2.5)), () => {
        const e = borne((t - 46 - i * 4) / 14); if (!e) return; const cote = y => y < 4.6 ? 1.75 : 1.75 * Math.sqrt(Math.max(0, 1 - ((y - 4.6) / 2.6) ** 2)), nb = 9, he = 6.2 / nb, choc = Math.max(0, ...(this.heurts || []).filter(c => c.s === s && Math.abs(c.p[2] - z - 2.5) < 2.6).map(c => 1 - (t - c.ne) / 14)), al = (0.42 + 0.1 * Math.sin(t * 0.08 + i) + 0.45 * Math.min(1, choc)) * fin;
        for (let k = 0; k < nb * e; k++) { const y0 = 1 + k * he, y1 = y0 + he, a0 = cote(y0), a1 = cote(y1), m = (y0 + y1) / 2, am = cote(m), X = (w, y) => q(s * L, y, z + 2.5 + w); vit(X(-a0, y0), X(a0, y0), X(0, m), k * 2 + i, al); vit(X(-a1, y1), X(a1, y1), X(0, m), k * 2 + i + 1, al); vit(X(-a0, y0), X(-a1, y1), X(0, m), k + i + 3, al); vit(X(a0, y0), X(a1, y1), X(0, m), k + i + 4, al); P.ligne([X(-a0, y0), X(0, m), X(a1, y1)], 0.035, 0xffe8b0, 0.8 * fin); P.ligne([X(a0, y0), X(0, m), X(-a1, y1)], 0.035, 0xffe8b0, 0.8 * fin); }
        if (e >= 1) ogive(P, q(s * L, 1, z + 0.6), q(s * L, 1, z + 4.4), 6.4, 1, 0.07, or, 0.9 * fin);
        // Lumière colorée jetée au sol de la nef
        for (let k = 0; k < 5; k++) { const x = s * (0.8 + k * 0.95), w = 0.42, zz = z + 2.5 + 0.3 * Math.sin(k + t * 0.01), c = V[(k + i) % 5], b = 0.3 * e * fin; P.tri(q(x - w, 0.04, zz - 1.4), q(x + w, 0.04, zz - 1.4), q(x + w, 0.04, zz + 1.4), c, b, b, b); P.tri(q(x - w, 0.04, zz - 1.4), q(x + w, 0.04, zz + 1.4), q(x - w, 0.04, zz + 1.4), c, b, b, b); }
      }]);
    }
    // Façades : rosace, deux flèches
    for (const [z, d] of [[-13.2, 34], [13.2, 62]]) { const g = borne((t - d) / 26); if (g > 0) parts.push([P.loin(q(0, 8, z)), () => {
      const c = q(0, 8.4, z), r = 3.3 * sortir(g), a = fin, p = (e, w) => add(c, [Math.cos(w) * e, Math.sin(w) * e, 0]), N = 12;
      for (let i = 0; i < N; i++) { const w = TAU * i / N + Math.PI / 12, x = Math.PI / N, al = 0.55 * a; vit(p(r * 0.3, w), p(r * 0.68, w - x * 0.8), p(r * 0.68, w + x * 0.8), i, al); vit(p(r * 0.68, w - x * 0.8), p(r * 0.95, w), p(r * 0.68, w + x * 0.8), i + 1, al); vit(p(r * 0.95, w), p(r * 0.97, w + 2 * x), p(r * 0.68, w + x), i + 3, al); P.ligne([p(r * 0.28, w + x), p(r, w + x)], 0.07, 0xffe8b0, a); P.arc(p(r * 0.72, w), r * 0.2, 0.05, or, a, 0, TAU, [1, 0, 0], SOL); }
      for (const [e, w] of [[1, 0.26], [0.28, 0.12]]) P.arc(c, r * e, w, pierre, a, 0, TAU, [1, 0, 0], SOL); P.disque(c, r * 0.5, 0xfff4d0, 0.5 * a);
      ogive(P, q(-L, 0, z), q(L, 0, z), 14.5, g, 0.26, pierre, a); if (z > 0) ogive(P, q(-1.8, 0, z), q(1.8, 0, z), 4.2, g, 0.2, or, a);
      for (const s of [1, -1]) { P.os(q(s * (L + 1), 0, z), q(s * (L + 1), 12 * g, z), 0.95, 0.75, pierre, a); if (g > 0.5) { const h = (g - 0.5) * 2; pic(P, q(s * (L + 1), 12 * g - 0.2, z), SOL, 7 * h, 1.05, 0xd8b870, 0xfff4d8, 0xffffff, a, 0.02); P.disque(q(s * (L + 1), 12 * g + 7 * h, z), 1.1, 0xfff0c0, 0.9 * a); } }
    }]); }
    // Rayons obliques à travers la nef
    const ra = enveloppe(t - 70, 20, 100, 124); if (ra > 0) for (let i = 0; i < 5; i++) { const z = -10 + i * 5; P.ligne([q(-L, 8.5, z), q(3.5, 0, z + 0.8)], 0.5, V[i], 0.16 * ra, null, 0.03 * ra, 1.7); }
    parts.sort((x, y) => y[0] - x[0]).forEach(p => p[1]());
    for (const h of this.heurts || []) { const u = t - h.ne; if (u >= 0 && u < 14) for (let i = 0; i < 3; i++) P.arc(add(o, h.p), 0.3 + (u - i * 2 > 0 ? (u - i * 2) * 0.22 : 0), 0.09, 0xffffff, 1 - u / 14, 0, TAU, [0, 0, 1], SOL); }
  },

  // --- Furie Nocturne : le monde s'éteint, une ombre passe de proie en proie, silence, puis toutes les coupes s'ouvrent en même temps.
  coupes() { return this.liste ||= (() => { const E = this.ennemis(), L = []; let p = off(this.origin, 0, 1, 0); for (let i = 0; i < 12; i++) { const e = E[(i * 5 + (i > 5 ? 2 : 0)) % E.length], c = off(e.p, 0, 1.1, 0), d = norm(sub(c, p)), q = add(c, mul(d, 2.6)); L.push({ e, de: p, a: q, c, t: 22 + i * 4.5, ang: i * 2.1 + 0.5 }); p = off(q, 0, 0.25 * (i % 3), 0); } return L; })(); },
  nuit_sans_fin() {
    const a = this.age, o = this.origin, F = 98; W.voile = a < F ? borne(a / 9) : Math.max(0, 1 - (a - F) / 16); W.secousse = a >= F && a < F + 14 ? 0.35 * (1 - (a - F) / 14) : 0;
    const L = this.coupes(); if (a > 12 && a < 84) W.caster.hidden = 2;
    if (a < 14) for (let i = 0; i < 6; i++) this.un('large_smoke', add(off(o, 0, rnd() * 1.8, 0), this.jit(0.3)), [0, 0.02, 0]);
    if (a === 84) for (let i = 0; i < 18; i++) this.un('large_smoke', add(off(o, 0, rnd() * 1.6, 0), this.jit(0.4)));
    for (const c of L) if (a === Math.ceil(c.t + 3)) for (let i = 0; i < 4; i++) this.un('electric_spark', c.c, [gauss() * 0.5, gauss() * 0.5, gauss() * 0.5]);
    if (a === F) for (const e of this.ennemis()) { const c = off(e.p, 0, 1.1, 0); this.gerbe(c, 26, 0x8a4dff, 0.3, 0.45, 16, 0.1); this.gerbe(c, 12, 0xffffff, 0.2, 0.6, 10, 0.1); e.v = [e.p[0] * 0.02, 0.45, e.p[2] * 0.02]; }
    return a < 135;
  },
  nuit_sans_fin_rubans(P, t) {
    const F = 98, L = this.coupes(), ouvre = t >= F, g = ouvre ? 1 - borne((t - F) / 24) : 1;
    // Deux yeux s'allument à la place du lanceur, puis partent.
    if (t > 8 && t < 23) { const c = off(this.origin, 0, 1.55, 0.3), a = enveloppe(t - 8, 5, 12, 15), [x] = P.axes(c); for (const s of [1, -1]) { P.ligne([add(c, mul(x, s * 0.1)), add(off(c, 0, 0.09, 0), mul(x, s * 0.34))], 0.1, 0xc8ff60, a, null, a, 0.02); P.disque(add(c, mul(x, s * 0.2)), 0.5, 0x90ff50, 0.6 * a); } }
    L.forEach((c, i) => {
      const u = (t - c.t) / 4.5; if (u < 0) return; const k = borne(u), p = mix(c.de, c.a, k), d = norm(sub(c.a, c.de));
      // Traînée : fil net suspendu dans l'air
      if (g > 0) { const f = ouvre ? g : 0.35 + 0.65 * Math.max(0, 1 - (t - c.t) / 14); const m = mix(c.de, p, 0.5); for (const b of [c.de, p]) { P.ligne([m, b], ouvre ? 0.5 * g : 0.13, 0x7a40ff, 0.8 * f, null, 0.8 * f, 0.02); P.ligne([m, b], ouvre ? 0.16 * g : 0.03, 0xf4ecff, f, null, f, 0.01); } }
      if (u < 1.25) dragon(P, p, d, DRAGONS.ombre, u < 1 ? 1 : 1 - (u - 1) * 4, t, 0.95, 0.5, (i % 2 ? 1 : -1) * 0.8, 0.55, 0.5);
      // Images fantômes derrière lui
      if (u < 2.4) for (let j = 1; j < 3; j++) { const v = borne(u - j * 0.3); if (v > 0) dragon(P, mix(c.de, c.a, v), d, DRAGONS.ombre, 0.3 * (1 - j * 0.3) * borne(2.4 - u), t, 0.9, 0, (i % 2 ? 1 : -1) * 0.8, 0.55, 0.5); }
      // Entaille : d'abord un trait fin, puis elle s'ouvre
      if (u > 0.6) { const [x, y] = P.axes(c.c), D = add(mul(x, Math.cos(c.ang)), mul(y, Math.sin(c.ang))), l = 2.6 * sortir((u - 0.6) * 2) * (ouvre ? 1.6 : 1), w = ouvre ? 0.75 * enveloppe(t - F, 2, 4, 24) : 0.05, N = cross(D, P.vers(c.c)), A = sub(c.c, mul(D, l)), B = add(c.c, mul(D, l)), f = g; for (const [e, col] of [[1, 0x6a30ff], [0.55, 0xb898ff], [0.25, 0xffffff]]) { const m = mul(N, w * e); P.tri(A, add(c.c, m), B, col, 0, f, 0); P.tri(A, sub(c.c, m), B, col, 0, f, 0); } P.ligne([A, c.c, B], 0.04, 0xffffff, 0.9 * f, null, 0.2 * f, 0.02); }
    });
    // Le lanceur se tient debout, lame de plasma baissée, dans le silence.
    const s = enveloppe(t - 84, 3, 34, 48); if (s > 0) { const b = this.corps(), h = off(b, 0.42, 0.85, 0.15); P.ligne([h, off(h, 0.55, -0.7, 0.9)], 0.13, 0x8a4dff, s, null, s, 0.03); P.ligne([h, off(h, 0.55, -0.7, 0.9)], 0.04, 0xffffff, s, null, s, 0.01); const e = off(b, 0, 1.62, 0.28); for (const q of [1, -1]) P.disque(off(e, q * 0.12, 0, 0), 0.22, 0xc8ff60, s); }
  },

  // --- Dragon Blanc : une vague de glace part devant le lanceur, un dragon sur sa crête, et se fige en plein déferlement.
  crete_glace(t) { return -1 + 28 * Math.pow(borne((t - 16) / 62), 0.85); },
  ere_glaciaire() {
    const a = this.age, o = this.origin, z = this.crete_glace(a), dem = 4 + 0.27 * z; W.voile = 0.75 * borne(a / 30) * (1 - borne((a - 190) / 40)); W.secousse = a > 16 && a < 78 ? 0.07 : a === 172 || a === 173 ? 0.2 : 0;
    if (a === 0) { this.champ = Array.from({ length: 120 }, (_, i) => { const zz = 1 + rnd() * 26, x = (rnd() * 2 - 1) * (4 + 0.27 * zz); return { b: off(o, x, -0.1, zz), z: zz, d: norm([gauss() * 0.25, 1, 0.5 + rnd() * 0.4]), h: 0.5 + rnd() * 1.5, w: 0.12 + rnd() * 0.14 }; }); }
    if (a > 16 && a < 80) { for (let i = 0; i < 8; i++) { const x = (rnd() * 2 - 1) * dem; this.un(i < 3 ? 'cloud' : 'snowflake', off(o, x, 0.5 + rnd() * 6, z + 3 + rnd() * 2), [gauss() * 0.1, 0.12, 0.3]); } this.glow(off(o, (rnd() * 2 - 1) * dem, 7, z + 2), 0xe0f6ff, 0.3, 0.8, 14, 0, 0.05, 0.2); }
    for (const e of this.ennemis()) if (!e.gel && z + 3.5 > e.p[2]) { e.gel = a; this.gerbe(off(e.p, 0, 1, 0), 14, 0xc8ecff, 0.24, 0.14, 12); }
    if (a > 80 && a < 172) for (let i = 0; i < 2; i++) this.un('snowflake', off(o, (rnd() * 2 - 1) * 12, 9 * rnd() + 2, 8 + rnd() * 24), [0.03, -0.06, 0]);
    // Le gel casse d'un coup, sans souffle : la vague s'écroule en blocs sur place.
    if (a === 172) { this.blocs = Array.from({ length: 90 }, () => { const s = rnd(), x = (rnd() * 2 - 1) * 11; return { p: off(o, x, 1 + s * 8, 21 + s * 10), v: [gauss() * 0.06, rnd() * 0.08, 0.05 + rnd() * 0.16], h: 1 + rnd() * 2.4, w: 0.4 + rnd() * 0.65, s: rnd() * 9 }; }); for (let i = 0; i < 50; i++) this.un('cloud', off(o, (rnd() * 2 - 1) * 12, rnd() * 2, 22 + rnd() * 9), [gauss() * 0.15, 0.03, 0.1]); }
    return a < 232;
  },
  ere_glaciaire_rubans(P, t) {
    const o = this.sol(), z0 = this.crete_glace(t), fige = borne((t - 74) / 10), f = t < 172 ? 1 : 0, L = norm([0.4, 0.8, -0.45]);
    // Chemin gelé, qui s'élargit derrière la vague
    const pl = 1 - borne((t - 190) / 40); if (z0 > 0) { const n = 14; for (let i = 0; i < n; i++) { const a = z0 * i / n, b = z0 * (i + 1) / n, A = 4 + 0.27 * a, B = 4 + 0.27 * b, c = i % 2 ? 0x8cc8f0 : 0x6cb0e4, v = 0.55 * pl; P.tri(off(o, -A, 0.05, a), off(o, A, 0.05, a), off(o, B, 0.05, b), c, v, v, v); P.tri(off(o, -A, 0.05, a), off(o, B, 0.05, b), off(o, -B, 0.05, b), c, v, v, v); for (const s of [1, -1]) { const e = 1.2 + 1.6 * hasard(i, s + 1), g = 1.2 + 1.6 * hasard(i + 1, s + 1), I = off(o, s * A, 0.05, a), J = off(o, s * B, 0.05, b); P.tri(I, J, off(o, s * (B + g), 0.05, b), c, v, v, 0); P.tri(I, off(o, s * (B + g), 0.05, b), off(o, s * (A + e), 0.05, a), c, v, 0, 0); } } for (let i = 0; i < 9; i++) P.ligne(Array.from({ length: 9 }, (_, k) => off(o, (hasard(i) * 2 - 1) * (4 + 0.03 * z0 * k) + (hasard(i, k) - 0.5) * 1.6, 0.08, z0 * k / 8)), 0.05, 0xf4fdff, 0.8 * pl, SOL); }
    for (const p of this.champ || []) if (z0 > p.z) P.cristal(p.b, p.d, p.h * sortir((z0 - p.z) / 3), p.w, 0.9 * pl);
    for (const e of this.ennemis()) if (e.gel) { const g = sortir((t - e.gel) / 6) * f; if (g > 0) { const b = e.p, S = [[-0.7, -0.6], [0.75, -0.5], [0.6, 0.7], [-0.65, 0.6]]; for (let i = 0; i < 4; i++) { const [x, y] = S[i], [u, v] = S[(i + 1) % 4], A = off(b, x, 0, y), B = off(b, u, 0, v), C = off(b, x * 0.7, 2.5 * g, y * 0.7), D = off(b, u * 0.7, 2.3 * g, v * 0.7), c = [0x6ab8f0, 0xb8e8ff, 0x8cd0ff, 0x4a98e0][i]; P.tri(A, B, D, c, 0.5, 0.5, 0.5); P.tri(A, D, C, c, 0.5, 0.5, 0.5); P.ligne([A, C, D], 0.035, 0xf4fdff, 0.9); } } }
    if (t > 15 && f) {
      // Corps de la vague : profil courbé, crête qui retombe vers l'avant
      const pousse = sortir((t - 15) / 26), hh = 0.55 + 0.45 * borne(z0 / 24), prof = [[-7.5, 0], [-5.6, 0.9], [-3.8, 2.5], [-2.3, 4.6], [-0.9, 6.8], [0.8, 8.5], [2.9, 9.2], [4.8, 8.6], [5.9, 7.1]], N = 18, dem = 4.5 + 0.27 * z0, G = Array.from({ length: N + 1 }, (_, i) => { const x = i / N * 2 - 1, bord = Math.sqrt(1 - 0.72 * x * x), on = 1 + (1 - fige) * 0.07 * Math.sin(t * 0.35 + i * 1.3); return prof.map(([z, y], k) => off(o, x * dem + (hasard(i, k) - 0.5) * 0.5, y * hh * pousse * bord * on * (0.9 + 0.22 * hasard(i, 3)), z0 + z * hh * (0.6 + 0.4 * bord) - 2.6 * x * x + (hasard(k, i) - 0.5) * 0.4)); }), F = [];
      for (let i = 0; i < N; i++) for (let k = 0; k < prof.length - 1; k++) for (const T of [[G[i][k], G[i + 1][k], G[i + 1][k + 1]], [G[i][k], G[i + 1][k + 1], G[i][k + 1]]]) { const n = norm(cross(sub(T[1], T[0]), sub(T[2], T[0]))), r = k / 7; F.push([P.loin(T[0]), T, melRgb(0x1a58b0, 0xc8f0ff, borne(0.75 * r + 0.3 * hasard(i, k, T.length)), 0.6 + 0.6 * Math.abs(dot3(n, L)))]); }
      F.sort((a, b) => b[0] - a[0]).forEach(([, T, c]) => P.tri(...T, c, 0.93, 0.93, 0.93));
      for (let i = 0; i <= N; i++) { const b = G[i][8], h = (0.9 + 1.6 * hasard(i, 11)) * pousse; P.cristal(b, norm([(hasard(i, 2) - 0.5) * 0.3, -1, 0.35]), h, 0.24, 0.95); P.cristal(G[i][6], norm([(hasard(i, 5) - 0.5) * 0.5, 1, 0.7]), 0.8 + 1.5 * hasard(i, 12), 0.22, 0.95); if (i) P.ligne([G[i - 1][7], G[i][7]], 0.12, 0xf4fdff, 0.9); }
      // Dragon sur la crête : il tire la vague, puis reste pris dedans, gelé en plein élan
      const td = Math.min(t, 80); dragon(P, off(o, 0, 9.6 * hh * pousse + 0.5, z0 + 3.2), [0.12 * Math.sin(td * 0.07), -0.05, 1], DRAGONS.glace, borne((t - 24) / 8), td, 1.9, 0.9, 0.18 * Math.sin(td * 0.09), 0);
    }
    for (const e of this.blocs || []) { const l = t - 172, y = e.p[1] + e.v[1] * l - 0.03 * l * l, w = y > 0.2 ? e.s + l * 0.18 : e.s, p = [e.p[0] + e.v[0] * l, Math.max(0.15, y), e.p[2] + e.v[2] * Math.min(l, 18)]; if (l > 0) P.cristal(p, norm([Math.sin(w), 0.5 + Math.cos(w) * 0.5, Math.cos(w * 0.7)]), e.h, e.w, 0.95 * (1 - borne((l - 30) / 28))); }
  },

  // --- Dragon Noir : le sol se déchire derrière le lanceur, une tête colossale en sort, balaie tout de son rayon, mord et redescend.
  // Trois balayages, du plus loin au plus près (mêmes calculs que Scenes.java).
  rayon(t) {
    const u = borne((t - 78) / 54) * 2.9999, n = u | 0, k = u - n, D = [20, 13, 6], a = -1.15 + 2.3 * doux(k);
    return { th: n % 2 ? -a : a, d: n < 2 ? D[n] + (D[n + 1] - D[n]) * borne((k - 0.8) / 0.2) : D[n] };
  },
  geant(t) {
    const o = this.origin, sort = doux((t - 26) / 28), mord = doux((t - 146) / 9), retour = doux((t - 164) / 30), { th, d: loin } = this.rayon(t), but = t > 74 && t < 136 ? add(o, [Math.sin(th) * loin, 0, Math.cos(th) * loin]) : add(o, [0, 0, 16]);
    let q = add(o, [0.8 * Math.sin(t * 0.05), -9 + 25 * sort + 0.5 * Math.sin(t * 0.08) + 2 * enveloppe(t - 134, 10, 12, 16), -4 - 2 * enveloppe(t - 134, 10, 12, 16)]); if (t > 74 && t < 136) q = add(q, [Math.sin(th) * 3.5 * enveloppe(t - 74, 8, 52, 62), 0, 0]);
    q = mix(q, add(o, [0, 5.6, 11]), mord); q = off(mix(q, add(o, [0, -12, -11]), retour), 0, 15 * Math.sin(Math.PI * Math.min(1, retour * 1.15)), 0);
    return { q, but, d: t < 74 ? mix([0, -0.1, 1], [0, 0.5, 1], enveloppe(t - 50, 6, 18, 24)) : mord > 0 ? [0, -0.75 + 1.2 * retour, 1] : norm(sub(but, q)), th };
  },
  ragnarok() {
    const a = this.age, o = this.origin; W.voile = 0.85 * borne((a - 10) / 30) * (1 - borne((a - 175) / 30)); W.secousse = a < 26 ? 0.05 * a / 26 : a < 54 ? 0.12 : a >= 58 && a < 74 ? 0.14 : a > 78 && a < 130 ? 0.05 : a >= 154 && a < 166 ? 0.5 * (1 - (a - 154) / 12) : 0;
    if (a > 8 && a < 190) for (let i = 0; i < 3; i++) { const p = off(o, (rnd() * 2 - 1) * 9, 0.1, -10 + gauss() * 1.4); this.rise(p, rnd() < 0.5 ? 0xff3010 : 0xffa040, 0.24, 0.13); if (i === 0) this.un('large_smoke', p, [0, 0.09, 0]); }
    if (a === 28) this.rocs = Array.from({ length: 34 }, () => ({ p: off(o, (rnd() * 2 - 1) * 8, 0, -10 + gauss() * 2), v: [gauss() * 0.16, 0.5 + rnd() * 0.6, gauss() * 0.16], h: 0.4 + rnd() * 0.9, s: rnd() * 9 }));
    if (a >= 78 && a < 132) { const { but } = this.geant(a); (this.sillon ||= []).push({ p: but, ne: a }); this.gerbe(but, 5, 0xff5a18, 0.35, 0.2, 10, 0.7); this.un('lava', but); if (a % 2) this.un('large_smoke', but, [0, 0.12, 0]); for (const e of this.ennemis()) if (!e.brule && len(sub([but[0], 0, but[2]], [e.p[0], 0, e.p[2]])) < 4) { e.brule = a; e.v = [e.p[0] * 0.02, 0.6, 0.25]; } }
    if (a === 156) { this.gerbe(off(o, 0, 0.6, 14), 50, 0xff4a10, 0.4, 0.3, 18, 0.7); for (let i = 0; i < 26; i++) this.un('large_smoke', off(o, gauss() * 4, 0.3, 14 + gauss() * 4), [gauss() * 0.15, 0.03, gauss() * 0.15]); this.rocs2 = Array.from({ length: 26 }, () => ({ p: off(o, gauss() * 3, 0, 14 + gauss() * 3), v: [gauss() * 0.25, 0.35 + rnd() * 0.45, gauss() * 0.25], h: 0.3 + rnd() * 0.7, s: rnd() * 9 })); }
    return a < 215;
  },
  ragnarok_rubans(P, t) {
    const o = this.sol(), f = borne((t - 4) / 24) * (1 - borne((t - 186) / 26));
    // Gouffre de lave en dents de scie, bords soulevés
    if (f > 0) { const n = 16, b = (i, s, y = 0.07, k = 1) => { const e = i / n * 2 - 1; return off(o, e * 11 * borne(f * 1.4), y, -10 + s * k * f * (1 - e * e) * (2.8 + 1.1 * hasard(i, s + 2)) + 0.8 * Math.sin(i * 1.9)); }; for (let i = 0; i < n; i++) for (const s of [1, -1]) { const A = b(i, 0), B = b(i + 1, 0), C = b(i, s), D = b(i + 1, s); P.tri(A, B, D, 0xffb040, 1, 1, 0.9); P.tri(A, D, C, 0xff3a08, 1, 0.9, 0.9); const h = (0.4 + 1.5 * hasard(i, s + 5)) * f; pic(P, mix(C, D, 0.5), norm([0.2 * (hasard(i) - 0.5), 1, s * 0.75]), h + 0.3, 0.7, 0x1c1214, 0x46302e, 0xff5a20, f, 0.3); } P.disque(off(o, 0, 1, -10), 10, 0xff3008, 0.4 * f); for (let i = 0; i < 8; i++) { const z = Array.from({ length: 8 }, (_, k) => off(o, -9 + i * 2.6 + (hasard(i, k) - 0.5) * 1.7, 0.07, -10 + (i % 2 ? 1 : -1) * (2 + k * 1.1))); P.ligne(z, 0.22, 0xff4a10, 0.9 * f, SOL, 0, 0.02); } }
    for (const [R, t0] of [[this.rocs, 28], [this.rocs2, 156]]) for (const e of R || []) { const l = t - t0, p = add(e.p, [e.v[0] * l, e.v[1] * l - 0.022 * l * l, e.v[2] * l]); if (l > 0 && p[1] > -0.3) pic(P, p, norm([Math.sin(e.s + l * 0.2), Math.cos(e.s + l * 0.2), 0.4]), e.h, e.h * 0.45, 0x2a1c1c, 0x5a4440, 0xff5a20, 1, 0.45); }
    // Sillon de feu laissé par le rayon : il explose avec un temps de retard
    const S = this.sillon || []; for (let i = 0; i < S.length; i++) { const u = t - S[i].ne, g = 1 - borne((u - 40) / 40); if (i && g > 0) P.ligne([S[i - 1].p, S[i].p].map(p => off(p, 0, 0.07, 0)), 0.9, 0xff4a10, 0.8 * g, SOL, 0.8 * g, 0.9), P.ligne([S[i - 1].p, S[i].p].map(p => off(p, 0, 0.09, 0)), 0.25, 0xffe0a0, g, SOL, g, 0.25); const v = (u - 9) / 16; if (v > 0 && v < 1 && i % 2 === 0) for (let j = 0; j < 3; j++) pic(P, off(S[i].p, (hasard(i, j) - 0.5) * 2, 0, (hasard(j, i) - 0.5) * 2), norm([(hasard(i, j, 1) - 0.5) * 0.7, 1, (hasard(i, j, 2) - 0.5) * 0.7]), 5 * Math.sin(Math.PI * Math.sqrt(v)), 0.7, 0xd82004, 0xff8a20, 0xffe8a0, 0.9 * (1 - v), 0.25); }
    if (t > 26 && t < 198) {
      const G = this.geant(t), k = 4.6, rugit = enveloppe(t - 52, 5, 20, 26), tir = enveloppe(t - 78, 3, 50, 54), charge = enveloppe(t - 68, 9, 11, 14), mord = t > 140 && t < 153 ? 1 : 0;
      const d = norm(G.d), r = norm(cross(d, SOL)), u = cross(r, d), pos = sub(G.q, mul(add(mul(u, 0.95), mul(d, 3.5)), k)), g = dragon(P, pos, d, { ...DRAGONS.lave, buste: off(o, 0, -3, -10.5) }, 1, t, k, Math.max(rugit, 0.75 * tir, 0.5 * charge, mord));
      // Griffes agrippées au bord du gouffre
      const gr = enveloppe(t - 34, 8, 128, 144); if (gr > 0) for (const s of [1, -1]) { const m = off(o, s * 6.2, 0.7, -6.2), e = off(o, s * 7.5, 4.6 * gr, -9), b = off(o, s * 4.5, -2, -11); tube(P, [b, e, m], [1, 0.75, 0.7], DRAGONS.lave.corps[0], DRAGONS.lave.corps[1], gr, 7); for (let i = 0; i < 4; i++) pic(P, off(m, (i - 1.5) * 0.5, 0, 0.2), norm([(i - 1.5) * 0.35, -0.3, 1]), 2.1, 0.26, 0x8a7068, 0xf0e0d0, 0xffffff, gr, 0.3); }
      if (rugit > 0) for (let i = 0; i < 4; i++) { const l = t - 55 - i * 4; if (l > 0 && l < 14) { const x = norm(cross(g.avant, SOL)); P.arc(add(g.gueule, mul(g.avant, 2 + l * 1.5)), 1 + l * 1.1, 0.35, 0xff6a30, 0.8 * (1 - l / 14), 0, TAU, x, cross(x, g.avant)); } }
      if (charge > 0) { P.disque(g.gueule, 4 * charge, 0xff3010, 0.8 * charge); P.disque(g.gueule, 1.6 * charge, 0xfff0d8, charge); }
      if (tir > 0) { for (const [w, w1, c, a] of [[1.6, 2.6, 0xc01404, 0.55], [0.9, 1.5, 0xff4a10, 0.85], [0.35, 0.6, 0xfff0d8, 1]]) P.ligne([g.gueule, G.but], w * tir, c, a * tir, null, a * tir, w1 * tir); const D = sub(G.but, g.gueule), x = norm(cross(D, SOL)), y = norm(cross(x, D)); for (let i = 0; i < 3; i++) P.ligne(Array.from({ length: 24 }, (_, n) => { const e = n / 23, q = e * 11 - t * 0.9 + i * TAU / 3, R = 1.3 + 0.8 * e + 0.4 * hasard(n, i, t | 0); return add(add(g.gueule, mul(D, e)), add(mul(x, Math.cos(q) * R), mul(y, Math.sin(q) * R))); }), 0.13, 0xff2030, 0.9 * tir, null, 0.9 * tir, 0.13); P.disque(off(G.but, 0, 0.8, 0), 4.5, 0xff7a28, 0.9 * tir); P.disque(off(G.but, 0, 0.6, 0), 1.8, 0xffffff, tir); }
    }
  },
});

// ---------------------------------------------------------------- Comète de feu, Laser divin
// Portage de CometeDeFeuFx et LaserDivinFx.
Object.assign(HEREDITAIRES, {
  comete_de_feu: { voile: [0.08, 0.03, 0.01], nuit: 0.35, foules: [[2, 13], [-3, 11], [4, 10], [-1, 15], [5, 14], [-5, 13]], cam: { dist: 36, at: [2, 9, 6], pitch: .1, yaw: 1.1 } },
  laser_divin: { voile: [0.02, 0.02, 0.04], nuit: 0.4, foules: [[0, 12], [2, 16], [-2, 19], [1, 22], [-1, 9], [3, 20]], cam: { dist: 24, at: [0, 4, 6], pitch: .22, yaw: .95 } },
});
const COMETE = { R: 6, IMPACT: 24, FIN: 58 }, LASER = { DEBUT: 16, FIN: 16 + 60 + 8, PORTEE: 24 };
Object.assign(FxPlus.prototype, {
  ondeAuSol(P, o, t, duree, r, w, rgb, a) { this.onde(P, o, t, duree, r, w, rgb, a, [1, 0, 0], [0, 0, 1]); },

  // --- Pyromancie : couronne de feu autour du lanceur, comète en diagonale, explosion et geyser.
  cometeSol() { return off(this.origin, 0, -0.15, 12); },
  cometeCiel() { return off(this.cometeSol(), 8, 28, -4); },
  cometeTete(t) { const q = borne(t / COMETE.IMPACT); return mix(this.cometeCiel(), this.cometeSol(), q * q); },
  comete_de_feu() {
    const a = this.age, c = this.corps(), g = this.cometeSol();
    if (a < COMETE.IMPACT + 6) for (let i = 0; i < this.n(4); i++) { const q = rnd() * TAU; this.glow(auSol(c, 2 + gauss() * 0.2, q, 0.2), rnd() < 0.5 ? 0xff5008 : 0xffb030, 0.22, 0.9, 16, -Math.sin(q) * 0.06, 0.08 + rnd() * 0.06, Math.cos(q) * 0.06); }
    if (a < COMETE.IMPACT) { const h = this.cometeTete(a), back = norm(sub(this.cometeCiel(), g)); for (let i = 0; i < this.n(6); i++) this.glow(add(add(h, mul(back, rnd() * 4)), this.jit(0.6)), rnd() < 0.5 ? 0xff5008 : 0xffb030, 0.3, 0.85, 12); }
    if (a === COMETE.IMPACT) {
      this.glow(off(g, 0, 1, 0), 0xfff2c0, 2.6, 0.9, 6); this.gerbe(off(g, 0, 0.5, 0), this.n(70), 0xff5008, 0.4, 0.6, 18, 0.4); this.gerbe(off(g, 0, 0.5, 0), this.n(30), 0xffb030, 0.3, 0.35, 14, 0.6);
      W.secousse = 0.12; for (const e of this.ennemis()) if (len(sub(e.p, g)) < COMETE.R) { e.feu = a; e.v = mul(norm(off(sub(e.p, g), 0, 1.5, 0)), 0.5); }
    } else if (a === COMETE.IMPACT + 6) W.secousse = 0;
    if (a > COMETE.IMPACT && a < COMETE.IMPACT + 14 && a % 2 === 0) this.gerbe(off(g, 0, 0.3, 0), this.n(12), 0xff5008, 0.3, 0.7, 22, 2.2);
    if (a > COMETE.IMPACT && a < COMETE.FIN - 6) this.crete(g, COMETE.R * rnd(), this.n(2), [0xff5008, 0xc82000, 0xffb030], 0.24, 14, 0.05);
    return a < COMETE.FIN;
  },
  comete_de_feu_rubans(P, t) {
    const c = off(this.corps(), 0, 0.05, 0), g = off(this.cometeSol(), 0, 0.05, 0);
    const feu = enveloppe(t, 4, COMETE.IMPACT, COMETE.IMPACT + 8);
    if (feu > 0) { CERCLES.feu(P, c, t, 0.9 * feu); P.mur(c, 2.1, k => 1.6 + 0.9 * Math.abs(Math.sin(k * 0.5 + t * 0.4)), 0xff5008, 0.55 * feu, 60); P.mur(c, 1.7, k => 0.9 + 0.5 * Math.abs(Math.sin(k * 0.7 - t * 0.5)), 0xffb030, 0.45 * feu, 48); }
    const al = enveloppe(t, 4, COMETE.IMPACT, COMETE.IMPACT + 2);
    if (al > 0) { const r = 1 + (COMETE.R - 1) * Math.min(1, t / COMETE.IMPACT); P.arc(g, COMETE.R, 0.12, 0xc82000, 0.7 * al); P.arc(g, r, 0.22, 0xff5008, 0.85 * al); P.arc(g, r, 0.06, 0xfff2c0, 0.9 * al); }
    if (t < COMETE.IMPACT) {
      const h = this.cometeTete(t), back = norm(sub(this.cometeCiel(), this.cometeSol()));
      const queue = Array.from({ length: 14 }, (_, i) => add(add(h, mul(back, i * 0.6)), mul(this.up, Math.sin(i * 0.9 + t) * 0.08 * i)));
      P.ligne(queue, 1.3, 0xff5008, 0.85, null, 0, 0.1); P.ligne(queue, 0.5, 0xffb030, 0.95, null, 0, 0.05);
      P.disque(h, 2, 0xff5008, 0.55); P.disque(h, 1.1, 0xffb030, 0.9); P.disque(h, 0.55, 0xfff2c0, 1);
    }
    const l = t - COMETE.IMPACT;
    this.ondeAuSol(P, g, l, 14, COMETE.R + 0.5, 0.7, 0xff5008, 0.95);
    if (l >= 0 && l < 20) { const r = COMETE.R * sortir(l / 10), f = Math.max(0, 1 - l / 20); P.mur(g, r, 2.6 * f + 0.4, 0xff5008, 0.6 * f, 80); P.disque(off(g, 0, 1, 0), 4.5 * (1 - l / 20), 0xfff2c0, 0.6 * Math.max(0, 1 - l / 6)); P.arc(g, r * 0.6, 0.3, 0xffb030, 0.8 * f, 0, TAU); }
  },

  // --- Luminomancie : cathédrale de lumière autour du lanceur, puis rayon sacré depuis la main et la rosace.
  laserCote() { return norm(cross(this.devant || [0, 0, 1], SOL)); },
  laserRosace(c) { return off(sub(c, mul(this.devant || [0, 0, 1], 3.2)), 0, 4.6, 0); },
  laserRayon(t) { const eye = off(this.corps(), 0, 1.62, 0), d = norm([Math.sin(t * 0.05) * 0.25, -0.05, 1]); return [off(add(eye, mul(d, 0.7)), 0, -0.25, 0), add(eye, mul(d, LASER.PORTEE))]; },
  laser_divin() {
    const a = this.age, c = this.corps(), h = 6.5 * Math.min(1, a / LASER.DEBUT), side = this.laserCote(), dv = this.devant || [0, 0, 1];
    if (a < LASER.FIN - 4 && a % 2 === 0) this.spark(off(add(add(c, mul(side, (rnd() - 0.5) * 5)), mul(dv, (rnd() - 0.5) * 5)), 0, h, 0), 0xfff8e0, 0.1, 30);
    if (a >= LASER.DEBUT && a < LASER.FIN - 8) {
      const r = this.laserRayon(a); this.gerbe(r[1], this.n(6), 0xfff8e0, 0.22, 0.12, 10); if (a % 2 === 0) this.spark(add(r[1], this.jit(0.8)), 0xffc850, 0.12, 16);
      if (a % 5 === 1) for (const e of this.ennemis()) { const E = off(e.p, 0, 1, 0), s = sub(r[1], r[0]), k = borne(dot3(sub(E, r[0]), s) / dot3(s, s)); if (len(sub(E, add(r[0], mul(s, k)))) < 1.3 && !e.v) e.v = [0, 0.25, 0.3]; }
    }
    if (a === LASER.DEBUT) this.glow(this.laserRosace(c), 0xfff8e0, 1.6, 0.9, 6);
    return a < LASER.FIN;
  },
  laser_divin_rubans(P, t) {
    const c = off(this.corps(), 0, 0.05, 0), side = this.laserCote(), dv = this.devant || [0, 0, 1], m = sortir(t / LASER.DEBUT), vis = enveloppe(t, 2, LASER.FIN - 10, LASER.FIN), h = 6.5 * m, OR = 0xffc850, CIEL = 0x80e8ff, BL = 0xfff8e0;
    CERCLES.soleil(P, c, t, 0.9 * vis); P.arc(c, 3.4 * Math.min(1, m * 1.5), 0.1, OR, 0.8 * vis);
    for (const z of [-2.4, 0, 2.4]) {
      const base = add(c, mul(dv, z));
      for (const s of [-1, 1]) { const pied = add(base, mul(side, s * 2.8)); P.os(pied, off(pied, 0, h, 0), 0.3, 0.22, OR, 0.55 * vis); P.os(pied, off(pied, 0, h, 0), 0.08, 0.06, BL, 0.95 * vis); P.disque(off(pied, 0, h, 0), 0.35, BL, 0.8 * vis * m); }
      if (m > 0.6) { const am = (m - 0.6) / 0.4, n = Math.max(2, Math.round(20 * am)); const arche = Array.from({ length: n + 1 }, (_, i) => { const q = Math.PI * i / 20; return off(add(base, mul(side, -Math.cos(q) * 2.8)), 0, h + Math.sin(q) * 2, 0); }); P.ligne(arche, 0.24, OR, 0.7 * vis, null); P.ligne(arche, 0.07, BL, 0.95 * vis, null); }
    }
    if (m > 0.4) {
      const rm = (m - 0.4) / 0.6, R = this.laserRosace(c);
      P.disque(R, 2.4 * rm, CIEL, 0.35 * vis); P.arc(R, 1.6 * rm, 0.1, CIEL, 0.9 * vis, 0, TAU, side, SOL); P.arc(R, 1.1 * rm, 0.06, OR, 0.9 * vis, 0, TAU, side, SOL);
      for (let k = 0; k < 8; k++) { const q = TAU * k / 8 + t * 0.05; P.ligne([R, off(add(R, mul(side, Math.cos(q) * 1.6 * rm)), 0, Math.sin(q) * 1.6 * rm, 0)], 0.06, OR, 0.9 * vis, null, 0.9 * vis, 0.03); }
      P.disque(R, 0.9 * rm, BL, 0.9 * vis);
    }
    if (m >= 1) { const H = off(c, 0, h, 0); P.os(H, off(H, 0, 2.6, 0), 0.35, 0.02, OR, 0.7 * vis); P.disque(off(H, 0, 2.6, 0), 0.6, BL, 0.9 * vis); }
    if (t >= LASER.DEBUT && t < LASER.FIN - 8) {
      const [de, bout] = this.laserRayon(t), pulse = 1 + 0.25 * Math.sin(t * 0.9), u = norm(sub(bout, de)), L = len(sub(bout, de)), x = norm(cross(u, SOL)), y = norm(cross(x, u));
      P.os(de, bout, 0.55 * pulse, 0.4 * pulse, OR, 0.6); P.os(de, bout, 0.16 * pulse, 0.12 * pulse, BL, 1);
      const n = Math.max(2, L * 3 | 0); P.ligne(Array.from({ length: n }, (_, i) => { const k = i / (n - 1) * L, q = k * 1.6 - t * 0.8; return add(add(add(de, mul(u, k)), mul(x, Math.cos(q) * 0.4)), mul(y, Math.sin(q) * 0.4)); }), 0.08, CIEL, 0.9, null);
      P.disque(bout, 1.4 * pulse, BL, 0.8); P.arc(de, 0.5, 0.06, OR, 0.9, 0, TAU, x, y);
      const R = this.laserRosace(c); P.os(R, bout, 0.3, 0.2, CIEL, 0.45); P.os(R, bout, 0.08, 0.06, BL, 0.8);
    }
  },
});
