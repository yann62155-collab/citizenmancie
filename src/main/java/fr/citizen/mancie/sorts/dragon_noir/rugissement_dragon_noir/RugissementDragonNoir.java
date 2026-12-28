package fr.citizen.mancie.sorts.dragon_noir.rugissement_dragon_noir;

import fr.citizen.mancie.sorts.commun.RugissementDragon;
import fr.citizen.mancie.spell.Mancie;
import fr.citizen.mancie.spell.Sort;

/** Le code commun aux deux dragons est dans RugissementDragon. */
@Sort(
   actif = true,
   id = "rugissement_dragon_noir",
   mancie = Mancie.DRAGON_NOIR,
   ordre = 2,
   nom = "Rugissement du Dragon Noir",
   description = "Repousse, plonge dans les ténèbres et affaiblit tout à 8 blocs : {5} dégâts.",
   recharge = 25,
   mana = 60
)
public final class RugissementDragonNoir extends RugissementDragon {
   public RugissementDragonNoir() {
      super(false);
   }
}
