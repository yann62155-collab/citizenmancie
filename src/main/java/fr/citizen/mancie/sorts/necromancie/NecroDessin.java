package fr.citizen.mancie.sorts.necromancie;

import static fr.citizen.mancie.client.fx.Fx.sortir;
import static fr.citizen.mancie.client.fx.Pinceau.SOL;
import static fr.citizen.mancie.client.fx.Pinceau.TAU;
import static fr.citizen.mancie.client.fx.Pinceau.auSol;

import fr.citizen.mancie.client.fx.Pinceau;
import net.minecraft.world.phys.Vec3;

/** Dessins communs de la nécromancie : pentagramme, sceau des tombes, colonnes d'âmes. */
public final class NecroDessin {
   public static final int VERT = 0x7CE08A;
   public static final int PALE = 0xC8FFD0;
   public static final int SOMBRE = 0x123A1E;
   public static final int OS = 0xE8E0C8;
   public static final int VIOLET = 0x7A3AA8;
   public static final int NOIR = 0x0C140E;

   private NecroDessin() {
   }

   /** Pointe k du pentagramme de rayon r. */
   public static Vec3 pointe(Vec3 o, double r, int k, double tour) {
      return auSol(o, r, -Math.PI / 2.0 + k * TAU / 5.0 + tour, 0.03);
   }

   /**
    * Pentagramme sur le sol : cercle double, étoile tracée trait après trait (f de 0 à 1), petits cercles aux pointes
    * et runes entre les deux anneaux.
    */
   public static void pentagramme(Pinceau p, Vec3 o, double r, double t, double f, double a, double w) {
      if (a <= 0.0 || f <= 0.0) {
         return;
      }

      double tour = t * 0.004;
      double c = Math.min(1.0, f * 1.6);
      p.arc(o, r, 0.24 * w, SOMBRE, 0.85 * a, 0.0, TAU * c);
      p.arc(o, r, 0.08 * w, VERT, 0.95 * a, 0.0, TAU * c);
      p.arc(o, r * 1.08, 0.05 * w, PALE, 0.7 * a, TAU * (1.0 - c), TAU);
      p.arc(o, r * 0.42, 0.07 * w, VERT, 0.8 * a * c);
      for (int k = 0; k < 5; k++) {
         double q = Math.clamp(f * 1.4 - 0.2 - k * 0.12, 0.0, 1.0);
         if (q <= 0.0) {
            continue;
         }

         Vec3 A = pointe(o, r, k, tour);
         Vec3 B = pointe(o, r, (k + 2) % 5, tour);
         Vec3 M = A.lerp(B, q);
         p.ligne(new Vec3[]{A, M}, 0.22 * w, SOMBRE, 0.85 * a, SOL);
         p.ligne(new Vec3[]{A, M}, 0.07 * w, VERT, a, SOL);
         if (q >= 1.0) {
            p.arc(A, 0.9 * w, 0.06 * w, PALE, 0.9 * a);
            p.arc(A, 0.55 * w, 0.05 * w, VERT, 0.8 * a);
         }
      }

      // Runes : petits crochets entre les deux anneaux.
      int n = (int)Math.round(r * 3.0);
      for (int i = 0; i < n * c; i++) {
         double q = TAU * i / n - tour * 2.0;
         Vec3 b = auSol(o, r * 1.04, q, 0.03);
         Vec3 h = auSol(o, r * 1.04 + 0.35 * w, q + 0.02, 0.03);
         Vec3 g = auSol(o, r * 1.04 + 0.2 * w, q + 0.12 / Math.max(1.0, r * 0.2), 0.03);
         p.ligne(new Vec3[]{b, h, g}, 0.04 * w, PALE, 0.7 * a, SOL);
      }
   }

   /** Sceau des tombes : anneaux, rayons vers chaque tombe et petit cercle sur chacune. */
   public static void sceau(Pinceau p, Vec3 o, double[] r, int[] n, double t, double a) {
      if (a <= 0.0) {
         return;
      }

      double e = sortir(t / 14.0);
      int total = 0;
      for (int k = 0; k < n.length; k++) {
         p.arc(o, r[k] * e, 0.16, SOMBRE, 0.8 * a);
         p.arc(o, r[k] * e, 0.05, VERT, 0.9 * a);
         total += n[k];
      }

      p.arc(o, 1.4 * e, 0.08, PALE, 0.8 * a, t * 0.05, t * 0.05 + TAU * 0.8);
      for (int i = 0; i < total; i++) {
         Vec3 b = Tombes.tombe(o, r, n, i);
         Vec3 m = o.lerp(b, e);
         p.ligne(new Vec3[]{o.lerp(b, 0.2 * e), m}, 0.04, VERT, 0.55 * a, SOL);
         p.arc(m, 0.75 * e, 0.06, PALE, 0.85 * a);
         p.arc(m, 0.45 * e, 0.12, SOMBRE, 0.8 * a);
      }
   }

   /** Colonne d'âmes qui monte d'une tombe : f de 0 à 1 sur sa vie. */
   public static void colonne(Pinceau p, Vec3 b, double f, double h, double a) {
      if (f <= 0.0 || f >= 1.0) {
         return;
      }

      double v = a * Math.sin(Math.PI * f);
      Vec3 haut = b.add(0.0, h * sortir(f * 2.0), 0.0);
      p.os(b, haut, 0.55, 0.05, VERT, 0.35 * v);
      p.os(b, haut, 0.16, 0.02, PALE, 0.8 * v);
      p.disque(b.add(0.0, 0.3, 0.0), 1.1, VERT, 0.4 * v);
   }
}
