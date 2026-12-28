// Propositions « Amélioré ». N'utilise que des moyens disponibles dans le mod :
// halos Ars Nouveau, particules Minecraft, et rubans lumineux (RenderType.lightning(), mélange additif).

// ---------------------------------------------------------------- rubans
const sortir = t => 1 - Math.pow(1 - Math.min(1, Math.max(0, t)), 3);
// Monte pendant a ticks, tient, puis s'éteint entre b et c.
const enveloppe = (t, a, b, c) => t < 0 || t > c ? 0 : Math.min(1, t / a) * (t < b ? 1 : 1 - (t - b) / (c - b));
const SOL = [0, 1, 0];
// out : lumière (additif) ; plein : surfaces colorées (transparence normale), lisibles aussi de jour.
function pinceau(out, plein, eye) {
  const v = (p, c, a) => out.push(p[0], p[1], p[2], c[0], c[1], c[2], a);
  // Ruban à bords fondus : plein au centre, transparent sur les côtés.
  const bande = (a, b, sa, sb, c, aa, ab) => {
    for (const s of [1, -1]) { const ea = add(a, mul(sa, s)), eb = add(b, mul(sb, s)); v(ea, c, 0); v(a, c, aa); v(b, c, ab); v(ea, c, 0); v(b, c, ab); v(eb, c, 0); }
  };
  return {
    // n : normale du plan (sol) ; sans n, le ruban fait face à la caméra.
    ligne(pts, w, rgb, a, n, fin = a, wf = w) {
      const c = rgbOf(rgb), k = pts.length - 1;
      for (let i = 0; i < k; i++) {
        const p = pts[i], q = pts[i + 1], s = norm(cross(sub(q, p), n || sub(eye, p))), f = i / k, g = (i + 1) / k;
        bande(p, q, mul(s, w + (wf - w) * f), mul(s, w + (wf - w) * g), c, a + (fin - a) * f, a + (fin - a) * g);
      }
    },
    tri(p, q, r, rgb, a, b, d) { const c = rgbOf(rgb); [[p, a], [q, b], [r, d]].forEach(([s, k]) => plein.push(...s, ...c, k)); },
    // Os plein tourné vers la caméra, comme dans le jeu.
    os(p, q, r0, r1, rgb, a) { const s = norm(cross(sub(q, p), sub(p, eye))), A = add(p, mul(s, r0)), B = sub(p, mul(s, r0)), C = add(q, mul(s, r1)), E = sub(q, mul(s, r1)); this.tri(A, C, E, rgb, a, a, a); this.tri(A, E, B, rgb, a, a, a); },
    // Direction de la caméra vue du point p.
    vers(p) { return norm(sub(eye, p)); },
    loin(p) { return len(sub(p, eye)); },
    // Axes de l'écran au point o : pour dessiner une figure toujours lisible.
    axes(o) { const f = norm(sub(eye, o)), x = norm(cross(SOL, f)); return [x, cross(f, x)]; },
    // Mur circulaire qui s'estompe vers le haut ; h peut dépendre de l'angle.
    mur(o, r, h, rgb, a, n = 56) {
      const c = rgbOf(rgb), H = typeof h === 'function' ? h : () => h, p = (i, y) => auSol(o, r, TAU * i / n, y);
      for (let i = 0; i < n; i++) { const A = p(i, 0), B = p(i + 1, 0), C = p(i, H(i % n)), D = p(i + 1, H((i + 1) % n)); v(A, c, a); v(B, c, a); v(C, c, 0); v(B, c, a); v(C, c, 0); v(D, c, 0); }
    },
    // Cristal à deux facettes, arête claire.
    cristal(b, d, h, w, a) {
      const s = mul(norm(cross(d, sub(eye, b))), w), m = add(b, mul(d, h * 0.12)), t = add(b, mul(d, h));
      this.tri(b, add(m, s), t, 0x2878e8, a * 0.9, a * 0.9, a * 0.5); this.tri(b, sub(m, s), t, 0x90d8ff, a * 0.6, a * 0.6, a * 0.6);
      this.ligne([b, t], w * 0.18, 0xe8faff, a, null, a, 0.005);
    },
    // Lame en croissant, épaisse au milieu et effilée aux pointes.
    croissant(o, u, z, r, w, rgb, a) {
      const c = rgbOf(rgb), n = 20, d = i => { const q = (i / n - 0.5) * 2.7; return [add(mul(u, Math.sin(q) * r), mul(z, (Math.cos(q) - 1) * r * 0.9)), Math.cos((i / n - 0.5) * Math.PI) * w]; };
      for (let i = 0; i < n; i++) { const [p, e] = d(i), [q, f] = d(i + 1), A = add(o, p), B = add(o, q), C = sub(A, mul(z, e)), D = sub(B, mul(z, f)); v(A, c, a); v(B, c, a); v(C, c, 0); v(B, c, a); v(C, c, 0); v(D, c, 0); }
    },
    // Disque lumineux face à la caméra, plein au centre.
    disque(o, r, rgb, a) {
      const c = rgbOf(rgb), f = norm(sub(eye, o)), x = norm(cross(f, SOL)), y = cross(x, f), d = i => add(o, add(mul(x, Math.cos(TAU * i / 20) * r), mul(y, Math.sin(TAU * i / 20) * r)));
      for (let i = 0; i < 20; i++) { v(o, c, a); v(d(i), c, 0); v(d(i + 1), c, 0); }
    },
    arc(o, r, w, rgb, a, de = 0, vers = TAU, u = [1, 0, 0], z = [0, 0, 1]) {
      const c = rgbOf(rgb), n = Math.max(4, Math.ceil(Math.abs(vers - de) * 10)), d = i => { const q = de + (vers - de) * i / n; return add(mul(u, Math.cos(q)), mul(z, Math.sin(q))); };
      for (let i = 0; i < n; i++) { const p = d(i), q = d(i + 1); bande(add(o, mul(p, r)), add(o, mul(q, r)), mul(p, w), mul(q, w), c, a, a); }
    },
  };
}
// ---------------------------------------------------------------- ailes de sang
// Aile articulée (épaule, coude, poignet, quatre doigts), portée telle quelle dans WingPose.java.
// Repère du dos : x vers l'extérieur, y vers la tête, z vers l'arrière. Chaque articulation tourne sur trois axes :
// battement (vers z), balayage (vers y) et torsion ; le mouvement part de l'épaule et arrive en retard au bout.
const M3 = (a, b) => [0, 1, 2].map(r => [0, 1, 2].map(c => a[r][0] * b[0][c] + a[r][1] * b[1][c] + a[r][2] * b[2][c]));
const M3v = (m, v) => m.map(r => dot3(r, v)), dot3 = (a, b) => a[0] * b[0] + a[1] * b[1] + a[2] * b[2];
function tourner(m, battement, balayage, torsion) {
  const c = Math.cos, s = Math.sin, a = battement, b = balayage, t = torsion;
  return M3(M3(M3(m, [[c(a), 0, -s(a)], [0, 1, 0], [s(a), 0, c(a)]]), [[c(b), -s(b), 0], [s(b), c(b), 0], [0, 0, 1]]), [[1, 0, 0], [0, c(t), -s(t)], [0, s(t), c(t)]]);
}
function aileSang(e) {
  const g = e.vol, mel = (a, b) => a + (b - a) * g, o = 1 - (1 - e.ouv) ** 3, D = e.pique, V = e.vire, t = e.t;
  // Battement demandé par le joueur : ample, commence vers le bas ; sinon battement de croisière.
  const u = e.bat, k = u >= 0 && u < 1 ? Math.min(1, u / 0.1) * Math.min(1, (1 - u) / 0.3) : 0, psi = Math.PI / 2 + TAU * u;
  const osc = r => g * (e.amp * (1 - k) * Math.cos(e.phase - r) + 1.05 * k * Math.cos(psi - r));
  const leve = r => g * (e.amp * (1 - k) * Math.max(0, -Math.sin(e.phase - r)) + k * Math.max(0, -Math.sin(psi - r)));
  const souffle = (1 - g) * Math.sin(t * 0.08), frisson = (1 - g) * Math.max(0, Math.sin(t * 0.045)) ** 12 * Math.sin(t * 1.3);
  // Cocon : ailes refermées devant le corps (K = 1), avant de s'ouvrir d'un coup.
  const K = e.coc || 0, kc = (a, b) => a + (b - a) * K, taille = kc(0.2 + 0.8 * o, (0.2 + 0.8 * o) * 0.8), I = [[1, 0, 0], [0, 1, 0], [0, 0, 1]], pas = (p, m, l) => add(p, mul(M3v(m, [1, 0, 0]), l * taille));
  // Épaule
  const R1 = tourner(I, kc(mel(0.95 + 0.06 * souffle, 0.2 + 0.72 * osc(0) - 0.32 * V - 0.1 * D), -0.25), kc(mel(-0.35, 0.22 + 0.2 * osc(0.7) - 0.75 * D + 0.12 * V), 1), mel(0, 0.06 - 0.38 * osc(Math.PI / 2) - 0.12 * V));
  const S = [0.13, 1.3, 0.16], C = pas(S, R1, 0.8);
  // Coude : se replie quand l'aile remonte
  const R2 = tourner(R1, kc(mel(-0.35, -0.1 + 0.34 * osc(0.7)), -1.25), kc(mel(1.75 + 0.05 * souffle, 0.3 + 0.6 * leve(0.4) + 0.75 * D), -0.35), mel(0, -0.12 * osc(2)));
  const W = pas(C, R2, 1.0);
  const R3 = tourner(R2, kc(mel(-0.12 + 0.05 * frisson, -0.08 + 0.4 * osc(1.3)), -0.9), kc(mel(-2.35 - 0.05 * souffle, -0.42 - 0.95 * leve(0.6) - 1.15 * D), -0.1), mel(0, -0.15 * osc(2.6)));
  const longs = [2.35, 2.05, 1.75, 1.45], angles = [0.02, -0.52, -1.02, -1.55], parts = [0.42, 0.32, 0.26];
  const eventail = kc(mel(0.42, 1 - 0.3 * leve(0.8) - 0.55 * D) * (0.3 + 0.7 * o), 0.95);
  const doigts = longs.map((l, n) => {
    let m = tourner(R3, 0.05 * n * g, angles[n] * eventail, 0), p = W; const pts = [p];
    parts.forEach((q, j) => { if (j) m = tourner(m, kc(-0.1, -0.5) + 0.2 * osc(1.9 + 0.4 * j + 0.2 * n) + 0.04 * frisson, mel(0.1, -0.13), 0); p = pas(p, m, l * q); pts.push(p); });
    return pts;
  });
  const griffe = [W, add(W, mul(M3v(tourner(R3, 0.5, 1.1, 0), [1, 0, 0]), 0.24 * taille))];
  // Voiles : bord échancré, gonflés par l'air et parcourus d'une ondulation.
  const n3 = M3v(R3, [0, 0, 1]), n2 = M3v(R2, [0, 0, 1]), air = g * (0.1 + 0.05 * D) + 0.3 * osc(Math.PI / 2 + 0.3), voiles = [];
  const onde = (r, q) => 0.035 * r * Math.sin(t * (0.35 + 0.75 * g) - r * 4 + q * 5) * (0.5 + 0.5 * g + D);
  for (let n = 0; n < 3; n++) {
    const grille = [];
    for (let i = 0; i < 4; i++) {
      const ligne = [];
      for (let j = 0; j <= 4; j++) { const v = j / 4, b = Math.sin(Math.PI * v), r = i / 3, q = mix(doigts[n][i], doigts[n + 1][i], v); ligne.push(add(mix(q, W, 0.2 * b * r), mul(n3, b * (air * r + onde(r, v + n))))); }
      grille.push(ligne);
    }
    voiles.push(grille);
  }
  const hanche = [0.12, 0.62, 0.14], d = doigts[3], grille = [];
  for (let i = 0; i < 4; i++) {
    const r = i / 3, ligne = [];
    for (let j = 0; j <= 6; j++) {
      const v = j / 6, b = Math.sin(Math.PI * v), haut = v < 0.45 ? mix(S, C, v / 0.45) : mix(C, W, (v - 0.45) / 0.55), bas = mix(mix(hanche, d[3], v), haut, 0.26 * b);
      const ecart = mul(sub(d[i], mix(W, d[3], r)), v * v);
      ligne.push(add(add(mix(haut, bas, r), ecart), mul(n2, b * (air * r + onde(r, v)))));
    }
    grille.push(ligne);
  }
  voiles.push(grille);
  return { bras: [S, C, W], doigts, griffe, voiles };
}
// Voile dégradé, plus clair vers le bord et là où il prend la lumière ; liseré vif au bout.
// sol/air : taille repliées puis en vol ; large/vie : sillage (WingStyle.java). Le reste vient de WingKind.java.
const STYLE_AILES = {
  sang: { peau: 0x700510, bord: 0xc80e20, os: 0xd01c28, lueur: 0xff3050, lisere: 0xff4055, file: 0xff2844, sol: 1, air: 1, large: 1, vie: 100, goutte: 'dust_sang',
    charge: 25, envol: 1.3434, lift: 0.45, maxLift: 0.55, push: 0.18, maxPushed: 1.5, thrust: 0, cruise: 0, vite: 1 },
  blanc: { peau: 0x2a62b8, bord: 0xa8dcff, os: 0xddf2ff, lueur: 0x3a8cff, lisere: 0xf0fbff, file: 0x90d8ff, goutte: 'snowflake' },
  noir: { peau: 0x14060a, bord: 0x6e0a12, os: 0x2a0c10, lueur: 0xff1028, lisere: 0xff5a38, file: 0xff6a38, goutte: 'electric_spark', eclairs: true },
};
for (const k of ['blanc', 'noir']) Object.assign(STYLE_AILES[k], { dragon: true, sol: 1.1, air: 1.5, large: 2, vie: 160, charge: 15, envol: 1.9988, lift: 0.7, maxLift: 0.85, push: 0.4, maxPushed: 2.2, thrust: 0.04, cruise: 2.1, vite: 1.7 });
// Peau des dragons : mêmes réglages de vol, autre dessin.
const STYLE_DRAGON = {
  blanc: { ...STYLE_AILES.blanc, prop: 'glace', sol: 1.15, air: 1.9, peau: 0x1c4fa8, bord: 0xc4eaff, os: 0xe8f8ff },
  noir: { ...STYLE_AILES.noir, prop: 'lave', sol: 1.15, air: 1.9, peau: 0x0c0407, bord: 0x2e070c, os: 0x1a080b, lisere: 0xb81a14 },
};
const hasard = (a, b = 0, c = 0) => { const s = Math.sin(a * 127.1 + b * 311.7 + c * 74.7) * 43758.5453; return s - Math.floor(s); };
const melRgb = (a, b, t, k = 1) => [16, 8, 0].reduce((o, n) => o | Math.min(255, ((a >> n & 255) + ((b >> n & 255) - (a >> n & 255)) * t) * k) << n, 0);
const PAS = 3;
// Grille plus fine, pour les facettes, les déchirures et les veines.
function affiner(g) {
  const I = (g.length - 1) * PAS, J = (g[0].length - 1) * PAS, o = [];
  for (let i = 0; i <= I; i++) { const l = [], a = Math.min(g.length - 2, i / PAS | 0), u = i / PAS - a; for (let j = 0; j <= J; j++) { const b = Math.min(g[0].length - 2, j / PAS | 0), v = j / PAS - b; l.push(mix(mix(g[a][b], g[a][b + 1], v), mix(g[a + 1][b], g[a + 1][b + 1], v), u)); } o.push(l); }
  return o;
}
function voileDragon(P, g0, n, f, st, t, k) {
  const g = affiner(g0), I = g.length - 1, J = g[0].length - 1, L = norm([0.35, 0.85, 0.4]), glace = st.prop === 'glace';
  // Bord : dents de glace régulières, ou lambeaux irréguliers.
  if (!glace) for (let j = 1; j < J; j++) { const h = hasard(j, n), r = 0.1 + 0.42 * h * h + (j % 3 === 1 ? 0.16 : 0); g[I][j] = mix(g[I][j], g[I - 3][j], r * 1.5); g[I - 1][j] = mix(g[I - 1][j], g[I - 3][j], r * 0.7); }
  for (let i = 0; i < I; i++) for (let j = 0; j < J; j++) {
    const A = g[i][j], B = g[i][j + 1], C = g[i + 1][j], D = g[i + 1][j + 1], r = (i + 0.5) / I;
    if (!glace && i > 3 && i < I - 1 && hasard(i, j, n + 5) > 0.93) continue;
    const deux = (i + j) % 2 ? [[A, B, D], [A, D, C]] : [[A, B, C], [B, D, C]];
    deux.forEach((q, m) => {
      const N = norm(cross(sub(q[1], q[0]), sub(q[2], q[0]))), lum = Math.abs(dot3(N, L)), h = hasard(i, j, n * 7 + m);
      if (glace) { const eclat = Math.max(0, Math.sin(t * 0.11 + h * 40)) ** 24, a = f * (0.86 - 0.3 * r + 0.1 * h * r); P.tri(...q, melRgb(0x1450c8, 0x9ce0ff, Math.min(1, r * r * 0.85 + h * 0.16 + eclat), 0.7 + 0.5 * lum), a, a, a); }
      else { const a = f * 0.97; P.tri(...q, melRgb(st.peau, st.bord, r, 0.7 + 0.9 * lum + 0.3 * h), a, a, a); }
    });
  }
  for (let j = 0; j < J; j++) P.os(g[I][j], g[I][j + 1], 0.012 * k, 0.012 * k, st.lisere, 0.8 * f);
  if (glace) for (let j = 1; j < J; j += 2) {
    const p = g[I][j], d = norm(sub(p, g[I - 2][j])), h = 0.1 + 0.16 * hasard(j, n, 3);
    P.cristal(p, d, h * k, 0.035 * k, 0.9 * f);
    const s = Math.max(0, Math.sin(t * 0.17 + hasard(j, n, 9) * 60)) ** 16; if (s > 0.05) P.disque(p, 0.16 * k * s, 0xe8faff, 0.9 * s * f);
  } else {
    // Veines : la chaleur part de l'épaule et court jusqu'au bord.
    for (let j = 2; j < J; j += 3) {
      const z = []; for (let i = 0; i <= I - 1; i++) { const jj = Math.max(0, Math.min(J, j + (i % 2 ? 1 : 0) * (hasard(j, n) > 0.5 ? 1 : -1))); z.push(mix(g[i][j], g[i][jj], 0.7)); }
      for (let i = 0; i < z.length - 1; i++) { const q = 0.3 + 0.7 * Math.max(0, Math.sin(t * 0.22 - i * 0.55 - n * 0.6)) ** 2, a = f * q * (1 - 0.6 * i / I); P.ligne([z[i], z[i + 1]], 0.045 * k, 0xff2008, 0.55 * a); P.ligne([z[i], z[i + 1]], 0.014 * k, 0xffb060, 0.9 * a); }
    }
  }
}
function ornements(P, z, f, st, t, k) {
  const glace = st.prop === 'glace', os = [[z.bras[0], z.bras[1]], [z.bras[1], z.bras[2]], ...z.doigts.slice(0, 1).flatMap(d => [[d[0], d[1]], [d[1], d[2]]])], bas = z.doigts[3][2];
  // Pointes le long du bord d'attaque, tournées à l'opposé de la voile.
  os.forEach(([a, b], n) => {
    const ax = norm(sub(b, a)), v = sub(bas, a), haut = norm(sub(mul(ax, dot3(v, ax)), v)), m = glace ? 4 : 2;
    for (let i = 0; i < m; i++) {
      const p = mix(a, b, (i + 0.6) / m), h = (glace ? 0.2 + 0.26 * hasard(i, n) : 0.17 + 0.08 * hasard(i, n)) * k * (1 - n * 0.14), d = norm(add(haut, mul(ax, 0.55)));
      if (glace) P.cristal(p, d, h, 0.05 * k, 0.95 * f); else P.os(p, add(p, mul(d, h)), 0.045 * k, 0.003, 0x3a1014, f);
    }
  });
  if (glace) { P.cristal(z.griffe[0], norm(sub(z.griffe[1], z.griffe[0])), 0.55 * k, 0.09 * k, f); return; }
  // Griffes : une grande au poignet, une au bout de chaque doigt.
  const griffe = (p, d, l, w, courbe) => { let q = p, e = d; for (let i = 0; i < 4; i++) { const s = add(q, mul(e, l / 4)); P.os(q, s, w * (1 - i / 4), w * (1 - (i + 1) / 4), i < 2 ? 0x3a1014 : 0xc02418, f); q = s; e = norm(add(e, mul(courbe, 0.28))); } P.disque(q, 0.09 * k, 0xff4020, 0.6 * f); };
  const av = norm(sub(z.doigts[0][1], z.bras[2])); griffe(z.griffe[0], norm(sub(z.griffe[1], z.griffe[0])), 0.55 * k, 0.075 * k, av);
  z.doigts.forEach(d => { const e = norm(sub(d[3], d[2])); griffe(d[3], e, 0.3 * k, 0.035 * k, norm(sub(z.bras[2], d[3]))); });
  // Chaleur dans les os.
  const q = 0.45 + 0.35 * Math.sin(t * 0.22); for (const d of z.doigts) P.ligne([d[0], d[1], d[2], d[3]], 0.03 * k, 0xff3010, 0.55 * q * f, null, 0.2 * q * f, 0.01);
}
// Queue : tube effilé, crête dorsale, pointe de glace ou lame barbelée.
function dessinerQueue(P, q, f, st, t, k) {
  const n = q.length - 1, C = 7, L = norm([0.35, 0.85, 0.4]), glace = st.prop === 'glace', anneaux = [], hauts = [];
  for (let i = 0; i <= n; i++) {
    const d = norm(sub(q[Math.min(n, i + 1)], q[Math.max(0, i - 1)])), c = norm(cross(d, Math.abs(d[1]) > 0.95 ? [0, 0, 1] : SOL)), h = cross(c, d), r = k * (0.02 + 0.135 * Math.pow(1 - i / n, 0.8));
    hauts.push(h); anneaux.push(Array.from({ length: C }, (_, j) => { const a = TAU * j / C; return [add(q[i], add(mul(c, Math.cos(a) * r), mul(h, Math.sin(a) * r))), add(mul(c, Math.cos(a)), mul(h, Math.sin(a)))]; }));
  }
  const faces = [];
  for (let i = 0; i < n; i++) for (let j = 0; j < C; j++) { const [A, N] = anneaux[i][j], [B] = anneaux[i][(j + 1) % C], [D] = anneaux[i + 1][j], [E] = anneaux[i + 1][(j + 1) % C]; faces.push([P.loin(mix(A, E, 0.5)), A, B, D, E, melRgb(st.peau, glace ? st.bord : 0x3c0b10, glace ? 0.35 + 0.5 * i / n : 0.5, 0.55 + 0.75 * Math.max(0, dot3(N, L)) + 0.12 * (i % 2))]); }
  faces.sort((a, b) => b[0] - a[0]); for (const [, A, B, D, E, c] of faces) { P.tri(A, B, E, c, f, f, f); P.tri(A, E, D, c, f, f, f); }
  for (let i = 1; i < n; i++) {
    const h = hauts[i], ar = norm(sub(q[i + 1], q[i])), r = k * 0.135 * Math.pow(1 - i / n, 0.8), p = add(q[i], mul(h, r * 0.7)), l = k * (0.3 - 0.2 * i / n);
    if (glace) P.cristal(p, norm(add(h, mul(ar, 0.7))), l, 0.045 * k, 0.95 * f);
    else { const b = add(p, mul(ar, l * 0.7)), s = add(add(p, mul(h, l)), mul(ar, l * 0.8)); P.tri(p, b, s, 0x5a1216, f, f, f); P.os(p, s, 0.012 * k, 0.004, 0xd0281c, f); }
  }
  if (!glace) for (let i = 0; i < n; i++) { const a = 0.25 + 0.75 * Math.max(0, Math.sin(t * 0.22 - i * 0.4)) ** 2; P.ligne([q[i], q[i + 1]], 0.05 * k * (1 - i / n) + 0.02, 0xff2008, 0.5 * a * f); }
  const p = q[n], d = norm(sub(q[n], q[n - 1])), c = norm(cross(d, hauts[n]));
  if (glace) for (const [e, l] of [[0, 0.6], [0.55, 0.4], [-0.55, 0.4]]) P.cristal(p, norm(add(d, mul(c, e))), l * k, 0.08 * k, f);
  else { const pt = add(p, mul(d, 0.6 * k)); for (const s of [1, -1]) { const b = add(add(p, mul(c, s * 0.24 * k)), mul(d, -0.1 * k)); P.tri(p, b, pt, s > 0 ? 0x4a0e12 : 0x2a080b, f, f, f); P.os(b, pt, 0.014 * k, 0.005, 0xff4a28, f); } }
}
function dessinerAile(P, z, f, st, tr, temps) {
  if (st.prop) { const k = z.k; z.voiles.forEach((g, n) => voileDragon(P, g, n, f, st, temps, k)); }
  else for (const g of z.voiles) voileSang(P, g, f, st);
  const os = (k, c, a) => {
    P.os(z.bras[0], z.bras[1], 0.085 * k, 0.065 * k, c, a); P.os(z.bras[1], z.bras[2], 0.065 * k, 0.05 * k, c, a); P.os(z.griffe[0], z.griffe[1], 0.045 * k, 0.004 * k, c, a);
    z.doigts.forEach((d, n) => { const r = n ? 0.034 : 0.046; for (let i = 0; i < 3; i++) P.os(d[i], d[i + 1], r * k * (1 - i * 0.3), r * k * (0.7 - i * 0.3), c, a); });
  };
  os(1, st.os, f); os(2.4, st.lueur, 0.18 * f);
  if (st.prop) ornements(P, z, f, st, temps, z.k);
  // Sillage lissé (Catmull-Rom) : un filet vif dans un halo ; chaque point s'efface à son heure (WingTrail.java).
  const h = tr.pts, n = h.length, q = i => i === n - 1 && !tr.coupe ? z.doigts[0][3] : h[i].p, fo = i => Math.min(1, Math.max(0, 1 - (temps - h[i].ne) / h[i].vie));
  for (let i = 1; i < n; i++) {
    const f0 = fo(i - 1), f1 = fo(i); if (!h[i].lie || f0 + f1 <= 0) continue;
    const B = q(i - 1), C = q(i), A = i > 1 && h[i - 1].lie ? q(i - 2) : B, D = i < n - 1 && h[i + 1].lie ? q(i + 1) : C, dist = P.loin(C), pas = dist < 48 ? 3 : 1, w = st.large * Math.max(0.035, dist * 0.0016);
    let de = B, g0 = f0;
    for (let k = 1; k <= pas; k++) {
      const u = k / pas, u2 = u * u, u3 = u2 * u, c = [(-u3 + 2 * u2 - u) / 2, (3 * u3 - 5 * u2 + 2) / 2, (-3 * u3 + 4 * u2 + u) / 2, (u3 - u2) / 2], a = k === pas ? C : [0, 1, 2].map(m => c[0] * A[m] + c[1] * B[m] + c[2] * C[m] + c[3] * D[m]), g1 = f0 + (f1 - f0) * u;
      const v = (g0 + g1) / 2 * Math.min(1, Math.max(0, (Math.min(P.loin(de), P.loin(a)) - 1) / 4));
      if (v > 0) { P.os(de, a, w * (0.3 + 0.7 * g0), w * (0.3 + 0.7 * g1), st.file, 0.85 * v); P.ligne([de, a], 3.5 * w * g0, st.file, 0.3 * v, null, 0.3 * v, 3.5 * w * g1); }
      de = a; g0 = g1;
    }
  }
}
function voileSang(P, g, f, st) {
  const L = norm([0.35, 0.85, 0.4]), n = g.length - 1;
  for (let i = 0; i < n; i++) for (let j = 0; j < g[0].length - 1; j++) {
    const A = g[i][j], B = g[i][j + 1], C = g[i + 1][j], D = g[i + 1][j + 1], N = norm(cross(sub(D, A), sub(C, B))), k = 0.5 + 0.75 * Math.abs(dot3(N, L)), r = (i + 0.5) / n;
    const c = n => (Math.min(255, ((st.peau >> n & 255) + ((st.bord >> n & 255) - (st.peau >> n & 255)) * r) * k) | 0) << n, rgb = c(16) | c(8) | c(0), a = 0.94 * f - 0.2 * f * i / n, b = 0.94 * f - 0.2 * f * (i + 1) / n;
    P.tri(A, B, D, rgb, a, a, b); P.tri(A, D, C, rgb, a, b, b);
    if (i === n - 1) P.os(C, D, 0.014, 0.014, st.lisere, 0.8 * f);
  }
}
function eclair(a, b, n, amp, plat) {
  const pts = [a];
  for (let i = 1; i < n; i++) { const j = [gauss() * amp, plat ? Math.abs(gauss()) * amp * 0.25 : gauss() * amp, gauss() * amp]; pts.push(add(mix(a, b, i / n), j)); }
  return pts.concat([b]);
}

