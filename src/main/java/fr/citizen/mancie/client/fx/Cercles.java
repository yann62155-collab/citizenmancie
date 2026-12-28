package fr.citizen.mancie.client.fx;

import static fr.citizen.mancie.client.fx.Fx.sortir;
import static fr.citizen.mancie.client.fx.Pinceau.SOL;
import static fr.citizen.mancie.client.fx.Pinceau.TAU;
import static fr.citizen.mancie.client.fx.Pinceau.auSol;

import net.minecraft.world.phys.Vec3;

/** Cercle au sol propre à chaque mancie. t : âge en ticks ; a : opacité. */
public final class Cercles {
   private static final double[][] ECLAIR = {{0.35, 0.0}, {0.95, 0.12}, {0.88, -0.07}, {1.45, 0.07}, {1.36, -0.05}, {2.0, 0.02}};

   private Cercles() {
   }

   /** Couronne de flammes. */
   public static void feu(Pinceau p, Vec3 o, double t, double a) {
      double e = sortir(t / 5.0);
      double r = 1.2 * e;
      if (a > 0.0) {
         p.arc(o, r, 0.09, 0xFF6A10, a);
         p.arc(o, r, 0.03, 0xFFD890, a);
         p.arc(o, r * 0.62, 0.04, 0xC82800, a);
         for (int i = 0; i < 9; i++) {
            double q = t * 0.025 + TAU * i / 9.0;
            double h = 0.3 + 0.12 * Math.sin(t * 0.7 + i * 2.1);
            Vec3[] flamme = {
               auSol(o, r, q - 0.24), auSol(o, r + h * 0.45, q - 0.09), auSol(o, r + h * e, q + 0.12), auSol(o, r + h * 0.3, q + 0.17), auSol(o, r, q + 0.24)
            };
            p.ligne(flamme, 0.05, i % 3 != 0 ? 0xFF5A08 : 0xFFB030, a, SOL);
         }
      }
   }

   /** Croissant de lune. */
   public static void lune(Pinceau p, Vec3 o, double t, double a) {
      if (a > 0.0) {
         double e = sortir(t / 5.0);
         double s = 0.95 * e;
         double tour = 0.6 - t * 0.02;
         double ouverture = 0.87;
         double ecart = 0.36;
         double r2 = Math.hypot(Math.cos(ouverture) - ecart, Math.sin(ouverture));
         double b = Math.atan2(Math.sin(ouverture), Math.cos(ouverture) - ecart);
         p.arc(o, 1.35 * e, 0.07, 0x6A30FF, a);
         p.arc(o, 1.35 * e, 0.025, 0xC8B0FF, a);
         p.arc(o, s, 0.08, 0x8A4DFF, a, tour + ouverture, tour + TAU - ouverture);
         p.arc(auSol(o, s * ecart, tour), s * r2, 0.05, 0x3AA8FF, a, tour + b, tour + TAU - b);
         for (int i = 0; i < 12; i++) {
            double q = -tour + TAU * i / 12.0;
            double g = i % 3 != 0 ? 0.1 : 0.26;
            p.ligne(new Vec3[]{auSol(o, 1.42 * e, q), auSol(o, (1.42 + g) * e, q)}, 0.04, i % 3 != 0 ? 0x6A30FF : 0x3AA8FF, a, SOL, 0.0);
         }
      }
   }

   /** Anneau brisé par cinq éclairs. */
   public static void foudre(Pinceau p, Vec3 o, double t, double a) {
      if (a > 0.0) {
         double e = sortir(t / 4.0);
         double r = 1.35 * e;
         for (int i = 0; i < 5; i++) {
            double q = t * 0.012 + TAU * i / 5.0;
            p.arc(o, r, 0.08, 0xE01020, a, q + 0.2, q + TAU / 5.0 - 0.2);
            p.arc(o, r * 0.72, 0.035, 0xFF5A40, a, q + 0.3, q + TAU / 5.0 - 0.3);
            Vec3[] z = new Vec3[ECLAIR.length];
            for (int k = 0; k < z.length; k++) {
               z[k] = auSol(o, ECLAIR[k][0] * e, q + ECLAIR[k][1]);
            }

            p.ligne(z, 0.09, 0xFF2030, a, SOL, a * 0.4, 0.03);
            p.ligne(z, 0.03, 0xFFD8D0, a, SOL, a * 0.4, 0.01);
         }
      }
   }

