package fr.citizen.mancie.sorts.furie_nocturne.pique_nocturne;

import static fr.citizen.mancie.client.fx.Pinceau.auSol;

import fr.citizen.mancie.client.fx.Animation;
import fr.citizen.mancie.client.fx.Cercles;
import fr.citizen.mancie.client.fx.Fx;
import fr.citizen.mancie.client.fx.Pinceau;
import fr.citizen.mancie.network.SpellVisualPayload;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.phys.Vec3;

/** Bond dans l'ombre, silhouette ailée qui plonge, choc au sol. */
@Animation("pique_nocturne")
public final class PiqueNocturneFx extends Fx {
   private static final int ARRIVEE = PiqueNocturne.ARRIVEE;
   private static final int[] CHOC = {0x7A38FF, 0x3AA8FF, 0x5018C0};
   private List<Vec3[]> arcs = List.of();

   public PiqueNocturneFx(SpellVisualPayload p) {
      super(p);
   }

   private Vec3 vol(double t) {
      double f = Math.clamp(t / ARRIVEE, 0.0, 1.0);
      return this.origin.add(0.0, 0.9, 0.0).lerp(this.end.add(0.0, 0.5, 0.0), f).add(0.0, Math.sin(Math.pow(f, 0.8) * Math.PI) * 2.8, 0.0);
   }

   @Override
   public boolean tick() {
      int a = this.age;
      Vec3 o = this.origin.add(0.0, 1.0, 0.0);
      Vec3 e = this.end;
      if (a == 0) {
         this.gerbe(o, this.n(22), 0x5018C0, 0.42, 0.05, 16);
         for (int i = 0; i < 9; i++) {
            this.un(ParticleTypes.LARGE_SMOKE, o.add(this.jit(0.9)), this.dir3().scale(0.03));
         }
      }

      if (a > 0 && a <= ARRIVEE) {
         this.chemin(this.vol(a - 1), this.vol(a), 0.25, (q, f) -> {
            this.glow(q.add(this.jit(0.4)), 0x5018C0, 0.3, 0.8, 12);
            if (this.alea() < 0.5) {
               this.glow(q.add(this.jit(0.8)), 0x3AA8FF, 0.1, 0.9, 12);
            }
         });
      }

      if (a == ARRIVEE) {
         Vec3 b = e.add(0.0, 0.2, 0.0);
         this.gerbe(b, this.n(30), 0x7A38FF, 0.32, 0.09, 14, 0.7);
         this.gerbe(b, this.n(14), 0x3AA8FF, 0.18, 0.13, 13, 0.7);
         for (int i = 0; i < 14; i++) {
            this.un(ParticleTypes.REVERSE_PORTAL, auSol(e, 0.5, this.angle(), 0.2), auSol(Vec3.ZERO, 0.15, this.angle(), 0.03));
         }

         for (int i = 0; i < 6; i++) {
            this.un(ParticleTypes.LARGE_SMOKE, auSol(e, 0.8, this.angle()), new Vec3(0.0, 0.02, 0.0));
         }
      }

      int l = a - ARRIVEE;
      if (l >= 0 && l < 7) {
         this.crete(e, 0.6 + 3.9 * sortir(l / 7.0), this.n(14), CHOC, 0.22, 11, 0.03);
      }

      if (l < 0 || l >= 10) {
         this.arcs = List.of();
      } else if (l % 2 == 0) {
         this.arcs = this.rampants(e, 6, 0.5, 1.5 + Math.min(3.0, l * 0.6));
      }

      if (l > 2 && l < 22) {
         this.rise(auSol(e, this.alea() * 4.0, this.angle()), this.alea() < 0.5 ? 0x3AA8FF : 0x8A4DFF, 0.1, 0.02);
      }

      return a < 40;
   }

   @Override
   public void dessiner(Pinceau p, double t) {
      Vec3 e = this.end.add(0.0, -0.1, 0.0);
      double l = t - ARRIVEE;
      Cercles.lune(p, this.sol(), t, 0.7 * enveloppe(t, 1.0, 4.0, 12.0));
      Cercles.lune(p, e, l, 0.9 * enveloppe(l, 2.0, 14.0, 26.0));
      if (l < 3.0) {
         this.trainee(p, t);
      }

      if (l < 0.3) {
         this.silhouette(p, t);
      }

      if (l > 0.0) {
         choc(p, e, l, 0.5, 0x6A28FF, 0xD8CCFF);
         choc(p, e, l - 2.5, 0.3, 0x2080FF, 0xB0E0FF);
         if (l < 5.0) {
            p.disque(e.add(0.0, 0.6, 0.0), 1.6, 0x8A4DFF, 0.9 * (1.0 - l / 5.0));
         }

         foudre(p, this.arcs, 0x6A30FF, 0xE0E8FF, Math.max(0.0, 1.0 - l / 11.0), 1.0);
      }
   }

   private void trainee(Pinceau p, double t) {
      List<Vec3> z = new ArrayList<>();
      for (int i = 0; i < 9; i++) {
         Vec3 q = this.vol(t - i * 0.4);
         if (z.isEmpty() || q.distanceTo(z.get(z.size() - 1)) > 0.02) {
            z.add(q);
         }
      }

      if (z.size() > 1) {
         Vec3[] pts = z.toArray(new Vec3[0]);
         p.ligne(pts, 0.35, 0x5A20E0, 0.7, null, 0.0, 0.05);
         p.ligne(pts, 0.09, 0xC8B0FF, 0.9, null, 0.0, 0.01);
      }
   }

   private void silhouette(Pinceau p, double t) {
      Vec3 c = this.vol(t);
      Vec3 av = this.vol(t + 0.3).subtract(this.vol(t - 0.3)).normalize();
      Vec3 ht = this.right.cross(av).normalize();
      double ouv = Math.min(1.0, t / 2.0) * (0.75 + 0.25 * Math.cos(t * 0.9));
      Vec3 nez = c.add(av.scale(0.8));
      Vec3 queue = c.add(av.scale(-0.8));
      for (int s = -1; s <= 1; s += 2) {
         Vec3 x = this.right.scale(s * ouv);
         Vec3 coude = c.add(x.scale(1.3)).add(av.scale(0.25)).add(ht.scale(0.45));
         Vec3 bout = c.add(x.scale(2.7)).add(av.scale(-0.7)).add(ht.scale(0.1));
         Vec3 creux = c.add(x.scale(1.4)).add(av.scale(-0.7));
         p.tri(nez, coude, queue, 0x5018D0, 0.75, 0.6, 0.35);
         p.tri(coude, creux, queue, 0x5018D0, 0.6, 0.3, 0.35);
         p.tri(coude, bout, creux, 0x5018D0, 0.6, 0.5, 0.3);
         p.ligne(new Vec3[]{nez, coude, bout}, 0.07, 0xB090FF, 1.0, null);
      }

      p.disque(nez, 0.25, 0x60C0FF, 0.9);
   }

   private static void choc(Pinceau p, Vec3 e, double k, double w, int c1, int c2) {
      if (k > 0.0 && k < 11.0) {
         double r = 0.5 + 4.0 * sortir(k / 8.0);
         double f = 1.0 - k / 11.0;
         p.arc(e, r, w * f + 0.08, c1, 0.8 * f);
         p.arc(e, r, 0.09, c2, f);
         p.mur(e, r, 0.9, c1, 0.5 * f);
      }
   }
}
