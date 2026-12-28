package fr.citizen.mancie.sorts.luminomancie.revelation;

import static fr.citizen.mancie.client.fx.Pinceau.TAU;

import fr.citizen.mancie.client.fx.Animation;
import fr.citizen.mancie.client.fx.Cercles;
import fr.citizen.mancie.client.fx.Fx;
import fr.citizen.mancie.client.fx.Pinceau;
import fr.citizen.mancie.network.SpellVisualPayload;
import net.minecraft.world.phys.Vec3;

/** Un oeil s'ouvre, une onde balaie 24 blocs. */
@Animation("revelation")
public final class RevelationFx extends Fx {
   private static final int[] ONDE = {0x80E8FF, 0xFFE090};

   public RevelationFx(SpellVisualPayload p) {
      super(p);
   }

   @Override
   public boolean tick() {
      int a = this.age;
      if (a > 4 && a <= 26 && a % 2 == 0) {
         double r = (a - 4) * 24.0 / 22.0;
         this.crete(this.origin, r, this.n(10.0 + r), ONDE, 0.22, 14, 0.03, 0.0);
      }

      if (a > 4 && a < 44 && a % 2 == 0) {
         this.spark(this.caster().add(0.0, 3.1, 0.0).add(this.jit(1.2)), 0xC0F4FF, 0.09, 18);
      }

      return a < 54;
   }

   @Override
   public void dessiner(Pinceau p, double t) {
      Vec3 o = this.sol();
      Cercles.soleil(p, o, t, 0.85 * enveloppe(t, 3.0, 30.0, 46.0));
      vague(p, o, t - 4.0, 0x40C8FF, 0xE0FAFF);
      vague(p, o, t - 9.0, 0xFFB830, 0xFFF2C0);
      double ouv = sortir(t / 7.0) * (t > 40.0 ? Math.max(0.0, 1.0 - (t - 40.0) / 6.0) : 1.0);
      if (ouv > 0.0) {
         this.oeil(p, t, ouv);
      }
   }

   private static void vague(Pinceau p, Vec3 o, double l, int c1, int c2) {
      if (l > 0.0 && l < 24.0) {
         double r = l * 24.0 / 22.0;
         double f = Math.min(1.0, (24.0 - l) / 8.0);
         p.arc(o, r, 0.45, c1, 0.6 * f);
         p.arc(o, r, 0.12, c2, 0.9 * f);
         p.mur(o, r, 1.3, c1, 0.4 * f, 90);
      }
   }

   private void oeil(Pinceau p, double t, double ouv) {
      Vec3 c = this.corps().add(0.0, 3.1, 0.0);
      Vec3[] axes = p.axes(c);
      Vec3 x = axes[0];
      Vec3 y = axes[1];
      double h = 0.62 * ouv * (t % 26.0 > 23.0 ? 0.25 : 1.0);
      for (int s = -1; s <= 1; s += 2) {
         Vec3[] z = new Vec3[21];
         for (int i = 0; i < z.length; i++) {
            double k = i / 10.0 - 1.0;
            z[i] = c.add(x.scale(k * 1.15)).add(y.scale(s * h * (1.0 - k * k)));
         }

         p.ligne(z, 0.12, 0x40C8FF, 0.8, null);
         p.ligne(z, 0.035, 0xE8FCFF, 1.0, null);
      }

      double r = Math.min(0.42, h * 0.85);
      p.disque(c, r * 1.9, 0x2090D0, 0.6);
      p.arc(c, r, 0.07, 0xFFC850, 0.95, 0.0, TAU, x, y);
      p.disque(c, r * 0.55, 0xFFFFFF, 1.0);
      for (int i = 0; i < 7; i++) {
         double k = (i - 3) / 3.6;
         Vec3 b = c.add(x.scale(k * 1.15)).add(y.scale(h * (1.0 - k * k) + 0.1));
         p.trait(b, b.add(x.scale(k * 0.18)).add(y.scale(0.26 * ouv)), 0.045, 0xFFC850, 0.9 * ouv, 0.0, 0.01);
      }
   }
}
