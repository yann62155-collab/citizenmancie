package fr.citizen.mancie.sorts.dragon_noir.ragnarok;

import static fr.citizen.mancie.client.fx.Pinceau.SOL;
import static fr.citizen.mancie.client.fx.Pinceau.TAU;

import fr.citizen.mancie.client.fx.Ambiance;
import fr.citizen.mancie.client.fx.Animation;
import fr.citizen.mancie.client.fx.Dragon;
import fr.citizen.mancie.client.fx.Pinceau;
import fr.citizen.mancie.client.fx.Scene;
import fr.citizen.mancie.network.SpellVisualPayload;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.phys.Vec3;

/** Ragnarök : le sol se déchire derrière le lanceur, une tête colossale en sort, balaie tout de son rayon, mord et redescend. */
@Animation("ragnarok")
public final class RagnarokFx extends Scene {
   private static final int TIR = Ragnarok.RAYON_DEBUT;
   private static final int TIR_FIN = Ragnarok.RAYON_FIN;
   private static final double K = 4.6;
   private final List<Roc> rocs = new ArrayList<>();
   private final List<Trace> sillon = new ArrayList<>();

   private record Roc(Vec3 p, Vec3 v, double h, double s, int ne) {
   }

   private record Trace(Vec3 p, int ne) {
   }

   /** Tête du géant, direction de son regard, et point visé par le rayon. */
   private record Pose(Vec3 tete, Vec3 cap, Vec3 but) {
   }

   public RagnarokFx(SpellVisualPayload p) {
      super(p);
   }

   private Pose geant(double t) {
      boolean tir = t > 74.0 && t < 136.0;
      double sort = doux((t - 26.0) / 28.0);
      double mord = doux((t - 146.0) / 9.0);
      double retour = doux((t - 164.0) / 30.0);
      double recul = 2.0 * enveloppe(t - 134.0, 10.0, 12.0, 16.0);
      double th = Ragnarok.rayonAngle(t);
      double d = Ragnarok.rayonDistance(t);
      Vec3 but = tir ? this.pose(Math.sin(th) * d, 0.05, Math.cos(th) * d) : this.pose(0.0, 0.05, 16.0);
      Vec3 q = this.loc(0.8 * Math.sin(t * 0.05), -9.0 + 25.0 * sort + 0.5 * Math.sin(t * 0.08) + recul, -4.0 - recul);
      if (tir) {
         q = q.add(this.axe(Math.sin(th) * 3.5 * enveloppe(t - 74.0, 8.0, 52.0, 62.0), 0.0, 0.0));
      }

      q = q.lerp(this.pose(0.0, 5.6, 11.0), mord);
      q = q.lerp(this.loc(0.0, -12.0, -11.0), retour).add(0.0, 15.0 * Math.sin(Math.PI * Math.min(1.0, retour * 1.15)), 0.0);
      Vec3 cap;
      if (t < 74.0) {
         cap = this.axe(0.0, -0.1 + 0.6 * enveloppe(t - 50.0, 6.0, 18.0, 24.0), 1.0);
      } else if (mord > 0.0) {
         cap = this.axe(0.0, -0.75 + 1.2 * retour, 1.0);
      } else {
         cap = but.subtract(q);
      }

      return new Pose(q, cap.normalize(), but);
   }

   @Override
   public boolean tick() {
      int a = this.age;
      if (a < 160 && this.mort()) {
         return false;
      }

      this.preparer();
      Ambiance.secouer(this.pres() * secousse(a));
      if (a > 8 && a < 190) {
         for (int i = 0; i < 3; i++) {
            Vec3 v = this.pose((this.alea() * 2.0 - 1.0) * 9.0, 0.1, -10.0 + this.gauss() * 1.4);
            this.rise(v, this.alea() < 0.5 ? 0xFF3010 : 0xFFA040, 0.24, 0.13);
            if (i == 0) {
               this.un(ParticleTypes.LARGE_SMOKE, v, new Vec3(0.0, 0.09, 0.0));
            }
         }
      }

      if (a == 28) {
         for (int i = 0; i < 34; i++) {
            Vec3 v = new Vec3(this.gauss() * 0.16, 0.5 + this.alea() * 0.6, this.gauss() * 0.16);
            this.rocs.add(new Roc(this.pose((this.alea() * 2.0 - 1.0) * 8.0, 0.0, -10.0 + this.gauss() * 2.0), v, 0.4 + this.alea() * 0.9, this.alea() * 9.0, a));
         }
      }

      if (a >= TIR && a < TIR_FIN) {
         Vec3 but = this.geant(a).but;
         this.sillon.add(new Trace(but, a));
         this.gerbe(but, 5, 0xFF5A18, 0.35, 0.2, 10, 0.7);
         this.un(ParticleTypes.LAVA, but);
         if (a % 2 != 0) {
            this.un(ParticleTypes.LARGE_SMOKE, but, new Vec3(0.0, 0.12, 0.0));
         }
      }

      if (a == Ragnarok.MORSURE + 1) {
         this.gerbe(this.pose(0.0, 0.6, 14.0), 50, 0xFF4A10, 0.4, 0.3, 18, 0.7);
         for (int i = 0; i < 26; i++) {
            Vec3 v = this.pose(this.gauss() * 3.0, 0.0, 14.0 + this.gauss() * 3.0);
            this.un(ParticleTypes.LARGE_SMOKE, v.add(0.0, 0.3, 0.0), new Vec3(this.gauss() * 0.15, 0.03, this.gauss() * 0.15));
            this.rocs.add(new Roc(v, new Vec3(this.gauss() * 0.25, 0.35 + this.alea() * 0.45, this.gauss() * 0.25), 0.3 + this.alea() * 0.7, this.alea() * 9.0, a));
         }
      }

      return a < 215;
   }

