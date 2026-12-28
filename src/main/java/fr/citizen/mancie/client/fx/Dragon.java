package fr.citizen.mancie.client.fx;

import static fr.citizen.mancie.client.fx.Pinceau.SOL;
import static fr.citizen.mancie.client.fx.Scene.melange;
import static fr.citizen.mancie.client.fx.Scene.pic;

import fr.citizen.mancie.client.DragonWings;
import fr.citizen.mancie.client.WingPose;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** Dragon articulé : cou, corps, queue, tête à mâchoire, ailes. Porté de dragon() dans outils/apercu-particules/hereditaires.js. */
public final class Dragon {
   public enum Style {
      GLACE(0x1C4FA8, 0x9CD8FF, 0x2878E8, 0xB0E8FF, 0xF4FDFF, 0xEAFFFF, 0x58B8FF),
      LAVE(0x2E262E, 0x5C4A50, 0x3A2C30, 0x8A7068, 0xFFA050, 0xFFD060, 0xFF2008),
      OMBRE(0x1C1438, 0x342462, 0x221848, 0x4A3490, 0xA070FF, 0xC8FF60, 0x8A4DFF);

      public final int corps;
      public final int ventre;
      final int crete;
      final int creteClaire;
      final int pointe;
      final int oeil;
      final int lueur;

      Style(int corps, int ventre, int crete, int creteClaire, int pointe, int oeil, int lueur) {
         this.corps = corps;
         this.ventre = ventre;
         this.crete = crete;
         this.creteClaire = creteClaire;
         this.pointe = pointe;
         this.oeil = oeil;
         this.lueur = lueur;
      }
   }

   /** Bouche, et direction du museau. */
   public record Tete(Vec3 gueule, Vec3 avant) {
   }

   private static final double[][] CORPS = {
      {-3.5, 0.95, 0.22}, {-3.0, 0.9, 0.24}, {-2.4, 0.68, 0.27}, {-1.8, 0.4, 0.33}, {-1.1, 0.12, 0.46}, {-0.4, 0.0, 0.6}, {0.4, -0.02, 0.62}, {1.2, 0.0, 0.5}, {2.0, 0.03, 0.34}
   };
   private static final double[][] CORPS_FURIE = {{-1.9, 0.12, 0.3}, {-1.3, 0.1, 0.42}, {-0.6, 0.02, 0.56}, {0.1, 0.0, 0.6}, {0.9, 0.0, 0.5}, {1.7, 0.0, 0.34}};
   private static final double ENVERGURE = 1.55;

   private final Pinceau p;
   private final Vec3 o;
   private final Vec3 d;
   private final Vec3 r;
   private final Vec3 u;
   private final Style st;
   private final double f;
   private final double t;
   private final double k;
   private final double gueule;
   private final double bat;
   private final double[][] profil;
   private final boolean furie;

   private Dragon(Pinceau p, Vec3 o, Vec3 cap, Style st, double f, double t, double k, double gueule, double penche, double vite) {
      this.p = p;
      this.o = o;
      this.d = cap.normalize();
      Vec3 r0 = this.d.cross(Math.abs(this.d.y) > 0.97 ? new Vec3(1.0, 0.0, 0.0) : SOL).normalize();
      Vec3 u0 = r0.cross(this.d);
      double c = Math.cos(penche);
      double s = Math.sin(penche);
      this.r = r0.scale(c).add(u0.scale(s));
      this.u = u0.scale(c).subtract(r0.scale(s));
      this.st = st;
      this.f = f;
      this.t = t;
      this.k = k;
      this.gueule = gueule;
      this.bat = Math.cos(t * vite);
      this.furie = st == Style.OMBRE;
      this.profil = this.furie ? CORPS_FURIE : CORPS;
   }

