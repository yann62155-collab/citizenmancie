package fr.citizen.mancie.client;

import static fr.citizen.mancie.client.WingBrush.between;
import static fr.citizen.mancie.client.WingBrush.unit;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

/**
 * Peau des dragons : ailes de glace à facettes pour le blanc, ailes déchirées aux veines de lave pour le noir, et leur queue.
 * Même dessin que voileDragon(), ornements() et dessinerQueue() dans outils/apercu-particules/ameliore.js.
 */
final class DragonSkin {
   private static final Vector3f LIGHT = new Vector3f(0.35F, 0.85F, 0.4F).normalize();
   private static final Vector3f UP = new Vector3f(0.0F, 1.0F, 0.0F);
   private static final Vector3f NORTH = new Vector3f(0.0F, 0.0F, 1.0F);
   private static final int FINE = 3;
   private static final int SIDES = 7;
   /** Au-delà, les petits détails ne se voient plus : on les saute. */
   private static final float DETAIL_DISTANCE = 40.0F;
   private static final float TAIL_RADIUS = 0.135F;

   private DragonSkin() {
   }

   // ------------------------------------------------------------ ailes

   static void wing(WingBrush b, WingPose w, WingStyle st, float f, float t, float k) {
      boolean near = w.arm[2].length() < DETAIL_DISTANCE;
      for (int n = 0; n < w.skins.length; n++) {
         skin(b, w.skins[n], n, st, f, t, k, near);
      }

      if (near) {
         ornaments(b, w, st, f, t, k);
      }
   }

   private static void skin(WingBrush b, Vector3f[][] rough, int n, WingStyle st, float f, float t, float k, boolean near) {
      boolean ice = st == WingStyle.WHITE_DRAGON;
      Vector3f[][] g = near ? refine(rough) : rough;
      int rows = g.length - 1;
      int cols = g[0].length - 1;
      if (!ice && near) {
         // Bord en lambeaux.
         for (int j = 1; j < cols; j++) {
            double h = noise(j, n, 0);
            float r = (float)(0.1 + 0.42 * h * h + (j % 3 == 1 ? 0.16 : 0.0));
            g[rows][j].lerp(g[rows - 3][j], r * 1.5F);
            g[rows - 1][j].lerp(g[rows - 3][j], r * 0.7F);
         }
      }

      if (!b.glow) {
         for (int i = 0; i < rows; i++) {
            float r = (i + 0.5F) / rows;
            for (int j = 0; j < cols; j++) {
               // Petits trous dans la voile noire.
               if (ice || !near || i <= 3 || i >= rows - 1 || noise(i, j, n + 5) <= 0.93) {
                  Vector3f p = g[i][j];
                  Vector3f q = g[i][j + 1];
                  Vector3f s = g[i + 1][j];
                  Vector3f u = g[i + 1][j + 1];
                  if ((i + j) % 2 != 0) {
                     facet(b, p, q, u, st, r, noise(i, j, n * 7), f, t);
                     facet(b, p, u, s, st, r, noise(i, j, n * 7 + 1), f, t);
                  } else {
                     facet(b, p, q, s, st, r, noise(i, j, n * 7), f, t);
                     facet(b, q, u, s, st, r, noise(i, j, n * 7 + 1), f, t);
                  }
               }
            }
         }

         for (int j = 0; j < cols; j++) {
            b.bone(g[rows][j], g[rows][j + 1], 0.012F * k, 0.012F * k, st.edge, 0.8F * f);
         }
      }

      if (near) {
         if (ice) {
            icicles(b, g, n, f, t, k);
         } else if (b.glow) {
            veins(b, g, n, f, t, k);
         }
      }
   }

   private static void facet(WingBrush b, Vector3f p, Vector3f q, Vector3f s, WingStyle st, float r, double h, float f, float t) {
      Vector3f normal = unit(new Vector3f(q).sub(p).cross(new Vector3f(s).sub(p)));
      float light = Math.abs(normal.dot(LIGHT));
      if (st == WingStyle.WHITE_DRAGON) {
         double glint = Math.pow(Math.max(0.0, Math.sin(t * 0.11 + h * 40.0)), 24.0);
         float a = (float)(f * (0.86 - 0.3 * r + 0.1 * h * r));
         b.tri(p, q, s, blend(st.skin, st.skinEdge, Math.min(1.0, r * r * 0.85 + h * 0.16 + glint), 0.7 + 0.5 * light), a);
      } else {
         b.tri(p, q, s, blend(st.skin, st.skinEdge, r, 0.7 + 0.9 * light + 0.3 * h), 0.97F * f);
      }
   }

