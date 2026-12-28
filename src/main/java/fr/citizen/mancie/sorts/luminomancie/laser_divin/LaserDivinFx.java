package fr.citizen.mancie.sorts.luminomancie.laser_divin;

import static fr.citizen.mancie.client.fx.Pinceau.TAU;

import fr.citizen.mancie.client.fx.Animation;
import fr.citizen.mancie.client.fx.Cercles;
import fr.citizen.mancie.client.fx.Fx;
import fr.citizen.mancie.client.fx.Pinceau;
import fr.citizen.mancie.network.SpellVisualPayload;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Dallage, six piliers, arches, rosace et flèche se dessinent ; puis le rayon part de la main et de la rosace. */
@Animation("laser_divin")
public final class LaserDivinFx extends Fx {
   private static final int OR = 0xFFC850;
   private static final int CIEL = 0x80E8FF;
   private static final int BLANC = 0xFFF8E0;
   private static final double HAUT = 6.5;
   private static final double LARGE = 2.8;
   private static final double[] TRAVEES = {-2.4, 0.0, 2.4};

   public LaserDivinFx(SpellVisualPayload p) {
      super(p);
   }

   private Vec3 cote() {
      return this.devant.cross(Pinceau.SOL).normalize();
   }

   private Vec3 rosace(Vec3 c) {
      return c.subtract(this.devant.scale(3.2)).add(0.0, 4.6, 0.0);
   }

   /** Bout du rayon : là où le lanceur regarde, arrêté par les blocs. */
   private Vec3[] rayon() {
      Entity e = this.level.getEntity(this.lanceur());
      if (e == null) {
         return null;
      }
      Vec3 eye = e.getEyePosition((float)this.pt);
      Vec3 look = e.getViewVector((float)this.pt);
      Vec3 tip = eye.add(look.scale(LaserDivin.PORTEE));
      BlockHitResult hit = this.level.clip(new ClipContext(eye, tip, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, e));
      if (hit.getType() != HitResult.Type.MISS) {
         tip = hit.getLocation();
      }
      return new Vec3[]{eye.add(look.scale(0.7)).add(0.0, -0.25, 0.0), tip};
   }

   @Override
   public boolean tick() {
      int a = this.age;
      Vec3 c = this.caster();
      double h = HAUT * Math.min(1.0, a / (double)LaserDivin.DEBUT);
      if (a < LaserDivin.FIN - 4 && a % 2 == 0) {
         // lumière qui tombe de la voûte
         this.spark(c.add(this.cote().scale((this.alea() - 0.5) * 5.0)).add(this.devant.scale((this.alea() - 0.5) * 5.0)).add(0.0, h, 0.0), BLANC, 0.1, 30);
      }

      if (a >= LaserDivin.DEBUT && a < LaserDivin.FIN - 8) {
         Vec3[] r = this.rayon();
         if (r != null) {
            this.gerbe(r[1], this.n(6), BLANC, 0.22, 0.12, 10);
            if (a % 2 == 0) {
               this.spark(r[1].add(this.jit(0.8)), OR, 0.12, 16);
            }
         }
      }

      if (a == LaserDivin.DEBUT) {
         this.glow(this.rosace(c), BLANC, 1.6, 0.9, 6);
      }

      return a < LaserDivin.FIN;
   }

