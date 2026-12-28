package fr.citizen.mancie.sorts.luminomancie.cathedrale_celeste;

import static fr.citizen.mancie.client.fx.Pinceau.SOL;
import static fr.citizen.mancie.client.fx.Pinceau.TAU;

import fr.citizen.mancie.client.fx.Animation;
import fr.citizen.mancie.client.fx.Pinceau;
import fr.citizen.mancie.client.fx.Scene;
import fr.citizen.mancie.network.SpellVisualPayload;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** Cathédrale Céleste : piliers, voûtes, vitraux et rosaces se bâtissent, tiennent, puis s'effacent en montant. */
@Animation({"cathedrale_celeste", "suite_cathedrale_celeste"})
public final class CathedraleCelesteFx extends Scene {
   private static final double L = Sanctuaire.NEF_LARGEUR;
   private static final double H = 13.0;
   private static final int FIN = Sanctuaire.FIN;
   private static final int EFFACEMENT = 36;
   private static final int PIERRE = 0xF4E4BC;
   private static final int OR = 0xFFC040;
   private static final int CLAIR = 0xFFE8B0;
   private static final int[] VERRE = {0x3868E8, 0xE83850, 0xFFB020, 0x28B070, 0x9048D8};
   private final List<Heurt> heurts = new ArrayList<>();
   /** Sol au pied des douze piliers et de leurs contreforts, puis des quatre tours. */
   private double[][] pied;
   private double[][] tour;
   private int fin = FIN;

   private record Heurt(Vec3 p, Vec3 n, int ne) {
   }

   public CathedraleCelesteFx(SpellVisualPayload p) {
      super(p);
   }

   @Override
   public boolean recevoir(SpellVisualPayload p) {
      if (this.concerne(p, "heurt_")) {
         this.heurts.add(new Heurt(new Vec3(p.ex(), p.ey(), p.ez()), new Vec3(p.dx(), 0.0, p.dz()).normalize(), this.age));
         return true;
      } else if (this.concerne(p, "fin_")) {
         this.fin = Math.min(this.fin, this.age);
         return true;
      }

      return false;
   }

   private double bas(double x, double z) {
      Vec3 v = this.pose(x, 0.0, z);
      return Math.min(0.0, v.y - this.loc(0.0, 0.0, 0.0).y);
   }

   @Override
   public boolean tick() {
      int a = this.age;
      this.preparer();
      if (this.pied == null) {
         this.pied = new double[6][4];
         for (int i = 0; i < 6; i++) {
            double z = -12.5 + i * 5;
            this.pied[i] = new double[]{this.bas(L, z), this.bas(-L, z), this.bas(L + 4.2, z), this.bas(-L - 4.2, z)};
         }

         this.tour = new double[][]{{this.bas(L + 1.0, -13.2), this.bas(-L - 1.0, -13.2)}, {this.bas(L + 1.0, 13.2), this.bas(-L - 1.0, 13.2)}};
      }

      if (a > 4 && a < 62) {
         for (int i = 0; i < 6; i++) {
            for (int s = -1; s <= 1; s += 2) {
               if (a > 4 + i * 5 && this.alea() < 0.5) {
                  Vec3 v = this.loc(s * L + this.gauss() * 0.4, Math.min(11.0, (a - 4 - i * 5) * 0.4), -12.5 + i * 5 + this.gauss() * 0.4);
                  this.glow(v, 0xFFE090, 0.18, 0.9, 12, new Vec3(0.0, -0.05, 0.0));
               }
            }
         }
      }

      if (a > Sanctuaire.FERMETURE && a < this.fin) {
         if (a % 4 == 0) {
            for (Player o : this.level.players()) {
               Vec3 v = o.position().subtract(this.origin);
               if (Math.abs(v.dot(this.gauche)) < L && Math.abs(v.dot(this.devant)) < Sanctuaire.NEF_LONGUEUR && Math.abs(v.y) < 12.0) {
                  this.un(this.alea() < 0.3 ? ParticleTypes.HEART : ParticleTypes.END_ROD, o.position().add(0.0, 1.4, 0.0).add(this.jit(0.9)), new Vec3(0.0, 0.05, 0.0));
               }
            }
         }

         if (a % 2 == 0) {
            this.glow(this.loc(this.gauss() * 2.6, 3.0 + this.alea() * 9.0, this.gauss() * 6.0), 0xFFF0C0, 0.1, 0.9, 40, new Vec3(0.004, -0.025, 0.0));
         }
      }

      if (a >= this.fin) {
         for (int i = 0; i < 6; i++) {
            Vec3 v = this.loc(this.alea() < 0.5 ? L : -L, this.alea() * 12.0, -13.0 + this.alea() * 26.0);
            this.glow(v, VERRE[this.rnd.nextInt(5)], 0.2, 0.9, 30, new Vec3(0.0, 0.09, 0.0));
         }
      }

      this.heurts.removeIf(h -> a - h.ne > 14);
      return a < this.fin + EFFACEMENT;
   }

