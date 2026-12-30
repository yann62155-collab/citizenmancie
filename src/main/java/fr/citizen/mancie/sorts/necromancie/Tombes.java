package fr.citizen.mancie.sorts.necromancie;

import fr.citizen.mancie.spell.Serviteurs;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import fr.citizen.mancie.spell.Mort;
import net.minecraft.world.phys.Vec3;

/** Places où les morts sortent de terre, les mêmes pour le serveur et pour l'animation. */
public final class Tombes {
   private Tombes() {
   }

   /** Tombe i : anneaux de rayons r, n[k] tombes sur l'anneau k, décalées d'un demi-pas d'un anneau à l'autre. */
   public static Vec3 tombe(Vec3 o, double[] r, int[] n, int i) {
      int k = 0;
      while (k < n.length - 1 && i >= n[k]) {
         i -= n[k];
         k++;
      }

      double q = 2.0 * Math.PI * (i + 0.5 * k) / n[k];
      return o.add(Math.cos(q) * r[k], 0.0, Math.sin(q) * r[k]);
   }

   public static int anneau(int[] n, int i) {
      int k = 0;
      while (k < n.length - 1 && i >= n[k]) {
         i -= n[k];
         k++;
      }

      return k;
   }

   /** Fait sortir un mort de la tombe i. */
   public static void sortir(ServerPlayer p, ServerLevel lvl, Vec3 tombe, int duree) {
      sortir(p, lvl, tombe, duree, false);
   }

   /** fort : mort de la horde (armure, 1000 points de vie, coups lourds). */
   public static void sortir(ServerPlayer p, ServerLevel lvl, Vec3 tombe, int duree, boolean fort) {
      Vec3 at = Serviteurs.place(lvl, tombe);
      if (at == null) {
         return;
      }

      Mort z = Serviteurs.invoquer(p, at, duree, fort);
      if (z != null) {
         lvl.sendParticles(ParticleTypes.SOUL, at.x, at.y + 0.4, at.z, 10, 0.3, 0.3, 0.3, 0.04);
         lvl.sendParticles(ParticleTypes.SCULK_SOUL, at.x, at.y + 0.2, at.z, 6, 0.4, 0.1, 0.4, 0.02);
         lvl.playSound(null, at.x, at.y, at.z, SoundEvents.ZOMBIE_AMBIENT, SoundSource.HOSTILE, 0.8F, 0.6F + lvl.random.nextFloat() * 0.3F);
      }
   }
}
