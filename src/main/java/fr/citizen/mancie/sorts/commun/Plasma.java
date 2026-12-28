package fr.citizen.mancie.sorts.commun;

import static fr.citizen.mancie.spell.Magie.*;

import fr.citizen.mancie.spell.SpellTiming;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Boule de plasma : commune au Tir et à la Salve. */
public final class Plasma {
   private Plasma() {
   }

   /** Ticks de vol de la boule : les dégâts tombent quand l'image touche. */
   public static int vol(double distance) {
      return SpellTiming.vol(distance, 3.0, 9);
   }

   public static void impact(ServerPlayer p, Hit hit, float directDmg, float splash, double radius) {
      Vec3 at = hit.end();
      LivingEntity direct = hit.target();
      int delay = SpellTiming.PREPARATION + vol(at.distanceTo(mouth(p)));
      if (direct != null) {
         strike(p, direct, delay, () -> damage(p, direct, directDmg));
      }

      AABB box = new AABB(at, at).inflate(radius);

      for (LivingEntity e : p.level()
         .getEntitiesOfClass(
            LivingEntity.class, box, ex -> ex != p && ex != direct && ex.isAlive() && !ex.isSpectator() && ex.distanceToSqr(at) <= radius * radius
         )) {
         strike(p, e, delay, () -> {
            damage(p, e, splash);
            push(e, 0.9, at);
         });
      }

      ServerLevel lvl = level(p);
      later(p, delay, () -> lvl.playSound(null, at.x, at.y, at.z, SoundEvents.FIREWORK_ROCKET_BLAST, SoundSource.PLAYERS, 1.6F, 0.6F));
   }
}