// ---------------------------------------------------------------- cercles propres à chaque mancie
const auSol = (o, r, q, y = 0) => [o[0] + Math.cos(q) * r, o[1] + y, o[2] + Math.sin(q) * r];
const CERCLES = {
  // Couronne de flammes.
  feu(P, o, t, a) {
    const e = sortir(t / 5), R = 1.2 * e, tour = t * 0.025;
    P.arc(o, R, 0.09, 0xff6a10, a); P.arc(o, R, 0.03, 0xffd890, a); P.arc(o, R * 0.62, 0.04, 0xc82800, a);
    for (let i = 0; i < 9; i++) {
      const q = tour + TAU * i / 9, h = 0.3 + 0.12 * Math.sin(t * 0.7 + i * 2.1);
      P.ligne([auSol(o, R, q - 0.24), auSol(o, R + h * 0.45, q - 0.09), auSol(o, R + h * e, q + 0.12), auSol(o, R + h * 0.3, q + 0.17), auSol(o, R, q + 0.24)], 0.05, i % 3 ? 0xff5a08 : 0xffb030, a, SOL);
    }
  },
  // Croissant de lune.
  lune(P, o, t, a) {
    const e = sortir(t / 5), s = 0.95 * e, tour = 0.6 - t * 0.02, A = 0.87, D = 0.36, r2 = Math.hypot(Math.cos(A) - D, Math.sin(A)), B = Math.atan2(Math.sin(A), Math.cos(A) - D);
    P.arc(o, 1.35 * e, 0.07, 0x6a30ff, a); P.arc(o, 1.35 * e, 0.025, 0xc8b0ff, a);
    P.arc(o, s, 0.08, 0x8a4dff, a, tour + A, tour + TAU - A);
    P.arc(auSol(o, s * D, tour), s * r2, 0.05, 0x3aa8ff, a, tour + B, tour + TAU - B);
    for (let i = 0; i < 12; i++) { const q = -tour + TAU * i / 12, g = i % 3 ? 0.1 : 0.26; P.ligne([auSol(o, 1.42 * e, q), auSol(o, (1.42 + g) * e, q)], 0.04, i % 3 ? 0x6a30ff : 0x3aa8ff, a, SOL, 0); }
  },
  // Anneau brisé par cinq éclairs.
  foudre(P, o, t, a) {
    const e = sortir(t / 4), R = 1.35 * e, tour = t * 0.012;
    for (let i = 0; i < 5; i++) {
      const q = tour + TAU * i / 5;
      P.arc(o, R, 0.08, 0xe01020, a, q + 0.2, q + TAU / 5 - 0.2); P.arc(o, R * 0.72, 0.035, 0xff5a40, a, q + 0.3, q + TAU / 5 - 0.3);
      const z = [[0.35, 0], [0.95, 0.12], [0.88, -0.07], [1.45, 0.07], [1.36, -0.05], [2, 0.02]].map(([r, d]) => auSol(o, r * e, q + d));
      P.ligne(z, 0.09, 0xff2030, a, SOL, a * 0.4, 0.03); P.ligne(z, 0.03, 0xffd8d0, a, SOL, a * 0.4, 0.01);
    }
  },
  // Soleil à rayons.
  soleil(P, o, t, a) {
    const e = sortir(t / 5), R = 1.1 * e, tour = t * 0.015;
    P.arc(o, R, 0.08, 0xffb020, a); P.arc(o, R, 0.03, 0xfff4d0, a); P.arc(o, R * 0.7, 0.035, 0xffd060, a);
    for (let i = 0; i < 16; i++) { const q = tour + TAU * i / 16, L = i % 2 ? 0.3 : 0.62; P.ligne([auSol(o, R + 0.08, q), auSol(o, R + 0.08 + L * e, q)], i % 2 ? 0.05 : 0.09, i % 2 ? 0xffe090 : 0xffb020, a, SOL, 0, 0.01); }
  },
  // Pentacle, tracé peu à peu.
  sang(P, o, t, a, k = 1, duree = 6) {
    const R = 1.25 * k, f = Math.min(1, t / duree), pt = i => auSol(o, R, t * 0.006 - Math.PI / 2 + i * 2 * TAU / 5), z = [];
    P.arc(o, R, 0.08, 0xb00418, a, -Math.PI / 2, -Math.PI / 2 + TAU * f); P.arc(o, R, 0.025, 0xff7080, a, -Math.PI / 2, -Math.PI / 2 + TAU * f); P.arc(o, R * 1.14, 0.03, 0x80000c, a, Math.PI / 2, Math.PI / 2 + TAU * f);
    for (let i = 0; i <= 5 * f; i++) z.push(pt(i));
    if (f < 1) z.push(mix(pt(Math.floor(5 * f)), pt(Math.floor(5 * f) + 1), 5 * f % 1));
    if (z.length > 1) { P.ligne(z, 0.07, 0xd00820, a, SOL); P.ligne(z, 0.022, 0xff9098, a, SOL); }
  },
  // Flocon à six branches.
  glace(P, o, t, a) {
    const e = sortir(t / 5), tour = t * 0.01, R = 1.3 * e, hexa = r => Array.from({ length: 7 }, (_, i) => auSol(o, r, tour + TAU * i / 6));
    P.ligne(hexa(R), 0.07, 0x3a8cff, a, SOL); P.ligne(hexa(R), 0.025, 0xd8f4ff, a, SOL); P.ligne(hexa(R * 0.5), 0.035, 0x58b8ff, a, SOL);
    for (let i = 0; i < 6; i++) {
      const q = tour + TAU * i / 6; P.ligne([auSol(o, R * 0.2, q), auSol(o, R * 1.45, q)], 0.05, 0x90d8ff, a, SOL, a * 0.5, 0.015);
      for (const r of [0.75, 1.1]) for (const s of [-1, 1]) P.ligne([auSol(o, R * r, q), add(auSol(o, R * r, q), mul(auSol([0, 0, 0], 1, q + s * 0.9), 0.3 * e))], 0.035, 0x90d8ff, a, SOL, 0, 0.01);
    }
  },
};