   @Override
   public void dessiner(Pinceau p, double t) {
      double f = 1.0 - borne((t - this.fin) / EFFACEMENT);
      List<Part> parts = new ArrayList<>();
      for (int i = 0; i < 6; i++) {
         this.travee(p, parts, i, t, f);
      }

      this.facade(p, parts, 0, t - 34.0, f);
      this.facade(p, parts, 1, t - 62.0, f);
      double r = enveloppe(t - 70.0, 20.0, this.fin - 80.0, this.fin - 70.0 + EFFACEMENT);
      for (int i = 0; i < 5 && r > 0.0; i++) {
         p.trait(this.loc(-L, 8.5, -10.0 + i * 5), this.loc(3.5, 0.0, -9.2 + i * 5), 0.5, VERRE[i], 0.16 * r, 0.03 * r, 1.7);
      }

      tracer(parts);
      for (Heurt h : this.heurts) {
         double u = t - h.ne;
         for (int i = 0; i < 3; i++) {
            p.arc(h.p, 0.3 + Math.max(0.0, u - i * 2) * 0.22, 0.09, 0xFFFFFF, Math.max(0.0, 1.0 - u / 14.0), 0.0, TAU, h.n.cross(SOL), SOL);
         }
      }
   }

   private void travee(Pinceau p, List<Part> parts, int i, double t, double f) {
      double z = -12.5 + i * 5;
      double g = sortir((t - 4.0 - i * 5) / 30.0);
      double a = 0.92 * f;
      if (g <= 0.0) {
         return;
      }

      double arc = borne((t - 26.0 - i * 5) / 14.0);
      for (int s = -1; s <= 1; s += 2) {
         int cote = s;
         parts.add(new Part(p.loin(this.loc(s * L, 4.0, z)), () -> this.pilier(p, i, cote, z, g, arc, a)));
      }

      double v = borne((t - 30.0 - i * 5) / 18.0);
      parts.add(new Part(p.loin(this.loc(0.0, 11.0, z)), () -> {
         ogive(p, this.loc(-L, 7.5, z), this.loc(L, 7.5, z), H - 7.5, v, 0.2, PIERRE, a);
         if (i < 5) {
            double w = borne(v * 1.1 - 0.1);
            ogive(p, this.loc(-L, 7.5, z), this.loc(L, 7.5, z + 5.0), H - 7.6, w, 0.11, OR, a);
            ogive(p, this.loc(L, 7.5, z), this.loc(-L, 7.5, z + 5.0), H - 7.6, w, 0.11, OR, a);
         }
      }));
      double e = borne((t - 46.0 - i * 4) / 14.0);
      if (i < 5 && e > 0.0) {
         for (int s = -1; s <= 1; s += 2) {
            int cote = s;
            parts.add(new Part(p.loin(this.loc(s * L, 4.0, z + 2.5)), () -> this.vitrail(p, i, cote, z, e, t, f)));
         }
      }
   }

