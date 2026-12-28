package fr.citizen.mancie.sorts.hematomancie.eclipse_de_sang;

import static fr.citizen.mancie.client.fx.Pinceau.SOL;
import static fr.citizen.mancie.client.fx.Pinceau.TAU;
import static fr.citizen.mancie.client.fx.Pinceau.auSol;

import fr.citizen.mancie.client.fx.Ambiance;
import fr.citizen.mancie.client.fx.Animation;
import fr.citizen.mancie.client.fx.Fx;
import fr.citizen.mancie.client.fx.Pinceau;
import fr.citizen.mancie.network.SpellVisualPayload;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

/**
 * Lune de sang : sceau géant, lune noire, six pluies de lances, chute de la lune et explosion.
 * Porté de eclipse_de_sang() dans outils/apercu-particules/ameliore.js.
 */
@Animation("eclipse_de_sang")
public final class EclipseDeSangFx extends Fx {
   private static final int C1 = 0xD00820;
   private static final int C2 = 0xFF90A0;
   private static final int CHUTE = EclipseDeSang.CHUTE;
   private static final int IMPACT = EclipseDeSang.IMPACT;
   private static final double R = EclipseDeSang.RAYON;
   private static final int[] PLUIES = EclipseDeSang.pluies();
   private static final int CIBLES_MAX = 24;
   private static final int DEMI = 18;
   private static final int[][] EPINES = {{9, 45, 34}, {15, 85, 44}, {22, 130, 56}};
   private final List<Lance> lances = new ArrayList<>();
   /** Hauteur du sol autour du sceau, un point par bloc. */
   private final double[][] relief = new double[2 * DEMI + 1][2 * DEMI + 1];

   /** Lance qui vise une créature, ou un point du sol si cible est null. */
   private static final class Lance {
      final Entity cible;
      final int touche;
      final Vec3 depart;
      final double ix;
      final double iz;
      Vec3 but;

      Lance(Entity cible, Vec3 but, int touche, Vec3 depart, double ix, double iz) {
         this.cible = cible;
         this.but = but;
         this.touche = touche;
         this.depart = depart;
         this.ix = ix;
         this.iz = iz;
      }
   }

   private record Lune(Vec3 o, double r) {
   }

   public EclipseDeSangFx(SpellVisualPayload p) {
      super(p);
   }

   @Override
   public boolean durable() {
      return true;
   }

   // ------------------------------------------------------------ mouvements

   private Lune lune(double t) {
      double l = t - CHUTE;
      double h = EclipseDeSang.HAUTEUR;
      if (l <= 0.0) {
         double bat = Math.pow(Math.max(0.0, Math.sin(t * 0.3)), 6.0);
         return new Lune(this.origin.add(0.0, h + 0.35 * Math.sin(t * 0.07), 0.0), 4.6 * sortir((t - 18.0) / 34.0) * (1.0 + 0.035 * bat));
      }

      double k = Math.min(1.0, l / 14.0);
      double q = Math.clamp((l - 14.0) / (IMPACT - CHUTE - 14.0), 0.0, 1.0);
      double tremble = 0.14 * k * (1.0 - q);
      double y = h + (1.2 - h) * q * q * q + 0.35 * Math.sin(CHUTE * 0.07) * (1.0 - q);
      return new Lune(this.origin.add(Math.sin(t * 3.1) * tremble, y, Math.cos(t * 2.7) * tremble), 4.6 - 2.9 * k * k);
   }

   /** Place i de la couronne de lances qui tourne autour de la lune. */
   private Vec3 couronne(int i, double t) {
      double q = TAU * i / 24.0 + t * 0.03;
      return auSol(this.origin.add(0.0, EclipseDeSang.HAUTEUR, 0.0), 7.4, q, 0.9 * Math.sin(q * 3.0 + t * 0.08));
   }

   private void lireRelief() {
      double base = this.origin.y - 0.15;
      for (int i = -DEMI; i <= DEMI; i++) {
         for (int j = -DEMI; j <= DEMI; j++) {
            double h = this.solSous(this.origin.x + i, base, this.origin.z + j, 4.0);
            this.relief[i + DEMI][j + DEMI] = Double.isNaN(h) ? 0.0 : h;
         }
      }
   }

