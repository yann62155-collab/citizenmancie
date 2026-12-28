package fr.citizen.mancie.sorts.commun;

import static fr.citizen.mancie.client.fx.Pinceau.TAU;
import static fr.citizen.mancie.client.fx.Pinceau.auSol;

import fr.citizen.mancie.client.ClientWings;
import fr.citizen.mancie.client.fx.Cercles;
import fr.citizen.mancie.client.fx.Fx;
import fr.citizen.mancie.client.fx.Pinceau;
import fr.citizen.mancie.network.SpellVisualPayload;
import fr.citizen.mancie.spell.BloodWings;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Images des ailes de dragon au sol et autour du corps. Les ailes elles-mêmes sont dessinées par BloodWingsRenderer. */
public final class AilesDragonFx {
   private AilesDragonFx() {
   }

   /** Souffle de l'ouverture et de l'envol : anneaux au sol. Les ailes elles-mêmes sont dessinées par BloodWingsRenderer. */
   public abstract static class Envol extends Fx {
      final boolean blanc;

      protected Envol(SpellVisualPayload p, boolean blanc) {
         super(p);
         this.blanc = blanc;
      }

      @Override
      public boolean tick() {
         int a = this.age;
         Vec3 o = this.origin;
         int c1 = this.blanc ? 0x58B8FF : 0xD01020;
         int c2 = this.blanc ? 0xE0F6FF : 0xFF6A38;
         if (a == 0) {
            this.gerbe(o.add(0.0, 0.3, 0.0), this.n(24), c1, 0.28, 0.08, 14, 0.2);
            for (int i = 0; i < 16; i++) {
               double q = TAU * i / 16.0;
               this.un(ParticleTypes.CLOUD, auSol(o, 0.6, q), auSol(Vec3.ZERO, 0.22, q, 0.02));
            }
         }

         if (a < 6) {
            this.crete(o, 0.8 + a * 0.7, this.n(14), new int[]{c1, c2}, 0.22, 10, 0.03);
         }

         return a < 25;
      }

      @Override
      public void dessiner(Pinceau p, double t) {
         Vec3 o = this.sol();
         int m = this.blanc ? 0x2070E8 : 0xA80814;
         int clair = this.blanc ? 0xC8ECFF : 0xFF5040;
         Cercles.dragon(this.blanc, p, o, t, 0.85 * enveloppe(t, 2.0, 12.0, 24.0));
         for (int d = 0; d <= 3; d += 3) {
            double l = t - d;
            if (l > 0.0 && l < 11.0) {
               double r = 0.5 + 4.5 * sortir(l / 9.0);
               double g = 1.0 - l / 11.0;
               p.arc(o, r, 0.35 * g + 0.06, m, 0.8 * g);
               p.arc(o, r, 0.09, clair, 0.9 * g);
               p.mur(o, r, 0.7, m, 0.45 * g);
            }
         }
      }
   }

   /** Énergie aspirée au coeur pendant que les ailes enveloppent le corps ; suit le joueur, qui peut bouger. */
   public abstract static class Cocon extends Fx {
      private static final int RESEAU = 4;
      private final boolean blanc;

      protected Cocon(SpellVisualPayload p, boolean blanc) {
         super(p);
         this.blanc = blanc;
      }

      @Override
      public boolean tick() {
         int a = this.age;
         Vec3 pieds = this.caster();
         int c1 = this.blanc ? 0x58B8FF : 0xFF2010;
         int c2 = this.blanc ? 0xE0F6FF : 0xFF8A40;
         if (a == 0) {
            this.crete(pieds.add(0.0, 0.1, 0.0), 1.0, this.n(16), new int[]{c1, c2}, 0.2, 12, 0.02);
         }

         this.aspire(pieds.add(0.0, 1.1, 0.0), 4, a % 2 == 0 ? c2 : c1, 2.6, 7);
         if (a % 2 == 0) {
            this.un(this.blanc ? ParticleTypes.SNOWFLAKE : ParticleTypes.ELECTRIC_SPARK, auSol(pieds, 1.5, this.angle(), 0.1), new Vec3(0.0, 0.08, 0.0));
         }

         // Ailes refermées avant la fin : l'énergie se dissipe.
         return a < BloodWings.COCOON_TICKS && (a < RESEAU || ClientWings.isOpen(this.lanceur()));
      }

      @Override
      public void dessiner(Pinceau p, double t) {
         double k = Math.min(1.0, t / BloodWings.COCOON_TICKS);
         p.disque(this.corps().add(0.0, 1.1, 0.0), 0.3 + 1.3 * k * k + 0.08 * Math.sin(t * 2.0), this.blanc ? 0x4AA8FF : 0xFF2810, 0.25 + 0.6 * k);
      }
   }