   /** Dragon volant. o : poitrine ; cap : direction du vol ; k : échelle ; gueule : ouverture ; penche : inclinaison du virage. */
   public static Tete voler(Pinceau p, Vec3 o, Vec3 cap, Style st, double f, double t, double k, double gueule, double penche, double pique, double vite) {
      Dragon g = new Dragon(p, o, cap, st, f, t, k, gueule, penche, vite);
      if (f > 0.0) {
         p.disque(o, 6.5 * k, st.lueur, 0.3 * f);
         List<Scene.Part> parts = new ArrayList<>();
         List<Vec3> axe = new ArrayList<>();
         List<Double> rayons = new ArrayList<>();
         g.epine(axe, rayons);
         parts.add(new Scene.Part(p.loin(o), () -> g.corps(axe, rayons, null)));
         parts.add(new Scene.Part(p.loin(g.tete(0.0, 0.0, -0.6, 0.0)), g::dessinerTete));
         for (int s = -1; s <= 1; s += 2) {
            int cote = s;
            WingPose w = g.pose(cote, penche, pique, vite);
            parts.add(new Scene.Part(w.arm[2].length(), () -> g.aile(w)));
         }

         Scene.tracer(parts);
      }

      return g.bouche();
   }

   /** Buste colossal : la tête est au point donné et le cou descend jusqu'à la base. */
   public static Tete buste(Pinceau p, Vec3 tete, Vec3 cap, Vec3 base, double t, double k, double gueule) {
      Dragon g = new Dragon(p, tete, cap, Style.LAVE, 1.0, t, k, gueule, 0.0, 0.13);
      Vec3 o = tete.subtract(g.u.scale(0.95 * k)).subtract(g.d.scale(3.5 * k));
      Dragon h = new Dragon(p, o, cap, Style.LAVE, 1.0, t, k, gueule, 0.0, 0.13);
      p.disque(o, 6.5 * k, Style.LAVE.lueur, 0.16);
      Vec3 a = h.m(0.0, CORPS[0][1], CORPS[0][0] + 0.1);
      Vec3 c1 = a.subtract(h.d.scale(2.2 * k));
      Vec3 c2 = base.add(0.0, a.distanceTo(base) * 0.55, 0.0);
      List<Vec3> axe = new ArrayList<>();
      List<Double> rayons = new ArrayList<>();
      for (int i = 0; i < 18; i++) {
         double e = i / 17.0;
         double v = 1.0 - e;
         axe.add(a.scale(v * v * v).add(c1.scale(3.0 * v * v * e)).add(c2.scale(3.0 * v * e * e)).add(base.scale(e * e * e)));
         rayons.add(k * (0.24 + 0.42 * e));
      }

      List<Scene.Part> parts = new ArrayList<>();
      parts.add(new Scene.Part(p.loin(o), () -> h.corps(axe, rayons, base)));
      parts.add(new Scene.Part(p.loin(h.tete(0.0, 0.0, -0.6, 0.0)), h::dessinerTete));
      Scene.tracer(parts);
      return h.bouche();
   }

   private Tete bouche() {
      return new Tete(this.tete(0.0, 0.0, -1.4, 0.0), this.tete(0.0, -0.1, -2.0, 0.0).subtract(this.tete(0.0, 0.0, -1.0, 0.0)).normalize());
   }

   private Vec3 m(double x, double y, double z) {
      return this.o.add(this.r.scale(x * this.k)).add(this.u.scale(y * this.k)).add(this.d.scale(-z * this.k));
   }

   private double onde(double z) {
      return 0.16 * Math.sin(this.t * 0.12 - z * 0.75);
   }

   private Vec3 tete(double x, double y, double z, double angle) {
      double zt = this.profil[0][0];
      double c = Math.cos(angle);
      double s = Math.sin(angle);
      return this.m(this.onde(zt) * -zt * 0.25 + x * (this.furie ? 1.5 : 1.0), this.profil[0][1] - 0.1 * this.bat + y * c + z * s, zt + z * c - y * s);
   }

   private void epine(List<Vec3> axe, List<Double> rayons) {
      for (double[] e : this.profil) {
         axe.add(this.m(this.onde(e[0]) * Math.max(0.0, -e[0]) * 0.25, e[1] - 0.1 * this.bat, e[0]));
         rayons.add(e[2] * this.k);
      }

      double z0 = this.profil[this.profil.length - 1][0];
      int n = this.furie ? 9 : 14;
      for (int i = 1; i <= n; i++) {
         double z = z0 + i * 0.42;
         axe.add(this.m(this.onde(z) * i * 0.28, 0.03 - 0.1 * this.bat + 0.05 * i * Math.sin(this.t * 0.09 - i * 0.35), z));
         rayons.add(this.k * (0.03 + 0.3 * Math.pow(1.0 - (double)i / n, 1.1)));
      }
   }

