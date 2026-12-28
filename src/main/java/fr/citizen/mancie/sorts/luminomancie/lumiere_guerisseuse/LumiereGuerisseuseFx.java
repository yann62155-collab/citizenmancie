package fr.citizen.mancie.sorts.luminomancie.lumiere_guerisseuse;

import static fr.citizen.mancie.client.fx.Pinceau.auSol;

import fr.citizen.mancie.client.fx.Animation;
import fr.citizen.mancie.client.fx.Cercles;
import fr.citizen.mancie.client.fx.Fx;
import fr.citizen.mancie.client.fx.Pinceau;
import fr.citizen.mancie.network.SpellVisualPayload;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.phys.Vec3;

/** Rayon du ciel, onde dorée jusqu'à 5 blocs. */
@Animation("lumiere_guerisseuse")
public final class LumiereGuerisseuseFx extends Fx {
   private static final int[] ONDE = {0xFFD060, 0xFFF2C0};

   public LumiereGuerisseuseFx(SpellVisualPayload p) {
      super(p);
   }

   @Override
   public boolean tick() {
      int a = this.age;
      Vec3 o = this.origin;
      if (a >= 3 && a <= 13) {
         this.crete(o, 5.0 * sortir((a - 3) / 10.0), this.n(14), ONDE, 0.18, 12, 0.03, 0.0);
      }

      if (a > 2 && a < 32) {
         for (int i = 0; i < this.n(2); i++) {
            this.rise(auSol(o, 0.3 + this.alea() * 0.7, this.angle(), this.alea()), this.alea() < 0.5 ? 0xFFD060 : 0xFFF2C0, 0.12, 0.04);
         }

         this.spark(auSol(o, this.alea() * 4.5, this.angle(), 0.6 + this.alea() * 1.2), 0xFFE8A0, 0.1, 24);
      }

      if (a > 6 && a < 30 && a % 6 == 0) {
         this.un(ParticleTypes.HEART, auSol(this.caster(), 0.6, this.angle(), 1.7 + this.alea() * 0.4));
      }

      if (a > 5 && a < 28 && a % 3 == 0) {
         this.un(ParticleTypes.HAPPY_VILLAGER, auSol(o, 1.0 + this.alea() * 3.5, this.angle(), 0.4 + this.alea()));
      }

      return a < 48;
   }

   @Override
   public void dessiner(Pinceau p, double t) {
      Vec3 o = this.sol();
      double f = enveloppe(t, 4.0, 26.0, 40.0);
      Vec3 h = o.add(0.0, 9.0, 0.0);
      Vec3 b = o.add(0.0, 9.0 * (1.0 - sortir(t / 4.0)), 0.0);
      Cercles.soleil(p, o, t, 0.85 * enveloppe(t, 3.0, 26.0, 40.0));
      if (f > 0.0) {
         p.trait(b, h, 0.95, 0xFFB830, 0.45 * f, 0.0, 1.3);
         p.trait(b, h, 0.4, 0xFFF2C0, 0.5 * f, 0.0, 0.6);
         p.mur(o, 0.95, 2.4, 0xFFD060, 0.35 * f, 32);
      }

      this.vague(p, o, t - 3.0, 0.22);
      this.vague(p, o, t - 7.0, 0.12);
   }

   private void vague(Pinceau p, Vec3 o, double l, double w) {
      if (l > 0.0 && l < 14.0) {
         double r = 5.0 * sortir(l / 10.0);
         double g = 1.0 - l / 14.0;
         p.arc(o, r, w, 0xFFC040, 0.9 * g);
         p.arc(o, r, w * 0.35, 0xFFF8E0, g);
         p.mur(o, r, 0.5, 0xFFD060, 0.35 * g);
      }
   }
}
