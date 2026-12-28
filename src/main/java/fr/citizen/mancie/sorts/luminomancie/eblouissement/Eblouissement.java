package fr.citizen.mancie.sorts.luminomancie.eblouissement;

import static fr.citizen.mancie.spell.Magie.*;

import fr.citizen.mancie.spell.Mancie;
import fr.citizen.mancie.spell.Sort;
import fr.citizen.mancie.spell.Spell;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;

/** Un éclat aveuglant. */
@Sort(
   actif = true,
   id = "eblouissement",
   mancie = Mancie.LUMINOMANCIE,
   ordre = 2,
   nom = "Éblouissement",
   description = "Flash à 6 blocs autour de toi : {3} dégâts, aveugle et fait briller {5} s.",
   recharge = 20,
   mana = 20
)
public final class Eblouissement extends Spell {
   /** Moment de l'éclat, en ticks. */
   public static final int FLASH = 4;

   @Override
   protected boolean lancer(ServerPlayer p) {
      for (LivingEntity e : around(p, 6.0)) {
         strike(p, e, FLASH, () -> {
            damage(p, e, 3.0F);
            e.addEffect(eff(MobEffects.BLINDNESS, 100, 0));
            e.addEffect(eff(MobEffects.GLOWING, 100, 0));
         });
      }

      sound(p, SoundEvents.BEACON_ACTIVATE, 1.6F);
      return true;
   }
}
