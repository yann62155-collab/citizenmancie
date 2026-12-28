package fr.citizen.mancie.spell;

import net.minecraft.world.phys.Vec3;

/** Durées de vol et vitesses d'onde, partagées pour que les dégâts tombent quand l'effet touche. */
public final class SpellTiming {
   /** Temps de préparation avant le départ d'une boule de plasma, de l'onde de feu ou d'un cri. */
   public static final int PREPARATION = 3;

   private SpellTiming() {
   }

   /** Ticks de vol d'un projectile, entre 2 et max. */
   public static int vol(double distance, double vitesse, int max) {
      return (int)Math.max(2L, Math.min(max, Math.round(distance / vitesse)));
   }

   /** Moment où une onde partie du lanceur atteint cette distance. */
   public static int arrivee(double distance, double base, double etendue, double duree, double puissance) {
      double f = Math.max(0.0, Math.min(1.0, (distance - base) / etendue));
      return PREPARATION + (int)Math.round(duree * (1.0 - Math.pow(1.0 - f, 1.0 / puissance)));
   }

   /** Main du lanceur, d'où partent Trait de feu et Lame de sang. */
   public static Vec3 main(Vec3 eye, Vec3 dir) {
      return eye.add(dir.scale(0.6)).add(droite(dir).scale(0.3)).add(0.0, -0.25, 0.0);
   }

   /** Bouche du lanceur, d'où partent souffles et plasma. */
   public static Vec3 bouche(Vec3 eye, Vec3 dir) {
      return eye.add(dir.scale(0.7)).add(0.0, -0.15, 0.0);
   }

   public static Vec3 droite(Vec3 dir) {
      Vec3 r = dir.cross(new Vec3(0.0, 1.0, 0.0));
      return r.lengthSqr() < 1.0E-4 ? new Vec3(1.0, 0.0, 0.0) : r.normalize();
   }
}
