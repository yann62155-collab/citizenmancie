package fr.citizen.mancie.sorts.pyromancie.embrasement;

import static fr.citizen.mancie.spell.Magie.*;

import fr.citizen.mancie.spell.Mancie;
import fr.citizen.mancie.spell.Sort;
import fr.citizen.mancie.spell.Spell;
import fr.citizen.mancie.spell.SpellTiming;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;

/** Une onde de feu autour du lanceur. */
@Sort(
   actif = true,
   id = "embrasement",
   mancie = Mancie.PYROMANCIE,
   ordre = 2,
   nom = "Embrasement",
   description = "Enflamme tout ce qui vit à 5 blocs autour de toi : {4} dégâts et brûlure 6 s.",
   recharge = 15,
   mana = 25
)
public final class Embrasement extends Spell {
   /** Rayon de l'onde, l ticks après son départ. */
   public static double front(double l) {
      return 0.6 + 4.4 * (1.0 - Math.pow(1.0 - Math.min(1.0, l / 8.0), 2.0));
   }

   private static int arrivee(double distance) {
      return SpellTiming.arrivee(distance, 0.6, 4.4, 8.0, 2.0);
   }

   @Override
   protected boolean lancer(ServerPlayer p) {
      for (LivingEntity e : around(p, 5.0)) {
         strike(p, e, arrivee(e.distanceTo(p)), () -> {
            damage(p, e, 4.0F);
            e.setRemainingFireTicks(120);
         });
      }

      sound(p, (SoundEvent)SoundEvents.GENERIC_EXPLODE.value(), 0.85F);
      return true;
   }
}
