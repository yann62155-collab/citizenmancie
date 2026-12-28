package fr.citizen.mancie.sorts.pyromancie.trait_de_feu;

import static fr.citizen.mancie.spell.Magie.*;

import fr.citizen.mancie.spell.Mancie;
import fr.citizen.mancie.spell.Sort;
import fr.citizen.mancie.spell.Spell;
import fr.citizen.mancie.spell.SpellTiming;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;

/** Une boule de feu droit devant. */
@Sort(
   actif = true,
   id = "trait_de_feu",
   mancie = Mancie.PYROMANCIE,
   ordre = 1,
   nom = "Trait de feu",
   description = "Jet de flammes (20 blocs) : {7.5} dégâts et brûlure 5 s.",
   recharge = 3,
   mana = 10
)
public final class TraitDeFeu extends Spell {
   /** Ticks de vol de la boule : les dégâts tombent quand l'image touche. */
   public static int vol(double distance) {
      return SpellTiming.vol(distance, 2.0, 8);
   }

   @Override
   protected boolean lancer(ServerPlayer p) {
      Hit hit = raycast(p, 20.0);
      LivingEntity target = hit.target();
      if (target != null) {
         strike(p, target, vol(hit.end().distanceTo(hand(p))), () -> {
            damage(p, target, 7.5F);
            target.setRemainingFireTicks(Math.max(100, target.getRemainingFireTicks()));
         });
      }

      sound(p, SoundEvents.BLAZE_SHOOT, 0.9F);
      return true;
   }

   @Override
   protected double portee() {
      return 20.0;
   }
}