   /** Hauteur du sol par rapport à base, ou NaN dans un mur ou au-dessus du vide. */
   private double solSous(double x, double base, double z, double haut) {
      Vec3 de = new Vec3(x, base + haut, z);
      BlockHitResult hit = this.level.clip(new ClipContext(de, new Vec3(x, base - 6.0, z), Block.COLLIDER, Fluid.NONE, CollisionContext.empty()));
      if (hit.getType() == Type.MISS) {
         return Double.NaN;
      } else if (hit.isInside()) {
         return haut > 1.5 ? this.solSous(x, base, z, 1.2) : Double.NaN;
      }

      return hit.getLocation().y - base;
   }

   private double hauteur(double x, double z) {
      double u = Math.clamp(x + DEMI, 0.0, 2.0 * DEMI - 0.001);
      double v = Math.clamp(z + DEMI, 0.0, 2.0 * DEMI - 0.001);
      int i = (int)u;
      int j = (int)v;
      double a = this.relief[i][j] + (this.relief[i + 1][j] - this.relief[i][j]) * (u - i);
      double b = this.relief[i][j + 1] + (this.relief[i + 1][j + 1] - this.relief[i][j + 1]) * (u - i);
      return a + (b - a) * (v - j);
   }

   /** Point posé sur le terrain, à la distance r du centre du sceau. */
   private Vec3 sur(double r, double q, double y) {
      double x = Math.cos(q) * r;
      double z = Math.sin(q) * r;
      return this.sol().add(x, y + this.hauteur(x, z), z);
   }

   private Vec3 hasardAuSol(double y) {
      return this.sur(R * Math.sqrt(this.alea()), this.angle(), y);
   }

   // ------------------------------------------------------------ particules

   @Override
   public boolean tick() {
      int a = this.age;
      Entity lanceur = this.level.getEntity(this.lanceur());
      if (a < IMPACT && lanceur instanceof LivingEntity l && !l.isAlive()) {
         // Le rituel meurt avec son lanceur.
         this.gerbe(this.lune(a).o, 60, C1, 0.5, 0.3, 20);
         return false;
      }

      if (a == 0) {
         this.lireRelief();
      }

      this.ambiance(a);
      Vec3 haut = this.origin.add(0.0, EclipseDeSang.HAUTEUR, 0.0);
      if (a < 40) {
         this.crete(this.origin, R * sortir(a / 30.0), 10, new int[]{C1, 0xFF3050}, 0.28, 14, 0.04);
         for (int i = 0; i < 3; i++) {
            this.un(SANG, this.hasardAuSol(0.2), new Vec3(0.0, 0.2, 0.0));
         }
      }

      if (a > 8 && a < CHUTE) {
         this.aspire(haut, 4, a % 3 != 0 ? C1 : 0xFF5068, 9.0, 12);
         for (int i = 0; i < 2; i++) {
            this.rise(this.hasardAuSol(0.1), this.alea() < 0.5 ? 0xFF3050 : 0xB00418, 0.22, 0.12);
         }
      }

      if (a > 45 && a < CHUTE) {
         for (int i = 0; i < 2; i++) {
            this.glow(auSol(haut, 3.4 * Math.sqrt(this.alea()), this.angle(), -3.6), 0xC00418, 0.2, 0.9, 22, new Vec3(0.0, -0.26, 0.0));
         }
      }

      for (int n = 0; n < PLUIES.length; n++) {
         if (a == PLUIES[n] - EclipseDeSang.VOL) {
            this.lancer(n);
         } else if (a == PLUIES[n]) {
            this.toucher(PLUIES[n]);
         }
      }

      if (a > CHUTE && a < IMPACT) {
         this.aspire(this.lune(a).o, 9, a % 2 != 0 ? 0xFF3050 : 0xFFB0B8, 12.0, 8);
         this.crete(this.origin, R * (1.0 - (a - CHUTE) / 24.0), 12, new int[]{C1, 0xFF5068}, 0.3, 8, 0.05);
      }

      if (a == IMPACT) {
         Vec3 s = this.origin.add(0.0, 0.8, 0.0);
         this.gerbe(s, 90, C1, 0.6, 0.55, 26, 0.35);
         this.gerbe(s, 50, C2, 0.35, 0.8, 18, 0.25);
         this.gerbe(s, 40, 0xFFFFFF, 0.3, 0.4, 10);
         this.un(ParticleTypes.FLASH, s.add(0.0, 1.0, 0.0));
         for (int i = 0; i < 60; i++) {
            this.un(ParticleTypes.CRIMSON_SPORE, s.add(this.jit(14.0)));
         }
      }

      if (a > IMPACT && a < IMPACT + 9) {
         this.crete(this.origin, 22.0 * sortir((a - IMPACT) / 10.0), 34, new int[]{0xFF3050, C1, 0xFFB0B8}, 0.42, 18, 0.1);
      }

      if (a > IMPACT + 4 && a < IMPACT + 55) {
         for (int i = 0; i < 4; i++) {
            Vec3 p = auSol(this.origin, 17.0 * Math.sqrt(this.alea()), this.angle(), 9.0 + this.alea() * 4.0);
            this.glow(p, this.alea() < 0.3 ? 0xFF5068 : 0xA00414, 0.16, 0.9, 26, new Vec3(0.0, -0.3, 0.0));
         }
      }

      return a < EclipseDeSang.FIN;
   }

