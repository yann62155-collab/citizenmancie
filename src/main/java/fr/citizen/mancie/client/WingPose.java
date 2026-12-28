package fr.citizen.mancie.client;

import net.minecraft.util.Mth;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Forme d'une aile de sang à un instant donné : épaule, coude, poignet, quatre doigts et les voiles tendus entre eux.
 * Repère du dos : x vers l'extérieur, y vers la tête, z vers l'arrière. Chaque articulation tourne sur trois axes
 * (battement, balayage, torsion) et le mouvement, parti de l'épaule, arrive en retard au bout de l'aile.
 * Même calcul que aileSang() dans outils/apercu-particules/ameliore.js.
 */
public final class WingPose {
   private static final float[] FINGER_LENGTH = {2.35F, 2.05F, 1.75F, 1.45F};
   private static final float[] FINGER_ANGLE = {0.02F, -0.52F, -1.02F, -1.55F};
   private static final float[] FINGER_PARTS = {0.42F, 0.32F, 0.26F};

   /** Épaule, coude, poignet. */
   public final Vector3f[] arm;
   /** Quatre doigts de quatre points, du poignet au bout. */
   public final Vector3f[][] fingers = new Vector3f[4][];
   public final Vector3f[] claw;
   /** Trois voiles entre les doigts, puis celui qui rejoint le corps : lignes du haut vers le bord. */
   public final Vector3f[][][] skins = new Vector3f[4][][];

   /**
    * @param open  ouverture, 0 à 1
    * @param fly   0 au sol, 1 en vol
    * @param dive  0 à plat, 1 en piqué
    * @param bank  virage, positif si cette aile est à l'intérieur
    * @param phase avancement du battement de croisière
    * @param amp   ampleur du battement de croisière
    * @param flap  avancement du battement demandé par le joueur, ou -1
    * @param time  âge en ticks
    * @param cocoon 1 quand l'aile est refermée devant le corps, 0 sinon
    */
   public record State(float open, float fly, float dive, float bank, float phase, float amp, float flap, float time, float cocoon) {
      private float strong() {
         return this.flap >= 0.0F && this.flap < 1.0F ? Math.min(1.0F, this.flap / 0.1F) * Math.min(1.0F, (1.0F - this.flap) / 0.3F) : 0.0F;
      }

      private float strongPhase() {
         return Mth.HALF_PI + Mth.TWO_PI * this.flap;
      }

      /** Position du battement, avec un retard. */
      float beat(float lag) {
         float k = this.strong();
         return this.fly * (this.amp * (1.0F - k) * cos(this.phase - lag) + 1.05F * k * cos(this.strongPhase() - lag));
      }

      /** Force de la remontée, avec un retard : l'aile se replie pendant ce temps. */
      float raise(float lag) {
         float k = this.strong();
         return this.fly * (this.amp * (1.0F - k) * Math.max(0.0F, -sin(this.phase - lag)) + k * Math.max(0.0F, -sin(this.strongPhase() - lag)));
      }

      float mix(float ground, float air) {
         return ground + (air - ground) * this.fly;
      }

      float wrap(float free, float wrapped) {
         return free + (wrapped - free) * this.cocoon;
      }
   }

   public WingPose(State e) {
      float g = e.fly;
      float d = e.dive;
      float v = e.bank;
      float t = e.time;
      float closed = 1.0F - e.open;
      float o = 1.0F - closed * closed * closed;
      float size = (0.2F + 0.8F * o) * e.wrap(1.0F, 0.8F);
      float breath = (1.0F - g) * sin(t * 0.08F);
      float shiver = (1.0F - g) * (float)Math.pow(Math.max(0.0F, sin(t * 0.045F)), 12.0) * sin(t * 1.3F);

      Matrix3f upper = turn(
         new Matrix3f(),
         e.wrap(e.mix(0.95F + 0.06F * breath, 0.2F + 0.72F * e.beat(0.0F) - 0.32F * v - 0.1F * d), -0.25F),
         e.wrap(e.mix(-0.35F, 0.22F + 0.2F * e.beat(0.7F) - 0.75F * d + 0.12F * v), 1.0F),
         e.mix(0.0F, 0.06F - 0.38F * e.beat(Mth.HALF_PI) - 0.12F * v)
      );
      Vector3f shoulder = new Vector3f(0.13F, 1.3F, 0.16F);
      Vector3f elbow = step(shoulder, upper, 0.8F * size);
      Matrix3f fore = turn(
         upper,
         e.wrap(e.mix(-0.35F, -0.1F + 0.34F * e.beat(0.7F)), -1.25F),
         e.wrap(e.mix(1.75F + 0.05F * breath, 0.3F + 0.6F * e.raise(0.4F) + 0.75F * d), -0.35F),
         e.mix(0.0F, -0.12F * e.beat(2.0F))
      );
      Vector3f wrist = step(elbow, fore, size);
      Matrix3f hand = turn(
         fore,
         e.wrap(e.mix(-0.12F + 0.05F * shiver, -0.08F + 0.4F * e.beat(1.3F)), -0.9F),
         e.wrap(e.mix(-2.35F - 0.05F * breath, -0.42F - 0.95F * e.raise(0.6F) - 1.15F * d), -0.1F),
         e.mix(0.0F, -0.15F * e.beat(2.6F))
      );
      this.arm = new Vector3f[]{shoulder, elbow, wrist};
      this.claw = new Vector3f[]{new Vector3f(wrist), step(wrist, turn(hand, 0.5F, 1.1F, 0.0F), 0.24F * size)};

      float fan = e.wrap(e.mix(0.42F, 1.0F - 0.3F * e.raise(0.8F) - 0.55F * d) * (0.3F + 0.7F * o), 0.95F);
      for (int n = 0; n < 4; n++) {
         Matrix3f m = turn(hand, 0.05F * n * g, FINGER_ANGLE[n] * fan, 0.0F);
         Vector3f[] f = new Vector3f[4];
         f[0] = new Vector3f(wrist);
         for (int j = 0; j < 3; j++) {
            if (j > 0) {
               m = turn(m, e.wrap(-0.1F, -0.5F) + 0.2F * e.beat(1.9F + 0.4F * j + 0.2F * n) + 0.04F * shiver, e.mix(0.1F, -0.13F), 0.0F);
            }

            f[j + 1] = step(f[j], m, FINGER_LENGTH[n] * FINGER_PARTS[j] * size);
         }

         this.fingers[n] = f;
      }

      this.stretch(e, new Vector3f(0.0F, 0.0F, 1.0F).mul(hand), new Vector3f(0.0F, 0.0F, 1.0F).mul(fore));
   }