   @Override
   public void dessiner(Pinceau p, double t) {
      Vec3 c = this.corps().add(0.0, 0.05, 0.0);
      Vec3 side = this.cote();
      double m = sortir(t / LaserDivin.DEBUT);
      double vis = enveloppe(t, 2.0, LaserDivin.FIN - 10, LaserDivin.FIN);
      double h = HAUT * m;

      // dallage runique
      Cercles.soleil(p, c, t, 0.9 * vis);
      p.arc(c, 3.4 * Math.min(1.0, m * 1.5), 0.1, OR, 0.8 * vis);

      // six piliers et leurs arches
      for (double z : TRAVEES) {
         Vec3 base = c.add(this.devant.scale(z));
         for (int s = -1; s <= 1; s += 2) {
            Vec3 pied = base.add(side.scale(s * LARGE));
            p.os(pied, pied.add(0.0, h, 0.0), 0.3, 0.22, OR, 0.55 * vis);
            p.os(pied, pied.add(0.0, h, 0.0), 0.08, 0.06, BLANC, 0.95 * vis);
            p.disque(pied.add(0.0, h, 0.0), 0.35, BLANC, 0.8 * vis * m);
         }
         if (m > 0.6) {
            double am = (m - 0.6) / 0.4;
            int n = 20;
            Vec3[] arche = new Vec3[(int)Math.max(2, Math.round(n * am)) + 1];
            for (int i = 0; i < arche.length; i++) {
               double q = Math.PI * i / n;
               arche[i] = base.add(0.0, h, 0.0).add(side.scale(-Math.cos(q) * LARGE)).add(0.0, Math.sin(q) * 2.0, 0.0);
            }
            p.ligne(arche, 0.24, OR, 0.7 * vis, null);
            p.ligne(arche, 0.07, BLANC, 0.95 * vis, null);
         }
      }

      // rosace derrière le lanceur
      if (m > 0.4) {
         double rm = (m - 0.4) / 0.6;
         Vec3 r = this.rosace(c);
         p.disque(r, 2.4 * rm, CIEL, 0.35 * vis);
         p.arc(r, 1.6 * rm, 0.1, CIEL, 0.9 * vis, 0.0, TAU, side, Pinceau.SOL);
         p.arc(r, 1.1 * rm, 0.06, OR, 0.9 * vis, 0.0, TAU, side, Pinceau.SOL);
         for (int k = 0; k < 8; k++) {
            double q = TAU * k / 8 + t * 0.05;
            Vec3 bout = r.add(side.scale(Math.cos(q) * 1.6 * rm)).add(0.0, Math.sin(q) * 1.6 * rm, 0.0);
            p.trait(r, bout, 0.06, OR, 0.9 * vis, 0.9 * vis, 0.03);
         }
         p.disque(r, 0.9 * rm, BLANC, 0.9 * vis);
      }

      // flèche
      if (m >= 1.0) {
         Vec3 haut = c.add(0.0, h, 0.0);
         p.os(haut, haut.add(0.0, 2.6, 0.0), 0.35, 0.02, OR, 0.7 * vis);
         p.disque(haut.add(0.0, 2.6, 0.0), 0.6, BLANC, 0.9 * vis);
      }

      // le rayon sacré
      if (t >= LaserDivin.DEBUT && t < LaserDivin.FIN - 8) {
         Vec3[] r = this.rayon();
         if (r != null) {
            double pulse = 1.0 + 0.25 * Math.sin(t * 0.9);
            p.os(r[0], r[1], 0.55 * pulse, 0.4 * pulse, OR, 0.6);
            p.os(r[0], r[1], 0.16 * pulse, 0.12 * pulse, BLANC, 1.0);
            Vec3 d = r[1].subtract(r[0]);
            double len = d.length();
            Vec3 u = d.normalize();
            Vec3 x = u.cross(Pinceau.SOL).lengthSqr() < 1.0E-4 ? new Vec3(1.0, 0.0, 0.0) : u.cross(Pinceau.SOL).normalize();
            Vec3 y = x.cross(u).normalize();
            Vec3[] helice = new Vec3[(int)Math.max(2, len * 3)];
            for (int i = 0; i < helice.length; i++) {
               double k = i / (double)(helice.length - 1) * len;
               double q = k * 1.6 - t * 0.8;
               helice[i] = r[0].add(u.scale(k)).add(x.scale(Math.cos(q) * 0.4)).add(y.scale(Math.sin(q) * 0.4));
            }
            p.ligne(helice, 0.08, CIEL, 0.9, null);
            p.disque(r[1], 1.4 * pulse, BLANC, 0.8);
            p.arc(r[0], 0.5, 0.06, OR, 0.9, 0.0, TAU, x, y);
            // second rayon, depuis la rosace
            Vec3 ro = this.rosace(c);
            p.os(ro, r[1], 0.3, 0.2, CIEL, 0.45);
            p.os(ro, r[1], 0.08, 0.06, BLANC, 0.8);
         }
      }
   }
}