   /** Ciel rouge et secousses, de plus en plus faibles à partir de 32 blocs. */
   private void ambiance(int a) {
      double d = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().distanceTo(this.origin);
      double pres = Math.clamp((72.0 - d) / 40.0, 0.0, 1.0);
      double fin = a < IMPACT + 20 ? 1.0 : Math.max(0.0, 1.0 - (a - IMPACT - 20) / 50.0);
      double choc = a >= IMPACT
         ? 0.55 * Math.pow(Math.max(0.0, 1.0 - (a - IMPACT) / 26.0), 2.0)
         : Math.max(0.0, 0.06 * (a - CHUTE) / (IMPACT - CHUTE));
      Ambiance.demander(pres * Math.min(1.0, a / 45.0) * fin, pres * choc);
   }

   /** Une lance par créature à portée, et d'autres au hasard : la zone entière est dangereuse. */
   private void lancer(int n) {
      int t = PLUIES[n];
      AABB zone = new AABB(this.origin, this.origin).inflate(R);
      List<LivingEntity> cibles = this.level.getEntitiesOfClass(
         LivingEntity.class, zone, e -> e.getId() != this.lanceur() && e.isAlive() && !e.isSpectator() && e.distanceToSqr(this.origin) <= R * R
      );
      int nb = Math.min(CIBLES_MAX, cibles.size());
      for (int i = 0; i < nb + 9; i++) {
         Entity e = i < nb ? cibles.get(i) : null;
         Vec3 but = e != null ? e.position() : this.sur(2.5 + 13.0 * Math.sqrt(this.alea()), this.angle(), -0.05);
         this.lances.add(new Lance(e, but, t, this.couronne((i * 5 + n * 4) % 24, this.age), this.gauss() * 0.12, this.gauss() * 0.12));
      }
   }

   private void toucher(int t) {
      for (Lance l : this.lances) {
         if (l.touche == t) {
            if (l.cible != null) {
               l.but = l.cible.position();
               this.gerbe(l.but.add(0.0, 1.0, 0.0), 8, C1, 0.26, 0.12, 12, 0.3);
               this.un(ParticleTypes.DAMAGE_INDICATOR, l.but.add(0.0, 1.4, 0.0));
            } else {
               this.gerbe(l.but, 4, 0xFF3050, 0.22, 0.1, 9, 0.6);
            }

            this.un(SANG, l.but.add(0.0, 0.3, 0.0));
         }
      }

      this.lances.removeIf(l -> t - l.touche > 24);
   }

   // ------------------------------------------------------------ dessin

   @Override
   public void dessiner(Pinceau p, double t) {
      this.ciel(p, t);
      this.sceau(p, t);
      if (t > 18.0 && t < IMPACT) {
         this.dessinerLune(p, t);
      }

      this.dessinerLances(p, t);
      if (t >= IMPACT) {
         this.explosion(p, t, t - IMPACT);
      }
   }

   private static double rotation(double t) {
      double charge = charge(t);
      return t * 0.004 + charge * charge * 0.9;
   }

