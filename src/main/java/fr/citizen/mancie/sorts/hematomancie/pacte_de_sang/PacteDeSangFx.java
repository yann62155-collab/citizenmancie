package fr.citizen.mancie.sorts.hematomancie.pacte_de_sang;

import static fr.citizen.mancie.client.fx.Pinceau.TAU;
import static fr.citizen.mancie.client.fx.Pinceau.auSol;

import fr.citizen.mancie.client.fx.Animation;
import fr.citizen.mancie.client.fx.Cercles;
import fr.citizen.mancie.client.fx.Fx;
import fr.citizen.mancie.client.fx.Pinceau;
import fr.citizen.mancie.network.SpellVisualPayload;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.phys.Vec3;

/** Grand pentacle, cinq flux montent des pointes vers le coeur. */
@Animation("pacte_de_sang")
public final class PacteDeSangFx extends Fx {
   public PacteDeSangFx(SpellVisualPayload p) {
      super(p);
   }

   private static Vec3 pointe(Vec3 o, int i, double t) {
      return auSol(o, 2.2, t * 0.006 - Math.PI / 2.0 + i * TAU / 5.0, 0.05);
   }

   @Override
   public boolean tick() {
      int a = this.age;
      Vec3 o = this.origin;
      Vec3 coeur = this.chest();
      if (a < 14) {
         this.un(SANG, auSol(o, 2.2, -Math.PI / 2.0 + TAU * a / 12.0, 0.05));
      }

      if (a > 10 && a < 40 && a % 2 == 0) {
         for (int i = 0; i < 5; i++) {
            this.rise(pointe(o, i, a), i % 2 != 0 ? 0xFF3050 : 0xB00418, 0.15, 0.03);
         }
      }

      if (a > 14 && a < 34) {
         this.aspire(coeur, this.n(2), 0xFF3050, 1.0, 6);
      }

      if (a == 30) {
         this.gerbe(coeur, this.n(24), 0xD00820, 0.26, 0.07, 15, 0.2);
         for (int i = 0; i < 5; i++) {
            this.un(ParticleTypes.DAMAGE_INDICATOR, coeur.add(this.jit(0.8)));
         }

         for (int i = 0; i < 14; i++) {
            this.un(ParticleTypes.CRIMSON_SPORE, coeur.add(this.jit(1.6)));
         }
      }

      return a < 58;
   }

   @Override
   public void dessiner(Pinceau p, double t) {
      Vec3 o = this.sol();
      Vec3 c = this.corps().add(0.0, 1.2, 0.0);
      double f = enveloppe(t, 2.0, 42.0, 56.0);
      Cercles.sang(p, o, t, 0.95 * f, 1.76, 12.0);
      double s1 = Math.min(1.0, (t - 12.0) / 9.0);
      double s0 = Math.max(0.0, (t - 26.0) / 7.0);
      for (int i = 0; i < 5; i++) {
         Vec3 b = pointe(o, i, t);
         if (t > 10.0) {
            p.disque(b.add(0.0, 0.12, 0.0), 0.28 + 0.05 * Math.sin(t + i), 0xFF1838, 0.8 * f);
         }

         if (s1 > 0.0 && s0 < s1) {
            Vec3[] z = new Vec3[15];
            for (int k = 0; k < z.length; k++) {
               double s = s0 + (s1 - s0) * k / 14.0;
               double x = Math.sin(s * 6.0 + i + t * 0.3) * 0.12 * (1.0 - s);
               z[k] = b.lerp(c, s).add(x, Math.sin(Math.PI * s) * 0.9, Math.cos(s * 6.0 + i) * 0.12 * (1.0 - s));
            }

            p.ligne(z, 0.12, 0xC00418, 0.7, null, 0.9, 0.05);
            p.ligne(z, 0.035, 0xFF90A0, 0.8, null, 1.0, 0.02);
         }
      }

      if (t > 18.0) {
         double g = enveloppe(t - 18.0, 4.0, 28.0, 38.0);
         double bat = 1.0 + 0.3 * Math.pow(Math.max(0.0, Math.sin(t * 0.75)), 4.0);
         p.disque(c, 0.55 * bat, 0xD00820, 0.8 * g);
         p.disque(c, 0.2 * bat, 0xFFB0B8, 0.9 * g);
      }

      double l = t - 30.0;
      if (l > 0.0 && l < 14.0) {
         double r = 2.4 * sortir(l / 9.0);
         double g = 1.0 - l / 14.0;
         p.mur(o, r, 1.8, 0xC00418, 0.6 * g);
         p.arc(o, r, 0.2, 0xFF3050, 0.8 * g);
      }
   }
}
