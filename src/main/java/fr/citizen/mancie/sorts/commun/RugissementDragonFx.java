package fr.citizen.mancie.sorts.commun;

import static fr.citizen.mancie.client.fx.Pinceau.TAU;
import static fr.citizen.mancie.client.fx.Pinceau.auSol;

import fr.citizen.mancie.client.fx.Cercles;
import fr.citizen.mancie.client.fx.Fx;
import fr.citizen.mancie.client.fx.Pinceau;
import fr.citizen.mancie.network.SpellVisualPayload;
import fr.citizen.mancie.spell.SpellTiming;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.phys.Vec3;

/** Inspiration, cri, trois ondes au sol. Noir : éclairs rampants. Blanc : pics de glace. */
public abstract class RugissementDragonFx extends Fx {
   private static final int CRI = SpellTiming.PREPARATION;
   private final boolean blanc;
   private List<Vec3[]> arcs = List.of();

   protected RugissementDragonFx(SpellVisualPayload p, boolean blanc) {
      super(p);
      this.blanc = blanc;
   }

   @Override
   public boolean tick() {
      int a = this.age;
      int l = a - CRI;
      Vec3 o = this.origin;
      Vec3 m = this.mouth();
      int[] c = this.blanc ? new int[]{0x3A8CFF, 0x90D8FF, 0xE0F6FF} : new int[]{0xD01020, 0xFF6A38, 0xFFD8C8};
      if (a < 2) {
         this.aspire(m, this.n(9), c[0], 1.3, 4);
         this.aspire(m, this.n(4), c[1], 1.0, 4);
      }

      if (l == 0) {
         this.glow(m, c[2], 0.5, 0.9, 4);
         for (int i = 0; i < this.n(16); i++) {
            Vec3 v = this.dir.add(this.dir3().scale(0.5)).normalize();
            this.glow(m, i % 3 != 0 ? c[0] : c[1], 0.22, 0.85, 12, v.scale(0.06 + this.alea() * 0.08));
         }
      }

      for (int w = 0; w < 3; w++) {
         int k = l - w * 5;
         if (k >= 0 && k <= 9) {
            double r = RugissementDragon.front(k);
            this.crete(o, r, this.n(10.0 + r * 3.5), new int[]{c[1], c[0], c[0], c[0]}, 0.2, 9, 0.027);
            if (k > 1 && k % 2 == 0) {
               for (int i = 0; i < 9; i++) {
                  Vec3 v = new Vec3(0.0, (this.blanc ? 0.12 : 0.05) + this.alea() * 0.05, 0.0);
                  this.un(this.blanc ? ParticleTypes.SNOWFLAKE : ParticleTypes.FLAME, auSol(o, r, this.angle(), 0.05), v);
               }
            }
         }
      }

      if (this.blanc) {
         this.pics(o, l);
      } else {
         this.eclairs(o, l);
      }

      if (l > 8 && l < 26) {
         for (int i = 0; i < 2; i++) {
            this.rise(auSol(o, 1.5 + this.alea() * 6.0, this.angle()), this.alea() < 0.7 ? c[0] : c[1], 0.1, 0.02);
         }
      }

      return a < 38;
   }

   private void pics(Vec3 o, int l) {
      if (l == 1) {
         this.pousser(o, 2.6, 8, 0.8);
      } else if (l == 3) {
         this.pousser(o, 5.0, 12, 1.1);
      } else if (l == 6) {
         this.pousser(o, 7.3, 16, 1.4);
      }
   }

   private void eclairs(Vec3 o, int l) {
      if (l < 0 || l >= 16) {
         this.arcs = List.of();
      } else {
         if (l % 2 == 0) {
            double r = RugissementDragon.front(Math.min(9, l + 2));
            this.arcs = this.rampants(o, 6, Math.max(0.6, r - 4.5), r);
         }

         for (Vec3[] z : this.arcs) {
            if (this.alea() < 0.5) {
               this.un(ParticleTypes.ELECTRIC_SPARK, z[z.length - 1], new Vec3(this.gauss() * 0.3, 0.3, this.gauss() * 0.3));
            }
         }
      }
   }

   @Override
   public void dessiner(Pinceau p, double t) {
      Vec3 o = this.sol();
      Vec3 m = this.mouth();
      int[] c = this.blanc ? new int[]{0x1850D0, 0x58B8FF, 0xE0F6FF, 0x3A8CFF} : new int[]{0xB00818, 0xFF4030, 0xFFC0A8, 0xE01828};
      Cercles.dragon(this.blanc, p, o, t, 0.8 * enveloppe(t, 2.0, 12.0, 22.0));
      this.dessinerGlaces(p, t);
      for (int w = 0; w < 3; w++) {
         double l = t - CRI - w * 5;
         if (l >= 0.0 && l <= 10.0) {
            double r = RugissementDragon.front(l);
            double f = 1.0 - l / 10.0;
            p.arc(o, r, 0.5 * f + 0.1, c[0], 0.7 * f);
            p.arc(o.add(0.0, 0.01, 0.0), r, 0.12, w != 0 ? c[1] : c[2], 0.95 * f);
         }
      }

      for (int i = 0; i < 4; i++) {
         double l = t - CRI - i * 1.6;
         if (l > 0.0 && l < 7.0) {
            p.arc(m.add(this.dir.scale(0.2 + l * 0.42)), 0.12 + l * 0.17, 0.07, i % 2 != 0 ? c[1] : c[3], 0.8 * (1.0 - l / 7.0), 0.0, TAU, this.right, this.up);
         }
      }

      foudre(p, this.arcs, 0xFF1028, 0xFFE0D8, Math.max(0.0, 1.0 - (t - CRI) / 18.0), 1.0);
   }
}