   private static double secousse(int a) {
      if (a < 54) {
         return a < 26 ? 0.05 * a / 26.0 : 0.12;
      } else if (a >= 58 && a < 74) {
         return 0.14;
      } else if (a >= TIR && a < TIR_FIN) {
         return 0.05;
      }

      return a >= 154 && a < 166 ? 0.5 * (1.0 - (a - 154) / 12.0) : 0.0;
   }

   @Override
   public void dessiner(Pinceau p, double t) {
      double sombre = 0.5 * borne((t - 10.0) / 30.0) * (1.0 - borne((t - 175.0) / 30.0));
      p.voile(0x140406, sombre * pres(p.oeil(), this.origin));
      double f = borne((t - 4.0) / 24.0) * (1.0 - borne((t - 186.0) / 26.0));
      if (f > 0.0) {
         this.gouffre(p, f);
      }

      for (Roc r : this.rocs) {
         double l = t - r.ne;
         Vec3 q = r.p.add(r.v.x * l, r.v.y * l - 0.022 * l * l, r.v.z * l);
         if (l > 0.0 && q.y > r.p.y - 0.3) {
            pic(p, q, new Vec3(Math.sin(r.s + l * 0.2), Math.cos(r.s + l * 0.2), 0.4).normalize(), r.h, r.h * 0.45, 0x2A1C1C, 0x5A4440, 0xFF5A20, 1.0, 0.45);
         }
      }

      this.sillon(p, t);
      if (t > 26.0 && t < 198.0) {
         this.monstre(p, t);
      }
   }

   /** Bord du gouffre : i de 0 à 16 sur la longueur, s vers l'avant ou l'arrière. */
   private Vec3 bord(int i, int s, double f) {
      double e = i / 16.0 * 2.0 - 1.0;
      return this.pose(e * 11.0 * borne(f * 1.4), 0.07, -10.0 + s * f * (1.0 - e * e) * (2.8 + 1.1 * hasard(i, s + 2)) + 0.8 * Math.sin(i * 1.9));
   }

   private void gouffre(Pinceau p, double f) {
      for (int i = 0; i < 16; i++) {
         for (int s = -1; s <= 1; s += 2) {
            Vec3 a = this.bord(i, 0, f);
            Vec3 b = this.bord(i + 1, 0, f);
            Vec3 c = this.bord(i, s, f);
            Vec3 d = this.bord(i + 1, s, f);
            p.tri(a, b, d, 0xFFB040, 1.0, 1.0, 0.9);
            p.tri(a, d, c, 0xFF3A08, 1.0, 0.9, 0.9);
            double h = 0.3 + (0.4 + 1.5 * hasard(i, s + 5)) * f;
            pic(p, c.lerp(d, 0.5), this.axe(0.2 * (hasard(i, 0) - 0.5), 1.0, s * 0.75).normalize(), h, 0.7, 0x1C1214, 0x46302E, 0xFF5A20, f, 0.3);
         }
      }

      p.disque(this.pose(0.0, 1.0, -10.0), 10.0, 0xFF3008, 0.4 * f);
      for (int i = 0; i < 8; i++) {
         Vec3[] z = new Vec3[8];
         for (int k = 0; k < 8; k++) {
            z[k] = this.pose(-9.0 + i * 2.6 + (hasard(i, k) - 0.5) * 1.7, 0.07, -10.0 + (i % 2 != 0 ? 1.0 : -1.0) * (2.0 + k * 1.1));
         }

         p.ligne(z, 0.22, 0xFF4A10, 0.9 * f, SOL, 0.0, 0.02);
      }
   }