// ---------------------------------------------------------------- sorts
// Couche un point du corps vers l'avant (z+), autour des pieds, comme le joueur en vol plané.
function allonge([x, y, z], pt = 1) {
  const c = W.caster, k = (c.coucheO || 0) + ((c.couche || 0) - (c.coucheO || 0)) * pt, q = k * (90 + (c.regard || 0)) * Math.PI / 180;
  return [x, y * Math.cos(q) - z * Math.sin(q), y * Math.sin(q) + z * Math.cos(q)];
}

const AURA = { debut: 45, fin: 205 };
const OUVRE = 18; // ticks passés dans le cocon
class FxPlus extends Fx {
  // Particule Minecraft unique, avec sa vitesse.
  un(type, p, v = [0, 0, 0]) { mc(type, p[0], p[1], p[2], v[0], v[1], v[2], 'serveur'); }
  dir3(haut = 0) { const d = norm([gauss(), gauss(), gauss()]); return norm([d[0], d[1] + haut, d[2]]); }
  // Gerbe : vitesses variées pour garder du vide entre les particules.
  gerbe(p, n, rgb, taille, vit, vie, haut = 0) {
    for (let i = 0; i < n; i++) { const d = this.dir3(haut), k = 0.35 + rnd() * 0.65; this.glow(add(p, mul(d, 0.15)), rgb, taille * (0.7 + rnd() * 0.6), 0.9, Math.round(vie * (0.7 + rnd() * 0.5)), ...mul(d, vit * k)); }
  }
  // Particules aspirées vers un point, qu'elles atteignent juste avant de disparaître.
  aspire(p, n, rgb, r, vie) {
    for (let i = 0; i < n; i++) { const d = this.dir3(); this.glow(add(p, mul(d, r)), rgb, 0.16, 0.9, vie + 2, ...mul(d, -r / vie / 2)); }
  }
  // Traînée régulière entre deux positions de la tête.
  chemin(a, b, pas, f) { const l = len(sub(b, a)), n = Math.max(1, Math.round(l / pas)); for (let i = 0; i < n; i++) f(mix(a, b, (i + rnd()) / n), i / n); }
  // Onde vue de face, perpendiculaire au tir.
  onde(P, o, t, duree, r, w, rgb, a, u = this.right, z = this.up) { if (t >= 0 && t < duree) { const f = t / duree; P.arc(o, 0.2 + r * sortir(f), w * (1 - f * 0.6), rgb, a * (1 - f), 0, TAU, u, z); } }
  tete(t, de, T) { return mix(de, this.end, Math.min(1, Math.max(0, t / T))); }

  // --- Trait de feu : jet, comète, éclatement, braises.
  trait_de_feu() {
    const a = this.age, de = this.hand();
    if (a === 0) {
      this.T = Math.max(2, Math.min(8, Math.round(len(sub(this.end, de)) / 2)));
      for (let i = 0; i < this.n(9); i++) { const v = norm(add(this.dir, mul(this.dir3(), 0.45))); this.glow(de, i % 3 ? 0xff6a10 : 0xffc040, 0.2, 0.9, 7, ...mul(v, 0.05 + rnd() * 0.06)); }
      for (let i = 0; i < 6; i++) this.un('small_flame', de, mul(norm(add(this.dir, mul(this.dir3(), 0.5))), 0.12));
    }
    const T = this.T;
    if (a < 8) for (let i = 0; i < 2; i++) { const q = rnd() * TAU; this.un('small_flame', auSol(this.origin, 1.25, q), [0, 0.03 + rnd() * 0.03, 0]); }
    if (a > 0 && a <= T) {
      const h = this.tete(a, de, T), p = this.tete(a - 1, de, T);
      this.chemin(p, h, 0.28, q => this.glow(add(q, this.jit(0.12)), rnd() < 0.3 ? 0xffb030 : 0xff5008, 0.22, 0.8, 9, ...mul(this.dir3(), 0.008)));
      this.chemin(p, h, 0.35, (q, f) => { const s = (a + f) * 1.7; this.glow(this.at(q, s, 0.24), 0xffa030, 0.09, 0.9, 10); this.glow(this.at(q, s, -0.24), 0xff3000, 0.09, 0.9, 10); });
      this.chemin(p, h, 1, q => this.un('small_flame', add(q, this.jit(0.3)), add(mul(this.dir, 0.06), mul(this.dir3(), 0.02))));
    }
    if (a === T) {
      const e = this.end;
      this.glow(e, 0xfff0c0, 0.85, 0.95, 5);
      this.gerbe(e, this.n(26), 0xff6a10, 0.34, 0.1, 12, 0.25); this.gerbe(e, this.n(18), 0xc82000, 0.44, 0.06, 19, 0.35); this.gerbe(e, this.n(14), 0xffc850, 0.13, 0.17, 13, 0.3);
      for (let i = 0; i < this.n(14); i++) this.un('flame', add(e, this.jit(0.3)), mul(this.dir3(0.4), 0.05 + rnd() * 0.08));
    }
    if (a > T && a < T + 18) {
      if (rnd() < 0.8) this.rise(add(this.end, this.jit(0.9)), rnd() < 0.5 ? 0xff5008 : 0xffa030, 0.1, 0.025);
      if (a > T + 4 && a % 4 === 0) this.un('smoke', add(this.end, this.jit(0.5)), [0, 0.03, 0]);
    }
    return a < T + 24;
  }
  trait_de_feu_rubans(P, t) {
    const T = this.T || 4, de = this.hand(), e = this.end;
    CERCLES.feu(P, off(this.origin, 0, -0.1, 0), t, 0.75 * enveloppe(t, 2, 7, 16));
    if (t < T + 2) { const h = this.tete(t, de, T), q = this.tete(t - 1.8, de, T); if (len(sub(h, q)) > 0.05) { P.ligne([h, q], 0.2, 0xff5a08, 0.7, null, 0, 0.04); P.ligne([h, q], 0.07, 0xffe0a0, 0.9, null, 0, 0.01); } if (t <= T) { P.disque(h, 0.55, 0xff6a10, 0.8); P.disque(h, 0.24, 0xfff0c0, 1); } }
    this.onde(P, e, t - T, 7, 1.9, 0.26, 0xff7a18, 0.95); this.onde(P, e, t - T - 1.5, 7, 1.3, 0.12, 0xffd080, 0.8);
  }

  // Position du lanceur, lissée entre deux ticks.
  corps() { return mix(W.caster.old, W.caster.pos, this.pt || 0); }
  sol() { return off(this.origin, 0, -0.1, 0); }
  // Lueurs réparties sur un anneau au sol.
  crete(o, r, n, rgbs, taille, vie, haut, pousse = 0.03) {
    for (let i = 0; i < n; i++) { const q = TAU * (i + rnd()) / n; this.glow(auSol(o, r, q, 0.05), rgbs[i % rgbs.length], taille, 0.85, vie, Math.cos(q) * pousse, haut * (0.4 + rnd()), Math.sin(q) * pousse); }
  }
  rampants(o, n, r0, r1) { return Array.from({ length: n }, (_, i) => { const q = TAU * (i + rnd() * 0.8) / n; return eclair(auSol(o, r0, q), auSol(o, r1, q + gauss() * 0.12), 9, 0.2, true); }); }
  foudre(P, arcs, rgb, clair, f, w = 1) { for (const z of arcs || []) { P.ligne(z, 0.12 * w, rgb, 0.8 * f, null, 0.3 * f, 0.04 * w); P.ligne(z, 0.04 * w, clair, f, null, 0.3 * f, 0.012 * w); } }
  // Cristaux de glace : poussent, tiennent, puis fondent.
  pousser(o, r, n, h, a) {
    for (let i = 0; i < n; i++) { const q = TAU * (i + rnd() * 0.7) / n, d = auSol([0, 0, 0], 0.3 + rnd() * 0.35, q); (this.glaces ||= []).push({ b: auSol(o, r * (0.9 + rnd() * 0.2), q), d: norm([d[0], 1, d[2]]), h: h * (0.6 + rnd() * 0.7), w: 0.1 + rnd() * 0.09, a }); }
  }
  dessineGlaces(P, t) { for (const g of this.glaces || []) { const l = t - g.a; if (l > 0) P.cristal(g.b, g.d, g.h * sortir(l / 4), g.w, 0.85 * enveloppe(l, 1, 11, 22)); } }

  // --- Embrasement : appel d'air, puis mur de feu jusqu'à 5 blocs.
  static feuFront(l) { return 0.6 + 4.4 * (1 - Math.pow(1 - Math.min(1, l / 8), 2)); }
  embrasement() {
    const a = this.age, o = this.origin, l = a - 3;
    if (a < 2) for (let i = 0; i < this.n(8); i++) { const q = rnd() * TAU; this.glow(auSol(o, 2.4, q, 0.3), 0xff7a18, 0.18, 0.9, 6, -Math.cos(q) * 0.24, 0.03, -Math.sin(q) * 0.24); }
    if (l === 0) { this.glow(off(o, 0, 1, 0), 0xffe0a0, 0.9, 0.9, 5); this.gerbe(off(o, 0, 0.8, 0), this.n(16), 0xff6a10, 0.3, 0.08, 12, 0.5); }
    if (l >= 0 && l < 8) { const r = FxPlus.feuFront(l), n = this.n(8 + r * 3); this.crete(o, r, n, [0xff5008, 0xc82000, 0xffb030], 0.3, 12, 0.05); for (let i = 0; i < n * 0.7; i++) this.un('flame', auSol(o, r, rnd() * TAU, 0.1), [0, 0.05 + rnd() * 0.07, 0]); }
    if (l >= 8 && l < 20) { for (let i = 0; i < 4; i++) this.un('flame', auSol(o, 5 + gauss() * 0.15, rnd() * TAU, 0.05), [0, 0.04 + rnd() * 0.05, 0]); this.crete(o, 5, 3, [0xff5008, 0xffa030], 0.22, 12, 0.04, 0); }
    if (l > 3 && l < 26) for (let i = 0; i < 2; i++) this.rise(auSol(o, rnd() * 5, rnd() * TAU, 0.1), rnd() < 0.6 ? 0xff5008 : 0xffa030, 0.1, 0.03);
    return a < 42;
  }
  embrasement_rubans(P, t) {
    const o = this.sol(), l = t - 3; CERCLES.feu(P, o, t, 0.8 * enveloppe(t, 2, 14, 24)); if (l < 0) return;
    const r = FxPlus.feuFront(l), f = l < 8 ? 1 : Math.max(0, 1 - (l - 8) / 14), h = k => i => k * f * (0.55 + 0.3 * Math.sin(i * 2.3 + t * 0.9) + 0.25 * Math.sin(i * 5.1 - t * 1.3));
    P.mur(o, r, h(2), 0xe03000, 0.6 * f); P.mur(o, r - 0.08, h(1.2), 0xff9020, 0.7 * f);
    P.arc(o, r, 0.4, 0xff5a08, 0.6 * f); P.arc(o, r, 0.1, 0xffe0a0, 0.9 * f);
    if (l < 12) P.arc(o, FxPlus.feuFront(Math.max(0, l - 3)) * 0.9, 0.12, 0xff7a18, 0.6 * (1 - l / 12));
  }

