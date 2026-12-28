package fr.citizen.mancie.sorts.hematomancie.pacte_de_sang;

import static fr.citizen.mancie.client.fx.Pinceau.auSol;

import fr.citizen.mancie.client.fx.Animation;
import fr.citizen.mancie.client.fx.Aura;
import fr.citizen.mancie.client.fx.Pinceau;
import fr.citizen.mancie.network.SpellVisualPayload;
import net.minecraft.world.phys.Vec3;

/** Pacte de sang : le cœur bat, deux filets de sang tournent autour du corps. */
@Animation("aura_pacte_de_sang")
public final class PacteDeSangAura extends Aura {
   public PacteDeSangAura(SpellVisualPayload p) {
      super(p);
   }

   private static double battement(double t) {
      return Math.pow(Math.max(0.0, Math.sin(t * 0.35)), 4.0);
   }

   @Override
   public void souffler(Vec3 c) {
      if (this.age % 3 == 0) {
         this.rise(auSol(c, 0.6, this.angle(), 0.1), this.alea() < 0.5 ? 0xFF3050 : 0xB00418, 0.12, 0.03);
      }

      if (this.age % 8 == 0) {
         this.un(SANG, auSol(c, 0.45, this.angle(), 0.5 + this.alea() * 0.5));
      }
   }

   @Override
   public void entourer(Pinceau p, Vec3 c, double t, double f) {
      double bat = battement(t);
      Vec3 coeur = c.add(0.0, 1.2, 0.0);
      p.disque(coeur, 0.4 + 0.15 * bat, 0xD00820, (0.35 + 0.35 * bat) * f);
      p.disque(coeur, 0.14 + 0.06 * bat, 0xFFB0B8, (0.35 + 0.45 * bat) * f);
      for (int i = 0; i < 2; i++) {
         Vec3[] z = new Vec3[14];
         for (int k = 0; k < z.length; k++) {
            double q = t * 0.16 - k * 0.17 + i * Math.PI;
            z[k] = auSol(c, 0.72, q, 0.85 + 0.35 * Math.sin(q + i * 2.0));
         }

         p.ligne(z, 0.12, 0xC00418, 0.85 * f, null, 0.0, 0.02);
         p.ligne(z, 0.035, 0xFF90A0, 0.8 * f, null, 0.0, 0.01);
      }

      p.arc(c.add(0.0, 0.05, 0.0), 0.8 + 0.12 * bat, 0.12, 0xC00418, (0.4 + 0.3 * bat) * f);
   }
}
