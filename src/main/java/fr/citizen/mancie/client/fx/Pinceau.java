package fr.citizen.mancie.client.fx;

import com.mojang.blaze3d.vertex.BufferBuilder;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import java.util.function.IntToDoubleFunction;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Dessine rubans, arcs, murs et surfaces autour de la caméra. Les points reçus sont dans le monde. */
public final class Pinceau {
   public static final double TAU = Math.PI * 2.0;
   public static final Vec3 SOL = new Vec3(0.0, 1.0, 0.0);
   private static final Vec3 X = new Vec3(1.0, 0.0, 0.0);
   private static final Vec3 Z = new Vec3(0.0, 0.0, 1.0);
   private static final int TAILLE = 7;
   private static final float VOILE = 0.18F;
   private final Vec3 eye;
   /** Lumière (mélange additif), puis surfaces colorées (transparence normale), lisibles aussi de jour. */
   private final FloatArrayList lumiere = new FloatArrayList();
   private final FloatArrayList plein = new FloatArrayList();

   public Pinceau(Vec3 eye) {
      this.eye = eye;
   }

   public boolean vide(boolean additif) {
      return (additif ? this.lumiere : this.plein).isEmpty();
   }

   public void ecrire(BufferBuilder b, Matrix4f m, boolean additif) {
      FloatArrayList f = additif ? this.lumiere : this.plein;
      for (int i = 0; i < f.size(); i += TAILLE) {
         b.addVertex(m, f.getFloat(i), f.getFloat(i + 1), f.getFloat(i + 2))
            .setColor(f.getFloat(i + 3), f.getFloat(i + 4), f.getFloat(i + 5), f.getFloat(i + 6));
      }
   }

   public static Vec3 auSol(Vec3 o, double r, double q, double y) {
      return new Vec3(o.x + Math.cos(q) * r, o.y + y, o.z + Math.sin(q) * r);
   }

   public static Vec3 auSol(Vec3 o, double r, double q) {
      return auSol(o, r, q, 0.0);
   }

   private void v(FloatArrayList out, Vec3 p, int rgb, double a) {
      double x = p.x - this.eye.x;
      double y = p.y - this.eye.y;
      double z = p.z - this.eye.z;
      // Tout près de la caméra l'effet s'estompe, pour ne pas aveugler le lanceur en première personne.
      double proche = Math.clamp(Math.sqrt(x * x + y * y + z * z) - 0.35, 0.0, 1.0);
      out.add((float)x);
      out.add((float)y);
      out.add((float)z);
      out.add((rgb >> 16 & 0xFF) / 255.0F);
      out.add((rgb >> 8 & 0xFF) / 255.0F);
      out.add((rgb & 0xFF) / 255.0F);
      out.add((float)Math.clamp(a * proche, 0.0, 1.0));
   }

   private void triLumiere(Vec3 p, double a, Vec3 q, double b, Vec3 r, double c, int rgb) {
      this.v(this.lumiere, p, rgb, a);
      this.v(this.lumiere, q, rgb, b);
      this.v(this.lumiere, r, rgb, c);
   }

   /** Ruban à bords fondus : plein au centre, transparent sur les côtés. */
   private void bande(Vec3 a, Vec3 b, Vec3 sa, Vec3 sb, int rgb, double aa, double ab) {
      for (int s = -1; s <= 1; s += 2) {
         Vec3 ea = a.add(sa.scale(s));
         Vec3 eb = b.add(sb.scale(s));
         this.triLumiere(ea, 0.0, a, aa, b, ab, rgb);
         this.triLumiere(ea, 0.0, b, ab, eb, 0.0, rgb);
      }
   }

