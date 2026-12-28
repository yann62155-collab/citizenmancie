package fr.citizen.mancie.sorts.dragon_blanc.rugissement_dragon_blanc;

import fr.citizen.mancie.sorts.commun.RugissementDragon;
import fr.citizen.mancie.spell.Mancie;
import fr.citizen.mancie.spell.Sort;

/** Le code commun aux deux dragons est dans RugissementDragon. */
@Sort(
   actif = true,
   id = "rugissement_dragon_blanc",
   mancie = Mancie.DRAGON_BLANC,
   ordre = 2,
   nom = "Rugissement du Dragon Blanc",
   description = "Repousse et ralentit fortement tout ce qui est à 8 blocs : {5} dégâts.",
   recharge = 25,
   mana = 60
)
public final class RugissementDragonBlanc extends RugissementDragon {
   public RugissementDragonBlanc() {
      super(true);
   }
}