   private static double charge(double t) {
      return Math.clamp((t - CHUTE) / 20.0, 0.0, 1.0);
   }

   /** Grande voûte rouge derrière le décor proche : la couleur du brouillard ne change pas le haut du ciel. */
   private void ciel(Pinceau p, double t) {
      Vec3 o = p.oeil();
      double pres = Math.clamp((72.0 - o.distanceTo(this.origin)) / 40.0, 0.0, 1.0);
      double a = 0.82 * pres * Math.min(1.0, t / 45.0) * (t < IMPACT + 20 ? 1.0 : Math.max(0.0, 1.0 - (t - IMPACT - 20.0) / 50.0));
      if (a > 0.0) {
         int m = 6;
         int k = 16;
         for (int i = 0; i < m; i++) {
            for (int j = 0; j < k; j++) {
               Vec3 q = voute(o, i, j, m, k);
               Vec3 s = voute(o, i + 1, j + 1, m, k);
               p.tri(q, voute(o, i, j + 1, m, k), s, 0x2A0106, a, a, a);
               p.tri(q, s, voute(o, i + 1, j, m, k), 0x2A0106, a, a, a);
            }
         }
      }
   }

   private static Vec3 voute(Vec3 o, int i, int j, int m, int k) {
      double u = -0.12 + (Math.PI / 2.0 + 0.12) * i / m;
      return auSol(o, Math.cos(u) * 110.0, TAU * j / k, Math.sin(u) * 110.0);
   }

   private void cercle(Pinceau p, double r, double de, double part, double w, int rgb, double a) {
      int n = Math.max(2, (int)Math.ceil(72.0 * part));
      Vec3[] z = new Vec3[n + 1];
      for (int i = 0; i <= n; i++) {
         z[i] = this.sur(r, de + TAU * part * i / n, 0.06);
      }

      p.ligne(z, w, rgb, a, SOL);
      p.ligne(z, w * 0.3, C2, a, SOL);
   }

   private void sceau(Pinceau p, double t) {
      double f = enveloppe(t, 6.0, IMPACT + 12, IMPACT + 40);
      if (f <= 0.0) {
         return;
      }

      double charge = charge(t);
      double rot = rotation(t);
      double g = sortir(t / 34.0);
      double b = f * (0.75 + 0.25 * Math.sin(t * 0.3) + 0.6 * charge);
      this.cercle(p, 16.0, rot, g, 0.22, C1, b);
      this.cercle(p, 15.3, -rot, g, 0.07, C1, b);
      this.cercle(p, 12.6, rot, g, 0.09, C1, b);
      this.cercle(p, 6.2, -rot, g, 0.12, C1, b);
      this.cercle(p, 3.0, rot, g, 0.07, C1, b);
      double k = 5.0 * Math.clamp((t - 8.0) / 26.0, 0.0, 1.0);
      for (int i = 0; i < 5 && i < k; i++) {
         double q0 = rot + i * 2.0 * TAU / 5.0;
         double q1 = rot + (i + 1) * 2.0 * TAU / 5.0;
         double part = Math.min(1.0, k - i);
         Vec3[] z = new Vec3[13];
         for (int j = 0; j < z.length; j++) {
            double s = part * j / 12.0;
            double x = 12.6 * (Math.cos(q0) + (Math.cos(q1) - Math.cos(q0)) * s);
            double y = 12.6 * (Math.sin(q0) + (Math.sin(q1) - Math.sin(q0)) * s);
            z[j] = this.sol().add(x, 0.06 + this.hauteur(x, y), y);
         }

         p.ligne(z, 0.16, C1, b, SOL);
         p.ligne(z, 0.05, C2, b, SOL);
      }

      for (int i = 0; i < 5; i++) {
         double v = Math.clamp((t - 14.0 - i * 3.0) / 8.0, 0.0, 1.0);
         if (v > 0.0) {
            Vec3 s = this.sur(12.6, rot + i * TAU / 5.0, 0.06);
            p.arc(s, 1.5 * v, 0.1, C1, b);
            p.arc(s, 1.5 * v, 0.03, C2, b);
            p.disque(s.add(0.0, 0.3, 0.0), 0.9 * v, 0xFF1838, 0.7 * b);
         }
      }

      this.runes(p, t, rot, b);
      p.mur(this.sol(), R * g, 2.6 + 3.5 * charge, 0xA00414, 0.38 * b);
   }

