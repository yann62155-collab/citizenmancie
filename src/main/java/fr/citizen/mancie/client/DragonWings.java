package fr.citizen.mancie.client;

import org.joml.Vector3f;

/** Donne aux animations de sorts la voile de glace des ailes de dragon. Points relatifs à la caméra. */
public final class DragonWings {
   public interface Sortie {
      void point(Vector3f v, int rgb, float a, boolean lumiere);
   }

   private DragonWings() {
   }

   public static void glace(WingPose pose, float f, float t, float k, Sortie out) {
      for (int passe = 0; passe < 2; passe++) {
         boolean lumiere = passe == 1;
         DragonSkin.wing(new WingBrush((v, rgb, a) -> out.point(v, rgb, a, lumiere), lumiere), pose, WingStyle.WHITE_DRAGON, f, t, k);
      }
   }
}