   /** Glaçons au bord de la voile, qui scintillent chacun à leur tour. */
   private static void icicles(WingBrush b, Vector3f[][] g, int n, float f, float t, float k) {
      int rows = g.length - 1;
      for (int j = 1; j < g[0].length - 1; j += 2) {
         Vector3f p = g[rows][j];
         b.crystal(p, between(g[rows - 2][j], p), (float)(0.1 + 0.16 * noise(j, n, 3)) * k, 0.035F * k, 0.9F * f);
         float s = (float)Math.pow(Math.max(0.0, Math.sin(t * 0.17 + noise(j, n, 9) * 60.0)), 16.0);
         if (s > 0.05F) {
            b.disc(p, 0.16F * k * s, 0xE8FAFF, 0.9F * s * f);
         }
      }
   }

   /** Veines : la chaleur part de l'épaule et court jusqu'au bord. */
   private static void veins(WingBrush b, Vector3f[][] g, int n, float f, float t, float k) {
      int rows = g.length - 1;
      int cols = g[0].length - 1;
      for (int j = 2; j < cols; j += 3) {
         int shift = noise(j, n, 0) > 0.5 ? 1 : -1;
         Vector3f from = null;
         for (int i = 0; i < rows; i++) {
            int other = Mth.clamp(j + i % 2 * shift, 0, cols);
            Vector3f to = new Vector3f(g[i][j]).lerp(g[i][other], 0.7F);
            if (from != null) {
               double wave = Math.max(0.0, Math.sin(t * 0.22 - (i - 1) * 0.55 - n * 0.6));
               float a = (float)(f * (0.3 + 0.7 * wave * wave) * (1.0 - 0.6 * (i - 1) / rows));
               b.ray(from, to, 0.045F * k, 0.045F * k, 0xFF2008, 0.55F * a, 0.55F * a);
               b.ray(from, to, 0.014F * k, 0.014F * k, 0xFFB060, 0.9F * a, 0.9F * a);
            }

            from = to;
         }
      }
   }

   private static void ornaments(WingBrush b, WingPose w, WingStyle st, float f, float t, float k) {
      boolean ice = st == WingStyle.WHITE_DRAGON;
      Vector3f[] first = w.fingers[0];
      Vector3f[][] edges = {{w.arm[0], w.arm[1]}, {w.arm[1], w.arm[2]}, {first[0], first[1]}, {first[1], first[2]}};
      Vector3f low = w.fingers[3][2];
      // Pointes le long du bord d'attaque, à l'opposé de la voile.
      for (int n = 0; n < edges.length; n++) {
         Vector3f axis = between(edges[n][0], edges[n][1]);
         Vector3f v = new Vector3f(low).sub(edges[n][0]);
         Vector3f d = unit(unit(new Vector3f(axis).mul(v.dot(axis)).sub(v)).fma(0.55F, axis));
         int count = ice ? 4 : 2;
         for (int i = 0; i < count; i++) {
            Vector3f p = new Vector3f(edges[n][0]).lerp(edges[n][1], (i + 0.6F) / count);
            double h = noise(i, n, 0);
            float size = (float)((ice ? 0.2 + 0.26 * h : 0.17 + 0.08 * h) * k * (1.0 - n * 0.14));
            if (ice) {
               b.crystal(p, d, size, 0.05F * k, 0.95F * f);
            } else {
               b.bone(p, new Vector3f(p).fma(size, d), 0.045F * k, 0.003F, 0x3A1014, f);
            }
         }
      }

      if (ice) {
         b.crystal(w.claw[0], between(w.claw[0], w.claw[1]), 0.55F * k, 0.09F * k, f);
         return;
      }

      claw(b, w.claw[0], between(w.claw[0], w.claw[1]), 0.55F * k, 0.075F * k, between(w.arm[2], first[1]), f, k);
      float heat = (float)((0.45 + 0.35 * Math.sin(t * 0.22)) * f);
      for (Vector3f[] d : w.fingers) {
         claw(b, d[3], between(d[2], d[3]), 0.3F * k, 0.035F * k, between(d[3], w.arm[2]), f, k);
         for (int i = 0; i < 3; i++) {
            float w0 = Mth.lerp(i / 3.0F, 0.03F * k, 0.01F);
            float w1 = Mth.lerp((i + 1) / 3.0F, 0.03F * k, 0.01F);
            b.ray(d[i], d[i + 1], w0, w1, 0xFF3010, heat * Mth.lerp(i / 3.0F, 0.55F, 0.2F), heat * Mth.lerp((i + 1) / 3.0F, 0.55F, 0.2F));
         }
      }
   }