  // --- Peau de braise : deux serpents de feu s'enroulent, puis des braises gravitent.
  peau_de_braise() {
    const a = this.age, c = this.caster();
    if (a < 14) for (let s = 0; s < 2; s++) { const h = 2 * a / 14, q = a * 0.6 + s * Math.PI; this.glow(auSol(c, 0.62, q, h), 0xffb030, 0.24, 0.9, 9); this.un('small_flame', auSol(c, 0.62, q, h), [0, 0.02, 0]); }
    if (a === 14) { this.gerbe(off(c, 0, 1.1, 0), this.n(18), 0xff6a10, 0.22, 0.05, 12, 0.3); this.glow(off(c, 0, 1.1, 0), 0xffa040, 0.9, 0.5, 5); }
    if (a > 10 && a < 56) { const q = rnd() * TAU; this.glow(auSol(c, 0.36, q, rnd() * 1.8), rnd() < 0.6 ? 0xff5008 : 0xffa030, 0.13, 0.9, 12, 0, 0.02, 0); if (a % 3 === 0) this.un('small_flame', auSol(c, 0.4, rnd() * TAU, 0.2 + rnd() * 1.5), [0, 0.02, 0]); }
    if (a > AURA.debut && a < AURA.fin - 14) { if (a % 2 === 0) this.glow(auSol(c, 0.4, rnd() * TAU, rnd() * 1.8), rnd() < 0.6 ? 0xff5008 : 0xffa030, 0.12, 0.85, 12, 0, 0.02, 0); if (a % 6 === 0) this.un('small_flame', auSol(c, 0.45, rnd() * TAU, 0.1 + rnd() * 1.44), [0, 0.02, 0]); }
    return a < AURA.fin;
  }
  peau_de_braise_rubans(P, t) {
    const c = this.corps(), f = enveloppe(t, 2, 46, 60), haut = Math.min(1, t / 14); CERCLES.feu(P, this.sol(), t, 0.75 * enveloppe(t, 2, 14, 24));
    for (let s = 0; s < 2; s++) {
      const z = Array.from({ length: 25 }, (_, i) => { const k = i / 24 * haut, q = 8.4 * k + s * Math.PI + Math.max(0, t - 14) * 0.12; return auSol(c, 0.62, q, 0.05 + k * 2); }), g = f * (t < 14 ? 1 : Math.max(0.35, 1 - (t - 14) / 12));
      P.ligne(z, 0.13, s ? 0xff3800 : 0xff7a10, 0.25 * g, null, 0.85 * g, 0.16); P.ligne(z, 0.04, 0xffe0a0, 0.2 * g, null, g, 0.05);
    }
    if (t > 14) for (let i = 0; i < 3; i++) { const z = Array.from({ length: 7 }, (_, k) => { const q = (t - k * 0.8) * 0.28 + i * TAU / 3; return auSol(c, 0.9, q, 1 + 0.35 * Math.sin(q * 1.5 + i)); }); P.ligne(z, 0.09, 0xff7a18, 0.9 * f, null, 0, 0.02); P.disque(z[0], 0.2, 0xffa040, 0.9 * f); }
    this.aura(P, t, (t, f) => {
      for (let s = 0; s < 2; s++) { const z = Array.from({ length: 25 }, (_, i) => auSol(c, 0.64 + 0.04 * Math.sin(t * 0.15 + i * 0.5), 8.4 * i / 24 + s * Math.PI + t * 0.12, 0.05 + i / 12)); P.ligne(z, 0.12, s ? 0xff3800 : 0xff7a10, 0.2 * f, null, 0.55 * f, 0.13); P.ligne(z, 0.035, 0xffe0a0, 0.15 * f, null, 0.6 * f, 0.04); }
      for (let i = 0; i < 3; i++) { const z = Array.from({ length: 7 }, (_, k) => { const q = (t - k * 0.8) * 0.2 + i * TAU / 3; return auSol(c, 0.9, q, 0.95 + 0.3 * Math.sin(q * 1.5 + i)); }); P.ligne(z, 0.08, 0xff7a18, 0.8 * f, null, 0, 0.02); P.disque(z[0], 0.17, 0xffa040, 0.85 * f); }
      P.arc(off(c, 0, 0.05, 0), 0.75 + 0.05 * Math.sin(t * 0.2), 0.12, 0xff5a08, 0.45 * f);
    });
  }

  // --- Lumière guérisseuse : rayon du ciel, onde dorée jusqu'à 5 blocs.
  lumiere_guerisseuse() {
    const a = this.age, o = this.origin, c = this.caster();
    if (a >= 3 && a <= 13) this.crete(o, 5 * sortir((a - 3) / 10), this.n(14), [0xffd060, 0xfff2c0], 0.18, 12, 0.03, 0);
    if (a > 2 && a < 32) { for (let i = 0; i < this.n(2); i++) this.rise(auSol(o, 0.3 + rnd() * 0.7, rnd() * TAU, rnd()), rnd() < 0.5 ? 0xffd060 : 0xfff2c0, 0.12, 0.04); this.spark(auSol(o, rnd() * 4.5, rnd() * TAU, 0.6 + rnd() * 1.2), 0xffe8a0, 0.1, 24); }
    if (a > 6 && a < 30 && a % 6 === 0) this.un('heart', auSol(c, 0.6, rnd() * TAU, 1.7 + rnd() * 0.4));
    if (a > 5 && a < 28 && a % 3 === 0) this.un('happy_villager', auSol(o, 1 + rnd() * 3.5, rnd() * TAU, 0.4 + rnd()));
    return a < 48;
  }
  lumiere_guerisseuse_rubans(P, t) {
    const o = this.sol(), f = enveloppe(t, 4, 26, 40), bas = 9 * (1 - sortir(t / 4)), h = off(o, 0, 9, 0), b = off(o, 0, bas, 0);
    CERCLES.soleil(P, o, t, 0.85 * enveloppe(t, 3, 26, 40));
    P.ligne([b, h], 0.95, 0xffb830, 0.45 * f, null, 0, 1.3); P.ligne([b, h], 0.4, 0xfff2c0, 0.5 * f, null, 0, 0.6); P.mur(o, 0.95, 2.4, 0xffd060, 0.35 * f, 32);
    for (const [d, w] of [[3, 0.22], [7, 0.12]]) { const l = t - d; if (l > 0 && l < 14) { const r = 5 * sortir(l / 10), g = 1 - l / 14; P.arc(o, r, w, 0xffc040, 0.9 * g); P.arc(o, r, w * 0.35, 0xfff8e0, g); P.mur(o, r, 0.5, 0xffd060, 0.35 * g); } }
  }

  // --- Éblouissement : un point de lumière, puis des rayons aveuglants.
  eblouissement() {
    const a = this.age, c = this.chest();
    if (a === 0) this.rayons = Array.from({ length: 18 }, (_, i) => { const d = this.dir3(0.25); return { d, l: 3 + rnd() * 3, w: 0.08 + rnd() * 0.16, j: i % 3 }; });
    if (a < 3) this.aspire(c, this.n(7), 0xffe8a0, 1.3, 4);
    if (a === 4) { this.gerbe(c, this.n(26), 0xffe8a0, 0.2, 0.17, 12); for (let i = 0; i < 12; i++) this.un('firework', c, mul(this.dir3(0.2), 0.25)); }
    if (a > 4 && a < 16) for (let i = 0; i < this.n(3); i++) this.spark(add(c, mul(this.dir3(0.3), 1.5 + rnd() * 4)), 0xfff4d0, 0.13, 22);
    return a < 34;
  }
  eblouissement_rubans(P, t) {
    const o = this.sol(), c = off(this.corps(), 0, 1.2, 0), l = t - 4; CERCLES.soleil(P, o, t, 0.85 * enveloppe(t, 3, 12, 24));
    if (l < 0) { P.disque(c, 0.2 + t * 0.12, 0xffd060, 0.8); return; }
    if (l < 8) { const f = Math.pow(1 - l / 8, 1.5); P.disque(c, 1.2 + l * 0.45, 0xffd070, 0.9 * f); P.disque(c, 0.9, 0xffffff, f); }
    for (const r of this.rayons || []) { const k = l - r.j; if (k > 0 && k < 10) { const f = 1 - k / 10, e = sortir(k / 4); P.ligne([add(c, mul(r.d, 0.3 + e * f * 0.4 + (1 - f) * r.l * 0.6)), add(c, mul(r.d, r.l * e + 0.4))], r.w, 0xffc850, 0.8 * f, null, 0, 0.01); P.ligne([add(c, mul(r.d, 0.3)), add(c, mul(r.d, r.l * e * 0.8 + 0.4))], r.w * 0.3, 0xffffff, f, null, 0, 0.005); } }
    if (l < 12) { const r = 6 * sortir(l / 8), f = 1 - l / 12; P.arc(o, r, 0.3, 0xffc040, 0.7 * f); P.arc(o, r, 0.08, 0xffffff, f); P.mur(o, r, 1, 0xffe090, 0.35 * f); }
  }

  // --- Révélation : un oeil s'ouvre, une onde balaie 24 blocs.
  revelation() {
    const a = this.age, o = this.origin;
    if (a > 4 && a <= 26 && a % 2 === 0) { const r = (a - 4) * 24 / 22; this.crete(o, r, this.n(10 + r), [0x80e8ff, 0xffe090], 0.22, 14, 0.03, 0); }
    if (a > 4 && a < 44 && a % 2 === 0) this.spark(add(off(this.caster(), 0, 3.1, 0), this.jit(1.2)), 0xc0f4ff, 0.09, 18);
    return a < 54;
  }
  revelation_rubans(P, t) {
    const o = this.sol(), c = off(this.corps(), 0, 3.1, 0); CERCLES.soleil(P, o, t, 0.85 * enveloppe(t, 3, 30, 46));
    for (const [d, c1, c2] of [[4, 0x40c8ff, 0xe0faff], [9, 0xffb830, 0xfff2c0]]) { const l = t - d; if (l > 0 && l < 24) { const r = l * 24 / 22, f = Math.min(1, (24 - l) / 8); P.arc(o, r, 0.45, c1, 0.6 * f); P.arc(o, r, 0.12, c2, 0.9 * f); P.mur(o, r, 1.3, c1, 0.4 * f, 90); } }
    const ouv = sortir(t / 7) * (t > 40 ? Math.max(0, 1 - (t - 40) / 6) : 1); if (ouv <= 0) return;
    const [x, y] = P.axes(c), cl = t % 26 > 23 ? 0.25 : 1, H = 0.62 * ouv * cl, z = s => Array.from({ length: 21 }, (_, i) => { const k = i / 10 - 1; return add(c, add(mul(x, k * 1.15), mul(y, s * H * (1 - k * k)))); });
    for (const s of [1, -1]) { P.ligne(z(s), 0.12, 0x40c8ff, 0.8); P.ligne(z(s), 0.035, 0xe8fcff, 1); }
    const r = Math.min(0.42, H * 0.85); P.disque(c, r * 1.9, 0x2090d0, 0.6); P.arc(c, r, 0.07, 0xffc850, 0.95, 0, TAU, x, y); P.disque(c, r * 0.55, 0xffffff, 1);
    for (let i = 0; i < 7; i++) { const k = (i - 3) / 3.6, b = add(c, add(mul(x, k * 1.15), mul(y, H * (1 - k * k) + 0.1))); P.ligne([b, add(b, add(mul(x, k * 0.18), mul(y, 0.26 * ouv)))], 0.045, 0xffc850, 0.9 * ouv, null, 0, 0.01); }
  }

  // --- Drain de sang : des filets relient la cible au lanceur, qui les absorbe.
  filet(s, i, t) { const to = off(this.corps(), 0, 1.2, 0), q = s * 7 + i * TAU / 3 - t * 0.45; return this.at(mix(this.end, to, s), q, Math.sin(Math.PI * s) * 0.38); }
  drain_de_sang() {
    const a = this.age, e = this.end, to = this.chest();
    if (a === 0) { this.gerbe(e, this.n(12), 0xd00820, 0.24, 0.05, 12); for (let i = 0; i < 4; i++) this.un('damage_indicator', add(e, this.jit(0.6))); for (let i = 0; i < 12; i++) this.un('dust_sang', add(e, this.jit(0.7))); }
    if (a < 18) { const v = mul(sub(to, e), 1 / 24); for (let i = 0; i < this.n(3); i++) this.glow(add(e, this.jit(0.5)), i % 2 ? 0xff3050 : 0xb00418, 0.2, 0.9, 13, ...v); this.un('dust_sang', add(mix(e, to, rnd()), this.jit(0.3))); }
    if (a > 6 && a < 24) this.aspire(to, this.n(2), 0xff3050, 0.9, 5);
    if (a === 22) this.gerbe(to, this.n(14), 0xff3050, 0.18, 0.04, 14, 0.5);
    return a < 38;
  }
  drain_de_sang_rubans(P, t) {
    CERCLES.sang(P, this.sol(), t, 0.85 * enveloppe(t, 2, 20, 32));
    const s1 = Math.min(1, t / 7), s0 = Math.min(1, Math.max(0, (t - 16) / 7)), to = off(this.corps(), 0, 1.2, 0);
    if (s0 < s1) for (let i = 0; i < 3; i++) { const z = Array.from({ length: 29 }, (_, k) => this.filet(s0 + (s1 - s0) * k / 28, i, t)); P.ligne(z, 0.13, i ? 0xb00418 : 0xff1838, 0.75, null, 0.75, 0.08); P.ligne(z, 0.035, 0xff90a0, 0.9, null, 0.9, 0.025); for (let k = 0; k < 4; k++) { const s = (t * 0.11 + k / 4 + i / 12) % 1; if (s > s0 && s < s1) P.disque(this.filet(s, i, t), 0.22, 0xff2040, 0.95); } }
    if (t > 6) { const f = enveloppe(t - 6, 3, 17, 24); P.disque(to, 0.5 + 0.1 * Math.sin(t * 1.4), 0xd00820, 0.75 * f); P.disque(to, 0.2, 0xffb0b8, 0.9 * f); }
    this.onde(P, to, t - 22, 9, 1.2, 0.14, 0xff3050, 0.9);
  }

  // --- Lame de sang : un croissant tranchant, puis une entaille en croix.
  lame_de_sang() {
    const a = this.age, de = this.hand();
    if (a === 0) this.T = Math.max(2, Math.min(7, Math.round(len(sub(this.end, de)) / 2.2)));
    const T = this.T;
    if (a > 0 && a <= T) { const h = this.tete(a, de, T), p = this.tete(a - 1, de, T); this.chemin(p, h, 0.3, q => { const s = (rnd() - 0.5) * 2; this.glow(add(q, add(mul(this.right, s), mul(this.up, s * 0.45))), rnd() < 0.4 ? 0xff3050 : 0xa00414, 0.15, 0.9, 9, 0, -0.012, 0); }); this.chemin(p, h, 0.8, q => this.un('dust_sang', add(q, this.jit(0.9)))); }
    if (a === T) { const e = this.end; this.gerbe(e, this.n(24), 0xd00820, 0.26, 0.1, 12); this.gerbe(e, this.n(10), 0xff5068, 0.14, 0.15, 10); for (let i = 0; i < 18; i++) this.un('dust_sang', add(e, this.jit(0.9))); for (let i = 0; i < 5; i++) this.un('damage_indicator', add(e, this.jit(0.6))); }
    if (a > T && a < T + 12 && a % 2) this.un('dust_sang', add(this.end, this.jit(0.6)));
    return a < T + 24;
  }
  lame_de_sang_rubans(P, t) {
    const T = this.T || 4, de = this.hand(), e = this.end, u = norm(add(this.right, mul(this.up, 0.45))), l = t - T; CERCLES.sang(P, this.sol(), t, 0.85 * enveloppe(t, 2, 9, 19), 1, 4);
    if (l <= 0) for (let i = 3; i >= 0; i--) { const k = t - i * 0.45; if (k < 0) continue; const h = this.tete(k, de, T), g = [1, 0.4, 0.22, 0.1][i], r = 0.6 + 0.6 * Math.min(1, k / 2); P.croissant(h, u, this.dir, r, 0.75, 0xd00418, 0.95 * g); if (!i) P.croissant(h, u, this.dir, r, 0.22, 0xffb0b8, 1); }
    if (l > 0 && l < 12) for (const [s, d] of [[0.7, 0], [-0.7, 1.5]]) { const k = l - d; if (k <= 0) continue; const f = Math.max(0, 1 - k / 10), g = 1.7 * sortir(k / 3), x = add(mul(this.right, Math.cos(s)), mul(this.up, Math.sin(s))), A = add(e, mul(x, g)), B = sub(e, mul(x, g)); for (const Q of [A, B]) { P.ligne([e, Q], 0.22 * f, 0xe00820, f, null, 0, 0.01); P.ligne([e, Q], 0.07 * f, 0xffd0d4, f, null, 0, 0.005); } }
    this.onde(P, e, l, 7, 1.3, 0.14, 0xb00418, 0.8);
  }

