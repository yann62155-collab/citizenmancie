package fr.citizen.mancie.sorts.hematomancie.drain_de_sang;

import static fr.citizen.mancie.client.fx.Pinceau.TAU;

import fr.citizen.mancie.client.fx.Animation;
import fr.citizen.mancie.client.fx.Cercles;
import fr.citizen.mancie.client.fx.Fx;
import fr.citizen.mancie.client.fx.Pinceau;
import fr.citizen.mancie.network.SpellVisualPayload;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.phys.Vec3;

/** Des filets relient la cible au lanceur, qui les absorbe. */
@Animation("drain_de_sang")
public final class DrainDeSangFx extends Fx {
   public DrainDeSangFx(SpellVisualPayload p) {
      super(p);
   }

   @Override
   public boolean tick() {
      int a = this.age;
      Vec3 e = this.end;
      Vec3 to = this.chest();
      if (a == 0) {
         this.gerbe(e, this.n(12), 0xD00820, 0.24, 0.05, 12);
         for (int i = 0; i < 4; i++) {
            this.un(ParticleTypes.DAMAGE_INDICATOR, e.add(this.jit(0.6)));
         }

         for (int i = 0; i < 12; i++) {
            this.un(SANG, e.add(this.jit(0.7)));
         }
      }

      if (a < 18) {
         Vec3 v = to.subtract(e).scale(1.0 / 24.0);
         for (int i = 0; i < this.n(3); i++) {
            this.glow(e.add(this.jit(0.5)), i % 2 != 0 ? 0xFF3050 : 0xB00418, 0.2, 0.9, 13, v);
         }

         this.un(SANG, e.lerp(to, this.alea()).add(this.jit(0.3)));
      }

      if (a > 6 && a < 24) {
         this.aspire(to, this.n(2), 0xFF3050, 0.9, 5);
      }

      if (a == 22) {
         this.gerbe(to, this.n(14), 0xFF3050, 0.18, 0.04, 14, 0.5);
      }

      return a < 38;
   }

   private Vec3 filet(Vec3 to, double s, int i, double t) {
      return this.at(this.end.lerp(to, s), s * 7.0 + i * TAU / 3.0 - t * 0.45, Math.sin(Math.PI * s) * 0.38);
   }

   @Override
   public void dessiner(Pinceau p, double t) {
      Cercles.sang(p, this.sol(), t, 0.85 * enveloppe(t, 2.0, 20.0, 32.0));
      double s1 = Math.min(1.0, t / 7.0);
      double s0 = Math.clamp((t - 16.0) / 7.0, 0.0, 1.0);
      Vec3 to = this.corps().add(0.0, 1.2, 0.0);
      if (s0 < s1) {
         for (int i = 0; i < 3; i++) {
            Vec3[] z = new Vec3[29];
            for (int k = 0; k < z.length; k++) {
               z[k] = this.filet(to, s0 + (s1 - s0) * k / 28.0, i, t);
            }

            p.ligne(z, 0.13, i != 0 ? 0xB00418 : 0xFF1838, 0.75, null, 0.75, 0.08);
            p.ligne(z, 0.035, 0xFF90A0, 0.9, null, 0.9, 0.025);
            for (int k = 0; k < 4; k++) {
               double s = (t * 0.11 + k / 4.0 + i / 12.0) % 1.0;
               if (s > s0 && s < s1) {
                  p.disque(this.filet(to, s, i, t), 0.22, 0xFF2040, 0.95);
               }
            }
         }
      }

      if (t > 6.0) {
         double f = enveloppe(t - 6.0, 3.0, 17.0, 24.0);
         p.disque(to, 0.5 + 0.1 * Math.sin(t * 1.4), 0xD00820, 0.75 * f);
         p.disque(to, 0.2, 0xFFB0B8, 0.9 * f);
      }

      this.onde(p, to, t - 22.0, 9.0, 1.2, 0.14, 0xFF3050, 0.9);
   }
}
