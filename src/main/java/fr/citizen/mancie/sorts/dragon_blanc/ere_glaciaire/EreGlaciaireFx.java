package fr.citizen.mancie.sorts.dragon_blanc.ere_glaciaire;

import static fr.citizen.mancie.client.fx.Pinceau.SOL;

import fr.citizen.mancie.client.fx.Ambiance;
import fr.citizen.mancie.client.fx.Animation;
import fr.citizen.mancie.client.fx.Dragon;
import fr.citizen.mancie.client.fx.Pinceau;
import fr.citizen.mancie.client.fx.Scene;
import fr.citizen.mancie.network.SpellVisualPayload;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Ère Glaciaire : une vague de glace file devant le lanceur, un dragon sur sa crête, se fige, puis se brise. */
@Animation("ere_glaciaire")
public final class EreGlaciaireFx extends Scene {
   private static final int BRIS = EreGlaciaire.GLACE_BRIS;
   private static final double[][] PROFIL = {{-7.5, 0.0}, {-5.6, 0.9}, {-3.8, 2.5}, {-2.3, 4.6}, {-0.9, 6.8}, {0.8, 8.5}, {2.9, 9.2}, {4.8, 8.6}, {5.9, 7.1}};
   private static final int COLONNES = 18;
   private static final double[][] BLOC = {{-0.7, -0.6}, {0.75, -0.5}, {0.6, 0.7}, {-0.65, 0.6}};
   private static final int[] BLEUS = {0x6AB8F0, 0xB8E8FF, 0x8CD0FF, 0x4A98E0};
   private final List<Pousse> champ = new ArrayList<>();
   private final List<Eclat> blocs = new ArrayList<>();
   private final Map<LivingEntity, Integer> pris = new LinkedHashMap<>();

   private record Pousse(Vec3 b, double z, Vec3 d, double h, double w) {
   }

   private record Eclat(Vec3 p, double sol, Vec3 v, double h, double w, double s) {
   }

   public EreGlaciaireFx(SpellVisualPayload p) {
      super(p);
   }

   private double base(double z) {
      return this.pose(0.0, 0.0, z).y - this.loc(0.0, 0.0, 0.0).y;
   }

   @Override
   public boolean tick() {
      int a = this.age;
      if (a < BRIS && this.mort()) {
         return false;
      }

      this.preparer();
      double z = EreGlaciaire.vague(a);
      double demi = EreGlaciaire.couloir(z);
      if (this.champ.isEmpty()) {
         for (int i = 0; i < 120; i++) {
            double zz = 1.0 + this.alea() * 26.0;
            Vec3 b = this.pose((this.alea() * 2.0 - 1.0) * EreGlaciaire.couloir(zz), -0.1, zz);
            this.champ.add(new Pousse(b, zz, this.axe(this.gauss() * 0.25, 1.0, 0.5 + this.alea() * 0.4).normalize(), 0.5 + this.alea() * 1.5, 0.12 + this.alea() * 0.14));
         }
      }

      if (a > EreGlaciaire.GLACE_DEPART && a < 80) {
         Ambiance.secouer(this.pres() * 0.07);
         double y = this.base(z);
         for (int i = 0; i < 8; i++) {
            Vec3 v = this.loc((this.alea() * 2.0 - 1.0) * demi, y + 0.5 + this.alea() * 6.0, z + 3.0 + this.alea() * 2.0);
            this.un(i < 3 ? ParticleTypes.CLOUD : ParticleTypes.SNOWFLAKE, v, this.axe(this.gauss() * 0.1, 0.12, 0.3));
         }

         this.glow(this.loc((this.alea() * 2.0 - 1.0) * demi, y + 7.0, z + 2.0), 0xE0F6FF, 0.3, 0.8, 14, this.axe(0.0, 0.05, 0.2));
         for (LivingEntity e : this.proies(this.loc(0.0, 0.0, 14.0), 24.0, 8.0)) {
            Vec3 v = e.position().subtract(this.origin);
            double ez = v.dot(this.devant);
            if (ez > 0.0 && ez < z + 3.5 && Math.abs(v.dot(this.gauche)) < EreGlaciaire.couloir(ez) + 0.5 && this.pris.putIfAbsent(e, a) == null) {
               this.gerbe(e.position().add(0.0, 1.0, 0.0), 14, 0xC8ECFF, 0.24, 0.14, 12);
            }
         }
      }

      if (a > 80 && a < BRIS) {
         for (int i = 0; i < 2; i++) {
            this.un(ParticleTypes.SNOWFLAKE, this.loc((this.alea() * 2.0 - 1.0) * 12.0, 9.0 * this.alea() + 2.0, 8.0 + this.alea() * 24.0), new Vec3(0.03, -0.06, 0.0));
         }
      }

      if (a == BRIS) {
         this.briser();
      }

      if (a == BRIS || a == BRIS + 1) {
         Ambiance.secouer(this.pres() * 0.2);
      }

      return a < BRIS + 60;
   }