  // --- Pacte de sang : grand pentacle, cinq flux montent des pointes vers le coeur.
  pacte_de_sang() {
    const a = this.age, o = this.origin, c = this.caster(), coeur = off(c, 0, 1.2, 0), pointe = i => auSol(o, 2.2, a * 0.006 - Math.PI / 2 + i * TAU / 5, 0.05);
    if (a < 14) this.un('dust_sang', auSol(o, 2.2, -Math.PI / 2 + TAU * a / 12, 0.05));
    if (a > 10 && a < 40 && a % 2 === 0) for (let i = 0; i < 5; i++) this.rise(pointe(i), i % 2 ? 0xff3050 : 0xb00418, 0.15, 0.03);
    if (a > 14 && a < 34) this.aspire(coeur, this.n(2), 0xff3050, 1, 6);
    if (a === 30) { this.gerbe(coeur, this.n(24), 0xd00820, 0.26, 0.07, 15, 0.2); for (let i = 0; i < 5; i++) this.un('damage_indicator', add(coeur, this.jit(0.8))); for (let i = 0; i < 14; i++) this.un('crimson_spore', add(coeur, this.jit(1.6))); }
    if (a > AURA.debut && a < AURA.fin - 14) { if (a % 3 === 0) this.rise(auSol(c, 0.6, rnd() * TAU, 0.1), rnd() < 0.5 ? 0xff3050 : 0xb00418, 0.12, 0.03); if (a % 8 === 0) this.un('dust_sang', auSol(c, 0.45, rnd() * TAU, 0.5 + rnd() * 0.5)); }
    return a < AURA.fin;
  }
  pacte_de_sang_rubans(P, t) {
    const o = this.sol(), c = off(this.corps(), 0, 1.2, 0), f = enveloppe(t, 2, 42, 56); CERCLES.sang(P, o, t, 0.95 * f, 1.76, 12);
    for (let i = 0; i < 5; i++) {
      const b = auSol(o, 2.2, t * 0.006 - Math.PI / 2 + i * TAU / 5, 0.05); if (t > 10) P.disque(off(b, 0, 0.12, 0), 0.28 + 0.05 * Math.sin(t + i), 0xff1838, 0.8 * f);
      const s1 = Math.min(1, (t - 12) / 9), s0 = Math.max(0, (t - 26) / 7); if (s1 <= 0 || s0 >= s1) continue;
      const z = Array.from({ length: 15 }, (_, k) => { const s = s0 + (s1 - s0) * k / 14, p = mix(b, c, s); return off(p, Math.sin(s * 6 + i + t * 0.3) * 0.12 * (1 - s), Math.sin(Math.PI * s) * 0.9, Math.cos(s * 6 + i) * 0.12 * (1 - s)); });
      P.ligne(z, 0.12, 0xc00418, 0.7, null, 0.9, 0.05); P.ligne(z, 0.035, 0xff90a0, 0.8, null, 1, 0.02);
    }
    if (t > 18) { const g = enveloppe(t - 18, 4, 28, 38), bat = 1 + 0.3 * Math.pow(Math.max(0, Math.sin(t * 0.75)), 4); P.disque(c, 0.55 * bat, 0xd00820, 0.8 * g); P.disque(c, 0.2 * bat, 0xffb0b8, 0.9 * g); }
    const l = t - 30; if (l > 0 && l < 14) { const r = 2.4 * sortir(l / 9), g = 1 - l / 14; P.mur(o, r, 1.8, 0xc00418, 0.6 * g); P.arc(o, r, 0.2, 0xff3050, 0.8 * g); }
    this.aura(P, t, (t, f) => {
      const bat = Math.pow(Math.max(0, Math.sin(t * 0.35)), 4); P.disque(c, 0.4 + 0.15 * bat, 0xd00820, (0.35 + 0.35 * bat) * f); P.disque(c, 0.14 + 0.06 * bat, 0xffb0b8, (0.35 + 0.45 * bat) * f);
      for (let i = 0; i < 2; i++) { const z = Array.from({ length: 14 }, (_, k) => { const q = t * 0.16 - k * 0.17 + i * Math.PI; return auSol(c, 0.72, q, -0.35 + 0.35 * Math.sin(q + i * 2)); }); P.ligne(z, 0.12, 0xc00418, 0.85 * f, null, 0, 0.02); P.ligne(z, 0.035, 0xff90a0, 0.8 * f, null, 0, 0.01); }
      P.arc(off(c, 0, -1.15, 0), 0.8 + 0.12 * bat, 0.12, 0xc00418, (0.4 + 0.3 * bat) * f);
    });
  }

  // --- Boule de plasma, commune au Tir et à la Salve. l : ticks depuis le départ ; k : échelle.
  ouBille(b, t) { const f = Math.min(1, Math.max(0, t / b.V)); return add(mix(b.de, b.e, f), mul(this.up, Math.sin(f * Math.PI) * b.courbe)); }
  tirer(de, e, k = 1, courbe = 0) { return { de, e, k, courbe, V: Math.max(2, Math.min(9, Math.round(len(sub(e, de)) / 3))), arcs: [] }; }
  bille(b, l) {
    const { de, e, V, k } = b; if (l < 0) return;
    if (l === 0) for (let i = 0; i < 12; i++) this.glow(this.at(de, TAU * i / 12, 0.12), 0x8a4dff, 0.16 * k, 0.85, 7, ...mul(sub(this.at(de, TAU * i / 12, 1), de), 0.05));
    if (l > 0 && l <= V) {
      const h = this.ouBille(b, l), p = this.ouBille(b, l - 1);
      this.chemin(p, h, 0.3, q => this.glow(add(q, this.jit(0.1)), 0x7a38ff, 0.24 * k, 0.75, 9));
      this.chemin(p, h, 0.3 / k, (q, f) => { const s = (l + f) * 2.4; this.glow(this.at(q, s, 0.32 * k), 0x3aa8ff, 0.1, 0.9, 11); this.glow(this.at(q, s + Math.PI, 0.32 * k), 0x9a60ff, 0.1, 0.9, 11); });
    }
    if (l === V) {
      this.glow(e, 0xf0e8ff, k, 0.95, 5);
      this.gerbe(e, this.n(24 * k), 0x7a38ff, 0.3 * k, 0.085 * k, 13); this.gerbe(e, this.n(14 * k), 0x3aa8ff, 0.2 * k, 0.13 * k, 11); this.gerbe(e, this.n(12 * k), 0x4010b0, 0.45 * k, 0.04, 18);
      for (let i = 0; i < 10 * k; i++) this.un('reverse_portal', add(e, this.jit(0.6)), mul(this.dir3(), 0.06));
    }
    b.arcs = l >= V && l < V + 9 ? (l - V) % 2 && b.arcs.length ? b.arcs : Array.from({ length: Math.round(6 * k) }, () => eclair(e, add(e, mul(this.dir3(), (0.9 + rnd() * 1.1) * k)), 6, 0.13 * k)) : [];
    if (l > V && l < V + 18 && rnd() < 0.7 * k) this.rise(add(e, this.jit(1.4)), rnd() < 0.5 ? 0x3aa8ff : 0x8a4dff, 0.09, 0.015);
  }
  bille_rubans(P, b, l) {
    const { V, k, e } = b; if (l < 0) return;
    if (l < V + 2) { const h = this.ouBille(b, l), q = this.ouBille(b, l - 1.6); if (len(sub(h, q)) > 0.05) { P.ligne([h, q], 0.26 * k, 0x6a28ff, 0.75, null, 0, 0.05); P.ligne([h, q], 0.08 * k, 0xd8ccff, 0.9, null, 0, 0.01); } if (l <= V) { P.disque(h, 0.75 * k, 0x6a28ff, 0.85); P.disque(h, 0.3 * k, 0xf0e8ff, 1); } }
    this.onde(P, e, l - V, 8, 2.3 * k, 0.24 * k, 0x7a38ff, 0.95); this.onde(P, e, l - V - 1, 8, 2 * k, 0.13 * k, 0x3aa8ff, 0.9, [1, 0, 0], [0, 0, 1]);
    this.foudre(P, b.arcs, 0x5a40ff, 0xe0f0ff, Math.max(0, 1 - (l - V) / 9), 0.75);
  }
  aspirePlasma(a, de) { if (a < 2) { this.aspire(de, this.n(7), 0x8a4dff, 0.9, 4); this.aspire(de, this.n(4), 0x3aa8ff, 0.7, 4); } if (a < 3) this.glow(de, 0x8a4dff, 0.2 + a * 0.1, 0.7, 3); }

  // --- Tir de plasma : aspiration, boule dense, implosion puis arcs électriques.
  tir_plasma() {
    const a = this.age, de = this.mouth(); if (a === 0) this.b = this.tirer(de, this.end);
    this.aspirePlasma(a, de); this.bille(this.b, a - 3); return a < this.b.V + 27;
  }
  tir_plasma_rubans(P, t) { CERCLES.lune(P, this.sol(), t, 0.75 * enveloppe(t, 2, 8, 17)); this.bille_rubans(P, this.b, t - 3); }

  // --- Salve de plasma : trois boules plus petites aux trajectoires courbes.
  salve_plasma() {
    const a = this.age, de = this.mouth();
    if (a === 0) this.salve = [-1, 0, 1].map(s => this.tirer(add(de, mul(this.right, s * 0.3)), off(add(this.end, mul(this.right, s * 1.2)), 0, s ? 0 : 0.3, 0), 0.65, s * 0.7));
    this.aspirePlasma(a, de); this.salve.forEach((b, i) => this.bille(b, a - 3 - i * 6)); return a < this.salve[0].V + 38;
  }
  salve_plasma_rubans(P, t) { CERCLES.lune(P, this.sol(), t, 0.75 * enveloppe(t, 2, 18, 28)); this.salve.forEach((b, i) => this.bille_rubans(P, b, t - 3 - i * 6)); }

  // --- Piqué nocturne : bond dans l'ombre, silhouette ailée qui plonge, choc au sol.
  vol(t) { const f = Math.min(1, Math.max(0, t / 6)); return add(mix(off(this.origin, 0, 0.9, 0), off(this.end, 0, 0.5, 0), f), [0, Math.sin(Math.pow(f, 0.8) * Math.PI) * 2.8, 0]); }
  pique_nocturne() {
    const a = this.age, D = 6, o = off(this.origin, 0, 1, 0), e = this.end;
    if (a === 0) { this.arcs = []; this.gerbe(o, this.n(22), 0x5018c0, 0.42, 0.05, 16); for (let i = 0; i < 9; i++) this.un('large_smoke', add(o, this.jit(0.9)), mul(this.dir3(), 0.03)); }
    if (a > 0 && a <= D) this.chemin(this.vol(a - 1), this.vol(a), 0.25, q => { this.glow(add(q, this.jit(0.4)), 0x5018c0, 0.3, 0.8, 12); if (rnd() < 0.5) this.glow(add(q, this.jit(0.8)), 0x3aa8ff, 0.1, 0.9, 12); });
    if (a === D) { this.gerbe(off(e, 0, 0.2, 0), this.n(30), 0x7a38ff, 0.32, 0.09, 14, 0.7); this.gerbe(off(e, 0, 0.2, 0), this.n(14), 0x3aa8ff, 0.18, 0.13, 13, 0.7); for (let i = 0; i < 14; i++) this.un('reverse_portal', auSol(e, 0.5, rnd() * TAU, 0.2), auSol([0, 0, 0], 0.15, rnd() * TAU, 0.03)); for (let i = 0; i < 6; i++) this.un('large_smoke', auSol(e, 0.8, rnd() * TAU), [0, 0.02, 0]); }
    const l = a - D; if (l >= 0 && l < 7) this.crete(e, 0.6 + 3.9 * sortir(l / 7), this.n(14), [0x7a38ff, 0x3aa8ff, 0x5018c0], 0.22, 11, 0.03);
    this.arcs = l >= 0 && l < 10 ? l % 2 ? this.arcs : this.rampants(e, 6, 0.5, 1.5 + Math.min(3, l * 0.6)) : [];
    if (l > 2 && l < 22) this.rise(auSol(e, rnd() * 4, rnd() * TAU), rnd() < 0.5 ? 0x3aa8ff : 0x8a4dff, 0.1, 0.02);
    return a < 40;
  }
  pique_nocturne_rubans(P, t) {
    const D = 6, e = off(this.end, 0, -0.1, 0), l = t - D; CERCLES.lune(P, this.sol(), t, 0.7 * enveloppe(t, 1, 4, 12)); if (l > 0) CERCLES.lune(P, e, l, 0.9 * enveloppe(l, 2, 14, 26));
    if (l < 3) {
      const z = Array.from({ length: 9 }, (_, i) => this.vol(t - i * 0.4)).filter((p, i, L) => !i || len(sub(p, L[i - 1])) > 0.02); if (z.length > 1) { P.ligne(z, 0.35, 0x5a20e0, 0.7, null, 0, 0.05); P.ligne(z, 0.09, 0xc8b0ff, 0.9, null, 0, 0.01); }
      if (l < 0.3) { const p = this.vol(t), av = norm(sub(this.vol(t + 0.3), this.vol(t - 0.3))), ht = norm(cross(this.right, av)), ouv = Math.min(1, t / 2) * (0.75 + 0.25 * Math.cos(t * 0.9)); for (const s of [1, -1]) { const x = (k, q, h) => add(p, add(mul(this.right, s * k * ouv), add(mul(av, q), mul(ht, h)))), a = x(0, 0.8, 0), b = x(1.3, 0.25, 0.45), c = x(2.7, -0.7, 0.1), d = x(1.4, -0.7, 0), f = x(0, -0.8, 0); P.tri(a, b, f, 0x5018d0, 0.75, 0.6, 0.35); P.tri(b, d, f, 0x5018d0, 0.6, 0.3, 0.35); P.tri(b, c, d, 0x5018d0, 0.6, 0.5, 0.3); P.ligne([a, b, c], 0.07, 0xb090ff, 1); } P.disque(add(p, mul(av, 0.8)), 0.25, 0x60c0ff, 0.9); }
    }
    if (l > 0) { for (const [d, w, c1, c2] of [[0, 0.5, 0x6a28ff, 0xd8ccff], [2.5, 0.3, 0x2080ff, 0xb0e0ff]]) { const k = l - d; if (k > 0 && k < 11) { const r = 0.5 + 4 * sortir(k / 8), f = 1 - k / 11; P.arc(e, r, w * f + 0.08, c1, 0.8 * f); P.arc(e, r, 0.09, c2, f); P.mur(e, r, 0.9, c1, 0.5 * f); } } if (l < 5) P.disque(off(e, 0, 0.6, 0), 1.6, 0x8a4dff, 0.9 * (1 - l / 5)); this.foudre(P, this.arcs, 0x6a30ff, 0xe0e8ff, Math.max(0, 1 - l / 11)); }
  }

