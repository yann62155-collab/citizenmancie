package fr.citizen.mancie.sorts.pyromancie.embrasement;

import static fr.citizen.mancie.client.fx.Pinceau.auSol;

import fr.citizen.mancie.client.fx.Animation;
import fr.citizen.mancie.client.fx.Cercles;
import fr.citizen.mancie.client.fx.Fx;
import fr.citizen.mancie.client.fx.Pinceau;
import fr.citizen.mancie.network.SpellVisualPayload;
import fr.citizen.mancie.spell.SpellTiming;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.phys.Vec3;

/** Appel d'air, puis mur de feu jusqu'à 5 blocs. */
@Animation("embrasement")
public final class EmbrasementFx extends Fx {
   private static final int[] FRONT = {0xFF5008, 0xC82000, 0xFFB030};
   private static final int[] BORD = {0xFF5008, 0xFFA030};

   public EmbrasementFx(SpellVisualPayload p) {
      super(p);
   }

   @Override
   public boolean tick() {
      int a = this.age;
      int l = a - SpellTiming.PREPARATION;
      Vec3 o = this.origin;
      if (a < 2) {
         for (int i = 0; i < this.n(8); i++) {
            double q = this.angle();
            this.glow(auSol(o, 2.4, q, 0.3), 0xFF7A18, 0.18, 0.9, 6, new Vec3(-Math.cos(q) * 0.24, 0.03, -Math.sin(q) * 0.24));
         }
      }

      if (l == 0) {
         this.glow(o.add(0.0, 1.0, 0.0), 0xFFE0A0, 0.9, 0.9, 5);
         this.gerbe(o.add(0.0, 0.8, 0.0), this.n(16), 0xFF6A10, 0.3, 0.08, 12, 0.5);
      }

      if (l >= 0 && l < 8) {
         double r = Embrasement.front(l);
         int n = this.n(8 + r * 3.0);
         this.crete(o, r, n, FRONT, 0.3, 12, 0.05);
         for (int i = 0; i < n * 0.7; i++) {
            this.un(ParticleTypes.FLAME, auSol(o, r, this.angle(), 0.1), new Vec3(0.0, 0.05 + this.alea() * 0.07, 0.0));
         }
      }

      if (l >= 8 && l < 20) {
         for (int i = 0; i < 4; i++) {
            this.un(ParticleTypes.FLAME, auSol(o, 5.0 + this.gauss() * 0.15, this.angle(), 0.05), new Vec3(0.0, 0.04 + this.alea() * 0.05, 0.0));
         }

         this.crete(o, 5.0, 3, BORD, 0.22, 12, 0.04, 0.0);
      }

      if (l > 3 && l < 26) {
         for (int i = 0; i < 2; i++) {
            this.rise(auSol(o, this.alea() * 5.0, this.angle(), 0.1), this.alea() < 0.6 ? 0xFF5008 : 0xFFA030, 0.1, 0.03);
         }
      }

      return a < 42;
   }

   @Override
   public void dessiner(Pinceau p, double t) {
      Vec3 o = this.sol();
      double l = t - SpellTiming.PREPARATION;
      Cercles.feu(p, o, t, 0.8 * enveloppe(t, 2.0, 14.0, 24.0));
      double f = l < 8.0 ? 1.0 : Math.max(0.0, 1.0 - (l - 8.0) / 14.0);
      if (l >= 0.0 && f > 0.0) {
         double r = Embrasement.front(l);
         p.mur(o, r, i -> 2.0 * f * flammes(i, t), 0xE03000, 0.6 * f, 56);
         p.mur(o, r - 0.08, i -> 1.2 * f * flammes(i, t), 0xFF9020, 0.7 * f, 56);
         p.arc(o, r, 0.4, 0xFF5A08, 0.6 * f);
         p.arc(o, r, 0.1, 0xFFE0A0, 0.9 * f);
         if (l < 12.0) {
            p.arc(o, Embrasement.front(Math.max(0.0, l - 3.0)) * 0.9, 0.12, 0xFF7A18, 0.6 * (1.0 - l / 12.0));
         }
      }
   }

   private static double flammes(int i, double t) {
      return 0.55 + 0.3 * Math.sin(i * 2.3 + t * 0.9) + 0.25 * Math.sin(i * 5.1 - t * 1.3);
   }
}
