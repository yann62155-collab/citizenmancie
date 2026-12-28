package fr.citizen.mancie.sorts.pyromancie.peau_de_braise;

import static fr.citizen.mancie.client.fx.Pinceau.TAU;
import static fr.citizen.mancie.client.fx.Pinceau.auSol;

import fr.citizen.mancie.client.fx.Animation;
import fr.citizen.mancie.client.fx.Aura;
import fr.citizen.mancie.client.fx.Pinceau;
import fr.citizen.mancie.network.SpellVisualPayload;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.phys.Vec3;

/** Peau de braise : les deux serpents tournent toujours, et trois braises gravitent. */
@Animation("aura_peau_de_braise")
public final class PeauDeBraiseAura extends Aura {
   public PeauDeBraiseAura(SpellVisualPayload p) {
      super(p);
   }

   @Override
   public void souffler(Vec3 c) {
      double haut = this.dedans() ? 0.9 : 1.8;
      if (this.age % 2 == 0) {
         this.glow(auSol(c, 0.4, this.angle(), this.alea() * haut), this.alea() < 0.6 ? 0xFF5008 : 0xFFA030, 0.12, 0.85, 12, new Vec3(0.0, 0.02, 0.0));
      }

      if (this.age % 6 == 0) {
         this.un(ParticleTypes.SMALL_FLAME, auSol(c, 0.45, this.angle(), 0.1 + this.alea() * haut * 0.8), new Vec3(0.0, 0.02, 0.0));
      }
   }

   @Override
   public void entourer(Pinceau p, Vec3 c, double t, double f) {
      double haut = this.dedans() ? 0.5 : 1.0;
      for (int s = 0; s < 2; s++) {
         Vec3[] z = new Vec3[25];
         for (int i = 0; i < z.length; i++) {
            double k = i / 24.0 * haut;
            z[i] = auSol(c, 0.64 + 0.04 * Math.sin(t * 0.15 + i * 0.5), 8.4 * k + s * Math.PI + t * 0.12, 0.05 + k * 2.0);
         }

         p.ligne(z, 0.12, s != 0 ? 0xFF3800 : 0xFF7A10, 0.2 * f, null, 0.55 * f, 0.13);
         p.ligne(z, 0.035, 0xFFE0A0, 0.15 * f, null, 0.6 * f, 0.04);
      }

      for (int i = 0; i < 3; i++) {
         Vec3[] z = new Vec3[7];
         for (int k = 0; k < z.length; k++) {
            double q = (t - k * 0.8) * 0.2 + i * TAU / 3.0;
            z[k] = auSol(c, 0.9, q, 0.95 + 0.3 * Math.sin(q * 1.5 + i));
         }

         p.ligne(z, 0.08, 0xFF7A18, 0.8 * f, null, 0.0, 0.02);
         p.disque(z[0], 0.17, 0xFFA040, 0.85 * f);
      }

      p.arc(c.add(0.0, 0.05, 0.0), 0.75 + 0.05 * Math.sin(t * 0.2), 0.12, 0xFF5A08, 0.45 * f);
   }
}
