package fr.citizen.mancie.sorts.pyromancie.peau_de_braise;

import static fr.citizen.mancie.client.fx.Pinceau.TAU;
import static fr.citizen.mancie.client.fx.Pinceau.auSol;

import fr.citizen.mancie.client.fx.Animation;
import fr.citizen.mancie.client.fx.Cercles;
import fr.citizen.mancie.client.fx.Fx;
import fr.citizen.mancie.client.fx.Pinceau;
import fr.citizen.mancie.network.SpellVisualPayload;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.phys.Vec3;

/** Deux serpents de feu s'enroulent, puis des braises gravitent. */
@Animation("peau_de_braise")
public final class PeauDeBraiseFx extends Fx {
   public PeauDeBraiseFx(SpellVisualPayload p) {
      super(p);
   }

   @Override
   public boolean tick() {
      int a = this.age;
      Vec3 c = this.caster();
      if (a < 14) {
         for (int s = 0; s < 2; s++) {
            Vec3 q = auSol(c, 0.62, a * 0.6 + s * Math.PI, 2.0 * a / 14.0);
            this.glow(q, 0xFFB030, 0.24, 0.9, 9);
            this.un(ParticleTypes.SMALL_FLAME, q, new Vec3(0.0, 0.02, 0.0));
         }
      }

      if (a == 14) {
         this.gerbe(c.add(0.0, 1.1, 0.0), this.n(18), 0xFF6A10, 0.22, 0.05, 12, 0.3);
         this.glow(c.add(0.0, 1.1, 0.0), 0xFFA040, 0.9, 0.5, 5);
      }

      if (a > 10 && a < 56) {
         this.glow(auSol(c, 0.36, this.angle(), this.alea() * 1.8), this.alea() < 0.6 ? 0xFF5008 : 0xFFA030, 0.13, 0.9, 12, new Vec3(0.0, 0.02, 0.0));
         if (a % 3 == 0) {
            this.un(ParticleTypes.SMALL_FLAME, auSol(c, 0.4, this.angle(), 0.2 + this.alea() * 1.5), new Vec3(0.0, 0.02, 0.0));
         }
      }

      return a < 62;
   }

   @Override
   public void dessiner(Pinceau p, double t) {
      Vec3 c = this.corps();
      double f = enveloppe(t, 2.0, 46.0, 60.0);
      double haut = Math.min(1.0, t / 14.0);
      Cercles.feu(p, this.sol(), t, 0.75 * enveloppe(t, 2.0, 14.0, 24.0));
      double g = f * (t < 14.0 ? 1.0 : Math.max(0.35, 1.0 - (t - 14.0) / 12.0));
      for (int s = 0; s < 2; s++) {
         Vec3[] z = new Vec3[25];
         for (int i = 0; i < z.length; i++) {
            double k = i / 24.0 * haut;
            z[i] = auSol(c, 0.62, 8.4 * k + s * Math.PI + Math.max(0.0, t - 14.0) * 0.12, 0.05 + k * 2.0);
         }

         p.ligne(z, 0.13, s != 0 ? 0xFF3800 : 0xFF7A10, 0.25 * g, null, 0.85 * g, 0.16);
         p.ligne(z, 0.04, 0xFFE0A0, 0.2 * g, null, g, 0.05);
      }

      if (t > 14.0) {
         for (int i = 0; i < 3; i++) {
            Vec3[] z = new Vec3[7];
            for (int k = 0; k < z.length; k++) {
               double q = (t - k * 0.8) * 0.28 + i * TAU / 3.0;
               z[k] = auSol(c, 0.9, q, 1.0 + 0.35 * Math.sin(q * 1.5 + i));
            }

            p.ligne(z, 0.09, 0xFF7A18, 0.9 * f, null, 0.0, 0.02);
            p.disque(z[0], 0.2, 0xFFA040, 0.9 * f);
         }
      }
   }
}