  // --- Souffle des dragons : cône de 12 blocs. Blanc : la cible gèle. Noir : la foudre tombe.
  souffle(blanc) {
    const a = this.age, l = a - 2, m = this.mouth(), d = this.dir, cols = blanc ? [0x3a8cff, 0x90d8ff, 0xe0f6ff, 0x2060e0] : [0xe01808, 0xff6a10, 0xffb040, 0x900410], pied = [this.end[0], 0.05, this.end[2] + 0.3], L = Math.max(2, Math.ceil(len(sub(this.end, m)) / 1.1));
    if (a === 0) { this.arcs = []; this.aspire(m, this.n(10), cols[1], 1, 4); }
    if (l >= 0 && l < 20) {
      const front = Math.min(12, (l + 1) * 1.1);
      for (let i = 0; i < this.n(24); i++) { const x = Math.pow(rnd(), 0.75) * front, s = 0.05 + x * 0.1, p = add(m, add(mul(d, x), add(mul(this.right, gauss() * s * 0.6), mul(this.up, gauss() * s * 0.6)))); this.glow(p, cols[rnd() * 4 | 0], 0.18 + x * 0.045, 0.85, 10, ...mul(norm(sub(p, sub(m, mul(d, 0.6)))), 0.16)); }
      for (let i = 0; i < 6; i++) this.un(blanc ? (i % 2 ? 'snowflake' : 'soul_fire_flame') : 'flame', m, mul(norm(add(d, mul(this.dir3(), 0.16))), 0.4 + rnd() * 0.25));
      if (!blanc && l % 2 === 0) this.arcs = [0, 1].map(() => eclair(m, add(m, add(mul(d, front), mul(this.dir3(), front * 0.09))), 13, 0.28));
    } else this.arcs = [];
    if (l === L) {
      this.gerbe(this.end, this.n(20), cols[1], 0.28, 0.08, 14, 0.2);
      if (blanc) { this.pousser(pied, 0.75, 9, 1.5, a); this.pousser(pied, 1.4, 9, 0.8, a + 3); }
      else W.bolts.push(newBolt(W.target));
    }
    if (l >= L && l < L + 12) { if (blanc) { if (l % 2) this.spark(add(this.end, this.jit(2)), 0xe0f6ff, 0.13, 22); } else { this.un('flame', add(this.end, this.jit(0.9)), [0, 0.04, 0]); this.un('electric_spark', add(this.end, this.jit(1.5))); } }
    this.solArcs = !blanc && l >= L && l < L + 8 ? l % 2 ? this.solArcs || [] : this.rampants(pied, 6, 0.3, 2.2) : [];
    this.L = L; return a < 46;
  }
  souffle_rubans(P, t, blanc) {
    const l = t - 2, m = this.mouth(), d = this.dir, c1 = blanc ? 0x2878ff : 0xe01808, c2 = blanc ? 0xd0f0ff : 0xffc060; (blanc ? CERCLES.glace : CERCLES.foudre)(P, this.sol(), t, 0.85 * enveloppe(t, 2, 20, 32));
    this.dessineGlaces(P, t); if (l < 0) return P.disque(m, 0.2 + t * 0.12, c1, 0.8);
    const fin = l < 18 ? 1 : Math.max(0, 1 - (l - 18) / 5), front = Math.min(6, l * 1.1);
    const loin = Math.min(12, l * 1.1), pas = Array.from({ length: 7 }, (_, i) => add(m, mul(d, loin * i / 6)));
    P.ligne(pas, 0.15, c1, 0.6 * fin, null, 0.12 * fin, 0.15 + loin * 0.13); P.ligne([m, add(m, mul(d, front))], 0.12, c1, 0.75 * fin, null, 0, 0.12 + front * 0.13); P.ligne([m, add(m, mul(d, front * 0.7))], 0.06, c2, 0.9 * fin, null, 0, 0.1 + front * 0.03); P.disque(m, 0.35, c2, 0.8 * fin);
    for (let i = 0; i < 9; i++) { const x = (l - i * 2.1) * 1.1; if (x > 0 && x < 12) P.arc(add(m, mul(d, x)), 0.1 + x * 0.12, 0.1 + x * 0.02, i % 2 ? c1 : c2, 0.6 * (1 - x / 13), 0, TAU, this.right, this.up); }
    this.foudre(P, this.arcs, 0xff1028, 0xffe0d8, fin, 0.8); this.foudre(P, this.solArcs, 0xff1028, 0xffe0d8, Math.max(0, 1 - (l - this.L) / 9));
    this.onde(P, off(this.end, 0, -1.55, 0), l - this.L, 9, 2.2, 0.25, c1, 0.9, [1, 0, 0], [0, 0, 1]);
  }

  // --- Rugissements : inspiration, cri, trois ondes au sol. Noir : éclairs rampants. Blanc : pics de glace.
  rugissement(blanc) {
    const a = this.age, o = this.origin, D = 3, c = blanc ? [0x3a8cff, 0x90d8ff, 0xe0f6ff] : [0xd01020, 0xff6a38, 0xffd8c8];
    if (a === 0) this.arcs = [];
    if (a < 2) { this.aspire(this.mouth(), this.n(9), c[0], 1.3, 4); this.aspire(this.mouth(), this.n(4), c[1], 1, 4); }
    if (a === D) {
      this.glow(this.mouth(), c[2], 0.5, 0.9, 4);
      for (let i = 0; i < this.n(16); i++) { const v = norm(add(this.dir, mul(this.dir3(), 0.5))); this.glow(this.mouth(), i % 3 ? c[0] : c[1], 0.22, 0.85, 12, ...mul(v, 0.06 + rnd() * 0.08)); }
    }
    for (let w = 0; w < 3; w++) {
      const l = a - D - w * 5; if (l < 0 || l > 9) continue;
      const r = FxPlus.front(l); this.crete(o, r, this.n(10 + r * 3.5), [c[1], c[0], c[0], c[0]], 0.2, 9, 0.027);
      if (l > 1 && l % 2 === 0) for (let i = 0; i < 9; i++) this.un(blanc ? 'snowflake' : 'flame', auSol(o, r, rnd() * TAU, 0.05), [0, (blanc ? 0.12 : 0.05) + rnd() * 0.05, 0]);
    }
    const l = a - D;
    if (blanc) { if (l === 1) this.pousser(o, 2.6, 8, 0.8, a); if (l === 3) this.pousser(o, 5, 12, 1.1, a); if (l === 6) this.pousser(o, 7.3, 16, 1.4, a); }
    else if (l >= 0 && l < 16) {
      if (l % 2 === 0) { const r = FxPlus.front(Math.min(9, l + 2)); this.arcs = this.rampants(o, 6, Math.max(0.6, r - 4.5), r); }
      for (const z of this.arcs) if (rnd() < 0.5) this.un('electric_spark', z[z.length - 1], [gauss() * 0.3, 0.3, gauss() * 0.3]);
    } else this.arcs = [];
    if (l > 8 && l < 26) for (let i = 0; i < 2; i++) this.rise(auSol(o, 1.5 + rnd() * 6, rnd() * TAU), rnd() < 0.7 ? c[0] : c[1], 0.1, 0.02);
    return a < 38;
  }
  static front(l) { return 0.6 + 7.4 * (1 - Math.pow(1 - Math.min(1, l / 9), 1.8)); }
  rugissement_rubans(P, t, blanc) {
    const D = 3, o = this.sol(), m = this.mouth(), c = blanc ? [0x1850d0, 0x58b8ff, 0xe0f6ff, 0x3a8cff] : [0xb00818, 0xff4030, 0xffc0a8, 0xe01828];
    (blanc ? CERCLES.glace : CERCLES.foudre)(P, o, t, 0.8 * enveloppe(t, 2, 12, 22)); this.dessineGlaces(P, t);
    for (let w = 0; w < 3; w++) {
      const l = t - D - w * 5; if (l < 0 || l > 10) continue;
      const r = FxPlus.front(l), f = 1 - l / 10;
      P.arc(o, r, 0.5 * f + 0.1, c[0], 0.7 * f); P.arc(off(o, 0, 0.01, 0), r, 0.12, w ? c[1] : c[2], 0.95 * f);
    }
    for (let i = 0; i < 4; i++) { const l = t - D - i * 1.6; if (l > 0 && l < 7) P.arc(add(m, mul(this.dir, 0.2 + l * 0.42)), 0.12 + l * 0.17, 0.07, i % 2 ? c[1] : c[3], 0.8 * (1 - l / 7), 0, TAU, this.right, this.up); }
    this.foudre(P, this.arcs, 0xff1028, 0xffe0d8, Math.max(0, 1 - (t - D) / 18));
  }