   /** Griffe recourbée, au bout incandescent. */
   private static void claw(WingBrush b, Vector3f from, Vector3f dir, float length, float width, Vector3f bend, float f, float k) {
      Vector3f p = from;
      Vector3f d = new Vector3f(dir);
      for (int i = 0; i < 4; i++) {
         Vector3f q = new Vector3f(p).fma(length / 4.0F, d);
         b.bone(p, q, width * (1.0F - i / 4.0F), width * (0.75F - i / 4.0F), i < 2 ? 0x3A1014 : 0xC02418, f);
         p = q;
         unit(d.fma(0.28F, bend));
      }

      b.disc(p, 0.09F * k, 0xFF4020, 0.6F * f);
   }

   // ------------------------------------------------------------ queue

   private record Face(float distance, Vector3f a, Vector3f b, Vector3f c, Vector3f d, int rgb) {
   }

   /** Tube effilé, crête dorsale, et au bout une pointe de glace ou une lame barbelée. */
   static void tail(WingBrush b, Vector3f[] q, WingStyle st, float f, float t, float k) {
      boolean ice = st == WingStyle.WHITE_DRAGON;
      boolean near = q[0].length() < DETAIL_DISTANCE;
      int n = q.length - 1;
      Vector3f[] ups = new Vector3f[n + 1];
      Vector3f[] across = new Vector3f[n + 1];
      for (int i = 0; i <= n; i++) {
         Vector3f d = between(q[Math.max(0, i - 1)], q[Math.min(n, i + 1)]);
         across[i] = unit(new Vector3f(d).cross(Math.abs(d.y) > 0.95F ? NORTH : UP));
         ups[i] = new Vector3f(across[i]).cross(d);
      }

      if (!b.glow) {
         tube(b, q, across, ups, st, f, k);
      }

      if (near) {
         for (int i = 1; i < n; i++) {
            Vector3f along = between(q[i], q[i + 1]);
            Vector3f p = new Vector3f(q[i]).fma(radius(i, n, k) * 0.7F, ups[i]);
            float l = k * (0.3F - 0.2F * i / n);
            if (ice) {
               b.crystal(p, unit(new Vector3f(ups[i]).fma(0.7F, along)), l, 0.045F * k, 0.95F * f);
            } else {
               Vector3f spike = new Vector3f(p).fma(l, ups[i]).fma(l * 0.8F, along);
               b.tri(p, new Vector3f(p).fma(l * 0.7F, along), spike, 0x5A1216, f);
               b.bone(p, spike, 0.012F * k, 0.004F, 0xD0281C, f);
            }
         }
      }

      Vector3f end = q[n];
      Vector3f d = between(q[n - 1], end);
      Vector3f c = unit(new Vector3f(d).cross(ups[n]));
      if (ice) {
         b.crystal(end, d, 0.6F * k, 0.08F * k, f);
         b.crystal(end, unit(new Vector3f(d).fma(0.55F, c)), 0.4F * k, 0.08F * k, f);
         b.crystal(end, unit(new Vector3f(d).fma(-0.55F, c)), 0.4F * k, 0.08F * k, f);
      } else {
         for (int i = 0; i < n; i++) {
            double wave = Math.max(0.0, Math.sin(t * 0.22 - i * 0.4));
            float a = (float)(0.5 * (0.25 + 0.75 * wave * wave) * f);
            float w = 0.05F * k * (1.0F - (float)i / n) + 0.02F;
            b.ray(q[i], q[i + 1], w, w, 0xFF2008, a, a);
         }

         Vector3f point = new Vector3f(end).fma(0.6F * k, d);
         for (int s = -1; s <= 1; s += 2) {
            Vector3f barb = new Vector3f(end).fma(s * 0.24F * k, c).fma(-0.1F * k, d);
            b.tri(end, barb, point, s > 0 ? 0x4A0E12 : 0x2A080B, f);
            b.bone(barb, point, 0.014F * k, 0.005F, 0xFF4A28, f);
         }
      }
   }

