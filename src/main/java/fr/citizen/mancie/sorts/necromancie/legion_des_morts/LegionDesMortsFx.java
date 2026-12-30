package fr.citizen.mancie.sorts.necromancie.legion_des_morts;

import static fr.citizen.mancie.sorts.necromancie.NecroDessin.*;

import fr.citizen.mancie.client.fx.Animation;
import fr.citizen.mancie.client.fx.Fx;
import fr.citizen.mancie.client.fx.Pinceau;
import fr.citizen.mancie.network.SpellVisualPayload;
import fr.citizen.mancie.sorts.necromancie.NecroDessin;
import fr.citizen.mancie.sorts.necromancie.Tombes;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.phys.Vec3;

/** Sceau à dix tombes ; de chacune monte une colonne d'âmes, puis un mort sort de terre. */
@Animation("legion_des_morts")
public final class LegionDesMortsFx extends Fx {
   private static final double[] R = LegionDesMorts.RAYONS;
   private static final int[] N = LegionDesMorts.TOMBES;
   private static final int FIN = LegionDesMorts.SORTIE + LegionDesMorts.PAS * N[0] + 26;

   public LegionDesMortsFx(SpellVisualPayload p) {
      super(p);
   }

   private Vec3 tombe(int i) {
      return this.sousSol(Tombes.tombe(this.sol(), R, N, i));
   }

   private int sortie(int i) {
      return LegionDesMorts.SORTIE + LegionDesMorts.PAS * i;
   }

   @Override
   public boolean tick() {
      int a = this.age;
      if (a < 18) {
         this.crete(this.sol(), R[0] * sortir(a / 14.0), 6, new int[]{VERT, SOMBRE, PALE}, 0.22, 16, 0.05);
         this.aspire(this.chest(), 3, VERT, 3.0, 10);
      }

      for (int i = 0; i < N[0]; i++) {
         Vec3 t = this.tombe(i);
         int s = this.sortie(i);
         if (a > s - 14 && a < s) {
            this.rise(t.add(this.jit(0.6)), this.alea() < 0.5 ? VERT : PALE, 0.18, 0.12);
            if (this.alea() < 0.3) {
               this.un(ParticleTypes.SOUL, t.add(0.0, 0.2, 0.0), new Vec3(0.0, 0.08, 0.0));
            }
         } else if (a == s) {
            this.gerbe(t.add(0.0, 0.4, 0.0), 24, VERT, 0.3, 0.3, 16, 0.6);
            this.gerbe(t.add(0.0, 0.2, 0.0), 12, OS, 0.16, 0.22, 12, 0.3);
            this.un(ParticleTypes.SCULK_SOUL, t.add(0.0, 0.5, 0.0));
         }
      }

      return a < FIN;
   }

   @Override
   public void dessiner(Pinceau p, double t) {
      double a = enveloppe(t, 4.0, FIN - 18, FIN);
      NecroDessin.sceau(p, this.sol(), R, N, t, a);
      for (int i = 0; i < N[0]; i++) {
         double f = (t - this.sortie(i) + 14.0) / 30.0;
         NecroDessin.colonne(p, this.tombe(i), f, 3.2, a);
         this.ondeAuSol(p, this.tombe(i), t - this.sortie(i), 12.0, 1.8, 0.2, VERT, 0.9);
      }
   }
}
