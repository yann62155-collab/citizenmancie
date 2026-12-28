package fr.citizen.mancie.sorts.luminomancie.eblouissement;

import fr.citizen.mancie.client.fx.Animation;
import fr.citizen.mancie.client.fx.Cercles;
import fr.citizen.mancie.client.fx.Fx;
import fr.citizen.mancie.client.fx.Pinceau;
import fr.citizen.mancie.network.SpellVisualPayload;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.phys.Vec3;

/** Un point de lumière, puis des rayons aveuglants. */
@Animation("eblouissement")
public final class EblouissementFx extends Fx {
   private record Rayon(Vec3 d, double l, double w, int retard) {
   }

   private final List<Rayon> rayons = new ArrayList<>();

   public EblouissementFx(SpellVisualPayload p) {
      super(p);
   }

   @Override
   public boolean tick() {
      int a = this.age;
      Vec3 c = this.chest();
      if (a == 0) {
         for (int i = 0; i < 18; i++) {
            this.rayons.add(new Rayon(this.dir3(0.25), 3.0 + this.alea() * 3.0, 0.08 + this.alea() * 0.16, i % 3));
         }
      }

      if (a < 3) {
         this.aspire(c, this.n(7), 0xFFE8A0, 1.3, 4);
      }

      if (a == Eblouissement.FLASH) {
         this.gerbe(c, this.n(26), 0xFFE8A0, 0.2, 0.17, 12);
         for (int i = 0; i < 12; i++) {
            this.un(ParticleTypes.FIREWORK, c, this.dir3(0.2).scale(0.25));
         }
      }

      if (a > Eblouissement.FLASH && a < 16) {
         for (int i = 0; i < this.n(3); i++) {
            this.spark(c.add(this.dir3(0.3).scale(1.5 + this.alea() * 4.0)), 0xFFF4D0, 0.13, 22);
         }
      }

      return a < 34;
   }

   @Override
   public void dessiner(Pinceau p, double t) {
      Vec3 o = this.sol();
      Vec3 c = this.corps().add(0.0, 1.2, 0.0);
      double l = t - Eblouissement.FLASH;
      Cercles.soleil(p, o, t, 0.85 * enveloppe(t, 3.0, 12.0, 24.0));
      if (l < 0.0) {
         p.disque(c, 0.2 + t * 0.12, 0xFFD060, 0.8);
         return;
      }

      if (l < 8.0) {
         double f = Math.pow(1.0 - l / 8.0, 1.5);
         p.disque(c, 1.2 + l * 0.45, 0xFFD070, 0.9 * f);
         p.disque(c, 0.9, 0xFFFFFF, f);
      }

      for (Rayon r : this.rayons) {
         double k = l - r.retard;
         if (k > 0.0 && k < 10.0) {
            double f = 1.0 - k / 10.0;
            double e = sortir(k / 4.0);
            Vec3 bout = c.add(r.d.scale(r.l * e + 0.4));
            p.trait(c.add(r.d.scale(0.3 + e * f * 0.4 + (1.0 - f) * r.l * 0.6)), bout, r.w, 0xFFC850, 0.8 * f, 0.0, 0.01);
            p.trait(c.add(r.d.scale(0.3)), c.add(r.d.scale(r.l * e * 0.8 + 0.4)), r.w * 0.3, 0xFFFFFF, f, 0.0, 0.005);
         }
      }

      if (l < 12.0) {
         double r = 6.0 * sortir(l / 8.0);
         double f = 1.0 - l / 12.0;
         p.arc(o, r, 0.3, 0xFFC040, 0.7 * f);
         p.arc(o, r, 0.08, 0xFFFFFF, f);
         p.mur(o, r, 1.0, 0xFFE090, 0.35 * f);
      }
   }
}