   /** Les ailes jaillissent du cocon : éclat, gerbe, puis la même onde au sol que l'envol. */
   public abstract static class Ouverture extends Envol {
      protected Ouverture(SpellVisualPayload p, boolean blanc) {
         super(p, blanc);
      }

      @Override
      public boolean tick() {
         if (this.age == 0) {
            Vec3 coeur = this.caster().add(0.0, 1.1, 0.0);
            this.gerbe(coeur, this.n(34), this.blanc ? 0xE0F6FF : 0xFF8A40, 0.3, 0.2, 14, 0.2);
            for (int i = 0; i < 24; i++) {
               Vec3 d = this.dir3(0.15);
               this.un(this.blanc ? ParticleTypes.SNOWFLAKE : ParticleTypes.ELECTRIC_SPARK, coeur.add(d), d.scale(0.35));
            }
         }

         return super.tick();
      }

      @Override
      public void dessiner(Pinceau p, double t) {
         if (t < 7.0) {
            p.disque(this.corps().add(0.0, 1.1, 0.0), 1.6 + t * 0.5, this.blanc ? 0xC8ECFF : 0xFF5040, 0.85 * (1.0 - t / 7.0));
         }

         super.dessiner(p, t);
      }
   }

   /** Onde de choc d'un atterrissage : front de poussière et de terre, puis cristaux de glace ou éclairs rampants. */
   public abstract static class Choc extends Fx {
      private static final double COURSE = 9.0;
      private final boolean blanc;
      private final double rayon;
      private List<Vec3[]> arcs = List.of();

      protected Choc(SpellVisualPayload p, boolean blanc) {
         super(p);
         this.blanc = blanc;
         this.rayon = Math.clamp(this.end.distanceTo(this.origin), 2.0, 10.0);
      }

      private double front(double t) {
         return 0.5 + (this.rayon - 0.5) * sortir(t / COURSE);
      }

      @Override
      public boolean tick() {
         int a = this.age;
         Vec3 o = this.sol();
         int c1 = this.blanc ? 0x58B8FF : 0xD01020;
         int c2 = this.blanc ? 0xE0F6FF : 0xFF6A38;
         if (a == 0) {
            this.gerbe(o.add(0.0, 0.3, 0.0), this.n(14 + this.rayon * 3.0), c1, 0.3, 0.1, 15, 0.5);
         }

         if (a < 8) {
            double r = this.front(a);
            int n = (int)(8.0 + r * 3.0);
            this.crete(o, r, n, new int[]{c1, c2}, 0.24, 11, 0.05);
            BlockState terre = this.level.getBlockState(BlockPos.containing(this.origin.x, this.origin.y - 0.5, this.origin.z));
            for (int i = 0; i < n; i++) {
               double q = this.angle();
               Vec3 v = auSol(Vec3.ZERO, 0.12, q, 0.0);
               if (i % 3 == 0) {
                  this.un(ParticleTypes.CLOUD, auSol(o, r, q, 0.15), v.add(0.0, 0.03, 0.0));
               }

               if (!terre.isAir()) {
                  this.un(new BlockParticleOption(ParticleTypes.BLOCK, terre), auSol(o, r, q, 0.2), v.add(0.0, 0.25 + this.alea() * 0.2, 0.0));
               }
            }
         }

         if (this.blanc) {
            if (a == 2) {
               this.pousser(o, this.rayon * 0.45, (int)(3.0 + this.rayon), 0.9);
            } else if (a == 5) {
               this.pousser(o, this.rayon * 0.85, (int)(4.0 + this.rayon * 1.8), 0.7 + this.rayon * 0.08);
            }
         } else if (a < 14 && a % 3 == 0) {
            this.arcs = this.rampants(o, (int)(4.0 + this.rayon * 0.7), 0.4, this.front(a));
         }

         return a < 30;
      }

      @Override
      public void dessiner(Pinceau p, double t) {
         Vec3 o = this.sol();
         int m = this.blanc ? 0x2070E8 : 0xA80814;
         int clair = this.blanc ? 0xC8ECFF : 0xFF5040;
         Cercles.dragon(this.blanc, p, o, t, 0.8 * enveloppe(t, 2.0, 14.0, 28.0));
         for (int d = 0; d <= 4; d += 4) {
            double l = t - d;
            if (l > 0.0 && l < 14.0) {
               double r = this.front(l);
               double g = 1.0 - l / 14.0;
               p.arc(o, r, 0.5 * g + 0.08, m, 0.85 * g);
               p.arc(o, r, 0.1, clair, 0.95 * g);
               p.mur(o, r, (d == 0 ? 1.3 : 0.6) * g + 0.2, m, 0.55 * g);
            }
         }

         if (this.blanc) {
            this.dessinerGlaces(p, t);
         } else {
            foudre(p, this.arcs, 0xFF1028, 0xFFE0D8, Math.max(0.0, 1.0 - t / 20.0), 1.1);
         }
      }
   }
}
