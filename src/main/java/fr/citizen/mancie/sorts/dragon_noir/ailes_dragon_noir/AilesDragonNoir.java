package fr.citizen.mancie.sorts.dragon_noir.ailes_dragon_noir;

import fr.citizen.mancie.sorts.commun.AilesDragon;
import fr.citizen.mancie.spell.Mancie;
import fr.citizen.mancie.spell.Sort;

/** Le code commun aux deux dragons est dans AilesDragon. */
@Sort(
   actif = true,
   id = "ailes_dragon_noir",
   mancie = Mancie.DRAGON_NOIR,
   ordre = 3,
   nom = "Ailes du Dragon Noir",
   description = "{7} dégâts et affaiblit à 5 blocs, puis vol : maintiens saut, saut, double saut. {/0.5} à {/1} mana/s.",
   recharge = 15,
   mana = 10
)
public final class AilesDragonNoir extends AilesDragon {
   public AilesDragonNoir() {
      super(false);
   }
}
