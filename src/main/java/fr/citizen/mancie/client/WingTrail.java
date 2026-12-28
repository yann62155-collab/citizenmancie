package fr.citizen.mancie.client;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * Sillage laissé par le bout d'une aile, en coordonnées du monde. Il reste en l'air et s'efface point par point,
 * même si le joueur s'arrête ou sort de vue : on peut donc le suivre à la trace.
 */
final class WingTrail {
   private static final double SLOW = 0.1;
   private static final double FAST = 0.5;
   /** Au ralenti, un sillage long ferait un gribouillis autour du joueur. */
   private static final int LIFE_SLOW = 8;
   private final int lifeFast;
   private static final double JUMP_SQR = 100.0;
   private final List<Point> points = new ArrayList<>();
   private boolean cut = true;
   /** Bout de l'aile pour l'image en cours, relatif à la caméra ; null si l'aile n'est pas dessinée. */
   Vector3f head;

   /** @param lifeFast durée d'un point laissé à pleine vitesse, en ticks */
   WingTrail(int lifeFast) {
      this.lifeFast = lifeFast;
   }

   /** @param linked faux si le point commence un nouveau trait */
   record Point(Vec3 at, int born, int life, boolean linked) {
      float strength(float time) {
         return Math.clamp(1.0F - (time - this.born) / this.life, 0.0F, 1.0F);
      }
   }

   void add(Vec3 at, double speed, int now) {
      double k = Math.clamp((speed - SLOW) / (FAST - SLOW), 0.0, 1.0);
      boolean linked = !this.cut && !this.points.isEmpty() && this.points.getLast().at.distanceToSqr(at) < JUMP_SQR;
      this.points.add(new Point(at, now, (int)(LIFE_SLOW + (this.lifeFast - LIFE_SLOW) * k), linked));
      this.cut = false;
   }

   /** Le prochain point ne sera pas relié au précédent. */
   void cut() {
      this.cut = true;
   }

   void fade(int now) {
      int dead = 0;
      while (dead < this.points.size() && this.points.get(dead).strength(now) <= 0.0F) {
         dead++;
      }

      this.points.subList(0, dead).clear();
   }

   boolean isEmpty() {
      return this.points.isEmpty();
   }

   boolean isCut() {
      return this.cut;
   }

   /** Du plus ancien au plus récent. */
   List<Point> points() {
      return this.points;
   }
}