   private static float radius(int i, int n, float k) {
      return k * TAIL_RADIUS * (float)Math.pow(1.0 - (double)i / n, 0.8);
   }

   private static void tube(WingBrush b, Vector3f[] q, Vector3f[] across, Vector3f[] ups, WingStyle st, float f, float k) {
      boolean ice = st == WingStyle.WHITE_DRAGON;
      int n = q.length - 1;
      Vector3f[][] ring = new Vector3f[n + 1][SIDES];
      Vector3f[][] normal = new Vector3f[n + 1][SIDES];
      for (int i = 0; i <= n; i++) {
         float r = 0.02F * k + radius(i, n, k);
         for (int j = 0; j < SIDES; j++) {
            double a = Math.PI * 2.0 * j / SIDES;
            normal[i][j] = new Vector3f(across[i]).mul((float)Math.cos(a)).fma((float)Math.sin(a), ups[i]);
            ring[i][j] = new Vector3f(q[i]).fma(r, normal[i][j]);
         }
      }

      List<Face> faces = new ArrayList<>(n * SIDES);
      for (int i = 0; i < n; i++) {
         for (int j = 0; j < SIDES; j++) {
            int next = (j + 1) % SIDES;
            double light = 0.55 + 0.75 * Math.max(0.0F, normal[i][j].dot(LIGHT)) + 0.12 * (i % 2);
            int rgb = ice ? blend(0x1C4FA8, 0xC4EAFF, 0.35 + 0.5 * i / n, light) : blend(st.skin, 0x3C0B10, 0.5, light);
            Vector3f middle = new Vector3f(ring[i][j]).lerp(ring[i + 1][next], 0.5F);
            faces.add(new Face(middle.lengthSquared(), ring[i][j], ring[i][next], ring[i + 1][next], ring[i + 1][j], rgb));
         }
      }

      // Du plus loin au plus près : la profondeur n'est pas écrite pendant ce dessin.
      faces.sort((x, y) -> Float.compare(y.distance, x.distance));
      for (Face face : faces) {
         b.tri(face.a, face.b, face.c, face.rgb, f);
         b.tri(face.a, face.c, face.d, face.rgb, f);
      }
   }

   // ------------------------------------------------------------ calculs

   private static Vector3f[][] refine(Vector3f[][] g) {
      int rows = (g.length - 1) * FINE;
      int cols = (g[0].length - 1) * FINE;
      Vector3f[][] out = new Vector3f[rows + 1][cols + 1];
      for (int i = 0; i <= rows; i++) {
         int a = Math.min(g.length - 2, i / FINE);
         float u = (float)i / FINE - a;
         for (int j = 0; j <= cols; j++) {
            int c = Math.min(g[0].length - 2, j / FINE);
            float v = (float)j / FINE - c;
            out[i][j] = new Vector3f(g[a][c]).lerp(g[a][c + 1], v).lerp(new Vector3f(g[a + 1][c]).lerp(g[a + 1][c + 1], v), u);
         }
      }

      return out;
   }

   /** Hasard toujours identique pour une même place, entre 0 et 1. */
   private static double noise(int a, int b, int c) {
      double s = Math.sin(a * 127.1 + b * 311.7 + c * 74.7) * 43758.5453;
      return s - Math.floor(s);
   }

   private static int blend(int from, int to, double t, double light) {
      int out = 0;
      for (int bits = 16; bits >= 0; bits -= 8) {
         int a = from >> bits & 0xFF;
         int b = to >> bits & 0xFF;
         out |= Math.min(255, (int)((a + (b - a) * t) * light)) << bits;
      }

      return out;
   }
}