   private void pilier(Pinceau p, int i, int s, double z, double g, double arc, double a) {
      int k = s > 0 ? 0 : 1;
      double sol = this.pied[i][k];
      double h = 7.5 * g;
      p.os(this.loc(s * L, sol, z), this.loc(s * L, h, z), 0.34, 0.3, PIERRE, a);
      for (double[] q : new double[][]{{0.38, 0.0}, {-0.38, 0.0}, {0.0, 0.38}, {0.0, -0.38}}) {
         p.trait(this.loc(s * L + q[0], sol, z + q[1]), this.loc(s * L + q[0], h, z + q[1]), 0.08, CLAIR, 0.4 * a, 0.4 * a, 0.08);
      }

      p.os(this.loc(s * L, sol, z), this.loc(s * L, sol + 0.6, z), 0.62, 0.5, 0xD8B870, a);
      if (g > 0.95) {
         p.os(this.loc(s * L, 7.2, z), this.loc(s * L, 7.8, z), 0.35, 0.6, OR, a);
      }

      // Arc-boutant, contrefort et sa flèche.
      if (arc > 0.0) {
         Vec3 avant = null;
         for (int n = 0; n <= 8; n++) {
            double e = arc * n / 8.0;
            Vec3 q = this.loc(s * (L + 4.2 * e), 8.6 - 4.6 * e * e, z);
            if (avant != null) {
               p.os(avant, q, 0.16, 0.18, PIERRE, a);
            }

            avant = q;
         }

         p.os(this.loc(s * (L + 4.2), this.pied[i][k + 2], z), this.loc(s * (L + 4.2), 4.6 * arc, z), 0.36, 0.26, PIERRE, a);
         pic(p, this.loc(s * (L + 4.2), 4.4 * arc, z), SOL, 2.4 * arc, 0.34, 0xD8B870, 0xFFF4D8, 0xFFFFFF, a, 0.05);
      }
   }

   private static double demi(double y) {
      return y < 4.6 ? 1.75 : 1.75 * Math.sqrt(Math.max(0.0, 1.0 - Math.pow((y - 4.6) / 2.6, 2.0)));
   }

   private static void verre(Pinceau p, Vec3 a, Vec3 b, Vec3 c, int i, double f) {
      p.tri(a, b, c, VERRE[i % 5], f, f, f);
   }

   /** Losanges colorés dans une ogive ; ils s'illuminent là où un ennemi vient de buter. */
   private void vitrail(Pinceau p, int i, int s, double z, double e, double t, double f) {
      double choc = 0.0;
      Vec3 milieu = this.loc(s * L, 2.0, z + 2.5);
      for (Heurt h : this.heurts) {
         if (h.p.subtract(milieu).horizontalDistance() < 2.8) {
            choc = Math.max(choc, 1.0 - (t - h.ne) / 14.0);
         }
      }

      double al = (0.42 + 0.1 * Math.sin(t * 0.08 + i) + 0.45 * Math.min(1.0, choc)) * f;
      double c = z + 2.5;
      double pas = 6.2 / 9.0;
      for (int k = 0; k < 9.0 * e; k++) {
         double y0 = 1.0 + k * pas;
         double y1 = y0 + pas;
         double a0 = demi(y0);
         double a1 = demi(y1);
         Vec3 b0 = this.loc(s * L, y0, c - a0);
         Vec3 b1 = this.loc(s * L, y0, c + a0);
         Vec3 h0 = this.loc(s * L, y1, c - a1);
         Vec3 h1 = this.loc(s * L, y1, c + a1);
         Vec3 m = this.loc(s * L, (y0 + y1) / 2.0, c);
         verre(p, b0, b1, m, k * 2 + i, al);
         verre(p, h0, h1, m, k * 2 + i + 1, al);
         verre(p, b0, h0, m, k + i + 3, al);
         verre(p, b1, h1, m, k + i + 4, al);
         p.ligne(new Vec3[]{b0, m, h1}, 0.035, CLAIR, 0.8 * f, null);
         p.ligne(new Vec3[]{b1, m, h0}, 0.035, CLAIR, 0.8 * f, null);
      }

      if (e >= 1.0) {
         ogive(p, this.loc(s * L, 1.0, z + 0.6), this.loc(s * L, 1.0, z + 4.4), 6.4, 1.0, 0.07, OR, 0.9 * f);
      }

      // Lumière colorée jetée au sol de la nef.
      double b = 0.3 * e * f;
      for (int k = 0; k < 5; k++) {
         double x = s * (0.8 + k * 0.95);
         double zz = c + 0.3 * Math.sin(k + t * 0.01);
         Vec3 q0 = this.pose(x - 0.42, 0.04, zz - 1.4);
         Vec3 q2 = this.pose(x + 0.42, 0.04, zz + 1.4);
         verre(p, q0, this.pose(x + 0.42, 0.04, zz - 1.4), q2, k + i, b);
         verre(p, q0, q2, this.pose(x - 0.42, 0.04, zz + 1.4), k + i, b);
      }
   }