  // --- Ailes : mêmes formes et même vol que dans le mod (ClientWings, WingKind, BloodWingsRenderer).
  // Une démonstration enchaîne les étapes ; en jeu, elles viennent des touches et du regard.
  // d : durée en ticks ; sans d, l'étape finit toute seule (sommet atteint, ou sol touché).
  etapes() {
    const vol = [{ n: 'Vol plané', m: 'vol', d: this.st.dragon ? 36 : 46, bat: this.st.dragon ? [4] : [4, 24], reg: -4 }, { n: 'Virage', m: 'vol', d: 22, vire: 1, reg: -4 }];
    const envol = [{ n: 'Charge au sol', m: 'charge' }, { n: 'Envol chargé', m: 'air' }];
    return this.st.dragon
      ? [...(this.st.prop ? [{ n: 'Cocon', m: 'sol', d: OUVRE }, { n: 'Ouverture', m: 'sol', d: 24 }] : [{ n: 'Ouverture', m: 'sol', d: 20 }]), ...envol, { n: 'Vol stationnaire', m: 'place', d: 34, avance: 1 }, ...vol, { n: 'Piqué', m: 'vol', sol: 1, reg: 62 }, { n: 'Onde de choc', m: 'sol', d: 34 }, { n: 'Fermeture', m: 'fin' }]
      : [{ n: 'Ouverture', m: 'sol', d: 16 }, ...envol, { n: 'Vol stationnaire', m: 'place', d: 34, avance: 1 }, ...vol, { n: 'Piqué', m: 'vol', d: 18, reg: 40 }, { n: 'Remontée', m: 'vol', d: 24, bat: [6], reg: -10 }, { n: 'Vol stationnaire', m: 'place', d: 26 }, { n: 'Fermeture', m: 'fin' }];
  }
  ailes(blanc) { return this.voler(STYLE_DRAGON[blanc ? 'blanc' : 'noir']); }
  ailes_rubans(P, t, blanc) { this.vol_rubans(P, t, blanc ? CERCLES.glace : CERCLES.foudre); }
  ailes_de_sang() { return this.voler(STYLE_AILES.sang); }
  ailes_de_sang_rubans(P, t) { this.vol_rubans(P, t, CERCLES.sang); }
  // Onde au sol des dragons, à l'ouverture puis à chaque envol (FxDragon.Ailes).
  onde_dragon(o, n) {
    const blanc = !this.st.eclairs; this.ondes.push({ o, ne: this.age });
    this.gerbe(off(o, 0, 0.3, 0), this.n(24), blanc ? 0x58b8ff : 0xd01020, 0.28, 0.08, 14, 0.2);
    for (let i = 0; i < 16; i++) { const q = TAU * i / 16; this.un('cloud', auSol(o, 0.6, q), auSol([0, 0, 0], 0.22, q, 0.02)); }
    if (!blanc) for (let i = 0; i < n; i++) W.bolts.push(newBolt(auSol(o, 4, rnd() * TAU)));
  }
  // Onde de choc à l'atterrissage (FxDragon.Choc) ; la terre qui saute n'est pas montrée ici.
  front_choc(c, l) { return 0.5 + (c.R - 0.5) * sortir(l / 9); }
  choc(vitesse) { const k = Math.min(1, Math.max(0, (vitesse - 0.4) / 1)); this.chocs.push({ o: off(W.caster.pos, 0, 0.05, 0), ne: this.age, R: 3.5 + 4.5 * k }); if (this.st.eclairs && k > 0.4) W.bolts.push(newBolt(auSol(W.caster.pos, 4, rnd() * TAU))); }
  vivre_chocs() {
    const blanc = !this.st.eclairs, c1 = blanc ? 0x58b8ff : 0xd01020, c2 = blanc ? 0xe0f6ff : 0xff6a38;
    for (const c of this.chocs) {
      const a = this.age - c.ne, { o, R } = c; if (a > 30) continue;
      if (a === 0) this.gerbe(off(o, 0, 0.3, 0), this.n(14 + R * 3), c1, 0.3, 0.1, 15, 0.5);
      if (a < 8) { const r = this.front_choc(c, a), n = 8 + r * 3 | 0; this.crete(o, r, n, [c1, c2], 0.24, 11, 0.05); for (let i = 0; i < n; i += 3) { const q = rnd() * TAU; this.un('cloud', auSol(o, r, q, 0.15), auSol([0, 0, 0], 0.12, q, 0.03)); } }
      if (blanc) { if (a === 2) this.pousser(o, R * 0.45, 3 + R | 0, 0.9, this.age); if (a === 5) this.pousser(o, R * 0.85, 4 + R * 1.8 | 0, 0.7 + R * 0.08, this.age); }
      else if (a < 14 && a % 3 === 0) { const n = 4 + R * 0.7 | 0; c.arcs = Array.from({ length: n }, (_, i) => { const q = TAU * (i + rnd() * 0.8) / n; return eclair(auSol(o, 0.4, q), auSol(o, this.front_choc(c, a), q + gauss() * 0.12), 9, 0.2, true); }); }
    }
  }
  chocs_rubans(P, t, cercle, m, clair) {
    for (const c of this.chocs) {
      const u = t - c.ne; if (u > 30) continue; cercle(P, c.o, u, 0.8 * enveloppe(u, 2, 14, 28));
      for (const d of [0, 4]) { const l = u - d; if (l > 0 && l < 14) { const r = this.front_choc(c, l), g = 1 - l / 14; P.arc(c.o, r, 0.5 * g + 0.08, m, 0.85 * g); P.arc(c.o, r, 0.1, clair, 0.95 * g); P.mur(c.o, r, (d ? 0.6 : 1.3) * g + 0.2, m, 0.55 * g); } }
      this.foudre(P, c.arcs, 0xff1028, 0xffe0d8, Math.max(0, 1 - u / 20), 1.1);
    }
    this.dessineGlaces(P, t);
  }
  voler(st) {
    const a = this.age, c = W.caster;
    if (a === 0) {
      this.st = st;
      Object.assign(this, { ouv: 0, ouvO: 0, plane: 0, planeO: 0, bat: st.dragon ? 0 : 14, vit: [0, 0, 0], pique: 0, piqueO: 0, vire: 0, vireO: 0, phase: 0, phaseO: 0, amp: 0.4, ampO: 0.4, traces: [0, 1].map(() => ({ pts: [], coupe: true })), ondes: [], chocs: [], glaces: [], plan: this.etapes(), k: 0, l: 0, haut: 0 });
      c.vel = null; c.couche = 0; c.regard = 0;
      this.coc = this.cocO = st.prop ? 1 : 0; this.queue = null;
      if (st.prop) this.bat = 14; else if (st.dragon) this.onde_dragon(off(c.pos, 0, 0.15, 0), 2);
      else { const d = add(c.pos, [0, 1.2, -0.3]); this.gerbe(d, this.n(26), 0xc00818, 0.24, 0.1, 10); for (let i = 0; i < 4; i++) this.un('crimson_spore', add(d, this.jit(0.7))); }
    }
    const e = this.plan[this.k], l = this.l++; let [x, y, z] = this.vit, fini = false; this.nom = e.n;
    this.ouvO = this.ouv; this.planeO = this.plane; this.piqueO = this.pique; this.vireO = this.vire; this.phaseO = this.phase; this.ampO = this.amp; c.coucheO = c.couche;
    // --- déplacement : la vitesse est appliquée, puis le jeu la freine
    let bouge = [0, 0, 0];
    if (e.m === 'charge') {
      for (let i = 0; i < 2; i++) { const q = rnd() * TAU, r = 0.8 + rnd() * 0.9; this.un(st.goutte, auSol(c.pos, r, q, 0.1), [-Math.cos(q) * 0.12, 0.06, -Math.sin(q) * 0.12]); }
      if (l + 1 >= st.charge) {
        fini = true; y = st.envol; z = 0.25 * st.vite; this.bat = 0; this.pose = c.pos[1];
        for (let i = 0; i < 28; i++) { const q = TAU * i / 28; this.un('cloud', auSol(c.pos, 0.5, q, 0.1), auSol([0, 0, 0], 0.28, q, 0.02)); this.un(st.goutte, auSol(c.pos, 1.2, q, 0.15), [0, 0.2, 0]); }
        if (st.dragon) this.onde_dragon(off(c.pos, 0, 0.15, 0), 1);
      }
    } else if (e.m === 'air' || e.m === 'fin') {
      bouge = [0, y, z]; y = (y - 0.08) * 0.98; z *= 0.91;
      fini = e.m === 'air' ? l >= 11 && y <= 0.08 : this.ouv <= 0;
    } else if (e.m === 'place') {
      const but = (e.avance ? 0.26 : 0) * st.vite; z = z / 0.91; z += (but - z) * (but ? 0.06 : 0.045);
      y = y / 0.98 + 0.08; y += (0.075 * Math.sin(this.phase) - y) * 0.3; bouge = [0, y, z]; y = (y - 0.08) * 0.98; z *= 0.91;
    } else if (e.m === 'vol') {
      if (e.bat && e.bat.includes(l)) { this.bat = 0; y = Math.max(y, Math.min(st.maxLift, (y < 0 ? y * 0.4 : y) + st.lift)); if (z < st.maxPushed) z += st.push; }
      const f = c.regard * Math.PI / 180, haut = -Math.sin(f); if (Math.hypot(y, z) < st.cruise) z += Math.cos(f) * st.thrust * Math.min(1, Math.max(0, 1 - haut / 0.35));
      const d5 = Math.cos(f) ** 2, h = z; y += 0.08 * (-1 + d5 * 0.75);
      if (y < 0) { const q = y * -0.1 * d5; y += q; z += q; }
      if (f < 0) { const q = h * haut * 0.04; y += q * 3.2; z -= q; }
      y *= 0.98; z *= 0.99; bouge = [0, y, z];
    }
    const p = add(c.pos, bouge); if (p[1] <= 0) { p[1] = 0; if (e.sol) { fini = true; this.impact = -bouge[1]; } if (e.m !== 'charge') { y = 0; z *= 0.5; } }
    c.pos = p; this.vit = [x, y, z]; if (this.impact) { this.choc(this.impact); this.impact = 0; } this.vivre_chocs();
    // --- ailes
    const vole = e.m === 'vol', place = !vole && (e.m === 'place' || e.m === 'air' && l > 5 || e.m === 'fin' && p[1] > 0), ouverte = e.m !== 'fin', but = e.reg || 0;
    c.regard += Math.max(-5, Math.min(6, (vole ? but : 0) - c.regard)); this.vl = vole ? (this.vl || 0) + 1 : 0; c.couche = vole ? Math.min(1, this.vl ** 2 / 100) : 0;
    const monte = vole ? Math.min(1, Math.max(0, -c.regard / 40)) : 0, tend = vole || place || e.m === 'charge' || st.prop && a >= OUVRE && a < OUVRE + 13;
    this.cocO = this.coc;
    if (st.prop) this.cocon(a, st);
    this.ouv = Math.min(1, Math.max(0, this.ouv + (ouverte ? (st.dragon ? 0.2 : 0.1) : -0.12)));
    this.plane += ((tend ? 1 : 0) - this.plane) * 0.22; this.pique += ((vole ? Math.min(1, Math.max(0, (c.regard - 12) / 33)) : 0) - this.pique) * 0.2; this.vire += ((e.vire || 0) - this.vire) * 0.18;
    this.amp += ((place ? 0.72 : 0.42 + 0.3 * monte) * (1 - this.pique) - this.amp) * 0.15;
    if (e.m === 'charge') { this.amp += (0.95 - this.amp) * 0.15; this.phase += (Math.ceil(this.phase / TAU - 0.02) * TAU + 0.04 * Math.sin(a * 2.1) - this.phase) * 0.2; } else this.phase += place ? 0.36 : 0.24 + 0.1 * monte;
    if (this.bat < 14) this.bat++;
    // --- effets
    if (st.prop) this.bouger_queue();
    const enVol = this.plane > 0.4 && a > OUVRE + 13 | !st.prop & this.plane > 0.4, z2 = [1, -1].map(k => this.pose_aile(c.pos, k, 1));
    if (st.dragon) for (const o of this.ondes) if (a - o.ne < 6) this.crete(o.o, 0.8 + (a - o.ne) * 0.7, this.n(14), st.eclairs ? [0xd01020, 0xff6a38] : [0x58b8ff, 0xe0f6ff], 0.22, 10, 0.03);
    if (!st.dragon && a < 8) this.ring(off(c.pos, 0, 0.1, 0), 0.5 + a * 0.2, this.n(20), 0xb00010, 0.18, 0.01);
    if (st.dragon && this.bat === 4 && enVol) for (let i = 0; i < 20; i++) { const q = TAU * i / 20; this.un('cloud', auSol(c.pos, 1, q, 0.3), auSol([0, 0, 0], 0.35, q, -0.12)); }
    if (this.ouv > 0 && rnd() < (st.dragon && enVol ? 1 : this.bat < 14 ? 0.8 : vole ? 0.35 : 0.12)) this.un(st.goutte, z2[rnd() * 2 | 0].doigts[rnd() * 4 | 0][3], [0, -0.05, 0]);
    if (st.eclairs) this.eclairs = a % 5 >= 3 ? null : a % 5 ? this.eclairs : [rnd() < 0.5 ? 0 : 1, rnd() * 4 | 0, Array.from({ length: 7 }, () => mul(this.dir3(), 0.16))];
    this.traces.forEach((t, i) => {
      if (enVol && this.ouv > 0) { t.pts.push({ p: z2[i].doigts[0][3], ne: a + 1, vie: 8 + (st.vie - 8) * Math.min(1, Math.max(0, (len(bouge) - 0.1) / 0.4)) | 0, lie: !t.coupe }); t.coupe = false; } else t.coupe = true;
      while (t.pts.length && a - t.pts[0].ne > t.pts[0].vie) t.pts.shift();
    });
    this.vite = len(bouge) * 20;
    if (e.d ? this.l >= e.d : fini) { this.k++; this.l = 0; }
    return this.k < this.plan.length;
  }
  // Ailes refermées, énergie aspirée au coeur, puis ouverture brutale : souffle, rugissement, onde au sol.
  cocon(a, st) {
    const c = W.caster.pos, coeur = off(c, 0, 1.1, 0), glace = st.prop === 'glace', c1 = glace ? 0x58b8ff : 0xff2010, c2 = glace ? 0xe0f6ff : 0xff8a40;
    if (a < OUVRE) {
      this.aspire(coeur, 4, a % 2 ? c1 : c2, 2.6, 7); if (a % 2 === 0) this.un(st.goutte, auSol(c, 1.5, rnd() * TAU, 0.1), [0, 0.08, 0]);
      if (a === 0) this.crete(c, 1, this.n(16), [c1, c2], 0.2, 12, 0.02);
    } else {
      this.coc = Math.max(0, this.coc - 0.34);
      if (a === OUVRE) { this.bat = 0; this.onde_dragon(off(c, 0, 0.15, 0), 2); this.gerbe(coeur, this.n(34), c2, 0.3, 0.2, 14, 0.2); for (let i = 0; i < 24; i++) { const d = this.dir3(0.15); this.un(glace ? 'snowflake' : 'electric_spark', add(coeur, d), mul(d, 0.35)); } }
    }
  }
  // Chaque anneau est tiré par le précédent : la queue traîne, fouette dans les virages et se pose au sol.
  bouger_queue() {
    const c = W.caster, N = 15, l = 0.235 * (0.25 + 0.75 * this.ouv), t = this.age, base = add(c.pos, allonge([0, 0.78, -0.1])), repos = norm(allonge([-0.7 * this.vire, -0.38, -1])), q = [base];
    const vieux = this.queue || Array.from({ length: N + 1 }, (_, i) => add(base, mul(repos, l * i)));
    for (let i = 1; i <= N; i++) {
      const p = q[i - 1], k = i / N, raide = 0.45 - 0.33 * k, ond = 0.16 * (0.4 + k), d = norm(sub(vieux[i], p));
      const v = norm(add(add(mul(d, 1 - raide), mul(repos, raide)), [Math.sin(t * 0.16 - i * 0.42) * ond, Math.sin(t * 0.11 - i * 0.3) * ond * 0.5, 0])), n = add(p, mul(v, l)); n[1] = Math.max(0.05 + 0.1 * (1 - k), n[1]); q.push(n);
    }
    this.queueO = this.queue ? vieux : q; this.queue = q;
  }
  // Pose complète d'une aile au même instant que le dessin.
  pose_aile(p, cote, pt) {
    const L = (a, b) => a + (b - a) * pt, w = this, vol = L(w.planeO, w.plane), g = w.st.sol + (w.st.air - w.st.sol) * vol;
    const z = aileSang({ ouv: L(w.ouvO, w.ouv), coc: L(w.cocO, w.coc) * (1 + 0.05 * cote), vol, pique: L(w.piqueO, w.pique), vire: cote * L(w.vireO, w.vire), phase: L(w.phaseO, w.phase), amp: L(w.ampO, w.amp), bat: w.bat < 14 ? (w.bat + pt) / 14 : -1, t: w.age + pt });
    // Debout en l'air, les ailes se dressent au-dessus du dos.
    const T = Math.PI / 3 * vol * (1 - L(W.caster.coucheO || 0, W.caster.couche || 0)), C = Math.cos(T), S = Math.sin(T);
    const m = q => { const y = (q[1] - 1.3) * g, r = (q[2] - 0.16) * g; return add(p, allonge([cote * q[0] * g, 1.3 + y * C + r * S, -(0.16 - y * S + r * C)], pt)); };
    return { k: g, bras: z.bras.map(m), doigts: z.doigts.map(d => d.map(m)), griffe: z.griffe.map(m), voiles: z.voiles.map(g => g.map(l => l.map(m))) };
  }
  vol_rubans(P, t, cercle) {
    const pt = this.pt, st = this.st, p = this.corps(), f = this.ouvO + (this.ouv - this.ouvO) * pt, m = st.eclairs ? 0xa80814 : 0x2070e8, clair = st.eclairs ? 0xff5040 : 0xc8ecff;
    if (!st.dragon) cercle(P, this.sol(), t, 0.8 * enveloppe(t, 2, 10, 22));
    for (const { o, ne } of this.ondes) {
      const u = t - ne, s = off(o, 0, -0.1, 0); if (u > 24) continue; cercle(P, s, u, 0.85 * enveloppe(u, 2, 12, 24));
      for (const d of [0, 3]) { const l = u - d; if (l > 0 && l < 11) { const r = 0.5 + 4.5 * sortir(l / 9), g = 1 - l / 11; P.arc(s, r, 0.35 * g + 0.06, m, 0.8 * g); P.arc(s, r, 0.09, clair, 0.9 * g); P.mur(s, r, 0.7, m, 0.45 * g); } }
    }
    if (st.dragon) this.chocs_rubans(P, t, cercle, m, clair);
    if (st.prop) {
      if (this.queue) dessinerQueue(P, this.queue.map((q, i) => mix(this.queueO[i], q, pt)), f, st, t, 1.2);
      const coeur = off(p, 0, 1.1, 0), l = t - OUVRE; if (l < 0) { const k = t / OUVRE; P.disque(coeur, 0.3 + 1.3 * k * k + 0.08 * Math.sin(t * 2), st.eclairs ? 0xff2810 : 0x4aa8ff, 0.25 + 0.6 * k); } else if (l < 7) P.disque(coeur, 1.6 + l * 0.5, clair, 0.85 * (1 - l / 7));
    }
    [1, -1].forEach((s, i) => {
      const z = this.pose_aile(p, s, pt), e = this.eclairs; dessinerAile(P, z, f, st, this.traces[i], this.age + pt);
      if (e && e[0] === i) { const d = z.doigts[e[1]]; this.foudre(P, [e[2].map((j, n) => { const k = Math.min(2, n >> 1), q = mix(d[k], d[k + 1], n / 2 - k); return n % 6 ? add(q, j) : q; })], 0xff1028, 0xffe0d8, f, 0.5); }
    });
  }

