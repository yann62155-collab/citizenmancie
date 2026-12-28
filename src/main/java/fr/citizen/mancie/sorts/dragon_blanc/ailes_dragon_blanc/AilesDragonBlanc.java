package fr.citizen.mancie.sorts.dragon_blanc.ailes_dragon_blanc;

import fr.citizen.mancie.sorts.commun.AilesDragon;
import fr.citizen.mancie.spell.Mancie;
import fr.citizen.mancie.spell.Sort;

/** Le code commun aux deux dragons est dans AilesDragon. */
@Sort(
   actif = true,
   id = "ailes_dragon_blanc",
   mancie = Mancie.DRAGON_BLANC,
   ordre = 3,
   nom = "Ailes du Dragon Blanc",
   description = "{5} dégâts et ralentit à 5 blocs, puis vol : maintiens saut, saut, double saut. {/0.5} à {/1} mana/s.",
   recharge = 15,
   mana = 10
)
public final class AilesDragonBlanc extends AilesDragon {
   public AilesDragonBlanc() {
      super(true);
   }
}