   /** Soleil à rayons. */
   public static void soleil(Pinceau p, Vec3 o, double t, double a) {
      if (a > 0.0) {
         double e = sortir(t / 5.0);
         double r = 1.1 * e;
         p.arc(o, r, 0.08, 0xFFB020, a);
         p.arc(o, r, 0.03, 0xFFF4D0, a);
         p.arc(o, r * 0.7, 0.035, 0xFFD060, a);
         for (int i = 0; i < 16; i++) {
            boolean petit = i % 2 != 0;
            double q = t * 0.015 + TAU * i / 16.0;
            Vec3[] rayon = {auSol(o, r + 0.08, q), auSol(o, r + 0.08 + (petit ? 0.3 : 0.62) * e, q)};
            p.ligne(rayon, petit ? 0.05 : 0.09, petit ? 0xFFE090 : 0xFFB020, a, SOL, 0.0, 0.01);
         }
      }
   }

   /** Pentacle, tracé peu à peu en « duree » ticks. */
   public static void sang(Pinceau p, Vec3 o, double t, double a, double k, double duree) {
      if (a > 0.0) {
         double r = 1.25 * k;
         double f = Math.min(1.0, t / duree);
         p.arc(o, r, 0.08, 0xB00418, a, -Math.PI / 2.0, -Math.PI / 2.0 + TAU * f);
         p.arc(o, r, 0.025, 0xFF7080, a, -Math.PI / 2.0, -Math.PI / 2.0 + TAU * f);
         p.arc(o, r * 1.14, 0.03, 0x80000C, a, Math.PI / 2.0, Math.PI / 2.0 + TAU * f);
         int faits = (int)Math.floor(5.0 * f);
         Vec3[] z = new Vec3[faits + (f < 1.0 ? 2 : 1)];
         for (int i = 0; i <= faits; i++) {
            z[i] = pointe(o, r, t, i);
         }

         if (f < 1.0) {
            z[faits + 1] = z[faits].lerp(pointe(o, r, t, faits + 1), 5.0 * f % 1.0);
         }

         p.ligne(z, 0.07, 0xD00820, a, SOL);
         p.ligne(z, 0.022, 0xFF9098, a, SOL);
      }
   }

   public static void sang(Pinceau p, Vec3 o, double t, double a) {
      sang(p, o, t, a, 1.0, 6.0);
   }

   private static Vec3 pointe(Vec3 o, double r, double t, int i) {
      return auSol(o, r, t * 0.006 - Math.PI / 2.0 + i * 2 * TAU / 5.0);
   }

   /** Flocon à six branches. */
   public static void glace(Pinceau p, Vec3 o, double t, double a) {
      if (a > 0.0) {
         double e = sortir(t / 5.0);
         double tour = t * 0.01;
         double r = 1.3 * e;
         p.ligne(hexagone(o, r, tour), 0.07, 0x3A8CFF, a, SOL);
         p.ligne(hexagone(o, r, tour), 0.025, 0xD8F4FF, a, SOL);
         p.ligne(hexagone(o, r * 0.5, tour), 0.035, 0x58B8FF, a, SOL);
         for (int i = 0; i < 6; i++) {
            double q = tour + TAU * i / 6.0;
            p.ligne(new Vec3[]{auSol(o, r * 0.2, q), auSol(o, r * 1.45, q)}, 0.05, 0x90D8FF, a, SOL, a * 0.5, 0.015);
            for (double k = 0.75; k < 1.2; k += 0.35) {
               for (int s = -1; s <= 1; s += 2) {
                  Vec3 b = auSol(o, r * k, q);
                  p.ligne(new Vec3[]{b, auSol(b, 0.3 * e, q + s * 0.9)}, 0.035, 0x90D8FF, a, SOL, 0.0, 0.01);
               }
            }
         }
      }
   }

   private static Vec3[] hexagone(Vec3 o, double r, double tour) {
      Vec3[] z = new Vec3[7];
      for (int i = 0; i < 7; i++) {
         z[i] = auSol(o, r, tour + TAU * i / 6.0);
      }

      return z;
   }

   /** Cercle de glace ou de foudre, selon le dragon. */
   public static void dragon(boolean blanc, Pinceau p, Vec3 o, double t, double a) {
      if (blanc) {
         glace(p, o, t, a);
      } else {
         foudre(p, o, t, a);
      }
   }
}