   private void facade(Pinceau p, List<Part> parts, int n, double l, double f) {
      double z = n == 0 ? -13.2 : 13.2;
      double g = borne(l / 26.0);
      if (g > 0.0) {
         parts.add(new Part(p.loin(this.loc(0.0, 8.0, z)), () -> {
            this.rosace(p, z, 3.3 * sortir(g), f);
            ogive(p, this.loc(-L, 0.0, z), this.loc(L, 0.0, z), 14.5, g, 0.26, PIERRE, f);
            if (n == 1) {
               ogive(p, this.loc(-1.8, 0.0, z), this.loc(1.8, 0.0, z), 4.2, g, 0.2, OR, f);
            }

            for (int s = -1; s <= 1; s += 2) {
               double x = s * (L + 1.0);
               p.os(this.loc(x, this.tour[n][s > 0 ? 0 : 1], z), this.loc(x, 12.0 * g, z), 0.95, 0.75, PIERRE, f);
               if (g > 0.5) {
                  double h = (g - 0.5) * 2.0;
                  pic(p, this.loc(x, 12.0 * g - 0.2, z), SOL, 7.0 * h, 1.05, 0xD8B870, 0xFFF4D8, 0xFFFFFF, f, 0.02);
                  p.disque(this.loc(x, 12.0 * g + 7.0 * h, z), 1.1, 0xFFF0C0, 0.9 * f);
               }
            }
         }));
      }
   }

   private Vec3 rayon(double z, double e, double w) {
      return this.loc(Math.cos(w) * e, 8.4 + Math.sin(w) * e, z);
   }

   private void rosace(Pinceau p, double z, double r, double f) {
      Vec3 c = this.loc(0.0, 8.4, z);
      double x = Math.PI / 12.0;
      double al = 0.55 * f;
      for (int i = 0; i < 12; i++) {
         double w = TAU * i / 12.0 + x;
         verre(p, this.rayon(z, r * 0.3, w), this.rayon(z, r * 0.68, w - x * 0.8), this.rayon(z, r * 0.68, w + x * 0.8), i, al);
         verre(p, this.rayon(z, r * 0.68, w - x * 0.8), this.rayon(z, r * 0.95, w), this.rayon(z, r * 0.68, w + x * 0.8), i + 1, al);
         verre(p, this.rayon(z, r * 0.95, w), this.rayon(z, r * 0.97, w + 2.0 * x), this.rayon(z, r * 0.68, w + x), i + 3, al);
         p.trait(this.rayon(z, r * 0.28, w + x), this.rayon(z, r, w + x), 0.07, CLAIR, f, f, 0.07);
         p.arc(this.rayon(z, r * 0.72, w), r * 0.2, 0.05, OR, f, 0.0, TAU, this.gauche, SOL);
      }

      p.arc(c, r, 0.26, PIERRE, f, 0.0, TAU, this.gauche, SOL);
      p.arc(c, r * 0.28, 0.12, PIERRE, f, 0.0, TAU, this.gauche, SOL);
      p.disque(c, r * 0.5, 0xFFF4D0, 0.5 * f);
   }

   /** Arc brisé entre deux pieds ; g : part construite depuis le bas, h : hauteur de la clé. */
   private static void ogive(Pinceau p, Vec3 a, Vec3 b, double h, double g, double w, int rgb, double f) {
      if (g > 0.0 && f > 0.0) {
         Vec3 cle = a.lerp(b, 0.5).add(0.0, h, 0.0);
         int n = Math.max(2, (int)Math.ceil(12.0 * g));
         for (Vec3 q : new Vec3[]{a, b}) {
            Vec3[] z = new Vec3[n + 1];
            for (int i = 0; i <= n; i++) {
               double u = g * i / n * Math.PI / 2.0;
               double k = 1.0 - Math.cos(u);
               z[i] = new Vec3(q.x + (cle.x - q.x) * k, q.y + h * Math.pow(Math.sin(u), 0.92), q.z + (cle.z - q.z) * k);
               if (i > 0) {
                  p.os(z[i - 1], z[i], w, w, rgb, f);
               }
            }

            p.ligne(z, w * 0.4, 0xFFF0C8, 0.35 * f, null);
         }
      }
   }
}
