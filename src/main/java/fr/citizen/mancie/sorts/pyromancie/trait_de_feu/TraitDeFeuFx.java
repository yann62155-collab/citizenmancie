package fr.citizen.mancie.sorts.pyromancie.trait_de_feu;

import static fr.citizen.mancie.client.fx.Pinceau.auSol;

import fr.citizen.mancie.client.fx.Animation;
import fr.citizen.mancie.client.fx.Cercles;
import fr.citizen.mancie.client.fx.Fx;
import fr.citizen.mancie.client.fx.Pinceau;
import fr.citizen.mancie.network.SpellVisualPayload;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.phys.Vec3;

/** Jet, comète, éclatement, braises. */
@Animation("trait_de_feu")
public final class TraitDeFeuFx extends Fx {
   private int vol = 4;

   public TraitDeFeuFx(SpellVisualPayload p) {
      super(p);
   }

   @Override
   public boolean tick() {
      int a = this.age;
      Vec3 de = this.hand();
      if (a == 0) {
         this.vol = TraitDeFeu.vol(this.end.distanceTo(de));
         for (int i = 0; i < this.n(9); i++) {
            Vec3 v = this.dir.add(this.dir3().scale(0.45)).normalize();
            this.glow(de, i % 3 != 0 ? 0xFF6A10 : 0xFFC040, 0.2, 0.9, 7, v.scale(0.05 + this.alea() * 0.06));
         }

         for (int i = 0; i < 6; i++) {
            this.un(ParticleTypes.SMALL_FLAME, de, this.dir.add(this.dir3().scale(0.5)).normalize().scale(0.12));
         }
      }

      int vol = this.vol;
      if (a < 8) {
         for (int i = 0; i < 2; i++) {
            this.un(ParticleTypes.SMALL_FLAME, auSol(this.origin, 1.25, this.angle()), new Vec3(0.0, 0.03 + this.alea() * 0.03, 0.0));
         }
      }

      if (a > 0 && a <= vol) {
         Vec3 h = this.tete(a, de, vol);
         Vec3 p = this.tete(a - 1, de, vol);
         this.chemin(p, h, 0.28, (q, f) -> this.glow(q.add(this.jit(0.12)), this.alea() < 0.3 ? 0xFFB030 : 0xFF5008, 0.22, 0.8, 9, this.dir3().scale(0.008)));
         this.chemin(p, h, 0.35, (q, f) -> {
            double s = (a + f) * 1.7;
            this.glow(this.at(q, s, 0.24), 0xFFA030, 0.09, 0.9, 10);
            this.glow(this.at(q, s, -0.24), 0xFF3000, 0.09, 0.9, 10);
         });
         this.chemin(p, h, 1.0, (q, f) -> this.un(ParticleTypes.SMALL_FLAME, q.add(this.jit(0.3)), this.dir.scale(0.06).add(this.dir3().scale(0.02))));
      }

      if (a == vol) {
         Vec3 e = this.end;
         this.glow(e, 0xFFF0C0, 0.85, 0.95, 5);
         this.gerbe(e, this.n(26), 0xFF6A10, 0.34, 0.1, 12, 0.25);
         this.gerbe(e, this.n(18), 0xC82000, 0.44, 0.06, 19, 0.35);
         this.gerbe(e, this.n(14), 0xFFC850, 0.13, 0.17, 13, 0.3);
         for (int i = 0; i < this.n(14); i++) {
            this.un(ParticleTypes.FLAME, e.add(this.jit(0.3)), this.dir3(0.4).scale(0.05 + this.alea() * 0.08));
         }
      }

      if (a > vol && a < vol + 18) {
         if (this.alea() < 0.8) {
            this.rise(this.end.add(this.jit(0.9)), this.alea() < 0.5 ? 0xFF5008 : 0xFFA030, 0.1, 0.025);
         }

         if (a > vol + 4 && a % 4 == 0) {
            this.un(ParticleTypes.SMOKE, this.end.add(this.jit(0.5)), new Vec3(0.0, 0.03, 0.0));
         }
      }

      return a < vol + 24;
   }

   @Override
   public void dessiner(Pinceau p, double t) {
      int vol = this.vol;
      Vec3 de = this.hand();
      Cercles.feu(p, this.sol(), t, 0.75 * enveloppe(t, 2.0, 7.0, 16.0));
      if (t < vol + 2) {
         Vec3 h = this.tete(t, de, vol);
         Vec3 q = this.tete(t - 1.8, de, vol);
         if (h.distanceTo(q) > 0.05) {
            p.trait(h, q, 0.2, 0xFF5A08, 0.7, 0.0, 0.04);
            p.trait(h, q, 0.07, 0xFFE0A0, 0.9, 0.0, 0.01);
         }

         if (t <= vol) {
            p.disque(h, 0.55, 0xFF6A10, 0.8);
            p.disque(h, 0.24, 0xFFF0C0, 1.0);
         }
      }

      this.onde(p, this.end, t - vol, 7.0, 1.9, 0.26, 0xFF7A18, 0.95);
      this.onde(p, this.end, t - vol - 1.5, 7.0, 1.3, 0.12, 0xFFD080, 0.8);
   }
}