   private void runes(Pinceau p, double t, double rot, double b) {
      for (int i = 0; i < 26; i++) {
         double v = Math.clamp((t - 12.0 - i * 0.8) / 5.0, 0.0, 1.0);
         if (v > 0.0) {
            double q = -rot * 0.7 + TAU * i / 26.0;
            for (int n = 0; n < 3; n++) {
               Vec3[] z = new Vec3[3];
               for (int m = 0; m < 3; m++) {
                  double x = hasard(i, n, 2 * m + 1) * 2.0 - 1.0;
                  double y = hasard(i, n, 2 * m + 2) * 2.0 - 1.0;
                  z[m] = this.sur(13.95 + y * 0.85, q + x * 0.055, 0.06);
               }

               p.ligne(z, 0.05, i % 2 != 0 ? C1 : 0xFF5068, 0.9 * b * v, SOL);
            }
         }
      }
   }

   private void dessinerLune(Pinceau p, double t) {
      Lune lune = this.lune(t);
      Vec3 c = lune.o;
      double r = lune.r;
      double a = Math.min(1.0, (t - 18.0) / 8.0);
      double charge = charge(t);
      this.flots(p, t, c, r);
      p.disque(c, r * 2.5, 0x90000C, 0.55 * a);
      boule(p, c, r, t, a);
      Vec3[] x = p.axes(c);
      p.arc(c, r * 1.03, 0.4 + 0.5 * charge, 0xFF2038, a, 0.0, TAU, x[0], x[1]);
      p.arc(c, r * 1.01, 0.12, 0xFFD0D4, a, 0.0, TAU, x[0], x[1]);
      for (int i = 0; i < 30; i++) {
         double q = TAU * i / 30.0 + t * 0.006;
         double l = r * (0.25 + 0.75 * hasard(i, 3, 0) * (0.75 + 0.25 * Math.sin(t * 0.13 + i * 2.1))) * (1.0 + charge);
         Vec3 d = x[0].scale(Math.cos(q)).add(x[1].scale(Math.sin(q)));
         p.trait(c.add(d.scale(r)), c.add(d.scale(r + l)), 0.34, 0xFF2038, 0.55 * a, 0.0, 0.02);
      }

      for (int i = 0; i < 2; i++) {
         Vec3 n = new Vec3(Math.sin(t * 0.02 + i * 2), 2.4, Math.cos(t * 0.02 + i * 2)).normalize();
         Vec3 u = n.cross(new Vec3(1.0, 0.0, 0.0)).normalize();
         p.arc(c, r * (1.45 + 0.28 * i), 0.07, C1, 0.8 * a, 0.0, TAU, u, n.cross(u));
      }

      int passees = 0;
      for (int v : PLUIES) {
         if (t >= v - EclipseDeSang.VOL) {
            passees++;
         }
      }

      for (int i = 0; i < 24; i++) {
         double v = Math.clamp((t - 34.0 - i * 0.5) / 5.0, 0.0, 1.0);
         if (v > 0.0 && i % 6 >= passees) {
            lance(p, this.couronne(i, t).add(0.0, -1.3, 0.0), SOL, 2.8 * v, 0.2, 0.95 * v);
         }
      }
   }

   /** Flots de sang qui montent du sceau en spirale ; à la fin, ils quittent le sol et la lune les boit. */
   private void flots(Pinceau p, double t, Vec3 c, double r) {
      double fin = Math.clamp((t - 16.0) / 22.0, 0.0, 1.0);
      double debut = Math.max(0.0, (t - CHUTE) / 14.0);
      if (debut >= fin) {
         return;
      }

      Vec3 o = this.sol();
      double rot = rotation(t);
      for (int i = 0; i < 5; i++) {
         double bas = this.sur(12.6, rot + i * TAU / 5.0, 0.0).y - o.y;
         Vec3[] z = new Vec3[26];
         for (int k = 0; k < z.length; k++) {
            double s = debut + (fin - debut) * k / 25.0;
            double r2 = 12.6 * Math.pow(1.0 - s, 1.7) + r * 0.6 * s;
            double q = rot + i * TAU / 5.0 + s * 3.4 + 0.12 * Math.sin(t * 0.3 + s * 9.0);
            z[k] = auSol(o, r2, q, 0.3 + bas * (1.0 - s) + (c.y - o.y - r * 0.4) * Math.pow(s, 1.35));
         }

         p.ligne(z, 0.5, 0x90000C, 0.7, null, 0.6, 0.3);
         p.ligne(z, 0.2, C1, 0.9, null, 0.8, 0.12);
         p.ligne(z, 0.05, 0xFFB0B8, 0.9, null, 0.6, 0.03);
      }
   }

