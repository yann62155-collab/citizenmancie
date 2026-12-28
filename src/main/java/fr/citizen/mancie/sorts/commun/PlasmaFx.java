package fr.citizen.mancie.sorts.commun;

import static fr.citizen.mancie.client.fx.Pinceau.TAU;

import fr.citizen.mancie.client.fx.Cercles;
import fr.citizen.mancie.client.fx.Fx;
import fr.citizen.mancie.client.fx.Pinceau;
import fr.citizen.mancie.network.SpellVisualPayload;
import fr.citizen.mancie.spell.SpellTiming;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.phys.Vec3;

/**
 * Boule de plasma, commune au Tir et à la Salve : aspiration, boule dense, implosion puis arcs électriques.
 * k : échelle ; cote : -1, 0 ou 1, côté vers lequel la trajectoire se courbe.
 */
public abstract class PlasmaFx extends Fx {
   private final double k;
   private final int cote;
   private final boolean cercle;
   private Vec3 de;
   private int vol = 2;
   private List<Vec3[]> arcs = List.of();

   public PlasmaFx(SpellVisualPayload p, double k, int cote, boolean cercle) {
      super(p);
      this.k = k;
      this.cote = cote;
      this.cercle = cercle;
   }

   private Vec3 ou(double l) {
      double f = Math.clamp(l / this.vol, 0.0, 1.0);
      return this.de.lerp(this.end, f).add(this.up.scale(Math.sin(f * Math.PI) * this.cote * 0.7));
   }

   @Override
   public boolean tick() {
      Vec3 bouche = this.mouth();
      if (this.age == 0) {
         this.vol = Plasma.vol(this.end.distanceTo(bouche));
      }

      if (this.age <= SpellTiming.PREPARATION) {
         this.de = bouche.add(this.right.scale(this.cote * 0.3));
      }

      aspirer(this, bouche);
      int l = this.age - SpellTiming.PREPARATION;
      if (l >= 0) {
         this.bille(l);
      }

      return l < this.vol + 24;
   }

   private void bille(int l) {
      Vec3 e = this.end;
      double k = this.k;
      if (l == 0) {
         for (int i = 0; i < 12; i++) {
            double q = TAU * i / 12.0;
            this.glow(this.at(this.de, q, 0.12), 0x8A4DFF, 0.16 * k, 0.85, 7, this.at(Vec3.ZERO, q, 0.05));
         }
      }

      if (l > 0 && l <= this.vol) {
         Vec3 h = this.ou(l);
         Vec3 p = this.ou(l - 1);
         this.chemin(p, h, 0.3, (q, f) -> this.glow(q.add(this.jit(0.1)), 0x7A38FF, 0.24 * k, 0.75, 9));
         this.chemin(p, h, 0.3 / k, (q, f) -> {
            double s = (l + f) * 2.4;
            this.glow(this.at(q, s, 0.32 * k), 0x3AA8FF, 0.1, 0.9, 11);
            this.glow(this.at(q, s + Math.PI, 0.32 * k), 0x9A60FF, 0.1, 0.9, 11);
         });
      }

      if (l == this.vol) {
         this.glow(e, 0xF0E8FF, k, 0.95, 5);
         this.gerbe(e, this.n(24.0 * k), 0x7A38FF, 0.3 * k, 0.085 * k, 13);
         this.gerbe(e, this.n(14.0 * k), 0x3AA8FF, 0.2 * k, 0.13 * k, 11);
         this.gerbe(e, this.n(12.0 * k), 0x4010B0, 0.45 * k, 0.04, 18);
         for (int i = 0; i < 10.0 * k; i++) {
            this.un(ParticleTypes.REVERSE_PORTAL, e.add(this.jit(0.6)), this.dir3().scale(0.06));
         }
      }

      if (l < this.vol || l >= this.vol + 9) {
         this.arcs = List.of();
      } else if ((l - this.vol) % 2 == 0) {
         this.arcs = new ArrayList<>();
         for (int i = 0; i < Math.round(6.0 * k); i++) {
            this.arcs.add(this.eclair(e, e.add(this.dir3().scale((0.9 + this.alea() * 1.1) * k)), 6, 0.13 * k, false));
         }
      }

      if (l > this.vol && l < this.vol + 18 && this.alea() < 0.7 * k) {
         this.rise(e.add(this.jit(1.4)), this.alea() < 0.5 ? 0x3AA8FF : 0x8A4DFF, 0.09, 0.015);
      }
   }

   @Override
   public void dessiner(Pinceau p, double t) {
      if (this.cercle) {
         Cercles.lune(p, this.sol(), t, 0.75 * enveloppe(t, 2.0, 8.0, 17.0));
      }

      double l = t - SpellTiming.PREPARATION;
      if (l >= 0.0) {
         double k = this.k;
         if (l < this.vol + 2) {
            Vec3 h = this.ou(l);
            Vec3 q = this.ou(l - 1.6);
            if (h.distanceTo(q) > 0.05) {
               p.trait(h, q, 0.26 * k, 0x6A28FF, 0.75, 0.0, 0.05);
               p.trait(h, q, 0.08 * k, 0xD8CCFF, 0.9, 0.0, 0.01);
            }

            if (l <= this.vol) {
               p.disque(h, 0.75 * k, 0x6A28FF, 0.85);
               p.disque(h, 0.3 * k, 0xF0E8FF, 1.0);
            }
         }

         this.onde(p, this.end, l - this.vol, 8.0, 2.3 * k, 0.24 * k, 0x7A38FF, 0.95);
         this.ondeAuSol(p, this.end, l - this.vol - 1.0, 8.0, 2.0 * k, 0.13 * k, 0x3AA8FF, 0.9);
         foudre(p, this.arcs, 0x5A40FF, 0xE0F0FF, Math.max(0.0, 1.0 - (l - this.vol) / 9.0), 0.75);
      }
   }

   private static void aspirer(Fx fx, Vec3 de) {
      int a = fx.age;
      if (a < 2) {
         fx.aspire(de, fx.n(7), 0x8A4DFF, 0.9, 4);
         fx.aspire(de, fx.n(4), 0x3AA8FF, 0.7, 4);
      }

      if (a < 3) {
         fx.glow(de, 0x8A4DFF, 0.2 + a * 0.1, 0.7, 3);
      }
   }
}
