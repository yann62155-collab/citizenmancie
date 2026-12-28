package fr.citizen.mancie.sorts.furie_nocturne.tir_plasma;

import static fr.citizen.mancie.spell.Magie.*;

import fr.citizen.mancie.sorts.commun.Plasma;
import fr.citizen.mancie.spell.Mancie;
import fr.citizen.mancie.spell.Sort;
import fr.citizen.mancie.spell.Spell;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;

/** Une boule de plasma qui éclate. */
@Sort(
   actif = true,
   id = "tir_plasma",
   mancie = Mancie.FURIE_NOCTURNE,
   ordre = 1,
   nom = "Tir de plasma",
   description = "Boule de plasma (32 blocs) : {7} dégâts à la cible, {3} dégâts et recul à 3 blocs autour.",
   recharge = 4,
   mana = 30
)
public final class TirPlasma extends Spell {
   @Override
   protected boolean lancer(ServerPlayer p) {
      Hit hit = raycast(p, 32.0);
      Plasma.impact(p, hit, 7.0F, 3.0F, 3.0);
      sound(p, SoundEvents.ENDER_DRAGON_SHOOT, 1.6F);
      return true;
   }

   @Override
   protected double portee() {
      return 32.0;
   }
}