   private static Vec3 sphere(double u, double q) {
      return new Vec3(Math.sin(u) * Math.cos(q), Math.cos(u), Math.sin(u) * Math.sin(q));
   }

   /** Sphère sombre au bord incandescent, parcourue de veines ; seules les faces visibles sont tracées. */
   private static void boule(Pinceau p, Vec3 o, double r, double t, double a) {
      int m = 14;
      int k = 24;
      Vec3 oeil = p.vers(o);
      for (int i = 0; i < m; i++) {
         for (int j = 0; j < k; j++) {
            double q0 = TAU * j / k + t * 0.012;
            double q1 = TAU * (j + 1) / k + t * 0.012;
            Vec3 x = sphere(Math.PI * i / m, q0);
            Vec3 y = sphere(Math.PI * i / m, q1);
            Vec3 z = sphere(Math.PI * (i + 1) / m, q0);
            Vec3 w = sphere(Math.PI * (i + 1) / m, q1);
            double f = x.add(y).add(z).add(w).normalize().dot(oeil);
            if (f > -0.12) {
               double bord = Math.pow(1.0 - Math.max(0.0, f), 2.6);
               int rgb = melange(0x0C0104, 0xE01024, Math.min(1.0, bord * 1.1 + 0.05 * hasard(i, j, 0)));
               Vec3 s = o.add(x.scale(r));
               Vec3 u = o.add(w.scale(r));
               p.tri(s, o.add(y.scale(r)), u, rgb, a, a, a);
               p.tri(s, u, o.add(z.scale(r)), rgb, a, a, a);
            }
         }
      }

      for (int i = 0; i < 9; i++) {
         Vec3 avant = veine(i, 0, t);
         for (int n = 0; n < 22; n++) {
            Vec3 apres = veine(i, n + 1, t);
            double f = Math.min(1.0, avant.dot(oeil) * 2.5);
            if (f > 0.0) {
               double e = a * f * (0.35 + 0.65 * Math.max(0.0, Math.sin(t * 0.18 - n * 0.45 + i)));
               Vec3 de = o.add(avant.scale(r * 1.01));
               Vec3 vers = o.add(apres.scale(r * 1.01));
               p.trait(de, vers, 0.05 * r, C1, 0.7 * e, 0.7 * e, 0.05 * r);
               p.trait(de, vers, 0.013 * r, 0xFFA0A0, 0.9 * e, 0.9 * e, 0.013 * r);
            }

            avant = apres;
         }
      }
   }

   private static Vec3 veine(int i, int n, double t) {
      double u = 0.35 + 2.4 * n / 22.0;
      return sphere(u, TAU * i / 9.0 + t * 0.012 + 0.5 * Math.sin(u * 5.0 + i * 2.3) + 0.22 * Math.sin(u * 13.0 + i));
   }

   /** Lance de sang : fer à deux facettes, hampe fine, arête claire. pointe : bout du fer ; d : direction de la hampe. */
   private static void lance(Pinceau p, Vec3 pointe, Vec3 d, double l, double w, double a) {
      Vec3 s = d.cross(p.vers(pointe)).normalize().scale(w);
      Vec3 m = pointe.add(d.scale(l * 0.3));
      Vec3 b = pointe.add(d.scale(l));
      p.tri(pointe, m.add(s), b, 0x5C0010, a, a, a * 0.7);
      p.tri(pointe, m.subtract(s), b, 0xC01028, a, a, a * 0.7);
      p.trait(pointe, b, w * 0.3, C2, a, 0.3 * a, 0.01);
   }