   private void corps(List<Vec3> axe, List<Double> rayons, Vec3 base) {
      Vec3[] q = axe.toArray(Vec3[]::new);
      double[] w = rayons.stream().mapToDouble(Double::doubleValue).toArray();
      int n = q.length - 1;
      Scene.tube(this.p, q, w, this.st.corps, this.st.ventre, this.f, 9);
      if (!this.furie) {
         for (int i = 1; i < n; i++) {
            Vec3 suite = q[i + 1].subtract(q[i]).normalize();
            double l = this.k * (i < 5 || base != null ? 0.42 : 0.62 - 0.5 * i / n);
            Vec3 dos = base != null ? suite.cross(this.r).normalize() : this.u;
            pic(this.p, q[i].add(dos.scale(w[i] * 0.75)), dos.add(suite.scale(0.75)).normalize(), l, 0.09 * this.k, this.st.crete, this.st.creteClaire, this.st.pointe, this.f, 0.12);
         }
      }

      if (this.st == Style.LAVE) {
         this.veines(q, w);
      }

      if (base == null) {
         Vec3 bout = q[n].subtract(q[n - 1]).normalize();
         for (double s : this.furie ? new double[]{1.0, -1.0} : new double[]{0.0, 0.6, -0.6}) {
            pic(
               this.p, q[n], bout.add(this.r.scale(s * (this.furie ? 1.1 : 1.0))).normalize(), this.k * (s != 0.0 ? 0.75 : 1.0), 0.16 * this.k,
               this.st.crete, this.st.creteClaire, this.st.pointe, this.f, 0.4
            );
         }

         this.pattes();
      }
   }

   private void veines(Vec3[] q, double[] w) {
      for (int s = -1; s <= 1; s += 2) {
         Vec3 avant = null;
         for (int i = 1; i < q.length - 1; i++) {
            Vec3 c = q[i].add(this.r.scale(s * w[i] * 0.95)).add(this.u.scale(w[i] * 0.35 * Math.sin(i * 2.1)));
            if (avant != null) {
               double e = Math.max(0.0, Math.sin(this.t * 0.25 - (i - 1) * 0.55));
               double a = (0.3 + 0.7 * e * e) * this.f;
               this.p.trait(avant, c, 0.09 * this.k, 0xFF2008, 0.6 * a, 0.6 * a, 0.09 * this.k);
               this.p.trait(avant, c, 0.025 * this.k, 0xFFB060, a, a, 0.025 * this.k);
            }

            avant = c;
         }
      }
   }

   private void pattes() {
      for (double[] h : new double[][]{{-0.7, -0.4}, {1.2, -0.35}}) {
         for (int s = -1; s <= 1; s += 2) {
            Vec3 hanche = this.m(s * 0.42, h[1] + 0.1, h[0]);
            Vec3 genou = this.m(s * 0.6, h[1] - 0.4, h[0] + 0.45);
            Vec3 pied = this.m(s * 0.55, h[1] - 0.65, h[0] + 0.05);
            this.p.os(hanche, genou, 0.17 * this.k, 0.11 * this.k, this.st.corps, this.f);
            this.p.os(genou, pied, 0.1 * this.k, 0.06 * this.k, this.st.ventre, this.f);
            for (int c = -1; c <= 1; c++) {
               this.p.os(pied, this.m(s * 0.55 + c * 0.12, h[1] - 0.78, h[0] - 0.22), 0.04 * this.k, 0.004, this.st.pointe, this.f);
            }
         }
      }
   }

   private Vec3[] coupe(double l, double b, double h, double z, double a) {
      return new Vec3[]{this.tete(-l, b, z, a), this.tete(l, b, z, a), this.tete(l, h, z, a), this.tete(-l, h, z, a)};
   }