   /** Tend les voiles : bord échancré, gonflés par l'air et parcourus d'une ondulation. */
   private void stretch(State e, Vector3f handNormal, Vector3f foreNormal) {
      float air = e.fly * (0.1F + 0.05F * e.dive) + 0.3F * e.beat(Mth.HALF_PI + 0.3F);
      Vector3f wrist = this.arm[2];
      for (int n = 0; n < 3; n++) {
         Vector3f[][] grid = new Vector3f[4][5];
         for (int i = 0; i < 4; i++) {
            float r = i / 3.0F;
            for (int j = 0; j <= 4; j++) {
               float v = j / 4.0F;
               float b = sin(Mth.PI * v);
               grid[i][j] = lerp(this.fingers[n][i], this.fingers[n + 1][i], v)
                  .lerp(wrist, 0.2F * b * r)
                  .fma(b * (air * r + ripple(e, r, v + n)), handNormal);
            }
         }

         this.skins[n] = grid;
      }

      Vector3f hip = new Vector3f(0.12F, 0.62F, 0.14F);
      Vector3f[] last = this.fingers[3];
      Vector3f[][] grid = new Vector3f[4][7];
      for (int j = 0; j <= 6; j++) {
         float v = j / 6.0F;
         float b = sin(Mth.PI * v);
         Vector3f top = v < 0.45F ? lerp(this.arm[0], this.arm[1], v / 0.45F) : lerp(this.arm[1], wrist, (v - 0.45F) / 0.55F);
         Vector3f edge = lerp(hip, last[3], v).lerp(top, 0.26F * b);
         for (int i = 0; i < 4; i++) {
            float r = i / 3.0F;
            Vector3f curve = lerp(wrist, last[3], r).sub(last[i]).mul(-v * v);
            grid[i][j] = lerp(top, edge, r).add(curve).fma(b * (air * r + ripple(e, r, v)), foreNormal);
         }
      }

      this.skins[3] = grid;
   }

   private static float ripple(State e, float r, float q) {
      return 0.035F * r * sin(e.time * (0.35F + 0.75F * e.fly) - r * 4.0F + q * 5.0F) * (0.5F + 0.5F * e.fly + e.dive);
   }

   private static Matrix3f turn(Matrix3f from, float beat, float sweep, float twist) {
      return new Matrix3f(from).rotateY(-beat).rotateZ(sweep).rotateX(twist);
   }

   private static Vector3f step(Vector3f from, Matrix3f m, float length) {
      return new Vector3f(length, 0.0F, 0.0F).mul(m).add(from);
   }

   private static Vector3f lerp(Vector3f a, Vector3f b, float t) {
      return new Vector3f(a).lerp(b, t);
   }

   private static float sin(double x) {
      return (float)Math.sin(x);
   }

   private static float cos(double x) {
      return (float)Math.cos(x);
   }

   /** Place l'aile dans le monde ; side vaut 1 pour l'aile droite, -1 pour la gauche. */
   WingPose place(Matrix4f body, int side, Vector3f offset) {
      place(this.arm, body, side, offset);
      place(this.claw, body, side, offset);
      for (Vector3f[] f : this.fingers) {
         place(f, body, side, offset);
      }

      for (Vector3f[][] grid : this.skins) {
         for (Vector3f[] row : grid) {
            place(row, body, side, offset);
         }
      }

      return this;
   }

   private static void place(Vector3f[] points, Matrix4f body, int side, Vector3f offset) {
      for (Vector3f p : points) {
         p.x *= side;
         body.transformPosition(p).add(offset);
      }
   }
}
