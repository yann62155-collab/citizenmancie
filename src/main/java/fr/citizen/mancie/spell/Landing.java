package fr.citizen.mancie.spell;

import net.minecraft.util.Mth;

/** Repère les atterrissages d'un joueur, position après position, et mesure leur force. */
final class Landing {
   static final double NONE = -1.0;
   /** Hauteur à redescendre : un saut ordinaire ou une marche ne compte pas. */
   private static final double MIN_DROP = 3.0;
   /** Au-delà, en un seul tick, c'est une téléportation. */
   private static final double JUMP_SQR = 100.0;
   /** Vitesse de descente à atteindre, en blocs par tick : se poser en vol stationnaire (0,44) ou en planant à plat ne compte pas. */
   private static final double MIN_SPEED = 0.6;
   /** Vitesses de descente pour une force nulle, puis pour la pleine force. */
   private static final double ZERO = 0.4;
   private static final double FULL = 1.4;
   private double x;
   private double y;
   private double z;
   private double top;
   private double speed;
   private boolean known;

   /** Force de 0 à 1 si le joueur vient de se poser brutalement, sinon {@link #NONE}. */
   double step(double nx, double ny, double nz, boolean ground, boolean ignore) {
      double dx = nx - this.x;
      double dy = ny - this.y;
      double dz = nz - this.z;
      boolean lost = !this.known || ignore || dx * dx + dy * dy + dz * dz > JUMP_SQR;
      this.known = true;
      this.x = nx;
      this.y = ny;
      this.z = nz;
      if (lost) {
         this.top = ny;
         this.speed = 0.0;
         return NONE;
      }

      if (!ground) {
         this.top = Math.max(this.top, ny);
         // Moyenne glissante : les positions du client n'arrivent pas toujours une par tick.
         this.speed += (Math.max(0.0, -dy) - this.speed) * 0.4;
         return NONE;
      }

      double drop = this.top - ny;
      double hit = this.speed;
      this.top = ny;
      this.speed = 0.0;
      return drop >= MIN_DROP && hit >= MIN_SPEED ? Mth.clamp((hit - ZERO) / (FULL - ZERO), 0.0, 1.0) : NONE;
   }
}
