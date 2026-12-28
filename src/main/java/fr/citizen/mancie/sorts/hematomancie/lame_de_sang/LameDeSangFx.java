package fr.citizen.mancie.sorts.hematomancie.lame_de_sang;

import fr.citizen.mancie.client.fx.Animation;
import fr.citizen.mancie.client.fx.Cercles;
import fr.citizen.mancie.client.fx.Fx;
import fr.citizen.mancie.client.fx.Pinceau;
import fr.citizen.mancie.network.SpellVisualPayload;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.phys.Vec3;

/** Un croissant tranchant, puis une entaille en croix. */
@Animation("lame_de_sang")
public final class LameDeSangFx extends Fx {
   private static final double[] TRAINEE = {1.0, 0.4, 0.22, 0.1};
   private int vol = 4;

   public LameDeSangFx(SpellVisualPayload p) {
      super(p);
   }

   @Override
   public boolean tick() {
      int a = this.age;
      Vec3 de = this.hand();
      Vec3 e = this.end;
      if (a == 0) {
         this.vol = LameDeSang.vol(e.distanceTo(de));
      }

      int vol = this.vol;
      if (a > 0 && a <= vol) {
         Vec3 h = this.tete(a, de, vol);
         Vec3 p = this.tete(a - 1, de, vol);
         this.chemin(p, h, 0.3, (q, f) -> {
            double s = (this.alea() - 0.5) * 2.0;
            Vec3 b = q.add(this.right.scale(s)).add(this.up.scale(s * 0.45));
            this.glow(b, this.alea() < 0.4 ? 0xFF3050 : 0xA00414, 0.15, 0.9, 9, new Vec3(0.0, -0.012, 0.0));
         });
         this.chemin(p, h, 0.8, (q, f) -> this.un(SANG, q.add(this.jit(0.9))));
      }

      if (a == vol) {
         this.gerbe(e, this.n(24), 0xD00820, 0.26, 0.1, 12);
         this.gerbe(e, this.n(10), 0xFF5068, 0.14, 0.15, 10);
         for (int i = 0; i < 18; i++) {
            this.un(SANG, e.add(this.jit(0.9)));
         }

         for (int i = 0; i < 5; i++) {
            this.un(ParticleTypes.DAMAGE_INDICATOR, e.add(this.jit(0.6)));
         }
      }

      if (a > vol && a < vol + 12 && a % 2 != 0) {
         this.un(SANG, e.add(this.jit(0.6)));
      }

      return a < vol + 24;
   }

   @Override
   public void dessiner(Pinceau p, double t) {
      Vec3 de = this.hand();
      Vec3 e = this.end;
      Vec3 u = this.right.add(this.up.scale(0.45)).normalize();
      double l = t - this.vol;
      Cercles.sang(p, this.sol(), t, 0.85 * enveloppe(t, 2.0, 9.0, 19.0), 1.0, 4.0);
      if (l <= 0.0) {
         for (int i = 3; i >= 0; i--) {
            double k = t - i * 0.45;
            if (k >= 0.0) {
               Vec3 h = this.tete(k, de, this.vol);
               double r = 0.6 + 0.6 * Math.min(1.0, k / 2.0);
               p.croissant(h, u, this.dir, r, 0.75, 0xD00418, 0.95 * TRAINEE[i]);
               if (i == 0) {
                  p.croissant(h, u, this.dir, r, 0.22, 0xFFB0B8, 1.0);
               }
            }
         }
      }

      this.entaille(p, e, l, 0.7);
      this.entaille(p, e, l - 1.5, -0.7);
      this.onde(p, e, l, 7.0, 1.3, 0.14, 0xB00418, 0.8);
   }

   private void entaille(Pinceau p, Vec3 e, double k, double s) {
      if (k > 0.0 && k < 10.0) {
         double f = 1.0 - k / 10.0;
         Vec3 x = this.right.scale(Math.cos(s)).add(this.up.scale(Math.sin(s))).scale(1.7 * sortir(k / 3.0));
         for (int c = -1; c <= 1; c += 2) {
            p.trait(e, e.add(x.scale(c)), 0.22 * f, 0xE00820, f, 0.0, 0.01);
            p.trait(e, e.add(x.scale(c)), 0.07 * f, 0xFFD0D4, f, 0.0, 0.005);
         }
      }
   }
}
