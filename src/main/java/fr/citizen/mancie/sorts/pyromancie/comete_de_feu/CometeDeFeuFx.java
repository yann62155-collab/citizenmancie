package fr.citizen.mancie.sorts.pyromancie.comete_de_feu;

import static fr.citizen.mancie.client.fx.Pinceau.TAU;
import static fr.citizen.mancie.client.fx.Pinceau.auSol;

import fr.citizen.mancie.client.fx.Animation;
import fr.citizen.mancie.client.fx.Cercles;
import fr.citizen.mancie.client.fx.Fx;
import fr.citizen.mancie.client.fx.Pinceau;
import fr.citizen.mancie.network.SpellVisualPayload;
import net.minecraft.world.phys.Vec3;

/** Couronne de flammes autour du lanceur, cercle d'alerte, comète en diagonale, explosion et geyser. */
@Animation("comete_de_feu")
public final class CometeDeFeuFx extends Fx {
   private static final int BRAISE = 0xC82000;
   private static final int FEU = 0xFF5008;
   private static final int OR = 0xFFB030;
   private static final int BLANC = 0xFFF2C0;
   private static final int[] FRONT = {FEU, BRAISE, OR};
   private Vec3 impact;

   public CometeDeFeuFx(SpellVisualPayload p) {
      super(p);
   }

   private Vec3 g() {
      if (this.impact == null) {
         this.impact = this.sousSol(this.end);
      }
      return this.impact;
   }

   private Vec3 ciel() {
      return this.g().add(this.right.scale(-8.0)).add(0.0, 28.0, 0.0).subtract(this.devant.scale(4.0));
   }

   private Vec3 tete(double t) {
      double q = Math.clamp(t / CometeDeFeu.IMPACT, 0.0, 1.0);
      return this.ciel().lerp(this.g(), q * q);
   }

   @Override
   public boolean tick() {
      int a = this.age;
      Vec3 c = this.caster();
      // feu autour du lanceur pendant l'incantation
      if (a < CometeDeFeu.IMPACT + 6) {
         for (int i = 0; i < this.n(4); i++) {
            double q = this.angle();
            this.glow(auSol(c, 2.0 + this.gauss() * 0.2, q, 0.2), this.alea() < 0.5 ? FEU : OR, 0.22, 0.9, 16,
               new Vec3(-Math.sin(q) * 0.06, 0.08 + this.alea() * 0.06, Math.cos(q) * 0.06));
         }
      }

      // la comète laisse des braises
      if (a < CometeDeFeu.IMPACT) {
         Vec3 h = this.tete(a);
         Vec3 back = this.ciel().subtract(this.g()).normalize();
         for (int i = 0; i < this.n(6); i++) {
            this.glow(h.add(back.scale(this.alea() * 4.0)).add(this.jit(0.6)), this.alea() < 0.5 ? FEU : OR, 0.3, 0.85, 12);
         }
      }

      if (a == CometeDeFeu.IMPACT) {
         Vec3 g = this.g();
         this.glow(g.add(0.0, 1.0, 0.0), BLANC, 2.6, 0.9, 6);
         this.gerbe(g.add(0.0, 0.5, 0.0), this.n(70), FEU, 0.4, 0.6, 18, 0.4);
         this.gerbe(g.add(0.0, 0.5, 0.0), this.n(30), OR, 0.3, 0.35, 14, 0.6);
      }

      // geyser de feu, puis le sol brûle
      if (a > CometeDeFeu.IMPACT && a < CometeDeFeu.IMPACT + 14 && a % 2 == 0) {
         this.gerbe(this.g().add(0.0, 0.3, 0.0), this.n(12), FEU, 0.3, 0.7, 22, 2.2);
      }
      if (a > CometeDeFeu.IMPACT && a < CometeDeFeu.FIN - 6) {
         this.crete(this.g(), CometeDeFeu.RAYON * this.alea(), this.n(2), FRONT, 0.24, 14, 0.05);
      }

      return a < CometeDeFeu.FIN;
   }

   @Override
   public void dessiner(Pinceau p, double t) {
      Vec3 c = this.corps().add(0.0, 0.05, 0.0);
      Vec3 g = this.g().add(0.0, 0.05, 0.0);

      // couronne de flammes autour du lanceur
      double feu = enveloppe(t, 4.0, CometeDeFeu.IMPACT, CometeDeFeu.IMPACT + 8);
      if (feu > 0.0) {
         Cercles.feu(p, c, t, 0.9 * feu);
         p.mur(c, 2.1, k -> 1.6 + 0.9 * Math.abs(Math.sin(k * 0.5 + t * 0.4)), FEU, 0.55 * feu, 60);
         p.mur(c, 1.7, k -> 0.9 + 0.5 * Math.abs(Math.sin(k * 0.7 - t * 0.5)), OR, 0.45 * feu, 48);
      }

      // cercle d'alerte à l'impact
      double alerte = enveloppe(t, 4.0, CometeDeFeu.IMPACT, CometeDeFeu.IMPACT + 2);
      if (alerte > 0.0) {
         double r = 1.0 + (CometeDeFeu.RAYON - 1.0) * Math.min(1.0, t / CometeDeFeu.IMPACT);
         p.arc(g, CometeDeFeu.RAYON, 0.12, BRAISE, 0.7 * alerte);
         p.arc(g, r, 0.22, FEU, 0.85 * alerte);
         p.arc(g, r, 0.06, BLANC, 0.9 * alerte);
      }

      // la comète
      if (t < CometeDeFeu.IMPACT) {
         Vec3 h = this.tete(t);
         Vec3 back = this.ciel().subtract(this.g()).normalize();
         Vec3[] queue = new Vec3[14];
         for (int i = 0; i < queue.length; i++) {
            queue[i] = h.add(back.scale(i * 0.6)).add(this.up.scale(Math.sin(i * 0.9 + t) * 0.08 * i));
         }
         p.ligne(queue, 1.3, FEU, 0.85, null, 0.0, 0.1);
         p.ligne(queue, 0.5, OR, 0.95, null, 0.0, 0.05);
         p.disque(h, 2.0, FEU, 0.55);
         p.disque(h, 1.1, OR, 0.9);
         p.disque(h, 0.55, BLANC, 1.0);
      }

      // explosion : onde, mur de flammes et éclat
      double l = t - CometeDeFeu.IMPACT;
      this.ondeAuSol(p, g, l, 14.0, CometeDeFeu.RAYON + 0.5, 0.7, FEU, 0.95);
      if (l >= 0.0 && l < 20.0) {
         double r = CometeDeFeu.RAYON * sortir(l / 10.0);
         double f = Math.max(0.0, 1.0 - l / 20.0);
         p.mur(g, r, 2.6 * f + 0.4, FEU, 0.6 * f, 80);
         p.disque(g.add(0.0, 1.0, 0.0), 4.5 * (1.0 - l / 20.0), BLANC, 0.6 * Math.max(0.0, 1.0 - l / 6.0));
         p.arc(g, r * 0.6, 0.3, OR, 0.8 * f, 0.0, TAU);
      }
   }
}
