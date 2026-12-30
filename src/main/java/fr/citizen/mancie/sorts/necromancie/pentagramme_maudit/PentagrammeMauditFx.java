package fr.citizen.mancie.sorts.necromancie.pentagramme_maudit;

import static fr.citizen.mancie.client.fx.Pinceau.SOL;
import static fr.citizen.mancie.client.fx.Pinceau.TAU;
import static fr.citizen.mancie.client.fx.Pinceau.auSol;
import static fr.citizen.mancie.sorts.necromancie.NecroDessin.*;

import fr.citizen.mancie.client.fx.Animation;
import fr.citizen.mancie.client.fx.Fx;
import fr.citizen.mancie.client.fx.Pinceau;
import fr.citizen.mancie.client.fx.Scene;
import fr.citizen.mancie.network.SpellVisualPayload;
import fr.citizen.mancie.sorts.necromancie.NecroDessin;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.phys.Vec3;

/** Pentagramme qui se trace sous le lanceur ; à chaque frappe, ses pointes lancent des os et des flammes vertes. */
@Animation("pentagramme_maudit")
public final class PentagrammeMauditFx extends Fx {
   private static final double R = PentagrammeMaudit.RAYON;
   private static final int[] F = PentagrammeMaudit.FRAPPES;
   private static final int FIN = F[2] + 18;

   public PentagrammeMauditFx(SpellVisualPayload p) {
      super(p);
   }

   @Override
   public boolean tick() {
      int a = this.age;
      if (a < F[0]) {
         this.crete(this.sol(), R * sortir(a / 12.0), 6, new int[]{VERT, SOMBRE}, 0.22, 14, 0.04);
      }

      for (int f : F) {
         if (a == f) {
            for (int k = 0; k < 5; k++) {
               Vec3 b = NecroDessin.pointe(this.sol(), R, k, a * 0.004);
               this.gerbe(b.add(0.0, 0.3, 0.0), 14, VERT, 0.3, 0.35, 14, 1.0);
               this.gerbe(b.add(0.0, 0.2, 0.0), 6, OS, 0.15, 0.25, 10, 0.6);
            }

            this.gerbe(this.sol().add(0.0, 0.3, 0.0), 30, SOMBRE, 0.4, 0.4, 18, 0.3);
            this.un(ParticleTypes.SCULK_SOUL, this.sol().add(0.0, 0.4, 0.0));
         }
      }

      if (a < FIN - 6 && this.alea() < 0.7) {
         this.rise(auSol(this.sol(), R * Math.sqrt(this.alea()), this.angle(), 0.1), this.alea() < 0.6 ? VERT : VIOLET, 0.18, 0.08);
      }

      return a < FIN;
   }

   @Override
   public void dessiner(Pinceau p, double t) {
      Vec3 o = this.sol();
      double a = enveloppe(t, 3.0, FIN - 10, FIN);
      double eclat = 0.0;
      for (int f : F) {
         eclat = Math.max(eclat, enveloppe(t - f, 1.0, 2.0, 7.0));
      }

      NecroDessin.pentagramme(p, o, R, t, sortir(t / F[0]), a, 1.0 + 0.4 * eclat);
      p.disque(o.add(0.0, 0.05, 0.0), R * 0.9, SOMBRE, 0.25 * a);
      for (int f : F) {
         this.ondeAuSol(p, o, t - f, 10.0, R + 1.0, 0.4, VERT, 0.9);
         double l = t - f;
         if (l >= 0.0 && l < 12.0) {
            double g = sortir(l / 3.0) * (l > 6.0 ? Math.max(0.0, 1.0 - (l - 6.0) / 6.0) : 1.0);
            for (int k = 0; k < 5; k++) {
               Vec3 b = NecroDessin.pointe(o, R, k, t * 0.004);
               Scene.pic(p, b, SOL, 2.2 * g, 0.35, OS, 0x8A8270, PALE, 0.95, 0.3);
               p.os(b, b.add(0.0, 6.0 * g, 0.0), 0.35, 0.05, VERT, 0.5 * g);
            }

            for (int k = 0; k < 8; k++) {
               Vec3 b = auSol(o, R * 0.55, TAU * k / 8.0 + f, 0.0);
               Scene.pic(p, b, SOL, 1.2 * g, 0.22, OS, 0x8A8270, PALE, 0.9, 0.3);
            }
         }
      }
   }
}