   private void briser() {
      double y = this.base(27.0);
      for (int i = 0; i < 90; i++) {
         double s = this.alea();
         Vec3 p = this.loc((this.alea() * 2.0 - 1.0) * 11.0, y + 1.0 + s * 8.0, 21.0 + s * 10.0);
         Vec3 v = this.axe(this.gauss() * 0.06, this.alea() * 0.08, 0.05 + this.alea() * 0.16);
         this.blocs.add(new Eclat(p, this.poser(p.add(v.scale(18.0)), 0.15).y, v, 1.0 + this.alea() * 2.4, 0.4 + this.alea() * 0.65, this.alea() * 9.0));
      }

      for (int i = 0; i < 50; i++) {
         this.un(ParticleTypes.CLOUD, this.loc((this.alea() * 2.0 - 1.0) * 12.0, y + this.alea() * 2.0, 22.0 + this.alea() * 9.0), this.axe(this.gauss() * 0.15, 0.03, 0.1));
      }

      for (LivingEntity e : this.pris.keySet()) {
         if (e.isAlive()) {
            this.gerbe(e.position().add(0.0, 1.0, 0.0), 16, 0xE0F6FF, 0.3, 0.3, 14, 0.2);
         }
      }
   }

   @Override
   public void dessiner(Pinceau p, double t) {
      double froid = 0.3 * borne(t / 30.0) * (1.0 - borne((t - BRIS - 18.0) / 40.0));
      p.voile(0x4C6B8A, froid * pres(p.oeil(), this.origin));
      double z = EreGlaciaire.vague(t);
      double f = 1.0 - borne((t - BRIS - 18.0) / 40.0);
      if (z > 0.0) {
         this.chemin(p, z, f);
         for (Pousse q : this.champ) {
            if (z > q.z) {
               p.cristal(q.b, q.d, q.h * sortir((z - q.z) / 3.0), q.w, 0.9 * f);
            }
         }
      }

      if (t < BRIS) {
         for (Map.Entry<LivingEntity, Integer> e : this.pris.entrySet()) {
            if (e.getKey().isAlive()) {
               this.gangue(p, e.getKey(), sortir((t - e.getValue()) / 6.0));
            }
         }

         if (t > EreGlaciaire.GLACE_DEPART - 1) {
            this.vague(p, t, z);
         }
      }

      double l = t - BRIS;
      for (Eclat e : this.blocs) {
         if (l > 0.0) {
            double y = e.p.y + e.v.y * l - 0.03 * l * l;
            double w = y > e.sol ? e.s + l * 0.18 : e.s;
            Vec3 q = new Vec3(e.p.x + e.v.x * Math.min(l, 18.0), Math.max(e.sol, y), e.p.z + e.v.z * Math.min(l, 18.0));
            p.cristal(q, new Vec3(Math.sin(w), 0.5 + Math.cos(w) * 0.5, Math.cos(w * 0.7)).normalize(), e.h, e.w, 0.95 * (1.0 - borne((l - 30.0) / 28.0)));
         }
      }
   }

   /** Sol gelé aux bords fondus, parcouru de fêlures. */
   private void chemin(Pinceau p, double z, double f) {
      int n = 28;
      double v = 0.55 * f;
      Vec3[][] g = new Vec3[n + 1][5];
      for (int i = 0; i <= n; i++) {
         double zz = z * i / n;
         double demi = EreGlaciaire.couloir(zz);
         g[i][0] = this.pose(demi + 1.2 + 1.6 * hasard(i / 2, 2), 0.05, zz);
         g[i][1] = this.pose(demi, 0.05, zz);
         g[i][2] = this.pose(0.0, 0.05, zz);
         g[i][3] = this.pose(-demi, 0.05, zz);
         g[i][4] = this.pose(-demi - 1.2 - 1.6 * hasard(i / 2, 0), 0.05, zz);
      }

      double[] op = {0.0, v, v, v, 0.0};
      for (int i = 0; i < n; i++) {
         int rgb = i / 2 % 2 != 0 ? 0x8CC8F0 : 0x6CB0E4;
         for (int j = 0; j < 4; j++) {
            p.tri(g[i][j], g[i][j + 1], g[i + 1][j + 1], rgb, op[j], op[j + 1], op[j + 1]);
            p.tri(g[i][j], g[i + 1][j + 1], g[i + 1][j], rgb, op[j], op[j + 1], op[j]);
         }
      }

      for (int i = 0; i < 9; i++) {
         Vec3[] q = new Vec3[9];
         for (int k = 0; k < 9; k++) {
            q[k] = this.pose((hasard(i, 0) * 2.0 - 1.0) * (4.0 + 0.03 * z * k) + (hasard(i, k) - 0.5) * 1.6, 0.08, z * k / 8.0);
         }

         p.ligne(q, 0.05, 0xF4FDFF, 0.8 * f, SOL);
      }
   }