   private void dessinerLances(Pinceau p, double t) {
      for (Lance l : this.lances) {
         double u = t - l.touche;
         if (u <= 24.0) {
            Vec3 but = l.cible != null && u < 0.0 ? l.cible.getPosition((float)this.pt) : l.but;
            Vec3 d = l.depart.subtract(but).normalize();
            if (u < 0.0) {
               double s = Math.pow(Math.max(0.0, 1.0 + u / EclipseDeSang.VOL), 1.6);
               Vec3 q = l.depart.lerp(but, s);
               lance(p, q, d, 3.4, 0.24, 1.0);
               Vec3 v = q.add(d.scale(s));
               p.trait(q, v, 0.02, 0xFF2038, 0.8, 0.7, 0.28);
               p.trait(v, q.add(d.scale(6.0 * s)), 0.28, 0xFF2038, 0.7, 0.0, 0.05);
            } else {
               this.plantee(p, l, but, d, u);
            }
         }
      }
   }

   private void plantee(Pinceau p, Lance l, Vec3 but, Vec3 d, double u) {
      double g = u < 14.0 ? 1.0 : 1.0 - (u - 14.0) / 10.0;
      lance(p, but.add(0.0, -0.3, 0.0), d.add(l.ix, 0.0, l.iz).normalize(), 3.4, 0.24, g);
      if (u < 9.0) {
         p.arc(but.add(0.0, 0.08, 0.0), 0.3 + 2.0 * sortir(u / 8.0), 0.16, 0xFF3050, 0.9 * (1.0 - u / 9.0));
         p.disque(but.add(0.0, 0.4, 0.0), 1.3, 0xFF2038, 0.8 * (1.0 - u / 9.0));
      }

      if (l.cible != null && u < 13.0) {
         // Le sang volé rejoint le lanceur.
         Vec3 h = but.add(0.0, 1.0, 0.0);
         Vec3 c = this.corps().add(0.0, 1.2, 0.0);
         double s1 = Math.min(1.0, u / 7.0);
         double s0 = Math.max(0.0, (u - 5.0) / 8.0);
         Vec3[] z = new Vec3[14];
         for (int k = 0; k < z.length; k++) {
            double s = s0 + (s1 - s0) * k / 13.0;
            z[k] = h.lerp(c, s).add(Math.sin(s * 7.0 + l.touche) * 0.3 * (1.0 - s), Math.sin(Math.PI * s) * 1.8, 0.0);
         }

         p.ligne(z, 0.16, C1, 0.8, null, 0.9, 0.06);
         p.ligne(z, 0.045, C2, 0.9, null, 1.0, 0.02);
      }
   }

   private void explosion(Pinceau p, double t, double l) {
      Vec3 o = this.sol();
      double pilier = enveloppe(l, 1.5, 12.0, 44.0);
      if (pilier > 0.0) {
         Vec3[] z = {o, o.add(0.0, 26.0, 0.0), o.add(0.0, 75.0, 0.0)};
         double w = (0.35 + 0.65 * pilier) * (1.0 + 0.06 * Math.sin(t * 2.0));
         p.ligne(z, 5.5 * w, 0xA00414, 0.55 * pilier, null, 0.0);
         p.ligne(z, 2.6 * w, 0xFF2038, 0.8 * pilier, null, 0.0);
         p.ligne(z, 0.9 * w, 0xFFE0E4, pilier, null, 0.0);
      }

      for (int i = 0; i < 4; i++) {
         double u = l - i * 5.0;
         if (u > 0.0 && u < 26.0) {
            double g = 1.0 - u / 26.0;
            p.arc(o.add(0.0, 5.0 + i * 9.0 + u * 0.5, 0.0), 1.5 + (7.0 - i) * sortir(u / 16.0), 0.3 * g + 0.05, i % 2 != 0 ? C2 : 0xFF2038, 0.9 * g);
         }

         u = l - i * 3.5;
         if (u > 0.0 && u < 20.0) {
            double r = 1.0 + (22.0 - i * 3.0) * sortir(u / 16.0);
            double g = 1.0 - u / 20.0;
            p.arc(o, r, 0.9 * g + 0.1, C1, 0.9 * g);
            p.arc(o, r, 0.2, 0xFFD0D4, g);
            p.mur(o, r, (i != 0 ? 2.0 : 5.0) * g + 0.5, 0xC00418, 0.75 * g);
         }
      }

      if (l < 7.0) {
         p.disque(o.add(0.0, 2.0, 0.0), 9.0 + l * 1.6, 0xFFE0E4, 1.0 - l / 7.0);
      }

      this.dome(p, o, t, l);
      this.fissures(p, t, l);
      this.epines(p, l);
   }