   /** Tronc de pyramide entre deux coupes. */
   private void bloc(Vec3[] a, Vec3[] b, int rgb) {
      List<Vec3[]> faces = new ArrayList<>();
      faces.add(a);
      faces.add(b);
      for (int i = 0; i < 4; i++) {
         int j = (i + 1) % 4;
         faces.add(new Vec3[]{a[i], a[j], b[j], b[i]});
      }

      faces.sort((x, y) -> Double.compare(this.p.loin(y[0].lerp(y[2], 0.5)), this.p.loin(x[0].lerp(x[2], 0.5))));
      for (Vec3[] q : faces) {
         Vec3 n = q[2].subtract(q[0]).cross(q[3].subtract(q[1])).normalize();
         int c = melange(rgb, rgb, 0.0, 0.55 + 0.8 * Math.max(Scene.jour(n), Scene.jour(n.scale(-1.0))));
         this.p.tri(q[0], q[1], q[2], c, this.f, this.f, this.f);
         this.p.tri(q[0], q[2], q[3], c, this.f, this.f, this.f);
      }
   }

   private void dessinerTete() {
      double g = 0.75 * this.gueule;
      double haut = g * 0.25;
      int peau = melange(this.st.corps, this.st.ventre, 0.45, 1.0);
      this.bloc(this.coupe(0.2, -0.24, -0.1, 0.05, -g), this.coupe(0.09, -0.14, -0.06, this.furie ? -0.95 : -1.35, -g), this.st.corps);
      if (this.gueule > 0.05) {
         this.p.disque(this.tete(0.0, -0.05, -0.75, -g / 2.0), 0.55 * this.k * this.gueule, this.st.lueur, 0.9 * this.f);
         this.p.disque(this.tete(0.0, -0.05, -0.6, -g / 2.0), 0.22 * this.k * this.gueule, 0xFFFFFF, 0.8 * this.f);
      }

      this.bloc(this.coupe(0.27, -0.1, 0.3, 0.15, haut), this.coupe(0.24, -0.08, 0.26, -0.5, haut), peau);
      this.bloc(this.coupe(0.24, -0.08, 0.2, -0.5, haut), this.coupe(0.1, -0.05, 0.07, this.furie ? -1.0 : -1.45, haut), peau);
      for (int s = -1; s <= 1; s += 2) {
         if (this.furie) {
            Vec3 oreille = this.r.scale(s * 0.7).add(this.u.scale(0.55)).subtract(this.d).normalize();
            pic(this.p, this.tete(s * 0.17, 0.22, 0.05, 0.0), oreille, 0.85 * this.k, 0.13 * this.k, this.st.crete, this.st.creteClaire, this.st.pointe, this.f, 0.4);
         } else {
            this.corne(s);
            if (this.gueule > 0.1) {
               this.dents(s, g);
            }
         }

         Vec3 oeil = this.tete(s * 0.255, 0.15, -0.42, haut);
         this.p.disque(oeil, 0.24 * this.k, this.st.oeil, 0.9 * this.f);
         this.p.disque(oeil, 0.09 * this.k, 0xFFFFFF, this.f);
      }
   }

   private void corne(int s) {
      Vec3 q = this.tete(s * 0.17, 0.26, 0.05, 0.0);
      Vec3 e = this.r.scale(s * 0.45).add(this.u.scale(0.7)).subtract(this.d).normalize();
      for (int i = 0; i < 5; i++) {
         Vec3 v = q.add(e.scale(0.32 * this.k));
         this.p.os(q, v, 0.1 * this.k * (1.0 - i / 5.0), Math.max(0.0, 0.1 * this.k * (0.8 - i / 5.0)), i < 3 ? this.st.creteClaire : this.st.pointe, this.f);
         q = v;
         e = e.add(this.u.add(this.d.scale(0.8)).scale(0.16)).normalize();
      }

      pic(
         this.p, this.tete(s * 0.26, 0.02, 0.0, 0.0), this.r.scale(s).subtract(this.d.scale(0.9)).normalize(), 0.5 * this.k, 0.08 * this.k,
         this.st.crete, this.st.creteClaire, this.st.pointe, this.f, 0.12
      );
   }