   private void gangue(Pinceau p, LivingEntity e, double g) {
      Vec3 b = position(e, this.pt);
      double l = Math.max(0.6, e.getBbWidth()) / 0.6;
      double h = e.getBbHeight() * 1.3 * g;
      for (int i = 0; i < 4; i++) {
         double[] s = BLOC[i];
         double[] u = BLOC[(i + 1) % 4];
         Vec3 a0 = b.add(s[0] * l, 0.0, s[1] * l);
         Vec3 b0 = b.add(u[0] * l, 0.0, u[1] * l);
         Vec3 c = b.add(s[0] * l * 0.7, h, s[1] * l * 0.7);
         Vec3 d = b.add(u[0] * l * 0.7, h * 0.92, u[1] * l * 0.7);
         p.tri(a0, b0, d, BLEUS[i], 0.5, 0.5, 0.5);
         p.tri(a0, d, c, BLEUS[i], 0.5, 0.5, 0.5);
         p.ligne(new Vec3[]{a0, c, d}, 0.035, 0xF4FDFF, 0.9, null);
      }
   }

   private record Face(double loin, Vec3 a, Vec3 b, Vec3 c, int rgb) {
   }

   private void vague(Pinceau p, double t, double z) {
      double fige = borne((t - 74.0) / 10.0);
      double pousse = sortir((t - 15.0) / 26.0);
      double taille = 0.55 + 0.45 * borne(z / 24.0);
      double demi = 4.5 + 0.27 * z;
      double sol = this.base(Math.max(0.0, z));
      int rangs = PROFIL.length;
      Vec3[][] g = new Vec3[COLONNES + 1][rangs];
      for (int i = 0; i <= COLONNES; i++) {
         double x = (double)i / COLONNES * 2.0 - 1.0;
         double bord = Math.sqrt(1.0 - 0.72 * x * x);
         double houle = 1.0 + (1.0 - fige) * 0.07 * Math.sin(t * 0.35 + i * 1.3);
         for (int k = 0; k < rangs; k++) {
            g[i][k] = this.loc(
               x * demi + (hasard(i, k) - 0.5) * 0.5,
               sol + PROFIL[k][1] * taille * pousse * bord * houle * (0.9 + 0.22 * hasard(i, 3)),
               z + PROFIL[k][0] * taille * (0.6 + 0.4 * bord) - 2.6 * x * x + (hasard(k, i) - 0.5) * 0.4
            );
         }
      }

      List<Face> faces = new ArrayList<>();
      for (int i = 0; i < COLONNES; i++) {
         for (int k = 0; k < rangs - 1; k++) {
            this.face(p, faces, g[i][k], g[i + 1][k], g[i + 1][k + 1], i, k);
            this.face(p, faces, g[i][k], g[i + 1][k + 1], g[i][k + 1], i, k);
         }
      }

      faces.sort((x, y) -> Double.compare(y.loin, x.loin));
      for (Face q : faces) {
         p.tri(q.a, q.b, q.c, q.rgb, 0.93, 0.93, 0.93);
      }

      for (int i = 0; i <= COLONNES; i++) {
         p.cristal(g[i][8], this.axe((hasard(i, 2) - 0.5) * 0.3, -1.0, 0.35).normalize(), (0.9 + 1.6 * hasard(i, 11)) * pousse, 0.24, 0.95);
         p.cristal(g[i][6], this.axe((hasard(i, 5) - 0.5) * 0.5, 1.0, 0.7).normalize(), 0.8 + 1.5 * hasard(i, 12), 0.22, 0.95);
         if (i > 0) {
            p.trait(g[i - 1][7], g[i][7], 0.12, 0xF4FDFF, 0.9, 0.9, 0.12);
         }
      }

      // Le dragon tire la vague, puis reste pris dedans en plein élan.
      double td = Math.min(t, 80.0);
      Vec3 o = this.loc(0.0, sol + 9.6 * taille * pousse + 0.5, z + 3.2);
      Dragon.voler(p, o, this.axe(0.12 * Math.sin(td * 0.07), -0.05, 1.0), Dragon.Style.GLACE, borne((t - 24.0) / 8.0), td, 1.9, 0.9, 0.18 * Math.sin(td * 0.09), 0.0, 0.13);
   }

   private void face(Pinceau p, List<Face> faces, Vec3 a, Vec3 b, Vec3 c, int i, int k) {
      Vec3 n = b.subtract(a).cross(c.subtract(a)).normalize();
      double jour = Math.abs(n.dot(this.axe(0.4, 0.8, -0.45).normalize()));
      faces.add(new Face(p.loin(a), a, b, c, melange(0x1A58B0, 0xC8F0FF, borne(0.75 * k / 7.0 + 0.3 * hasard(i, k, 3)), 0.6 + 0.6 * jour)));
   }
}