   /** n : normale du plan (sol) ; sans n, le ruban fait face à la caméra. Opacité et largeur vont de a et w à fin et wf. */
   public void ligne(Vec3[] pts, double w, int rgb, double a, Vec3 n, double fin, double wf) {
      int k = pts.length - 1;
      for (int i = 0; i < k; i++) {
         Vec3 p = pts[i];
         Vec3 q = pts[i + 1];
         Vec3 s = q.subtract(p).cross(n != null ? n : this.eye.subtract(p)).normalize();
         double f = (double)i / k;
         double g = (double)(i + 1) / k;
         this.bande(p, q, s.scale(w + (wf - w) * f), s.scale(w + (wf - w) * g), rgb, a + (fin - a) * f, a + (fin - a) * g);
      }
   }

   public void ligne(Vec3[] pts, double w, int rgb, double a, Vec3 n, double fin) {
      this.ligne(pts, w, rgb, a, n, fin, w);
   }

   public void ligne(Vec3[] pts, double w, int rgb, double a, Vec3 n) {
      this.ligne(pts, w, rgb, a, n, a, w);
   }

   public void trait(Vec3 p, Vec3 q, double w, int rgb, double a, double fin, double wf) {
      this.ligne(new Vec3[]{p, q}, w, rgb, a, null, fin, wf);
   }

   public void tri(Vec3 p, Vec3 q, Vec3 r, int rgb, double a, double b, double c) {
      this.v(this.plein, p, rgb, a);
      this.v(this.plein, q, rgb, b);
      this.v(this.plein, r, rgb, c);
   }

   /** Point déjà relatif à la caméra. */
   public void brut(Vector3f v, int rgb, float a, boolean additif) {
      this.v(additif ? this.lumiere : this.plein, this.eye.add(v.x, v.y, v.z), rgb, a);
   }

   /** Trait plein tourné vers la caméra, de largeur r0 à r1. */
   public void os(Vec3 p, Vec3 q, double r0, double r1, int rgb, double a) {
      Vec3 s = q.subtract(p).cross(this.eye.subtract(p)).normalize();
      Vec3 b0 = q.add(s.scale(r1));
      Vec3 b1 = q.subtract(s.scale(r1));
      this.tri(p.add(s.scale(r0)), b0, b1, rgb, a, a, a);
      this.tri(p.add(s.scale(r0)), b1, p.subtract(s.scale(r0)), rgb, a, a, a);
   }

   public double loin(Vec3 p) {
      return this.eye.distanceTo(p);
   }

   /** Teinte tout ce qui est déjà affiché : cube fermé autour de la caméra. À tracer avant le reste. */
   public void voile(int rgb, double a) {
      if (a > 0.0) {
         for (int axe = 0; axe < 3; axe++) {
            for (int s = -1; s <= 1; s += 2) {
               float[][] coins = {{-1, -1}, {1, -1}, {1, 1}, {-1, -1}, {1, 1}, {-1, 1}};
               for (float[] c : coins) {
                  float[] v = new float[3];
                  v[axe] = s * VOILE;
                  v[(axe + 1) % 3] = c[0] * VOILE;
                  v[(axe + 2) % 3] = c[1] * VOILE;
                  this.plein.addElements(this.plein.size(), new float[]{v[0], v[1], v[2], (rgb >> 16 & 0xFF) / 255.0F, (rgb >> 8 & 0xFF) / 255.0F, (rgb & 0xFF) / 255.0F, (float)Math.min(1.0, a)});
               }
            }
         }
      }
   }

   public Vec3 oeil() {
      return this.eye;
   }

   /** Direction de la caméra vue du point p. */
   public Vec3 vers(Vec3 p) {
      return this.eye.subtract(p).normalize();
   }

   /** Axes de l'écran au point o : pour dessiner une figure toujours lisible. */
   public Vec3[] axes(Vec3 o) {
      Vec3 f = this.eye.subtract(o).normalize();
      Vec3 x = SOL.cross(f).normalize();
      return new Vec3[]{x, f.cross(x)};
   }