   private void dome(Pinceau p, Vec3 o, double t, double l) {
      if (l < 18.0) {
         double g = 1.0 - l / 18.0;
         double r = 17.0 * sortir(l / 12.0);
         for (int i = 0; i < 9; i++) {
            double q = Math.PI * i / 9.0 + t * 0.02;
            p.arc(o, r, 0.16, i % 2 != 0 ? C1 : 0xFF5068, 0.75 * g, 0.0, Math.PI, new Vec3(Math.cos(q), 0.0, Math.sin(q)), SOL);
         }

         for (double h : new double[]{0.35, 0.65, 0.88}) {
            p.arc(o.add(0.0, r * h, 0.0), r * Math.sqrt(1.0 - h * h), 0.12, C1, 0.7 * g);
         }
      }
   }

   private void fissures(Pinceau p, double t, double l) {
      double f = enveloppe(l, 3.0, 40.0, 78.0);
      if (f > 0.0) {
         for (int i = 0; i < 14; i++) {
            double longueur = (9.0 + 9.0 * hasard(i, 7, 0)) * sortir(l / 9.0);
            Vec3[] z = new Vec3[10];
            for (int k = 0; k < z.length; k++) {
               z[k] = this.sur(0.8 + longueur * k / 9.0, TAU * i / 14.0 + (hasard(i, k, 0) - 0.5) * 0.22 * Math.min(1.0, k / 2.0), 0.07);
            }

            p.ligne(z, 0.34, 0xA00414, 0.8 * f, SOL, 0.3 * f, 0.05);
            p.ligne(z, 0.09, 0xFF7080, f * (0.7 + 0.3 * Math.sin(t * 0.5 + i)), SOL, 0.3 * f, 0.02);
         }
      }
   }

   /** Trois couronnes d'épines jaillissent du sol, du centre vers le bord. */
   private void epines(Pinceau p, double l) {
      for (int e = 0; e < EPINES.length; e++) {
         int n = EPINES[e][0];
         for (int i = 0; i < n; i++) {
            double u = l - 1.0 - e * 2.5 - 2.0 * hasard(i, e, 0);
            double g = u < 0.0 ? 0.0 : 1.0 - Math.clamp((u - 40.0 + 6.0 * hasard(e, i, 0)) / 16.0, 0.0, 1.0);
            if (g > 0.0) {
               double q = TAU * (i + 0.5 * hasard(i, e, 2)) / n;
               Vec3 b = this.sur(EPINES[e][1] / 10.0 + 0.8 * hasard(i, e, 4), q, -0.1);
               Vec3 d = auSol(SOL, 0.3 + 0.45 * hasard(i, e, 5), q).normalize();
               double h = EPINES[e][2] / 10.0 * (0.65 + 0.6 * hasard(i, e, 6)) * sortir(u / 5.0);
               Vec3 s = d.cross(p.vers(b)).normalize().scale(0.36);
               Vec3 m = b.add(d.scale(h * 0.15));
               Vec3 pointe = b.add(d.scale(h));
               p.tri(b, m.add(s), pointe, 0x4C000C, g, g, g);
               p.tri(b, m.subtract(s), pointe, 0xB00C22, g, g, g);
               p.trait(b, pointe, 0.06, 0xFF8090, 0.9 * g, g, 0.01);
            }
         }
      }
   }

   // ------------------------------------------------------------ calculs

   /** Hasard toujours identique pour une même place, entre 0 et 1. */
   private static double hasard(int a, int b, int c) {
      double s = Math.sin(a * 127.1 + b * 311.7 + c * 74.7) * 43758.5453;
      return s - Math.floor(s);
   }

   private static int melange(int de, int vers, double t) {
      int out = 0;
      for (int bits = 16; bits >= 0; bits -= 8) {
         int a = de >> bits & 0xFF;
         int b = vers >> bits & 0xFF;
         out |= (int)(a + (b - a) * t) << bits;
      }

      return out;
   }
}
