package fr.citizen.mancie.sorts.hematomancie.drain_de_sang;

import static fr.citizen.mancie.spell.Magie.*;

import fr.citizen.mancie.spell.Mancie;
import fr.citizen.mancie.spell.Sort;
import fr.citizen.mancie.spell.Spell;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;

/** Vole la vie de la cible. */
@Sort(
   actif = true,
   id = "drain_de_sang",
   mancie = Mancie.HEMATOMANCIE,
   ordre = 1,
   nom = "Drain de sang",
   description = "Vole {3} cœurs à la cible visée (12 blocs), si elle est blessée par le sort.",
   recharge = 8,
   mana = 15
)
public final class DrainDeSang extends Spell {
   /** Moment où les filets de sang atteignent le lanceur. */
   private static final int SOIN = 7;

   @Override
   protected boolean lancer(ServerPlayer p) {
      LivingEntity target = raycast(p, 12.0).target();
      if (target == null) {
         bar(p, Component.literal("Aucune cible à drainer.").withColor(8947848));
         return false;
      }

      if (damage(p, target, 6.0F)) {
         // Le soin arrive avec les filets de sang ; une cible qui n'a rien perdu n'a rien à donner.
         later(p, SOIN, () -> {
            if (p.isAlive()) {
               p.heal(6.0F * power());
            }
         });
      }

      sound(p, SoundEvents.WARDEN_HEARTBEAT, 1.2F);
      return true;
   }

   @Override
   protected double portee() {
      return 12.0;
   }
}