   /** Trace brûlante du rayon : elle explose avec un temps de retard. */
   private void sillon(Pinceau p, double t) {
      for (int i = 0; i < this.sillon.size(); i++) {
         Trace q = this.sillon.get(i);
         double u = t - q.ne;
         double g = 1.0 - borne((u - 40.0) / 40.0);
         if (i > 0 && g > 0.0) {
            Vec3 avant = this.sillon.get(i - 1).p;
            p.ligne(new Vec3[]{avant, q.p}, 0.9, 0xFF4A10, 0.8 * g, SOL);
            p.ligne(new Vec3[]{avant.add(0.0, 0.02, 0.0), q.p.add(0.0, 0.02, 0.0)}, 0.25, 0xFFE0A0, g, SOL);
         }

         double v = (u - 9.0) / 16.0;
         if (v > 0.0 && v < 1.0 && i % 2 == 0) {
            for (int j = 0; j < 3; j++) {
               Vec3 d = new Vec3((hasard(i, j, 1) - 0.5) * 0.7, 1.0, (hasard(i, j, 2) - 0.5) * 0.7).normalize();
               Vec3 b = q.p.add((hasard(i, j) - 0.5) * 2.0, 0.0, (hasard(j, i) - 0.5) * 2.0);
               pic(p, b, d, 5.0 * Math.sin(Math.PI * Math.sqrt(v)), 0.7, 0xD82004, 0xFF8A20, 0xFFE8A0, 0.9 * (1.0 - v), 0.25);
            }
         }
      }
   }

   private void monstre(Pinceau p, double t) {
      Pose g = this.geant(t);
      double rugit = enveloppe(t - 52.0, 5.0, 20.0, 26.0);
      double tir = enveloppe(t - TIR, 3.0, 50.0, 54.0);
      double charge = enveloppe(t - 68.0, 9.0, 11.0, 14.0);
      double gueule = Math.max(Math.max(rugit, 0.75 * tir), Math.max(0.5 * charge, t > 140.0 && t < 153.0 ? borne((t - 140.0) / 5.0) : 0.0));
      double gr = enveloppe(t - 34.0, 8.0, 128.0, 144.0);
      if (gr > 0.0) {
         this.griffes(p, gr);
      }

      Dragon.Tete tete = Dragon.buste(p, g.tete, g.cap, this.loc(0.0, -3.0, -10.5), t, K, gueule);
      if (rugit > 0.0) {
         Vec3 x = tete.avant().cross(SOL).normalize();
         for (int i = 0; i < 4; i++) {
            double l = t - 55.0 - i * 4;
            if (l > 0.0 && l < 14.0) {
               p.arc(tete.gueule().add(tete.avant().scale(2.0 + l * 1.5)), 1.0 + l * 1.1, 0.35, 0xFF6A30, 0.8 * (1.0 - l / 14.0), 0.0, TAU, x, x.cross(tete.avant()));
            }
         }
      }

      if (charge > 0.0) {
         p.disque(tete.gueule(), 4.0 * charge, 0xFF3010, 0.8 * charge);
         p.disque(tete.gueule(), 1.6 * charge, 0xFFF0D8, charge);
      }

      if (tir > 0.0) {
         this.rayon(p, tete.gueule(), g.but, t, tir);
      }
   }

   /** Pattes agrippées au bord du gouffre. */
   private void griffes(Pinceau p, double f) {
      for (int s = -1; s <= 1; s += 2) {
         Vec3 main = this.pose(s * 6.2, 0.7, -6.2);
         tube(p, new Vec3[]{this.loc(s * 4.5, -2.0, -11.0), this.loc(s * 7.5, 4.6 * f, -9.0), main}, new double[]{1.0, 0.75, 0.7}, Dragon.Style.LAVE.corps, Dragon.Style.LAVE.ventre, f, 7);
         for (int i = 0; i < 4; i++) {
            double e = i - 1.5;
            pic(p, main.add(this.axe(e * 0.5, 0.0, 0.2)), this.axe(e * 0.35, -0.3, 1.0).normalize(), 2.1, 0.26, 0x8A7068, 0xF0E0D0, 0xFFFFFF, f, 0.3);
         }
      }
   }

   private void rayon(Pinceau p, Vec3 de, Vec3 but, double t, double f) {
      p.trait(de, but, 1.6 * f, 0xC01404, 0.55 * f, 0.55 * f, 2.6 * f);
      p.trait(de, but, 0.9 * f, 0xFF4A10, 0.85 * f, 0.85 * f, 1.5 * f);
      p.trait(de, but, 0.35 * f, 0xFFF0D8, f, f, 0.6 * f);
      Vec3 d = but.subtract(de);
      Vec3 x = d.cross(SOL).normalize();
      Vec3 y = x.cross(d).normalize();
      for (int i = 0; i < 3; i++) {
         Vec3[] z = new Vec3[24];
         for (int n = 0; n < 24; n++) {
            double e = n / 23.0;
            double q = e * 11.0 - t * 0.9 + i * TAU / 3.0;
            double r = 1.3 + 0.8 * e + 0.4 * hasard(n, i, (int)t);
            z[n] = de.add(d.scale(e)).add(x.scale(Math.cos(q) * r)).add(y.scale(Math.sin(q) * r));
         }

         p.ligne(z, 0.13, 0xFF2030, 0.9 * f, null);
      }

      p.disque(but.add(0.0, 0.8, 0.0), 4.5, 0xFF7A28, 0.9 * f);
      p.disque(but.add(0.0, 0.6, 0.0), 1.8, 0xFFFFFF, f);
   }
}