   /** Mur circulaire qui s'estompe vers le haut ; h peut dépendre de l'angle. */
   public void mur(Vec3 o, double r, IntToDoubleFunction h, int rgb, double a, int n) {
      for (int i = 0; i < n; i++) {
         double q0 = TAU * i / n;
         double q1 = TAU * (i + 1) / n;
         Vec3 p = auSol(o, r, q0);
         Vec3 q = auSol(o, r, q1);
         Vec3 c = auSol(o, r, q0, h.applyAsDouble(i));
         this.triLumiere(p, a, q, a, c, 0.0, rgb);
         this.triLumiere(q, a, c, 0.0, auSol(o, r, q1, h.applyAsDouble((i + 1) % n)), 0.0, rgb);
      }
   }

   public void mur(Vec3 o, double r, double h, int rgb, double a, int n) {
      this.mur(o, r, i -> h, rgb, a, n);
   }

   public void mur(Vec3 o, double r, double h, int rgb, double a) {
      this.mur(o, r, h, rgb, a, 56);
   }

   /** Cristal à deux facettes, arête claire. */
   public void cristal(Vec3 b, Vec3 d, double h, double w, double a) {
      Vec3 s = d.cross(this.eye.subtract(b)).normalize().scale(w);
      Vec3 m = b.add(d.scale(h * 0.12));
      Vec3 t = b.add(d.scale(h));
      this.tri(b, m.add(s), t, 0x2878E8, a * 0.9, a * 0.9, a * 0.5);
      this.tri(b, m.subtract(s), t, 0x90D8FF, a * 0.6, a * 0.6, a * 0.6);
      this.trait(b, t, w * 0.18, 0xE8FAFF, a, a, 0.005);
   }

   /** Lame en croissant, épaisse au milieu et effilée aux pointes. */
   public void croissant(Vec3 o, Vec3 u, Vec3 z, double r, double w, int rgb, double a) {
      int n = 20;
      Vec3 p = null;
      Vec3 c = null;
      for (int i = 0; i <= n; i++) {
         double q = ((double)i / n - 0.5) * 2.7;
         Vec3 b = o.add(u.scale(Math.sin(q) * r)).add(z.scale((Math.cos(q) - 1.0) * r * 0.9));
         Vec3 d = b.subtract(z.scale(Math.cos(((double)i / n - 0.5) * Math.PI) * w));
         if (p != null) {
            this.triLumiere(p, a, b, a, c, 0.0, rgb);
            this.triLumiere(b, a, c, 0.0, d, 0.0, rgb);
         }

         p = b;
         c = d;
      }
   }

   /** Disque lumineux face à la caméra, plein au centre. */
   public void disque(Vec3 o, double r, int rgb, double a) {
      Vec3[] x = this.axes(o);
      for (int i = 0; i < 20; i++) {
         this.triLumiere(o, a, bord(o, x, r, TAU * i / 20.0), 0.0, bord(o, x, r, TAU * (i + 1) / 20.0), 0.0, rgb);
      }
   }

   private static Vec3 bord(Vec3 o, Vec3[] x, double r, double q) {
      return o.add(x[0].scale(Math.cos(q) * r)).add(x[1].scale(Math.sin(q) * r));
   }

   public void arc(Vec3 o, double r, double w, int rgb, double a, double de, double vers, Vec3 u, Vec3 z) {
      int n = Math.max(4, (int)Math.ceil(Math.abs(vers - de) * 10.0));
      Vec3 p = null;
      for (int i = 0; i <= n; i++) {
         double t = de + (vers - de) * i / n;
         Vec3 q = u.scale(Math.cos(t)).add(z.scale(Math.sin(t)));
         if (p != null) {
            this.bande(o.add(p.scale(r)), o.add(q.scale(r)), p.scale(w), q.scale(w), rgb, a, a);
         }

         p = q;
      }
   }

   public void arc(Vec3 o, double r, double w, int rgb, double a, double de, double vers) {
      this.arc(o, r, w, rgb, a, de, vers, X, Z);
   }

   public void arc(Vec3 o, double r, double w, int rgb, double a) {
      this.arc(o, r, w, rgb, a, 0.0, TAU, X, Z);
   }
}
