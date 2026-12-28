package fr.citizen.mancie.client.fx;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

/** Hauteur du sol autour d'un sort, lue un bloc à la fois et retenue. */
public final class Relief {
   private static final double HAUT = 5.0;
   private static final double BAS = 7.0;
   private final Level level;
   private final double base;
   private final Map<Long, Double> connu = new HashMap<>();

   public Relief(Level level, double base) {
      this.level = level;
      this.base = base;
   }

   /** Hauteur du sol au point du monde (x, z), ou la base au-dessus du vide et dans les murs. */
   public double y(double x, double z) {
      int i = (int)Math.floor(x);
      int j = (int)Math.floor(z);
      double u = x - i;
      double v = z - j;
      double a = this.coin(i, j) * (1.0 - u) + this.coin(i + 1, j) * u;
      double b = this.coin(i, j + 1) * (1.0 - u) + this.coin(i + 1, j + 1) * u;
      return a + (b - a) * v;
   }

   private double coin(int i, int j) {
      return this.connu.computeIfAbsent((long)i << 32 | j & 0xFFFFFFFFL, k -> {
         double h = this.lire(i, j, HAUT);
         return Double.isNaN(h) ? this.base : h;
      });
   }

   private double lire(int x, int z, double haut) {
      Vec3 de = new Vec3(x, this.base + haut, z);
      BlockHitResult hit = this.level.clip(new ClipContext(de, new Vec3(x, this.base - BAS, z), Block.COLLIDER, Fluid.NONE, CollisionContext.empty()));
      if (hit.getType() == Type.MISS) {
         return Double.NaN;
      } else if (hit.isInside()) {
         return haut > 1.5 ? this.lire(x, z, 1.2) : Double.NaN;
      }

      return hit.getLocation().y;
   }
}
