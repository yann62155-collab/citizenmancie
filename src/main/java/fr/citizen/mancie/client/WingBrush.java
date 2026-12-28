package fr.citizen.mancie.client;

import org.joml.Vector3f;

/** Trace des formes relatives à la caméra, en deux passes : les surfaces pleines, puis la lumière. */
final class WingBrush {
   private static final int DISC = 14;
   private static final Vector3f UP = new Vector3f(0.0F, 1.0F, 0.0F);

   interface Sink {
      void vertex(Vector3f v, int rgb, float a);
   }

   private final Sink out;
   /** Vrai pendant la passe de lumière, où l'on n'ajoute que des lueurs. */
   final boolean glow;

   WingBrush(Sink out, boolean glow) {
      this.out = out;
      this.glow = glow;
   }

   void tri(Vector3f p, Vector3f q, Vector3f r, int rgb, float a) {
      this.tri(p, q, r, rgb, a, a, a);
   }

   private void tri(Vector3f p, Vector3f q, Vector3f r, int rgb, float a, float b, float c) {
      if (!this.glow) {
         this.raw(p, q, r, rgb, a, b, c);
      }
   }

   private void raw(Vector3f p, Vector3f q, Vector3f r, int rgb, float a, float b, float c) {
      this.out.vertex(p, rgb, a);
      this.out.vertex(q, rgb, b);
      this.out.vertex(r, rgb, c);
   }

   /** Trait plein tourné vers la caméra. */
   void bone(Vector3f from, Vector3f to, float r0, float r1, int rgb, float a) {
      if (!this.glow) {
         Vector3f s = side(from, to);
         Vector3f a0 = new Vector3f(from).fma(r0, s);
         Vector3f a1 = new Vector3f(from).fma(-r0, s);
         Vector3f b0 = new Vector3f(to).fma(r1, s);
         Vector3f b1 = new Vector3f(to).fma(-r1, s);
         this.raw(a0, b0, b1, rgb, a, a, a);
         this.raw(a0, b1, a1, rgb, a, a, a);
      }
   }

   /** Ruban de lumière à bords fondus. */
   void ray(Vector3f from, Vector3f to, float w0, float w1, int rgb, float a0, float a1) {
      if (this.glow) {
         Vector3f s = side(from, to);
         for (int k = -1; k <= 1; k += 2) {
            Vector3f ea = new Vector3f(from).fma(k * w0, s);
            Vector3f eb = new Vector3f(to).fma(k * w1, s);
            this.raw(ea, from, to, rgb, 0.0F, a0, a1);
            this.raw(ea, to, eb, rgb, 0.0F, a1, 0.0F);
         }
      }
   }

   /** Halo rond face à la caméra. */
   void disc(Vector3f o, float r, int rgb, float a) {
      if (this.glow && a > 0.0F) {
         Vector3f f = unit(new Vector3f(o).negate());
         Vector3f x = unit(new Vector3f(f).cross(UP));
         Vector3f y = new Vector3f(x).cross(f);
         for (int i = 0; i < DISC; i++) {
            this.raw(o, rim(o, x, y, r, i), rim(o, x, y, r, i + 1), rgb, a, 0.0F, 0.0F);
         }
      }
   }

   private static Vector3f rim(Vector3f o, Vector3f x, Vector3f y, float r, int i) {
      double q = Math.PI * 2.0 * i / DISC;
      return new Vector3f(o).fma((float)Math.cos(q) * r, x).fma((float)Math.sin(q) * r, y);
   }

   /** Cristal à deux facettes, arête claire. */
   void crystal(Vector3f b, Vector3f d, float h, float w, float a) {
      Vector3f tip = new Vector3f(b).fma(h, d);
      if (this.glow) {
         this.ray(b, tip, w * 0.18F, 0.005F, 0xE8FAFF, a, a);
      } else {
         Vector3f s = unit(new Vector3f(d).cross(new Vector3f(b).negate()));
         Vector3f m = new Vector3f(b).fma(h * 0.12F, d);
         this.tri(b, new Vector3f(m).fma(w, s), tip, 0x2878E8, 0.9F * a, 0.9F * a, 0.5F * a);
         this.tri(b, new Vector3f(m).fma(-w, s), tip, 0x90D8FF, 0.6F * a);
      }
   }

   private static Vector3f side(Vector3f from, Vector3f to) {
      return unit(new Vector3f(to).sub(from).cross(from));
   }

   /** Direction, ou zéro si les points sont confondus. */
   static Vector3f unit(Vector3f v) {
      float l = v.length();
      return l < 1.0E-5F ? v.zero() : v.div(l);
   }

   static Vector3f between(Vector3f from, Vector3f to) {
      return unit(new Vector3f(to).sub(from));
   }
}