  // --- Lune de sang (FxEclipse.java) : cercle géant, lune noire, six pluies de lances, chute de la lune, explosion.
  lune(t) {
    const E = ECLIPSE, l = t - E.CHUTE, c = this.origin;
    if (l <= 0) return { o: off(c, 0, E.HAUT + 0.35 * Math.sin(t * 0.07), 0), r: 4.6 * sortir((t - 18) / 34) * (1 + 0.035 * Math.pow(Math.max(0, Math.sin(t * 0.3)), 6)) };
    const k = Math.min(1, l / 14), q = Math.min(1, Math.max(0, (l - 14) / (E.IMPACT - E.CHUTE - 14)));
    return { o: off(c, Math.sin(t * 3.1) * 0.14 * k * (1 - q), E.HAUT + (1.2 - E.HAUT) * q * q * q + 0.35 * Math.sin(E.CHUTE * 0.07) * (1 - q), Math.cos(t * 2.7) * 0.14 * k * (1 - q)), r: 4.6 - 2.9 * k * k };
  }
  // Place i de la couronne de lances qui tourne autour de la lune.
  couronne(i, t) { const q = TAU * i / 24 + t * 0.03; return auSol(off(this.origin, 0, ECLIPSE.HAUT, 0), 7.4, q, 0.9 * Math.sin(q * 3 + t * 0.08)); }
  eclipse_de_sang() {
    const E = ECLIPSE, a = this.age, o = this.origin, haut = off(o, 0, E.HAUT, 0), L = this.lances ||= [];
    W.voile = Math.min(1, a / 45) * (a < E.IMPACT + 20 ? 1 : Math.max(0, 1 - (a - E.IMPACT - 20) / 50));
    W.secousse = a >= E.IMPACT ? 0.55 * Math.pow(Math.max(0, 1 - (a - E.IMPACT) / 26), 2) : a > E.CHUTE ? 0.06 * (a - E.CHUTE) / 22 : 0;
    if (a < 40) { this.crete(o, 16 * sortir(a / 30), 10, [0xd00820, 0xff3050], 0.28, 14, 0.04); for (let i = 0; i < 3; i++) this.un('dust_sang', auSol(o, 16 * Math.sqrt(rnd()), rnd() * TAU, 0.2), [0, 0.2, 0]); }
    if (a > 8 && a < E.CHUTE) { this.aspire(haut, 4, a % 3 ? 0xd00820 : 0xff5068, 9, 12); for (let i = 0; i < 2; i++) this.rise(auSol(o, 16 * Math.sqrt(rnd()), rnd() * TAU, 0.1), rnd() < 0.5 ? 0xff3050 : 0xb00418, 0.22, 0.12); }
    if (a > 45 && a < E.CHUTE) for (let i = 0; i < 2; i++) this.glow(auSol(haut, 3.4 * Math.sqrt(rnd()), rnd() * TAU, -3.6), 0xc00418, 0.2, 0.9, 22, 0, -0.26, 0);
    E.VAGUES.forEach((v, n) => {
      if (a === v - E.VOL) {
        // Une lance par victime, et d'autres au hasard : la zone entière est dangereuse.
        const buts = W.foule.map(e => ({ e })); while (buts.length < W.foule.length + 9) buts.push({ p: auSol(o, 2.5 + 13 * Math.sqrt(rnd()), rnd() * TAU, -0.1) });
        buts.forEach((b, i) => L.push({ ...b, n: v, de: this.couronne((i * 5 + n * 4) % 24, a), inc: [gauss() * 0.12, gauss() * 0.12] }));
      }
      if (a === v) for (const l of L) if (l.n === v) {
        if (l.e) { l.p = [...l.e.p]; this.gerbe(off(l.p, 0, 1, 0), 8, 0xd00820, 0.26, 0.12, 12, 0.3); this.un('damage_indicator', off(l.p, 0, 1.4, 0)); l.soin = true; } else this.gerbe(l.p, 4, 0xff3050, 0.22, 0.1, 9, 0.6);
        this.un('dust_sang', off(l.p, 0, 0.3, 0));
      }
    });
    if (a > E.CHUTE && a < E.IMPACT) { this.aspire(this.lune(a).o, 9, a % 2 ? 0xff3050 : 0xffb0b8, 12, 8); this.crete(o, 16 * (1 - (a - E.CHUTE) / 24), 12, [0xd00820, 0xff5068], 0.3, 8, 0.05); }
    if (a === E.CHUTE + 6) for (const e of W.foule) e.v = [-e.p[0] * 0.05, 0.25, -e.p[2] * 0.05];
    if (a === E.IMPACT) {
      const s = off(o, 0, 0.8, 0); this.gerbe(s, 90, 0xd00820, 0.6, 0.55, 26, 0.35); this.gerbe(s, 50, 0xff90a0, 0.35, 0.8, 18, 0.25); this.gerbe(s, 40, 0xffffff, 0.3, 0.4, 10);
      for (let i = 0; i < 60; i++) this.un('crimson_spore', add(s, this.jit(14))); this.un('flash', off(s, 0, 1, 0));
      for (const e of W.foule) { const d = norm([e.p[0], 0, e.p[2]]); e.v = [d[0] * 0.75, 0.75, d[2] * 0.75]; }
    }
    if (a > E.IMPACT && a < E.IMPACT + 9) this.crete(o, 22 * sortir((a - E.IMPACT) / 10), 34, [0xff3050, 0xd00820, 0xffb0b8], 0.42, 18, 0.1);
    if (a > E.IMPACT + 4 && a < E.IMPACT + 55) for (let i = 0; i < 4; i++) this.glow(auSol(o, 17 * Math.sqrt(rnd()), rnd() * TAU, 9 + rnd() * 4), rnd() < 0.3 ? 0xff5068 : 0xa00414, 0.16, 0.9, 26, 0, -0.3, 0);
    return a < E.FIN;
  }
  // Sphère sombre au bord incandescent, parcourue de veines ; seules les faces visibles sont tracées.
  boule(P, o, r, t, a) {
    const m = 14, k = 24, oeil = P.vers(o), pt = (i, j) => { const u = Math.PI * i / m, q = TAU * j / k + t * 0.012; return [Math.sin(u) * Math.cos(q), Math.cos(u), Math.sin(u) * Math.sin(q)]; };
    for (let i = 0; i < m; i++) for (let j = 0; j < k; j++) {
      const A = pt(i, j), B = pt(i, j + 1), C = pt(i + 1, j), D = pt(i + 1, j + 1), n = norm(add(add(A, B), add(C, D))), f = dot3(n, oeil); if (f < -0.12) continue;
      const bord = Math.pow(1 - Math.max(0, f), 2.6), rgb = melRgb(0x0c0104, 0xe01024, Math.min(1, bord * 1.1 + 0.05 * hasard(i, j)));
      const [p, q, s, u] = [A, B, C, D].map(x => add(o, mul(x, r))); P.tri(p, q, u, rgb, a, a, a); P.tri(p, u, s, rgb, a, a, a);
    }
    for (let i = 0; i < 9; i++) {
      const v = k => { const u = 0.35 + 2.4 * k / 22, q = TAU * i / 9 + t * 0.012 + 0.5 * Math.sin(u * 5 + i * 2.3) + 0.22 * Math.sin(u * 13 + i); return [Math.sin(u) * Math.cos(q), Math.cos(u), Math.sin(u) * Math.sin(q)]; };
      for (let k = 0; k < 22; k++) { const p = v(k), q = v(k + 1), f = Math.min(1, dot3(p, oeil) * 2.5), e = f * (0.35 + 0.65 * Math.max(0, Math.sin(t * 0.18 - k * 0.45 + i))); if (f <= 0) continue; const z = [add(o, mul(p, r * 1.01)), add(o, mul(q, r * 1.01))]; P.ligne(z, 0.05 * r, 0xd00820, 0.7 * e * a); P.ligne(z, 0.013 * r, 0xffa0a0, 0.9 * e * a); }
    }
  }
  // Lance de sang : fer à deux facettes, hampe fine, arête claire. p : pointe ; d : vers la hampe.
  lance(P, p, d, l, w, a) {
    const s = mul(norm(cross(d, P.vers(p))), w), m = add(p, mul(d, l * 0.3)), b = add(p, mul(d, l));
    P.tri(p, add(m, s), b, 0x5c0010, a, a, a * 0.7); P.tri(p, sub(m, s), b, 0xc01028, a, a, a * 0.7); P.ligne([p, b], w * 0.3, 0xff90a0, a, null, 0.3 * a, 0.01);
  }
  eclipse_de_sang_rubans(P, t) {
    const E = ECLIPSE, o = this.sol(), c1 = 0xd00820, c2 = 0xff90a0, f = enveloppe(t, 6, E.IMPACT + 12, E.IMPACT + 40), charge = Math.min(1, Math.max(0, (t - E.CHUTE) / 20)), rot = t * 0.004 + charge * charge * 0.9;
    const sur = (r, q, y = 0.06) => auSol(o, r, q, y), cercle = (r, de, part, w, rgb, a) => { const n = Math.max(2, Math.ceil(72 * part)); P.ligne(Array.from({ length: n + 1 }, (_, i) => sur(r, de + TAU * part * i / n)), w, rgb, a, SOL); };
    // Sceau au sol
    if (f > 0) {
      const g = sortir(t / 34), b = f * (0.75 + 0.25 * Math.sin(t * 0.3) + 0.6 * charge);
      for (const [r, s, w] of [[16, 1, 0.22], [15.3, -1, 0.07], [12.6, 1, 0.09], [6.2, -1, 0.12], [3, 1, 0.07]]) { cercle(r, s * rot, g, w, c1, b); cercle(r, s * rot, g, w * 0.3, c2, b); }
      const pts = Array.from({ length: 6 }, (_, i) => rot + i * 2 * TAU / 5), k = Math.min(1, Math.max(0, (t - 8) / 26)) * 5;
      for (let i = 0; i < 5 && i < k; i++) { const A = sur(12.6, pts[i]), B = sur(12.6, pts[i + 1]), z = Array.from({ length: 9 }, (_, j) => mix(A, B, Math.min(1, k - i) * j / 8)); P.ligne(z, 0.16, c1, b, SOL); P.ligne(z, 0.05, c2, b, SOL); }
      for (let i = 0; i < 5; i++) { const s = sur(12.6, rot + i * TAU / 5), v = Math.min(1, Math.max(0, (t - 14 - i * 3) / 8)); if (!v) continue; P.arc(s, 1.5 * v, 0.1, c1, b); P.arc(s, 1.5 * v, 0.03, c2, b); P.disque(off(s, 0, 0.3, 0), 0.9 * v, 0xff1838, 0.7 * b); }
      // Runes entre les deux grands cercles
      for (let i = 0; i < 26; i++) {
        const v = Math.min(1, Math.max(0, (t - 12 - i * 0.8) / 5)); if (!v) continue;
        const q = -rot * 0.7 + TAU * i / 26, p = (x, y) => sur(13.95 + y * 0.85, q + x * 0.055);
        for (let n = 0; n < 3; n++) { const h = m => hasard(i, n, m) * 2 - 1; P.ligne([p(h(1), h(2)), p(h(3), h(4)), p(h(5), h(6))], 0.05, i % 2 ? c1 : 0xff5068, 0.9 * b * v, SOL); }
      }
      P.mur(o, 16 * g, 2.6 + 3.5 * charge, 0xa00414, 0.38 * b);
    }
    const lune = this.lune(t);
    if (t > 18 && t < E.IMPACT) {
      const a = Math.min(1, (t - 18) / 8), { o: c, r } = lune, [x, y] = P.axes(c);
      // Flots de sang qui montent en spirale
      const s0 = Math.min(1, Math.max(0, (t - 16) / 22)), bas = Math.max(0, (t - E.CHUTE) / 14);
      for (let i = 0; i < 5; i++) { if (bas >= s0) break; const z = Array.from({ length: 26 }, (_, k) => { const s = bas + (s0 - bas) * k / 25, r2 = 12.6 * Math.pow(1 - s, 1.7) + r * 0.6 * s, q = rot + i * TAU / 5 + s * 3.4 + 0.12 * Math.sin(t * 0.3 + s * 9); return auSol(o, r2, q, 0.3 + (c[1] - o[1] - r * 0.4) * Math.pow(s, 1.35)); }); P.ligne(z, 0.5, 0x90000c, 0.7, null, 0.6, 0.3); P.ligne(z, 0.2, c1, 0.9, null, 0.8, 0.12); P.ligne(z, 0.05, 0xffb0b8, 0.9, null, 0.6, 0.03); }
      // Couronne solaire : halo puis rayons inégaux, autour du disque noir
      P.disque(c, r * 2.5, 0x90000c, 0.55 * a); this.boule(P, c, r, t, a);
      P.arc(c, r * 1.03, 0.4 + 0.5 * charge, 0xff2038, a, 0, TAU, x, y); P.arc(c, r * 1.01, 0.12, 0xffd0d4, a, 0, TAU, x, y);
      for (let i = 0; i < 30; i++) { const q = TAU * i / 30 + t * 0.006, l = r * (0.25 + 0.75 * hasard(i, 3) * (0.75 + 0.25 * Math.sin(t * 0.13 + i * 2.1))) * (1 + charge), d = add(mul(x, Math.cos(q)), mul(y, Math.sin(q))); P.ligne([add(c, mul(d, r)), add(c, mul(d, r + l))], 0.34, 0xff2038, 0.55 * a, null, 0, 0.02); }
      for (let i = 0; i < 2; i++) { const n = norm([Math.sin(t * 0.02 + i * 2), 2.4, Math.cos(t * 0.02 + i * 2)]), u = norm(cross(n, [1, 0, 0])); P.arc(c, r * (1.45 + 0.28 * i), 0.07, c1, 0.8 * a, 0, TAU, u, cross(n, u)); }
      // Lances en attente
      const av = E.VAGUES.filter(v => t >= v - E.VOL).length; if (av < 6) for (let i = 0; i < 24; i++) { const v = enveloppe(t - 34 - i * 0.5, 5, 900, 901); if (!v || i % 6 < av) continue; const p = this.couronne(i, t); this.lance(P, off(p, 0, -1.3, 0), SOL, 2.8 * v, 0.2, 0.95 * v); }
    }
    // Lances lancées, puis plantées
    for (const l of this.lances || []) {
      const u = t - l.n, but = l.p && u >= 0 ? l.p : l.e ? l.e.p : l.p, d = norm(sub(l.de, but)); if (u > 24) continue;
      if (u < 0) { const s = Math.pow(1 + u / E.VOL, 1.6), p = mix(l.de, but, s); this.lance(P, p, d, 3.4, 0.24, 1); const v = add(p, mul(d, s)); P.ligne([p, v], 0.02, 0xff2038, 0.8, null, 0.7, 0.28); P.ligne([v, add(p, mul(d, 6 * s))], 0.28, 0xff2038, 0.7, null, 0, 0.05); }
      else {
        const g = u < 14 ? 1 : 1 - (u - 14) / 10; this.lance(P, off(but, 0, -0.3, 0), norm([d[0] + l.inc[0], d[1], d[2] + l.inc[1]]), 3.4, 0.24, g);
        if (u < 9) { P.arc(off(but, 0, 0.08, 0), 0.3 + 2 * sortir(u / 8), 0.16, 0xff3050, 0.9 * (1 - u / 9)); P.disque(off(but, 0, 0.4, 0), 1.3, 0xff2038, 0.8 * (1 - u / 9)); }
        // Le sang volé rejoint le lanceur
        if (l.soin && u < 14) { const h = off(but, 0, 1, 0), c = off(this.corps(), 0, 1.2, 0), s1 = Math.min(1, u / 7), s0 = Math.max(0, (u - 5) / 8), z = Array.from({ length: 14 }, (_, k) => { const s = s0 + (s1 - s0) * k / 13; return off(mix(h, c, s), Math.sin(s * 7 + l.n) * 0.3 * (1 - s), Math.sin(Math.PI * s) * 1.8, 0); }); P.ligne(z, 0.16, c1, 0.8, null, 0.9, 0.06); P.ligne(z, 0.045, c2, 0.9, null, 1, 0.02); }
      }
    }
    const l = t - E.IMPACT; if (l < 0) return;
    // Pilier jusqu'au ciel
    const pi = enveloppe(l, 1.5, 12, 44); if (pi > 0) for (const [w, rgb, a] of [[5.5, 0xa00414, 0.55], [2.6, 0xff2038, 0.8], [0.9, 0xffe0e4, 1]]) P.ligne([o, off(o, 0, 26, 0), off(o, 0, 75, 0)], w * (0.35 + 0.65 * pi) * (1 + 0.06 * Math.sin(t * 2)), rgb, a * pi, null, 0);
    for (let i = 0; i < 4; i++) { const u = l - i * 5; if (u > 0 && u < 26) { const g = 1 - u / 26; P.arc(off(o, 0, 5 + i * 9 + u * 0.5, 0), (1.5 + (7 - i) * sortir(u / 16)), 0.3 * g + 0.05, i % 2 ? c2 : 0xff2038, 0.9 * g); } }
    if (l < 7) P.disque(off(o, 0, 2, 0), 9 + l * 1.6, 0xffe0e4, 1 - l / 7);
    // Ondes au sol, dôme, fissures
    for (let i = 0; i < 4; i++) { const u = l - i * 3.5; if (u > 0 && u < 20) { const r = 1 + (22 - i * 3) * sortir(u / 16), g = 1 - u / 20; P.arc(o, r, 0.9 * g + 0.1, c1, 0.9 * g); P.arc(o, r, 0.2, 0xffd0d4, g); P.mur(o, r, (i ? 2 : 5) * g + 0.5, 0xc00418, 0.75 * g); } }
    if (l < 18) { const g = 1 - l / 18, r = 17 * sortir(l / 12); for (let i = 0; i < 9; i++) { const q = Math.PI * i / 9 + t * 0.02; P.arc(o, r, 0.16, i % 2 ? c1 : 0xff5068, 0.75 * g, 0, Math.PI, [Math.cos(q), 0, Math.sin(q)], SOL); } for (const h of [0.35, 0.65, 0.88]) P.arc(off(o, 0, r * h, 0), r * Math.sqrt(1 - h * h), 0.12, c1, 0.7 * g); }
    const fi = enveloppe(l, 3, 40, 78); if (fi > 0) for (let i = 0; i < 14; i++) { const lg = (9 + 9 * hasard(i, 7)) * sortir(l / 9), z = Array.from({ length: 10 }, (_, k) => sur(0.8 + lg * k / 9, TAU * i / 14 + (hasard(i, k) - 0.5) * 0.22 * Math.min(1, k / 2), 0.07)); P.ligne(z, 0.34, 0xa00414, 0.8 * fi, SOL, 0.3 * fi, 0.05); P.ligne(z, 0.09, 0xff7080, fi * (0.7 + 0.3 * Math.sin(t * 0.5 + i)), SOL, 0.3 * fi, 0.02); }
    // Couronne d'épines qui jaillit du sol, du centre vers le bord
    [[4.5, 9, 3.4], [8.5, 15, 4.4], [13, 22, 5.6]].forEach(([r, n, h], e) => { for (let i = 0; i < n; i++) {
      const u = l - 1 - e * 2.5 - 2 * hasard(i, e), g = u < 0 ? 0 : 1 - Math.max(0, Math.min(1, (u - 40 + 6 * hasard(e, i)) / 16)); if (g <= 0) continue;
      const q = TAU * (i + 0.5 * hasard(i, e, 2)) / n, b = sur(r + 0.8 * hasard(i, e, 4), q, -0.1), d = norm(auSol(SOL, 0.3 + 0.45 * hasard(i, e, 5), q)), k = h * (0.65 + 0.6 * hasard(i, e, 6)) * sortir(u / 5), s = mul(norm(cross(d, P.vers(b))), 0.36), m = add(b, mul(d, k * 0.15)), p = add(b, mul(d, k));
      P.tri(b, add(m, s), p, 0x4c000c, g, g, g); P.tri(b, sub(m, s), p, 0xb00c22, g, g, g); P.ligne([b, p], 0.06, 0xff8090, 0.9 * g, null, g, 0.01);
    } });
  }

  // --- Auras : la suite de l'animation tant que la protection dure (Aura.java). Raccourcie ici.
  aura(P, t, f) { const l = t - AURA.debut; if (l > 0) f(l, Math.min(1, l / 14) * Math.min(1, Math.max(0, (AURA.fin - t) / 14))); }

  rubans(P, pt) { this.pt = pt; this[this.id.replace(/_dragon_(blanc|noir)$/, '') + '_rubans'](P, Math.max(0, this.age + pt), this.id.endsWith('blanc')); }
}
// Actes de la Lune de sang, en ticks ; les mêmes que spell/Eclipse.java.
const ECLIPSE = { HAUT: 14, VAGUES: [62, 74, 86, 98, 110, 122], VOL: 7, CHUTE: 138, IMPACT: 160, FIN: 245 };
const ameliore = () => W.mode === 'mieux';
