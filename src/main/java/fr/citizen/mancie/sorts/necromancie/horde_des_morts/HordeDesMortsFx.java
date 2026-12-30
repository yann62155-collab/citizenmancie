package fr.citizen.mancie.sorts.necromancie.horde_des_morts;

import static fr.citizen.mancie.sorts.necromancie.NecroDessin.*;

import fr.citizen.mancie.client.fx.Ambiance;
import fr.citizen.mancie.client.fx.Animation;
import fr.citizen.mancie.client.fx.Fx;
import fr.citizen.mancie.client.fx.Pinceau;
import fr.citizen.mancie.network.SpellVisualPayload;
import fr.citizen.mancie.sorts.necromancie.NecroDessin;
import fr.citizen.mancie.sorts.necromancie.Tombes;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.phys.Vec3;

/** Trois anneaux de tombes ; à chaque vague, la terre tremble et un anneau entier se vide de ses morts. */
@Animation("horde_des_morts")
public final class HordeDesMortsFx extends Fx {
   private static final double[] R = HordeDesMorts.RAYONS;
   private static final int[] N = HordeDesMorts.TOMBES;
   private static final int[] V = HordeDesMorts.VAGUES;
   private static final int FIN = V[2] + 34;

   public HordeDesMortsFx(SpellVisualPayload p) {
      super(p);
   }

   @Override
   public boolean durable() {
      return true;
   }

   private Vec3 tombe(int i) {
      return this.sousSol(Tombes.tombe(this.sol(), R, N, i));
   }

   private int sortie(int i) {
      return V[Tombes.anneau(N, i)] + i % 4;
   }

   @Override
   public boolean tick() {
      int a = this.age;
      if (a < 24) {
         this.crete(this.sol(), R[2] * sortir(a / 20.0), 10, new int[]{VERT, SOMBRE, PALE}, 0.24, 18, 0.05);
         this.aspire(this.chest(), 4, VERT, 4.0, 12);
      }

      for (int v : V) {
         if (a == v) {
            Ambiance.secouer(0.25);
         }
      }

      for (int i = 0; i < HordeDesMorts.TOTAL; i++) {
         int s = this.sortie(i);
         if (a > s - 12 && a < s && this.alea() < 0.6) {
            this.rise(this.tombe(i).add(this.jit(0.6)), this.alea() < 0.5 ? VERT : PALE, 0.18, 0.12);
         } else if (a == s) {
            Vec3 t = this.tombe(i);
            this.gerbe(t.add(0.0, 0.4, 0.0), 18, VERT, 0.3, 0.3, 16, 0.6);
            this.gerbe(t.add(0.0, 0.2, 0.0), 8, OS, 0.16, 0.22, 12, 0.3);
            this.un(ParticleTypes.SOUL, t.add(0.0, 0.4, 0.0), new Vec3(0.0, 0.1, 0.0));
         }
      }

      return a < FIN;
   }

   @Override
   public void dessiner(Pinceau p, double t) {
      double a = enveloppe(t, 4.0, FIN - 18, FIN);
      NecroDessin.sceau(p, this.sol(), R, N, t, a);
      NecroDessin.pentagramme(p, this.sol(), R[0] - 1.2, t, sortir(t / 22.0), a * 0.8, 0.7);
      for (int v : V) {
         this.ondeAuSol(p, this.sol(), t - v, 16.0, R[2] + 2.0, 0.5, VERT, 0.8);
      }

      for (int i = 0; i < HordeDesMorts.TOTAL; i++) {
         NecroDessin.colonne(p, this.tombe(i), (t - this.sortie(i) + 12.0) / 28.0, 2.8, a);
      }
   }
}