   private void dents(int s, double g) {
      for (int i = 0; i < 4; i++) {
         pic(this.p, this.tete(s * (0.2 - i * 0.03), -0.06, -0.55 - i * 0.24, g * 0.25), this.u.scale(-1.0), 0.17 * this.k, 0.035 * this.k, 0xE8E0D8, 0xFFFFFF, 0xFFFFFF, this.f, 0.12);
         pic(this.p, this.tete(s * (0.15 - i * 0.02), -0.1, -0.5 - i * 0.22, -g), this.u, 0.14 * this.k, 0.03 * this.k, 0xE8E0D8, 0xFFFFFF, 0xFFFFFF, this.f, 0.12);
      }
   }

   // ------------------------------------------------------------ ailes

   /** Aile posée dans le monde, en coordonnées relatives à la caméra. */
   private WingPose pose(int s, double penche, double pique, double vite) {
      WingPose w = new WingPose(
         new WingPose.State(1.0F, 1.0F, (float)pique, (float)(s * penche * 0.5), (float)(this.t * vite), (float)(0.62 * (1.0 - pique)), -1.0F, (float)this.t, 0.0F)
      );
      this.placer(w.arm, s);
      this.placer(w.claw, s);
      for (Vector3f[] doigt : w.fingers) {
         this.placer(doigt, s);
      }

      for (Vector3f[][] voile : w.skins) {
         for (Vector3f[] rang : voile) {
            this.placer(rang, s);
         }
      }

      return w;
   }

   private void placer(Vector3f[] points, int s) {
      for (Vector3f v : points) {
         Vec3 q = this.m(s * (0.32 + v.x * ENVERGURE), 0.28 - 0.1 * this.bat + (v.z - 0.16) * ENVERGURE, -0.35 - (v.y - 1.3) * ENVERGURE).subtract(this.p.oeil());
         v.set((float)q.x, (float)q.y, (float)q.z);
      }
   }

   private Vec3 monde(Vector3f v) {
      return new Vec3(v.x, v.y, v.z).add(this.p.oeil());
   }

   private void aile(WingPose w) {
      double e = ENVERGURE * this.k * 0.8;
      int os = this.furie ? 0x221648 : 0xE8F8FF;
      if (this.furie) {
         this.voile(w);
      } else {
         DragonWings.glace(w, (float)this.f, (float)this.t, (float)e, this.p::brut);
      }

      Vec3[] bras = {this.monde(w.arm[0]), this.monde(w.arm[1]), this.monde(w.arm[2])};
      this.p.os(bras[0], bras[1], 0.2 * this.k, 0.15 * this.k, os, this.f);
      this.p.os(bras[1], bras[2], 0.14 * this.k, 0.105 * this.k, os, this.f);
      this.p.os(this.monde(w.claw[0]), this.monde(w.claw[1]), 0.045 * e, 0.004 * e, os, this.f);
      for (Vector3f[] doigt : w.fingers) {
         for (int i = 0; i < 3; i++) {
            this.p.os(this.monde(doigt[i]), this.monde(doigt[i + 1]), 0.07 * this.k * (1.0 - i * 0.28), 0.07 * this.k * (0.72 - i * 0.28), os, this.f);
         }
      }
   }

   /** Membrane lisse de la Furie. */
   private void voile(WingPose w) {
      for (Vector3f[][] g : w.skins) {
         int n = g.length - 1;
         for (int i = 0; i < n; i++) {
            double a = this.f * (0.94 - 0.2 * i / n);
            double b = this.f * (0.94 - 0.2 * (i + 1) / n);
            for (int j = 0; j < g[0].length - 1; j++) {
               Vec3 q0 = this.monde(g[i][j]);
               Vec3 q1 = this.monde(g[i][j + 1]);
               Vec3 q2 = this.monde(g[i + 1][j]);
               Vec3 q3 = this.monde(g[i + 1][j + 1]);
               Vec3 normale = q3.subtract(q0).cross(q2.subtract(q1)).normalize();
               int c = melange(0x160E34, 0x4A2C98, (i + 0.5) / n, 0.5 + 0.75 * Math.max(Scene.jour(normale), Scene.jour(normale.scale(-1.0))));
               this.p.tri(q0, q1, q3, c, a, a, b);
               this.p.tri(q0, q3, q2, c, a, b, b);
               if (i == n - 1) {
                  this.p.os(q2, q3, 0.014, 0.014, 0x9A60FF, 0.8 * this.f);
               }
            }
         }
      }
   }
}
